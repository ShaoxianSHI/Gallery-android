package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

/**
 * 长按拖动多选。
 *
 * - 长按某个格子后不松手继续滑动，按“锚点格子 → 当前格子”的范围连续选中/取消；
 *   往回拖会缩小范围，和 Aves 的网格选择手势一致。
 * - 手指进入上下边缘（包括滑到顶栏/底部导航条上）时自动滚动，继续选中更多格子。
 * - 选择过程中第二根手指可以单独滑动网格，长按手指下的格子随滚动实时选中。
 *
 * 锚点格子的选中/取消仍由格子自己的 `onLongClick` 完成（保留点击音效、振动和无障碍语义）。
 * 这个手势层只负责之后的拖动范围，所以长按后原地松手也只是一次普通的长按选中。
 *
 * [selected] 必须是外部选择状态的实时镜像：格子回调会同步写入，不能依赖重组后的快照。
 */
@Composable
internal fun Modifier.gridDragSelect(
    gridState: LazyGridState,
    keys: List<String>,
    selected: State<Set<String>>,
    onSelectionChange: (Set<String>) -> Unit,
    indexAt: (Any) -> Int?,
    onDragStateChange: (Boolean) -> Unit = {},
): Modifier {
    val currentKeys by rememberUpdatedState(keys)
    val currentIndexAt by rememberUpdatedState(indexAt)
    val currentOnSelectionChange = rememberUpdatedState(onSelectionChange)
    val currentOnDragState = rememberUpdatedState(onDragStateChange)
    val scope = rememberCoroutineScope()
    val longPressTimeout = LocalViewConfiguration.current.longPressTimeoutMillis
    val maxScrollPxPerSecond = with(LocalDensity.current) { 420.dp.toPx() }

    return pointerInput(gridState, longPressTimeout, maxScrollPxPerSecond) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            val keysAtDown = currentKeys
            val anchorIndex = gridState.indexAtExact(down.position, currentIndexAt)
                ?: return@awaitEachGesture
            val anchorKey = keysAtDown.getOrNull(anchorIndex) ?: return@awaitEachGesture
            // 在按下时记录锚点原本的状态：长按回调会在同一个超时点把它切换掉。
            val selectedBeforeToggle = selected.value
            val wasSelected = anchorKey in selectedBeforeToggle

            // 等待长按。移动超过触摸阈值或第二根手指按下（多半是捏合/双指操作）都取消。
            val cancelled = withTimeoutOrNull(longPressTimeout) {
                var done = false
                while (!done) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val primary = event.changes.firstOrNull { it.id == down.id }
                    done = event.changes.count { it.pressed } > 1 ||
                        primary == null ||
                        !primary.pressed ||
                        (primary.position - down.position).getDistance() >
                        viewConfiguration.touchSlop
                }
                true
            }
            if (cancelled == true) return@awaitEachGesture

            // 锚点自己的 onLongClick 已经在同一个超时点切换了选中状态；这里按切换后的
            // 基准集合计算范围，不依赖一次重组后的 selected 参数。
            val adding = !wasSelected
            val base = if (wasSelected) {
                selectedBeforeToggle - anchorKey
            } else {
                selectedBeforeToggle + anchorKey
            }
            var pointer = down.position
            var velocity = 0f
            var lastIndex = anchorIndex
            currentOnDragState.value(true)

            fun emitRange(toIndex: Int) {
                // 锚点格子的长按回调可能比这一帧的移动事件稍晚一点；没生效前先
                // 不发范围，等下一次事件/下一帧再算，避免锚点被来回切换。
                if ((anchorKey in selected.value) == wasSelected) return
                val list = currentKeys
                val anchor = list.indexOf(anchorKey)
                if (anchor < 0) return
                val lo = min(anchor, toIndex)
                val hi = max(anchor, toIndex)
                if (lo !in list.indices || hi !in list.indices) return
                val range = list.subList(lo, hi + 1).toSet()
                val next = if (adding) base + range else base - range
                if (next != selected.value) {
                    currentOnSelectionChange.value(next)
                }
            }

            // 手指停在边缘时每帧滚动一点；滚动后同一位置的格子变了，要重新按范围选择。
            val autoScroll = scope.launch {
                var lastFrame = 0L
                while (isActive) {
                    withFrameNanos { now ->
                        val dt = if (lastFrame == 0L) {
                            0f
                        } else {
                            ((now - lastFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        }
                        lastFrame = now
                        if (velocity != 0f && dt > 0f) {
                            gridState.dispatchRawDelta(velocity * dt)
                            val index = gridState.indexAtNearest(pointer, currentIndexAt)
                            if (index != null && index != lastIndex) {
                                lastIndex = index
                                emitRange(index)
                            }
                        }
                    }
                }
            }

            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)

                    // 第二根手指：Compose 的 scrollable 只跟踪按下时的第一根手指，
                    // 所以在这里自己滚动。事件全部消费掉，避免下面的格子误触。
                    var secondaryDy = 0f
                    event.changes.forEach { change ->
                        if (change.id == down.id) return@forEach
                        if (change.pressed && change.position != change.previousPosition) {
                            secondaryDy += change.position.y - change.previousPosition.y
                        }
                        change.consume()
                    }
                    if (secondaryDy != 0f) {
                        gridState.dispatchRawDelta(-secondaryDy)
                        val index = gridState.indexAtNearest(pointer, currentIndexAt)
                        if (index != null && index != lastIndex) {
                            lastIndex = index
                            emitRange(index)
                        }
                    }

                    val primary = event.changes.firstOrNull { it.id == down.id } ?: break
                    primary.consume()
                    if (!primary.pressed) break
                    pointer = primary.position
                    velocity = gridState.edgeScrollVelocity(pointer, maxScrollPxPerSecond)
                    val index = gridState.indexAtNearest(pointer, currentIndexAt)
                    if (index != null && index != lastIndex) {
                        lastIndex = index
                        emitRange(index)
                    }
                }
            } finally {
                autoScroll.cancel()
                velocity = 0f
                currentOnDragState.value(false)
            }
        }
    }
}

/** 精确命中一个可选格子（长按起点用；落在标题或间隙上不启动拖动选择）。 */
private fun LazyGridState.indexAtExact(position: Offset, indexAt: (Any) -> Int?): Int? {
    layoutInfo.visibleItemsInfo.forEach { item ->
        val key = item.key ?: return@forEach
        val index = indexAt(key) ?: return@forEach
        val left = item.offset.x.toFloat()
        val top = item.offset.y.toFloat()
        if (position.x >= left && position.x <= left + item.size.width &&
            position.y >= top && position.y <= top + item.size.height
        ) {
            return index
        }
    }
    return null
}

/**
 * 拖动时找最近的格子：手指滑到顶栏/底部导航条上时，坐标会落到网格外，
 * 先夹到可视区域内，再取最近的格子，保证边缘自动滚动期间仍能继续选择。
 */
private fun LazyGridState.indexAtNearest(position: Offset, indexAt: (Any) -> Int?): Int? {
    val info = layoutInfo
    val maxX = (info.viewportSize.width - 1).coerceAtLeast(0).toFloat()
    val maxY = (info.viewportSize.height - 1).coerceAtLeast(0).toFloat()
    val x = position.x.coerceIn(0f, maxX)
    val y = position.y.coerceIn(0f, maxY)
    var best: Int? = null
    var bestDistance = Float.MAX_VALUE
    info.visibleItemsInfo.forEach { item ->
        val key = item.key ?: return@forEach
        val index = indexAt(key) ?: return@forEach
        val left = item.offset.x.toFloat()
        val top = item.offset.y.toFloat()
        val right = left + item.size.width
        val bottom = top + item.size.height
        if (x in left..right && y in top..bottom) return index
        val dx = when {
            x < left -> left - x
            x > right -> x - right
            else -> 0f
        }
        val dy = when {
            y < top -> top - y
            y > bottom -> y - bottom
            else -> 0f
        }
        val distance = dx * dx + dy * dy
        if (distance < bestDistance) {
            bestDistance = distance
            best = index
        }
    }
    return best
}

/** 手指进入上下 16% 区域时的自动滚动速度（px/s，负值向上）。 */
private fun LazyGridState.edgeScrollVelocity(position: Offset, maxSpeed: Float): Float {
    val height = layoutInfo.viewportSize.height.toFloat()
    if (height <= 0f) return 0f
    val band = height * 0.16f
    return when {
        position.y < band ->
            -maxSpeed * ((band - position.y) / band).coerceIn(0f, 1f)

        position.y > height - band ->
            maxSpeed * ((position.y - (height - band)) / band).coerceIn(0f, 1f)

        else -> 0f
    }
}

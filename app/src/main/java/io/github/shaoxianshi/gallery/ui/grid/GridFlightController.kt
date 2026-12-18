package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * 切档过渡的状态机。对应桌面端 `TransitionMixin`：
 * 逻辑几何立即切到新列数，画面由 overlay 按旧/新两套布局逐帧插值。
 *
 * **只做状态与数学，不画东西**；画面在 [GridFlightOverlay]。
 */
@Stable
class GridFlightController(
    private val gridState: LazyGridState,
    /** 这一份模型就是这个控制器的全部内容边界；模型换了，控制器也必须换。 */
    val model: GridModel,
    private val density: Density,
    private val scope: CoroutineScope,
) {
    var flight by mutableStateOf<GridFlight?>(null)
        private set
    var hidden by mutableStateOf(false)
        private set
    var animating by mutableStateOf(false)
        private set

    val progress = Animatable(1f)

    /** 当前这趟过渡的任务；取消/落位时必须真的停掉，否则旧任务会把 overlay 又画回来。 */
    private var job: Job? = null
    private var generation = 0

    private val spacingPx = with(density) { 4.dp.toPx() }
    private val paddingPx = with(density) { 12.dp.toPx() }
    private val fallbackHeaderPx = with(density) { 36.dp.toPx() }
    /** 条目里有没有分区标题；避免每次求布局时都扫一遍整个库。 */
    private val hasHeaders = model.entries.any { it.photo == null }
    /** 首次量到真实标题高度后记住，标题滚出视野时不要退回可能不同的估算值。 */
    private var measuredHeaderPx: Float? = null

    private data class LayoutKey(
        val columns: Int,
        val cell: Int,
        val header: Int,
        val viewportWidth: Int,
    )

    private var layoutKey: LayoutKey? = null
    private var layoutCache: GridLayoutModel? = null

    private data class Snapshot(
        val layout: GridLayoutModel,
        val actual: Map<Any, GridRect>,
        val origin: Offset,
        val viewportHeight: Float,
        val fraction: Float,
    )

    private fun layoutFor(
        columns: Int,
        viewportWidth: Int,
    ): GridLayoutModel {
        val info = gridState.layoutInfo
        val cell = info.visibleItemsInfo
            .firstOrNull { !gridIsHeaderKey(it.key) }
            ?.size?.width?.toFloat()
            ?.takeIf { it > 0f }
            ?: gridPhotoCell(viewportWidth, columns, spacingPx, paddingPx)
        val visibleHeader = info.visibleItemsInfo
            .firstOrNull { gridIsHeaderKey(it.key) }
            ?.size?.height?.toFloat()
            ?.takeIf { it > 0f }
        if (visibleHeader != null) measuredHeaderPx = visibleHeader
        val header = when {
            !hasHeaders -> 0f
            visibleHeader != null -> visibleHeader
            else -> measuredHeaderPx ?: fallbackHeaderPx
        }
        val key = LayoutKey(
            columns = columns,
            cell = cell.roundToInt(),
            header = header.roundToInt(),
            viewportWidth = viewportWidth,
        )
        if (key == layoutKey) {
            layoutCache?.let { return it }
        }
        val layout = buildGridLayout(
            entries = model.entries,
            columns = columns,
            cell = cell,
            header = header,
            spacing = spacingPx,
            padding = paddingPx,
            contentWidth = viewportWidth - paddingPx * 2f,
        )
        layoutKey = key
        layoutCache = layout
        return layout
    }

    private fun snapshot(
        columns: Int,
        viewportWidth: Int,
        viewportHeight: Int,
    ): Snapshot {
        val layout = layoutFor(columns, viewportWidth)
        val actual = gridState.layoutInfo.visibleItemsInfo.associate { item ->
            (item.key ?: item.index) to GridRect(
                x = item.offset.x.toFloat(),
                y = item.offset.y.toFloat(),
                width = item.size.width.toFloat(),
                height = item.size.height.toFloat(),
            )
        }
        val origin = actual.entries.firstNotNullOfOrNull { (key, rect) ->
            layout.positions[key]?.let { position ->
                Offset(rect.x - position.x, rect.y - position.y)
            }
        } ?: Offset.Zero
        val viewport = viewportHeight.toFloat().coerceAtLeast(1f)
        val maxScroll = (layout.contentHeight - viewport).coerceAtLeast(0f)
        val scroll = (-paddingPx - origin.y).coerceAtLeast(0f)
        val fraction = if (maxScroll > 0f) {
            (scroll / maxScroll).coerceIn(0f, 1f)
        } else {
            0f
        }
        return Snapshot(layout, actual, origin, viewport, fraction)
    }

    private fun buildFlight(
        old: Snapshot,
        new: Snapshot,
        thumbnailEdge: Int,
    ): GridFlight {
        val viewport = new.viewportHeight
        val margin = viewport
        val items = model.entries.mapNotNull { entry ->
            val oldPosition = old.layout.positions[entry.key] ?: return@mapNotNull null
            val newPosition = new.layout.positions[entry.key] ?: return@mapNotNull null
            // LazyGrid 的 item offset 从内容区左上角算起，不含 contentPadding；
            // overlay 画在网格 Box 里，要把 12dp 的 padding 加回去。
            val oldRect = (old.actual[entry.key]
                ?: oldPosition.offsetBy(old.origin.x, old.origin.y))
                .offsetBy(paddingPx, paddingPx)
            val newRect = (new.actual[entry.key]
                ?: newPosition.offsetBy(new.origin.x, new.origin.y))
                .offsetBy(paddingPx, paddingPx)
            if (
                !oldRect.intersectsViewport(viewport, margin) &&
                !newRect.intersectsViewport(viewport, margin)
            ) {
                return@mapNotNull null
            }
            GridFlightItem(entry, oldRect, newRect)
        }
        return GridFlight(
            items = items,
            oldFraction = old.fraction,
            newFraction = new.fraction,
            oldContentHeight = old.layout.contentHeight,
            newContentHeight = new.layout.contentHeight,
            thumbnailEdge = thumbnailEdge,
        )
    }

    fun start(
        columns: Int,
        targetColumns: Int,
        thumbnailEdge: Int,
        onColumnsChange: (Int) -> Unit,
        durationMs: Int = 160,
    ) {
        if (animating || columns == targetColumns || targetColumns !in 2..6) return
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return
        val old = snapshot(
            columns = columns,
            viewportWidth = info.viewportSize.width,
            viewportHeight = info.viewportSize.height,
        )
        // 先在旧布局上占住画面：列数还没改，overlay 已经盖住网格，第一帧不会闪到新位置。
        // 先放 overlay 再隐藏网格：两者分两帧生效时也不会出现“网格没了、画面还没来”的空帧。
        flight = buildFlight(old, old, thumbnailEdge)
        hidden = true
        animating = true
        onColumnsChange(targetColumns)
        val oldSignature = info.visibleItemsInfo.map {
            Triple(it.key, it.offset, it.size)
        }
        val run = ++generation
        job?.cancel()
        job = scope.launch {
            try {
                // 只等一帧不够：列数变化后的 layoutInfo 可能还是旧的一帧。等到可见项
                // 的 key/offset/size 真的变了，再拿新几何；否则 overlay 会拿旧格子尺寸去算新位置。
                val nextInfo = withTimeoutOrNull(600L) {
                    snapshotFlow {
                        val current = gridState.layoutInfo
                        current.visibleItemsInfo.map { Triple(it.key, it.offset, it.size) }
                    }.first { signature ->
                        signature.isNotEmpty() && signature != oldSignature
                    }
                    gridState.layoutInfo
                } ?: gridState.layoutInfo
                withFrameNanos { }
                if (run != generation || nextInfo.visibleItemsInfo.isEmpty()) return@launch
                val new = snapshot(
                    columns = targetColumns,
                    viewportWidth = nextInfo.viewportSize.width,
                    viewportHeight = nextInfo.viewportSize.height,
                )
                val full = buildFlight(old, new, thumbnailEdge)
                progress.snapTo(0f)
                flight = full
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMs,
                        easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f),
                    ),
                )
            } finally {
                // 只有仍然是这一趟时才落位；被 cancel/新过渡替代时不能碰新状态。
                if (run == generation) {
                    // 先恢复网格再撤 overlay：t=1 时两者位置一致，不会闪出中间帧。
                    hidden = false
                    flight = null
                    animating = false
                    job = null
                }
            }
        }
    }

    fun cancel() {
        generation++
        job?.cancel()
        job = null
        hidden = false
        flight = null
        animating = false
    }

    fun currentProgress(columns: Int): Float {
        val current = flight
        if (current != null) {
            val t = progress.value
            return current.oldFraction + (current.newFraction - current.oldFraction) * t
        }
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return 0f
        // 非过渡期每帧只要进度：直接换算首个可见项，不构造全部可见项映射。
        val layout = layoutFor(
            columns = columns,
            viewportWidth = info.viewportSize.width,
        )
        val item = info.visibleItemsInfo.firstOrNull { layout.positions.containsKey(it.key) }
            ?: return 0f
        val position = layout.positions[item.key] ?: return 0f
        val originY = item.offset.y.toFloat() - position.y
        val viewport = info.viewportSize.height.toFloat().coerceAtLeast(1f)
        val maxScroll = (layout.contentHeight - viewport).coerceAtLeast(0f)
        val scroll = (-paddingPx - originY).coerceAtLeast(0f)
        return if (maxScroll > 0f) {
            (scroll / maxScroll).coerceIn(0f, 1f)
        } else {
            0f
        }
    }

    fun currentContentHeight(columns: Int): Float {
        val current = flight
        if (current != null) {
            val t = progress.value
            return current.oldContentHeight +
                (current.newContentHeight - current.oldContentHeight) * t
        }
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return 0f
        return layoutFor(
            columns = columns,
            viewportWidth = info.viewportSize.width,
        ).contentHeight
    }

    /** 把滚动条进度换算成目标条目，供拖动时直接定位而不是逐行量过去。 */
    fun scrollTarget(columns: Int, progress: Float): Pair<Int, Int>? {
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return null
        val layout = layoutFor(
            columns = columns,
            viewportWidth = info.viewportSize.width,
        )
        return gridScrollTarget(
            entries = model.entries,
            positions = layout.positions,
            contentHeight = layout.contentHeight,
            viewportHeight = info.viewportSize.height.toFloat(),
            progress = progress,
        )
    }
}

@Composable
fun rememberGridFlightController(
    gridState: LazyGridState,
    model: GridModel,
): GridFlightController {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val controller = remember(gridState, density, model) {
        GridFlightController(gridState, model, density, scope)
    }
    DisposableEffect(controller) {
        onDispose { controller.cancel() }
    }
    return controller
}

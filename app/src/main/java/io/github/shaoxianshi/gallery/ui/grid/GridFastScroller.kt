package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

/** 快速滚动条的气泡内容；[month] 为 null 表示日期分组只到年。 */
data class ScrubberLabel(val year: Int, val month: Int? = null)

/** 指针事件比帧还密时，先把拖动量攒起来，每帧只滚动一次。 */
private class ScrubberDragAccumulator {
    var pendingDelta = 0f
    var targetProgress = 0f

    fun consume(): Float {
        val delta = pendingDelta
        pendingDelta = 0f
        return delta
    }
}

/**
 * 网格右侧的拖动条。位置用**像素滚动比例**，不是 itemIndex / lastIndex：
 * 前者每滚一个像素都连续，后者一格一跳；内容不满一页时比例固定为 0，滑块在最上面。
 *
 * 拖动时把手指在轨道上的位移换算成滚动进度，每帧只应用一次；进度由外部映射成
 * LazyGrid 的 (itemIndex, scrollOffset) 后直接 requestScrollToItem 定位。
 * 不按像素 dispatchRawDelta 跨大段距离：那会让 LazyGrid 从当前首项逐行量到目标，
 * 中间几千项都被组合/测量一遍，主线程一次卡几百毫秒。
 * 滑块长度按“视口高 / 内容高”缩放；过渡期间由外部把 progress 与 contentHeight 做插值。
 *
 * 组合阶段**不读** `LazyGridState.layoutInfo`：它在每次测量时都会被替换成新实例，
 * 在组合里读会让这个组件每滚一帧重组一次（连带 BoxWithConstraints 子组合）。
 * 这里把进度和滑块位置都放进绘制/布局阶段，滚动时只重绘，不重组。
 */
@Composable
fun GridFastScroller(
    labels: List<ScrubberLabel?>,
    state: LazyGridState,
    progressProvider: () -> Float,
    contentHeightProvider: () -> Float,
    scrollTargetProvider: (Float) -> Pair<Int, Int>?,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var bubble by remember { mutableStateOf<ScrubberLabel?>(null) }
    var trackPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val minThumbPx = with(density) { 28.dp.toPx() }
    val thumbWidthPx = with(density) { 6.dp.toPx() }
    val thumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    // 标签列表与条目一一对应（照片几张就有几千项）。拖动时每次指针事件都查标签，
    // 先用下标 + 二分定位非空标签，避免 drop(start) 复制大列表造成卡顿。
    val labelIndices = remember(labels) {
        labels.indices.filter { labels[it] != null }
    }

    fun labelAt(index: Int): ScrubberLabel? {
        if (labelIndices.isEmpty()) return null
        val start = index.coerceIn(0, labels.lastIndex)
        var lo = 0
        var hi = labelIndices.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (labelIndices[mid] < start) lo = mid + 1 else hi = mid
        }
        val resolved = if (lo < labelIndices.size) {
            labelIndices[lo]
        } else {
            labelIndices.last()
        }
        return labels[resolved]
    }

    /** 与绘制阶段同一套几何，拖动时换算像素用。 */
    fun metrics(trackPx: Float): Triple<Float, Float, Float> {
        val viewport = state.layoutInfo.viewportSize.height.toFloat().coerceAtLeast(1f)
        val contentPx = contentHeightProvider()
        val progress = progressProvider().coerceIn(0f, 1f)
        val thumbPx = if (contentPx <= viewport || contentPx <= 0f) {
            minThumbPx.coerceAtMost(trackPx)
        } else {
            (trackPx * viewport / contentPx).coerceIn(minThumbPx, trackPx)
        }
        return Triple(progress, thumbPx, (trackPx - thumbPx) * progress)
    }

    val dragAccumulator = remember { ScrubberDragAccumulator() }
    val latestProgress = rememberUpdatedState(progressProvider)
    val latestContentHeight = rememberUpdatedState(contentHeightProvider)
    val latestScrollTarget = rememberUpdatedState(scrollTargetProvider)
    val latestLabelAt = rememberUpdatedState(::labelAt)
    // 每帧只按最新拖动量更新一次目标进度。不能按像素 dispatchRawDelta：
    // LazyGrid 会从当前首项逐行量到目标，跨几千项时一次要几百毫秒；
    // 这里把目标进度换算成 (条目下标, 行内偏移) 后直接 requestScrollToItem。
    val applyDragDelta: (Float) -> Unit = { dragAmount ->
        val trackHeight = trackPx.coerceAtLeast(1f)
        val viewport = state.layoutInfo.viewportSize.height
            .toFloat().coerceAtLeast(1f)
        val contentPx = latestContentHeight.value()
        val thumbPx = if (contentPx <= viewport || contentPx <= 0f) {
            minThumbPx.coerceAtMost(trackHeight)
        } else {
            (trackHeight * viewport / contentPx).coerceIn(minThumbPx, trackHeight)
        }
        val maxScroll = (contentPx - viewport).coerceAtLeast(0f)
        if (maxScroll > 0f) {
            val travel = (trackHeight - thumbPx).coerceAtLeast(1f)
            dragAccumulator.targetProgress = (
                dragAccumulator.targetProgress + dragAmount / travel
            ).coerceIn(0f, 1f)
            val target = latestScrollTarget.value(dragAccumulator.targetProgress)
            if (target != null) {
                state.requestScrollToItem(target.first, target.second)
                bubble = latestLabelAt.value(target.first)
            }
        }
    }
    val latestApplyDragDelta = rememberUpdatedState(applyDragDelta)

    LaunchedEffect(dragging) {
        if (!dragging) return@LaunchedEffect
        while (isActive) {
            val delta = dragAccumulator.consume()
            if (delta != 0f) latestApplyDragDelta.value(delta)
            withFrameNanos { }
        }
    }

    Box(
        modifier = modifier.onSizeChanged {
            trackPx = it.height.toFloat()
        },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(28.dp)
                .drawBehind {
                    val (progress, thumbPx, thumbTop) = metrics(size.height)
                    drawRoundRect(
                        color = thumbColor,
                        topLeft = Offset(
                            x = size.width - thumbWidthPx,
                            y = thumbTop,
                        ),
                        size = Size(thumbWidthPx, thumbPx),
                        cornerRadius = CornerRadius(thumbWidthPx / 2f),
                    )
                }
                .pointerInput(labels) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragAccumulator.pendingDelta = 0f
                            dragAccumulator.targetProgress =
                                latestProgress.value().coerceIn(0f, 1f)
                            dragging = true
                            bubble = latestLabelAt.value(state.firstVisibleItemIndex)
                        },
                        onDragEnd = {
                            val delta = dragAccumulator.consume()
                            if (delta != 0f) latestApplyDragDelta.value(delta)
                            dragging = false
                            bubble = null
                        },
                        onDragCancel = {
                            dragAccumulator.pendingDelta = 0f
                            dragging = false
                            bubble = null
                        },
                        onVerticalDrag = { _, dragAmount ->
                            dragAccumulator.pendingDelta += dragAmount
                        },
                    )
                },
        )
        bubble?.takeIf { dragging }?.let { shown ->
            // 整块和轨道同高，气泡位置在布局阶段读进度：拖动时只重新布局，不重组轨道。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset {
                        val (_, _, thumbTop) = metrics(trackPx)
                        IntOffset(0, (thumbTop - 60.dp.toPx()).coerceAtLeast(0f).roundToInt())
                    },
                contentAlignment = Alignment.TopEnd,
            ) {
                Card(modifier = Modifier.padding(end = 14.dp)) {
                    Text(
                        text = shown.month?.let {
                            stringResource(R.string.scrubber_month, shown.year, it)
                        } ?: stringResource(R.string.scrubber_year, shown.year),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

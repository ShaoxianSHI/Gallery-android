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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import kotlin.math.roundToInt

/** 快速滚动条的气泡内容；[month] 为 null 表示日期分组只到年。 */
data class ScrubberLabel(val year: Int, val month: Int? = null)

/**
 * 网格右侧的拖动条。位置用**像素滚动比例**，不是 itemIndex / lastIndex：
 * 前者每滚一个像素都连续，后者一格一跳；内容不满一页时比例固定为 0，滑块在最上面。
 *
 * 拖动时按滑块可移动距离换算成滚动像素，直接 dispatchRawDelta，
 * 不再 scrollToItem(index)，所以照片和分组卡片都是一像素一像素地移动。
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
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var bubble by remember { mutableStateOf<ScrubberLabel?>(null) }
    var trackPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val minThumbPx = with(density) { 28.dp.toPx() }
    val thumbWidthPx = with(density) { 6.dp.toPx() }
    val thumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)

    fun labelAt(index: Int): ScrubberLabel? {
        if (labels.isEmpty()) return null
        val start = index.coerceIn(0, labels.lastIndex)
        return labels.drop(start).firstOrNull { it != null }
            ?: labels.take(start + 1).lastOrNull { it != null }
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
                .pointerInput(labels.size) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragging = true
                            bubble = labelAt(state.firstVisibleItemIndex)
                        },
                        onDragEnd = {
                            dragging = false
                            bubble = null
                        },
                        onDragCancel = {
                            dragging = false
                            bubble = null
                        },
                        onVerticalDrag = { _, dragAmount ->
                            val trackPx = size.height.toFloat().coerceAtLeast(1f)
                            val (_, thumbPx, _) = metrics(trackPx)
                            val viewport = state.layoutInfo.viewportSize.height
                                .toFloat().coerceAtLeast(1f)
                            val maxScroll = (contentHeightProvider() - viewport)
                                .coerceAtLeast(0f)
                            val travel = (trackPx - thumbPx).coerceAtLeast(1f)
                            if (maxScroll > 0f) {
                                state.dispatchRawDelta(dragAmount * maxScroll / travel)
                            }
                            bubble = labelAt(state.firstVisibleItemIndex)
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

package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R

/**
 * 网格右侧的拖动条。位置用**像素滚动比例**，不是 itemIndex / lastIndex：
 * 前者每滚一个像素都连续，后者一格一跳；内容不满一页时比例固定为 0，滑块在最上面。
 *
 * 拖动时按滑块可移动距离换算成滚动像素，直接 dispatchRawDelta，
 * 不再 scrollToItem(index)，所以照片和分组卡片都是一像素一像素地移动。
 * 滑块长度按“视口高 / 内容高”缩放；过渡期间由外部把 progress 与 contentHeight 做插值。
 */
@Composable
fun GridFastScroller(
    labels: List<Pair<Int, Int>?>,
    state: LazyGridState,
    progressProvider: () -> Float,
    contentHeightProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var bubble by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val trackPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val viewportPx = state.layoutInfo.viewportSize.height.toFloat().coerceAtLeast(1f)
        val minThumbPx = with(density) { 28.dp.toPx() }
        val progress = progressProvider().coerceIn(0f, 1f)
        val contentPx = contentHeightProvider()
        val thumbPx = if (contentPx <= viewportPx || contentPx <= 0f) {
            minThumbPx.coerceAtMost(trackPx)
        } else {
            (trackPx * viewportPx / contentPx).coerceIn(minThumbPx, trackPx)
        }
        val thumbTop = (trackPx - thumbPx) * progress

        fun labelAt(index: Int): Pair<Int, Int>? {
            if (labels.isEmpty()) return null
            val start = index.coerceIn(0, labels.lastIndex)
            return labels.drop(start).firstOrNull { it != null }
                ?: labels.take(start + 1).lastOrNull { it != null }
        }

        fun scrollByDrag(dragPx: Float) {
            val height = contentHeightProvider()
            val viewport = state.layoutInfo.viewportSize.height.toFloat().coerceAtLeast(1f)
            val maxScroll = (height - viewport).coerceAtLeast(0f)
            val travel = (trackPx - thumbPx).coerceAtLeast(1f)
            if (maxScroll <= 0f) return
            state.dispatchRawDelta(dragPx * maxScroll / travel)
            bubble = labelAt(state.firstVisibleItemIndex)
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(6.dp)
                .height(with(density) { thumbPx.toDp() })
                .offset(y = with(density) { thumbTop.toDp() })
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
        )
        bubble?.takeIf { dragging }?.let { shown ->
            Card(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(
                        y = with(density) {
                            (thumbTop - 60.dp.toPx()).coerceAtLeast(0f).toDp()
                        },
                    )
                    .padding(end = 14.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.scrubber_month,
                        shown.first,
                        shown.second,
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(28.dp)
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
                            scrollByDrag(dragAmount)
                        },
                    )
                },
        )
    }
}

package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.ui.components.PhotoTile

/**
 * 切档过渡的绘制层：按第 t 帧的矩形摆每一格。
 *
 * 逻辑网格在过渡期间被隐藏；这一层从旧位置飞到新位置，覆盖旧/新两端的可见区，
 * 所以缩小时原本在视口外的照片也有旧位置可飞。触摸先取消过渡，避免“画在这里、点在那里”。
 */
@Composable
fun GridFlightOverlay(
    flight: GridFlight?,
    progress: Animatable<Float, AnimationVector1D>,
    imageLoader: ImageLoader,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    mosaic: Boolean = false,
) {
    if (flight == null) return
    val density = LocalDensity.current
    Box(
        modifier = modifier
            .clipToBounds()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onCancel()
                }
            },
    ) {
        flight.items.forEach { item ->
            key(item.entry.key) {
                val old = item.oldRect
                val new = item.newRect
                // 以旧矩形为底，在绘制阶段用 graphicsLayer 平移 / 缩放。
                // 这样动画每帧只更新图层，不再重新测量每个格子，也不会因为
                // 逐帧改 offset / size 的取整让照片轻微跳动。
                val baseWidth = old.width.coerceAtLeast(1f)
                val baseHeight = old.height.coerceAtLeast(1f)
                Box(
                    modifier = Modifier
                        .size(
                            width = with(density) { baseWidth.toDp() },
                            height = with(density) { baseHeight.toDp() },
                        )
                        .graphicsLayer {
                            val t = progress.value.coerceIn(0f, 1f)
                            translationX = old.x + (new.x - old.x) * t
                            translationY = old.y + (new.y - old.y) * t
                            scaleX = (old.width + (new.width - old.width) * t) / baseWidth
                            scaleY = (old.height + (new.height - old.height) * t) / baseHeight
                            transformOrigin = TransformOrigin(0f, 0f)
                        },
                ) {
                    val title = item.entry.headerTitle
                    if (item.entry.photo != null) {
                        PhotoTile(
                            photo = item.entry.photo,
                            imageLoader = imageLoader,
                            onClick = {},
                            thumbnailEdge = flight.thumbnailEdge,
                            mosaic = mosaic,
                            modifier = Modifier.matchParentSize(),
                        )
                    } else if (title != null) {
                        GridHeaderText(
                            title = title,
                            kind = item.entry.headerKind,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
            }
        }
    }
}

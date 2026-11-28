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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import kotlin.math.abs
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
                // 高度几乎没变的行通常只是 span 取整差了一两像素；
                // 这类行整行都不做缩放，避免特别明显的横向轻微缩放。
                val widthDelta = new.width - old.width
                val heightDelta = new.height - old.height
                val snapScale = abs(heightDelta) < 1f && abs(widthDelta) < 3f
                // 马赛克正常格子的宽高比始终等于照片比例；这类格子只按高度
                // 等比缩放，避免 span 取整让宽度单独动一下，看起来像横向抖动。
                val oldRatio = old.width / old.height.coerceAtLeast(1f)
                val newRatio = new.width / new.height.coerceAtLeast(1f)
                val uniformScale = abs(newRatio - oldRatio) < 0.005f
                val hasPhoto = item.entry.photo != null
                val cornerPx = with(density) { 8.dp.toPx() }
                Box(
                    modifier = Modifier
                        .size(
                            width = with(density) { baseWidth.toDp() },
                            height = with(density) { baseHeight.toDp() },
                        )
                        .graphicsLayer {
                            val t = progress.value.coerceIn(0f, 1f)
                            translationX = old.x +
                                if (snapScale || abs(new.x - old.x) < 1f) {
                                    0f
                                } else {
                                    (new.x - old.x) * t
                                }
                            translationY = old.y +
                                if (abs(new.y - old.y) < 1f) 0f else (new.y - old.y) * t
                            val heightScale = if (snapScale || abs(heightDelta) < 1f) {
                                1f
                            } else {
                                (old.height + heightDelta * t) / baseHeight
                            }
                            scaleX = if (uniformScale) {
                                heightScale
                            } else if (snapScale) {
                                1f
                            } else {
                                (old.width + widthDelta * t) / baseWidth
                            }
                            scaleY = heightScale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .then(
                            if (hasPhoto) {
                                Modifier.drawWithContent {
                                    val t = progress.value.coerceIn(0f, 1f)
                                    val scaleY = if (snapScale || abs(heightDelta) < 1f) {
                                        1f
                                    } else {
                                        (old.height + heightDelta * t) / baseHeight
                                    }
                                    // 图层会按 scaleY 放大；这里反算基准圆角，
                                    // 落位时看起来仍然是 8dp，不会突然变尖。
                                    val radius = cornerPx / scaleY.coerceAtLeast(0.01f)
                                    val path = Path().apply {
                                        addRoundRect(
                                            RoundRect(
                                                left = 0f,
                                                top = 0f,
                                                right = size.width,
                                                bottom = size.height,
                                                cornerRadius = CornerRadius(radius),
                                            ),
                                        )
                                    }
                                    clipPath(path) { this@drawWithContent.drawContent() }
                                }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    val title = item.entry.headerTitle
                    if (item.entry.photo != null) {
                        PhotoTile(
                            photo = item.entry.photo,
                            imageLoader = imageLoader,
                            onClick = {},
                            thumbnailEdge = flight.thumbnailEdge,
                            mosaic = mosaic,
                            clip = false,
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

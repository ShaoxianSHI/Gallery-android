package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.ui.components.PhotoTile
import kotlin.math.roundToInt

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
    val t = progress.value.coerceIn(0f, 1f)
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
                val x = old.x + (new.x - old.x) * t
                val y = old.y + (new.y - old.y) * t
                val width = old.width + (new.width - old.width) * t
                val height = old.height + (new.height - old.height) * t
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                        .size(
                            width = with(density) { width.toDp() },
                            height = with(density) { height.toDp() },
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

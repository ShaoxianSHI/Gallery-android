package io.github.shaoxianshi.gallery.ui.screens

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import kotlinx.coroutines.Job
import kotlin.math.abs
import kotlinx.coroutines.launch


/**
 * 不消费事件的单击检测：交给大图/视频子视图继续处理缩放和拖动，
 * 只利用 Initial pass 判断“按下后没有移动就抬起”。
 */
internal fun Modifier.detectTapPassThrough(onTap: () -> Unit): Modifier = pointerInput(onTap) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var moved = false
        var released = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach { change ->
                if (change.positionChange().getDistance() > viewConfiguration.touchSlop) {
                    moved = true
                }
                if (!change.pressed) released = true
            }
        } while (event.changes.any { it.pressed })
        if (released && !moved) onTap()
    }
}

@Composable
internal fun SubsamplingImage(
    photo: ScannedPhoto,
    onTap: (() -> Unit)? = null,
) {
    AndroidView(
        factory = { context ->
            android.util.Log.d(
                "Gallery",
                "subsampling: ${photo.name} (${photo.width}x${photo.height})",
            )
            SubsamplingScaleImageView(context).apply {
                setImage(ImageSource.uri(photo.uri))
                setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE)
                setDoubleTapZoomScale(2f)
                setPanLimit(SubsamplingScaleImageView.PAN_LIMIT_INSIDE)
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .then(if (onTap == null) Modifier else Modifier.detectTapPassThrough(onTap)),
    )
}

internal fun isHuge(photo: ScannedPhoto): Boolean {
    val pixels = (photo.width ?: 0).toLong() * (photo.height ?: 0)
    return pixels > 20_000_000L || photo.size > 15L * 1024 * 1024
}

@Composable
internal fun ZoomableImage(
    photo: ScannedPhoto,
    imageLoader: ImageLoader,
    onDismiss: (() -> Unit)? = null,
    onTap: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var settleJob by remember(photo.uri) { mutableStateOf<Job?>(null) }
    var scale by remember(photo.uri) { mutableFloatStateOf(1f) }
    var offset by remember(photo.uri) { mutableStateOf(Offset.Zero) }
    var dragY by remember(photo.uri) { mutableFloatStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(photo.uri) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var axis = 0 // 0 未定，1 横向（交给 Pager），2 纵向
                    var ownsDismiss = false
                    var pinchSeen = false
                    var totalX = 0f
                    var totalY = 0f
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (event.changes.count { it.pressed } >= 2 || zoom != 1f) {
                            pinchSeen = true
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offset += pan
                            } else {
                                offset = Offset.Zero
                            }
                            event.changes.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                            continue
                        }
                        if (scale > 1f) {
                            // 放大后单指拖动是平移；消费掉，避免翻页或切信息页。
                            offset += pan
                            event.changes.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                            continue
                        }
                        if (pinchSeen) continue
                        totalX += pan.x
                        totalY += pan.y
                        if (axis == 0 &&
                            (abs(totalX) > viewConfiguration.touchSlop ||
                                abs(totalY) > viewConfiguration.touchSlop)
                        ) {
                            axis = if (abs(totalX) > abs(totalY)) 1 else 2
                            // 只有“一开始就向下”的纵向手势才接管为关闭手势；
                            // 向上留给外层纵向 Pager 打开信息页。
                            ownsDismiss = axis == 2 && totalY > 0f
                        }
                        if (axis == 2 && ownsDismiss) {
                            // 关闭手势从 0 开始跟手，不允许把图片往上推。
                            if (pan.y > 0f) {
                                settleJob?.cancel()
                                dragY = (dragY + pan.y).coerceAtLeast(0f)
                            }
                            event.changes.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                        }
                    } while (true)

                    if (dragY > 0f) {
                        settleJob?.cancel()
                        settleJob = scope.launch {
                            if (dragY > 140f) {
                                dragY = 0f
                                onDismiss?.invoke()
                            } else {
                                animate(
                                    initialValue = dragY,
                                    targetValue = 0f,
                                    animationSpec = tween<Float>(180),
                                ) { value, _ -> dragY = value }
                            }
                        }
                    }
                }
            }
            .pointerInput(photo.uri) {
                detectTapGestures(
                    onTap = { onTap?.invoke() },
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    },
                )
            },
    ) {
        AsyncImage(
            model = photo.uri,
            imageLoader = imageLoader,
            contentDescription = photo.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y + dragY,
                ),
        )
    }
}

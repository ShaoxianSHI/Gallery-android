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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlinx.coroutines.isActive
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
    onSwipeToPrevious: (() -> Unit)? = null,
    onSwipeToNext: (() -> Unit)? = null,
    onSwipeToInfo: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var settleJob by remember(photo.uri) { mutableStateOf<Job?>(null) }
    var flingJob by remember(photo.uri) { mutableStateOf<Job?>(null) }
    var scale by remember(photo.uri) { mutableFloatStateOf(1f) }
    var offset by remember(photo.uri) { mutableStateOf(Offset.Zero) }
    var dragY by remember(photo.uri) { mutableFloatStateOf(0f) }
    var viewport by remember(photo.uri) { mutableStateOf(IntSize.Zero) }

    fun maxOffsetFor(currentScale: Float): Offset {
        val viewWidth = viewport.width.toFloat()
        val viewHeight = viewport.height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f) return Offset.Zero
        val photoWidth = photo.width?.toFloat()
        val photoHeight = photo.height?.toFloat()
        if (photoWidth == null || photoHeight == null || photoWidth <= 0f || photoHeight <= 0f) {
            return Offset(
                x = ((currentScale - 1f) * viewWidth / 2f).coerceAtLeast(0f),
                y = ((currentScale - 1f) * viewHeight / 2f).coerceAtLeast(0f),
            )
        }
        val fit = min(viewWidth / photoWidth, viewHeight / photoHeight)
        val contentWidth = photoWidth * fit * currentScale
        val contentHeight = photoHeight * fit * currentScale
        return Offset(
            x = ((contentWidth - viewWidth) / 2f).coerceAtLeast(0f),
            y = ((contentHeight - viewHeight) / 2f).coerceAtLeast(0f),
        )
    }

    fun clampOffset(value: Offset, currentScale: Float = scale): Offset {
        val max = maxOffsetFor(currentScale)
        return Offset(
            x = value.x.coerceIn(-max.x, max.x),
            y = value.y.coerceIn(-max.y, max.y),
        )
    }

    fun startFling(velocity: Offset, flingScope: CoroutineScope) {
        if (scale <= 1f) return
        val max = maxOffsetFor(scale)
        if (max.x <= 0f && max.y <= 0f) return
        if (abs(velocity.x) < 10f && abs(velocity.y) < 10f) return
        flingJob?.cancel()
        flingJob = flingScope.launch {
            var velocityX = velocity.x
            var velocityY = velocity.y
            var lastFrame = withFrameNanos { it }
            while (isActive && (abs(velocityX) > 20f || abs(velocityY) > 20f)) {
                withFrameNanos { now ->
                    val dt = ((now - lastFrame) / 1_000_000_000.0)
                        .toFloat()
                        .coerceIn(0f, 0.05f)
                    lastFrame = now
                    if (dt <= 0f) return@withFrameNanos
                    val raw = Offset(
                        x = offset.x + velocityX * dt,
                        y = offset.y + velocityY * dt,
                    )
                    val next = clampOffset(raw, scale)
                    // 到边后对应轴的速度清零，惯性在边界处停住。
                    if (abs(next.x - raw.x) > 0.01f) velocityX = 0f
                    if (abs(next.y - raw.y) > 0.01f) velocityY = 0f
                    offset = next
                    // 与 exponentialDecay 同一量级的摩擦，速度按指数衰减。
                    val decay = exp(-2.52f * dt)
                    velocityX *= decay
                    velocityY *= decay
                }
            }
        }
    }

    val edgeThresholdPx = with(density) { 72.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { viewport = it }
            .pointerInput(photo.uri) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var axis = 0 // 0 未定，1 横向（交给 Pager），2 纵向
                    var ownsDismiss = false
                    var pinchSeen = false
                    var totalX = 0f
                    var totalY = 0f
                    var edgePullX = 0f
                    var edgePullY = 0f
                    var edgeHandled = false
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                        event.changes.forEach { change ->
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                        }
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (event.changes.count { it.pressed } >= 2 || zoom != 1f) {
                            pinchSeen = true
                            flingJob?.cancel()
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (scale > 1f) {
                                clampOffset(offset + pan, scale)
                            } else {
                                Offset.Zero
                            }
                            event.changes.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                            continue
                        }
                        if (scale > 1f) {
                            // 放大后单指拖动是平移；到边界后继续拖，交给横向 Pager
                            // 或纵向 Pager（上滑信息 / 下滑关闭）。
                            // 只有真正开始拖才取消惯性：在 awaitEachGesture 开头取消
                            // 会被写 flingJob 状态触发的空手势立刻取消掉。
                            flingJob?.cancel()
                            val max = maxOffsetFor(scale)
                            val atLeft = offset.x <= -max.x + 0.5f
                            val atRight = offset.x >= max.x - 0.5f
                            val atTop = max.y <= 0.5f || offset.y >= max.y - 0.5f
                            val atBottom = max.y <= 0.5f || offset.y <= -max.y + 0.5f
                            edgePullX = when {
                                pan.x > 0f && atRight -> edgePullX + pan.x
                                pan.x < 0f && atLeft -> edgePullX + pan.x
                                pan.x != 0f -> 0f
                                else -> edgePullX
                            }
                            edgePullY = when {
                                pan.y > 0f && atTop -> edgePullY + pan.y
                                pan.y < 0f && atBottom -> edgePullY + pan.y
                                pan.y != 0f -> 0f
                                else -> edgePullY
                            }
                            offset = clampOffset(offset + pan, scale)
                            if (!edgeHandled) {
                                val horizontalAction = if (edgePullX > 0f) {
                                    onSwipeToPrevious
                                } else {
                                    onSwipeToNext
                                }
                                val verticalAction = if (edgePullY > 0f) {
                                    onDismiss
                                } else {
                                    onSwipeToInfo
                                }
                                if (horizontalAction != null &&
                                    abs(edgePullX) >= abs(edgePullY) &&
                                    abs(edgePullX) >= edgeThresholdPx
                                ) {
                                    edgeHandled = true
                                    horizontalAction()
                                } else if (verticalAction != null &&
                                    abs(edgePullY) >= edgeThresholdPx
                                ) {
                                    edgeHandled = true
                                    verticalAction()
                                }
                            }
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
                    } else if (scale > 1f && !pinchSeen && !edgeHandled) {
                        val velocity = velocityTracker.calculateVelocity()
                        startFling(Offset(velocity.x, velocity.y), scope)
                    }
                }
            }
            .pointerInput(photo.uri) {
                detectTapGestures(
                    onTap = { onTap?.invoke() },
                    onDoubleTap = {
                        flingJob?.cancel()
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                            offset = Offset.Zero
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

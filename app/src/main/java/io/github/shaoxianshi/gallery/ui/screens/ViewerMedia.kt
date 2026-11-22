package io.github.shaoxianshi.gallery.ui.screens

import io.github.shaoxianshi.gallery.R
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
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
    onInfo: (() -> Unit)? = null,
    onTap: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var dragSettleJob by remember(photo.uri) { mutableStateOf<Job?>(null) }
    var scale by remember(photo.uri) { mutableFloatStateOf(1f) }
    var offset by remember(photo.uri) { mutableStateOf(Offset.Zero) }
    var dragY by remember(photo.uri) { mutableFloatStateOf(0f) }
    var dragUp by remember(photo.uri) { mutableFloatStateOf(0f) }
    var infoHandled by remember(photo.uri) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(photo.uri) {
                val infoTrigger = viewConfiguration.touchSlop * 2f
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var axis = 0 // 0 未定，1 横向（交给 pager），2 纵向（大图手势）
                    var pinchSeen = false
                    var totalX = 0f
                    var totalY = 0f
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed == 0) break
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (pressed >= 2 || zoom != 1f) {
                            pinchSeen = true
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offset += pan
                                dragY = 0f
                                dragUp = 0f
                            }
                            event.changes.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                            continue
                        }
                        if (pinchSeen) {
                            if (scale > 1f) {
                                offset += pan
                                event.changes.forEach { change ->
                                    if (change.position != change.previousPosition) {
                                        change.consume()
                                    }
                                }
                            }
                            continue
                        }
                        totalX += pan.x
                        totalY += pan.y
                        if (axis == 0) {
                            if (abs(totalX) > viewConfiguration.touchSlop ||
                                abs(totalY) > viewConfiguration.touchSlop
                            ) {
                                axis = if (abs(totalX) > abs(totalY)) 1 else 2
                            }
                        }
                        if (axis == 2) {
                            if (pan.y >= 0f) {
                                dragSettleJob?.cancel()
                                dragUp = 0f
                                dragY = (dragY + pan.y).coerceAtLeast(0f)
                            } else {
                                dragUp = (dragUp - pan.y).coerceAtLeast(0f)
                                if (!infoHandled && dragUp > infoTrigger) {
                                    infoHandled = true
                                    onInfo?.invoke()
                                }
                            }
                            event.changes.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                        }
                    } while (true)

                    if (dragY > 0f) {
                        dragSettleJob?.cancel()
                        dragSettleJob = scope.launch {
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
                    dragUp = 0f
                    infoHandled = false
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

@Composable
private fun VideoPlayer(uri: Uri, mimeType: String) {
    val context = LocalContext.current
    val openFailed = stringResource(R.string.video_open_failed)
    var errorMessage by remember(uri) { mutableStateOf<String?>(null) }
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            addListener(
                object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        errorMessage = error.cause?.message ?: error.message
                    }
                },
            )
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        if (errorMessage == null) {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = true
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.video_playback_failed),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
                errorMessage?.let { detail ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = detail,
                        color = Color.White.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                    )
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, mimeType.ifBlank { "video/*" })
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        try {
                            context.startActivity(intent)
                        } catch (error: ActivityNotFoundException) {
                            Toast.makeText(context, openFailed, Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text(stringResource(R.string.video_open_external))
                }
            }
        }
    }
}

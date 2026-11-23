package io.github.shaoxianshi.gallery.ui.screens

import io.github.shaoxianshi.gallery.R
import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import java.util.Locale
import kotlin.math.abs


@Composable
internal fun VideoPage(
    photo: ScannedPhoto,
    showChrome: Boolean,
    onToggleChrome: () -> Unit,
    bottomReserved: Dp,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val openFailed = stringResource(R.string.video_open_failed)
    var errorMessage by remember(photo.uri) { mutableStateOf<String?>(null) }
    var positionMs by remember(photo.uri) { mutableLongStateOf(0L) }
    var durationMs by remember(photo.uri) { mutableLongStateOf(photo.durationMs ?: 0L) }
    var playing by remember(photo.uri) { mutableStateOf(true) }
    var dragging by remember(photo.uri) { mutableStateOf(false) }
    var dragValue by remember(photo.uri) { mutableFloatStateOf(0f) }
    val player = remember(photo.uri) {
        ExoPlayer.Builder(context).build().apply {
            addListener(
                object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        errorMessage = error.cause?.message ?: error.message
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        playing = isPlaying
                    }
                },
            )
            setMediaItem(MediaItem.fromUri(photo.uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    LaunchedEffect(player) {
        while (true) {
            val duration = player.duration
            if (duration > 0) durationMs = duration
            if (!dragging) {
                positionMs = player.currentPosition.coerceAtLeast(0L)
            }
            withFrameNanos { }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 视频始终按整屏居中，进度条单独覆盖在底部，不参与布局计算。
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val videoWidth = photo.width ?: 0
            val videoHeight = photo.height ?: 0
            val aspect = if (videoWidth > 0 && videoHeight > 0) {
                videoWidth.toFloat() / videoHeight
            } else {
                16f / 9f
            }
            val fittedWidth = if (maxWidth / aspect <= maxHeight) {
                maxWidth
            } else {
                maxHeight * aspect
            }
            val fittedHeight = fittedWidth / aspect
            if (errorMessage == null) {
                AndroidView(
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            this.player = player
                            useController = false
                        }
                    },
                    modifier = Modifier
                        .width(fittedWidth)
                        .height(fittedHeight),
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
                                setDataAndType(photo.uri, photo.mimeType.ifBlank { "video/*" })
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
            if (errorMessage == null) {
                // 透明手势层：单击切换信息条/操作条。
                // 上滑不消费，交给外层纵向 Pager 打开信息页；只有明确向下拖才接管为关闭手势，
                // 这样信息页打开后先下滑只会回到大图，不会直接退出。
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .pointerInput(photo.uri) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var totalX = 0f
                                var totalY = 0f
                                var axis = 0
                                var ownsDismiss = false
                                do {
                                    val event = awaitPointerEvent()
                                    if (event.changes.none { it.pressed }) break
                                    val pan = event.calculatePan()
                                    totalX += pan.x
                                    totalY += pan.y
                                    if (axis == 0 &&
                                        (abs(totalX) > viewConfiguration.touchSlop ||
                                            abs(totalY) > viewConfiguration.touchSlop)
                                    ) {
                                        axis = if (abs(totalX) > abs(totalY)) 1 else 2
                                        ownsDismiss = axis == 2 && totalY > 0f
                                    }
                                    if (axis == 2 && ownsDismiss) {
                                        event.changes.forEach { change ->
                                            if (change.position != change.previousPosition) {
                                                change.consume()
                                            }
                                        }
                                    }
                                } while (true)
                                when {
                                    axis == 0 -> onToggleChrome()
                                    ownsDismiss && totalY > 160f -> onDismiss()
                                }
                            }
                        },
                )
            }
        }
        if (showChrome && errorMessage == null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .padding(bottom = bottomReserved),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = formatPlayerTime(positionMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                )
                val duration = durationMs.coerceAtLeast(1L).toFloat()
                val sliderState = remember(duration) {
                    SliderState(value = 0f, trackRange = 0f..duration)
                }
                SideEffect {
                    sliderState.value = (if (dragging) {
                        dragValue
                    } else {
                        positionMs.toFloat()
                    }).coerceIn(0f, duration)
                }
                Slider(
                    state = sliderState,
                    onValueChange = {
                        dragging = true
                        dragValue = it
                    },
                    onValueChangeFinished = {
                        player.seekTo(dragValue.toLong())
                        positionMs = dragValue.toLong()
                        dragging = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                    ),
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                    },
                    track = { trackState ->
                        val progress = (trackState.value / duration).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.3f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .background(Color.White),
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatPlayerTime(durationMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                )
                IconButton(
                    onClick = {
                        if (player.isPlaying) {
                            player.pause()
                        } else {
                            if (player.playbackState == Player.STATE_ENDED) {
                                player.seekTo(0L)
                                positionMs = 0L
                            }
                            player.play()
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (playing) {
                            Icons.Default.Pause
                        } else {
                            Icons.Default.PlayArrow
                        },
                        contentDescription = stringResource(
                            if (playing) R.string.viewer_pause else R.string.viewer_play,
                        ),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

private fun formatPlayerTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

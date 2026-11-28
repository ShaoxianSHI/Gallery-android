package io.github.shaoxianshi.gallery.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import kotlinx.coroutines.delay
import kotlin.math.abs

/** 一次放映的范围与起点；视频不进入放映。 */
internal data class SlideshowLaunch(
    val photos: List<ScannedPhoto>,
    val startIndex: Int,
) {
    companion object {
        /**
         * 按传入列表的当前顺序取照片，并让起点对应当前正在看的那一张。
         * 视频会被跳过；`startIndex` 指向视频时从头开始。
         */
        fun from(photos: List<ScannedPhoto>, startIndex: Int = 0): SlideshowLaunch? {
            val images = photos.filterNot { it.isVideo }
            if (images.isEmpty()) return null
            val startPath = photos.getOrNull(startIndex)?.relPath
            val mapped = if (startPath == null) {
                0
            } else {
                images.indexOfFirst { it.relPath == startPath }.coerceAtLeast(0)
            }
            return SlideshowLaunch(images, mapped.coerceIn(0, images.lastIndex))
        }
    }
}

/**
 * 全屏放映：黑底、照片等比居中、按固定间隔自动播放，切换时淡入淡出。
 * 点击画面显示 / 收起控制条；左右滑切换上一张 / 下一张；返回键退出。
 */
@Composable
internal fun SlideshowOverlay(
    launch: SlideshowLaunch?,
    intervalSeconds: Int,
    keepScreenOn: Boolean,
    imageLoader: ImageLoader,
    onDismiss: () -> Unit,
) {
    if (launch == null) return
    val photos = launch.photos
    var index by remember(launch) { mutableIntStateOf(launch.startIndex) }
    var paused by remember(launch) { mutableStateOf(false) }
    // 进入时先露一下控制条，随后按桌面端习惯让画面只剩照片。
    var controlsVisible by remember(launch) { mutableStateOf(true) }
    val singlePhoto = photos.size <= 1
    val context = LocalContext.current
    val windowSize = LocalWindowInfo.current.containerSize

    fun step(delta: Int) {
        if (singlePhoto) return
        index = (index + delta + photos.size) % photos.size
    }

    // 自动播放：翻页或暂停状态变化都会重新计时；手动翻页后也从头计时。
    LaunchedEffect(launch, index, paused) {
        if (paused || singlePhoto) return@LaunchedEffect
        delay(intervalSeconds.coerceIn(1, 30) * 1000L)
        index = (index + 1) % photos.size
    }

    // 预取前后两张，避免切换时新图还没解码完，淡入淡出变成黑屏闪一下。
    LaunchedEffect(launch, index) {
        if (singlePhoto) return@LaunchedEffect
        val neighbours = listOf(
            (index + 1) % photos.size,
            (index - 1 + photos.size) % photos.size,
        ).distinct()
        neighbours.forEach { neighbour ->
            val request = ImageRequest.Builder(context)
                .data(photos[neighbour].uri)
                .size(windowSize.width, windowSize.height)
                .build()
            runCatching { imageLoader.execute(request) }
        }
    }

    // 控制条显示后数秒收起；暂停时保持可见。
    LaunchedEffect(controlsVisible, paused) {
        if (!controlsVisible || paused) return@LaunchedEffect
        delay(4_000)
        controlsVisible = false
    }

    // 放映期间按库里的偏好保持屏幕常亮。
    val view = LocalView.current
    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    fadeIn(
                        animationSpec = tween(800, easing = LinearEasing),
                    ) togetherWith fadeOut(
                        animationSpec = tween(800, easing = LinearEasing),
                    )
                },
                contentAlignment = Alignment.Center,
                label = "slideshow",
            ) { page ->
                val photo = photos[page]
                AsyncImage(
                    model = photo.uri,
                    imageLoader = imageLoader,
                    contentDescription = photo.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // 透明的点击 / 滑动层放在照片之上、控制条之下，
            // 这样点按钮不会被当成“切换控制条”的手势。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(launch) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalX = 0f
                            var totalY = 0f
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: break
                                totalX += change.positionChange().x
                                totalY += change.positionChange().y
                                if (!change.pressed) break
                            } while (true)
                            val slop = viewConfiguration.touchSlop
                            val swipe = slop * 4
                            when {
                                abs(totalX) > abs(totalY) && totalX <= -swipe -> step(1)
                                abs(totalX) > abs(totalY) && totalX >= swipe -> step(-1)
                                abs(totalX) <= slop && abs(totalY) <= slop ->
                                    controlsVisible = !controlsVisible
                            }
                        }
                    },
            )

            AnimatedVisibility(
                visible = controlsVisible || paused,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(220)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent),
                            ),
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.slideshow_exit),
                            tint = Color.White,
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.slideshow_counter,
                            index + 1,
                            photos.size,
                        ),
                        modifier = Modifier.weight(1f),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            AnimatedVisibility(
                visible = controlsVisible || paused,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(220)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)),
                            ),
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { step(-1) },
                        enabled = !singlePhoto,
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = stringResource(R.string.slideshow_previous),
                            tint = if (singlePhoto) {
                                Color.White.copy(alpha = 0.35f)
                            } else {
                                Color.White
                            },
                        )
                    }
                    IconButton(
                        onClick = { paused = !paused },
                    ) {
                        Icon(
                            imageVector = if (paused) {
                                Icons.Default.PlayArrow
                            } else {
                                Icons.Default.Pause
                            },
                            contentDescription = stringResource(
                                if (paused) R.string.viewer_play else R.string.viewer_pause,
                            ),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = { step(1) },
                        enabled = !singlePhoto,
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = stringResource(R.string.slideshow_next),
                            tint = if (singlePhoto) {
                                Color.White.copy(alpha = 0.35f)
                            } else {
                                Color.White
                            },
                        )
                    }
                }
            }
        }
    }
}
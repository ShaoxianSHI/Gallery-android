package io.github.shaoxianshi.gallery.ui.components

import java.util.Locale

/**
 * 统一的毫秒时长格式：不足 1 小时显示 `mm:ss`，超过 1 小时显示 `h:mm:ss`。
 * 网格角标、视频进度条和大图信息页共用，避免各自实现导致的小时丢失。
 */
internal fun formatDurationMs(milliseconds: Long): String {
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

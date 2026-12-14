package io.github.shaoxianshi.gallery.ui.screens

import android.text.format.Formatter
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.ui.dialogs.GalleryAlertDialog
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 内部大图与外部查看器共用的信息展示。两种视觉形态刻意保留：
 * 内部是上滑的全屏信息页，外部是轻量对话框；差异只在容器，不在内容。
 */
@Composable
internal fun FullPhotoInfoSheet(photo: ScannedPhoto, events: List<EventEntity>) {
    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            color = MaterialTheme.colorScheme.background,
        ) {
            PhotoInfoScreen(
                photo = photo,
                events = events,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun CompactPhotoInfoDialog(photo: ScannedPhoto, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val date = photo.capturedAt ?: photo.lastModified.takeIf { it > 0L }
    GalleryAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.info_title),
    ) {
        ViewerInfoRow(stringResource(R.string.info_title_row), photo.name)
        date?.let {
            ViewerInfoRow(stringResource(R.string.info_date), formatViewerDate(it))
        }
        if (photo.width != null && photo.height != null) {
            ViewerInfoRow(
                stringResource(R.string.info_resolution),
                "${photo.width} × ${photo.height}",
            )
        }
        ViewerInfoRow(
            stringResource(R.string.info_size),
            Formatter.formatShortFileSize(context, photo.size),
        )
        ViewerInfoRow(stringResource(R.string.info_uri), photo.uri.toString())
    }
}

@Composable
private fun ViewerInfoRow(label: String, value: String) {
    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

internal fun formatViewerDate(millis: Long): String {
    val locale = Locale.getDefault()
    val pattern = if (locale.language.startsWith("zh")) {
        "yyyy年M月d日 · HH:mm"
    } else {
        "MMM d, yyyy · HH:mm"
    }
    return Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern(pattern, locale))
}

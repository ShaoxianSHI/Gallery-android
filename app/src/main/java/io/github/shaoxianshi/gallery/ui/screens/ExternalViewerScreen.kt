package io.github.shaoxianshi.gallery.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.ExternalViewerActivity
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.SafMetadataReader
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.ui.dialogs.DialogRow
import io.github.shaoxianshi.gallery.ui.dialogs.GalleryAlertDialog
import io.github.shaoxianshi.gallery.ui.share.copyPhotoUrisToClipboard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ExternalChromeBackground = Color.Black.copy(alpha = 0.58f)

private data class ExternalMediaInfo(
    val name: String? = null,
    val size: Long = 0L,
    val lastModified: Long? = null,
    val width: Int? = null,
    val height: Int? = null,
    val capturedAt: Long? = null,
)

/**
 * 外部打开时的查看器：黑底、只显示这一张/这一个视频。
 * 信息条、底部编辑/分享/更多与 Gallery 内部的大图页分开，避免把库的操作带进来。
 */
@Composable
internal fun ExternalViewerScreen(
    uri: Uri,
    mimeType: String,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val photo = rememberExternalPhoto(uri, mimeType)
    val imageLoader = remember(context) {
        coil3.ImageLoader.Builder(context).build()
    }
    var showChrome by remember { mutableStateOf(true) }
    var showMore by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }

    BackHandler { onClose() }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (photo.isVideo) {
            VideoPage(
                photo = photo,
                showChrome = showChrome,
                onToggleChrome = { showChrome = !showChrome },
                bottomReserved = 0.dp,
                onDismiss = onClose,
            )
        } else {
            ZoomableImage(
                photo = photo,
                imageLoader = imageLoader,
                onDismiss = onClose,
                onTap = { showChrome = !showChrome },
            )
        }

        if (showChrome) {
            ExternalInfoHeader(
                photo = photo,
                modifier = Modifier.align(Alignment.TopStart),
            )
            if (!photo.isVideo) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(ExternalChromeBackground)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(
                        space = 16.dp,
                        alignment = Alignment.End,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExternalCircleAction(
                        icon = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.viewer_edit),
                        onClick = { editPhoto(context, uri, mimeType) },
                    )
                    ExternalCircleAction(
                        icon = Icons.Default.Share,
                        contentDescription = stringResource(R.string.viewer_share),
                        onClick = { sharePhoto(context, uri, mimeType) },
                    )
                    ExternalCircleAction(
                        icon = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.action_more),
                        onClick = { showMore = true },
                    )
                }
            }
        }
    }

    if (showMore) {
        ExternalMoreDialog(
            onOpenWith = { showMore = false; openWithOther(context, uri, mimeType) },
            onCopy = { showMore = false; copyPhotoUrisToClipboard(context, listOf(photo)) },
            onInfo = { showMore = false; showInfo = true },
            onDismiss = { showMore = false },
        )
    }
    if (showInfo) {
        ExternalInfoDialog(photo = photo, onDismiss = { showInfo = false })
    }
}

@Composable
private fun ExternalInfoHeader(photo: ScannedPhoto, modifier: Modifier = Modifier) {
    val date = photo.capturedAt ?: photo.lastModified.takeIf { it > 0L }
    val resolution = if (photo.width != null && photo.height != null) {
        "${photo.width} × ${photo.height}"
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ExternalChromeBackground)
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = photo.name,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (date != null) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatExternalDate(date),
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (date != null && resolution != null) {
                Spacer(Modifier.width(18.dp))
            }
            if (resolution != null) {
                Text(
                    text = resolution,
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun ExternalCircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun ExternalMoreDialog(
    onOpenWith: () -> Unit,
    onCopy: () -> Unit,
    onInfo: () -> Unit,
    onDismiss: () -> Unit,
) {
    GalleryAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.action_more),
        scrollable = false,
    ) {
        DialogRow(
            title = stringResource(R.string.video_open_external),
            leading = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
            onClick = onOpenWith,
        )
        DialogRow(
            title = stringResource(R.string.external_view_copy_image),
            leading = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
            onClick = onCopy,
        )
        DialogRow(
            title = stringResource(R.string.info_title),
            leading = { Icon(Icons.Default.Info, contentDescription = null) },
            onClick = onInfo,
        )
    }
}

@Composable
private fun ExternalInfoDialog(photo: ScannedPhoto, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val date = photo.capturedAt ?: photo.lastModified.takeIf { it > 0L }
    GalleryAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.info_title),
    ) {
        ExternalInfoRow(stringResource(R.string.info_title_row), photo.name)
        date?.let {
            ExternalInfoRow(stringResource(R.string.info_date), formatExternalDate(it))
        }
        if (photo.width != null && photo.height != null) {
            ExternalInfoRow(
                stringResource(R.string.info_resolution),
                "${photo.width} × ${photo.height}",
            )
        }
        ExternalInfoRow(
            stringResource(R.string.info_size),
            Formatter.formatShortFileSize(context, photo.size),
        )
        ExternalInfoRow(stringResource(R.string.info_uri), photo.uri.toString())
    }
}

@Composable
private fun ExternalInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun rememberExternalPhoto(uri: Uri, mimeType: String): ScannedPhoto {
    val context = LocalContext.current
    val fallbackName = remember(uri) {
        uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "image"
    }
    var info by remember(uri) {
        mutableStateOf(
            ExternalMediaInfo(
                name = fallbackName,
                lastModified = null,
            ),
        )
    }
    LaunchedEffect(uri, mimeType) {
        info = withContext(Dispatchers.IO) {
            loadExternalMediaInfo(context, uri, mimeType, fallbackName)
        }
    }
    return ScannedPhoto(
        uri = uri,
        name = info.name ?: fallbackName,
        relPath = info.name ?: fallbackName,
        folder = "",
        mimeType = mimeType,
        size = info.size,
        lastModified = info.lastModified ?: 0L,
        capturedAt = info.capturedAt,
        width = info.width,
        height = info.height,
    )
}

private fun loadExternalMediaInfo(
    context: Context,
    uri: Uri,
    mimeType: String,
    fallbackName: String,
): ExternalMediaInfo {
    var name: String? = null
    var size = 0L
    var lastModified: Long? = null
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                name = cursor.getString(0)?.ifBlank { null }
                size = cursor.getLong(1)
                lastModified = cursor.getLong(2).takeIf { it > 0L }
            }
        }
    }.onFailure {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    name = cursor.getString(0)?.ifBlank { null }
                    size = cursor.getLong(1)
                }
            }
        }
    }
    val metadata = runCatching {
        SafMetadataReader.read(context, uri, mimeType)
    }.getOrDefault(SafMetadataReader.Metadata())
    return ExternalMediaInfo(
        name = name ?: fallbackName,
        size = size,
        lastModified = lastModified ?: metadata.capturedAt,
        width = metadata.width,
        height = metadata.height,
        capturedAt = metadata.capturedAt,
    )
}

private fun formatExternalDate(millis: Long): String {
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

private fun editPhoto(context: Context, uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_EDIT).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    if (intent.resolveActivity(context.packageManager) == null) {
        Toast.makeText(
            context,
            context.getString(R.string.external_view_edit_unavailable),
            Toast.LENGTH_SHORT,
        ).show()
        return
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, null))
    }
}

private fun sharePhoto(context: Context, uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, null))
    }
}

private fun openWithOther(context: Context, uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, null).apply {
        putExtra(
            Intent.EXTRA_EXCLUDE_COMPONENTS,
            arrayOf(ComponentName(context, ExternalViewerActivity::class.java)),
        )
    }
    runCatching { context.startActivity(chooser) }
}

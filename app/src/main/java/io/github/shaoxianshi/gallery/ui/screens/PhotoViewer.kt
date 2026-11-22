package io.github.shaoxianshi.gallery.ui.screens

import io.github.shaoxianshi.gallery.R
import android.content.ClipData
import android.content.Context
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.settings.ViewerAction
import io.github.shaoxianshi.gallery.core.data.saf.displayTime
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt


@Composable
internal fun PhotoViewer(
    photos: List<ScannedPhoto>,
    events: List<EventEntity>,
    initialIndex: Int,
    imageLoader: ImageLoader,
    initialInfo: Boolean,
    showShare: Boolean,
    showEdit: Boolean,
    showDelete: Boolean,
    albumOptions: List<String>,
    onDismiss: () -> Unit,
    onShare: (ScannedPhoto) -> Unit,
    onEdit: (ScannedPhoto) -> Unit,
    onDelete: (ScannedPhoto) -> Unit,
    onRename: (ScannedPhoto, String) -> Unit,
    onToggleFavorite: (ScannedPhoto) -> Unit,
    onAssignEvent: (ScannedPhoto) -> Unit,
    onSetEventCover: (EventEntity, String) -> Unit,
    viewerActions: List<ViewerAction>,
    viewerPlacements: Map<String, String>,
    onCopyToAlbum: (ScannedPhoto, String) -> Unit,
    onMoveToAlbum: (ScannedPhoto, String) -> Unit,
) {
    val start = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = start,
        pageCount = { photos.size },
    )
    val context = LocalContext.current
    val copiedLabel = stringResource(R.string.copied)
    var showInfo by remember { mutableStateOf(initialInfo) }
    // 顶部信息条与底部操作条覆盖在照片上；单击照片切换显示。
    var showChrome by remember { mutableStateOf(true) }
    var renameOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var albumAction by remember { mutableStateOf<AlbumAction?>(null) }
    val current = photos[pagerState.currentPage]

    val whenText = Instant.ofEpochMilli(current.displayTime)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    val sizeText = if (current.width != null && current.height != null) {
        "${current.width} × ${current.height}"
    } else {
        "—"
    }

    fun copyText(text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("Gallery", text))
        Toast.makeText(context, copiedLabel, Toast.LENGTH_SHORT).show()
    }

    fun copyFile(photo: ScannedPhoto) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newUri(context.contentResolver, "Gallery", photo.uri))
        Toast.makeText(context, copiedLabel, Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            val screenHeightPx = constraints.maxHeight.toFloat()
            val panelHeightPx = screenHeightPx * 0.94f
            val panelScope = rememberCoroutineScope()
            var panelOffset by remember { mutableFloatStateOf(panelHeightPx) }
            val closeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
            val closeVelocityPx = with(LocalDensity.current) { 125.dp.toPx() }

            LaunchedEffect(showInfo, panelHeightPx) {
                animate(
                    initialValue = panelOffset,
                    targetValue = if (showInfo) 0f else panelHeightPx,
                    animationSpec = tween<Float>(200),
                ) { value, _ -> panelOffset = value }
            }

            BackHandler(enabled = showInfo) {
                showInfo = false
            }

            val chromeBackground = Color.Black.copy(alpha = 0.58f)
            val chromeBottomReserve = 84.dp +
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val photo = photos[page]
                if (photo.isVideo) {
                    VideoPage(
                        photo = photo,
                        showChrome = showChrome,
                        onToggleChrome = { showChrome = !showChrome },
                        bottomReserved = if (showChrome) chromeBottomReserve else 0.dp,
                        onInfo = { showInfo = true },
                        onDismiss = onDismiss,
                    )
                } else if (isHuge(photo)) {
                    SubsamplingImage(
                        photo = photo,
                        onTap = { showChrome = !showChrome },
                    )
                } else {
                    ZoomableImage(
                        photo = photo,
                        imageLoader = imageLoader,
                        onDismiss = onDismiss,
                        onInfo = { showInfo = true },
                        onTap = { showChrome = !showChrome },
                    )
                }
            }

            if (showChrome) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(chromeBackground)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1}/${photos.size}  ${current.name}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$whenText  ·  $sizeText",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(chromeBackground)
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    viewerActions
                        .filter { (viewerPlacements[it.name] ?: "outside") == "outside" }
                        .forEach { action ->
                        when (action) {
                            ViewerAction.Edit -> if (showEdit && !current.isVideo) {
                                ViewerAction(
                                    icon = Icons.Default.Edit,
                                    label = stringResource(R.string.viewer_edit),
                                    modifier = Modifier.weight(1f),
                                    onClick = { onEdit(current) },
                                )
                            }
                            ViewerAction.Rename -> ViewerAction(
                                icon = Icons.Default.DriveFileRenameOutline,
                                label = stringResource(R.string.viewer_rename),
                                modifier = Modifier.weight(1f),
                                onClick = { renameOpen = true },
                            )
                            ViewerAction.Favorite -> ViewerAction(
                                icon = if (current.favorite) Icons.Default.Star
                                else Icons.Default.StarBorder,
                                label = stringResource(R.string.viewer_favorite),
                                modifier = Modifier.weight(1f),
                                onClick = { onToggleFavorite(current) },
                            )
                            ViewerAction.Share -> if (showShare) {
                                ViewerAction(
                                    icon = Icons.Default.Share,
                                    label = stringResource(R.string.viewer_share),
                                    modifier = Modifier.weight(1f),
                                    onClick = { onShare(current) },
                                )
                            }
                            ViewerAction.Delete -> if (showDelete) {
                                ViewerAction(
                                    icon = Icons.Default.Delete,
                                    label = stringResource(R.string.viewer_delete),
                                    modifier = Modifier.weight(1f),
                                    onClick = { onDelete(current) },
                                )
                            }
                            else -> Unit
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        ViewerAction(
                            icon = Icons.Default.MoreVert,
                            label = stringResource(R.string.viewer_more),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { moreOpen = true },
                        )
                        DropdownMenu(
                            expanded = moreOpen,
                            onDismissRequest = { moreOpen = false },
                        ) {
                            val coverEvent = current.eventId?.let { id ->
                                events.firstOrNull { it.id == id }
                            }
                            viewerActions
                                .filter { (viewerPlacements[it.name] ?: "more") == "more" }
                                .forEach { action ->
                                when (action) {
                                    ViewerAction.Copy -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_copy)) },
                                        onClick = {
                                            moreOpen = false
                                            copyFile(current)
                                        },
                                    )
                                    ViewerAction.CopyPath -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_copy_path)) },
                                        onClick = {
                                            moreOpen = false
                                            copyText(current.relPath)
                                        },
                                    )
                                    ViewerAction.CopyToAlbum -> DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.viewer_copy_to_album))
                                        },
                                        onClick = {
                                            moreOpen = false
                                            albumAction = AlbumAction.Copy
                                        },
                                    )
                                    ViewerAction.MoveToAlbum -> DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.viewer_move_to_album))
                                        },
                                        onClick = {
                                            moreOpen = false
                                            albumAction = AlbumAction.Move
                                        },
                                    )
                                    ViewerAction.AssignEvent -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.event_assign)) },
                                        onClick = {
                                            moreOpen = false
                                            onAssignEvent(current)
                                        },
                                    )
                                    ViewerAction.SetEventCover -> if (coverEvent != null) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(stringResource(R.string.event_set_cover))
                                            },
                                            onClick = {
                                                moreOpen = false
                                                onSetEventCover(
                                                    coverEvent,
                                                    current.uri.toString(),
                                                )
                                            },
                                        )
                                    }
                                    ViewerAction.Edit -> if (showEdit && !current.isVideo) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.viewer_edit)) },
                                            onClick = {
                                                moreOpen = false
                                                onEdit(current)
                                            },
                                        )
                                    }
                                    ViewerAction.Rename -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.viewer_rename)) },
                                        onClick = {
                                            moreOpen = false
                                            renameOpen = true
                                        },
                                    )
                                    ViewerAction.Favorite -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.viewer_favorite)) },
                                        onClick = {
                                            moreOpen = false
                                            onToggleFavorite(current)
                                        },
                                    )
                                    ViewerAction.Share -> if (showShare) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.viewer_share)) },
                                            onClick = {
                                                moreOpen = false
                                                onShare(current)
                                            },
                                        )
                                    }
                                    ViewerAction.Delete -> if (showDelete) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.viewer_delete)) },
                                            onClick = {
                                                moreOpen = false
                                                onDelete(current)
                                            },
                                        )
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }

            if (showInfo || panelOffset < panelHeightPx - 0.5f) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.94f)
                        .offset { IntOffset(0, panelOffset.roundToInt()) }
                        .draggable(
                            state = rememberDraggableState { delta ->
                                panelOffset = (panelOffset + delta)
                                    .coerceIn(0f, panelHeightPx)
                            },
                            orientation = Orientation.Vertical,
                            onDragStopped = { velocity ->
                                val close =
                                    panelOffset > closeThresholdPx ||
                                        velocity > closeVelocityPx
                                if (close) {
                                    showInfo = false
                                } else {
                                    panelScope.launch {
                                        animate(
                                            initialValue = panelOffset,
                                            targetValue = 0f,
                                            animationSpec = tween<Float>(180),
                                        ) { value, _ -> panelOffset = value }
                                    }
                                }
                            },
                        )
                        .clip(
                            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        ),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    PhotoInfoScreen(
                        photo = current,
                        event = events.firstOrNull { it.id == current.eventId },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        }

    if (renameOpen) {
        var input by remember(current.uri) {
            mutableStateOf(current.name.substringBeforeLast('.', current.name))
        }
        AlertDialog(
            onDismissRequest = { renameOpen = false },
            title = { Text(stringResource(R.string.rename_title)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.rename_hint)) },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        renameOpen = false
                        onRename(current, input)
                    },
                ) {
                    Text(stringResource(R.string.rename_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { renameOpen = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    albumAction?.let { action ->
        AlertDialog(
            onDismissRequest = { albumAction = null },
            title = {
                Text(
                    stringResource(
                        if (action == AlbumAction.Copy) {
                            R.string.viewer_copy_to_album
                        } else {
                            R.string.viewer_move_to_album
                        },
                    ),
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    albumOptions.forEach { folder ->
                        TextButton(
                            onClick = {
                                albumAction = null
                                if (action == AlbumAction.Copy) {
                                    onCopyToAlbum(current, folder)
                                } else {
                                    onMoveToAlbum(current, folder)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(folder.ifBlank { stringResource(R.string.folders_root) })
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { albumAction = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private enum class AlbumAction { Copy, Move }

@Composable
private fun ViewerAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

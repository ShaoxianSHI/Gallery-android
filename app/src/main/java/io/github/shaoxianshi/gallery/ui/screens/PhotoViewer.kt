package io.github.shaoxianshi.gallery.ui.screens

import io.github.shaoxianshi.gallery.R
import android.content.ClipData
import android.content.Context
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.settings.UiAction
import io.github.shaoxianshi.gallery.ui.dialogs.SetEventCoverDialog
import io.github.shaoxianshi.gallery.core.data.saf.displayTime
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter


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
    onSetEventCover: (List<EventEntity>, String) -> Unit,
    onSlideshow: (List<ScannedPhoto>, Int) -> Unit,
    viewerActions: List<UiAction>,
    viewerPlacements: Map<String, String>,
    onCopyToAlbum: (ScannedPhoto, String) -> Unit,
    onMoveToAlbum: (ScannedPhoto, String) -> Unit,
) {
    val start = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = start,
        pageCount = { photos.size },
    )
    // 纵向两页：0 = 大图，1 = 信息页。上下滑动由同一个 Pager 接管，
    // 和 Aves 的 ViewerVerticalPageView 一样，信息页不再是一个可拖拽的浮层，
    // 因此不会出现“横向翻页的同时又触发上滑信息”或“上滑后下滑直接退出”。
    val verticalPager = rememberPagerState(
        initialPage = if (initialInfo) VIEWER_INFO_PAGE else VIEWER_IMAGE_PAGE,
        pageCount = { 2 },
    )
    val context = LocalContext.current
    val copiedLabel = stringResource(R.string.copied)
    // 顶部信息条与底部操作条覆盖在照片上；单击照片切换显示。
    var showChrome by remember { mutableStateOf(true) }
    var renameOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var albumAction by remember { mutableStateOf<AlbumAction?>(null) }
    var coverDialogOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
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

    BackHandler(enabled = verticalPager.currentPage == VIEWER_INFO_PAGE) {
        scope.launch { verticalPager.animateScrollToPage(VIEWER_IMAGE_PAGE) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            val chromeBackground = Color.Black.copy(alpha = 0.58f)
            val chromeBottomReserve = 84.dp +
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            VerticalPager(
                state = verticalPager,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    VIEWER_IMAGE_PAGE -> Box(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 0,
                            modifier = Modifier.fillMaxSize(),
                        ) { photoPage ->
                            val photo = photos[photoPage]
                            if (photo.isVideo) {
                                VideoPage(
                                    photo = photo,
                                    showChrome = showChrome,
                                    onToggleChrome = { showChrome = !showChrome },
                                    bottomReserved = if (showChrome) chromeBottomReserve else 0.dp,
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
                                fun isVisible(action: UiAction): Boolean = when (action) {
                                    UiAction.Edit -> showEdit && !current.isVideo
                                    UiAction.Rename,
                                    UiAction.Favorite,
                                    -> true
                                    UiAction.Share -> showShare
                                    UiAction.Slideshow -> photos.any { !it.isVideo }
                                    UiAction.Delete -> showDelete
                                    UiAction.Copy,
                                    UiAction.CopyPath,
                                    UiAction.CopyToAlbum,
                                    UiAction.MoveToAlbum,
                                    UiAction.AssignEvent,
                                    -> true
                                    UiAction.SetEventCover -> current.eventIds.isNotEmpty() ||
                                        current.eventId != null
                                    else -> false
                                }
                                fun perform(action: UiAction) {
                                    when (action) {
                                        UiAction.Edit -> onEdit(current)
                                        UiAction.Rename -> renameOpen = true
                                        UiAction.Favorite -> onToggleFavorite(current)
                                        UiAction.Share -> onShare(current)
                                        UiAction.Delete -> onDelete(current)
                                        UiAction.Copy -> copyFile(current)
                                        UiAction.CopyPath -> copyText(current.relPath)
                                        UiAction.CopyToAlbum -> albumAction = AlbumAction.Copy
                                        UiAction.MoveToAlbum -> albumAction = AlbumAction.Move
                                        UiAction.AssignEvent -> onAssignEvent(current)
                                        UiAction.SetEventCover -> coverDialogOpen = true
                                        UiAction.Slideshow ->
                                            onSlideshow(photos, pagerState.currentPage)
                                        else -> Unit
                                    }
                                }
                                viewerActions
                                    .filter { (viewerPlacements[it.name] ?: "more") == "outside" }
                                    .filter { isVisible(it) }
                                    .forEach { action ->
                                        ViewerActionButton(
                                            icon = if (action == UiAction.Favorite && current.favorite) {
                                                Icons.Default.Star
                                            } else {
                                                action.icon
                                            },
                                            label = stringResource(action.label),
                                            modifier = Modifier.weight(1f),
                                            onClick = { perform(action) },
                                        )
                                    }
                                Box(modifier = Modifier.weight(1f)) {
                                    ViewerActionButton(
                                        icon = Icons.Default.MoreVert,
                                        label = stringResource(R.string.viewer_more),
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { moreOpen = true },
                                    )
                                    DropdownMenu(
                                        expanded = moreOpen,
                                        onDismissRequest = { moreOpen = false },
                                    ) {
                                        viewerActions
                                            .filter { (viewerPlacements[it.name] ?: "more") == "more" }
                                            .filter { isVisible(it) }
                                            .forEach { action ->
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(action.label)) },
                                                    leadingIcon = { Icon(action.icon, null) },
                                                    onClick = {
                                                        moreOpen = false
                                                        perform(action)
                                                    },
                                                )
                                            }
                                    }
                                }
                            }
                        }
                    }

                    else -> ViewerInfoPage(
                        photo = current,
                        events = events.filter { event ->
                            event.id in current.eventIds ||
                                event.name == current.eventName
                        }.distinctBy { it.id },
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

    if (coverDialogOpen) {
        SetEventCoverDialog(
            events = events,
            onSetCover = { selected ->
                coverDialogOpen = false
                onSetEventCover(selected, current.uri.toString())
            },
            onDismiss = { coverDialogOpen = false },
        )
    }
}

/** 纵向 Pager：0 = 大图，1 = 信息页。 */
private const val VIEWER_IMAGE_PAGE = 0
private const val VIEWER_INFO_PAGE = 1

/** 信息页：和原来的底部浮层长得一样，只是现在是大图页上方的一页。 */
@Composable
private fun ViewerInfoPage(
    photo: ScannedPhoto,
    events: List<EventEntity>,
) {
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

private enum class AlbumAction { Copy, Move }

@Composable
private fun ViewerActionButton(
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

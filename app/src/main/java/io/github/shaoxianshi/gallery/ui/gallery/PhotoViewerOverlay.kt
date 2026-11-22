package io.github.shaoxianshi.gallery.ui.gallery

import androidx.compose.runtime.Composable
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.settings.ViewerBarAction
import io.github.shaoxianshi.gallery.core.data.settings.ViewerMenuAction
import io.github.shaoxianshi.gallery.ui.screens.PhotoViewer

/**
 * 查看器入口：只有拿到初始页且列表非空时才显示。
 * 把“是否打开查看器”的判断从 GalleryApp 的根组合里独立出来，避免拆分时再次漏接。
 */
@Composable
internal fun PhotoViewerOverlay(
    photos: List<ScannedPhoto>,
    events: List<EventEntity>,
    initialIndex: Int?,
    initialInfo: Boolean,
    imageLoader: ImageLoader,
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
    viewerBarActions: List<ViewerBarAction>,
    viewerMenuActions: List<ViewerMenuAction>,
    onCopyToAlbum: (ScannedPhoto, String) -> Unit,
    onMoveToAlbum: (ScannedPhoto, String) -> Unit,
) {
    if (initialIndex == null || photos.isEmpty()) return
    PhotoViewer(
        photos = photos,
        events = events,
        initialIndex = initialIndex,
        imageLoader = imageLoader,
        initialInfo = initialInfo,
        showShare = showShare,
        showEdit = showEdit,
        showDelete = showDelete,
        albumOptions = albumOptions,
        onDismiss = onDismiss,
        onShare = onShare,
        onEdit = onEdit,
        onDelete = onDelete,
        onRename = onRename,
        onToggleFavorite = onToggleFavorite,
        onAssignEvent = onAssignEvent,
        onSetEventCover = onSetEventCover,
        viewerBarActions = viewerBarActions,
        viewerMenuActions = viewerMenuActions,
        onCopyToAlbum = onCopyToAlbum,
        onMoveToAlbum = onMoveToAlbum,
    )
}

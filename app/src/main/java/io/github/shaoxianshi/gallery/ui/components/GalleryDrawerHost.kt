package io.github.shaoxianshi.gallery.ui.components

import androidx.compose.runtime.Composable
import io.github.shaoxianshi.gallery.ui.gallery.DrawerEntry
import io.github.shaoxianshi.gallery.ui.gallery.GroupLayout

internal data class GalleryDrawerModel(
    val selected: DrawerEntry,
    val libraryName: String,
    val photoCount: Int,
    val imageCount: Int,
    val videoCount: Int,
    val albumCount: Int,
    val eventCount: Int,
    val favoriteCount: Int,
    val groupLayout: GroupLayout,
)

internal enum class GalleryDrawerAction {
    ToggleGroupLayout,
    Sort,
    GridColumns,
    ClearFilters,
    Rescan,
    Pick,
    ClearLibrary,
    Settings,
    AllMedia,
    Recent,
    Images,
    Videos,
    Search,
    Favorites,
    NewEvent,
    EditEvents,
}

/** 抽屉只负责展示与发出动作，状态迁移留在 GalleryApp 的动作处理里。 */
@Composable
internal fun GalleryDrawerHost(
    model: GalleryDrawerModel,
    onClose: () -> Unit,
    onAction: (GalleryDrawerAction) -> Unit,
) {
    fun act(action: GalleryDrawerAction) {
        onClose()
        onAction(action)
    }

    GalleryDrawer(
        selected = model.selected,
        libraryName = model.libraryName,
        photoCount = model.photoCount,
        imageCount = model.imageCount,
        videoCount = model.videoCount,
        albumCount = model.albumCount,
        eventCount = model.eventCount,
        favoriteCount = model.favoriteCount,
        groupLayout = model.groupLayout,
        onToggleGroupLayout = { act(GalleryDrawerAction.ToggleGroupLayout) },
        onSort = { act(GalleryDrawerAction.Sort) },
        onGridColumns = { act(GalleryDrawerAction.GridColumns) },
        onClearFilters = { act(GalleryDrawerAction.ClearFilters) },
        onRescan = { act(GalleryDrawerAction.Rescan) },
        onPick = { act(GalleryDrawerAction.Pick) },
        onClearLibrary = { act(GalleryDrawerAction.ClearLibrary) },
        onSettings = { act(GalleryDrawerAction.Settings) },
        onSelect = { entry ->
            onClose()
            onAction(
                when (entry) {
                    DrawerEntry.AllMedia -> GalleryDrawerAction.AllMedia
                    DrawerEntry.Recent -> GalleryDrawerAction.Recent
                    DrawerEntry.Images -> GalleryDrawerAction.Images
                    DrawerEntry.Videos -> GalleryDrawerAction.Videos
                    DrawerEntry.Search -> GalleryDrawerAction.Search
                    DrawerEntry.Favorites -> GalleryDrawerAction.Favorites
                    DrawerEntry.NewEvent -> GalleryDrawerAction.NewEvent
                    DrawerEntry.EditEvents -> GalleryDrawerAction.EditEvents
                },
            )
        },
    )
}

package io.github.shaoxianshi.gallery.ui.components

import androidx.compose.runtime.Composable
import io.github.shaoxianshi.gallery.ui.gallery.GroupLayout

internal data class GalleryDrawerModel(
    val libraryName: String,
    val photoCount: Int,
    val albumCount: Int,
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
        libraryName = model.libraryName,
        photoCount = model.photoCount,
        albumCount = model.albumCount,
        groupLayout = model.groupLayout,
        onToggleGroupLayout = { act(GalleryDrawerAction.ToggleGroupLayout) },
        onSort = { act(GalleryDrawerAction.Sort) },
        onGridColumns = { act(GalleryDrawerAction.GridColumns) },
        onClearFilters = { act(GalleryDrawerAction.ClearFilters) },
        onRescan = { act(GalleryDrawerAction.Rescan) },
        onPick = { act(GalleryDrawerAction.Pick) },
        onClearLibrary = { act(GalleryDrawerAction.ClearLibrary) },
        onSettings = { act(GalleryDrawerAction.Settings) },
        onNewEvent = { act(GalleryDrawerAction.NewEvent) },
        onEditEvents = { act(GalleryDrawerAction.EditEvents) },
    )
}

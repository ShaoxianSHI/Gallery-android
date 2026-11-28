package io.github.shaoxianshi.gallery.ui.gallery

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.dateGroupKeyMatches
import io.github.shaoxianshi.gallery.ui.screens.CalendarScreen
import io.github.shaoxianshi.gallery.ui.screens.FoldersScreen
import io.github.shaoxianshi.gallery.ui.screens.PhotosScreen
import io.github.shaoxianshi.gallery.ui.screens.SearchScreen
import java.time.LocalDate

internal data class GalleryPageState(
    val page: Page,
    val libraryUri: String,
    val probe: LibraryProbe?,
    val photos: List<ScannedPhoto>,
    val folders: List<String>,
    val events: List<EventEntity>,
    val selected: Set<String>,
    val selectedGroups: Set<String>,
    val folderFilter: String?,
    val dateFilter: LocalDate?,
    val dateGroupFilter: String?,
    val kindFilter: MediaKind,
    val placeOnly: Boolean,
    val favoriteOnly: Boolean,
    val eventFilterName: String?,
    val eventKindFilter: EventKind?,
    val facetFilterMode: GroupMode?,
    val facetFilterKey: String?,
    val sortMode: PhotoSort,
    val sortDescending: Boolean,
    val groupColumns: Int,
    val groupMode: GroupMode,
    val groupLayout: GroupLayout,
    val selectedGroupMode: GroupMode?,
    val selectedGroupKey: String?,
    val gridColumns: Int,
    val photoMosaic: Boolean,
    val mosaicColumns: Int,
    val gridState: LazyGridState,
    val groupGridState: LazyGridState,
    val pendingScroll: GridScroll?,
    val scanning: Boolean,
    val scanError: String?,
    val imageLoader: ImageLoader,
    val albumOptions: List<String>,
    val searchAllLibrary: Boolean,
    val displayConfig: NavigationConfig,
    val ftsSearch: suspend (String) -> List<ScannedPhoto>,
)

internal class GalleryPageActions(
    val onSelectedChange: (Set<String>) -> Unit,
    val onSelectedGroupsChange: (Set<String>) -> Unit,
    val onSelectSort: (PhotoSort) -> Unit,
    val onSortDescendingChange: (Boolean) -> Unit,
    val onGroupColumnsChange: (Int) -> Unit,
    val onSelectGroup: (GroupMode) -> Unit,
    val onToggleGroupLayout: () -> Unit,
    val onGridColumnsChange: (Int) -> Unit,
    val onPendingScrollConsumed: () -> Unit,
    val onOpenDrawer: () -> Unit,
    val onOpenSearch: () -> Unit,
    val onOpenSortDialog: () -> Unit,
    val onOpenGridDialog: () -> Unit,
    val onToggleMosaic: () -> Unit,
    val onMosaicColumnsChange: (Int) -> Unit,
    val onOpenFolderExternal: (String?) -> Unit,
    val onOpenCalendarExternal: (LocalDate) -> Unit,
    val onPick: () -> Unit,
    val onClearFilters: () -> Unit,
    val onOpenGroup: (GroupMode, String) -> Unit,
    val onEditEventGroup: (GroupMode, String) -> Unit,
    val onSetEventCoverGroup: (GroupMode, String) -> Unit,
    val onEditEventGroups: (GroupMode, Set<String>) -> Unit,
    val onSetEventCover: (List<EventEntity>, String) -> Unit,
    val onBackToGroups: () -> Unit,
    val onOpenPhoto: (List<ScannedPhoto>, Int) -> Unit,
    val onRenamePhoto: (ScannedPhoto) -> Unit,
    val onOpenMovie: (EventEntity) -> Unit,
    val onShareMany: (List<ScannedPhoto>) -> Unit,
    val onDeleteMany: (List<ScannedPhoto>) -> Unit,
    val onAssignEvent: (List<ScannedPhoto>) -> Unit,
    val onMoveMany: (List<ScannedPhoto>, String) -> Unit,
    val onCopyMany: (List<ScannedPhoto>, String) -> Unit,
    val onLeaveEvents: (List<ScannedPhoto>, List<EventEntity>) -> Unit,
    val onClearEventCoverGroup: (GroupMode, String) -> Unit,
    val onScan: () -> Unit,
    val onOpenFolder: (String) -> Unit,
    val onOpenDay: (LocalDate) -> Unit,
    val onExitCalendar: () -> Unit,
    val onNewAlbum: (String) -> Unit,
    val onRenameAlbum: (String) -> Unit,
)

@Composable
internal fun GalleryPageRouter(
    state: GalleryPageState,
    actions: GalleryPageActions,
    contentPadding: PaddingValues,
) {
    val pageStateHolder = rememberSaveableStateHolder()
    val modifier = Modifier.fillMaxSize().padding(contentPadding)
    pageStateHolder.SaveableStateProvider(state.page.name) {
        when (state.page) {
            Page.Photos -> PhotosScreen(
                libraryUri = state.libraryUri,
                probe = state.probe,
                photos = state.photos,
                folders = state.folders,
                selected = state.selected,
                onSelectedChange = actions.onSelectedChange,
                selectedGroups = state.selectedGroups,
                onSelectedGroupsChange = actions.onSelectedGroupsChange,
                folderFilter = state.folderFilter,
                dateFilter = state.dateFilter,
                dateGroupFilter = state.dateGroupFilter,
                kindFilter = state.kindFilter,
                placeOnly = state.placeOnly,
                favoriteOnly = state.favoriteOnly,
                eventFilterName = state.eventFilterName,
                eventKindFilter = state.eventKindFilter,
                facetFilterMode = state.facetFilterMode,
                facetFilterKey = state.facetFilterKey,
                sortMode = state.sortMode,
                sortDescending = state.sortDescending,
                onSelectSort = actions.onSelectSort,
                onSortDescendingChange = actions.onSortDescendingChange,
                groupColumns = state.groupColumns,
                onGroupColumnsChange = actions.onGroupColumnsChange,
                groupMode = state.groupMode,
                onSelectGroup = actions.onSelectGroup,
                groupLayout = state.groupLayout,
                onToggleGroupLayout = actions.onToggleGroupLayout,
                selectedGroupMode = state.selectedGroupMode,
                selectedGroupKey = state.selectedGroupKey,
                events = state.events,
                gridColumns = state.gridColumns,
                photoMosaic = state.photoMosaic,
                mosaicColumns = state.mosaicColumns,
                onToggleMosaic = actions.onToggleMosaic,
                onMosaicColumnsChange = actions.onMosaicColumnsChange,
                onGridColumnsChange = actions.onGridColumnsChange,
                gridState = state.gridState,
                groupGridState = state.groupGridState,
                pendingScroll = state.pendingScroll,
                onPendingScrollConsumed = actions.onPendingScrollConsumed,
                scanning = state.scanning,
                scanError = state.scanError,
                imageLoader = state.imageLoader,
                onOpenDrawer = actions.onOpenDrawer,
                onOpenSearch = actions.onOpenSearch,
                onOpenFolderExternal = actions.onOpenFolderExternal,
                onOpenCalendarExternal = actions.onOpenCalendarExternal,
                onPick = actions.onPick,
                onClearFilters = actions.onClearFilters,
                onOpenGroup = actions.onOpenGroup,
                onEditEventGroup = actions.onEditEventGroup,
                onSetEventCoverGroup = actions.onSetEventCoverGroup,
                onEditEventGroups = actions.onEditEventGroups,
                onSetEventCover = actions.onSetEventCover,
                onBackToGroups = actions.onBackToGroups,
                onOpenPhoto = actions.onOpenPhoto,
                onRenamePhoto = actions.onRenamePhoto,
                onOpenMovie = actions.onOpenMovie,
                onShareMany = actions.onShareMany,
                onDeleteMany = actions.onDeleteMany,
                onAssignEvent = actions.onAssignEvent,
                albumOptions = state.albumOptions,
                onMoveMany = actions.onMoveMany,
                onCopyMany = actions.onCopyMany,
                onLeaveEvents = actions.onLeaveEvents,
                onClearEventCoverGroup = actions.onClearEventCoverGroup,
                onScan = actions.onScan,
                onNewAlbum = actions.onNewAlbum,
                onRenameAlbum = actions.onRenameAlbum,
                displayConfig = state.displayConfig,
                modifier = modifier,
            )

            Page.Folders -> FoldersScreen(
                photos = state.photos,
                imageLoader = state.imageLoader,
                albumCovers = state.probe?.sharedConfig?.albumCovers.orEmpty(),
                onOpenFolder = actions.onOpenFolder,
                modifier = modifier,
            )

            Page.Calendar -> CalendarScreen(
                photos = state.photos,
                imageLoader = state.imageLoader,
                albumOptions = state.albumOptions,
                displayConfig = state.displayConfig,
                onOpenDay = actions.onOpenDay,
                onOpenDrawer = actions.onOpenDrawer,
                onOpenSearch = actions.onOpenSearch,
                onOpenSortDialog = actions.onOpenSortDialog,
                onOpenGridDialog = actions.onOpenGridDialog,
                onOpenCalendarExternal = actions.onOpenCalendarExternal,
                onShareMany = actions.onShareMany,
                onDeleteMany = actions.onDeleteMany,
                onMoveMany = actions.onMoveMany,
                onCopyMany = actions.onCopyMany,
                onExit = actions.onExitCalendar,
                modifier = modifier,
            )

            Page.Search -> SearchScreen(
                photos = state.photos,
                levelPhotos = state.photos.filter { photo ->
                    (state.kindFilter == MediaKind.All ||
                        (state.kindFilter == MediaKind.Videos) == photo.isVideo) &&
                        (!state.placeOnly || !photo.city.isNullOrBlank()) &&
                        (!state.favoriteOnly || photo.favorite) &&
                        (state.folderFilter == null || photo.folder == state.folderFilter) &&
                        (state.dateFilter == null || photo.localDate() == state.dateFilter) &&
                        (
                            state.dateGroupFilter == null ||
                                dateGroupKeyMatches(photo.localDate(), state.dateGroupFilter)
                            ) &&
                        (
                            state.eventFilterName == null ||
                                photoMatchesEventName(photo, state.eventFilterName)
                            ) &&
                        (
                            state.facetFilterMode == null ||
                                state.facetFilterKey == null ||
                                photoMatchesGroup(
                                    photo,
                                    state.facetFilterMode,
                                    state.facetFilterKey.orEmpty(),
                                    state.events,
                                )
                            )
                },
                ftsSearch = state.ftsSearch,
                imageLoader = state.imageLoader,
                gridColumns = state.gridColumns,
                searchAllLibrary = state.searchAllLibrary,
                onOpenPhoto = actions.onOpenPhoto,
                modifier = modifier,
            )
        }
    }
}

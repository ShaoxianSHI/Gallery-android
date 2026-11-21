package io.github.shaoxianshi.gallery.ui.gallery

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import java.time.LocalDate

/**
 * 根页面的导航/筛选状态。页面、底栏模式、层级栈和筛选条件都在这里迁移，
 * GalleryApp 只负责把状态接到 Compose UI 与控制器上。
 */
@Stable
internal class GalleryNavigationState(
    initialPageName: String = Page.Photos.name,
    initialSortIndex: Int = 1,
    initialGroupIndex: Int = 0,
    initialSelectedGroupModeName: String? = null,
    initialSelectedGroupKey: String? = null,
) {
    var pageName by mutableStateOf(initialPageName)
    var sortIndex by mutableIntStateOf(initialSortIndex)
    var groupIndex by mutableIntStateOf(initialGroupIndex)
    var folderFilter by mutableStateOf<String?>(null)
    var dateFilter by mutableStateOf<LocalDate?>(null)
    var kindFilter by mutableStateOf(MediaKind.All)
    var placeOnly by mutableStateOf(false)
    var favoriteOnly by mutableStateOf(false)
    var eventFilterName by mutableStateOf<String?>(null)
    var facetFilterModeName by mutableStateOf<String?>(null)
    var facetFilterKey by mutableStateOf<String?>(null)
    var selectedGroupModeName by mutableStateOf(initialSelectedGroupModeName)
    var selectedGroupKey by mutableStateOf(initialSelectedGroupKey)
    var selectedPaths by mutableStateOf<Set<String>>(emptySet())
    var selectedGroupKeys by mutableStateOf<Set<String>>(emptySet())
    var drawerEntry by mutableStateOf(DrawerEntry.AllMedia)
    var returnToCalendarOnBack by mutableStateOf(false)
    var levelStack by mutableStateOf<List<PhotoLevel>>(emptyList())
    var pendingScroll by mutableStateOf<GridScroll?>(null)

    val page: Page get() = Page.valueOf(pageName)
    val temporaryLevel: Boolean
        get() = selectedGroupKey != null ||
            dateFilter != null ||
            folderFilter != null ||
            facetFilterModeName != null ||
            kindFilter != MediaKind.All ||
            returnToCalendarOnBack

    fun currentLevel(
        photosGridState: LazyGridState,
        groupGridState: LazyGridState,
        navConfig: NavigationConfig,
    ): PhotoLevel {
        val mode = GroupMode.entries[groupIndex]
        val cards = mode != GroupMode.None && navConfig.groupLayoutFor(mode) == GroupLayout.Groups
        return PhotoLevel(
            pageName = pageName,
            folderFilter = folderFilter,
            dateFilter = dateFilter,
            kindFilter = kindFilter,
            favoriteOnly = favoriteOnly,
            placeOnly = placeOnly,
            eventFilterName = eventFilterName,
            facetFilterModeName = facetFilterModeName,
            facetFilterKey = facetFilterKey,
            selectedGroupModeName = selectedGroupModeName,
            selectedGroupKey = selectedGroupKey,
            groupIndex = groupIndex,
            sortIndex = sortIndex,
            gridIndex = if (cards) {
                groupGridState.firstVisibleItemIndex
            } else {
                photosGridState.firstVisibleItemIndex
            },
            gridOffset = if (cards) {
                groupGridState.firstVisibleItemScrollOffset
            } else {
                photosGridState.firstVisibleItemScrollOffset
            },
            groupCards = cards,
            returnToCalendarOnBack = returnToCalendarOnBack,
            drawerEntry = drawerEntry,
        )
    }

    fun pushLevel(level: PhotoLevel) {
        levelStack = levelStack + level
    }

    fun restoreLevel(level: PhotoLevel) {
        pageName = level.pageName
        folderFilter = level.folderFilter
        dateFilter = level.dateFilter
        kindFilter = level.kindFilter
        favoriteOnly = level.favoriteOnly
        placeOnly = level.placeOnly
        eventFilterName = level.eventFilterName
        facetFilterModeName = level.facetFilterModeName
        facetFilterKey = level.facetFilterKey
        selectedGroupModeName = level.selectedGroupModeName
        selectedGroupKey = level.selectedGroupKey
        groupIndex = level.groupIndex
        sortIndex = level.sortIndex
        pendingScroll = GridScroll(level.gridIndex, level.gridOffset, level.groupCards)
        returnToCalendarOnBack = level.returnToCalendarOnBack
        drawerEntry = level.drawerEntry
    }

    fun popLevel(): Boolean {
        val parent = levelStack.lastOrNull() ?: return false
        levelStack = levelStack.dropLast(1)
        restoreLevel(parent)
        selectedPaths = emptySet()
        selectedGroupKeys = emptySet()
        return true
    }

    fun clearGroupFilter() {
        selectedGroupModeName = null
        selectedGroupKey = null
        selectedGroupKeys = emptySet()
        folderFilter = null
        dateFilter = null
        eventFilterName = null
        facetFilterModeName = null
        facetFilterKey = null
        placeOnly = false
        kindFilter = MediaKind.All
        returnToCalendarOnBack = false
    }

    fun selectNavItem(item: NavItem) {
        levelStack = emptyList()
        when (item.page) {
            Page.Calendar -> {
                returnToCalendarOnBack = false
                pageName = Page.Calendar.name
            }
            Page.Photos -> {
                pageName = Page.Photos.name
                selectedPaths = emptySet()
                favoriteOnly = false
                clearGroupFilter()
                item.group?.let { groupIndex = it.ordinal }
                kindFilter = MediaKind.All
                placeOnly = false
                folderFilter = null
                dateFilter = null
            }
            else -> Unit
        }
    }

    fun clearFiltersOrPop() {
        if (!popLevel()) clearGroupFilter()
    }

    fun openCalendarDay(day: LocalDate, pushLevel: () -> Unit) {
        clearGroupFilter()
        pushLevel()
        pageName = Page.Photos.name
        favoriteOnly = false
        selectedPaths = emptySet()
        sortIndex = PhotoSort.Date.ordinal
        groupIndex = GroupMode.None.ordinal
        drawerEntry = DrawerEntry.AllMedia
        dateFilter = day
        returnToCalendarOnBack = true
    }

    fun openGroup(mode: GroupMode, key: String, pushLevel: () -> Unit) {
        if (selectedGroupModeName == mode.name && selectedGroupKey == key) return
        pushLevel()
        selectedGroupModeName = mode.name
        selectedGroupKey = key
        selectedGroupKeys = emptySet()
        folderFilter = null
        dateFilter = null
        eventFilterName = null
        facetFilterModeName = null
        facetFilterKey = null
        placeOnly = false
        kindFilter = MediaKind.All
        when (mode) {
            GroupMode.Folder -> folderFilter = key
            GroupMode.Date -> dateFilter = runCatching { LocalDate.parse(key) }.getOrNull()
            GroupMode.Event -> eventFilterName = key
            GroupMode.None -> Unit
            else -> {
                facetFilterModeName = mode.name
                facetFilterKey = key
            }
        }
    }

    fun toggledGroupLayout(navConfig: NavigationConfig): NavigationConfig {
        val mode = GroupMode.entries[groupIndex]
        clearGroupFilter()
        if (mode == GroupMode.None) {
            groupIndex = GroupMode.Folder.ordinal
            return navConfig.withGroupLayout(GroupMode.Folder, GroupLayout.Groups)
        }
        val next = if (navConfig.groupLayoutFor(mode) == GroupLayout.Sections) {
            GroupLayout.Groups
        } else {
            GroupLayout.Sections
        }
        return navConfig.withGroupLayout(mode, next)
    }

    companion object {
        @Composable
        fun remember(): GalleryNavigationState {
            return rememberSaveable(
                saver = listSaver(
                    save = {
                        listOf(
                            it.pageName,
                            it.sortIndex.toString(),
                            it.groupIndex.toString(),
                            it.selectedGroupModeName.orEmpty(),
                            it.selectedGroupKey.orEmpty(),
                        )
                    },
                    restore = {
                        GalleryNavigationState(
                            initialPageName = it[0],
                            initialSortIndex = it[1].toIntOrNull() ?: 1,
                            initialGroupIndex = it[2].toIntOrNull() ?: 0,
                            initialSelectedGroupModeName = it[3].ifBlank { null },
                            initialSelectedGroupKey = it[4].ifBlank { null },
                        )
                    },
                ),
            ) { GalleryNavigationState() }
        }
    }
    fun openAllMedia() {
        pageName = Page.Photos.name
        folderFilter = null
        dateFilter = null
        eventFilterName = null
        facetFilterModeName = null
        facetFilterKey = null
        favoriteOnly = false
        kindFilter = MediaKind.All
        placeOnly = false
        sortIndex = PhotoSort.Date.ordinal
        groupIndex = GroupMode.Date.ordinal
        levelStack = emptyList()
        drawerEntry = DrawerEntry.AllMedia
        returnToCalendarOnBack = false
    }

    fun openRecent() {
        openAllMedia()
        sortIndex = PhotoSort.Added.ordinal
        drawerEntry = DrawerEntry.Recent
    }

    fun openImages() {
        openAllMedia()
        kindFilter = MediaKind.Images
        groupIndex = GroupMode.None.ordinal
        drawerEntry = DrawerEntry.Images
    }

    fun openVideos() {
        openAllMedia()
        kindFilter = MediaKind.Videos
        groupIndex = GroupMode.None.ordinal
        drawerEntry = DrawerEntry.Videos
    }

    fun openSearch() {
        pageName = Page.Search.name
        levelStack = emptyList()
        drawerEntry = DrawerEntry.Search
        returnToCalendarOnBack = false
    }

    fun openFavorites() {
        openAllMedia()
        favoriteOnly = true
        drawerEntry = DrawerEntry.Favorites
    }

}

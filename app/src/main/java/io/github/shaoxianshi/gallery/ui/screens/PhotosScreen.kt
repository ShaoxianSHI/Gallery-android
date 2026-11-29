package io.github.shaoxianshi.gallery.ui.screens

import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.ui.components.GroupCard
import io.github.shaoxianshi.gallery.ui.components.PhotosTopBar
import io.github.shaoxianshi.gallery.ui.dialogs.GridColumnsDialog
import io.github.shaoxianshi.gallery.ui.dialogs.LeaveEventsDialog
import io.github.shaoxianshi.gallery.ui.dialogs.SetEventCoverDialog
import io.github.shaoxianshi.gallery.ui.dialogs.SortDialog
import io.github.shaoxianshi.gallery.ui.gallery.*
import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.useExistingImageAsPlaceholder
import coil3.request.ImageRequest
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.ThumbnailStore
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.dateGroupKeyMatches
import io.github.shaoxianshi.gallery.core.data.settings.toDateGroupKey
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.ui.grid.GridEntry
import io.github.shaoxianshi.gallery.ui.grid.GridFastScroller
import io.github.shaoxianshi.gallery.ui.grid.GridFlightOverlay
import io.github.shaoxianshi.gallery.ui.grid.GridHeaderKind
import io.github.shaoxianshi.gallery.ui.grid.GridHeaderText
import io.github.shaoxianshi.gallery.ui.grid.GridModel
import io.github.shaoxianshi.gallery.ui.grid.GridPinchController
import io.github.shaoxianshi.gallery.ui.grid.MOSAIC_MAX_HEIGHT_FACTOR
import io.github.shaoxianshi.gallery.ui.grid.MosaicLayout
import io.github.shaoxianshi.gallery.ui.grid.buildMosaicLayout
import io.github.shaoxianshi.gallery.ui.grid.gridIsHeaderKey
import io.github.shaoxianshi.gallery.ui.grid.gridPhotoCell
import io.github.shaoxianshi.gallery.ui.grid.mosaicScrollProgress
import io.github.shaoxianshi.gallery.ui.grid.rememberMosaicFlightController
import io.github.shaoxianshi.gallery.ui.grid.ScrubberLabel
import io.github.shaoxianshi.gallery.ui.grid.dateGroupText
import io.github.shaoxianshi.gallery.ui.grid.gridPhotoKey
import io.github.shaoxianshi.gallery.ui.grid.gridDragSelect
import io.github.shaoxianshi.gallery.ui.grid.rememberGridFlightController
import io.github.shaoxianshi.gallery.ui.components.PhotoTile
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt


@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
internal fun PhotosScreen(
    libraryUri: String,
    probe: LibraryProbe?,
    photos: List<ScannedPhoto>,
    folders: List<String>,
    selected: Set<String>,
    onSelectedChange: (Set<String>) -> Unit,
    selectedGroups: Set<String>,
    onSelectedGroupsChange: (Set<String>) -> Unit,
    folderFilter: String?,
    dateFilter: LocalDate?,
    dateGroupFilter: String?,
    kindFilter: MediaKind,
    placeOnly: Boolean,
    favoriteOnly: Boolean,
    eventFilterName: String?,
    eventKindFilter: EventKind?,
    facetFilterMode: GroupMode?,
    facetFilterKey: String?,
    sortMode: PhotoSort,
    sortDescending: Boolean,
    onSelectSort: (PhotoSort) -> Unit,
    onSortDescendingChange: (Boolean) -> Unit,
    groupColumns: Int,
    onGroupColumnsChange: (Int) -> Unit,
    groupMode: GroupMode,
    onSelectGroup: (GroupMode) -> Unit,
    groupLayout: GroupLayout,
    onToggleGroupLayout: () -> Unit,
    selectedGroupMode: GroupMode?,
    selectedGroupKey: String?,
    events: List<EventEntity>,
    gridColumns: Int,
    photoMosaic: Boolean,
    mosaicColumns: Int,
    onToggleMosaic: () -> Unit,
    onMosaicColumnsChange: (Int) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    gridState: LazyGridState,
    groupGridState: LazyGridState,
    pendingScroll: GridScroll?,
    onPendingScrollConsumed: () -> Unit,
    scanning: Boolean,
    scanError: String?,
    imageLoader: ImageLoader,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFolderExternal: (String?) -> Unit,
    onOpenCalendarExternal: (LocalDate) -> Unit,
    onPick: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenGroup: (GroupMode, String) -> Unit,
    onEditEventGroup: (GroupMode, String) -> Unit,
    onSetEventCoverGroup: (GroupMode, String) -> Unit,
    onEditEventGroups: (GroupMode, Set<String>) -> Unit,
    onSetEventCover: (List<EventEntity>, String) -> Unit,
    onBackToGroups: () -> Unit,
    onOpenPhoto: (List<ScannedPhoto>, Int) -> Unit,
    onRenamePhoto: (ScannedPhoto) -> Unit,
    onOpenMovie: (EventEntity) -> Unit,
    onShareMany: (List<ScannedPhoto>) -> Unit,
    onDeleteMany: (List<ScannedPhoto>) -> Unit,
    onAssignEvent: (List<ScannedPhoto>) -> Unit,
    albumOptions: List<String>,
    onMoveMany: (List<ScannedPhoto>, String) -> Unit,
    onCopyMany: (List<ScannedPhoto>, String) -> Unit,
    onLeaveEvents: (List<ScannedPhoto>, List<EventEntity>) -> Unit,
    onClearEventCoverGroup: (GroupMode, String) -> Unit,
    onScan: () -> Unit,
    onNewAlbum: (String) -> Unit,
    onRenameAlbum: (String) -> Unit,
    displayConfig: NavigationConfig,
    modifier: Modifier = Modifier,
) {
    var sortMenuOpen by remember { mutableStateOf(false) }
    var groupMenuOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    var gridDialogOpen by remember { mutableStateOf(false) }
    var groupGridDialogOpen by remember { mutableStateOf(false) }
    var sortDialogOpen by remember { mutableStateOf(false) }
    var albumTransfer by remember { mutableStateOf<AlbumTransfer?>(null) }
    var slideshowLaunch by remember { mutableStateOf<SlideshowLaunch?>(null) }
    var coverTarget by remember { mutableStateOf<ScannedPhoto?>(null) }
    var leaveEventTargets by remember { mutableStateOf<List<ScannedPhoto>?>(null) }
    // 扫描也会由打开 App、换库、编辑返回等自动触发，这些时候保持静默。
    // 只有用户下拉刷新（或它触发的那次扫描）才显示转圈，扫描结束再收起。
    var pullRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(scanning) {
        if (!scanning) pullRefreshing = false
    }
    // 长按拖动多选需要在同一个手势里连续读写选择状态，不能等重组后的参数。
    // 这里保留一份实时镜像：格子的点击/长按回调也走它，保证镜像立即更新。
    val selectedState = remember { mutableStateOf(selected) }
    if (selectedState.value != selected) selectedState.value = selected
    val selectedGroupsState = remember { mutableStateOf(selectedGroups) }
    if (selectedGroupsState.value != selectedGroups) {
        selectedGroupsState.value = selectedGroups
    }
    // 拖动选择期间禁用捏合切列数。
    val dragSelectActive = remember { mutableStateOf(false) }
    fun updateSelection(next: Set<String>) {
        if (next == selectedState.value) return
        selectedState.value = next
        onSelectedChange(next)
    }
    fun updateSelectedGroups(next: Set<String>) {
        if (next == selectedGroupsState.value) return
        selectedGroupsState.value = next
        onSelectedGroupsChange(next)
    }
    val dateGrouping = displayConfig.dateGrouping
    val visiblePhotos = remember(
        events,
        photos,
        folderFilter,
        dateFilter,
        dateGroupFilter,
        sortMode,
        sortDescending,
        kindFilter,
        placeOnly,
        favoriteOnly,
        eventFilterName,
        eventKindFilter,
        facetFilterMode,
        facetFilterKey,
    ) {
        val filtered = photos.filter { photo ->
            (kindFilter == MediaKind.All ||
                (kindFilter == MediaKind.Videos) == photo.isVideo) &&
                (!placeOnly || !photo.city.isNullOrBlank()) &&
                (!favoriteOnly || photo.favorite) &&
                (folderFilter == null || photo.folder == folderFilter) &&
                (dateFilter == null || photo.localDate() == dateFilter) &&
                (
                    dateGroupFilter == null ||
                        dateGroupKeyMatches(photo.localDate(), dateGroupFilter)
                    ) &&
                (
                    eventFilterName == null ||
                        photoMatchesEventName(photo, eventFilterName)
                    ) &&
                (
                    eventKindFilter == null ||
                        photoHasEventOfKind(photo, eventKindFilter, events)
                    ) &&
                (
                    facetFilterMode == null ||
                        facetFilterKey == null ||
                        photoMatchesGroup(photo, facetFilterMode, facetFilterKey, events)
                    )
        }
        sortPhotos(filtered, sortMode, sortDescending)
    }
    val selectedPhotos = remember(visiblePhotos, selected) {
        visiblePhotos.filter { it.relPath in selected }
    }
    val locale = LocalLocale.current.platformLocale
    val showEmptyAlbums = folderFilter == null &&
        dateFilter == null &&
        eventFilterName == null &&
        facetFilterMode == null &&
        facetFilterKey == null &&
        kindFilter == MediaKind.All &&
        !placeOnly &&
        !favoriteOnly
    val groups = remember(
        visiblePhotos,
        folders,
        showEmptyAlbums,
        groupMode,
        sortDescending,
        events,
        dateGrouping,
    ) {
        fun multiGroup(
            keysOf: (ScannedPhoto) -> List<String>,
        ): List<Pair<String, List<ScannedPhoto>>> {
            val grouped = linkedMapOf<String, MutableList<ScannedPhoto>>()
            visiblePhotos.forEach { photo ->
                keysOf(photo).distinct().forEach { key ->
                    grouped.getOrPut(key) { mutableListOf() }.add(photo)
                }
            }
            return grouped.toList().sortedBy { it.first }
        }
        when (groupMode) {
            GroupMode.Date -> visiblePhotos
                .groupBy { it.localDate().toDateGroupKey(dateGrouping) }
                .toList()
                .sortedByDescending { it.first }

            GroupMode.Folder -> {
                val grouped = visiblePhotos.groupBy { it.folder }.toMutableMap()
                if (showEmptyAlbums) {
                    folders.filter { it.isNotBlank() && it !in grouped }
                        .forEach { grouped[it] = emptyList() }
                }
                grouped.toList().sortedBy { it.first }
            }

            GroupMode.Camera -> visiblePhotos
                .groupBy { it.camera?.takeIf { c -> c.isNotBlank() } ?: "未知相机" }
                .toList()
                .sortedBy { it.first }

            GroupMode.Lens -> visiblePhotos
                .groupBy { it.lens?.takeIf { l -> l.isNotBlank() } ?: "未知镜头" }
                .toList()
                .sortedBy { it.first }

            GroupMode.Format -> visiblePhotos
                .groupBy { it.name.substringAfterLast('.', "").uppercase() }
                .toList()
                .sortedBy { it.first }

            GroupMode.Place -> visiblePhotos
                .groupBy { it.city?.takeIf { c -> c.isNotBlank() } ?: "未知地点" }
                .toList()
                .sortedBy { it.first }

            GroupMode.Region -> visiblePhotos
                .groupBy {
                    it.region?.takeIf { r -> r.isNotBlank() }
                        ?: it.country?.takeIf { c -> c.isNotBlank() }
                        ?: "未知地区"
                }
                .toList()
                .sortedBy { it.first }

            GroupMode.Event -> multiGroup { eventGroupKeysOf(it, eventKindFilter, events) }

            GroupMode.EventSource -> multiGroup { eventFieldKeysOf(it, "source", events) }

            GroupMode.EventRating -> multiGroup { eventFieldKeysOf(it, "rating", events) }

            GroupMode.EventDestination -> multiGroup { eventFieldKeysOf(it, "destination", events) }

            GroupMode.EventShowType -> multiGroup { eventFieldKeysOf(it, "show_type", events) }

            GroupMode.EventPlatform -> multiGroup { eventFieldKeysOf(it, "platform", events) }

            GroupMode.EventTransport -> multiGroup { eventFieldKeysOf(it, "transport", events) }

            GroupMode.EventCompanions -> multiGroup { eventFieldKeysOf(it, "companions", events) }

            GroupMode.EventCity -> multiGroup { eventFieldKeysOf(it, "city", events) }

            GroupMode.EventVenue -> multiGroup { eventFieldKeysOf(it, "venue", events) }

            GroupMode.EventArtist -> multiGroup { eventFieldKeysOf(it, "artist", events) }

            GroupMode.EventGuests -> multiGroup { eventFieldKeysOf(it, "guests", events) }

            GroupMode.EventCreator -> multiGroup { eventFieldKeysOf(it, "creator", events) }

            GroupMode.EventDirector -> multiGroup { eventFieldKeysOf(it, "director", events) }

            GroupMode.EventActors -> multiGroup { eventFieldKeysOf(it, "actors", events) }

            GroupMode.EventLabel -> multiGroup { eventFieldKeysOf(it, "label", events) }

            GroupMode.EventTags -> multiGroup { eventFieldKeysOf(it, "tags", events) }

            GroupMode.EventDeveloper -> multiGroup { eventFieldKeysOf(it, "developer", events) }

            GroupMode.EventGenres -> multiGroup { eventFieldKeysOf(it, "genres", events) }

            GroupMode.EventGameStatus -> multiGroup { eventFieldKeysOf(it, "status", events) }

            GroupMode.None -> emptyList()
        }.let { sortedGroups(groupMode, it, sortDescending, events) }
    }
    val selectedGroupPhotos = remember(groups, selectedGroups) {
        groups.filter { it.first in selectedGroups }.flatMap { it.second }
    }
    // 分区模式把各组照片按屏幕顺序摊平，大图翻页可以越过组边界继续到下一组/上一组。
    val sectionPhotos = remember(groups) { groups.flatMap { it.second } }
    // layoutInfo 在每次测量时都会被替换成新实例，且用的是 neverEqualPolicy。
    // 直接在组合里读 totalItemsCount 会让整个 PhotosScreen 每滚一帧重组合一次，
    // 所以先收进 derivedStateOf：只有条目数真正变化时才触发。
    val gridItemCount by remember { derivedStateOf { gridState.layoutInfo.totalItemsCount } }
    val groupGridItemCount by remember { derivedStateOf { groupGridState.layoutInfo.totalItemsCount } }
    LaunchedEffect(
        pendingScroll,
        groupMode,
        groupLayout,
        gridItemCount,
        groupGridItemCount,
    ) {
        val pending = pendingScroll ?: return@LaunchedEffect
        val target = if (pending.groupCards) groupGridState else gridState
        val count = target.layoutInfo.totalItemsCount
        if (count <= 0) return@LaunchedEffect
        target.scrollToItem(
            pending.index.coerceIn(0, count - 1),
            pending.offset,
        )
        onPendingScrollConsumed()
    }
    val scrubberLabels = remember(visiblePhotos, groupMode, groups) {
        val labels = mutableListOf<ScrubberLabel?>()
        if (groupMode == GroupMode.None) {
            visiblePhotos.forEach {
                val date = it.localDate()
                labels += ScrubberLabel(date.year, date.monthValue)
            }
        } else {
            groups.forEach { (title, items) ->
                labels += if (groupMode == GroupMode.Date) {
                    dateGroupScrubberLabel(title)
                } else {
                    null
                }
                items.forEach {
                    val date = it.localDate()
                    labels += ScrubberLabel(date.year, date.monthValue)
                }
            }
        }
        labels
    }
    // 分组卡片的快速滚动条：日期/事件有月份就显示月份气泡，其余分组只显示滑块。
    val groupScrubberLabels = remember(groups, groupMode, events) {
        groups.map { (title, _) ->
            when (groupMode) {
                GroupMode.Date -> dateGroupScrubberLabel(title)
                GroupMode.Event -> events.firstOrNull { it.name == title }?.startedOn
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?.let { ScrubberLabel(it.year, it.monthValue) }
                else -> null
            }
        }
    }
    val density = LocalDensity.current
    // 缩略图按格子实际像素取尺寸：4 列时约 260px，用 256 的缓存直接 1:1 显示，
    // 比一律用 512 少 4 倍解码像素，Coil 的位图内存缓存也能多放 4 倍缩略图。
    val screenWidthPx = with(density) {
        LocalConfiguration.current.screenWidthDp.dp.roundToPx()
    }
    val windowWidthPx = screenWidthPx
    val tileSizePx = remember(gridColumns, windowWidthPx, density) {
        val widthPx = if (windowWidthPx > 0) {
            windowWidthPx.toFloat()
        } else {
            with(density) { 411.dp.toPx() }
        }
        val contentPx = widthPx -
            2f * with(density) { 12.dp.toPx() } -
            (gridColumns - 1).coerceAtLeast(0) * with(density) { 4.dp.toPx() }
        (contentPx / gridColumns.coerceAtLeast(1)).roundToInt().coerceAtLeast(1)
    }
    val mosaicTileSizePx = remember(mosaicColumns, windowWidthPx, density) {
        val widthPx = if (windowWidthPx > 0) {
            windowWidthPx.toFloat()
        } else {
            with(density) { 411.dp.toPx() }
        }
        val contentPx = widthPx -
            2f * with(density) { 12.dp.toPx() } -
            (mosaicColumns - 1).coerceAtLeast(0) * with(density) { 4.dp.toPx() }
        (contentPx / mosaicColumns.coerceAtLeast(1)).roundToInt().coerceAtLeast(1)
    }
    val thumbnailEdge = remember(tileSizePx) { ThumbnailStore.edgeForCell(tileSizePx) }
    // 分组卡片封面按事件名 / URI 查表，避免每张卡片线性扫全库照片。
    val coverByUri = remember(photos) { photos.associateBy { it.uri.toString() } }
    val eventByName = remember(events) { events.associateBy { it.name } }
    val groupSpacingPx = with(density) { 10.dp.toPx() }
    val groupPaddingPx = with(density) { 12.dp.toPx() }
    fun groupGridMetrics(): Pair<Float, Float> {
        val info = groupGridState.layoutInfo
        val total = info.totalItemsCount
        val viewport = info.viewportSize.height.toFloat().coerceAtLeast(1f)
        if (total <= 0) return 0f to 0f
        val columns = groupColumns.coerceAtLeast(1)
        val first = info.visibleItemsInfo.firstOrNull()
        val cardHeight = first?.size?.height?.toFloat()?.takeIf { it > 0f } ?: 1f
        val row = (first?.index ?: 0) / columns
        val modelY = groupPaddingPx + row * (cardHeight + groupSpacingPx)
        val originY = (first?.offset?.y?.toFloat() ?: 0f) - modelY
        val scroll = (-groupPaddingPx - originY).coerceAtLeast(0f)
        val rows = (total + columns - 1) / columns
        val contentHeight = groupPaddingPx * 2f +
            rows * cardHeight + (rows - 1).coerceAtLeast(0) * groupSpacingPx
        val maxScroll = (contentHeight - viewport).coerceAtLeast(0f)
        val progress = if (maxScroll > 0f) {
            (scroll / maxScroll).coerceIn(0f, 1f)
        } else {
            0f
        }
        return progress to contentHeight
    }

    // 网格的全部内容只由这一份不可变模型描述。分组/筛选一变就产生新实例，
    // 过渡控制器以它为 key 随之重建，旧层的标题和照片不可能再画到新层上。
    val gridModel = remember(visiblePhotos, groups, groupMode) {
        val headerKind = when (groupMode) {
            GroupMode.Date -> GridHeaderKind.Date
            GroupMode.Folder -> GridHeaderKind.Folder
            GroupMode.Event -> GridHeaderKind.Event
            else -> GridHeaderKind.Other
        }
        val entries = if (groupMode == GroupMode.None) {
            visiblePhotos.map { GridEntry(gridPhotoKey(null, it), it) }
        } else {
            buildList {
                groups.forEach { (title, items) ->
                    add(GridEntry("header:$title", null, title, headerKind))
                    items.forEach { add(GridEntry(gridPhotoKey(title, it), it)) }
                }
            }
        }
        GridModel(entries = entries, headerKind = headerKind)
    }
    val gridFlight = rememberGridFlightController(gridState, gridModel)
    // 拖动多选的顺序表：照片按网格顺序排列，分组卡片按标题排列。
    val photoDragKeys = remember(gridModel) {
        gridModel.entries.mapNotNull { it.photo?.relPath }
    }
    val photoDragIndexAt = remember(gridModel) {
        val map = HashMap<Any, Int>(gridModel.entries.size)
        var index = -1
        gridModel.entries.forEach { entry ->
            if (entry.photo != null) {
                index++
                map[entry.key] = index
            }
        }
        map
    }
    val groupDragKeys = remember(groups) { groups.map { it.first } }
    val groupDragIndexAt = remember(groups) {
        groups.withIndex().associate { (index, group) -> group.first to index }
    }
    val photoDragSelectModifier = Modifier.gridDragSelect(
        gridState = gridState,
        keys = photoDragKeys,
        selected = selectedState,
        onSelectionChange = ::updateSelection,
        indexAt = { key -> photoDragIndexAt[key] },
        onDragStateChange = { dragSelectActive.value = it },
    )
    val groupDragSelectModifier = Modifier.gridDragSelect(
        gridState = groupGridState,
        keys = groupDragKeys,
        selected = selectedGroupsState,
        onSelectionChange = ::updateSelectedGroups,
        indexAt = { key -> (key as? String)?.let(groupDragIndexAt::get) },
        onDragStateChange = { dragSelectActive.value = it },
    )
    val hasFilter = folderFilter != null || dateFilter != null || dateGroupFilter != null ||
        placeOnly || eventFilterName != null || facetFilterMode != null
    val openedGroup = if (selectedGroupMode != null && selectedGroupKey != null) {
        selectedGroupMode to selectedGroupKey
    } else {
        null
    }
    // 从日历点进来的单日视图：只保留日期筛选，不显示筛选胶囊，标题直接显示日期。
    val calendarDayView = dateFilter != null &&
        groupMode == GroupMode.None &&
        openedGroup == null &&
        folderFilter == null &&
        eventFilterName == null &&
        facetFilterMode == null &&
        facetFilterKey == null
    // 日历单日视图在按钮和菜单上按“已打开的分组”处理，只是格子绘制不同。
    val topBarOpenedGroup = openedGroup ?: if (calendarDayView) {
        GroupMode.Date to dateFilter.toString()
    } else {
        null
    }
    val title = when {
        selected.isNotEmpty() -> stringResource(R.string.selected_count, selected.size)
        selectedGroups.isNotEmpty() -> if (selectedGroups.size == 1) {
            selectedGroups.first()
        } else {
            stringResource(R.string.groups_selected, selectedGroups.size)
        }

        topBarOpenedGroup != null -> if (topBarOpenedGroup.first == GroupMode.Date) {
            dateGroupText(topBarOpenedGroup.second)
        } else {
            topBarOpenedGroup.second
        }
        else -> probe?.displayName ?: stringResource(R.string.photos_title)
    }
    val filterText = buildString {
        if (groupMode != GroupMode.None) {
            append("group:").append(
                when (groupMode) {
                    GroupMode.Date -> "date"
                    GroupMode.Folder -> "folder"
                    GroupMode.Camera -> "camera"
                    GroupMode.Lens -> "lens"
                    GroupMode.Format -> "format"
                    GroupMode.Place -> "place"
                    GroupMode.Region -> "region"
                    GroupMode.Event -> "event"
                    GroupMode.EventSource -> "event_source"
                    GroupMode.EventRating -> "event_rating"
                    GroupMode.EventDestination -> "event_destination"
                    GroupMode.EventShowType -> "event_show_type"
                    GroupMode.EventPlatform -> "event_platform"
                    GroupMode.EventTransport -> "event_transport"
                    GroupMode.EventCompanions -> "event_companions"
                    GroupMode.EventCity -> "event_city"
                    GroupMode.EventVenue -> "event_venue"
                    GroupMode.EventArtist -> "event_artist"
                    GroupMode.EventGuests -> "event_guests"
                    GroupMode.EventCreator -> "event_creator"
                    GroupMode.EventDirector -> "event_director"
                    GroupMode.EventActors -> "event_actors"
                    GroupMode.EventLabel -> "event_label"
                    GroupMode.EventTags -> "event_tags"
                    GroupMode.EventDeveloper -> "event_developer"
                    GroupMode.EventGenres -> "event_genres"
                    GroupMode.EventGameStatus -> "event_gamestatus"
                    GroupMode.None -> ""
                },
            )
        }
        folderFilter?.let {
            if (isNotEmpty()) append("; ")
            append("folder:").append(it.ifBlank { "/" })
        }
        (dateGroupFilter ?: dateFilter?.toString())?.let {
            if (isNotEmpty()) append("; ")
            append("date:").append(it)
        }
        eventFilterName?.let {
            if (isNotEmpty()) append("; ")
            append("event:").append(it)
        }
    }
    val insideFilteredLevel = folderFilter != null ||
        dateFilter != null ||
        dateGroupFilter != null ||
        eventFilterName != null ||
        (facetFilterMode != null && facetFilterKey != null) ||
        selectedGroupKey != null
    // 进入某个组/文件夹后，这一层已经是照片列表；再画组卡片会变成“组里只有一个组”。
    val showGroupCards = groupLayout == GroupLayout.Groups &&
        groupMode != GroupMode.None &&
        !insideFilteredLevel

    // 马赛克只作用于照片缩略图；分组卡片仍走上面的普通网格。
    val mosaicEnabled = photoMosaic && !showGroupCards
    val gridPaddingPx = with(density) { 12.dp.toPx() }
    val gridSpacingPx = with(density) { 4.dp.toPx() }
    var measuredHeaderHeightPx by remember { mutableFloatStateOf(0f) }
    val mosaicViewportWidthPx = windowWidthPx.takeIf { it > 0 }
        ?: with(density) { 411.dp.toPx() }.roundToInt()
    // 1 像素 = 1 跨度。这样 span 取整最多差 0.5px，不会让没变大的行
    // 因为跨度取整产生 4px 级别的横向差异。
    val mosaicSpanCount = (mosaicViewportWidthPx - gridPaddingPx * 2f)
        .roundToInt()
        .coerceAtLeast(1)
    LaunchedEffect(gridState, mosaicEnabled) {
        if (!mosaicEnabled) return@LaunchedEffect
        snapshotFlow {
            gridState.layoutInfo.visibleItemsInfo
                .firstOrNull { gridIsHeaderKey(it.key) }
                ?.size?.height
        }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { measuredHeaderHeightPx = it.toFloat() }
    }
    val mosaicHeaderHeightPx = measuredHeaderHeightPx.takeIf { it > 0f }
        ?: with(density) { 36.dp.toPx() }
    val mosaicEntries = remember(gridModel, openedGroup, mosaicEnabled) {
        when {
            !mosaicEnabled -> emptyList()
            openedGroup == null -> gridModel.entries
            else -> gridModel.entries.filter { it.photo != null }
        }
    }
    val mosaicLayout: MosaicLayout? = remember(
        mosaicEnabled,
        mosaicEntries,
        mosaicViewportWidthPx,
        mosaicSpanCount,
        mosaicColumns,
        density,
        mosaicHeaderHeightPx,
    ) {
        if (!mosaicEnabled || mosaicEntries.isEmpty()) return@remember null
        val contentWidth = mosaicViewportWidthPx - gridPaddingPx * 2f
        val targetTile = gridPhotoCell(
            viewportWidth = mosaicViewportWidthPx,
            columns = mosaicColumns,
            spacing = gridSpacingPx,
            padding = gridPaddingPx,
        )
        buildMosaicLayout(
            entries = mosaicEntries,
            targetTilePx = targetTile,
            contentWidthPx = contentWidth,
            spacingPx = gridSpacingPx,
            paddingPx = gridPaddingPx,
            headerHeightPx = if (mosaicEntries.any { it.photo == null }) {
                mosaicHeaderHeightPx
            } else {
                0f
            },
            spanCount = mosaicSpanCount,
        )
    }
    val mosaicActive = mosaicEnabled && mosaicLayout != null
    val mosaicFlight = rememberMosaicFlightController(
        gridState = gridState,
        entries = mosaicEntries,
        headerHeightPx = mosaicHeaderHeightPx,
        paddingPx = gridPaddingPx,
        spacingPx = gridSpacingPx,
        spanCount = mosaicSpanCount,
    )
    LaunchedEffect(mosaicActive) {
        if (mosaicActive) gridFlight.cancel() else mosaicFlight.cancel()
    }
    val gridThumbnailEdge = if (mosaicActive) {
        // 马赛克行高最大到基础格子的 2.4 倍；按最大格子选缩略图，
        // 缩放到 2 列时不会糊，缩到 6 列时也不白解 512。
        ThumbnailStore.edgeForCell(
            (mosaicTileSizePx * MOSAIC_MAX_HEIGHT_FACTOR).roundToInt(),
        )
    } else {
        thumbnailEdge
    }
    // 过渡期间隐藏的真实网格仍会重组；沿用旧缩略图边长，避免它在飞行时
    // 同时生成 / 解码新一档缩略图，抢主线程让动画发抖。
    val renderThumbnailEdge = if (mosaicActive && mosaicFlight.animating) {
        mosaicFlight.flight?.thumbnailEdge ?: gridThumbnailEdge
    } else {
        gridThumbnailEdge
    }
    val photoSequence = if (groupMode == GroupMode.None) visiblePhotos else sectionPhotos
    val mosaicScrubberLabels = remember(mosaicLayout) {
        mosaicLayout?.items?.map { item ->
            item.entry?.photo?.let { photo ->
                val date = photo.localDate()
                ScrubberLabel(date.year, date.monthValue)
            }
        }
    }

    // 滚动时提前把视野前后各一屏缩略图解码进 Coil 的内存缓存。
    // 格子真正进入视野时直接命中缓存，不再先显示空位再等解码（约 30–50ms）。
    if (!showGroupCards && visiblePhotos.isNotEmpty()) {
        val context = LocalContext.current
        LaunchedEffect(
            gridState,
            gridModel,
            renderThumbnailEdge,
            mosaicActive,
            mosaicLayout,
        ) {
            // 马赛克条目之间可能有空白占位，预取时用它自己的条目顺序，
            // 否则滚动后取到的“第 N 项”会错位。
            val entries: List<GridEntry?> = if (mosaicActive) {
                mosaicLayout?.items?.map { it.entry }.orEmpty()
            } else {
                gridModel.entries
            }
            if (entries.isEmpty()) return@LaunchedEffect
            val wanted = MutableStateFlow<IntRange?>(null)
            launch {
                snapshotFlow {
                    val info = gridState.layoutInfo
                    val first = info.visibleItemsInfo.firstOrNull()?.index
                        ?: return@snapshotFlow null
                    val last = info.visibleItemsInfo.lastOrNull()?.index
                        ?: return@snapshotFlow null
                    val base = if (mosaicActive) 12 else gridColumns * 4
                    val span = (last - first + 1).coerceAtLeast(base)
                    ((first - span).coerceAtLeast(0))..(last + span)
                }
                    .filterNotNull()
                    .collect { wanted.value = it }
            }
            val prefetched = HashSet<Int>()
            wanted.filterNotNull().collect { range ->
                val missing = range.filter { it in entries.indices && it !in prefetched }
                if (missing.isEmpty()) return@collect
                missing.forEach { prefetched += it }
                missing.chunked(4).forEach { chunk ->
                    coroutineScope {
                        chunk.map { index ->
                            async {
                                val photo = entries[index]?.photo ?: return@async
                                val file = withContext(Dispatchers.IO) {
                                    ThumbnailStore.cached(context, photo, renderThumbnailEdge)
                                        ?: ThumbnailStore.ensure(context, photo, renderThumbnailEdge)
                                } ?: return@async
                                val request = ImageRequest.Builder(context)
                                    .data(file)
                                    .size(renderThumbnailEdge)
                                    .useExistingImageAsPlaceholder(true)
                                    .build()
                                runCatching { imageLoader.execute(request) }
                            }
                        }.awaitAll()
                    }
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        PhotosTopBar(
            title = title,
            folderExternalEnabled = true,
            selectedGroups = selectedGroups,
            visibleGroupKeys = groups.map { it.first },
            onSelectedGroupsChange = onSelectedGroupsChange,
            openedGroup = topBarOpenedGroup,
            selected = selected,
            selectedPhotos = selectedPhotos,
            visiblePhotos = visiblePhotos,
            selectedGroupPhotos = selectedGroupPhotos,
            filterText = filterText,
            groupMode = groupMode,
            groupLayout = groupLayout,
            showGroupCards = showGroupCards,
            mosaic = mosaicEnabled,
            displayConfig = displayConfig,
            onBackToGroups = onBackToGroups,
            onOpenDrawer = onOpenDrawer,
            onEditEventGroups = onEditEventGroups,
            onShareMany = onShareMany,
            onTransferMany = { items, copy -> albumTransfer = AlbumTransfer(items, copy) },
            onDeleteMany = onDeleteMany,
            onRenamePhoto = onRenamePhoto,
            onOpenMovie = onOpenMovie,
            onLeaveEventPhotos = { targets -> leaveEventTargets = targets },
            onClearEventCoverGroup = onClearEventCoverGroup,
            events = events,
            onSelectedChange = onSelectedChange,
            onEditEventGroup = onEditEventGroup,
            onSetEventCoverGroup = onSetEventCoverGroup,
            onOpenSearch = onOpenSearch,
            onOpenFolderExternal = { folder ->
                if (calendarDayView) {
                    dateFilter?.let(onOpenCalendarExternal)
                } else {
                    onOpenFolderExternal(folder)
                }
            },
            onSetCoverTarget = { coverTarget = it },
            onAssignEvent = onAssignEvent,
            onToggleGroupLayout = onToggleGroupLayout,
            onOpenSortDialog = { sortDialogOpen = true },
            onOpenGridDialog = { gridDialogOpen = true },
            onOpenGroupGridDialog = { groupGridDialogOpen = true },
            onToggleMosaic = onToggleMosaic,
            onStartSlideshow = { list ->
                SlideshowLaunch.from(list)?.let { slideshowLaunch = it }
            },
            onNewAlbum = onNewAlbum,
            onRenameAlbum = onRenameAlbum,
        )

        // 进入分组后，分组名已经在顶栏标题里；不再重复显示筛选胶囊。
        if (hasFilter && openedGroup == null && !calendarDayView) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                folderFilter?.let { folder ->
                    InputChip(
                        selected = true,
                        onClick = onClearFilters,
                        label = {
                            Text(folder.ifBlank { stringResource(R.string.folders_root) })
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.folder_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
                dateFilter?.let { day ->
                    InputChip(
                        selected = true,
                        onClick = onClearFilters,
                        label = { Text(day.toString()) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.folder_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
                eventFilterName?.let { name ->
                    InputChip(
                        selected = true,
                        onClick = onClearFilters,
                        label = { Text(name) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.folder_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
                facetFilterMode?.let { mode ->
                    InputChip(
                        selected = true,
                        onClick = onClearFilters,
                        label = { Text(facetFilterKey.orEmpty()) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.folder_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }

        when {
            libraryUri.isBlank() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onPick) {
                    Text(stringResource(R.string.probe_pick))
                }
            }

            photos.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Button(onClick = onScan, enabled = !scanning) {
                    Text(
                        stringResource(
                            if (scanning) R.string.scan_working else R.string.scan_start,
                        ),
                    )
                }
                scanError?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.scan_error, it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            showGroupCards -> {
                val currentGroupColumns by rememberUpdatedState(groupColumns)
                val currentOnGroupColumnsChange by rememberUpdatedState(onGroupColumnsChange)
                val groupPinch = remember { GridPinchController(2, 4) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .then(groupDragSelectModifier),
                ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(groupColumns),
                    state = groupGridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(groupMode) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                groupPinch.begin()
                                var pinchActive = false
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } >= 2 &&
                                        !dragSelectActive.value
                                    ) {
                                        pinchActive = true
                                        val zoom = event.calculateZoom()
                                        if (zoom != 1f) {
                                            val next = groupPinch.next(
                                                currentColumns = currentGroupColumns,
                                                zoom = zoom,
                                            )
                                            if (next != null) {
                                                currentOnGroupColumnsChange(next)
                                            }
                                        }
                                    }
                                    // 同上：捏合期间（包括抬起一根手指之后）全部消费。
                                    if (pinchActive) {
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                items(groups, key = { it.first }) { (groupTitle, items) ->
                    val eventCover = if (groupMode == GroupMode.Event) {
                        eventByName[groupTitle]?.coverUri?.let(coverByUri::get)
                    } else {
                        null
                    }
                    val allPhotosSelected = items.isNotEmpty() &&
                        items.all { it.relPath in selected }
                    GroupCard(
                        modifier = Modifier
                            .animateItem()
                            .animateContentSize(),
                        selected = groupTitle in selectedGroups || allPhotosSelected,
                        onLongClick = {
                            val current = selectedGroupsState.value
                            updateSelectedGroups(
                                if (groupTitle in current) {
                                    current - groupTitle
                                } else {
                                    current + groupTitle
                                },
                            )
                        },
                        title = when {
                            groupMode == GroupMode.Date -> dateGroupText(groupTitle)
                            groupMode == GroupMode.Folder && groupTitle.isBlank() ->
                                stringResource(R.string.folders_root)
                            groupMode == GroupMode.Event && groupTitle == "未分组事件" ->
                                stringResource(R.string.event_unassigned)
                            else -> groupTitle
                        },
                        count = items.size,
                        cover = eventCover ?: items.firstOrNull(),
                        imageLoader = imageLoader,
                        onClick = {
                            val current = selectedGroupsState.value
                            if (current.isNotEmpty()) {
                                updateSelectedGroups(
                                    if (groupTitle in current) {
                                        current - groupTitle
                                    } else {
                                        current + groupTitle
                                    },
                                )
                            } else {
                                onOpenGroup(groupMode, groupTitle)
                            }
                        },
                    )
                }
                }
                if (groups.isNotEmpty()) {
                    GridFastScroller(
                        labels = groupScrubberLabels,
                        state = groupGridState,
                        progressProvider = { groupGridMetrics().first },
                        contentHeightProvider = { groupGridMetrics().second },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(96.dp),
                    )
                }
                }
            }

            else -> {
                val currentColumns by rememberUpdatedState(gridColumns)
                val currentThumbnailEdge by rememberUpdatedState(thumbnailEdge)
                val currentOnColumnsChange by rememberUpdatedState(onGridColumnsChange)
                val currentMosaic by rememberUpdatedState(mosaicActive)
                val currentMosaicColumns by rememberUpdatedState(mosaicColumns)
                val currentOnMosaicColumnsChange by rememberUpdatedState(onMosaicColumnsChange)
                val currentGridThumbnailEdge by rememberUpdatedState(gridThumbnailEdge)
                val pinch = remember { GridPinchController(2, 6) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .pointerInput(gridModel, mosaicFlight) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                pinch.begin()
                                var pinchActive = false
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } >= 2 &&
                                        !dragSelectActive.value
                                    ) {
                                        pinchActive = true
                                        val zoom = event.calculateZoom()
                                        if (zoom != 1f) {
                                            val columns = if (currentMosaic) {
                                                currentMosaicColumns
                                            } else {
                                                currentColumns
                                            }
                                            val next = pinch.next(
                                                currentColumns = columns,
                                                zoom = zoom,
                                                canStep = if (currentMosaic) {
                                                    true
                                                } else {
                                                    !gridFlight.animating
                                                },
                                            )
                                            if (next != null) {
                                                if (currentMosaic) {
                                                    // 和普通网格同一套过渡：先盖住旧画面，
                                                    // 换成新格子大小后再从旧位置飞到新位置。
                                                    mosaicFlight.start(
                                                        columns = currentMosaicColumns,
                                                        targetColumns = next,
                                                        thumbnailEdge = currentGridThumbnailEdge,
                                                        onColumnsChange =
                                                            currentOnMosaicColumnsChange,
                                                    )
                                                } else {
                                                    gridFlight.start(
                                                        columns = columns,
                                                        targetColumns = next,
                                                        thumbnailEdge = currentThumbnailEdge,
                                                        onColumnsChange = currentOnColumnsChange,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    // 捏合一旦开始，整组手势的位移都归捏合处理。
                                    // 只消费“两指仍按下”的帧是不够的：先抬起一根手指后，
                                    // 剩下那根手指的移动会被 LazyGrid 当成拖动，抬手时
                                    // 还会甩出 fling，快速滚动条就会跟着跳一下。
                                    if (pinchActive) {
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .then(photoDragSelectModifier),
                ) {
                PullToRefreshBox(
                    isRefreshing = pullRefreshing,
                    onRefresh = {
                        pullRefreshing = true
                        onScan()
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(
                            if (mosaicActive) mosaicSpanCount else gridColumns,
                        ),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val hidden = if (mosaicActive) {
                                    mosaicFlight.hidden
                                } else {
                                    gridFlight.hidden
                                }
                                alpha = if (hidden) 0f else 1f
                            },
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = if (mosaicActive) {
                            Arrangement.spacedBy(0.dp)
                        } else {
                            Arrangement.spacedBy(4.dp)
                        },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (visiblePhotos.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = stringResource(R.string.folder_filter_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(24.dp),
                                )
                            }
                        }
                        val layout = mosaicLayout
                        if (mosaicActive && layout != null) {
                            layout.items.forEach { layoutItem ->
                                val entry = layoutItem.entry
                                val photo = entry?.photo
                                when {
                                    layoutItem.spacer -> item(
                                        key = layoutItem.key,
                                        span = { GridItemSpan(layoutItem.span) },
                                    ) {
                                        Spacer(
                                            Modifier.height(
                                                with(density) {
                                                    layoutItem.heightPx.toDp()
                                                },
                                            ),
                                        )
                                    }

                                    photo == null -> item(
                                        key = layoutItem.key,
                                        span = { GridItemSpan(layoutItem.span) },
                                    ) {
                                        GridHeaderText(
                                            title = entry?.headerTitle.orEmpty(),
                                            kind = entry?.headerKind ?: GridHeaderKind.Other,
                                        )
                                    }

                                    else -> {
                                        val safeEntry = entry ?: return@forEach
                                        val photoIndex = photoDragIndexAt[safeEntry.key] ?: 0
                                        item(
                                            key = safeEntry.key,
                                            span = { GridItemSpan(layoutItem.span) },
                                        ) {
                                            PhotoTile(
                                                photo = photo,
                                                imageLoader = imageLoader,
                                                thumbnailEdge = renderThumbnailEdge,
                                                mosaic = true,
                                                selected = photo.relPath in selected,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(
                                                        with(density) {
                                                            layoutItem.heightPx.toDp()
                                                        },
                                                    )
                                                    .then(
                                                        if (layoutItem.trailingGapPx > 0f) {
                                                            Modifier.padding(
                                                                end = with(density) {
                                                                    layoutItem.trailingGapPx.toDp()
                                                                },
                                                            )
                                                        } else {
                                                            Modifier
                                                        },
                                                    ),
                                                onClick = {
                                                    val current = selectedState.value
                                                    if (current.isEmpty()) {
                                                        onOpenPhoto(photoSequence, photoIndex)
                                                    } else {
                                                        updateSelection(
                                                            if (photo.relPath in current) {
                                                                current - photo.relPath
                                                            } else {
                                                                current + photo.relPath
                                                            },
                                                        )
                                                    }
                                                },
                                                onLongClick = {
                                                    val current = selectedState.value
                                                    updateSelection(
                                                        if (photo.relPath in current) {
                                                            current - photo.relPath
                                                        } else {
                                                            current + photo.relPath
                                                        },
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (groupMode == GroupMode.None) {
                            itemsIndexed(
                                visiblePhotos,
                                key = { _, photo -> gridPhotoKey(null, photo) },
                            ) { index, photo ->
                                PhotoTile(
                                    photo = photo,
                                    imageLoader = imageLoader,
                                    thumbnailEdge = thumbnailEdge,
                                    selected = photo.relPath in selected,
                                    onClick = {
                                        val current = selectedState.value
                                        if (current.isEmpty()) {
                                            onOpenPhoto(visiblePhotos, index)
                                        } else {
                                            updateSelection(
                                                if (photo.relPath in current) {
                                                    current - photo.relPath
                                                } else {
                                                    current + photo.relPath
                                                },
                                            )
                                        }
                                    },
                                    onLongClick = {
                                        val current = selectedState.value
                                        updateSelection(
                                            if (photo.relPath in current) {
                                                current - photo.relPath
                                            } else {
                                                current + photo.relPath
                                            },
                                        )
                                    },
                                )
                            }
                        } else {
                            var sectionOffset = 0
                            groups.forEach { (groupTitle, items) ->
                                val groupStart = sectionOffset
                                sectionOffset += items.size
                                if (openedGroup == null) {
                                    item(
                                        key = "header:$groupTitle",
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        GridHeaderText(
                                            title = groupTitle,
                                            kind = gridModel.headerKind,
                                        )
                                    }
                                }
                                itemsIndexed(
                                    items,
                                    key = { _, photo ->
                                        gridPhotoKey(groupTitle, photo)
                                    },
                                ) { index, photo ->
                                    PhotoTile(
                                        photo = photo,
                                        imageLoader = imageLoader,
                                        thumbnailEdge = thumbnailEdge,
                                        selected = photo.relPath in selected,
                                        onClick = {
                                            val current = selectedState.value
                                            if (current.isEmpty()) {
                                                onOpenPhoto(sectionPhotos, groupStart + index)
                                            } else {
                                                updateSelection(
                                                    if (photo.relPath in current) {
                                                        current - photo.relPath
                                                    } else {
                                                        current + photo.relPath
                                                    },
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            val current = selectedState.value
                                            updateSelection(
                                                if (photo.relPath in current) {
                                                    current - photo.relPath
                                                } else {
                                                    current + photo.relPath
                                                },
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                if (!mosaicActive && gridFlight.flight != null) {
                    GridFlightOverlay(
                        flight = gridFlight.flight,
                        progress = gridFlight.progress,
                        imageLoader = imageLoader,
                        onCancel = { gridFlight.cancel() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (mosaicActive && mosaicFlight.flight != null) {
                    GridFlightOverlay(
                        flight = mosaicFlight.flight,
                        progress = mosaicFlight.progress,
                        imageLoader = imageLoader,
                        onCancel = { mosaicFlight.cancel() },
                        modifier = Modifier.fillMaxSize(),
                        mosaic = true,
                    )
                }
                if (visiblePhotos.isNotEmpty()) {
                    GridFastScroller(
                        labels = if (mosaicActive) {
                            mosaicScrubberLabels ?: scrubberLabels
                        } else {
                            scrubberLabels
                        },
                        state = gridState,
                        progressProvider = {
                            val layout = mosaicLayout
                            when {
                                mosaicActive && mosaicFlight.flight != null ->
                                    mosaicFlight.currentProgress(mosaicColumns)
                                mosaicActive && layout != null ->
                                    mosaicScrollProgress(gridState, layout, gridPaddingPx)
                                else -> gridFlight.currentProgress(gridColumns)
                            }
                        },
                        contentHeightProvider = {
                            val layout = mosaicLayout
                            when {
                                mosaicActive && mosaicFlight.flight != null ->
                                    mosaicFlight.currentContentHeight(mosaicColumns)
                                mosaicActive && layout != null -> layout.contentHeightPx
                                else -> gridFlight.currentContentHeight(gridColumns)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(96.dp),
                    )
                }
            }
        }
    }

    }
    coverTarget?.let { target ->
        SetEventCoverDialog(
            events = events,
            onSetCover = { selected ->
                coverTarget = null
                onSetEventCover(selected, target.uri.toString())
            },
            onDismiss = { coverTarget = null },
        )
    }

    leaveEventTargets?.let { targets ->
        val eventIds = targets.flatMap { it.eventIds }.toSet()
        val eventNames = targets.flatMap { eventNamesOf(it) }.toSet()
        LeaveEventsDialog(
            events = events.filter { it.id in eventIds || it.name in eventNames },
            onRemove = { selected ->
                leaveEventTargets = null
                onLeaveEvents(targets, selected)
            },
            onDismiss = { leaveEventTargets = null },
        )
    }

    if (groupGridDialogOpen) {
        AlertDialog(
            onDismissRequest = { groupGridDialogOpen = false },
            title = { Text(stringResource(R.string.action_group_columns)) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { columns ->
                        FilterChip(
                            selected = groupColumns == columns,
                            onClick = { onGroupColumnsChange(columns) },
                            label = { Text(columns.toString()) },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { groupGridDialogOpen = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }

    if (sortDialogOpen) {
        SortDialog(
            sortMode = sortMode,
            descending = sortDescending,
            onSelectSort = onSelectSort,
            onDescendingChange = onSortDescendingChange,
            onDismiss = { sortDialogOpen = false },
        )
    }

    if (gridDialogOpen) {
        GridColumnsDialog(
            columns = gridColumns,
            onColumnsChange = onGridColumnsChange,
            onDismiss = { gridDialogOpen = false },
        )
    }

    slideshowLaunch?.let { launch ->
        SlideshowOverlay(
            launch = launch,
            intervalSeconds = probe?.sharedConfig?.slideshowIntervalSeconds ?: 3,
            keepScreenOn = probe?.sharedConfig?.slideshowKeepScreenOn ?: true,
            imageLoader = imageLoader,
            onDismiss = { slideshowLaunch = null },
        )
    }

    albumTransfer?.let { transfer ->
        AlertDialog(
            onDismissRequest = { albumTransfer = null },
            title = {
                Text(
                    stringResource(
                        if (transfer.copy) {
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
                                albumTransfer = null
                                if (transfer.copy) {
                                    onCopyMany(transfer.photos, folder)
                                } else {
                                    onMoveMany(transfer.photos, folder)
                                }
                                updateSelection(emptySet())
                                updateSelectedGroups(emptySet())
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
                TextButton(onClick = { albumTransfer = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private data class AlbumTransfer(
    val photos: List<ScannedPhoto>,
    val copy: Boolean,
)

/** 日期分组 key 在快速滚动条里的气泡：年分组只显示年，月/日分组显示年月。 */
private fun dateGroupScrubberLabel(key: String): ScrubberLabel? = when (key.length) {
    4 -> key.toIntOrNull()?.let { ScrubberLabel(it) }
    7 -> {
        val year = key.take(4).toIntOrNull()
        val month = key.substring(5).toIntOrNull()
        if (year != null && month != null) ScrubberLabel(year, month) else null
    }
    else -> runCatching { LocalDate.parse(key) }.getOrNull()
        ?.let { ScrubberLabel(it.year, it.monthValue) }
}

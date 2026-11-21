package io.github.shaoxianshi.gallery.ui.screens

import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.ui.components.GroupCard
import io.github.shaoxianshi.gallery.ui.dialogs.GridColumnsDialog
import io.github.shaoxianshi.gallery.ui.dialogs.SortDialog
import io.github.shaoxianshi.gallery.ui.gallery.*
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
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
import io.github.shaoxianshi.gallery.ui.grid.rememberGridFlightController
import io.github.shaoxianshi.gallery.ui.components.PhotoTile
import java.time.LocalDate
import kotlin.math.roundToInt


@Composable
internal fun PhotosScreen(
    libraryUri: String,
    probe: LibraryProbe?,
    photos: List<ScannedPhoto>,
    selected: Set<String>,
    onSelectedChange: (Set<String>) -> Unit,
    selectedGroups: Set<String>,
    onSelectedGroupsChange: (Set<String>) -> Unit,
    folderFilter: String?,
    dateFilter: LocalDate?,
    kindFilter: MediaKind,
    placeOnly: Boolean,
    favoriteOnly: Boolean,
    eventFilterName: String?,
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
    onPick: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenGroup: (GroupMode, String) -> Unit,
    onEditEventGroup: (GroupMode, String) -> Unit,
    onSetEventCoverGroup: (GroupMode, String) -> Unit,
    onEditEventGroups: (GroupMode, Set<String>) -> Unit,
    onSetEventCover: (EventEntity, String) -> Unit,
    onBackToGroups: () -> Unit,
    onOpenPhoto: (List<ScannedPhoto>, Int) -> Unit,
    onShowInfo: (ScannedPhoto) -> Unit,
    onShareMany: (List<ScannedPhoto>) -> Unit,
    onDeleteMany: (List<ScannedPhoto>) -> Unit,
    onAssignEvent: (List<ScannedPhoto>) -> Unit,
    albumOptions: List<String>,
    onMoveMany: (List<ScannedPhoto>, String) -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val copiedLabel = stringResource(R.string.copied)
    var sortMenuOpen by remember { mutableStateOf(false) }
    var groupMenuOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    var gridDialogOpen by remember { mutableStateOf(false) }
    var groupGridDialogOpen by remember { mutableStateOf(false) }
    var sortDialogOpen by remember { mutableStateOf(false) }
    var moveDialogOpen by remember { mutableStateOf(false) }
    var coverTarget by remember { mutableStateOf<ScannedPhoto?>(null) }
    val visiblePhotos = remember(
        photos,
        folderFilter,
        dateFilter,
        sortMode,
        sortDescending,
        kindFilter,
        placeOnly,
        favoriteOnly,
        eventFilterName,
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
                    eventFilterName == null ||
                        (photo.eventName ?: "未分组事件") == eventFilterName
                    ) &&
                (
                    facetFilterMode == null ||
                        facetFilterKey == null ||
                        photoMatchesGroup(photo, facetFilterMode, facetFilterKey)
                    )
        }
        sortPhotos(filtered, sortMode, sortDescending)
    }
    val selectedPhotos = remember(visiblePhotos, selected) {
        visiblePhotos.filter { it.relPath in selected }
    }
    val locale = LocalLocale.current.platformLocale
    val groups = remember(visiblePhotos, groupMode, sortDescending, events) {
        when (groupMode) {
            GroupMode.Date -> visiblePhotos
                .groupBy { it.localDate().toString() }
                .toList()
                .sortedByDescending { it.first }

            GroupMode.Folder -> visiblePhotos
                .groupBy { it.folder }
                .toList()
                .sortedBy { it.first }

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

            GroupMode.Event -> visiblePhotos
                .groupBy { it.eventName?.takeIf { name -> name.isNotBlank() } ?: "未分组事件" }
                .toList()
                .sortedBy { it.first }

            GroupMode.None -> emptyList()
        }.let { sortedGroups(groupMode, it, sortDescending, events) }
    }
    val selectedGroupPhotos = remember(groups, selectedGroups) {
        groups.filter { it.first in selectedGroups }.flatMap { it.second }
    }
    LaunchedEffect(
        pendingScroll,
        groupMode,
        groupLayout,
        gridState.layoutInfo.totalItemsCount,
        groupGridState.layoutInfo.totalItemsCount,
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
        val labels = mutableListOf<Pair<Int, Int>?>()
        labels += null
        if (groupMode == GroupMode.None) {
            visiblePhotos.forEach {
                val date = it.localDate()
                labels += date.year to date.monthValue
            }
        } else {
            groups.forEach { (title, items) ->
                labels += if (groupMode == GroupMode.Date) {
                    val date = LocalDate.parse(title)
                    date.year to date.monthValue
                } else {
                    null
                }
                items.forEach {
                    val date = it.localDate()
                    labels += date.year to date.monthValue
                }
            }
        }
        labels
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
            visiblePhotos.map { GridEntry(it.uri.toString(), it) }
        } else {
            buildList {
                groups.forEach { (title, items) ->
                    add(GridEntry("header:$title", null, title, headerKind))
                    items.forEach { add(GridEntry(it.uri.toString(), it)) }
                }
            }
        }
        GridModel(entries = entries, headerKind = headerKind)
    }
    val gridFlight = rememberGridFlightController(gridState, gridModel)
    val hasFilter = folderFilter != null || dateFilter != null || placeOnly ||
        eventFilterName != null || facetFilterMode != null
    val openedGroup = if (selectedGroupMode != null && selectedGroupKey != null) {
        selectedGroupMode to selectedGroupKey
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

        openedGroup != null -> openedGroup.second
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
                    GroupMode.None -> ""
                },
            )
        }
        folderFilter?.let {
            if (isNotEmpty()) append("; ")
            append("folder:").append(it.ifBlank { "/" })
        }
        dateFilter?.let {
            if (isNotEmpty()) append("; ")
            append("date:").append(it)
        }
        eventFilterName?.let {
            if (isNotEmpty()) append("; ")
            append("event:").append(it)
        }
    }
    fun copy(text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("Gallery", text))
        Toast.makeText(context, copiedLabel, Toast.LENGTH_SHORT).show()
    }
    val insideFilteredLevel = folderFilter != null ||
        dateFilter != null ||
        eventFilterName != null ||
        (facetFilterMode != null && facetFilterKey != null) ||
        selectedGroupKey != null
    // 进入某个组/文件夹后，这一层已经是照片列表；再画组卡片会变成“组里只有一个组”。
    val showGroupCards = groupLayout == GroupLayout.Groups &&
        groupMode != GroupMode.None &&
        !insideFilteredLevel

    Column(modifier = modifier.fillMaxSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        when {
                            selectedGroups.isNotEmpty() -> onSelectedGroupsChange(emptySet())
                            openedGroup != null -> onBackToGroups()
                            else -> onOpenDrawer()
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (selectedGroups.isNotEmpty() || openedGroup != null) {
                            Icons.AutoMirrored.Filled.ArrowBack
                        } else {
                            Icons.Default.Menu
                        },
                        contentDescription = when {
                            selectedGroups.isNotEmpty() ->
                                stringResource(R.string.selection_cancel)

                            openedGroup != null -> stringResource(R.string.menu_back_groups)
                            else -> stringResource(R.string.drawer_open)
                        },
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                )
                when {
                    selectedGroups.isNotEmpty() -> {
                        IconButton(
                            onClick = {
                                onEditEventGroups(groupMode, selectedGroups)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.event_edit_title),
                            )
                        }
                    }

                    selected.isNotEmpty() -> {
                        IconButton(onClick = { onShareMany(selectedPhotos) }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.selection_share),
                            )
                        }
                        IconButton(onClick = { moveDialogOpen = true }) {
                            Icon(
                                imageVector = Icons.Default.DriveFileMove,
                                contentDescription = stringResource(R.string.viewer_move_to_album),
                            )
                        }
                        IconButton(
                            onClick = {
                                onDeleteMany(selectedPhotos)
                                onSelectedChange(emptySet())
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.selection_delete),
                            )
                        }
                    }

                    openedGroup != null -> {
                        IconButton(onClick = { onEditEventGroup(openedGroup.first, openedGroup.second) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.event_edit_title),
                            )
                        }
                        IconButton(
                            onClick = {
                                onSetEventCoverGroup(openedGroup.first, openedGroup.second)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wallpaper,
                                contentDescription = stringResource(R.string.event_set_cover),
                            )
                        }
                    }

                    else -> {
                        IconButton(onClick = onOpenSearch) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = stringResource(R.string.tab_search),
                            )
                        }
                        IconButton(
                            onClick = {
                                onSelectedChange(visiblePhotos.map { it.relPath }.toSet())
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = stringResource(R.string.selection_all),
                            )
                        }
                        IconButton(enabled = false, onClick = {}) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = stringResource(R.string.topbar_open_external),
                            )
                        }
                    }
                }
                Box {
                    IconButton(onClick = { overflowOpen = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.action_more),
                        )
                    }
                    DropdownMenu(
                        expanded = overflowOpen,
                        onDismissRequest = { overflowOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (groupLayout == GroupLayout.Groups) {
                                            R.string.menu_show_sections
                                        } else {
                                            R.string.menu_show_groups
                                        },
                                    ),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (groupLayout == GroupLayout.Groups) {
                                        Icons.Default.ViewAgenda
                                    } else {
                                        Icons.Default.GridView
                                    },
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                overflowOpen = false
                                onToggleGroupLayout()
                            },
                        )
                        HorizontalDivider()
                        if (selectedGroups.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_share_group)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onShareMany(selectedGroupPhotos)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.selection_cancel)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onSelectedGroupsChange(emptySet())
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_rescan)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onScan()
                                },
                            )
                        } else if (selected.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.selection_all)) },
                                leadingIcon = {
                                    Icon(Icons.Default.CheckCircleOutline, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onSelectedChange(visiblePhotos.map { it.relPath }.toSet())
                                },
                            )
                            if (selectedPhotos.size == 1) {
                                val photo = selectedPhotos.first()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_show_info)) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Info, contentDescription = null)
                                    },
                                    onClick = {
                                        overflowOpen = false
                                        onShowInfo(photo)
                                    },
                                )
                                if (photo.eventId != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.event_set_cover))
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Wallpaper,
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            overflowOpen = false
                                            coverTarget = photo
                                        },
                                    )
                                }
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.event_assign)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Celebration, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onAssignEvent(selectedPhotos)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_copy_path)) },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    copy(selectedPhotos.joinToString("\n") { it.relPath })
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.selection_cancel)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onSelectedChange(emptySet())
                                },
                            )
                        } else if (openedGroup != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_share_group)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onShareMany(visiblePhotos)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_copy_filter)) },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    copy(filterText)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_back_groups)) },
                                leadingIcon = {
                                    Icon(Icons.Default.GridView, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onBackToGroups()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_rescan)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onScan()
                                },
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_sort)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Sort, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    sortDialogOpen = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_grid_columns)) },
                                leadingIcon = {
                                    Icon(Icons.Default.GridView, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    gridDialogOpen = true
                                },
                            )
                            if (showGroupCards) {
                                DropdownMenuItem(
                                    text = {
                                        Text(stringResource(R.string.action_group_columns))
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.GridView, contentDescription = null)
                                    },
                                    onClick = {
                                        overflowOpen = false
                                        groupGridDialogOpen = true
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_rescan)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onScan()
                                },
                            )
                        }
                    }
                }
            }
        }

        if (hasFilter) {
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
                LazyVerticalGrid(
                    columns = GridCells.Fixed(groupColumns),
                    state = groupGridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .pointerInput(groupMode) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                groupPinch.begin()
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoom = event.calculateZoom()
                                        if (zoom != 1f) {
                                            val next = groupPinch.next(
                                                currentColumns = currentGroupColumns,
                                                zoom = zoom,
                                            )
                                            if (next != null) {
                                                currentOnGroupColumnsChange(next)
                                            }
                                            event.changes.forEach { change ->
                                                if (change.position != change.previousPosition) {
                                                    change.consume()
                                                }
                                            }
                                        }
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
                        events.firstOrNull { it.name == groupTitle }?.coverUri
                            ?.let { uri -> photos.firstOrNull { it.uri.toString() == uri } }
                    } else {
                        null
                    }
                    GroupCard(
                        selected = groupTitle in selectedGroups,
                        onLongClick = {
                            onSelectedGroupsChange(
                                if (groupTitle in selectedGroups) {
                                    selectedGroups - groupTitle
                                } else {
                                    selectedGroups + groupTitle
                                },
                            )
                        },
                        title = when {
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
                            if (selectedGroups.isNotEmpty()) {
                                onSelectedGroupsChange(
                                    if (groupTitle in selectedGroups) {
                                        selectedGroups - groupTitle
                                    } else {
                                        selectedGroups + groupTitle
                                    },
                                )
                            } else {
                                onOpenGroup(groupMode, groupTitle)
                            }
                        },
                    )
                }
                }
            }

            else -> {
                val currentColumns by rememberUpdatedState(gridColumns)
                val currentOnColumnsChange by rememberUpdatedState(onGridColumnsChange)
                val pinch = remember { GridPinchController(2, 6) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .pointerInput(gridModel) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                pinch.begin()
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoom = event.calculateZoom()
                                        if (zoom != 1f) {
                                            val next = pinch.next(
                                                currentColumns = currentColumns,
                                                zoom = zoom,
                                                canStep = !gridFlight.animating,
                                            )
                                            if (next != null) {
                                                gridFlight.start(
                                                    columns = currentColumns,
                                                    targetColumns = next,
                                                    onColumnsChange = currentOnColumnsChange,
                                                )
                                            }
                                            event.changes.forEach { change ->
                                                if (change.position != change.previousPosition) {
                                                    change.consume()
                                                }
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                ) {
                PullToRefreshBox(
                    isRefreshing = scanning,
                    onRefresh = onScan,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = if (gridFlight.hidden) 0f else 1f },
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                        if (groupMode == GroupMode.None) {
                            itemsIndexed(
                                visiblePhotos,
                                key = { _, photo -> photo.uri.toString() },
                            ) { index, photo ->
                                PhotoTile(
                                    photo = photo,
                                    imageLoader = imageLoader,
                                    selected = photo.relPath in selected,
                                    onClick = {
                                        if (selected.isEmpty()) {
                                            onOpenPhoto(visiblePhotos, index)
                                        } else {
                                            onSelectedChange(
                                                if (photo.relPath in selected) {
                                                    selected - photo.relPath
                                                } else {
                                                    selected + photo.relPath
                                                },
                                            )
                                        }
                                    },
                                    onLongClick = {
                                        onSelectedChange(
                                            if (photo.relPath in selected) {
                                                selected - photo.relPath
                                            } else {
                                                selected + photo.relPath
                                            },
                                        )
                                    },
                                )
                            }
                        } else {
                            groups.forEach { (groupTitle, items) ->
                                item(
                                    key = "header:$groupTitle",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    GridHeaderText(
                                        title = groupTitle,
                                        kind = gridModel.headerKind,
                                    )
                                }
                                itemsIndexed(
                                    items,
                                    key = { _, photo -> photo.uri.toString() },
                                ) { index, photo ->
                                    PhotoTile(
                                        photo = photo,
                                        imageLoader = imageLoader,
                                        selected = photo.relPath in selected,
                                        onClick = {
                                            if (selected.isEmpty()) {
                                                onOpenPhoto(items, index)
                                            } else {
                                                onSelectedChange(
                                                    if (photo.relPath in selected) {
                                                        selected - photo.relPath
                                                    } else {
                                                        selected + photo.relPath
                                                    },
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            onSelectedChange(
                                                if (photo.relPath in selected) {
                                                    selected - photo.relPath
                                                } else {
                                                    selected + photo.relPath
                                                },
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                if (gridFlight.flight != null) {
                    GridFlightOverlay(
                        flight = gridFlight.flight,
                        progress = gridFlight.progress,
                        imageLoader = imageLoader,
                        onCancel = { gridFlight.cancel() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (visiblePhotos.isNotEmpty()) {
                    GridFastScroller(
                        labels = scrubberLabels,
                        state = gridState,
                        progressProvider = {
                            gridFlight.currentProgress(gridColumns)
                        },
                        contentHeightProvider = {
                            gridFlight.currentContentHeight(gridColumns)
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
        val candidates = events.filter { it.id == target.eventId }
        AlertDialog(
            onDismissRequest = { coverTarget = null },
            title = { Text(stringResource(R.string.event_set_cover)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    candidates.forEach { event ->
                        TextButton(
                            onClick = {
                                coverTarget = null
                                onSetEventCover(event, target.uri.toString())
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(event.name)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { coverTarget = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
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

    if (moveDialogOpen) {
        AlertDialog(
            onDismissRequest = { moveDialogOpen = false },
            title = { Text(stringResource(R.string.viewer_move_to_album)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    albumOptions.forEach { folder ->
                        TextButton(
                            onClick = {
                                moveDialogOpen = false
                                onMoveMany(selectedPhotos, folder)
                                onSelectedChange(emptySet())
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
                TextButton(onClick = { moveDialogOpen = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

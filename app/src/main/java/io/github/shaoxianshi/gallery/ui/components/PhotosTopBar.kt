package io.github.shaoxianshi.gallery.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.calendar.CalendarLauncher
import io.github.shaoxianshi.gallery.core.data.events.EventDraft
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.places.MapLauncher
import io.github.shaoxianshi.gallery.core.data.places.MapTarget
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.settings.ActionContext
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.UiAction
import io.github.shaoxianshi.gallery.ui.dialogs.ExternalOpenDialog
import io.github.shaoxianshi.gallery.ui.gallery.EventLookup
import io.github.shaoxianshi.gallery.ui.gallery.GroupLayout
import io.github.shaoxianshi.gallery.ui.gallery.GroupMode
import io.github.shaoxianshi.gallery.ui.gallery.isUnknownGroupKey
import io.github.shaoxianshi.gallery.ui.gallery.photoHasEvent
import io.github.shaoxianshi.gallery.ui.gallery.splitMultiValue
import io.github.shaoxianshi.gallery.ui.gallery.usesMapExternal
import io.github.shaoxianshi.gallery.ui.share.copyPhotoUrisToClipboard
import io.github.shaoxianshi.gallery.ui.share.copyTextToClipboard

@Composable
internal fun PhotosTopBar(
    title: String,
    folderExternalEnabled: Boolean = true,
    selectedGroups: Set<String>,
    visibleGroupKeys: List<String>,
    onSelectedGroupsChange: (Set<String>) -> Unit,
    openedGroup: Pair<GroupMode, String>?,
    selected: Set<String>,
    selectedPhotos: List<ScannedPhoto>,
    visiblePhotos: List<ScannedPhoto>,
    selectedGroupPhotos: List<ScannedPhoto>,
    filterText: String,
    groupMode: GroupMode,
    groupLayout: GroupLayout,
    showGroupCards: Boolean,
    mosaic: Boolean,
    displayConfig: NavigationConfig,
    /** 库配置里的影片站点，决定链接最终由哪个 App / 浏览器打开。 */
    movieSite: String?,
    /** 日历单日视图：外部打开其实是打开日历，按钮要显示日历 App 图标。 */
    calendarExternal: Boolean,
    events: List<EventEntity>,
    onBackToGroups: () -> Unit,
    onOpenDrawer: () -> Unit,
    onEditEventGroups: (GroupMode, Set<String>) -> Unit,
    onShareMany: (List<ScannedPhoto>) -> Unit,
    onTransferMany: (List<ScannedPhoto>, Boolean) -> Unit,
    onDeleteMany: (List<ScannedPhoto>) -> Unit,
    onRenamePhoto: (ScannedPhoto) -> Unit,
    onOpenMovie: (EventEntity) -> Unit,
    onLeaveEventPhotos: (List<ScannedPhoto>) -> Unit,
    onClearEventCoverGroup: (GroupMode, String) -> Unit,
    onSelectedChange: (Set<String>) -> Unit,
    onEditEventGroup: (GroupMode, String) -> Unit,
    onSetEventCoverGroup: (GroupMode, String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFolderExternal: (String?) -> Unit,
    onSetCoverTarget: (ScannedPhoto) -> Unit,
    onAssignEvent: (List<ScannedPhoto>) -> Unit,
    onToggleGroupLayout: () -> Unit,
    onOpenSortDialog: () -> Unit,
    onOpenGridDialog: () -> Unit,
    onOpenGroupGridDialog: () -> Unit,
    onToggleMosaic: () -> Unit,
    onStartSlideshow: (List<ScannedPhoto>) -> Unit,
    onNewAlbum: (String) -> Unit,
    onRenameAlbum: (String) -> Unit,
) {
    val context = LocalContext.current
    val openFailed = stringResource(R.string.open_failed)
    val mapUnavailable = stringResource(R.string.map_unavailable)
    var overflowOpen by remember { mutableStateOf(false) }
    var externalChoice by remember { mutableStateOf<ExternalChoice?>(null) }

    val actionContext = when {
        selectedGroups.isNotEmpty() -> ActionContext.GroupSelected
        selected.isNotEmpty() -> ActionContext.ThumbSelected
        openedGroup != null -> ActionContext.GroupInnerUnselected
        showGroupCards -> ActionContext.GroupUnselected
        else -> ActionContext.ThumbUnselected
    }
    val outsideActions = displayConfig.outsideActions(actionContext)
    val moreActions = displayConfig.moreActions(actionContext)
    val selectAllEnabled = when (actionContext) {
        ActionContext.GroupSelected,
        ActionContext.GroupUnselected,
        -> visibleGroupKeys.isNotEmpty() && visibleGroupKeys.any { it !in selectedGroups }
        else -> visiblePhotos.isNotEmpty() && visiblePhotos.any { it.relPath !in selected }
    }

    val eventLookup = remember(events) { EventLookup(events) }
    val selectedGroupKey = selectedGroups.singleOrNull()
    val selectedGroupEvent = selectedGroupKey?.let { key ->
        eventLookup.eventsByKey[key]
    }
    val selectedGroupMovieEvent = selectedGroupEvent?.takeIf { it.kind == "movie" }
    val singlePhoto = selectedPhotos.singleOrNull()
    val singlePhotoMovieEvent = singlePhoto?.let { photo ->
        events.firstOrNull {
            (it.id in photo.eventIds || it.id == photo.eventId) && it.kind == "movie"
        }
    }
    val openedEvent = openedGroup
        ?.takeIf { it.first == GroupMode.Event }
        ?.let { (_, key) -> eventLookup.eventsByKey[key] }
    val externalFolder = when (actionContext) {
        ActionContext.GroupInnerUnselected ->
            openedGroup?.takeIf { it.first == GroupMode.Folder }?.second
        ActionContext.GroupSelected ->
            if (groupMode == GroupMode.Folder) selectedGroupKey else null
        else -> null
    }
    // 地点/地区/目的地/城市/场馆：分组层的外部打开交给地图。
    val mapGroupMode = when (actionContext) {
        ActionContext.GroupSelected ->
            groupMode.takeIf { it.usesMapExternal }
                ?.takeIf { selectedGroups.size == 1 }
        ActionContext.GroupInnerUnselected ->
            openedGroup?.first?.takeIf { it.usesMapExternal }
        else -> null
    }
    val mapPhotos = when (actionContext) {
        ActionContext.GroupSelected -> selectedGroupPhotos
        ActionContext.GroupInnerUnselected -> visiblePhotos
        else -> emptyList()
    }
    val mapLabel = when (actionContext) {
        ActionContext.GroupSelected -> selectedGroupKey
        ActionContext.GroupInnerUnselected -> openedGroup?.second
        else -> null
    }
    // 旅行 / 演出事件本身不是“地点分组”，但它们的事件字段就是地图目标：
    // 旅行取第一个目的地，演出取“城市 + 场馆”。
    val mapEvent = when (actionContext) {
        ActionContext.GroupSelected ->
            selectedGroupEvent?.takeIf { it.kind == "trip" || it.kind == "show" }
                ?.takeIf { selectedGroups.size == 1 }
        ActionContext.GroupInnerUnselected ->
            openedEvent?.takeIf { it.kind == "trip" || it.kind == "show" }
        else -> null
    }
    val mapEventLabel = mapEvent?.let { event ->
        val draft = EventDraft.fromEntity(event)
        when (event.kind) {
            "trip" -> splitMultiValue(draft.field("destination")).firstOrNull()
                ?: event.name.takeIf { it.isNotBlank() }
            "show" -> listOf(draft.field("city"), draft.field("venue"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .takeIf { it.isNotBlank() }
            else -> null
        }
    }
    val mapTarget = when {
        mapGroupMode != null -> {
            val label = mapLabel
            if (label.isNullOrBlank() || isUnknownGroupKey(mapGroupMode, label)) {
                null
            } else {
                // 优先使用组内第一张有 GPS 的照片；没有坐标再按行政区名称搜索。
                val gps = mapPhotos.firstOrNull {
                    it.latitude != null && it.longitude != null
                }
                MapTarget(
                    latitude = gps?.latitude,
                    longitude = gps?.longitude,
                    label = label,
                )
            }
        }
        mapEvent != null -> {
            val label = mapEventLabel
            if (label.isNullOrBlank()) {
                null
            } else {
                val gps = mapPhotos.firstOrNull {
                    it.latitude != null && it.longitude != null
                }
                MapTarget(
                    latitude = gps?.latitude,
                    longitude = gps?.longitude,
                    label = label,
                )
            }
        }
        else -> null
    }
    val mapPackage = remember { MapLauncher.installedPackage(context) }
    val calendarPackage = remember(displayConfig.calendarApp) {
        CalendarLauncher.packageFor(context, displayConfig.calendarApp)
    }
    val folderPackage = remember { resolveFolderPackage(context) }
    val groupMovieEvent = when (actionContext) {
        ActionContext.GroupSelected -> selectedGroupMovieEvent
        ActionContext.GroupInnerUnselected -> openedEvent?.takeIf { it.kind == "movie" }
        else -> null
    }
    val folderExternal = !calendarExternal &&
        actionContext != ActionContext.ThumbSelected &&
        groupMovieEvent == null &&
        mapTarget == null
    // 外部打开按钮显示真正会启动的那款应用：日历视图是日历 App，
    // 影片分组是链接 App，单张照片是系统默认看图应用，其余页是文件管理器。
    val firstSelectedPhoto = selectedPhotos.firstOrNull()
    val externalIconPackage = remember(
        calendarExternal,
        calendarPackage,
        mapTarget,
        mapPackage,
        actionContext,
        firstSelectedPhoto?.uri,
        groupMovieEvent,
        movieSite,
        displayConfig.movieAdultSources,
        folderExternal,
        folderPackage,
    ) {
        when {
            calendarExternal -> calendarPackage
            mapTarget != null -> mapPackage
            actionContext == ActionContext.ThumbSelected ->
                firstSelectedPhoto?.let { resolvePhotoViewerPackage(context, it) }
            groupMovieEvent != null -> resolveMovieAppPackage(
                context = context,
                event = groupMovieEvent,
                movieSite = movieSite,
                allowAdultSources = displayConfig.movieAdultSources,
            )
            folderExternal -> folderPackage
            else -> null
        }
    }
    val externalFallback = when {
        calendarExternal -> Icons.Default.CalendarMonth
        mapTarget != null -> Icons.Default.Map
        folderExternal -> Icons.Default.Folder
        else -> UiAction.External.icon
    }

    fun targetPhotos(): List<ScannedPhoto> = when (actionContext) {
        ActionContext.GroupSelected -> selectedGroupPhotos
        ActionContext.ThumbSelected -> selectedPhotos
        ActionContext.ThumbUnselected -> visiblePhotos
        ActionContext.GroupInnerUnselected -> visiblePhotos
        ActionContext.GroupUnselected -> visiblePhotos
        ActionContext.Viewer -> emptyList()
    }

    fun openExternal(items: List<ScannedPhoto>) {
        val photo = items.firstOrNull() ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(photo.uri, photo.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, null))
        }.onFailure {
            android.widget.Toast.makeText(
                context,
                openFailed,
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun isVisible(action: UiAction): Boolean = when (action) {
        UiAction.Search -> actionContext == ActionContext.ThumbUnselected ||
            actionContext == ActionContext.GroupUnselected
        UiAction.Rename -> actionContext == ActionContext.ThumbSelected && singlePhoto != null
        UiAction.Edit -> when (actionContext) {
            ActionContext.GroupSelected -> selectedGroupKey != null &&
                (groupMode == GroupMode.Event || groupMode == GroupMode.Folder)
            ActionContext.GroupInnerUnselected -> openedGroup != null &&
                (openedGroup.first == GroupMode.Event ||
                    openedGroup.first == GroupMode.Folder)
            else -> false
        }
        UiAction.SelectAll -> actionContext != ActionContext.Viewer
        UiAction.External -> when (actionContext) {
            ActionContext.ThumbSelected -> true
            ActionContext.Viewer -> false
            else -> true
        }
        UiAction.Slideshow -> when (actionContext) {
            ActionContext.ThumbUnselected,
            ActionContext.GroupInnerUnselected,
            -> visiblePhotos.any { !it.isVideo }
            else -> false
        }
        UiAction.Share -> actionContext == ActionContext.ThumbSelected
        UiAction.ShareGroup -> actionContext == ActionContext.GroupSelected ||
            actionContext == ActionContext.GroupInnerUnselected
        UiAction.Copy,
        UiAction.CopyPath,
        UiAction.CopyToAlbum,
        UiAction.MoveToAlbum,
        UiAction.Delete,
        -> actionContext == ActionContext.GroupSelected ||
            actionContext == ActionContext.ThumbSelected ||
            actionContext == ActionContext.GroupInnerUnselected
        UiAction.AssignEvent -> actionContext == ActionContext.ThumbSelected
        UiAction.SetEventCover -> when (actionContext) {
            ActionContext.ThumbSelected -> singlePhoto?.let(::photoHasEvent) == true
            ActionContext.GroupInnerUnselected -> openedGroup?.first == GroupMode.Event &&
                openedEvent != null
            else -> false
        }
        UiAction.ClearEventCover -> when (actionContext) {
            ActionContext.GroupSelected -> selectedGroupEvent?.coverUri != null
            ActionContext.GroupInnerUnselected -> openedEvent?.coverUri != null
            else -> false
        }
        UiAction.LeaveEvent -> actionContext == ActionContext.ThumbSelected &&
            selectedPhotos.any(::photoHasEvent)
        UiAction.Favorite -> false
        UiAction.ToggleGroupLayout -> actionContext == ActionContext.ThumbUnselected ||
            actionContext == ActionContext.GroupUnselected
        UiAction.Sort -> actionContext == ActionContext.ThumbUnselected ||
            actionContext == ActionContext.GroupUnselected ||
            actionContext == ActionContext.GroupInnerUnselected
        UiAction.GridColumns -> !mosaic && (
            actionContext == ActionContext.ThumbUnselected ||
                actionContext == ActionContext.GroupUnselected ||
                actionContext == ActionContext.GroupInnerUnselected
            )
        UiAction.GroupColumns -> actionContext == ActionContext.GroupUnselected &&
            showGroupCards
        UiAction.ToggleMosaic -> actionContext == ActionContext.ThumbUnselected ||
            actionContext == ActionContext.GroupInnerUnselected
        UiAction.CopyFilter,
        UiAction.BackToGroups,
        -> actionContext == ActionContext.GroupInnerUnselected && openedGroup != null
        UiAction.NewAlbum -> when (actionContext) {
            ActionContext.GroupUnselected -> groupMode == GroupMode.Folder
            ActionContext.GroupInnerUnselected -> openedGroup?.first == GroupMode.Folder
            else -> false
        }
    }

    fun isEnabled(action: UiAction): Boolean = when (action) {
        UiAction.SelectAll -> selectAllEnabled
        UiAction.External -> when (actionContext) {
            ActionContext.ThumbSelected -> singlePhoto != null
            ActionContext.Viewer -> false
            else -> folderExternalEnabled
        }
        else -> true
    }

    fun perform(action: UiAction) {
        when (action) {
            UiAction.Search -> onOpenSearch()
            UiAction.Rename -> singlePhoto?.let(onRenamePhoto)
            UiAction.Edit -> when {
                actionContext == ActionContext.GroupSelected &&
                    groupMode == GroupMode.Event ->
                    onEditEventGroups(groupMode, selectedGroups)
                actionContext == ActionContext.GroupSelected &&
                    groupMode == GroupMode.Folder &&
                    selectedGroupKey != null ->
                    onRenameAlbum(selectedGroupKey)
                actionContext == ActionContext.GroupInnerUnselected &&
                    openedGroup != null && openedGroup.first == GroupMode.Event ->
                    onEditEventGroup(openedGroup.first, openedGroup.second)
                actionContext == ActionContext.GroupInnerUnselected &&
                    openedGroup != null && openedGroup.first == GroupMode.Folder ->
                    onRenameAlbum(openedGroup.second)
                else -> Unit
            }
            UiAction.SelectAll -> when (actionContext) {
                ActionContext.GroupSelected,
                ActionContext.GroupUnselected,
                -> onSelectedGroupsChange(visibleGroupKeys.toSet())
                else -> onSelectedChange(visiblePhotos.map { it.relPath }.toSet())
            }
            UiAction.External -> when {
                mapTarget != null -> {
                    if (!MapLauncher.open(context, mapTarget)) {
                        android.widget.Toast.makeText(
                            context,
                            mapUnavailable,
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
                actionContext == ActionContext.GroupSelected -> {
                    val movie = selectedGroupMovieEvent
                    if (movie != null) {
                        onOpenMovie(movie)
                    } else {
                        onOpenFolderExternal(externalFolder)
                    }
                }
                actionContext == ActionContext.ThumbSelected -> {
                    if (singlePhotoMovieEvent != null) {
                        externalChoice = ExternalChoice(selectedPhotos, singlePhotoMovieEvent)
                    } else {
                        openExternal(selectedPhotos)
                    }
                }
                actionContext == ActionContext.GroupInnerUnselected -> {
                    val movie = openedEvent?.takeIf { it.kind == "movie" }
                    if (movie != null) {
                        onOpenMovie(movie)
                    } else {
                        onOpenFolderExternal(externalFolder)
                    }
                }
                actionContext == ActionContext.ThumbUnselected ||
                    actionContext == ActionContext.GroupUnselected ->
                    onOpenFolderExternal(null)
                else -> Unit
            }
            UiAction.Share -> if (actionContext == ActionContext.ThumbSelected) {
                onShareMany(selectedPhotos)
            }
            UiAction.Slideshow -> onStartSlideshow(targetPhotos())
            UiAction.ShareGroup -> onShareMany(targetPhotos())
            UiAction.Copy -> copyPhotoUrisToClipboard(context, targetPhotos())
            UiAction.CopyPath -> copyTextToClipboard(
                context,
                targetPhotos().joinToString("\n") { it.relPath },
            )
            UiAction.CopyToAlbum -> onTransferMany(targetPhotos(), true)
            UiAction.MoveToAlbum -> onTransferMany(targetPhotos(), false)
            UiAction.Delete -> {
                onDeleteMany(targetPhotos())
                if (actionContext == ActionContext.GroupSelected) {
                    onSelectedGroupsChange(emptySet())
                } else {
                    onSelectedChange(emptySet())
                }
            }
            UiAction.AssignEvent -> if (actionContext == ActionContext.ThumbSelected) {
                onAssignEvent(selectedPhotos)
            }
            UiAction.SetEventCover -> when (actionContext) {
                ActionContext.ThumbSelected -> singlePhoto?.let(onSetCoverTarget)
                ActionContext.GroupInnerUnselected -> openedGroup?.let {
                    onSetEventCoverGroup(it.first, it.second)
                }
                else -> Unit
            }
            UiAction.ClearEventCover -> when (actionContext) {
                ActionContext.GroupSelected -> selectedGroupKey?.let {
                    onClearEventCoverGroup(groupMode, it)
                }
                ActionContext.GroupInnerUnselected -> openedGroup?.let {
                    onClearEventCoverGroup(it.first, it.second)
                }
                else -> Unit
            }
            UiAction.LeaveEvent -> if (actionContext == ActionContext.ThumbSelected) {
                onLeaveEventPhotos(selectedPhotos)
            }
            UiAction.Favorite -> Unit
            UiAction.ToggleGroupLayout -> onToggleGroupLayout()
            UiAction.Sort -> onOpenSortDialog()
            UiAction.GridColumns -> onOpenGridDialog()
            UiAction.GroupColumns -> onOpenGroupGridDialog()
            UiAction.ToggleMosaic -> onToggleMosaic()
            UiAction.CopyFilter -> copyTextToClipboard(context, filterText)
            UiAction.BackToGroups -> onBackToGroups()
            UiAction.NewAlbum -> when {
                actionContext == ActionContext.GroupInnerUnselected &&
                    openedGroup != null &&
                    openedGroup.first == GroupMode.Folder ->
                    onNewAlbum(openedGroup.second)
                else -> onNewAlbum("")
            }
        }
    }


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
                    val hasSelection = selectedGroups.isNotEmpty() || selected.isNotEmpty()
                    when {
                        hasSelection -> {
                            onSelectedGroupsChange(emptySet())
                            onSelectedChange(emptySet())
                        }

                        openedGroup != null -> onBackToGroups()
                        else -> onOpenDrawer()
                    }
                },
            ) {
                val hasSelection = selectedGroups.isNotEmpty() || selected.isNotEmpty()
                Icon(
                    imageVector = if (hasSelection || openedGroup != null) {
                        Icons.AutoMirrored.Filled.ArrowBack
                    } else {
                        Icons.Default.Menu
                    },
                    contentDescription = when {
                        hasSelection -> stringResource(R.string.selection_cancel)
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
            outsideActions.filter { isVisible(it) }.forEach { action ->
                key(action) {
                    val enabled = isEnabled(action)
                    IconButton(
                        enabled = enabled,
                        onClick = { perform(action) },
                    ) {
                        val label = topBarActionLabel(
                            action = action,
                            actionContext = actionContext,
                            groupMode = groupMode,
                            openedGroup = openedGroup,
                            groupLayout = groupLayout,
                            mosaic = mosaic,
                        )
                        if (action == UiAction.External) {
                            PackageIcon(
                                packageName = externalIconPackage,
                                fallback = externalFallback,
                                contentDescription = label,
                            )
                        } else {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = label,
                            )
                        }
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
                    moreActions.filter { isVisible(it) }.forEach { action ->
                        key(action) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        topBarActionLabel(
                                            action = action,
                                            actionContext = actionContext,
                                            groupMode = groupMode,
                                            openedGroup = openedGroup,
                                            groupLayout = groupLayout,
                                            mosaic = mosaic,
                                        ),
                                    )
                                },
                                leadingIcon = {
                                    if (action == UiAction.External) {
                                        PackageIcon(
                                            packageName = externalIconPackage,
                                            fallback = externalFallback,
                                            contentDescription = null,
                                        )
                                    } else {
                                        Icon(action.icon, contentDescription = null)
                                    }
                                },
                                enabled = isEnabled(action),
                                onClick = {
                                    overflowOpen = false
                                    perform(action)
                                },
                            )
                        }
                        if (action == UiAction.ToggleGroupLayout) {
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    externalChoice?.let { choice ->
        ExternalOpenDialog(
            photos = choice.photos,
            event = choice.event,
            movieSite = movieSite,
            allowAdultSources = displayConfig.movieAdultSources,
            onOpenImage = {
                externalChoice = null
                openExternal(choice.photos)
            },
            onOpenLink = {
                externalChoice = null
                onOpenMovie(choice.event)
            },
            onDismiss = { externalChoice = null },
        )
    }
}

@Composable
private fun topBarActionLabel(
    action: UiAction,
    actionContext: ActionContext,
    groupMode: GroupMode,
    openedGroup: Pair<GroupMode, String>?,
    groupLayout: GroupLayout,
    mosaic: Boolean,
): String = when (action) {
    UiAction.Edit -> when {
        actionContext == ActionContext.GroupSelected && groupMode == GroupMode.Folder ->
            stringResource(R.string.album_rename)
        actionContext == ActionContext.GroupSelected ->
            stringResource(R.string.event_edit_title)
        openedGroup?.first == GroupMode.Folder -> stringResource(R.string.album_rename)
        openedGroup?.first == GroupMode.Event -> stringResource(R.string.event_edit_title)
        else -> stringResource(R.string.viewer_edit)
    }
    UiAction.ToggleGroupLayout -> stringResource(
        if (groupLayout == GroupLayout.Groups) {
            R.string.menu_show_sections
        } else {
            R.string.menu_show_groups
        },
    )
    UiAction.ToggleMosaic -> stringResource(
        if (mosaic) R.string.action_grid else R.string.action_mosaic,
    )
    else -> stringResource(action.label)
}

private data class ExternalChoice(
    val photos: List<ScannedPhoto>,
    val event: EventEntity,
)

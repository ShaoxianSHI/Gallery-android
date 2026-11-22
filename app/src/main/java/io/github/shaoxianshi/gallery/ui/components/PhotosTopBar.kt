package io.github.shaoxianshi.gallery.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.GroupAction
import io.github.shaoxianshi.gallery.core.data.settings.PhotoAction
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.ui.gallery.GroupLayout
import io.github.shaoxianshi.gallery.ui.gallery.GroupMode

@Composable
internal fun PhotosTopBar(
    title: String,
    selectedGroups: Set<String>,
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
    displayConfig: NavigationConfig,
    events: List<EventEntity>,
    onBackToGroups: () -> Unit,
    onOpenDrawer: () -> Unit,
    onEditEventGroups: (GroupMode, Set<String>) -> Unit,
    onShareMany: (List<ScannedPhoto>) -> Unit,
    onTransferMany: (List<ScannedPhoto>, Boolean) -> Unit,
    onDeleteMany: (List<ScannedPhoto>) -> Unit,
    onRenamePhoto: (ScannedPhoto) -> Unit,
    onOpenMovie: (EventEntity) -> Unit,
    onLeaveEventPhotos: (GroupMode, String, List<ScannedPhoto>) -> Unit,
    onClearEventCoverGroup: (GroupMode, String) -> Unit,
    onSelectedChange: (Set<String>) -> Unit,
    onEditEventGroup: (GroupMode, String) -> Unit,
    onSetEventCoverGroup: (GroupMode, String) -> Unit,
    onOpenSearch: () -> Unit,
    onSetCoverTarget: (ScannedPhoto) -> Unit,
    onAssignEvent: (List<ScannedPhoto>) -> Unit,
    onToggleGroupLayout: () -> Unit,
    onOpenSortDialog: () -> Unit,
    onOpenGridDialog: () -> Unit,
    onOpenGroupGridDialog: () -> Unit,
    onNewAlbum: (String) -> Unit,
    onRenameAlbum: (String) -> Unit,
) {
    val context = LocalContext.current
    val copiedLabel = stringResource(R.string.copied)
    val openFailed = stringResource(R.string.open_failed)
    var overflowOpen by remember { mutableStateOf(false) }
    var externalChoice by remember { mutableStateOf<ExternalChoice?>(null) }
    fun copyText(text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("Gallery", text))
        android.widget.Toast.makeText(context, copiedLabel, android.widget.Toast.LENGTH_SHORT).show()
    }

    fun copyFiles(items: List<ScannedPhoto>) {
        val first = items.firstOrNull() ?: return
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newUri(context.contentResolver, "Gallery", first.uri)
        items.drop(1).forEach { clip.addItem(ClipData.Item(it.uri)) }
        manager.setPrimaryClip(clip)
        android.widget.Toast.makeText(context, copiedLabel, android.widget.Toast.LENGTH_SHORT).show()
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
                        selectedGroups.isNotEmpty() || selected.isNotEmpty() ->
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
                    val singleKey = selectedGroups.singleOrNull()
                    val selectedEvent = singleKey?.let { key ->
                        events.firstOrNull { it.name == key }
                    }
                    val movieEvent = singleKey?.let { key ->
                        events.firstOrNull { it.name == key && it.kind == "movie" }
                    }
                    val groupActions = if (groupMode == GroupMode.Event) {
                        displayConfig.eventGroupActions
                    } else {
                        displayConfig.otherGroupActions
                    }
                    fun placementOf(action: GroupAction): String {
                        return if (groupMode == GroupMode.Event) {
                            displayConfig.eventGroupPlacement(action)
                        } else {
                            displayConfig.otherGroupPlacement(action)
                        }
                    }
                    groupActions
                        .filter { placementOf(it) == "outside" }
                        .forEach { action ->
                            when (action) {
                                GroupAction.SelectAll -> IconButton(
                                    onClick = {
                                        onSelectedChange(
                                            visiblePhotos.map { it.relPath }.toSet(),
                                        )
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircleOutline,
                                        stringResource(R.string.selection_all),
                                    )
                                }
                                GroupAction.External -> IconButton(
                                    enabled = movieEvent != null,
                                    onClick = {
                                        movieEvent?.let {
                                            externalChoice = ExternalChoice(
                                                selectedGroupPhotos,
                                                it,
                                            )
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.OpenInNew,
                                        stringResource(R.string.topbar_open_external),
                                    )
                                }
                                GroupAction.Edit -> {
                                    if (groupMode == GroupMode.Event) {
                                        IconButton(
                                            onClick = {
                                                onEditEventGroups(groupMode, selectedGroups)
                                            },
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                stringResource(R.string.event_edit_title),
                                            )
                                        }
                                    } else if (groupMode == GroupMode.Folder && singleKey != null) {
                                        IconButton(onClick = { onRenameAlbum(singleKey) }) {
                                            Icon(
                                                Icons.Default.Edit,
                                                stringResource(R.string.album_rename),
                                            )
                                        }
                                    }
                                }
                                GroupAction.Share -> IconButton(
                                    onClick = { onShareMany(selectedGroupPhotos) },
                                ) { Icon(Icons.Default.Share, stringResource(R.string.menu_share_group)) }
                                GroupAction.Copy -> IconButton(
                                    onClick = { copyFiles(selectedGroupPhotos) },
                                ) { Icon(Icons.Default.ContentCopy, stringResource(R.string.action_copy)) }
                                GroupAction.CopyPath -> IconButton(
                                    onClick = {
                                        copyText(
                                            selectedGroupPhotos.joinToString("\n") { it.relPath },
                                        )
                                    },
                                ) { Icon(Icons.Default.ContentCopy, stringResource(R.string.action_copy_path)) }
                                GroupAction.CopyToAlbum -> IconButton(
                                    onClick = { onTransferMany(selectedGroupPhotos, true) },
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        stringResource(R.string.viewer_copy_to_album),
                                    )
                                }
                                GroupAction.MoveToAlbum -> IconButton(
                                    onClick = { onTransferMany(selectedGroupPhotos, false) },
                                ) {
                                    Icon(
                                        Icons.Default.DriveFileMove,
                                        stringResource(R.string.viewer_move_to_album),
                                    )
                                }
                                GroupAction.Delete -> IconButton(
                                    onClick = {
                                        onDeleteMany(selectedGroupPhotos)
                                        onSelectedGroupsChange(emptySet())
                                        onSelectedChange(emptySet())
                                    },
                                ) { Icon(Icons.Default.Delete, stringResource(R.string.selection_delete)) }
                                GroupAction.LeaveEvent -> if (
                                    groupMode == GroupMode.Event &&
                                    singleKey != null &&
                                    singleKey != "未分组事件"
                                ) {
                                    IconButton(
                                        onClick = {
                                            onLeaveEventPhotos(groupMode, singleKey, selectedGroupPhotos)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            stringResource(R.string.event_leave),
                                        )
                                    }
                                }
                                GroupAction.ClearEventCover -> if (
                                    groupMode == GroupMode.Event &&
                                    singleKey != null &&
                                    selectedEvent?.coverUri != null
                                ) {
                                    IconButton(
                                        onClick = {
                                            onClearEventCoverGroup(groupMode, singleKey)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.Wallpaper,
                                            stringResource(R.string.event_clear_cover),
                                        )
                                    }
                                }
                            }
                        }
                }

                selected.isNotEmpty() -> {
                    val single = selectedPhotos.singleOrNull()
                    val movieEvent = single?.let { photo ->
                        events.firstOrNull { it.id == photo.eventId && it.kind == "movie" }
                    }
                    displayConfig.photoSelectionActions
                        .filter { displayConfig.photoSelectionPlacement(it) == "outside" }
                        .forEach { action ->
                        when (action) {
                            PhotoAction.Rename -> if (single != null) {
                                IconButton(onClick = { onRenamePhoto(single) }) {
                                    Icon(Icons.Default.Edit, stringResource(R.string.viewer_rename))
                                }
                            }
                            PhotoAction.SelectAll -> IconButton(
                                onClick = {
                                    onSelectedChange(visiblePhotos.map { it.relPath }.toSet())
                                },
                            ) {
                                Icon(
                                    Icons.Default.CheckCircleOutline,
                                    stringResource(R.string.selection_all),
                                )
                            }
                            PhotoAction.External -> if (single != null) {
                                IconButton(
                                    onClick = {
                                        if (movieEvent != null) {
                                            externalChoice = ExternalChoice(
                                                selectedPhotos,
                                                movieEvent,
                                            )
                                        } else {
                                            openExternal(selectedPhotos)
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.OpenInNew,
                                        stringResource(R.string.topbar_open_external),
                                    )
                                }
                            }
                            PhotoAction.Search -> Unit
                            PhotoAction.Share -> IconButton(
                                onClick = { onShareMany(selectedPhotos) },
                            ) { Icon(Icons.Default.Share, stringResource(R.string.viewer_share)) }
                            PhotoAction.Copy -> IconButton(
                                onClick = { copyFiles(selectedPhotos) },
                            ) { Icon(Icons.Default.ContentCopy, stringResource(R.string.action_copy)) }
                            PhotoAction.CopyPath -> IconButton(
                                onClick = {
                                    copyText(selectedPhotos.joinToString("\n") { it.relPath })
                                },
                            ) { Icon(Icons.Default.ContentCopy, stringResource(R.string.action_copy_path)) }
                            PhotoAction.CopyToAlbum -> IconButton(
                                onClick = { onTransferMany(selectedPhotos, true) },
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    stringResource(R.string.viewer_copy_to_album),
                                )
                            }
                            PhotoAction.MoveToAlbum -> IconButton(
                                onClick = { onTransferMany(selectedPhotos, false) },
                            ) {
                                Icon(
                                    Icons.Default.DriveFileMove,
                                    stringResource(R.string.viewer_move_to_album),
                                )
                            }
                            PhotoAction.Delete -> IconButton(
                                onClick = {
                                    onDeleteMany(selectedPhotos)
                                    onSelectedChange(emptySet())
                                },
                            ) { Icon(Icons.Default.Delete, stringResource(R.string.selection_delete)) }
                            PhotoAction.AssignEvent -> IconButton(
                                onClick = { onAssignEvent(selectedPhotos) },
                            ) { Icon(Icons.Default.Celebration, stringResource(R.string.event_assign)) }
                            PhotoAction.SetEventCover -> if (single?.eventId != null) {
                                IconButton(onClick = { onSetCoverTarget(single) }) {
                                    Icon(
                                        Icons.Default.Wallpaper,
                                        stringResource(R.string.event_set_cover),
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }

                openedGroup != null -> {
                    if (openedGroup.first == GroupMode.Event) {
                        IconButton(
                            onClick = {
                                onEditEventGroup(openedGroup.first, openedGroup.second)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.event_edit_title),
                            )
                        }
                    } else if (openedGroup.first == GroupMode.Folder) {
                        IconButton(
                            onClick = { onRenameAlbum(openedGroup.second) },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.album_rename),
                            )
                        }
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

                else -> {
                    displayConfig.photoDefaultActions
                        .filter { displayConfig.photoDefaultPlacement(it) == "outside" }
                        .forEach { action ->
                        when (action) {
                            PhotoAction.Search -> IconButton(onClick = onOpenSearch) {
                                Icon(Icons.Default.Search, stringResource(R.string.tab_search))
                            }
                            PhotoAction.SelectAll -> IconButton(
                                onClick = {
                                    onSelectedChange(visiblePhotos.map { it.relPath }.toSet())
                                },
                            ) {
                                Icon(
                                    Icons.Default.CheckCircleOutline,
                                    stringResource(R.string.selection_all),
                                )
                            }
                            PhotoAction.External -> IconButton(enabled = false, onClick = {}) {
                                Icon(
                                    Icons.Default.OpenInNew,
                                    stringResource(R.string.topbar_open_external),
                                )
                            }
                            PhotoAction.Rename -> Unit
                            else -> Unit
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
                        val singleKey = selectedGroups.singleOrNull()
                        val selectedEvent = singleKey?.let { key ->
                            events.firstOrNull { it.name == key }
                        }
                        val movieEvent = singleKey?.let { key ->
                            events.firstOrNull { it.name == key && it.kind == "movie" }
                        }
                        val groupActions = if (groupMode == GroupMode.Event) {
                            displayConfig.eventGroupActions
                        } else {
                            displayConfig.otherGroupActions
                        }
                        fun placementOf(action: GroupAction): String {
                            return if (groupMode == GroupMode.Event) {
                                displayConfig.eventGroupPlacement(action)
                            } else {
                                displayConfig.otherGroupPlacement(action)
                            }
                        }
                        groupActions
                            .filter { placementOf(it) == "more" }
                            .forEach { action ->
                                when (action) {
                                    GroupAction.SelectAll -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.selection_all)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.CheckCircleOutline, null)
                                        },
                                        onClick = {
                                            overflowOpen = false
                                            onSelectedChange(
                                                visiblePhotos.map { it.relPath }.toSet(),
                                            )
                                        },
                                    )
                                    GroupAction.External -> DropdownMenuItem(
                                        enabled = movieEvent != null,
                                        text = {
                                            Text(stringResource(R.string.topbar_open_external))
                                        },
                                        leadingIcon = { Icon(Icons.Default.OpenInNew, null) },
                                        onClick = {
                                            overflowOpen = false
                                            movieEvent?.let {
                                                externalChoice = ExternalChoice(
                                                    selectedGroupPhotos,
                                                    it,
                                                )
                                            }
                                        },
                                    )
                                    GroupAction.Edit -> {
                                        if (groupMode == GroupMode.Event) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(stringResource(R.string.event_edit_title))
                                                },
                                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                                onClick = {
                                                    overflowOpen = false
                                                    onEditEventGroups(
                                                        groupMode,
                                                        selectedGroups,
                                                    )
                                                },
                                            )
                                        } else if (
                                            groupMode == GroupMode.Folder &&
                                            singleKey != null
                                        ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(stringResource(R.string.album_rename))
                                                },
                                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                                onClick = {
                                                    overflowOpen = false
                                                    onRenameAlbum(singleKey)
                                                },
                                            )
                                        }
                                    }
                                    GroupAction.Share -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_share_group)) },
                                        leadingIcon = { Icon(Icons.Default.Share, null) },
                                        onClick = {
                                            overflowOpen = false
                                            onShareMany(selectedGroupPhotos)
                                        },
                                    )
                                    GroupAction.Copy -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_copy)) },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                        onClick = {
                                            overflowOpen = false
                                            copyFiles(selectedGroupPhotos)
                                        },
                                    )
                                    GroupAction.CopyPath -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_copy_path)) },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                        onClick = {
                                            overflowOpen = false
                                            copyText(
                                                selectedGroupPhotos.joinToString("\n") {
                                                    it.relPath
                                                },
                                            )
                                        },
                                    )
                                    GroupAction.CopyToAlbum -> DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.viewer_copy_to_album))
                                        },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                        onClick = {
                                            overflowOpen = false
                                            onTransferMany(selectedGroupPhotos, true)
                                        },
                                    )
                                    GroupAction.MoveToAlbum -> DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.viewer_move_to_album))
                                        },
                                        leadingIcon = { Icon(Icons.Default.DriveFileMove, null) },
                                        onClick = {
                                            overflowOpen = false
                                            onTransferMany(selectedGroupPhotos, false)
                                        },
                                    )
                                    GroupAction.Delete -> DropdownMenuItem(
                                        text = { Text(stringResource(R.string.selection_delete)) },
                                        leadingIcon = { Icon(Icons.Default.Delete, null) },
                                        onClick = {
                                            overflowOpen = false
                                            onDeleteMany(selectedGroupPhotos)
                                            onSelectedGroupsChange(emptySet())
                                            onSelectedChange(emptySet())
                                        },
                                    )
                                    GroupAction.LeaveEvent -> if (
                                        groupMode == GroupMode.Event &&
                                        singleKey != null &&
                                        singleKey != "未分组事件"
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.event_leave)) },
                                            leadingIcon = { Icon(Icons.Default.Close, null) },
                                            onClick = {
                                                overflowOpen = false
                                                onLeaveEventPhotos(groupMode, singleKey, selectedGroupPhotos)
                                            },
                                        )
                                    }
                                    GroupAction.ClearEventCover -> if (
                                        groupMode == GroupMode.Event &&
                                        singleKey != null &&
                                        selectedEvent?.coverUri != null
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(stringResource(R.string.event_clear_cover))
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Wallpaper, null)
                                            },
                                            onClick = {
                                                overflowOpen = false
                                                onClearEventCoverGroup(groupMode, singleKey)
                                            },
                                        )
                                    }
                                }
                            }
                    } else if (selected.isNotEmpty()) {
                        val single = selectedPhotos.singleOrNull()
                        val movieEvent = single?.let { photo ->
                            events.firstOrNull { it.id == photo.eventId && it.kind == "movie" }
                        }
                        displayConfig.photoSelectionActions
                            .filter { displayConfig.photoSelectionPlacement(it) == "more" }
                            .forEach { action ->
                            when (action) {
                                PhotoAction.Share -> DropdownMenuItem(
                                    text = { Text(stringResource(R.string.viewer_share)) },
                                    leadingIcon = { Icon(Icons.Default.Share, null) },
                                    onClick = {
                                        overflowOpen = false
                                        onShareMany(selectedPhotos)
                                    },
                                )
                                PhotoAction.Copy -> DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_copy)) },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                    onClick = {
                                        overflowOpen = false
                                        copyFiles(selectedPhotos)
                                    },
                                )
                                PhotoAction.CopyPath -> DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_copy_path)) },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                    onClick = {
                                        overflowOpen = false
                                        copyText(selectedPhotos.joinToString("\n") { it.relPath })
                                    },
                                )
                                PhotoAction.CopyToAlbum -> DropdownMenuItem(
                                    text = { Text(stringResource(R.string.viewer_copy_to_album)) },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                    onClick = {
                                        overflowOpen = false
                                        onTransferMany(selectedPhotos, true)
                                    },
                                )
                                PhotoAction.MoveToAlbum -> DropdownMenuItem(
                                    text = { Text(stringResource(R.string.viewer_move_to_album)) },
                                    leadingIcon = { Icon(Icons.Default.DriveFileMove, null) },
                                    onClick = {
                                        overflowOpen = false
                                        onTransferMany(selectedPhotos, false)
                                    },
                                )
                                PhotoAction.Delete -> DropdownMenuItem(
                                    text = { Text(stringResource(R.string.selection_delete)) },
                                    leadingIcon = { Icon(Icons.Default.Delete, null) },
                                    onClick = {
                                        overflowOpen = false
                                        onDeleteMany(selectedPhotos)
                                        onSelectedChange(emptySet())
                                    },
                                )
                                PhotoAction.AssignEvent -> DropdownMenuItem(
                                    text = { Text(stringResource(R.string.event_assign)) },
                                    leadingIcon = { Icon(Icons.Default.Celebration, null) },
                                    onClick = {
                                        overflowOpen = false
                                        onAssignEvent(selectedPhotos)
                                    },
                                )
                                PhotoAction.SetEventCover -> if (single?.eventId != null) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.event_set_cover)) },
                                        leadingIcon = { Icon(Icons.Default.Wallpaper, null) },
                                        onClick = {
                                            overflowOpen = false
                                            onSetCoverTarget(single)
                                        },
                                    )
                                }
                                PhotoAction.Search -> DropdownMenuItem(
                                    text = { Text(stringResource(R.string.tab_search)) },
                                    leadingIcon = { Icon(Icons.Default.Search, null) },
                                    onClick = {
                                        overflowOpen = false
                                        onOpenSearch()
                                    },
                                )
                                PhotoAction.Rename -> if (single != null) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.viewer_rename)) },
                                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                                        onClick = {
                                            overflowOpen = false
                                            onRenamePhoto(single)
                                        },
                                    )
                                }
                                PhotoAction.SelectAll -> DropdownMenuItem(
                                    text = { Text(stringResource(R.string.selection_all)) },
                                    leadingIcon = {
                                        Icon(Icons.Default.CheckCircleOutline, null)
                                    },
                                    onClick = {
                                        overflowOpen = false
                                        onSelectedChange(
                                            visiblePhotos.map { it.relPath }.toSet(),
                                        )
                                    },
                                )
                                PhotoAction.External -> if (single != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.topbar_open_external))
                                        },
                                        leadingIcon = { Icon(Icons.Default.OpenInNew, null) },
                                        onClick = {
                                            overflowOpen = false
                                            if (movieEvent != null) {
                                                externalChoice = ExternalChoice(
                                                    selectedPhotos,
                                                    movieEvent,
                                                )
                                            } else {
                                                openExternal(selectedPhotos)
                                            }
                                        },
                                    )
                                }
                                else -> Unit
                            }
                        }
                    } else if (openedGroup != null) {
                        if (openedGroup.first == GroupMode.Event) {
                            val openedEvent = events.firstOrNull {
                                it.name == openedGroup.second
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.event_set_cover)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Wallpaper, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onSetEventCoverGroup(
                                        openedGroup.first,
                                        openedGroup.second,
                                    )
                                },
                            )
                            if (openedEvent?.coverUri != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.event_clear_cover)) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Wallpaper, contentDescription = null)
                                    },
                                    onClick = {
                                        overflowOpen = false
                                        onClearEventCoverGroup(
                                            openedGroup.first,
                                            openedGroup.second,
                                        )
                                    },
                                )
                            }
                        } else if (openedGroup.first == GroupMode.Folder) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.album_new)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onNewAlbum(openedGroup.second)
                                },
                            )
                        }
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
                            text = { Text(stringResource(R.string.action_copy)) },
                            leadingIcon = {
                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                            },
                            onClick = {
                                overflowOpen = false
                                copyFiles(visiblePhotos)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_copy_path)) },
                            leadingIcon = {
                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                            },
                            onClick = {
                                overflowOpen = false
                                copyText(visiblePhotos.joinToString("\n") { it.relPath })
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.viewer_copy_to_album)) },
                            leadingIcon = {
                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                            },
                            onClick = {
                                overflowOpen = false
                                onTransferMany(visiblePhotos, true)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.viewer_move_to_album)) },
                            leadingIcon = {
                                Icon(Icons.Default.DriveFileMove, contentDescription = null)
                            },
                            onClick = {
                                overflowOpen = false
                                onTransferMany(visiblePhotos, false)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.selection_delete)) },
                            leadingIcon = {
                                Icon(Icons.Default.Delete, contentDescription = null)
                            },
                            onClick = {
                                overflowOpen = false
                                onDeleteMany(visiblePhotos)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_copy_filter)) },
                            leadingIcon = {
                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                            },
                            onClick = {
                                overflowOpen = false
                                copyText(filterText)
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
                    } else {
                        if (groupMode == GroupMode.Folder) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.album_new)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onNewAlbum("")
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.settings_sort)) },
                            leadingIcon = {
                                Icon(Icons.Default.Sort, contentDescription = null)
                            },
                            onClick = {
                                overflowOpen = false
                                onOpenSortDialog()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_grid_columns)) },
                            leadingIcon = {
                                Icon(Icons.Default.GridView, contentDescription = null)
                            },
                            onClick = {
                                overflowOpen = false
                                onOpenGridDialog()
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
                                    onOpenGroupGridDialog()
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    externalChoice?.let { choice ->
        AlertDialog(
            onDismissRequest = { externalChoice = null },
            title = { Text(stringResource(R.string.external_open_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            externalChoice = null
                            openExternal(choice.photos)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.external_open_image))
                    }
                    TextButton(
                        onClick = {
                            externalChoice = null
                            onOpenMovie(choice.event)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.external_open_movie_link))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { externalChoice = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private data class ExternalChoice(
    val photos: List<ScannedPhoto>,
    val event: EventEntity,
)

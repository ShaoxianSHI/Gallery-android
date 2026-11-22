package io.github.shaoxianshi.gallery.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Wallpaper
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
    onBackToGroups: () -> Unit,
    onOpenDrawer: () -> Unit,
    onEditEventGroups: (GroupMode, Set<String>) -> Unit,
    onShareMany: (List<ScannedPhoto>) -> Unit,
    onOpenMoveDialog: () -> Unit,
    onDeleteMany: (List<ScannedPhoto>) -> Unit,
    onSelectedChange: (Set<String>) -> Unit,
    onEditEventGroup: (GroupMode, String) -> Unit,
    onSetEventCoverGroup: (GroupMode, String) -> Unit,
    onOpenSearch: () -> Unit,
    onShowInfo: (ScannedPhoto) -> Unit,
    onSetCoverTarget: (ScannedPhoto) -> Unit,
    onAssignEvent: (List<ScannedPhoto>) -> Unit,
    onToggleGroupLayout: () -> Unit,
    onScan: () -> Unit,
    onOpenSortDialog: () -> Unit,
    onOpenGridDialog: () -> Unit,
    onOpenGroupGridDialog: () -> Unit,
    onNewAlbum: (String) -> Unit,
    onRenameAlbum: (String) -> Unit,
) {
    val context = LocalContext.current
    val copiedLabel = stringResource(R.string.copied)
    var overflowOpen by remember { mutableStateOf(false) }
    fun copyText(text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("Gallery", text))
        android.widget.Toast.makeText(context, copiedLabel, android.widget.Toast.LENGTH_SHORT).show()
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
                    if (groupMode == GroupMode.Event) {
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
                    } else if (groupMode == GroupMode.Folder && selectedGroups.size == 1) {
                        IconButton(
                            onClick = { onRenameAlbum(selectedGroups.first()) },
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

                selected.isNotEmpty() -> {
                    IconButton(onClick = { onShareMany(selectedPhotos) }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.selection_share),
                        )
                    }
                    IconButton(onClick = { onOpenMoveDialog() }) {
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
                        if (groupMode == GroupMode.Event) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.event_edit_title)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onEditEventGroups(groupMode, selectedGroups)
                                },
                            )
                        } else if (groupMode == GroupMode.Folder && selectedGroups.size == 1) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.album_rename)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onRenameAlbum(selectedGroups.first())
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
                                onSelectedChange(emptySet())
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
                                        onSetCoverTarget(photo)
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
                                copyText(selectedPhotos.joinToString("\n") { it.relPath })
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
                        if (openedGroup.first == GroupMode.Event) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.event_edit_title)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onEditEventGroup(openedGroup.first, openedGroup.second)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.event_set_cover)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Wallpaper, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onSetEventCoverGroup(openedGroup.first, openedGroup.second)
                                },
                            )
                        } else if (openedGroup.first == GroupMode.Folder) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.album_rename)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onRenameAlbum(openedGroup.second)
                                },
                            )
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

}

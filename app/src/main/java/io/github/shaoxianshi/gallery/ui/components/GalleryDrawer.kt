package io.github.shaoxianshi.gallery.ui.components

import io.github.shaoxianshi.gallery.R
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.ui.gallery.DrawerEntry
import io.github.shaoxianshi.gallery.ui.gallery.GroupLayout


@Composable
internal fun GalleryDrawer(
    selected: DrawerEntry,
    libraryName: String,
    photoCount: Int,
    imageCount: Int,
    videoCount: Int,
    albumCount: Int,
    eventCount: Int,
    favoriteCount: Int,
    groupLayout: GroupLayout,
    onToggleGroupLayout: () -> Unit,
    onSort: () -> Unit,
    onGridColumns: () -> Unit,
    onClearFilters: () -> Unit,
    onRescan: () -> Unit,
    onPick: () -> Unit,
    onClearLibrary: () -> Unit,
    onSettings: () -> Unit,
    onSelect: (DrawerEntry) -> Unit,
) {
    val context = LocalContext.current
    var showAbout by remember { mutableStateOf(false) }
    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    ModalDrawerSheet(
        modifier = Modifier
            .fillMaxHeight()
            .width(320.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = libraryName.ifBlank {
                            stringResource(R.string.settings_no_library)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Text(
                text = stringResource(
                    R.string.drawer_library_summary,
                    photoCount,
                    albumCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showAbout = true }) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.drawer_about))
                }
                OutlinedButton(onClick = onSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.tab_settings))
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
        ) {
            DrawerSection(R.string.drawer_section_browse)
            DrawerItem(DrawerEntry.AllMedia, selected, photoCount, onSelect)
            DrawerItem(DrawerEntry.Recent, selected, null, onSelect)
            DrawerItem(DrawerEntry.Images, selected, imageCount, onSelect)
            DrawerItem(DrawerEntry.Videos, selected, videoCount, onSelect)
            DrawerItem(DrawerEntry.Favorites, selected, favoriteCount, onSelect)
            DrawerItem(DrawerEntry.Search, selected, null, onSelect)

            DrawerSection(R.string.drawer_section_organize)
            DrawerItem(DrawerEntry.NewEvent, selected, null, onSelect)
            DrawerItem(DrawerEntry.EditEvents, selected, eventCount, onSelect)

            DrawerSection(R.string.drawer_section_display)
            DrawerAction(
                icon = if (groupLayout == GroupLayout.Groups) {
                    Icons.Default.ViewAgenda
                } else {
                    Icons.Default.GridView
                },
                label = stringResource(
                    if (groupLayout == GroupLayout.Groups) {
                        R.string.menu_show_sections
                    } else {
                        R.string.menu_show_groups
                    },
                ),
                onClick = onToggleGroupLayout,
            )
            DrawerAction(
                icon = Icons.AutoMirrored.Filled.Sort,
                label = stringResource(R.string.settings_sort),
                onClick = onSort,
            )
            DrawerAction(
                icon = Icons.Default.GridView,
                label = stringResource(R.string.action_grid_columns),
                onClick = onGridColumns,
            )
            DrawerAction(
                icon = Icons.Default.FilterAltOff,
                label = stringResource(R.string.folder_clear),
                onClick = onClearFilters,
            )
            DrawerAction(
                icon = Icons.Default.Refresh,
                label = stringResource(R.string.settings_rescan),
                onClick = onRescan,
            )

            DrawerSection(R.string.drawer_section_library)
            DrawerAction(
                icon = Icons.Default.FolderOpen,
                label = stringResource(R.string.settings_change),
                onClick = onPick,
            )
            DrawerAction(
                icon = Icons.Default.DeleteSweep,
                label = stringResource(R.string.settings_clear),
                onClick = onClearLibrary,
            )
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(stringResource(R.string.drawer_about)) },
            text = { Text(stringResource(R.string.about_text, version)) },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }
}

@Composable
internal fun DrawerSection(@StringRes label: Int) {
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 2.dp),
    )
}

@Composable
internal fun DrawerAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(label) },
        icon = { Icon(icon, contentDescription = null) },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
internal fun DrawerItem(
    entry: DrawerEntry,
    selected: DrawerEntry,
    count: Int?,
    onSelect: (DrawerEntry) -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(stringResource(entry.label)) },
        icon = { Icon(entry.icon, contentDescription = null) },
        badge = if (count != null) {
            { Text(count.toString()) }
        } else {
            null
        },
        selected = entry == selected,
        onClick = { onSelect(entry) },
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}


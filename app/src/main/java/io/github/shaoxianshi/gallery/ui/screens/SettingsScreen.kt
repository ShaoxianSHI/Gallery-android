package io.github.shaoxianshi.gallery.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.PhotoBarAction
import io.github.shaoxianshi.gallery.core.data.settings.PhotoMenuAction
import io.github.shaoxianshi.gallery.core.data.settings.ViewerBarAction
import io.github.shaoxianshi.gallery.core.data.settings.ViewerMenuAction
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    libraryUri: String,
    libraryName: String,
    config: NavigationConfig,
    onConfigChange: (NavigationConfig) -> Unit,
    onPick: () -> Unit,
    onClearLibrary: () -> Unit,
    onRescan: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.settings_close),
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_library),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = libraryName.ifBlank {
                        if (libraryUri.isBlank()) {
                            stringResource(R.string.settings_no_library)
                        } else {
                            libraryUri.substringAfterLast('/')
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPick) {
                        Text(stringResource(R.string.settings_change))
                    }
                    OutlinedButton(onClick = onClearLibrary) {
                        Text(stringResource(R.string.settings_clear))
                    }
                }
                OutlinedButton(onClick = onRescan) {
                    Text(stringResource(R.string.settings_rescan))
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_nav),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "${config.tabs.size}/${NavigationConfig.MAX_TABS}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                var orderedTabs by remember { mutableStateOf(config.tabs) }
                var draggingKey by remember { mutableStateOf<String?>(null) }
                var dragOffset by remember { mutableFloatStateOf(0f) }
                val latestConfig by rememberUpdatedState(config)
                val latestOnConfigChange by rememberUpdatedState(onConfigChange)
                val density = LocalDensity.current
                val rowHeight = 56.dp
                val rowPitchPx = with(density) { rowHeight.toPx() }
                LaunchedEffect(config.tabs) {
                    if (draggingKey == null) orderedTabs = config.tabs
                }
                val selectedTabs = orderedTabs
                val unselectedTabs = NavigationConfig.ALL_TABS
                    .filterNot { it in selectedTabs }
                val atLimit = selectedTabs.size >= NavigationConfig.MAX_TABS

                fun commitTabs(next: List<String>) {
                    val normalized = config.copy(tabs = next).normalized()
                    orderedTabs = normalized.tabs
                    onConfigChange(normalized)
                }

                Column {
                    // 已选中的始终排在前面；右侧六点手柄长按后可上下拖动。
                    selectedTabs.forEach { tabKey ->
                        key(tabKey) {
                            val dragging = draggingKey == tabKey
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeight)
                                    .zIndex(if (dragging) 1f else 0f)
                                    .offset {
                                        IntOffset(
                                            x = 0,
                                            y = if (dragging) dragOffset.roundToInt() else 0,
                                        )
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (dragging) {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        } else {
                                            Color.Transparent
                                        },
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = true,
                                    onCheckedChange = { value ->
                                        if (!value) commitTabs(selectedTabs - tabKey)
                                    },
                                )
                                Text(
                                    text = navLabel(tabKey),
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Default.DragIndicator,
                                    contentDescription = stringResource(R.string.settings_nav_drag),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .pointerInput(tabKey) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggingKey = tabKey
                                                    dragOffset = 0f
                                                },
                                                onDragEnd = {
                                                    draggingKey = null
                                                    dragOffset = 0f
                                                },
                                                onDragCancel = {
                                                    draggingKey = null
                                                    dragOffset = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    if (draggingKey == tabKey) {
                                                        dragOffset += dragAmount.y
                                                        val tabs = orderedTabs
                                                        val from = tabs.indexOf(tabKey)
                                                        if (from >= 0) {
                                                            var to = from
                                                            while (
                                                                dragOffset > rowPitchPx / 2f &&
                                                                to < tabs.lastIndex
                                                            ) {
                                                                to++
                                                                dragOffset -= rowPitchPx
                                                            }
                                                            while (
                                                                dragOffset < -rowPitchPx / 2f &&
                                                                to > 0
                                                            ) {
                                                                to--
                                                                dragOffset += rowPitchPx
                                                            }
                                                            if (to != from) {
                                                                val next = tabs.toMutableList()
                                                                next.removeAt(from)
                                                                next.add(to, tabKey)
                                                                orderedTabs = next
                                                                latestOnConfigChange(
                                                                    latestConfig
                                                                        .copy(tabs = next)
                                                                        .normalized(),
                                                                )
                                                            }
                                                        }
                                                    }
                                                },
                                            )
                                        }
                                        .padding(12.dp),
                                )
                            }
                        }
                    }
                    if (selectedTabs.isNotEmpty() && unselectedTabs.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    unselectedTabs.forEach { tabKey ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeight),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = false,
                                enabled = !atLimit,
                                onCheckedChange = { value ->
                                    if (value) commitTabs(selectedTabs + tabKey)
                                },
                            )
                            Text(navLabel(tabKey))
                        }
                    }
                }
                HorizontalDivider()
                Text(
                    text = stringResource(
                        R.string.settings_columns,
                        config.gridColumns,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = config.gridColumns.toFloat(),
                    onValueChange = {
                        onConfigChange(
                            config.copy(gridColumns = it.roundToInt()).normalized(),
                        )
                    },
                    valueRange = 2f..6f,
                    steps = 3,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_search),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.settings_search_scope),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = config.searchAllLibrary,
                        onClick = {
                            onConfigChange(config.copy(searchAllLibrary = true))
                        },
                        label = { Text(stringResource(R.string.search_scope_library)) },
                    )
                    FilterChip(
                        selected = !config.searchAllLibrary,
                        onClick = {
                            onConfigChange(config.copy(searchAllLibrary = false))
                        },
                        label = { Text(stringResource(R.string.search_scope_level)) },
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_viewer),
                    style = MaterialTheme.typography.titleMedium,
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_share),
                    checked = config.viewerShare,
                    onChange = { onConfigChange(config.copy(viewerShare = it)) },
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_edit),
                    checked = config.viewerEdit,
                    onChange = { onConfigChange(config.copy(viewerEdit = it)) },
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_delete),
                    checked = config.viewerDelete,
                    onChange = { onConfigChange(config.copy(viewerDelete = it)) },
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_movies),
                    style = MaterialTheme.typography.titleMedium,
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_movie_adult_sources),
                    checked = config.movieAdultSources,
                    onChange = { onConfigChange(config.copy(movieAdultSources = it)) },
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_buttons),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = { onConfigChange(NavigationConfig()) }) {
                        Text(stringResource(R.string.settings_reset_defaults))
                    }
                }
                ActionOrderSection(
                    title = stringResource(R.string.settings_photo_bar),
                    items = PhotoBarAction.entries,
                    selected = config.photoBarActions,
                    label = { stringResource(it.label) },
                    onChange = { onConfigChange(config.copy(photoBarActions = it)) },
                )
                ActionOrderSection(
                    title = stringResource(R.string.settings_photo_menu),
                    items = PhotoMenuAction.entries,
                    selected = config.photoMenuActions,
                    label = { stringResource(it.label) },
                    onChange = { onConfigChange(config.copy(photoMenuActions = it)) },
                )
                ActionOrderSection(
                    title = stringResource(R.string.settings_viewer_bar),
                    items = ViewerBarAction.entries,
                    selected = config.viewerBarActions,
                    label = { stringResource(it.label) },
                    onChange = { onConfigChange(config.copy(viewerBarActions = it)) },
                )
                ActionOrderSection(
                    title = stringResource(R.string.settings_viewer_menu),
                    items = ViewerMenuAction.entries,
                    selected = config.viewerMenuActions,
                    label = { stringResource(it.label) },
                    onChange = { onConfigChange(config.copy(viewerMenuActions = it)) },
                )
            }
        }
    }
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}


@Composable
private fun <T> ActionOrderSection(
    title: String,
    items: List<T>,
    selected: List<T>,
    label: @Composable (T) -> String,
    onChange: (List<T>) -> Unit,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    items.forEach { item ->
        val index = selected.indexOf(item)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = index >= 0,
                onCheckedChange = { checked ->
                    onChange(if (checked) selected + item else selected - item)
                },
            )
            Text(
                text = label(item),
                modifier = Modifier.weight(1f),
            )
            IconButton(
                enabled = index > 0,
                onClick = {
                    val next = selected.toMutableList()
                    val at = next.indexOf(item)
                    if (at > 0) {
                        next[at] = next[at - 1]
                        next[at - 1] = item
                        onChange(next)
                    }
                },
            ) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = null)
            }
            IconButton(
                enabled = index >= 0 && index < selected.lastIndex,
                onClick = {
                    val next = selected.toMutableList()
                    val at = next.indexOf(item)
                    if (at >= 0 && at < next.lastIndex) {
                        next[at] = next[at + 1]
                        next[at + 1] = item
                        onChange(next)
                    }
                },
            ) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
            }
        }
    }
}

@Composable
private fun navLabel(key: String): String {
    return when (key) {
        NavigationConfig.ALL -> stringResource(R.string.nav_all)
        NavigationConfig.DATE -> stringResource(R.string.nav_date)
        NavigationConfig.FOLDER -> stringResource(R.string.nav_folder)
        NavigationConfig.CAMERA -> stringResource(R.string.nav_camera)
        NavigationConfig.LENS -> stringResource(R.string.nav_lens)
        NavigationConfig.FORMAT -> stringResource(R.string.nav_format)
        NavigationConfig.PLACE -> stringResource(R.string.nav_place)
        NavigationConfig.REGION -> stringResource(R.string.nav_region)
        NavigationConfig.EVENT -> stringResource(R.string.nav_event)
        NavigationConfig.CALENDAR -> stringResource(R.string.tab_calendar)
        else -> key
    }
}

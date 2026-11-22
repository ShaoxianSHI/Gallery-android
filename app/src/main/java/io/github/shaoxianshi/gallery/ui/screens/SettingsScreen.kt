package io.github.shaoxianshi.gallery.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.ActionPlacement
import io.github.shaoxianshi.gallery.core.data.settings.PhotoAction
import io.github.shaoxianshi.gallery.core.data.settings.ViewerAction
import kotlin.math.roundToInt

private enum class SettingsPage(@param:StringRes val label: Int) {
    Main(R.string.settings_page_general),
    Display(R.string.settings_page_display),
    Actions(R.string.settings_page_actions),
}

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
    var page by remember { mutableStateOf(SettingsPage.Main) }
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsPage.entries.forEach { entry ->
                FilterChip(
                    selected = page == entry,
                    onClick = { page = entry },
                    label = { Text(stringResource(entry.label)) },
                )
            }
        }

        if (page == SettingsPage.Main)         Card(modifier = Modifier.fillMaxWidth()) {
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


        if (page == SettingsPage.Display)         Card(modifier = Modifier.fillMaxWidth()) {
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


        if (page == SettingsPage.Display) EventFieldGroupsCard(config, onConfigChange)

        if (page == SettingsPage.Main)         Card(modifier = Modifier.fillMaxWidth()) {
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


        if (page == SettingsPage.Main)         Card(modifier = Modifier.fillMaxWidth()) {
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


        if (page == SettingsPage.Actions)         Card(modifier = Modifier.fillMaxWidth()) {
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
                ActionPlacementSection(
                    title = stringResource(R.string.settings_photo_actions),
                    items = config.photoActions,
                    placements = config.photoPlacements,
                    label = { stringResource(it.label) },
                    name = { it.name },
                    onPlacement = { action, placement ->
                        onConfigChange(
                            config.copy(
                                photoPlacements = config.photoPlacements +
                                    (action.name to placement.name.lowercase()),
                            ).normalized(),
                        )
                    },
                    onOrder = { onConfigChange(config.copy(photoActions = it).normalized()) },
                )
                ActionPlacementSection(
                    title = stringResource(R.string.settings_viewer_actions),
                    items = config.viewerActions,
                    placements = config.viewerPlacements,
                    label = { stringResource(it.label) },
                    name = { it.name },
                    onPlacement = { action, placement ->
                        onConfigChange(
                            config.copy(
                                viewerPlacements = config.viewerPlacements +
                                    (action.name to placement.name.lowercase()),
                            ).normalized(),
                        )
                    },
                    onOrder = { onConfigChange(config.copy(viewerActions = it).normalized()) },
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
private fun <T> ActionPlacementSection(
    title: String,
    items: List<T>,
    placements: Map<String, String>,
    label: @Composable (T) -> String,
    name: (T) -> String,
    onPlacement: (T, ActionPlacement) -> Unit,
    onOrder: (List<T>) -> Unit,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    val density = LocalDensity.current
    val rowHeight = 56.dp
    val rowPitchPx = with(density) { rowHeight.toPx() }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val latestItems by rememberUpdatedState(items)
    val latestOnOrder by rememberUpdatedState(onOrder)
    fun placementOf(item: T): ActionPlacement {
        val raw = placements[name(item)] ?: "outside"
        return ActionPlacement.entries.firstOrNull { it.name.lowercase() == raw }
            ?: ActionPlacement.Outside
    }
    fun commitGroup(placement: ActionPlacement, nextGroup: List<T>) {
        val groups = ActionPlacement.entries.associateWith { p ->
            if (p == placement) nextGroup
            else latestItems.filter { placementOf(it) == p }
        }
        latestOnOrder(ActionPlacement.entries.flatMap { groups[it].orEmpty() })
    }
    Column {
        ActionPlacement.entries.forEachIndexed { groupIndex, placement ->
            val group = items.filter { placementOf(it) == placement }
            if (groupIndex > 0) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            }
            Text(
                text = stringResource(placement.label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            group.forEach { item ->
                val key = name(item)
                val dragging = draggingKey == key
                var placementMenu by remember { mutableStateOf(false) }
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
                    Text(text = label(item), modifier = Modifier.weight(1f))
                    Box {
                        TextButton(onClick = { placementMenu = true }) {
                            Text(stringResource(placement.label))
                        }
                        DropdownMenu(
                            expanded = placementMenu,
                            onDismissRequest = { placementMenu = false },
                        ) {
                            ActionPlacement.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(option.label)) },
                                    onClick = {
                                        placementMenu = false
                                        onPlacement(item, option)
                                    },
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = stringResource(R.string.settings_nav_drag),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .pointerInput(key) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingKey = key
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
                                        if (draggingKey == key) {
                                            dragOffset += dragAmount.y
                                            val currentGroup = latestItems.filter {
                                                placementOf(it) == placement
                                            }
                                            val from = currentGroup.indexOf(item)
                                            if (from >= 0) {
                                                var to = from
                                                while (
                                                    dragOffset > rowPitchPx / 2f &&
                                                    to < currentGroup.lastIndex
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
                                                    val next = currentGroup.toMutableList()
                                                    next.removeAt(from)
                                                    next.add(to, item)
                                                    commitGroup(placement, next)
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
    }
}


@Composable
private fun EventFieldGroupsCard(
    config: NavigationConfig,
    onConfigChange: (NavigationConfig) -> Unit,
) {
    data class FieldOption(val key: String, val label: Int)
    val groups = listOf(
        Pair(EventKind.Trip, listOf(
            FieldOption(NavigationConfig.EVENT_DESTINATION, R.string.nav_event_destination),
            FieldOption(NavigationConfig.EVENT_TRANSPORT, R.string.nav_event_transport),
            FieldOption(NavigationConfig.EVENT_COMPANIONS, R.string.nav_event_companions),
            FieldOption(NavigationConfig.EVENT_RATING, R.string.nav_event_rating),
        )),
        Pair(EventKind.Show, listOf(
            FieldOption(NavigationConfig.EVENT_CITY, R.string.nav_event_city),
            FieldOption(NavigationConfig.EVENT_VENUE, R.string.nav_event_venue),
            FieldOption(NavigationConfig.EVENT_SHOW_TYPE, R.string.nav_event_show_type),
            FieldOption(NavigationConfig.EVENT_ARTIST, R.string.nav_event_artist),
            FieldOption(NavigationConfig.EVENT_GUESTS, R.string.nav_event_guests),
            FieldOption(NavigationConfig.EVENT_RATING, R.string.nav_event_rating),
        )),
        Pair(EventKind.Movie, listOf(
            FieldOption(NavigationConfig.EVENT_SOURCE, R.string.nav_event_source),
            FieldOption(NavigationConfig.EVENT_CREATOR, R.string.nav_event_creator),
            FieldOption(NavigationConfig.EVENT_DIRECTOR, R.string.nav_event_director),
            FieldOption(NavigationConfig.EVENT_ACTORS, R.string.nav_event_actors),
            FieldOption(NavigationConfig.EVENT_LABEL, R.string.nav_event_label),
            FieldOption(NavigationConfig.EVENT_TAGS, R.string.nav_event_tags),
            FieldOption(NavigationConfig.EVENT_RATING, R.string.nav_event_rating),
        )),
        Pair(EventKind.Game, listOf(
            FieldOption(NavigationConfig.EVENT_PLATFORM, R.string.nav_event_platform),
            FieldOption(NavigationConfig.EVENT_DEVELOPER, R.string.nav_event_developer),
            FieldOption(NavigationConfig.EVENT_GENRES, R.string.nav_event_genres),
            FieldOption(NavigationConfig.EVENT_GAMESTATUS, R.string.nav_event_gamestatus),
            FieldOption(NavigationConfig.EVENT_RATING, R.string.nav_event_rating),
        )),
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_event_fields),
                style = MaterialTheme.typography.titleMedium,
            )
            groups.forEach { (kind, fields) ->
                var expanded by remember { mutableStateOf(false) }
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(kind.label),
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                        else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                    )
                }
                if (expanded) {
                    fields.forEach { field ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = field.key in config.tabs,
                                onCheckedChange = { checked ->
                                    val next = if (checked) {
                                        if (config.tabs.size >= NavigationConfig.MAX_TABS) {
                                            config.tabs
                                        } else {
                                            config.tabs + field.key
                                        }
                                    } else {
                                        config.tabs - field.key
                                    }
                                    onConfigChange(config.copy(tabs = next).normalized())
                                },
                            )
                            Text(stringResource(field.label))
                        }
                    }
                }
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
        NavigationConfig.EVENT_SOURCE -> stringResource(R.string.nav_event_source)
        NavigationConfig.EVENT_RATING -> stringResource(R.string.nav_event_rating)
        NavigationConfig.EVENT_DESTINATION -> stringResource(R.string.nav_event_destination)
        NavigationConfig.EVENT_SHOW_TYPE -> stringResource(R.string.nav_event_show_type)
        NavigationConfig.EVENT_PLATFORM -> stringResource(R.string.nav_event_platform)
        NavigationConfig.EVENT_TRANSPORT -> stringResource(R.string.nav_event_transport)
        NavigationConfig.EVENT_COMPANIONS -> stringResource(R.string.nav_event_companions)
        NavigationConfig.EVENT_CITY -> stringResource(R.string.nav_event_city)
        NavigationConfig.EVENT_VENUE -> stringResource(R.string.nav_event_venue)
        NavigationConfig.EVENT_ARTIST -> stringResource(R.string.nav_event_artist)
        NavigationConfig.EVENT_GUESTS -> stringResource(R.string.nav_event_guests)
        NavigationConfig.EVENT_CREATOR -> stringResource(R.string.nav_event_creator)
        NavigationConfig.EVENT_DIRECTOR -> stringResource(R.string.nav_event_director)
        NavigationConfig.EVENT_ACTORS -> stringResource(R.string.nav_event_actors)
        NavigationConfig.EVENT_LABEL -> stringResource(R.string.nav_event_label)
        NavigationConfig.EVENT_TAGS -> stringResource(R.string.nav_event_tags)
        NavigationConfig.EVENT_DEVELOPER -> stringResource(R.string.nav_event_developer)
        NavigationConfig.EVENT_GENRES -> stringResource(R.string.nav_event_genres)
        NavigationConfig.EVENT_GAMESTATUS -> stringResource(R.string.nav_event_gamestatus)
        NavigationConfig.CALENDAR -> stringResource(R.string.tab_calendar)
        else -> key
    }
}

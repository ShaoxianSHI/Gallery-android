package io.github.shaoxianshi.gallery.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Description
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.settings.DateGrouping
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.ThemeStyle
import io.github.shaoxianshi.gallery.core.data.settings.ActionPlacement
import io.github.shaoxianshi.gallery.core.data.settings.ActionContext
import io.github.shaoxianshi.gallery.ui.components.eventKindIcon
import io.github.shaoxianshi.gallery.ui.gallery.NavItem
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
    themeStyle: ThemeStyle,
    onThemeStyleChange: (ThemeStyle) -> Unit,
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

        if (page == SettingsPage.Main) Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.settings_theme_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeStyle.entries.forEach { style ->
                        FilterChip(
                            selected = themeStyle == style,
                            onClick = { onThemeStyleChange(style) },
                            label = { Text(stringResource(style.label)) },
                        )
                    }
                }
            }
        }

        if (page == SettingsPage.Main) Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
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
                modifier = Modifier.padding(12.dp),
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
                val rowHeight = 40.dp
                val rowPitchPx = with(density) { rowHeight.toPx() }
                LaunchedEffect(config.tabs) {
                    if (draggingKey == null) orderedTabs = config.tabs
                }
                val selectedTabs = orderedTabs
                val eventFieldGroups = listOf(
                    Pair(EventKind.Trip, listOf(
                        NavigationConfig.EVENT_TRIP to R.string.event_kind_trip,
                        NavigationConfig.EVENT_DESTINATION to R.string.nav_event_destination,
                        NavigationConfig.EVENT_TRANSPORT to R.string.nav_event_transport,
                        NavigationConfig.EVENT_COMPANIONS to R.string.nav_event_companions,
                        NavigationConfig.EVENT_RATING to R.string.nav_event_rating,
                    )),
                    Pair(EventKind.Show, listOf(
                        NavigationConfig.EVENT_SHOW to R.string.event_kind_show,
                        NavigationConfig.EVENT_CITY to R.string.nav_event_city,
                        NavigationConfig.EVENT_VENUE to R.string.nav_event_venue,
                        NavigationConfig.EVENT_SHOW_TYPE to R.string.nav_event_show_type,
                        NavigationConfig.EVENT_ARTIST to R.string.nav_event_artist,
                        NavigationConfig.EVENT_GUESTS to R.string.nav_event_guests,
                        NavigationConfig.EVENT_RATING to R.string.nav_event_rating,
                    )),
                    Pair(EventKind.Movie, listOf(
                        NavigationConfig.EVENT_MOVIE to R.string.event_kind_movie,
                        NavigationConfig.EVENT_SOURCE to R.string.nav_event_source,
                        NavigationConfig.EVENT_CREATOR to R.string.nav_event_creator,
                        NavigationConfig.EVENT_DIRECTOR to R.string.nav_event_director,
                        NavigationConfig.EVENT_ACTORS to R.string.nav_event_actors,
                        NavigationConfig.EVENT_LABEL to R.string.nav_event_label,
                        NavigationConfig.EVENT_TAGS to R.string.nav_event_tags,
                        NavigationConfig.EVENT_RATING to R.string.nav_event_rating,
                    )),
                    Pair(EventKind.Game, listOf(
                        NavigationConfig.EVENT_GAME to R.string.event_kind_game,
                        NavigationConfig.EVENT_PLATFORM to R.string.nav_event_platform,
                        NavigationConfig.EVENT_DEVELOPER to R.string.nav_event_developer,
                        NavigationConfig.EVENT_GENRES to R.string.nav_event_genres,
                        NavigationConfig.EVENT_GAMESTATUS to R.string.nav_event_gamestatus,
                        NavigationConfig.EVENT_RATING to R.string.nav_event_rating,
                    )),
                )
                val eventKeys = eventFieldGroups.flatMap { it.second.map { field -> field.first } }.toSet()
                val unselectedTabs = NavigationConfig.ALL_TABS
                    .filterNot { it in selectedTabs || it in eventKeys }
                var expandedEventKind by remember { mutableStateOf<EventKind?>(null) }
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
                                Icon(
                                    imageVector = navIcon(tabKey),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = navLabel(tabKey),
                                    modifier = Modifier.weight(1f),
                                )
                                Checkbox(
                                    checked = true,
                                    onCheckedChange = { value ->
                                        if (!value) commitTabs(selectedTabs - tabKey)
                                    },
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
                            Icon(
                                imageVector = navIcon(tabKey),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = navLabel(tabKey),
                                modifier = Modifier.weight(1f),
                            )
                            Checkbox(
                                checked = false,
                                enabled = !atLimit,
                                onCheckedChange = { value ->
                                    if (value) commitTabs(selectedTabs + tabKey)
                                },
                            )
                        }
                    }
                    if (unselectedTabs.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    eventFieldGroups.forEach { (kind, fields) ->
                        val expanded = expandedEventKind == kind
                        TextButton(
                            onClick = {
                                expandedEventKind = if (expanded) null else kind
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = eventKindIcon(kind),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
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
                            fields.forEach { (key, label) ->
                                val selected = key in selectedTabs
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(rowHeight)
                                        .clickable {
                                            commitTabs(
                                                if (selected) selectedTabs - key
                                                else if (!atLimit) selectedTabs + key
                                                else selectedTabs,
                                            )
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = navIcon(key),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = when (key) {
                                            NavigationConfig.EVENT_TRIP,
                                            NavigationConfig.EVENT_SHOW,
                                            NavigationConfig.EVENT_MOVIE,
                                            NavigationConfig.EVENT_GAME,
                                            -> stringResource(label)

                                            else -> "${stringResource(kind.label)} · " +
                                                stringResource(label)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    Checkbox(
                                        checked = selected,
                                        enabled = !atLimit || selected,
                                        onCheckedChange = { value ->
                                            commitTabs(
                                                if (value) {
                                                    if (atLimit) selectedTabs
                                                    else selectedTabs + key
                                                } else {
                                                    selectedTabs - key
                                                },
                                            )
                                        },
                                    )
                                }
                            }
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
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.settings_date_grouping),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateGrouping.entries.forEach { grouping ->
                        FilterChip(
                            selected = config.dateGrouping == grouping,
                            onClick = {
                                onConfigChange(
                                    config.copy(dateGrouping = grouping).normalized(),
                                )
                            },
                            label = { Text(stringResource(grouping.label)) },
                        )
                    }
                }
            }
        }


        if (page == SettingsPage.Main)         Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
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
                modifier = Modifier.padding(12.dp),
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


        if (page == SettingsPage.Main)         Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_calendar),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.settings_calendar_app),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = config.calendarApp == NavigationConfig.CALENDAR_APP_SYSTEM,
                        onClick = {
                            onConfigChange(
                                config.copy(
                                    calendarApp = NavigationConfig.CALENDAR_APP_SYSTEM,
                                ),
                            )
                        },
                        label = { Text(stringResource(R.string.settings_calendar_system)) },
                    )
                    FilterChip(
                        selected = config.calendarApp == NavigationConfig.CALENDAR_APP_GOOGLE,
                        onClick = {
                            onConfigChange(
                                config.copy(
                                    calendarApp = NavigationConfig.CALENDAR_APP_GOOGLE,
                                ),
                            )
                        },
                        label = { Text(stringResource(R.string.settings_calendar_google)) },
                    )
                }
            }
        }


        if (page == SettingsPage.Actions) Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                ActionContext.entries.forEach { context ->
                    val actionConfig = config.actionConfig(context)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ActionPlacementSection(
                                title = stringResource(context.label),
                                items = actionConfig.order,
                                placements = actionConfig.placements,
                                label = { stringResource(it.label) },
                                icon = { it.icon },
                                name = { it.name },
                                onPlacement = { action, placement ->
                                    onConfigChange(
                                        config.withActionConfig(
                                            context,
                                            actionConfig.copy(
                                                placements = actionConfig.placements +
                                                    (action.name to placement.name.lowercase()),
                                            ),
                                        ).normalized(),
                                    )
                                },
                                onOrder = { order ->
                                    onConfigChange(
                                        config.withActionConfig(
                                            context,
                                            actionConfig.copy(order = order),
                                        ).normalized(),
                                    )
                                },
                            )
                        }
                    }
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
    icon: (T) -> ImageVector,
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
    val rowHeight = 40.dp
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
        val groups = ActionPlacement.entries.map { placement ->
            placement to items.filter { placementOf(it) == placement }
        }.filter { it.second.isNotEmpty() }
        groups.forEachIndexed { groupIndex, (placement, group) ->
            if (groupIndex > 0) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            }
            Text(
                text = stringResource(placement.label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 2.dp),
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
                    Icon(
                        imageVector = icon(item),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = label(item),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Box {
                        TextButton(
                            onClick = { placementMenu = true },
                            modifier = Modifier.height(36.dp),
                        ) {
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
                                        val currentGroup = latestItems.filter {
                                            placementOf(it) == placement
                                        }
                                        val from = currentGroup.indexOf(item)
                                        if (from >= 0) {
                                            val shift = (dragOffset / rowPitchPx).roundToInt()
                                            val to = (from + shift).coerceIn(
                                                0,
                                                currentGroup.lastIndex,
                                            )
                                            if (to != from) {
                                                val next = currentGroup.toMutableList()
                                                next.removeAt(from)
                                                next.add(to, item)
                                                commitGroup(placement, next)
                                            }
                                        }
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
        NavigationConfig.EVENT_TRIP -> stringResource(R.string.event_kind_trip)
        NavigationConfig.EVENT_SHOW -> stringResource(R.string.event_kind_show)
        NavigationConfig.EVENT_MOVIE -> stringResource(R.string.event_kind_movie)
        NavigationConfig.EVENT_GAME -> stringResource(R.string.event_kind_game)
        NavigationConfig.EVENT_SOURCE -> stringResource(EventKind.Movie.label) + " · " + stringResource(R.string.nav_event_source)
        NavigationConfig.EVENT_RATING -> stringResource(R.string.nav_event_rating)
        NavigationConfig.EVENT_DESTINATION -> stringResource(EventKind.Trip.label) + " · " + stringResource(R.string.nav_event_destination)
        NavigationConfig.EVENT_SHOW_TYPE -> stringResource(EventKind.Show.label) + " · " + stringResource(R.string.nav_event_show_type)
        NavigationConfig.EVENT_PLATFORM -> stringResource(EventKind.Game.label) + " · " + stringResource(R.string.nav_event_platform)
        NavigationConfig.EVENT_TRANSPORT -> stringResource(EventKind.Trip.label) + " · " + stringResource(R.string.nav_event_transport)
        NavigationConfig.EVENT_COMPANIONS -> stringResource(EventKind.Trip.label) + " · " + stringResource(R.string.nav_event_companions)
        NavigationConfig.EVENT_CITY -> stringResource(EventKind.Show.label) + " · " + stringResource(R.string.nav_event_city)
        NavigationConfig.EVENT_VENUE -> stringResource(EventKind.Show.label) + " · " + stringResource(R.string.nav_event_venue)
        NavigationConfig.EVENT_ARTIST -> stringResource(EventKind.Show.label) + " · " + stringResource(R.string.nav_event_artist)
        NavigationConfig.EVENT_GUESTS -> stringResource(EventKind.Show.label) + " · " + stringResource(R.string.nav_event_guests)
        NavigationConfig.EVENT_CREATOR -> stringResource(EventKind.Movie.label) + " · " + stringResource(R.string.nav_event_creator)
        NavigationConfig.EVENT_DIRECTOR -> stringResource(EventKind.Movie.label) + " · " + stringResource(R.string.nav_event_director)
        NavigationConfig.EVENT_ACTORS -> stringResource(EventKind.Movie.label) + " · " + stringResource(R.string.nav_event_actors)
        NavigationConfig.EVENT_LABEL -> stringResource(EventKind.Movie.label) + " · " + stringResource(R.string.nav_event_label)
        NavigationConfig.EVENT_TAGS -> stringResource(EventKind.Movie.label) + " · " + stringResource(R.string.nav_event_tags)
        NavigationConfig.EVENT_DEVELOPER -> stringResource(EventKind.Game.label) + " · " + stringResource(R.string.nav_event_developer)
        NavigationConfig.EVENT_GENRES -> stringResource(EventKind.Game.label) + " · " + stringResource(R.string.nav_event_genres)
        NavigationConfig.EVENT_GAMESTATUS -> stringResource(EventKind.Game.label) + " · " + stringResource(R.string.nav_event_gamestatus)
        NavigationConfig.CALENDAR -> stringResource(R.string.tab_calendar)
        else -> key
    }
}

private fun navIcon(key: String): ImageVector =
    NavItem.byKey(key)?.icon ?: Icons.Default.Description

package io.github.shaoxianshi.gallery.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.settings.AppSettings
import io.github.shaoxianshi.gallery.core.search.PhotoSearch
import io.github.shaoxianshi.gallery.ui.components.PhotoTile
import io.github.shaoxianshi.gallery.ui.dialogs.DialogCloseButton
import io.github.shaoxianshi.gallery.ui.dialogs.GalleryAlertDialog
import io.github.shaoxianshi.gallery.ui.search.SearchFacet
import io.github.shaoxianshi.gallery.ui.search.SearchFacetSection
import io.github.shaoxianshi.gallery.ui.search.buildSearchFacetSections
import io.github.shaoxianshi.gallery.ui.search.matchesSearchFacets
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    photos: List<ScannedPhoto>,
    levelPhotos: List<ScannedPhoto>,
    ftsSearch: suspend (String) -> List<ScannedPhoto>,
    imageLoader: ImageLoader,
    gridColumns: Int,
    searchAllLibrary: Boolean,
    onOpenPhoto: (List<ScannedPhoto>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val searchFocus = remember { FocusRequester() }
    var query by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var history by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedFacetIds by rememberSaveable(
        stateSaver = listSaver(
            save = { it.toList() },
            restore = { it.toSet() },
        ),
    ) { mutableStateOf<Set<String>>(emptySet()) }

    val rootFolderLabel = stringResource(R.string.folders_root)
    val source = if (searchAllLibrary) photos else levelPhotos
    val facetSections = remember(source, rootFolderLabel) {
        buildSearchFacetSections(source, rootFolderLabel)
    }
    val facetsById = remember(facetSections) {
        facetSections.flatMap { it.facets }.associateBy { it.id }
    }
    val activeFacetIds = remember(selectedFacetIds, facetsById) {
        selectedFacetIds.filterTo(mutableSetOf()) { it in facetsById }
    }
    val selectedFacets = remember(activeFacetIds, facetsById) {
        activeFacetIds.mapNotNull(facetsById::get)
    }
    val hasConditions = query.isNotBlank() || activeFacetIds.isNotEmpty()

    LaunchedEffect(Unit) {
        history = AppSettings.loadSearchHistory(context)
    }

    // 进入搜索页自动聚焦；pages 之间切换后回来也能直接继续输入。
    LaunchedEffect(Unit) {
        searchFocus.requestFocus()
        delay(120)
        keyboard?.show()
    }

    LaunchedEffect(query) {
        delay(250)
        debouncedQuery = query
    }

    LaunchedEffect(debouncedQuery, source, ftsSearch, activeFacetIds, facetsById) {
        if (debouncedQuery.isBlank() && activeFacetIds.isEmpty()) {
            results = emptyList()
            return@LaunchedEffect
        }
        val matcher = PhotoSearch.matcher(debouncedQuery)
        val sourcePaths = source.mapTo(HashSet()) { it.relPath }
        val ftsHits = if (debouncedQuery.isNotBlank() && '#' !in debouncedQuery) {
            ftsSearch(debouncedQuery).filter { it.relPath in sourcePaths }
        } else {
            emptyList()
        }
        val base = if (ftsHits.isNotEmpty()) ftsHits else source
        results = base.filter { photo ->
            matcher(photo) && matchesSearchFacets(photo, activeFacetIds, facetsById)
        }
    }

    fun submit() {
        debouncedQuery = query
        if (query.trim().length >= 2) {
            scope.launch {
                AppSettings.addSearchHistory(context, query.trim())
                history = AppSettings.loadSearchHistory(context)
            }
        }
    }

    fun toggleFacet(id: String) {
        selectedFacetIds = if (id in selectedFacetIds) {
            selectedFacetIds - id
        } else {
            selectedFacetIds + id
        }
    }

    fun clearAll() {
        query = ""
        debouncedQuery = ""
        selectedFacetIds = emptySet()
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(gridColumns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.search_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocus)
                        .onFocusChanged {
                            if (it.isFocused) keyboard?.show()
                        },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showHelp = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = stringResource(
                                    R.string.search_syntax_title,
                                ),
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                )
                if (hasConditions) {
                    ActiveFiltersRow(
                        selected = selectedFacets,
                        onOpenFilters = { showFilters = true },
                        onToggle = ::toggleFacet,
                        onClearAll = ::clearAll,
                    )
                    Text(
                        text = if (query != debouncedQuery) {
                            stringResource(R.string.search_searching)
                        } else {
                            stringResource(R.string.search_results, results.size)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    if (history.isNotEmpty()) {
                        SearchHistoryRow(
                            history = history,
                            onPick = { query = it },
                            onClear = {
                                scope.launch {
                                    AppSettings.clearSearchHistory(context)
                                    history = emptyList()
                                }
                            },
                        )
                    }
                    if (facetSections.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_no_facets),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        facetSections.forEach { section ->
                            SearchFacetSectionView(
                                section = section,
                                selectedIds = activeFacetIds,
                                onToggle = ::toggleFacet,
                            )
                        }
                    }
                }
            }
        }
        itemsIndexed(results, key = { _, photo -> photo.uri.toString() }) { index, photo ->
            PhotoTile(
                photo = photo,
                imageLoader = imageLoader,
                onClick = { onOpenPhoto(results, index) },
            )
        }
    }

    if (showFilters) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilters = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.search_filter),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Row {
                        TextButton(onClick = { selectedFacetIds = emptySet() }) {
                            Text(stringResource(R.string.search_clear_filters))
                        }
                        TextButton(onClick = { showFilters = false }) {
                            Text(stringResource(R.string.search_filter_done))
                        }
                    }
                }
                if (facetSections.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_no_facets),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    facetSections.forEach { section ->
                        SearchFacetSectionView(
                            section = section,
                            selectedIds = activeFacetIds,
                            onToggle = ::toggleFacet,
                        )
                    }
                }
            }
        }
    }

    if (showHelp) {
        GalleryAlertDialog(
            onDismissRequest = { showHelp = false },
            title = stringResource(R.string.search_syntax_title),
            scrollable = false,
            dismissButton = null,
            confirmButton = {
                DialogCloseButton(onClick = { showHelp = false })
            },
        ) {
            Text(stringResource(R.string.search_syntax_hint))
        }
    }
}

@Composable
private fun ActiveFiltersRow(
    selected: List<SearchFacet>,
    onOpenFilters: () -> Unit,
    onToggle: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            AssistChip(
                onClick = onOpenFilters,
                label = {
                    Text(
                        if (selected.isEmpty()) {
                            stringResource(R.string.search_filter)
                        } else {
                            stringResource(R.string.search_filter_count, selected.size)
                        },
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
        items(selected, key = { it.id }) { facet ->
            FilterChip(
                selected = true,
                onClick = { onToggle(facet.id) },
                label = { Text(facetLabel(facet)) },
                leadingIcon = {
                    Icon(
                        imageVector = facet.icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }
        item {
            AssistChip(
                onClick = onClearAll,
                label = { Text(stringResource(R.string.search_clear_all)) },
            )
        }
    }
}

@Composable
private fun SearchHistoryRow(
    history: List<String>,
    onPick: (String) -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.search_history),
                style = MaterialTheme.typography.labelLarge,
            )
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = stringResource(R.string.search_clear_history),
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(history, key = { it }) { item ->
                AssistChip(
                    onClick = { onPick(item) },
                    label = { Text(item) },
                )
            }
        }
    }
}

@Composable
private fun SearchFacetSectionView(
    section: SearchFacetSection,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
) {
    var expanded by rememberSaveable(section.group.name) { mutableStateOf(true) }
    Column(modifier = Modifier.fillMaxWidth()) {
        if (section.titleRes != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(section.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (expanded) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Default.ExpandMore
                    },
                    contentDescription = null,
                )
            }
        }
        if (section.titleRes == null || expanded) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(section.facets, key = { it.id }) { facet ->
                    FilterChip(
                        selected = facet.id in selectedIds,
                        onClick = { onToggle(facet.id) },
                        label = { Text(facetLabel(facet)) },
                        leadingIcon = {
                            Icon(
                                imageVector = facet.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun facetLabel(facet: SearchFacet): String {
    return facet.labelRes?.let { stringResource(it) } ?: facet.label
}

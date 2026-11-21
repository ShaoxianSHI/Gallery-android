package io.github.shaoxianshi.gallery.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.settings.AppSettings
import io.github.shaoxianshi.gallery.core.search.PhotoSearch
import io.github.shaoxianshi.gallery.ui.components.PhotoTile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    photos: List<ScannedPhoto>,
    levelPhotos: List<ScannedPhoto>,
    ftsSearch: suspend (String) -> List<ScannedPhoto>,
    imageLoader: ImageLoader,
    gridColumns: Int,
    onOpenPhoto: (List<ScannedPhoto>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var libraryScope by rememberSaveable { mutableStateOf(true) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var history by remember { mutableStateOf<List<String>>(emptyList()) }
    val source = if (libraryScope) photos else levelPhotos

    LaunchedEffect(Unit) {
        history = AppSettings.loadSearchHistory(context)
    }

    LaunchedEffect(query) {
        delay(250)
        debouncedQuery = query
    }

    LaunchedEffect(debouncedQuery, source, ftsSearch) {
        if (debouncedQuery.isBlank()) {
            results = emptyList()
            return@LaunchedEffect
        }
        val matcher = PhotoSearch.matcher(debouncedQuery)
        val sourcePaths = source.mapTo(HashSet()) { it.relPath }
        val ftsHits = if ('#' !in debouncedQuery) {
            ftsSearch(debouncedQuery).filter { it.relPath in sourcePaths }
        } else {
            emptyList()
        }
        results = if (ftsHits.isNotEmpty()) {
            ftsHits.filter(matcher)
        } else {
            source.filter(matcher)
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
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = libraryScope,
                        onClick = { libraryScope = true },
                        label = { Text(stringResource(R.string.search_scope_library)) },
                    )
                    FilterChip(
                        selected = !libraryScope,
                        onClick = { libraryScope = false },
                        label = { Text(stringResource(R.string.search_scope_level)) },
                    )
                }
                if (query.isBlank() && history.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.search_history),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        IconButton(
                            onClick = {
                                scope.launch {
                                    AppSettings.clearSearchHistory(context)
                                    history = emptyList()
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = stringResource(
                                    R.string.search_clear_history,
                                ),
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(history, key = { it }) { item ->
                            AssistChip(
                                onClick = { query = item },
                                label = { Text(item) },
                            )
                        }
                    }
                }
                if (query.isNotBlank()) {
                    Text(
                        text = if (query != debouncedQuery) {
                            stringResource(R.string.search_searching)
                        } else {
                            stringResource(R.string.search_results, results.size)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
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

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text(stringResource(R.string.search_syntax_title)) },
            text = { Text(stringResource(R.string.search_syntax_hint)) },
            confirmButton = {
                TextButton(onClick = { showHelp = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }
}

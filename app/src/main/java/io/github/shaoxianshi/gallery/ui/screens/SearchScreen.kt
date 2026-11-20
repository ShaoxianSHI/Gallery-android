package io.github.shaoxianshi.gallery.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.search.PhotoSearch
import io.github.shaoxianshi.gallery.ui.components.PhotoTile

@Composable
fun SearchScreen(
    photos: List<ScannedPhoto>,
    levelPhotos: List<ScannedPhoto>,
    imageLoader: ImageLoader,
    gridColumns: Int,
    onOpenPhoto: (List<ScannedPhoto>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var libraryScope by rememberSaveable { mutableStateOf(true) }
    val source = if (libraryScope) photos else levelPhotos
    val results = remember(source, query) {
        if (query.isBlank()) emptyList() else source.filter(PhotoSearch.matcher(query))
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
                )
                Text(
                    text = stringResource(R.string.search_syntax_hint),
                    style = MaterialTheme.typography.bodySmall,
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
                Text(
                    text = if (query.isBlank()) {
                        stringResource(R.string.search_start)
                    } else {
                        stringResource(R.string.search_results, results.size)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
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
}

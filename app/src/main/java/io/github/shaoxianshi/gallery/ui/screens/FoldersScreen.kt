package io.github.shaoxianshi.gallery.ui.screens

import io.github.shaoxianshi.gallery.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.ui.components.CachedPhotoImage


@Composable
internal fun FoldersScreen(
    photos: List<ScannedPhoto>,
    imageLoader: ImageLoader,
    albumCovers: Map<String, String>,
    onOpenFolder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val folders = remember(photos) {
        photos.groupBy { it.folder }.toList().sortedBy { it.first }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.folders_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        }
        items(folders, key = { it.first }) { (folder, items) ->
            val cover = albumCovers[folder]
                ?.let { rel -> photos.firstOrNull { it.relPath == rel } }
                ?: items.first()
            Card(onClick = { onOpenFolder(folder) }) {
                Column {
                    CachedPhotoImage(
                        photo = cover,
                        imageLoader = imageLoader,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.4f),
                    )
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = folder.ifBlank {
                                stringResource(R.string.folders_root)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            minLines = 2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.folders_count, items.size),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

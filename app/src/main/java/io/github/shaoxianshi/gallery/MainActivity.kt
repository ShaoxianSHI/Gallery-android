package io.github.shaoxianshi.gallery

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.video.VideoFrameDecoder
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.SafLibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.SafPhotoScanner
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.settings.AppSettings
import io.github.shaoxianshi.gallery.ui.theme.GalleryTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GalleryTheme {
                GalleryApp()
            }
        }
    }
}

private enum class GalleryTab(
    @param:StringRes val label: Int,
    val icon: ImageVector,
) {
    Photos(R.string.tab_photos, Icons.Default.PhotoLibrary),
    Folders(R.string.tab_folders, Icons.Default.Folder),
    Calendar(R.string.tab_calendar, Icons.Default.CalendarMonth),
    Search(R.string.tab_search, Icons.Default.Search),
    Settings(R.string.tab_settings, Icons.Default.Settings),
}

private val defaultTabs = listOf(
    GalleryTab.Photos,
    GalleryTab.Folders,
    GalleryTab.Calendar,
    GalleryTab.Search,
)

@Composable
fun GalleryApp() {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var libraryUri by remember { mutableStateOf("") }
    var probe by remember { mutableStateOf<LibraryProbe?>(null) }
    var probing by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var folderCount by remember { mutableIntStateOf(0) }
    var scanning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var folderFilter by remember { mutableStateOf<String?>(null) }
    var viewerPhotos by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
    }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            persistPermission(context, uri)
            libraryUri = uri.toString()
            scope.launch {
                AppSettings.saveLibraryUri(context, uri.toString())
            }
        }
    }

    LaunchedEffect(Unit) {
        libraryUri = AppSettings.loadLibraryUri(context)
    }

    LaunchedEffect(libraryUri) {
        photos = emptyList()
        folderCount = 0
        scanError = null
        folderFilter = null
        if (libraryUri.isBlank()) {
            probe = null
            return@LaunchedEffect
        }
        probing = true
        probe = withContext(Dispatchers.IO) {
            SafLibraryProbe.probe(context, Uri.parse(libraryUri))
        }
        probing = false
    }

    val selected = defaultTabs[selectedIndex]
    Scaffold(
        bottomBar = {
            NavigationBar {
                defaultTabs.forEachIndexed { index, tab ->
                    val label = stringResource(tab.label)
                    NavigationBarItem(
                        selected = selectedIndex == index,
                        onClick = { selectedIndex = index },
                        icon = { Icon(tab.icon, contentDescription = label) },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { padding ->
        when (selected) {
            GalleryTab.Photos -> PhotosScreen(
                libraryUri = libraryUri,
                probe = probe,
                probing = probing,
                photos = photos,
                folderCount = folderCount,
                folderFilter = folderFilter,
                scanning = scanning,
                scanError = scanError,
                imageLoader = imageLoader,
                onPick = { picker.launch(null) },
                onClearFolder = { folderFilter = null },
                onOpenPhoto = { list, index ->
                    viewerPhotos = list
                    viewerIndex = index
                },
                onClear = {
                    libraryUri = ""
                    folderFilter = null
                    scope.launch { AppSettings.saveLibraryUri(context, "") }
                },
                onScan = {
                    if (libraryUri.isNotBlank() && !scanning) {
                        scope.launch {
                            scanning = true
                            scanError = null
                            val result = withContext(Dispatchers.IO) {
                                SafPhotoScanner.scan(context, Uri.parse(libraryUri))
                            }
                            photos = result.photos
                            folderCount = result.folderCount
                            scanError = result.error
                            scanning = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )

            GalleryTab.Folders -> FoldersScreen(
                photos = photos,
                imageLoader = imageLoader,
                onOpenFolder = { folder ->
                    folderFilter = folder
                    selectedIndex = defaultTabs.indexOf(GalleryTab.Photos)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )

            else -> PlaceholderScreen(
                tab = selected,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        }
    }

    val openIndex = viewerIndex
    if (openIndex != null && viewerPhotos.isNotEmpty()) {
        PhotoViewer(
            photos = viewerPhotos,
            initialIndex = openIndex,
            imageLoader = imageLoader,
            onDismiss = { viewerIndex = null },
            onShare = { photo -> sharePhoto(context, photo) },
        )
    }
}

private fun persistPermission(context: android.content.Context, uri: Uri) {
    val readWrite = Intent.FLAG_GRANT_READ_URI_PERMISSION or
        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    val ok = runCatching {
        context.contentResolver.takePersistableUriPermission(uri, readWrite)
    }.isSuccess || runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    }.isSuccess
    if (!ok) {
        // 有些 provider 只给一次性授权；仍然可以探测，只是重启后要重新选。
        android.util.Log.w("Gallery", "无法持久化 SAF 授权：$uri")
    }
}

@Composable
private fun PhotosScreen(
    libraryUri: String,
    probe: LibraryProbe?,
    probing: Boolean,
    photos: List<ScannedPhoto>,
    folderCount: Int,
    folderFilter: String?,
    scanning: Boolean,
    scanError: String?,
    imageLoader: ImageLoader,
    onPick: () -> Unit,
    onClearFolder: () -> Unit,
    onOpenPhoto: (List<ScannedPhoto>, Int) -> Unit,
    onClear: () -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visiblePhotos = remember(photos, folderFilter) {
        if (folderFilter == null) photos else photos.filter { it.folder == folderFilter }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.probe_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(R.string.probe_intro),
                    style = MaterialTheme.typography.bodyMedium,
                )

                if (libraryUri.isBlank()) {
                    Button(onClick = onPick) {
                        Text(stringResource(R.string.probe_pick))
                    }
                } else {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.probe_uri),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                text = libraryUri,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (probing) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.probe_working))
                                }
                            }
                            probe?.let { ProbeResult(it) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onPick) {
                            Text(stringResource(R.string.probe_change))
                        }
                        TextButton(onClick = onClear) {
                            Text(stringResource(R.string.probe_clear))
                        }
                    }
                    if (photos.isEmpty()) {
                        Button(onClick = onScan, enabled = !scanning) {
                            Text(
                                stringResource(
                                    if (scanning) R.string.scan_working else R.string.scan_start,
                                ),
                            )
                        }
                        if (scanning) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                Text(stringResource(R.string.scan_working))
                            }
                        }
                        scanError?.let {
                            Text(
                                text = stringResource(R.string.scan_error, it),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        if (!scanning && scanError == null) {
                            Text(
                                text = stringResource(R.string.scan_empty_hint),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(
                                R.string.scan_summary,
                                photos.size,
                                folderCount,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    folderFilter?.let { folder ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.folder_filter,
                                    folder.ifBlank { stringResource(R.string.folders_root) },
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            TextButton(onClick = onClearFolder) {
                                Text(stringResource(R.string.folder_clear))
                            }
                        }
                        if (visiblePhotos.isEmpty()) {
                            Text(
                                text = stringResource(R.string.folder_filter_empty),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        } else {
                            Text(
                                text = stringResource(
                                    R.string.folder_filter_count,
                                    visiblePhotos.size,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        itemsIndexed(visiblePhotos, key = { _, photo -> photo.uri.toString() }) { index, photo ->
            AsyncImage(
                model = photo.uri,
                imageLoader = imageLoader,
                contentDescription = photo.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenPhoto(visiblePhotos, index) },
            )
        }
    }
}

@Composable
private fun ProbeResult(probe: LibraryProbe) {
    if (!probe.ok) {
        Text(
            text = stringResource(R.string.probe_error, probe.error.orEmpty()),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    Text(
        text = stringResource(R.string.probe_library_name, probe.displayName.orEmpty()),
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = stringResource(R.string.probe_children, probe.childCount),
        style = MaterialTheme.typography.bodyMedium,
    )
    ProbeLine(R.string.probe_gallery, probe.hasGalleryDir)
    ProbeLine(R.string.probe_config, probe.hasConfigToml)
    ProbeLine(R.string.probe_config_mobile, probe.hasConfigMobileToml)

    probe.configError?.let { error ->
        Text(
            text = stringResource(R.string.probe_config_error, error),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }

    probe.sharedConfig?.let { config ->
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.probe_shared_config),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = stringResource(
                R.string.probe_key_value,
                "recursive",
                config.recursive.toString(),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        config.thumbnailMaxEdge?.let {
            Text(
                text = stringResource(
                    R.string.probe_key_value,
                    "thumbnail_max_edge",
                    it.toString(),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(
            text = stringResource(
                R.string.probe_key_value,
                "album_covers",
                config.albumCovers.size.toString(),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        config.movieSite?.let {
            Text(
                text = stringResource(R.string.probe_key_value, "movie_site", it),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ProbeLine(@StringRes labelRes: Int, found: Boolean) {
    Text(
        text = stringResource(
            if (found) R.string.probe_found else R.string.probe_missing,
            stringResource(labelRes),
        ),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun FoldersScreen(
    photos: List<ScannedPhoto>,
    imageLoader: ImageLoader,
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
                Text(
                    text = stringResource(R.string.folders_intro),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (folders.isEmpty()) {
                    Text(
                        text = stringResource(R.string.folders_empty),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        items(folders, key = { it.first }) { (folder, items) ->
            Card(onClick = { onOpenFolder(folder) }) {
                Column {
                    AsyncImage(
                        model = items.first().uri,
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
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
                            maxLines = 2,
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

@Composable
private fun PhotoViewer(
    photos: List<ScannedPhoto>,
    initialIndex: Int,
    imageLoader: ImageLoader,
    onDismiss: () -> Unit,
    onShare: (ScannedPhoto) -> Unit,
) {
    val start = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = start,
        pageCount = { photos.size },
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                AsyncImage(
                    model = photos[page].uri,
                    imageLoader = imageLoader,
                    contentDescription = photos[page].name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            val current = photos[pagerState.currentPage]
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.viewer_close),
                        tint = Color.White,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.viewer_counter,
                        pagerState.currentPage + 1,
                        photos.size,
                    ),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                )
                IconButton(onClick = { onShare(current) }) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.viewer_share),
                        tint = Color.White,
                    )
                }
            }

            Text(
                text = current.name,
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp),
            )
        }
    }
}

private fun sharePhoto(context: Context, photo: ScannedPhoto) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = photo.mimeType.ifBlank { "image/*" }
        putExtra(Intent.EXTRA_STREAM, photo.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
}

@Composable
private fun PlaceholderScreen(
    tab: GalleryTab,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(tab.label)
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(label, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.placeholder_m1, label),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GalleryAppPreview() {
    GalleryTheme {
        GalleryApp()
    }
}

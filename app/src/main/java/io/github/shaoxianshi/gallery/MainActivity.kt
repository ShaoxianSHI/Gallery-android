package io.github.shaoxianshi.gallery

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.SafLibraryProbe
import io.github.shaoxianshi.gallery.ui.theme.GalleryTheme
import kotlinx.coroutines.Dispatchers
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
    var libraryUri by rememberSaveable { mutableStateOf("") }
    var probe by remember { mutableStateOf<LibraryProbe?>(null) }
    var probing by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            persistPermission(context, uri)
            libraryUri = uri.toString()
        }
    }

    LaunchedEffect(libraryUri) {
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
                onPick = { picker.launch(null) },
                onClear = { libraryUri = "" },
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
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
            text = stringResource(R.string.probe_key_value, "recursive", config.recursive.toString()),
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

package io.github.shaoxianshi.gallery

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.RadioButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import coil3.video.VideoFrameDecoder
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.SafLibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.SafPhotoScanner
import io.github.shaoxianshi.gallery.core.data.saf.DesktopEventSync
import io.github.shaoxianshi.gallery.core.data.saf.DesktopIndexSync
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.SafJournal
import io.github.shaoxianshi.gallery.core.data.saf.SafMobileConfig
import io.github.shaoxianshi.gallery.core.data.saf.TrashService
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import io.github.shaoxianshi.gallery.core.collation.PinyinKey
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.index.GalleryDatabase
import io.github.shaoxianshi.gallery.core.data.index.toEntity
import io.github.shaoxianshi.gallery.core.data.index.toScannedPhoto
import io.github.shaoxianshi.gallery.core.data.index.withFallback
import io.github.shaoxianshi.gallery.core.data.index.withStored
import io.github.shaoxianshi.gallery.core.data.events.EventDraft
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.events.prefillEventDraft
import io.github.shaoxianshi.gallery.ui.gallery.DeleteRequest
import io.github.shaoxianshi.gallery.ui.gallery.DrawerEntry
import io.github.shaoxianshi.gallery.ui.gallery.GridScroll
import io.github.shaoxianshi.gallery.ui.gallery.GroupLayout
import io.github.shaoxianshi.gallery.ui.gallery.GroupMode
import io.github.shaoxianshi.gallery.ui.gallery.MediaKind
import io.github.shaoxianshi.gallery.ui.gallery.NavItem
import io.github.shaoxianshi.gallery.ui.gallery.Page
import io.github.shaoxianshi.gallery.ui.gallery.PhotoLevel
import io.github.shaoxianshi.gallery.ui.gallery.PhotoSort
import io.github.shaoxianshi.gallery.ui.gallery.parseSortDirections
import io.github.shaoxianshi.gallery.ui.gallery.photoMatchesGroup
import io.github.shaoxianshi.gallery.core.data.saf.persistPermission
import io.github.shaoxianshi.gallery.ui.components.GalleryDrawer
import io.github.shaoxianshi.gallery.ui.screens.FoldersScreen
import io.github.shaoxianshi.gallery.ui.screens.PhotosScreen
import io.github.shaoxianshi.gallery.ui.screens.PhotoViewer
import io.github.shaoxianshi.gallery.ui.share.sharePhoto
import io.github.shaoxianshi.gallery.ui.share.sharePhotos
import io.github.shaoxianshi.gallery.ui.dialogs.EventEditorDialog
import io.github.shaoxianshi.gallery.ui.gallery.GalleryApp
import io.github.shaoxianshi.gallery.core.data.settings.AppSettings
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.ui.screens.CalendarScreen
import io.github.shaoxianshi.gallery.ui.screens.SearchScreen
import io.github.shaoxianshi.gallery.ui.screens.SettingsScreen
import io.github.shaoxianshi.gallery.ui.theme.GalleryTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt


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

@Preview(showBackground = true)
@Composable
private fun GalleryAppPreview() {
    GalleryTheme {
        GalleryApp()
    }
}

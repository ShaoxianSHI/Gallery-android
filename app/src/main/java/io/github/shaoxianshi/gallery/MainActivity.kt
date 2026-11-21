package io.github.shaoxianshi.gallery

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentSender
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
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.RadioButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.video.VideoFrameDecoder
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.SafLibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.SafPhotoScanner
import io.github.shaoxianshi.gallery.core.data.saf.DesktopEventSync
import io.github.shaoxianshi.gallery.core.data.saf.DesktopIndexSync
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.SafJournal
import io.github.shaoxianshi.gallery.core.data.saf.SafMobileConfig
import io.github.shaoxianshi.gallery.core.data.saf.TrashService
import io.github.shaoxianshi.gallery.core.data.saf.displayTime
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
import io.github.shaoxianshi.gallery.ui.dialogs.EventEditorDialog
import io.github.shaoxianshi.gallery.ui.grid.GridEntry
import io.github.shaoxianshi.gallery.ui.grid.GridFastScroller
import io.github.shaoxianshi.gallery.ui.grid.GridFlightOverlay
import io.github.shaoxianshi.gallery.ui.grid.GridHeaderKind
import io.github.shaoxianshi.gallery.ui.grid.GridHeaderText
import io.github.shaoxianshi.gallery.ui.grid.GridModel
import io.github.shaoxianshi.gallery.ui.grid.GridPinchController
import io.github.shaoxianshi.gallery.ui.grid.rememberGridFlightController
import io.github.shaoxianshi.gallery.core.data.settings.AppSettings
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.ui.components.CachedPhotoImage
import io.github.shaoxianshi.gallery.ui.components.PhotoTile
import io.github.shaoxianshi.gallery.ui.screens.CalendarScreen
import io.github.shaoxianshi.gallery.ui.screens.SearchScreen
import io.github.shaoxianshi.gallery.ui.screens.SettingsScreen
import io.github.shaoxianshi.gallery.ui.theme.GalleryTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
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

private enum class Page {
    Photos,
    Folders,
    Calendar,
    Search,
}

/**
 * 照片页当前层的一份快照。层级栈只存“父层”，当前层仍由现有状态变量表示；
 * 进入分组/日历某天时压栈，返回或清除筛选时恢复父层。
 */
private data class GridScroll(
    val index: Int,
    val offset: Int,
    val groupCards: Boolean,
)

private data class PhotoLevel(
    val pageName: String,
    val folderFilter: String?,
    val dateFilter: LocalDate?,
    val kindFilter: MediaKind,
    val favoriteOnly: Boolean,
    val placeOnly: Boolean,
    val eventFilterName: String?,
    val facetFilterModeName: String?,
    val facetFilterKey: String?,
    val selectedGroupModeName: String?,
    val selectedGroupKey: String?,
    val groupIndex: Int,
    val sortIndex: Int,
    val gridIndex: Int,
    val gridOffset: Int,
    val groupCards: Boolean,
    val returnToCalendarOnBack: Boolean,
    val drawerEntry: DrawerEntry,
)

/** 底部导航项：桌面端能用来“分组”的字段都可以放到这里。 */
private enum class NavItem(
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val key: String,
    val page: Page,
    val group: GroupMode?,
) {
    All(R.string.nav_all, Icons.Default.PhotoLibrary, NavigationConfig.ALL, Page.Photos, GroupMode.None),
    Date(R.string.nav_date, Icons.Default.CalendarToday, NavigationConfig.DATE, Page.Photos, GroupMode.Date),
    Folder(R.string.nav_folder, Icons.Default.Folder, NavigationConfig.FOLDER, Page.Photos, GroupMode.Folder),
    Camera(R.string.nav_camera, Icons.Default.PhotoCamera, NavigationConfig.CAMERA, Page.Photos, GroupMode.Camera),
    Lens(R.string.nav_lens, Icons.Default.CameraAlt, NavigationConfig.LENS, Page.Photos, GroupMode.Lens),
    Format(R.string.nav_format, Icons.Default.Description, NavigationConfig.FORMAT, Page.Photos, GroupMode.Format),
    Place(R.string.nav_place, Icons.Default.Place, NavigationConfig.PLACE, Page.Photos, GroupMode.Place),
    Region(R.string.nav_region, Icons.Default.Public, NavigationConfig.REGION, Page.Photos, GroupMode.Region),
    Event(R.string.nav_event, Icons.Default.Celebration, NavigationConfig.EVENT, Page.Photos, GroupMode.Event),
    Calendar(R.string.tab_calendar, Icons.Default.CalendarMonth, NavigationConfig.CALENDAR, Page.Calendar, null),
    ;

    companion object {
        fun byKey(key: String): NavItem? = entries.firstOrNull { it.key == key }
    }
}

private enum class PhotoSort(@param:StringRes val label: Int) {
    Name(R.string.sort_name),
    Date(R.string.sort_date),
    Size(R.string.sort_size),
    Camera(R.string.sort_camera),
    Lens(R.string.sort_lens),
    Format(R.string.sort_format),
    Place(R.string.sort_place),
    Added(R.string.sort_added),
}

private enum class GroupMode(@param:StringRes val label: Int) {
    None(R.string.group_none),
    Date(R.string.group_date),
    Folder(R.string.group_folder),
    Camera(R.string.group_camera),
    Lens(R.string.group_lens),
    Format(R.string.group_format),
    Place(R.string.group_place),
    Region(R.string.group_region),
    Event(R.string.group_event),
}

private enum class MediaKind { All, Images, Videos }

private enum class DrawerEntry(@param:StringRes val label: Int, val icon: ImageVector) {
    AllMedia(R.string.drawer_all_media, Icons.Default.PhotoLibrary),
    Recent(R.string.drawer_recent, Icons.Default.Schedule),
    Images(R.string.drawer_images, Icons.Default.Image),
    Videos(R.string.drawer_videos, Icons.Default.Movie),
    Search(R.string.drawer_search, Icons.Default.Search),
    Favorites(R.string.drawer_favorites, Icons.Default.Star),
    NewEvent(R.string.drawer_new_event, Icons.Default.AddCircle),
    EditEvents(R.string.drawer_edit_events, Icons.Default.EditCalendar),
}

private enum class GroupLayout { Sections, Groups }

private fun groupKeyOf(photo: ScannedPhoto, mode: GroupMode): String {
    return when (mode) {
        GroupMode.None -> ""
        GroupMode.Date -> photo.localDate().toString()
        GroupMode.Folder -> photo.folder
        GroupMode.Camera -> photo.camera?.takeIf { it.isNotBlank() } ?: "未知相机"
        GroupMode.Lens -> photo.lens?.takeIf { it.isNotBlank() } ?: "未知镜头"
        GroupMode.Format -> photo.name.substringAfterLast('.', "").uppercase()
        GroupMode.Place -> photo.city?.takeIf { it.isNotBlank() } ?: "未知地点"
        GroupMode.Region -> photo.region?.takeIf { it.isNotBlank() }
            ?: photo.country?.takeIf { it.isNotBlank() }
            ?: "未知地区"

        GroupMode.Event -> photo.eventName?.takeIf { it.isNotBlank() } ?: "未分组事件"
    }
}

private fun photoMatchesGroup(photo: ScannedPhoto, mode: GroupMode, key: String): Boolean {
    return mode == GroupMode.None || groupKeyOf(photo, mode) == key
}

private fun isUnknownGroupKey(mode: GroupMode, key: String): Boolean {
    return when (mode) {
        GroupMode.Camera -> key == "未知相机"
        GroupMode.Lens -> key == "未知镜头"
        GroupMode.Place -> key == "未知地点"
        GroupMode.Region -> key == "未知地区"
        GroupMode.Event -> key == "未分组事件"
        GroupMode.Format -> key.isBlank()
        GroupMode.None, GroupMode.Date, GroupMode.Folder -> false
    }
}

private fun parseSortDirections(raw: String): Map<String, Boolean> {
    if (raw.isBlank()) return emptyMap()
    return raw.split(';').mapNotNull { part ->
        val index = part.indexOf('=')
        if (index <= 0) return@mapNotNull null
        val key = part.substring(0, index).trim()
        val value = part.substring(index + 1).trim().toBooleanStrictOrNull()
        if (key.isEmpty() || value == null) null else key to value
    }.toMap()
}

private fun sortedGroups(
    mode: GroupMode,
    groups: List<Pair<String, List<ScannedPhoto>>>,
    descending: Boolean,
    events: List<EventEntity>,
): List<Pair<String, List<ScannedPhoto>>> {
    val eventByTitle = events.associateBy { it.name }
    fun groupOrder(title: String): String? {
        if (isUnknownGroupKey(mode, title)) return null
        return when (mode) {
            GroupMode.Date, GroupMode.Folder, GroupMode.Camera, GroupMode.Lens,
            GroupMode.Format, GroupMode.Place, GroupMode.Region,
            -> if (mode == GroupMode.Date) title else PinyinKey.of(title)

            GroupMode.Event -> {
                val event = eventByTitle[title] ?: return null
                val date = event.startedOn?.takeIf { it.isNotBlank() } ?: return null
                val id = event.desktopId ?: event.id
                "$date#${id.toString().padStart(8, '0')}"
            }

            GroupMode.None -> null
        }
    }

    val valued = groups.mapNotNull { group -> groupOrder(group.first)?.let { it to group } }
    val unvalued = groups.filter { groupOrder(it.first) == null }
        .sortedBy { PinyinKey.of(it.first) }
    val comparator = compareBy<Pair<String, Pair<String, List<ScannedPhoto>>>> { it.first }
        .thenBy { PinyinKey.of(it.second.first) }
    val ordered = valued.sortedWith(if (descending) comparator.reversed() else comparator)
    return ordered.map { it.second } + unvalued
}

private val photoNameComparator: Comparator<ScannedPhoto> =
    compareBy<ScannedPhoto> { it.namePinyin ?: PinyinKey.of(it.name) }
        .thenBy { it.relPath }

private fun sortPhotos(
    photos: List<ScannedPhoto>,
    mode: PhotoSort,
    descending: Boolean,
): List<ScannedPhoto> {
    fun ordered(comparator: Comparator<ScannedPhoto>): List<ScannedPhoto> {
        return photos.sortedWith(if (descending) comparator.reversed() else comparator)
    }

    fun textSort(selector: (ScannedPhoto) -> String?): List<ScannedPhoto> {
        val unknown = photos.filter { selector(it).isNullOrBlank() }
            .sortedWith(photoNameComparator)
        val known = photos.filterNot { selector(it).isNullOrBlank() }
        val comparator = compareBy<ScannedPhoto> { selector(it)!!.lowercase() }
            .then(photoNameComparator)
        return known.sortedWith(if (descending) comparator.reversed() else comparator) + unknown
    }

    return when (mode) {
        PhotoSort.Name -> ordered(photoNameComparator)
        PhotoSort.Date -> ordered(compareBy<ScannedPhoto> { it.displayTime }.then(photoNameComparator))
        PhotoSort.Size -> ordered(compareBy<ScannedPhoto> { it.size }.then(photoNameComparator))
        PhotoSort.Camera -> textSort { it.camera }
        PhotoSort.Lens -> textSort { it.lens }
        PhotoSort.Format -> textSort { it.name.substringAfterLast('.', "").ifBlank { null } }
        PhotoSort.Place -> textSort { it.city }
        PhotoSort.Added -> ordered(
            compareBy<ScannedPhoto> { it.lastModified }.then(photoNameComparator),
        )
    }
}

private data class DeleteRequest(
    val photos: List<ScannedPhoto>,
    val trashIntent: IntentSender?,
)

@Composable
fun GalleryApp() {
    var pageName by rememberSaveable { mutableStateOf(Page.Photos.name) }
    var sortIndex by rememberSaveable { mutableIntStateOf(1) }
    var groupIndex by rememberSaveable { mutableIntStateOf(0) }
    var startupNavApplied by rememberSaveable { mutableStateOf(false) }
    var navConfigLoaded by remember { mutableStateOf(false) }
    var libraryUri by remember { mutableStateOf("") }
    var navConfig by remember { mutableStateOf(NavigationConfig()) }
    var showSettings by remember { mutableStateOf(false) }
    var probe by remember { mutableStateOf<LibraryProbe?>(null) }
    var photos by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var folderCount by remember { mutableIntStateOf(0) }
    var scanning by remember { mutableStateOf(false) }
    var pendingNotificationScan by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var folderFilter by remember { mutableStateOf<String?>(null) }
    var dateFilter by remember { mutableStateOf<LocalDate?>(null) }
    var viewerPhotos by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var deleteRequest by remember { mutableStateOf<DeleteRequest?>(null) }
    var pendingTrash by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var kindFilter by remember { mutableStateOf(MediaKind.All) }
    var placeOnly by remember { mutableStateOf(false) }
    var drawerEntry by remember { mutableStateOf(DrawerEntry.AllMedia) }
    var levelStack by remember { mutableStateOf<List<PhotoLevel>>(emptyList()) }
    val photosGridState = rememberLazyGridState()
    val groupGridState = rememberLazyGridState()
    var pendingScroll by remember { mutableStateOf<GridScroll?>(null) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var pendingPermissionDelete by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var lastScanAt by remember { mutableStateOf(0L) }
    var viewerInitialInfo by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedGroupKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var returnToCalendarOnBack by remember { mutableStateOf(false) }
    var favoriteOnly by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showGridDialog by remember { mutableStateOf(false) }
    var selectedGroupModeName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedGroupKey by rememberSaveable { mutableStateOf<String?>(null) }
    var facetFilterModeName by remember { mutableStateOf<String?>(null) }
    var facetFilterKey by remember { mutableStateOf<String?>(null) }
    var eventFilterName by remember { mutableStateOf<String?>(null) }
    fun currentLevel(): PhotoLevel {
        val mode = GroupMode.entries[groupIndex]
        val cards = mode != GroupMode.None && navConfig.groupLayouts[mode.name] == "groups"
        return PhotoLevel(
            pageName = pageName,
            folderFilter = folderFilter,
            dateFilter = dateFilter,
            kindFilter = kindFilter,
            favoriteOnly = favoriteOnly,
            placeOnly = placeOnly,
            eventFilterName = eventFilterName,
            facetFilterModeName = facetFilterModeName,
            facetFilterKey = facetFilterKey,
            selectedGroupModeName = selectedGroupModeName,
            selectedGroupKey = selectedGroupKey,
            groupIndex = groupIndex,
            sortIndex = sortIndex,
            gridIndex = if (cards) {
                groupGridState.firstVisibleItemIndex
            } else {
                photosGridState.firstVisibleItemIndex
            },
            gridOffset = if (cards) {
                groupGridState.firstVisibleItemScrollOffset
            } else {
                photosGridState.firstVisibleItemScrollOffset
            },
            groupCards = cards,
            returnToCalendarOnBack = returnToCalendarOnBack,
            drawerEntry = drawerEntry,
        )
    }

    fun pushLevel() {
        levelStack = levelStack + currentLevel()
    }

    fun restoreLevel(level: PhotoLevel) {
        pageName = level.pageName
        folderFilter = level.folderFilter
        dateFilter = level.dateFilter
        kindFilter = level.kindFilter
        favoriteOnly = level.favoriteOnly
        placeOnly = level.placeOnly
        eventFilterName = level.eventFilterName
        facetFilterModeName = level.facetFilterModeName
        facetFilterKey = level.facetFilterKey
        selectedGroupModeName = level.selectedGroupModeName
        selectedGroupKey = level.selectedGroupKey
        groupIndex = level.groupIndex
        sortIndex = level.sortIndex
        pendingScroll = GridScroll(level.gridIndex, level.gridOffset, level.groupCards)
        returnToCalendarOnBack = level.returnToCalendarOnBack
        drawerEntry = level.drawerEntry
    }

    fun popLevel(): Boolean {
        val parent = levelStack.lastOrNull() ?: return false
        levelStack = levelStack.dropLast(1)
        restoreLevel(parent)
        selectedPaths = emptySet()
        selectedGroupKeys = emptySet()
        return true
    }

    fun groupLayoutFor(mode: GroupMode): GroupLayout {
        return if (navConfig.groupLayouts[mode.name] == "groups") {
            GroupLayout.Groups
        } else {
            GroupLayout.Sections
        }
    }

    fun setGroupLayoutFor(mode: GroupMode, layout: GroupLayout) {
        val value = if (layout == GroupLayout.Groups) "groups" else "sections"
        navConfig = navConfig.copy(
            groupLayouts = navConfig.groupLayouts + (mode.name to value),
        ).normalized()
    }

    fun sortDescendingFor(mode: GroupMode): Boolean {
        return navConfig.sortDirections[mode.name] ?: true
    }

    fun setSortDescendingFor(mode: GroupMode, descending: Boolean) {
        navConfig = navConfig.copy(
            sortDirections = navConfig.sortDirections + (mode.name to descending),
        ).normalized()
    }
    var events by remember { mutableStateOf<List<EventEntity>>(emptyList()) }
    var desktopEventStatus by remember { mutableStateOf<DesktopEventSync.Status?>(null) }
    var desktopIndexStatus by remember { mutableStateOf<DesktopIndexSync.Status?>(null) }
    var showNewEvent by remember { mutableStateOf(false) }
    var showEditEvents by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<EventEntity?>(null) }
    var assignEventRequest by remember { mutableStateOf<List<ScannedPhoto>?>(null) }
    var pendingEventGroup by remember { mutableStateOf<Pair<GroupMode, String>?>(null) }
    var pendingEventGroups by remember {
        mutableStateOf<List<Pair<GroupMode, String>>>(emptyList())
    }
    var eventNamePrefill by remember { mutableStateOf("") }
    val page = Page.valueOf(pageName)

    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val photoDao = remember(context) { GalleryDatabase.get(context).photoDao() }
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
            photos = emptyList()
            lastScanAt = 0L
            scope.launch {
                photoDao.clear()
                AppSettings.saveLibraryUri(context, uri.toString())
                AppSettings.saveLastScan(context, 0L)
            }
        }
    }

    LaunchedEffect(Unit) {
        libraryUri = AppSettings.loadLibraryUri(context)
        val loadedNav = AppSettings.loadNavigation(context)
        navConfig = loadedNav
        navConfigLoaded = true
        // 首次进入按底栏第一项落位，不要再停在“全部”这种可能不在底栏的模式上。
        if (!startupNavApplied) {
            val first = loadedNav.tabs.firstNotNullOfOrNull(NavItem::byKey) ?: NavItem.All
            pageName = first.page.name
            first.group?.let { groupIndex = it.ordinal }
            startupNavApplied = true
        }
        lastScanAt = AppSettings.loadLastScan(context)
        val (loaded, loadedEvents) = withContext(Dispatchers.IO) {
            photoDao.all().map { it.toScannedPhoto() } to photoDao.events()
        }
        photos = loaded
        events = loadedEvents
        folderCount = loaded.map { it.folder }.filter { it.isNotBlank() }.distinct().size
        if (libraryUri.isNotBlank()) {
            val status = withContext(Dispatchers.IO) {
                DesktopEventSync.import(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                )
            }
            desktopEventStatus = status
            if (status.ok) {
                events = withContext(Dispatchers.IO) { photoDao.events() }
            }
            desktopIndexStatus = withContext(Dispatchers.IO) {
                DesktopIndexSync.import(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                )
            }
            val stored = withContext(Dispatchers.IO) {
                photoDao.all().associateBy { it.uri }
            }
            photos = photos.map { it.withStored(stored[it.uri.toString()]) }
        }
    }

    LaunchedEffect(libraryUri) {
        scanError = null
        folderFilter = null
        dateFilter = null
        if (libraryUri.isBlank()) {
            probe = null
            return@LaunchedEffect
        }
        probe = withContext(Dispatchers.IO) {
            SafLibraryProbe.probe(context, Uri.parse(libraryUri))
        }
    }

    val navItems = remember(navConfig.tabs) {
        navConfig.tabs.mapNotNull(NavItem::byKey)
            .ifEmpty { listOf(NavItem.All) }
    }
    val selectedNavKey = when {
        page == Page.Calendar -> NavigationConfig.CALENDAR
        page == Page.Photos && levelStack.any { it.pageName == Page.Calendar.name } ->
            NavigationConfig.CALENDAR
        page == Page.Photos -> NavItem.entries.firstOrNull {
            it.group == GroupMode.entries[groupIndex] && it.key in navConfig.tabs
        }?.key

        else -> null
    }
    // 返回键按层级栈走：照片多选 → 分组多选 → 分组内部 → 其他页面。
    BackHandler(
        enabled = selectedPaths.isNotEmpty() ||
            selectedGroupKeys.isNotEmpty() ||
            levelStack.isNotEmpty() ||
            selectedGroupKey != null ||
            returnToCalendarOnBack ||
            page != Page.Photos,
    ) {
        when {
            selectedPaths.isNotEmpty() -> selectedPaths = emptySet()
            selectedGroupKeys.isNotEmpty() -> selectedGroupKeys = emptySet()
            levelStack.isNotEmpty() -> popLevel()
            selectedGroupKey != null -> {
                selectedGroupModeName = null
                selectedGroupKey = null
                folderFilter = null
                dateFilter = null
                eventFilterName = null
                facetFilterModeName = null
                facetFilterKey = null
                placeOnly = false
                kindFilter = MediaKind.All
            }

            returnToCalendarOnBack -> {
                folderFilter = null
                dateFilter = null
                eventFilterName = null
                facetFilterModeName = null
                facetFilterKey = null
                placeOnly = false
                kindFilter = MediaKind.All
                returnToCalendarOnBack = false
                pageName = Page.Calendar.name
            }

            else -> pageName = Page.Photos.name
        }
    }

    val startScanInternal: () -> Unit = {
        if (libraryUri.isNotBlank() && !scanning) {
            scope.launch {
                ScanService.start(context)
                android.util.Log.d("Gallery", "scan start: $libraryUri")
                try {
                    scanning = true
                    scanError = null
                    val structural = withContext(Dispatchers.IO) {
                        SafPhotoScanner.scan(
                            context = context,
                            treeUri = Uri.parse(libraryUri),
                            withMetadata = false,
                        )
                    }
                    if (!structural.ok) {
                        scanError = structural.error
                        scanning = false
                        return@launch
                    }
                    val previous = withContext(Dispatchers.IO) {
                        photoDao.all().associateBy { it.uri }
                    }
                    val mergedStructural = structural.photos.map { photo ->
                        photo.withStored(previous[photo.uri.toString()])
                    }
                    photos = mergedStructural
                    folderCount = structural.folderCount
                    scanning = false
                    android.util.Log.d(
                        "Gallery",
                        "scan structure: ${structural.photos.size} items, ${structural.folderCount} folders",
                    )
                    lastScanAt = System.currentTimeMillis()
                    AppSettings.saveLastScan(context, lastScanAt)
                    withContext(Dispatchers.IO) {
                        photoDao.syncAll(mergedStructural.map { it.toEntity() })
                    }
                    val eventStatus = withContext(Dispatchers.IO) {
                        DesktopEventSync.import(
                            context = context,
                            treeUri = Uri.parse(libraryUri),
                            dao = photoDao,
                        )
                    }
                    desktopEventStatus = eventStatus
                    events = withContext(Dispatchers.IO) { photoDao.events() }
                    desktopIndexStatus = withContext(Dispatchers.IO) {
                        DesktopIndexSync.import(
                            context = context,
                            treeUri = Uri.parse(libraryUri),
                            dao = photoDao,
                        )
                    }
                    val desktopStored = withContext(Dispatchers.IO) {
                        photoDao.all().associateBy { it.uri }
                    }
                    photos = photos.map {
                        it.withStored(desktopStored[it.uri.toString()])
                    }

                    // 第二阶段：网格已经可用，再分批补 EXIF / GPS / 视频时长。
                    // 补全结果先累积，最后一次性发布，避免每补一批就重新排序、顺序连跳多次。
                    val enrichedByPath = HashMap<String, ScannedPhoto>()
                    for (batch in structural.photos.chunked(16)) {
                        val currentByPath = photos.associateBy { it.relPath }
                        val enriched = withContext(Dispatchers.IO) {
                            batch.map { base ->
                                SafPhotoScanner.enrich(context, base)
                                    .withFallback(currentByPath[base.relPath])
                            }
                        }
                        enriched.forEach { enrichedByPath[it.relPath] = it }
                        val currentPaths = currentByPath.keys
                        withContext(Dispatchers.IO) {
                            photoDao.upsertEnriched(
                                enriched
                                    .filter { it.relPath in currentPaths }
                                    .map { it.toEntity() },
                            )
                        }
                        android.util.Log.d("Gallery", "enriched ${enriched.size} items")
                    }
                    photos = photos.map { photo ->
                        enrichedByPath[photo.relPath]?.withFallback(photo) ?: photo
                    }
                    // 补全阶段会用手里的结构数据覆盖列表，最后再合一次本地状态。
                    val finalState = withContext(Dispatchers.IO) {
                        photoDao.all().associateBy { it.uri }
                    }
                    photos = photos.map { photo ->
                        photo.withStored(finalState[photo.uri.toString()])
                    }
                } finally {
                    ScanService.stop(context)
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        pendingNotificationScan = false
        startScanInternal()
    }

    val startScan: () -> Unit = {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissions += Manifest.permission.POST_NOTIFICATIONS
            }
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_IMAGES,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissions += Manifest.permission.READ_MEDIA_IMAGES
            }
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VIDEO,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissions += Manifest.permission.READ_MEDIA_VIDEO
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_MEDIA_LOCATION,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissions += Manifest.permission.ACCESS_MEDIA_LOCATION
            }
        } else {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissions += Manifest.permission.READ_EXTERNAL_STORAGE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_MEDIA_LOCATION,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissions += Manifest.permission.ACCESS_MEDIA_LOCATION
            }
        }
        if (permissions.isEmpty()) {
            startScanInternal()
        } else {
            pendingNotificationScan = true
            notificationPermissionLauncher.launch(permissions.toTypedArray())
        }
    }

    val ftsSearch: suspend (String) -> List<ScannedPhoto> = { raw ->
        withContext(Dispatchers.IO) {
            val terms = raw.trim().split(Regex("\\s+"))
                .filter { it.isNotBlank() && !it.startsWith("#") }
            val query = terms.joinToString(" ") { term ->
                term.replace(Regex("[^\\p{L}\\p{N}]+"), "").ifBlank { "" } + "*"
            }.trim()
            if (query.isBlank()) {
                emptyList()
            } else {
                photoDao.searchFts(query).map { it.toScannedPhoto() }
            }
        }
    }

    val editLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        startScan()
    }

    LaunchedEffect(libraryUri, probe?.ok) {
        val stale = System.currentTimeMillis() - lastScanAt > 5 * 60_000L
        if (libraryUri.isNotBlank() && probe?.ok == true && (photos.isEmpty() || stale) && !scanning) {
            startScan()
        }
    }

    LaunchedEffect(libraryUri, probe?.ok) {
        if (probe?.ok != true) return@LaunchedEffect
        val mobile = withContext(Dispatchers.IO) {
            SafMobileConfig.read(context, Uri.parse(libraryUri))
        } ?: return@LaunchedEffect
        mobile.columns?.let {
            navConfig = navConfig.copy(gridColumns = it.coerceIn(2, 6)).normalized()
        }
        mobile.sortFacet?.let { facet ->
            sortIndex = when (facet) {
                "name" -> 0
                "captured" -> 1
                "size" -> 2
                "camera" -> 3
                "lens" -> 4
                "format" -> 5
                "place" -> 6
                "added" -> 7
                else -> sortIndex
            }
        }
        mobile.groupColumns?.let {
            navConfig = navConfig.copy(groupColumns = it.coerceIn(2, 4)).normalized()
        }
        mobile.sortDirections?.let { raw ->
            val parsed = parseSortDirections(raw)
            if (parsed.isNotEmpty()) {
                navConfig = navConfig.copy(sortDirections = parsed).normalized()
            }
        }
        mobile.groupFacet?.let { facet ->
            groupIndex = when (facet) {
                "" -> 0
                "date" -> 1
                "folder" -> 2
                "camera" -> 3
                "lens" -> 4
                "format" -> 5
                "place" -> 6
                "region" -> 7
                "event" -> 8
                else -> groupIndex
            }
        }
    }

    // 配置变化先落到内存，再合并写盘；避免拖动排序时多个并发写把旧顺序最后写回去。
    LaunchedEffect(navConfig, navConfigLoaded) {
        if (!navConfigLoaded) return@LaunchedEffect
        delay(250)
        AppSettings.saveNavigation(context, navConfig)
    }

    LaunchedEffect(
        libraryUri,
        navConfig.gridColumns,
        navConfig.groupColumns,
        navConfig.searchAllLibrary,
        navConfig.groupLayouts,
        navConfig.sortDirections,
        sortIndex,
        groupIndex,
        probe?.ok,
    ) {
        if (libraryUri.isNotBlank() && probe?.ok == true) {
            delay(500)
            withContext(Dispatchers.IO) {
                SafMobileConfig.write(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    columns = navConfig.gridColumns,
                    groupColumns = navConfig.groupColumns,
                    sortDescending = sortDescendingFor(GroupMode.entries[groupIndex]),
                    sortDirections = navConfig.sortDirections.entries.joinToString(";") {
                        (mode, descending) -> "$mode=$descending"
                    },
                    sortFacet = when (PhotoSort.entries[sortIndex]) {
                        PhotoSort.Name -> "name"
                        PhotoSort.Date -> "captured"
                        PhotoSort.Size -> "size"
                        PhotoSort.Camera -> "camera"
                        PhotoSort.Lens -> "lens"
                        PhotoSort.Format -> "format"
                        PhotoSort.Place -> "place"
                        PhotoSort.Added -> "added"
                    },
                    groupFacet = when (GroupMode.entries[groupIndex]) {
                        GroupMode.None -> ""
                        GroupMode.Date -> "date"
                        GroupMode.Folder -> "folder"
                        GroupMode.Camera -> "camera"
                        GroupMode.Lens -> "lens"
                        GroupMode.Format -> "format"
                        GroupMode.Place -> "place"
                        GroupMode.Region -> "region"
                        GroupMode.Event -> "event"
                    },
                    searchScope = if (navConfig.searchAllLibrary) "library" else "level",
                    groupLayout = if (
                        groupLayoutFor(GroupMode.entries[groupIndex]) == GroupLayout.Groups
                    ) {
                        "groups"
                    } else {
                        "sections"
                    },
                    groupLayouts = navConfig.groupLayouts.entries.joinToString(";") {
                        (mode, layout) -> "$mode=$layout"
                    },
                )
            }
        }
    }

    fun prepareDelete(items: List<ScannedPhoto>) {
        if (items.isEmpty()) return
        scope.launch {
            val sender = withContext(Dispatchers.IO) {
                TrashService.prepareTrash(context, items)
            }
            deleteRequest = DeleteRequest(items, sender)
        }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val items = pendingPermissionDelete
        pendingPermissionDelete = emptyList()
        prepareDelete(items)
    }

    fun requestDelete(items: List<ScannedPhoto>) {
        if (items.isEmpty()) return
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        val granted = permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (granted) {
            prepareDelete(items)
        } else {
            pendingPermissionDelete = items
            mediaPermissionLauncher.launch(permissions)
        }
    }

    fun permanentDelete(items: List<ScannedPhoto>) {
        scope.launch {
            val succeeded = withContext(Dispatchers.IO) {
                items.filter { photo ->
                    runCatching {
                        DocumentsContract.deleteDocument(context.contentResolver, photo.uri)
                    }.getOrDefault(false)
                }
            }
            val paths = succeeded.map { it.relPath }.toSet()
            withContext(Dispatchers.IO) {
                photoDao.deleteWithFts(succeeded.map { it.uri.toString() })
                succeeded.forEach { photo ->
                    SafJournal.appendDelete(
                        context,
                        Uri.parse(libraryUri),
                        photo.relPath,
                        photo.size,
                        "permanent",
                    )
                }
            }
            photos = photos.filterNot { it.relPath in paths }
            viewerPhotos = viewerPhotos.filterNot { it.relPath in paths }
            if (succeeded.isNotEmpty()) viewerIndex = null
            if (succeeded.size < items.size) {
                Toast.makeText(
                    context,
                    resources.getString(
                        R.string.delete_some_failed,
                        succeeded.size,
                        items.size,
                    ),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    fun finishTrash(items: List<ScannedPhoto>) {
        if (items.isEmpty()) return
        scope.launch {
            val paths = items.map { it.relPath }.toSet()
            withContext(Dispatchers.IO) {
                photoDao.deleteWithFts(items.map { it.uri.toString() })
                items.forEach { photo ->
                    SafJournal.appendDelete(
                        context,
                        Uri.parse(libraryUri),
                        photo.relPath,
                        photo.size,
                        "system_trash",
                    )
                }
            }
            photos = photos.filterNot { it.relPath in paths }
            viewerPhotos = viewerPhotos.filterNot { it.relPath in paths }
            viewerIndex = null
        }
    }

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val items = pendingTrash
        pendingTrash = emptyList()
        if (result.resultCode == Activity.RESULT_OK) {
            finishTrash(items)
        } else if (items.isNotEmpty()) {
            Toast.makeText(
                context,
                resources.getString(R.string.delete_trash_cancelled),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val editPhoto: (ScannedPhoto) -> Unit = { photo ->
        val intent = Intent(Intent.ACTION_EDIT).apply {
            setDataAndType(photo.uri, photo.mimeType.ifBlank { "image/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        try {
            editLauncher.launch(intent)
        } catch (error: Exception) {
            Toast.makeText(
                context,
                resources.getString(R.string.edit_unavailable),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    val shareMany: (List<ScannedPhoto>) -> Unit = { items ->
        sharePhotos(context, items)
    }

    fun toast(resId: Int) {
        Toast.makeText(context, resources.getString(resId), Toast.LENGTH_SHORT).show()
    }

    val toggleFavorite: (ScannedPhoto) -> Unit = { photo ->
        val next = !photo.favorite
        photos = photos.map {
            if (it.relPath == photo.relPath) it.copy(favorite = next) else it
        }
        viewerPhotos = viewerPhotos.map {
            if (it.relPath == photo.relPath) it.copy(favorite = next) else it
        }
        scope.launch {
            withContext(Dispatchers.IO) {
                photoDao.setFavorite(photo.uri.toString(), next)
            }
        }
    }

    val renamePhoto: (ScannedPhoto, String) -> Unit = { photo, raw ->
        val trimmed = raw.trim()
        val extension = photo.name.substringAfterLast('.', "")
        val newName = when {
            trimmed.isBlank() || '/' in trimmed || '\\' in trimmed -> null
            '.' in trimmed -> trimmed
            extension.isNotBlank() -> "$trimmed.$extension"
            else -> trimmed
        }
        when {
            newName == null -> toast(R.string.rename_failed)
            newName == photo.name -> Unit
            else -> scope.launch {
                val renamed = withContext(Dispatchers.IO) {
                    runCatching {
                        DocumentsContract.renameDocument(
                            context.contentResolver,
                            photo.uri,
                            newName,
                        )
                    }.onFailure {
                        android.util.Log.w("Gallery", "rename failed: $newName", it)
                    }.getOrNull()
                }
                if (renamed == null) {
                    toast(R.string.rename_failed)
                    return@launch
                }
                val folder = photo.relPath.substringBeforeLast('/', "")
                val newRelPath = if (folder.isEmpty()) newName else "$folder/$newName"
                val updated = photo.copy(
                    uri = renamed,
                    name = newName,
                    relPath = newRelPath,
                    namePinyin = PinyinKey.of(newName),
                )
                withContext(Dispatchers.IO) {
                    photoDao.deleteWithFts(listOf(photo.uri.toString()))
                    photoDao.upsertEnriched(listOf(updated.toEntity()))
                }
                photos = photos.map {
                    if (it.relPath == photo.relPath) updated else it
                }
                viewerPhotos = viewerPhotos.map {
                    if (it.relPath == photo.relPath) updated else it
                }
                toast(R.string.rename_done)
            }
        }
    }

    fun albumParent(folder: String): Uri? {
        return runCatching {
            val tree = Uri.parse(libraryUri)
            val rootId = DocumentsContract.getTreeDocumentId(tree)
            val targetId = if (folder.isBlank()) rootId else "$rootId/$folder"
            DocumentsContract.buildDocumentUriUsingTree(tree, targetId)
        }.getOrNull()
    }

    val copyToAlbum: (ScannedPhoto, String) -> Unit = { photo, folder ->
        val parent = albumParent(folder)
        if (parent == null) {
            toast(R.string.copy_failed)
        } else {
            scope.launch {
                val copied = withContext(Dispatchers.IO) {
                    runCatching {
                        val resolver = context.contentResolver
                        val created = DocumentsContract.createDocument(
                            resolver,
                            parent,
                            photo.mimeType.ifBlank { "application/octet-stream" },
                            photo.name,
                        ) ?: return@runCatching false
                        resolver.openInputStream(photo.uri)?.use { input ->
                            resolver.openOutputStream(created)?.use { output ->
                                input.copyTo(output)
                            }
                        } ?: return@runCatching false
                        true
                    }.onFailure {
                        android.util.Log.w("Gallery", "copy failed", it)
                    }.getOrDefault(false)
                }
                if (copied) {
                    toast(R.string.copy_done)
                    startScan()
                } else {
                    toast(R.string.copy_failed)
                }
            }
        }
    }

    val moveToAlbum: (ScannedPhoto, String) -> Unit = { photo, folder ->
        val parent = albumParent(folder)
        val tree = Uri.parse(libraryUri)
        val sourceParent = runCatching {
            val sourceId = DocumentsContract.getDocumentId(photo.uri)
            val sourceParentId = sourceId.substringBeforeLast('/', "")
            if (sourceParentId.isBlank()) {
                null
            } else {
                DocumentsContract.buildDocumentUriUsingTree(tree, sourceParentId)
            }
        }.getOrNull()
        if (parent == null || sourceParent == null) {
            toast(R.string.move_failed)
        } else {
            scope.launch {
                val moved = withContext(Dispatchers.IO) {
                    runCatching {
                        DocumentsContract.moveDocument(
                            context.contentResolver,
                            photo.uri,
                            sourceParent,
                            parent,
                        )
                    }.getOrNull()
                }
                if (moved != null) {
                    // 移动后 URI 变了，先把收藏等本地状态搬到新行，再重扫。
                    val newRelPath = if (folder.isBlank()) {
                        photo.name
                    } else {
                        "$folder/${photo.name}"
                    }
                    val updated = photo.copy(
                        uri = moved,
                        folder = folder,
                        relPath = newRelPath,
                    )
                    withContext(Dispatchers.IO) {
                        photoDao.deleteWithFts(listOf(photo.uri.toString()))
                        photoDao.upsertEnriched(listOf(updated.toEntity()))
                    }
                    toast(R.string.move_done)
                    viewerIndex = null
                    startScan()
                } else {
                    toast(R.string.move_failed)
                }
            }
        }
    }

    fun moveManyToAlbum(items: List<ScannedPhoto>, folder: String) {
        val parent = albumParent(folder)
        if (parent == null) {
            toast(R.string.move_failed)
            return
        }
        val tree = Uri.parse(libraryUri)
        scope.launch {
            val moved = withContext(Dispatchers.IO) {
                items.mapNotNull { photo ->
                    runCatching {
                        val sourceId = DocumentsContract.getDocumentId(photo.uri)
                        val sourceParentId = sourceId.substringBeforeLast('/', "")
                        if (sourceParentId.isBlank()) return@runCatching null
                        val sourceParent = DocumentsContract.buildDocumentUriUsingTree(
                            tree,
                            sourceParentId,
                        )
                        val newUri = DocumentsContract.moveDocument(
                            context.contentResolver,
                            photo.uri,
                            sourceParent,
                            parent,
                        )
                        if (newUri != null) photo to newUri else null
                    }.onFailure {
                        android.util.Log.w("Gallery", "batch move failed", it)
                    }.getOrNull()
                }
            }
            moved.forEach { (photo, uri) ->
                val newRelPath = if (folder.isBlank()) photo.name else "$folder/${photo.name}"
                val updated = photo.copy(
                    uri = uri,
                    folder = folder,
                    relPath = newRelPath,
                )
                withContext(Dispatchers.IO) {
                    photoDao.deleteWithFts(listOf(photo.uri.toString()))
                    photoDao.upsertEnriched(listOf(updated.toEntity()))
                }
            }
            if (moved.isNotEmpty()) {
                toast(R.string.move_done)
                startScan()
            } else {
                toast(R.string.move_failed)
            }
        }
    }

    val albumOptions = remember(photos) {
        photos.map { it.folder }.distinct().sorted()
    }

    fun refreshEvents() {
        scope.launch {
            events = withContext(Dispatchers.IO) { photoDao.events() }
        }
    }

    fun currentEventTargets(): List<ScannedPhoto> = when {
        assignEventRequest != null -> assignEventRequest.orEmpty()
        pendingEventGroups.isNotEmpty() -> pendingEventGroups.flatMap { (mode, key) ->
            photos.filter { photoMatchesGroup(it, mode, key) }
        }

        pendingEventGroup != null -> {
            val (mode, key) = pendingEventGroup!!
            photos.filter { photoMatchesGroup(it, mode, key) }
        }

        else -> emptyList()
    }

    suspend fun refreshAfterDesktopEventSync() {
        events = withContext(Dispatchers.IO) { photoDao.events() }
        val stored = withContext(Dispatchers.IO) {
            photoDao.all().associateBy { it.uri }
        }
        photos = photos.map { it.withStored(stored[it.uri.toString()]) }
        viewerPhotos = viewerPhotos.map { it.withStored(stored[it.uri.toString()]) }
    }

    fun eventWriteFailed(status: DesktopEventSync.Status) {
        desktopEventStatus = status
        android.util.Log.w("Gallery", "desktop event write failed: ${status.error}")
        toast(R.string.event_sync_failed)
    }

    fun createEvent(draft: EventDraft, targets: List<ScannedPhoto>) {
        val name = draft.title.trim()
        if (name.isBlank()) return
        scope.launch {
            val status = withContext(Dispatchers.IO) {
                DesktopEventSync.create(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                    draft = draft,
                    targets = targets.map { it.relPath },
                )
            }
            desktopEventStatus = status
            if (status.ok) {
                refreshAfterDesktopEventSync()
                assignEventRequest = null
                pendingEventGroup = null
                pendingEventGroups = emptyList()
                toast(R.string.event_saved)
            } else {
                eventWriteFailed(status)
            }
        }
    }

    fun updateEvent(event: EventEntity, draft: EventDraft) {
        val name = draft.title.trim()
        if (name.isBlank()) return
        scope.launch {
            val status = withContext(Dispatchers.IO) {
                DesktopEventSync.update(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                    event = event,
                    draft = draft,
                )
            }
            desktopEventStatus = status
            if (status.ok) {
                refreshAfterDesktopEventSync()
                toast(R.string.event_saved)
            } else {
                eventWriteFailed(status)
            }
        }
    }

    fun deleteEvent(event: EventEntity) {
        scope.launch {
            val status = withContext(Dispatchers.IO) {
                DesktopEventSync.delete(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                    event = event,
                )
            }
            desktopEventStatus = status
            if (status.ok) {
                refreshAfterDesktopEventSync()
                toast(R.string.event_deleted)
            } else {
                eventWriteFailed(status)
            }
        }
    }

    fun assignPhotosToEvent(targets: List<ScannedPhoto>, event: EventEntity) {
        if (targets.isEmpty()) return
        scope.launch {
            val status = withContext(Dispatchers.IO) {
                DesktopEventSync.assign(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                    event = event,
                    targets = targets.map { it.relPath },
                )
            }
            desktopEventStatus = status
            if (status.ok) {
                refreshAfterDesktopEventSync()
                assignEventRequest = null
                toast(R.string.event_saved)
            } else {
                eventWriteFailed(status)
            }
        }
    }

    fun setEventCover(event: EventEntity, uri: String) {
        val relPath = photos.firstOrNull { it.uri.toString() == uri }?.relPath
        if (relPath == null) {
            toast(R.string.event_sync_failed)
            return
        }
        scope.launch {
            val status = withContext(Dispatchers.IO) {
                DesktopEventSync.setCover(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                    event = event,
                    relPath = relPath,
                )
            }
            desktopEventStatus = status
            if (status.ok) {
                refreshAfterDesktopEventSync()
                toast(R.string.event_cover_done)
            } else {
                eventWriteFailed(status)
            }
        }
    }

    fun clearGroupFilter() {
        selectedGroupModeName = null
        selectedGroupKey = null
        selectedGroupKeys = emptySet()
        folderFilter = null
        dateFilter = null
        eventFilterName = null
        facetFilterModeName = null
        facetFilterKey = null
        placeOnly = false
        kindFilter = MediaKind.All
        returnToCalendarOnBack = false
    }

    fun selectNavItem(item: NavItem) {
        levelStack = emptyList()
        when (item.page) {
            Page.Calendar -> {
                returnToCalendarOnBack = false
                pageName = Page.Calendar.name
            }

            Page.Photos -> {
                pageName = Page.Photos.name
                selectedPaths = emptySet()
                favoriteOnly = false
                clearGroupFilter()
                item.group?.let { groupIndex = it.ordinal }
                kindFilter = MediaKind.All
                placeOnly = false
                folderFilter = null
                dateFilter = null
            }

            else -> Unit
        }
    }

    // 设置里把当前模式从底栏移除后，自动落到第一项，避免页面不属于任何 tab。
    LaunchedEffect(navItems, page, groupIndex, navConfigLoaded) {
        // 只修“当前模式已从底栏移除”的普通照片页。日历某天会故意用 None 分组 + 日期筛选，
        // 它不是底栏模式；这里若回落就会 clearGroupFilter，把日期筛选清掉并跳回相册。
        val temporaryLevel = selectedGroupKey != null ||
            dateFilter != null ||
            returnToCalendarOnBack
        if (navConfigLoaded && page == Page.Photos && navItems.isNotEmpty() && !temporaryLevel) {
            val current = GroupMode.entries[groupIndex]
            if (navItems.none { it.group == current }) {
                selectNavItem(navItems.first())
            }
        }
    }

    fun clearFiltersOrPop() {
        if (!popLevel()) clearGroupFilter()
    }

    fun openCalendarDay(day: LocalDate) {
        clearGroupFilter()
        pushLevel()
        favoriteOnly = false
        selectedPaths = emptySet()
        sortIndex = PhotoSort.Date.ordinal
        groupIndex = GroupMode.None.ordinal
        drawerEntry = DrawerEntry.AllMedia
        dateFilter = day
        returnToCalendarOnBack = true
        pageName = Page.Photos.name
    }

    fun openGroup(mode: GroupMode, key: String) {
        if (selectedGroupModeName == mode.name && selectedGroupKey == key) return
        pushLevel()
        selectedGroupModeName = mode.name
        selectedGroupKey = key
        selectedGroupKeys = emptySet()
        folderFilter = null
        dateFilter = null
        eventFilterName = null
        facetFilterModeName = null
        facetFilterKey = null
        placeOnly = false
        kindFilter = MediaKind.All
        when (mode) {
            GroupMode.Folder -> folderFilter = key
            GroupMode.Date -> dateFilter = runCatching { LocalDate.parse(key) }.getOrNull()
            GroupMode.Event -> eventFilterName = key
            GroupMode.None -> Unit
            else -> {
                facetFilterModeName = mode.name
                facetFilterKey = key
            }
        }
    }

    fun toggleGroupLayout() {
        val mode = GroupMode.entries[groupIndex]
        clearGroupFilter()
        if (mode == GroupMode.None) {
            groupIndex = GroupMode.Folder.ordinal
            setGroupLayoutFor(GroupMode.Folder, GroupLayout.Groups)
            return
        }
        val next = if (groupLayoutFor(mode) == GroupLayout.Sections) {
            GroupLayout.Groups
        } else {
            GroupLayout.Sections
        }
        setGroupLayoutFor(mode, next)
    }

    fun eventNameForGroup(mode: GroupMode, key: String): String {
        return if (mode == GroupMode.Event) {
            key
        } else {
            key.ifBlank { resources.getString(R.string.folders_root) }
        }
    }

    fun editEventForGroup(mode: GroupMode, key: String) {
        val name = eventNameForGroup(mode, key)
        val existing = events.firstOrNull { it.name == name }
        if (existing != null) {
            editingEvent = existing
        } else {
            pendingEventGroup = mode to key
            eventNamePrefill = name
            showNewEvent = true
        }
    }

    fun editEventForGroups(mode: GroupMode, keys: Set<String>) {
        if (keys.isEmpty()) return
        if (keys.size == 1) {
            editEventForGroup(mode, keys.first())
        } else {
            pendingEventGroup = null
            pendingEventGroups = keys.map { mode to it }
            eventNamePrefill = ""
            showNewEvent = true
        }
    }

    fun setCoverForGroup(mode: GroupMode, key: String) {
        val name = eventNameForGroup(mode, key)
        val event = events.firstOrNull { it.name == name }
        if (event == null) {
            toast(R.string.event_cover_need_event)
            return
        }
        val cover = photos.firstOrNull { photoMatchesGroup(it, mode, key) } ?: return
        setEventCover(event, cover.uri.toString())
    }

    fun clearLibrary() {
        libraryUri = ""
        probe = null
        photos = emptyList()
        folderCount = 0
        folderFilter = null
        dateFilter = null
        favoriteOnly = false
        lastScanAt = 0L
        scope.launch {
            photoDao.clear()
            AppSettings.saveLibraryUri(context, "")
            AppSettings.saveLastScan(context, 0L)
        }
    }

    val pageStateHolder = rememberSaveableStateHolder()

    fun openDrawer() {
        scope.launch { drawerState.open() }
    }

    fun closeDrawer() {
        scope.launch { drawerState.close() }
    }

    val drawerContent: @Composable () -> Unit = {
            GalleryDrawer(

                selected = drawerEntry,
                libraryName = probe?.displayName.orEmpty(),
                photoCount = photos.size,
                imageCount = photos.count { !it.isVideo },
                videoCount = photos.count { it.isVideo },
                albumCount = folderCount,
                eventCount = events.size,
                favoriteCount = photos.count { it.favorite },
                groupLayout = groupLayoutFor(GroupMode.entries[groupIndex]),
                onToggleGroupLayout = {
                    closeDrawer()
                    toggleGroupLayout()
                },
                onSort = {
                    closeDrawer()
                    showSortDialog = true
                },
                onGridColumns = {
                    closeDrawer()
                    showGridDialog = true
                },
                onClearFilters = {
                    closeDrawer()
                    favoriteOnly = false
                    clearFiltersOrPop()
                },
                onRescan = {
                    closeDrawer()
                    startScan()
                },
                onPick = {
                    closeDrawer()
                    picker.launch(null)
                },
                onClearLibrary = {
                    closeDrawer()
                    clearLibrary()
                },
                onSettings = {
                    closeDrawer()
                    showSettings = true
                },
                onSelect = { entry ->
                    levelStack = emptyList()
                    drawerEntry = entry
                    selectedPaths = emptySet()
                    returnToCalendarOnBack = false
                    favoriteOnly = false
                    clearGroupFilter()
                    kindFilter = MediaKind.All
                    placeOnly = false
                    when (entry) {
                        DrawerEntry.AllMedia -> {
                            pageName = Page.Photos.name
                            folderFilter = null
                            dateFilter = null
                            sortIndex = PhotoSort.Date.ordinal
                            groupIndex = GroupMode.Date.ordinal
                        }

                        DrawerEntry.Recent -> {
                            pageName = Page.Photos.name
                            folderFilter = null
                            dateFilter = null
                            sortIndex = PhotoSort.Added.ordinal
                            groupIndex = GroupMode.Date.ordinal
                        }

                        DrawerEntry.Images -> {
                            pageName = Page.Photos.name
                            folderFilter = null
                            dateFilter = null
                            kindFilter = MediaKind.Images
                            sortIndex = PhotoSort.Date.ordinal
                            groupIndex = GroupMode.None.ordinal
                        }

                        DrawerEntry.Videos -> {
                            pageName = Page.Photos.name
                            folderFilter = null
                            dateFilter = null
                            kindFilter = MediaKind.Videos
                            sortIndex = PhotoSort.Date.ordinal
                            groupIndex = GroupMode.None.ordinal
                        }

                        DrawerEntry.Favorites -> {
                            pageName = Page.Photos.name
                            favoriteOnly = true
                            sortIndex = PhotoSort.Date.ordinal
                            groupIndex = GroupMode.Date.ordinal
                        }

                        DrawerEntry.Search -> pageName = Page.Search.name

                        DrawerEntry.NewEvent -> {
                            eventNamePrefill = ""
                            pendingEventGroup = null
                            assignEventRequest = null
                            showNewEvent = true
                        }

                        DrawerEntry.EditEvents -> showEditEvents = true
                    }
                    closeDrawer()
                },
            )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = { drawerContent() },
    ) {
    Scaffold(
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                val navBarInset = WindowInsets.navigationBars
                    .asPaddingValues()
                    .calculateBottomPadding()
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(bottom = navBarInset + 8.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                )
                NavigationBar(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                ) {
                    navItems.forEach { item ->
                        val label = stringResource(item.label)
                        NavigationBarItem(
                            selected = selectedNavKey == item.key,
                            onClick = { selectNavItem(item) },
                            icon = { Icon(item.icon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        pageStateHolder.SaveableStateProvider(page.name) {
        when (page) {
            Page.Photos -> PhotosScreen(
                libraryUri = libraryUri,
                probe = probe,
                photos = photos,
                selected = selectedPaths,
                onSelectedChange = { selectedPaths = it },
                selectedGroups = selectedGroupKeys,
                onSelectedGroupsChange = { selectedGroupKeys = it },
                folderFilter = folderFilter,
                dateFilter = dateFilter,
                kindFilter = kindFilter,
                placeOnly = placeOnly,
                favoriteOnly = favoriteOnly,
                eventFilterName = eventFilterName,
                facetFilterMode = facetFilterModeName?.let { GroupMode.valueOf(it) },
                facetFilterKey = facetFilterKey,
                sortMode = PhotoSort.entries[sortIndex],
                sortDescending = sortDescendingFor(GroupMode.entries[groupIndex]),
                onSelectSort = { mode ->
                    sortIndex = PhotoSort.entries.indexOf(mode)
                },
                onSortDescendingChange = {
                    setSortDescendingFor(GroupMode.entries[groupIndex], it)
                },
                groupColumns = navConfig.groupColumns,
                onGroupColumnsChange = { columns ->
                    navConfig = navConfig.copy(groupColumns = columns).normalized()
                },
                groupMode = GroupMode.entries[groupIndex],
                onSelectGroup = { mode ->
                    groupIndex = GroupMode.entries.indexOf(mode)
                },
                groupLayout = groupLayoutFor(GroupMode.entries[groupIndex]),
                onToggleGroupLayout = { toggleGroupLayout() },
                selectedGroupMode = selectedGroupModeName?.let { GroupMode.valueOf(it) },
                selectedGroupKey = selectedGroupKey,
                events = events,
                gridColumns = navConfig.gridColumns,
                onGridColumnsChange = { columns ->
                    navConfig = navConfig.copy(gridColumns = columns).normalized()
                },
                gridState = photosGridState,
                groupGridState = groupGridState,
                pendingScroll = pendingScroll,
                onPendingScrollConsumed = { pendingScroll = null },
                scanning = scanning,
                scanError = scanError,
                imageLoader = imageLoader,
                onOpenDrawer = { openDrawer() },
                onOpenSearch = {
                    pushLevel()
                    pageName = Page.Search.name
                },
                onPick = { picker.launch(null) },
                onClearFilters = { clearFiltersOrPop() },
                onOpenGroup = { mode, key -> openGroup(mode, key) },
                onEditEventGroup = { mode, key -> editEventForGroup(mode, key) },
                onSetEventCoverGroup = { mode, key -> setCoverForGroup(mode, key) },
                onEditEventGroups = { mode, keys -> editEventForGroups(mode, keys) },
                onSetEventCover = { event, uri -> setEventCover(event, uri) },
                onBackToGroups = {
                    if (!popLevel()) clearGroupFilter()
                },
                onOpenPhoto = { list, index ->
                    selectedPaths = emptySet()
                    viewerPhotos = list
                    viewerIndex = index
                    viewerInitialInfo = false
                },
                onShowInfo = { photo ->
                    viewerPhotos = listOf(photo) + photos.filterNot { it.relPath == photo.relPath }
                    viewerIndex = 0
                    viewerInitialInfo = true
                },
                onShareMany = shareMany,
                onDeleteMany = { items -> requestDelete(items) },
                onAssignEvent = { items -> assignEventRequest = items },
                albumOptions = albumOptions,
                onMoveMany = { items, folder -> moveManyToAlbum(items, folder) },
                onScan = startScan,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )

            Page.Folders -> FoldersScreen(
                photos = photos,
                imageLoader = imageLoader,
                albumCovers = probe?.sharedConfig?.albumCovers.orEmpty(),
                onOpenFolder = { folder ->
                    pushLevel()
                    folderFilter = folder
                    dateFilter = null
                    pageName = Page.Photos.name
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )

            Page.Calendar -> CalendarScreen(
                photos = photos,
                imageLoader = imageLoader,
                onOpenDay = { day -> openCalendarDay(day) },
                onOpenDrawer = { openDrawer() },
                onExit = {
                    levelStack = emptyList()
                    pageName = Page.Photos.name
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )

            Page.Search -> SearchScreen(
                photos = photos,
                levelPhotos = photos.filter { photo ->
                    val facetMode = facetFilterModeName?.let { GroupMode.valueOf(it) }
                    (kindFilter == MediaKind.All ||
                        (kindFilter == MediaKind.Videos) == photo.isVideo) &&
                        (!placeOnly || !photo.city.isNullOrBlank()) &&
                        (!favoriteOnly || photo.favorite) &&
                        (folderFilter == null || photo.folder == folderFilter) &&
                        (dateFilter == null || photo.localDate() == dateFilter) &&
                        (
                            eventFilterName == null ||
                                (photo.eventName ?: "未分组事件") == eventFilterName
                            ) &&
                        (
                            facetMode == null ||
                                facetFilterKey == null ||
                                photoMatchesGroup(photo, facetMode, facetFilterKey.orEmpty())
                            )
                },
                ftsSearch = ftsSearch,
                imageLoader = imageLoader,
                gridColumns = navConfig.gridColumns,
                searchAllLibrary = navConfig.searchAllLibrary,
                onOpenPhoto = { list, index ->
                    viewerPhotos = list
                    viewerIndex = index
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )

        }
    }
    }
    }
    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text(stringResource(R.string.settings_sort)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = stringResource(R.string.sort_direction),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !sortDescendingFor(GroupMode.entries[groupIndex]),
                            onClick = {
                                setSortDescendingFor(GroupMode.entries[groupIndex], false)
                            },
                            label = { Text(stringResource(R.string.sort_ascending)) },
                        )
                        FilterChip(
                            selected = sortDescendingFor(GroupMode.entries[groupIndex]),
                            onClick = {
                                setSortDescendingFor(GroupMode.entries[groupIndex], true)
                            },
                            label = { Text(stringResource(R.string.sort_descending)) },
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    PhotoSort.entries.forEach { mode ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = PhotoSort.entries[sortIndex] == mode,
                                onClick = { sortIndex = mode.ordinal },
                            )
                            Text(stringResource(mode.label))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortDialog = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }

    if (showGridDialog) {
        AlertDialog(
            onDismissRequest = { showGridDialog = false },
            title = { Text(stringResource(R.string.action_grid_columns)) },
            text = {
                Column {
                    Text(navConfig.gridColumns.toString())
                    Slider(
                        value = navConfig.gridColumns.toFloat(),
                        onValueChange = { value ->
                            navConfig = navConfig.copy(
                                gridColumns = value.roundToInt(),
                            ).normalized()
                        },
                        valueRange = 2f..6f,
                        steps = 3,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showGridDialog = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }

    if (showSettings) {
        Dialog(
            onDismissRequest = { showSettings = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Surface(modifier = Modifier.fillMaxSize()) {
                SettingsScreen(
                    libraryUri = libraryUri,
                    libraryName = probe?.displayName.orEmpty(),
                    config = navConfig,
                    onConfigChange = { next -> navConfig = next },
                    onPick = {
                        showSettings = false
                        picker.launch(null)
                    },
                    onClearLibrary = {
                        showSettings = false
                        clearLibrary()
                    },
                    onRescan = {
                        showSettings = false
                        startScan()
                    },
                    onClose = { showSettings = false },
                )
            }
        }
    }

    deleteRequest?.let { request ->
        AlertDialog(
            onDismissRequest = { deleteRequest = null },
            title = {
                Text(
                    stringResource(
                        R.string.delete_confirm_title_count,
                        request.photos.size,
                    ),
                )
            },
            text = {
                Text(
                    if (request.trashIntent != null) {
                        stringResource(
                            R.string.delete_confirm_trash_text,
                            request.photos.size,
                        )
                    } else {
                        stringResource(
                            R.string.delete_confirm_permanent_text,
                            request.photos.size,
                        )
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val items = request.photos
                        val sender = request.trashIntent
                        deleteRequest = null
                        if (sender != null) {
                            pendingTrash = items
                            trashLauncher.launch(
                                IntentSenderRequest.Builder(sender).build(),
                            )
                        } else {
                            permanentDelete(items)
                        }
                    },
                ) {
                    Text(stringResource(R.string.delete_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteRequest = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showNewEvent) {
        val targets = remember(showNewEvent) { currentEventTargets() }
        val initial = remember(showNewEvent, eventNamePrefill, targets) {
            prefillEventDraft(EventKind.Trip, targets, eventNamePrefill)
        }
        EventEditorDialog(
            initial = initial,
            photoCount = targets.size,
            isNew = true,
            onDismiss = {
                showNewEvent = false
                pendingEventGroup = null
                pendingEventGroups = emptyList()
                assignEventRequest = null
            },
            onSave = { draft ->
                showNewEvent = false
                createEvent(draft, targets)
            },
        )
    }

    if (showEditEvents) {
        AlertDialog(
            onDismissRequest = { showEditEvents = false },
            title = { Text(stringResource(R.string.event_edit_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (events.isEmpty()) {
                        Text(stringResource(R.string.event_none))
                    }
                    events.forEach { event ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        showEditEvents = false
                                        editingEvent = event
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.Start,
                                ) {
                                    Text(event.name)
                                    val meta = listOfNotNull(
                                        stringResource(EventKind.fromId(event.kind).label),
                                        listOfNotNull(event.startedOn, event.endedOn)
                                            .joinToString(" – ")
                                            .takeIf { it.isNotBlank() },
                                    ).joinToString(" · ")
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(onClick = { deleteEvent(event) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.event_delete),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEditEvents = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }

    editingEvent?.let { event ->
        val initial = remember(
            event.id,
            event.name,
            event.kind,
            event.startedOn,
            event.endedOn,
            event.note,
            event.fieldsJson,
        ) {
            EventDraft.fromEntity(event)
        }
        EventEditorDialog(
            initial = initial,
            photoCount = 0,
            isNew = false,
            onDismiss = { editingEvent = null },
            onSave = { draft ->
                editingEvent = null
                updateEvent(event, draft)
            },
        )
    }

    assignEventRequest?.takeIf { !showNewEvent }?.let { targets ->
        AlertDialog(
            onDismissRequest = { assignEventRequest = null },
            title = { Text(stringResource(R.string.event_choose)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (events.isEmpty()) {
                        Text(stringResource(R.string.event_none))
                    }
                    events.forEach { event ->
                        TextButton(
                            onClick = { assignPhotosToEvent(targets, event) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(event.name)
                        }
                    }
                    HorizontalDivider()
                    TextButton(
                        onClick = {
                            eventNamePrefill = ""
                            pendingEventGroup = null
                            showNewEvent = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.event_new_title))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { assignEventRequest = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    val openIndex = viewerIndex
    if (openIndex != null && viewerPhotos.isNotEmpty()) {
        PhotoViewer(
            photos = viewerPhotos,
            events = events,
            initialIndex = openIndex,
            imageLoader = imageLoader,
            initialInfo = viewerInitialInfo,
            showShare = navConfig.viewerShare,
            showEdit = navConfig.viewerEdit,
            showDelete = navConfig.viewerDelete,
            albumOptions = albumOptions,
            onDismiss = {
                viewerIndex = null
                viewerInitialInfo = false
            },
            onShare = { photo -> sharePhoto(context, photo) },
            onEdit = editPhoto,
            onDelete = { photo -> requestDelete(listOf(photo)) },
            onRename = renamePhoto,
            onToggleFavorite = toggleFavorite,
            onCopyToAlbum = copyToAlbum,
            onMoveToAlbum = moveToAlbum,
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
private fun GalleryDrawer(
    selected: DrawerEntry,
    libraryName: String,
    photoCount: Int,
    imageCount: Int,
    videoCount: Int,
    albumCount: Int,
    eventCount: Int,
    favoriteCount: Int,
    groupLayout: GroupLayout,
    onToggleGroupLayout: () -> Unit,
    onSort: () -> Unit,
    onGridColumns: () -> Unit,
    onClearFilters: () -> Unit,
    onRescan: () -> Unit,
    onPick: () -> Unit,
    onClearLibrary: () -> Unit,
    onSettings: () -> Unit,
    onSelect: (DrawerEntry) -> Unit,
) {
    val context = LocalContext.current
    var showAbout by remember { mutableStateOf(false) }
    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    ModalDrawerSheet(
        modifier = Modifier
            .fillMaxHeight()
            .width(320.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = libraryName.ifBlank {
                            stringResource(R.string.settings_no_library)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Text(
                text = stringResource(
                    R.string.drawer_library_summary,
                    photoCount,
                    albumCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showAbout = true }) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.drawer_about))
                }
                OutlinedButton(onClick = onSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.tab_settings))
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
        ) {
            DrawerSection(R.string.drawer_section_browse)
            DrawerItem(DrawerEntry.AllMedia, selected, photoCount, onSelect)
            DrawerItem(DrawerEntry.Recent, selected, null, onSelect)
            DrawerItem(DrawerEntry.Images, selected, imageCount, onSelect)
            DrawerItem(DrawerEntry.Videos, selected, videoCount, onSelect)
            DrawerItem(DrawerEntry.Favorites, selected, favoriteCount, onSelect)
            DrawerItem(DrawerEntry.Search, selected, null, onSelect)

            DrawerSection(R.string.drawer_section_organize)
            DrawerItem(DrawerEntry.NewEvent, selected, null, onSelect)
            DrawerItem(DrawerEntry.EditEvents, selected, eventCount, onSelect)

            DrawerSection(R.string.drawer_section_display)
            DrawerAction(
                icon = if (groupLayout == GroupLayout.Groups) {
                    Icons.Default.ViewAgenda
                } else {
                    Icons.Default.GridView
                },
                label = stringResource(
                    if (groupLayout == GroupLayout.Groups) {
                        R.string.menu_show_sections
                    } else {
                        R.string.menu_show_groups
                    },
                ),
                onClick = onToggleGroupLayout,
            )
            DrawerAction(
                icon = Icons.AutoMirrored.Filled.Sort,
                label = stringResource(R.string.settings_sort),
                onClick = onSort,
            )
            DrawerAction(
                icon = Icons.Default.GridView,
                label = stringResource(R.string.action_grid_columns),
                onClick = onGridColumns,
            )
            DrawerAction(
                icon = Icons.Default.FilterAltOff,
                label = stringResource(R.string.folder_clear),
                onClick = onClearFilters,
            )
            DrawerAction(
                icon = Icons.Default.Refresh,
                label = stringResource(R.string.settings_rescan),
                onClick = onRescan,
            )

            DrawerSection(R.string.drawer_section_library)
            DrawerAction(
                icon = Icons.Default.FolderOpen,
                label = stringResource(R.string.settings_change),
                onClick = onPick,
            )
            DrawerAction(
                icon = Icons.Default.DeleteSweep,
                label = stringResource(R.string.settings_clear),
                onClick = onClearLibrary,
            )
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(stringResource(R.string.drawer_about)) },
            text = { Text(stringResource(R.string.about_text, version)) },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }
}

@Composable
private fun DrawerSection(@StringRes label: Int) {
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 2.dp),
    )
}

@Composable
private fun DrawerAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(label) },
        icon = { Icon(icon, contentDescription = null) },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
private fun DrawerItem(
    entry: DrawerEntry,
    selected: DrawerEntry,
    count: Int?,
    onSelect: (DrawerEntry) -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(stringResource(entry.label)) },
        icon = { Icon(entry.icon, contentDescription = null) },
        badge = if (count != null) {
            { Text(count.toString()) }
        } else {
            null
        },
        selected = entry == selected,
        onClick = { onSelect(entry) },
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotosScreen(
    libraryUri: String,
    probe: LibraryProbe?,
    photos: List<ScannedPhoto>,
    selected: Set<String>,
    onSelectedChange: (Set<String>) -> Unit,
    selectedGroups: Set<String>,
    onSelectedGroupsChange: (Set<String>) -> Unit,
    folderFilter: String?,
    dateFilter: LocalDate?,
    kindFilter: MediaKind,
    placeOnly: Boolean,
    favoriteOnly: Boolean,
    eventFilterName: String?,
    facetFilterMode: GroupMode?,
    facetFilterKey: String?,
    sortMode: PhotoSort,
    sortDescending: Boolean,
    onSelectSort: (PhotoSort) -> Unit,
    onSortDescendingChange: (Boolean) -> Unit,
    groupColumns: Int,
    onGroupColumnsChange: (Int) -> Unit,
    groupMode: GroupMode,
    onSelectGroup: (GroupMode) -> Unit,
    groupLayout: GroupLayout,
    onToggleGroupLayout: () -> Unit,
    selectedGroupMode: GroupMode?,
    selectedGroupKey: String?,
    events: List<EventEntity>,
    gridColumns: Int,
    onGridColumnsChange: (Int) -> Unit,
    gridState: LazyGridState,
    groupGridState: LazyGridState,
    pendingScroll: GridScroll?,
    onPendingScrollConsumed: () -> Unit,
    scanning: Boolean,
    scanError: String?,
    imageLoader: ImageLoader,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onPick: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenGroup: (GroupMode, String) -> Unit,
    onEditEventGroup: (GroupMode, String) -> Unit,
    onSetEventCoverGroup: (GroupMode, String) -> Unit,
    onEditEventGroups: (GroupMode, Set<String>) -> Unit,
    onSetEventCover: (EventEntity, String) -> Unit,
    onBackToGroups: () -> Unit,
    onOpenPhoto: (List<ScannedPhoto>, Int) -> Unit,
    onShowInfo: (ScannedPhoto) -> Unit,
    onShareMany: (List<ScannedPhoto>) -> Unit,
    onDeleteMany: (List<ScannedPhoto>) -> Unit,
    onAssignEvent: (List<ScannedPhoto>) -> Unit,
    albumOptions: List<String>,
    onMoveMany: (List<ScannedPhoto>, String) -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val copiedLabel = stringResource(R.string.copied)
    var sortMenuOpen by remember { mutableStateOf(false) }
    var groupMenuOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    var gridDialogOpen by remember { mutableStateOf(false) }
    var groupGridDialogOpen by remember { mutableStateOf(false) }
    var sortDialogOpen by remember { mutableStateOf(false) }
    var moveDialogOpen by remember { mutableStateOf(false) }
    var coverTarget by remember { mutableStateOf<ScannedPhoto?>(null) }
    val visiblePhotos = remember(
        photos,
        folderFilter,
        dateFilter,
        sortMode,
        sortDescending,
        kindFilter,
        placeOnly,
        favoriteOnly,
        eventFilterName,
        facetFilterMode,
        facetFilterKey,
    ) {
        val filtered = photos.filter { photo ->
            (kindFilter == MediaKind.All ||
                (kindFilter == MediaKind.Videos) == photo.isVideo) &&
                (!placeOnly || !photo.city.isNullOrBlank()) &&
                (!favoriteOnly || photo.favorite) &&
                (folderFilter == null || photo.folder == folderFilter) &&
                (dateFilter == null || photo.localDate() == dateFilter) &&
                (
                    eventFilterName == null ||
                        (photo.eventName ?: "未分组事件") == eventFilterName
                    ) &&
                (
                    facetFilterMode == null ||
                        facetFilterKey == null ||
                        photoMatchesGroup(photo, facetFilterMode, facetFilterKey)
                    )
        }
        sortPhotos(filtered, sortMode, sortDescending)
    }
    val selectedPhotos = remember(visiblePhotos, selected) {
        visiblePhotos.filter { it.relPath in selected }
    }
    val locale = LocalLocale.current.platformLocale
    val groups = remember(visiblePhotos, groupMode, sortDescending, events) {
        when (groupMode) {
            GroupMode.Date -> visiblePhotos
                .groupBy { it.localDate().toString() }
                .toList()
                .sortedByDescending { it.first }

            GroupMode.Folder -> visiblePhotos
                .groupBy { it.folder }
                .toList()
                .sortedBy { it.first }

            GroupMode.Camera -> visiblePhotos
                .groupBy { it.camera?.takeIf { c -> c.isNotBlank() } ?: "未知相机" }
                .toList()
                .sortedBy { it.first }

            GroupMode.Lens -> visiblePhotos
                .groupBy { it.lens?.takeIf { l -> l.isNotBlank() } ?: "未知镜头" }
                .toList()
                .sortedBy { it.first }

            GroupMode.Format -> visiblePhotos
                .groupBy { it.name.substringAfterLast('.', "").uppercase() }
                .toList()
                .sortedBy { it.first }

            GroupMode.Place -> visiblePhotos
                .groupBy { it.city?.takeIf { c -> c.isNotBlank() } ?: "未知地点" }
                .toList()
                .sortedBy { it.first }

            GroupMode.Region -> visiblePhotos
                .groupBy {
                    it.region?.takeIf { r -> r.isNotBlank() }
                        ?: it.country?.takeIf { c -> c.isNotBlank() }
                        ?: "未知地区"
                }
                .toList()
                .sortedBy { it.first }

            GroupMode.Event -> visiblePhotos
                .groupBy { it.eventName?.takeIf { name -> name.isNotBlank() } ?: "未分组事件" }
                .toList()
                .sortedBy { it.first }

            GroupMode.None -> emptyList()
        }.let { sortedGroups(groupMode, it, sortDescending, events) }
    }
    val selectedGroupPhotos = remember(groups, selectedGroups) {
        groups.filter { it.first in selectedGroups }.flatMap { it.second }
    }
    LaunchedEffect(
        pendingScroll,
        groupMode,
        groupLayout,
        gridState.layoutInfo.totalItemsCount,
        groupGridState.layoutInfo.totalItemsCount,
    ) {
        val pending = pendingScroll ?: return@LaunchedEffect
        val target = if (pending.groupCards) groupGridState else gridState
        val count = target.layoutInfo.totalItemsCount
        if (count <= 0) return@LaunchedEffect
        target.scrollToItem(
            pending.index.coerceIn(0, count - 1),
            pending.offset,
        )
        onPendingScrollConsumed()
    }
    val scrubberLabels = remember(visiblePhotos, groupMode, groups) {
        val labels = mutableListOf<Pair<Int, Int>?>()
        labels += null
        if (groupMode == GroupMode.None) {
            visiblePhotos.forEach {
                val date = it.localDate()
                labels += date.year to date.monthValue
            }
        } else {
            groups.forEach { (title, items) ->
                labels += if (groupMode == GroupMode.Date) {
                    val date = LocalDate.parse(title)
                    date.year to date.monthValue
                } else {
                    null
                }
                items.forEach {
                    val date = it.localDate()
                    labels += date.year to date.monthValue
                }
            }
        }
        labels
    }
    // 网格的全部内容只由这一份不可变模型描述。分组/筛选一变就产生新实例，
    // 过渡控制器以它为 key 随之重建，旧层的标题和照片不可能再画到新层上。
    val gridModel = remember(visiblePhotos, groups, groupMode) {
        val headerKind = when (groupMode) {
            GroupMode.Date -> GridHeaderKind.Date
            GroupMode.Folder -> GridHeaderKind.Folder
            GroupMode.Event -> GridHeaderKind.Event
            else -> GridHeaderKind.Other
        }
        val entries = if (groupMode == GroupMode.None) {
            visiblePhotos.map { GridEntry(it.uri.toString(), it) }
        } else {
            buildList {
                groups.forEach { (title, items) ->
                    add(GridEntry("header:$title", null, title, headerKind))
                    items.forEach { add(GridEntry(it.uri.toString(), it)) }
                }
            }
        }
        GridModel(entries = entries, headerKind = headerKind)
    }
    val gridFlight = rememberGridFlightController(gridState, gridModel)
    val hasFilter = folderFilter != null || dateFilter != null || placeOnly ||
        eventFilterName != null || facetFilterMode != null
    val openedGroup = if (selectedGroupMode != null && selectedGroupKey != null) {
        selectedGroupMode to selectedGroupKey
    } else {
        null
    }
    val title = when {
        selected.isNotEmpty() -> stringResource(R.string.selected_count, selected.size)
        selectedGroups.isNotEmpty() -> if (selectedGroups.size == 1) {
            selectedGroups.first()
        } else {
            stringResource(R.string.groups_selected, selectedGroups.size)
        }

        openedGroup != null -> openedGroup.second
        else -> probe?.displayName ?: stringResource(R.string.photos_title)
    }
    val filterText = buildString {
        if (groupMode != GroupMode.None) {
            append("group:").append(
                when (groupMode) {
                    GroupMode.Date -> "date"
                    GroupMode.Folder -> "folder"
                    GroupMode.Camera -> "camera"
                    GroupMode.Lens -> "lens"
                    GroupMode.Format -> "format"
                    GroupMode.Place -> "place"
                    GroupMode.Region -> "region"
                    GroupMode.Event -> "event"
                    GroupMode.None -> ""
                },
            )
        }
        folderFilter?.let {
            if (isNotEmpty()) append("; ")
            append("folder:").append(it.ifBlank { "/" })
        }
        dateFilter?.let {
            if (isNotEmpty()) append("; ")
            append("date:").append(it)
        }
        eventFilterName?.let {
            if (isNotEmpty()) append("; ")
            append("event:").append(it)
        }
    }
    fun copy(text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("Gallery", text))
        Toast.makeText(context, copiedLabel, Toast.LENGTH_SHORT).show()
    }
    val insideFilteredLevel = folderFilter != null ||
        dateFilter != null ||
        eventFilterName != null ||
        (facetFilterMode != null && facetFilterKey != null) ||
        selectedGroupKey != null
    // 进入某个组/文件夹后，这一层已经是照片列表；再画组卡片会变成“组里只有一个组”。
    val showGroupCards = groupLayout == GroupLayout.Groups &&
        groupMode != GroupMode.None &&
        !insideFilteredLevel

    Column(modifier = modifier.fillMaxSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        when {
                            selectedGroups.isNotEmpty() -> onSelectedGroupsChange(emptySet())
                            openedGroup != null -> onBackToGroups()
                            else -> onOpenDrawer()
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (selectedGroups.isNotEmpty() || openedGroup != null) {
                            Icons.AutoMirrored.Filled.ArrowBack
                        } else {
                            Icons.Default.Menu
                        },
                        contentDescription = when {
                            selectedGroups.isNotEmpty() ->
                                stringResource(R.string.selection_cancel)

                            openedGroup != null -> stringResource(R.string.menu_back_groups)
                            else -> stringResource(R.string.drawer_open)
                        },
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                )
                when {
                    selectedGroups.isNotEmpty() -> {
                        IconButton(
                            onClick = {
                                onEditEventGroups(groupMode, selectedGroups)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.event_edit_title),
                            )
                        }
                    }

                    selected.isNotEmpty() -> {
                        IconButton(onClick = { onShareMany(selectedPhotos) }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.selection_share),
                            )
                        }
                        IconButton(onClick = { moveDialogOpen = true }) {
                            Icon(
                                imageVector = Icons.Default.DriveFileMove,
                                contentDescription = stringResource(R.string.viewer_move_to_album),
                            )
                        }
                        IconButton(
                            onClick = {
                                onDeleteMany(selectedPhotos)
                                onSelectedChange(emptySet())
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.selection_delete),
                            )
                        }
                    }

                    openedGroup != null -> {
                        IconButton(onClick = { onEditEventGroup(openedGroup.first, openedGroup.second) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.event_edit_title),
                            )
                        }
                        IconButton(
                            onClick = {
                                onSetEventCoverGroup(openedGroup.first, openedGroup.second)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wallpaper,
                                contentDescription = stringResource(R.string.event_set_cover),
                            )
                        }
                    }

                    else -> {
                        IconButton(onClick = onOpenSearch) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = stringResource(R.string.tab_search),
                            )
                        }
                        IconButton(
                            onClick = {
                                onSelectedChange(visiblePhotos.map { it.relPath }.toSet())
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = stringResource(R.string.selection_all),
                            )
                        }
                        IconButton(enabled = false, onClick = {}) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = stringResource(R.string.topbar_open_external),
                            )
                        }
                    }
                }
                Box {
                    IconButton(onClick = { overflowOpen = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.action_more),
                        )
                    }
                    DropdownMenu(
                        expanded = overflowOpen,
                        onDismissRequest = { overflowOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (groupLayout == GroupLayout.Groups) {
                                            R.string.menu_show_sections
                                        } else {
                                            R.string.menu_show_groups
                                        },
                                    ),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (groupLayout == GroupLayout.Groups) {
                                        Icons.Default.ViewAgenda
                                    } else {
                                        Icons.Default.GridView
                                    },
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                overflowOpen = false
                                onToggleGroupLayout()
                            },
                        )
                        HorizontalDivider()
                        if (selectedGroups.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_share_group)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onShareMany(selectedGroupPhotos)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.selection_cancel)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onSelectedGroupsChange(emptySet())
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_rescan)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onScan()
                                },
                            )
                        } else if (selected.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.selection_all)) },
                                leadingIcon = {
                                    Icon(Icons.Default.CheckCircleOutline, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onSelectedChange(visiblePhotos.map { it.relPath }.toSet())
                                },
                            )
                            if (selectedPhotos.size == 1) {
                                val photo = selectedPhotos.first()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_show_info)) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Info, contentDescription = null)
                                    },
                                    onClick = {
                                        overflowOpen = false
                                        onShowInfo(photo)
                                    },
                                )
                                if (photo.eventId != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.event_set_cover))
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Wallpaper,
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            overflowOpen = false
                                            coverTarget = photo
                                        },
                                    )
                                }
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.event_assign)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Celebration, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onAssignEvent(selectedPhotos)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_copy_path)) },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    copy(selectedPhotos.joinToString("\n") { it.relPath })
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.selection_cancel)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onSelectedChange(emptySet())
                                },
                            )
                        } else if (openedGroup != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_share_group)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onShareMany(visiblePhotos)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_copy_filter)) },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    copy(filterText)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_back_groups)) },
                                leadingIcon = {
                                    Icon(Icons.Default.GridView, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onBackToGroups()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_rescan)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onScan()
                                },
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_sort)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Sort, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    sortDialogOpen = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_grid_columns)) },
                                leadingIcon = {
                                    Icon(Icons.Default.GridView, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    gridDialogOpen = true
                                },
                            )
                            if (showGroupCards) {
                                DropdownMenuItem(
                                    text = {
                                        Text(stringResource(R.string.action_group_columns))
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.GridView, contentDescription = null)
                                    },
                                    onClick = {
                                        overflowOpen = false
                                        groupGridDialogOpen = true
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_rescan)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    overflowOpen = false
                                    onScan()
                                },
                            )
                        }
                    }
                }
            }
        }

        if (hasFilter) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                folderFilter?.let { folder ->
                    InputChip(
                        selected = true,
                        onClick = onClearFilters,
                        label = {
                            Text(folder.ifBlank { stringResource(R.string.folders_root) })
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.folder_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
                dateFilter?.let { day ->
                    InputChip(
                        selected = true,
                        onClick = onClearFilters,
                        label = { Text(day.toString()) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.folder_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
                eventFilterName?.let { name ->
                    InputChip(
                        selected = true,
                        onClick = onClearFilters,
                        label = { Text(name) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.folder_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
                facetFilterMode?.let { mode ->
                    InputChip(
                        selected = true,
                        onClick = onClearFilters,
                        label = { Text(facetFilterKey.orEmpty()) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.folder_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }

        when {
            libraryUri.isBlank() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onPick) {
                    Text(stringResource(R.string.probe_pick))
                }
            }

            photos.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Button(onClick = onScan, enabled = !scanning) {
                    Text(
                        stringResource(
                            if (scanning) R.string.scan_working else R.string.scan_start,
                        ),
                    )
                }
                scanError?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.scan_error, it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            showGroupCards -> {
                val currentGroupColumns by rememberUpdatedState(groupColumns)
                val currentOnGroupColumnsChange by rememberUpdatedState(onGroupColumnsChange)
                val groupPinch = remember { GridPinchController(2, 4) }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(groupColumns),
                    state = groupGridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .pointerInput(groupMode) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                groupPinch.begin()
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoom = event.calculateZoom()
                                        if (zoom != 1f) {
                                            val next = groupPinch.next(
                                                currentColumns = currentGroupColumns,
                                                zoom = zoom,
                                            )
                                            if (next != null) {
                                                currentOnGroupColumnsChange(next)
                                            }
                                            event.changes.forEach { change ->
                                                if (change.position != change.previousPosition) {
                                                    change.consume()
                                                }
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                items(groups, key = { it.first }) { (groupTitle, items) ->
                    val eventCover = if (groupMode == GroupMode.Event) {
                        events.firstOrNull { it.name == groupTitle }?.coverUri
                            ?.let { uri -> photos.firstOrNull { it.uri.toString() == uri } }
                    } else {
                        null
                    }
                    GroupCard(
                        selected = groupTitle in selectedGroups,
                        onLongClick = {
                            onSelectedGroupsChange(
                                if (groupTitle in selectedGroups) {
                                    selectedGroups - groupTitle
                                } else {
                                    selectedGroups + groupTitle
                                },
                            )
                        },
                        title = when {
                            groupMode == GroupMode.Folder && groupTitle.isBlank() ->
                                stringResource(R.string.folders_root)

                            groupMode == GroupMode.Event && groupTitle == "未分组事件" ->
                                stringResource(R.string.event_unassigned)

                            else -> groupTitle
                        },
                        count = items.size,
                        cover = eventCover ?: items.firstOrNull(),
                        imageLoader = imageLoader,
                        onClick = {
                            if (selectedGroups.isNotEmpty()) {
                                onSelectedGroupsChange(
                                    if (groupTitle in selectedGroups) {
                                        selectedGroups - groupTitle
                                    } else {
                                        selectedGroups + groupTitle
                                    },
                                )
                            } else {
                                onOpenGroup(groupMode, groupTitle)
                            }
                        },
                    )
                }
                }
            }

            else -> {
                val currentColumns by rememberUpdatedState(gridColumns)
                val currentOnColumnsChange by rememberUpdatedState(onGridColumnsChange)
                val pinch = remember { GridPinchController(2, 6) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .pointerInput(gridModel) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                pinch.begin()
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoom = event.calculateZoom()
                                        if (zoom != 1f) {
                                            val next = pinch.next(
                                                currentColumns = currentColumns,
                                                zoom = zoom,
                                                canStep = !gridFlight.animating,
                                            )
                                            if (next != null) {
                                                gridFlight.start(
                                                    columns = currentColumns,
                                                    targetColumns = next,
                                                    onColumnsChange = currentOnColumnsChange,
                                                )
                                            }
                                            event.changes.forEach { change ->
                                                if (change.position != change.previousPosition) {
                                                    change.consume()
                                                }
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                ) {
                PullToRefreshBox(
                    isRefreshing = scanning,
                    onRefresh = onScan,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = if (gridFlight.hidden) 0f else 1f },
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (visiblePhotos.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = stringResource(R.string.folder_filter_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(24.dp),
                                )
                            }
                        }
                        if (groupMode == GroupMode.None) {
                            itemsIndexed(
                                visiblePhotos,
                                key = { _, photo -> photo.uri.toString() },
                            ) { index, photo ->
                                PhotoTile(
                                    photo = photo,
                                    imageLoader = imageLoader,
                                    selected = photo.relPath in selected,
                                    onClick = {
                                        if (selected.isEmpty()) {
                                            onOpenPhoto(visiblePhotos, index)
                                        } else {
                                            onSelectedChange(
                                                if (photo.relPath in selected) {
                                                    selected - photo.relPath
                                                } else {
                                                    selected + photo.relPath
                                                },
                                            )
                                        }
                                    },
                                    onLongClick = {
                                        onSelectedChange(
                                            if (photo.relPath in selected) {
                                                selected - photo.relPath
                                            } else {
                                                selected + photo.relPath
                                            },
                                        )
                                    },
                                )
                            }
                        } else {
                            groups.forEach { (groupTitle, items) ->
                                item(
                                    key = "header:$groupTitle",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    GridHeaderText(
                                        title = groupTitle,
                                        kind = gridModel.headerKind,
                                    )
                                }
                                itemsIndexed(
                                    items,
                                    key = { _, photo -> photo.uri.toString() },
                                ) { index, photo ->
                                    PhotoTile(
                                        photo = photo,
                                        imageLoader = imageLoader,
                                        selected = photo.relPath in selected,
                                        onClick = {
                                            if (selected.isEmpty()) {
                                                onOpenPhoto(items, index)
                                            } else {
                                                onSelectedChange(
                                                    if (photo.relPath in selected) {
                                                        selected - photo.relPath
                                                    } else {
                                                        selected + photo.relPath
                                                    },
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            onSelectedChange(
                                                if (photo.relPath in selected) {
                                                    selected - photo.relPath
                                                } else {
                                                    selected + photo.relPath
                                                },
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                if (gridFlight.flight != null) {
                    GridFlightOverlay(
                        flight = gridFlight.flight,
                        progress = gridFlight.progress,
                        imageLoader = imageLoader,
                        onCancel = { gridFlight.cancel() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (visiblePhotos.isNotEmpty()) {
                    GridFastScroller(
                        labels = scrubberLabels,
                        state = gridState,
                        progressProvider = {
                            gridFlight.currentProgress(gridColumns)
                        },
                        contentHeightProvider = {
                            gridFlight.currentContentHeight(gridColumns)
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(96.dp),
                    )
                }
            }
        }
    }

    }
    coverTarget?.let { target ->
        val candidates = events.filter { it.id == target.eventId }
        AlertDialog(
            onDismissRequest = { coverTarget = null },
            title = { Text(stringResource(R.string.event_set_cover)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    candidates.forEach { event ->
                        TextButton(
                            onClick = {
                                coverTarget = null
                                onSetEventCover(event, target.uri.toString())
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(event.name)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { coverTarget = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (groupGridDialogOpen) {
        AlertDialog(
            onDismissRequest = { groupGridDialogOpen = false },
            title = { Text(stringResource(R.string.action_group_columns)) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { columns ->
                        FilterChip(
                            selected = groupColumns == columns,
                            onClick = { onGroupColumnsChange(columns) },
                            label = { Text(columns.toString()) },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { groupGridDialogOpen = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }

    if (sortDialogOpen) {
        AlertDialog(
            onDismissRequest = { sortDialogOpen = false },
            title = { Text(stringResource(R.string.settings_sort)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = stringResource(R.string.sort_direction),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !sortDescending,
                            onClick = { onSortDescendingChange(false) },
                            label = { Text(stringResource(R.string.sort_ascending)) },
                        )
                        FilterChip(
                            selected = sortDescending,
                            onClick = { onSortDescendingChange(true) },
                            label = { Text(stringResource(R.string.sort_descending)) },
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    PhotoSort.entries.forEach { mode ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = mode == sortMode,
                                onClick = { onSelectSort(mode) },
                            )
                            Text(stringResource(mode.label))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sortDialogOpen = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }

    if (gridDialogOpen) {
        AlertDialog(
            onDismissRequest = { gridDialogOpen = false },
            title = { Text(stringResource(R.string.action_grid_columns)) },
            text = {
                Column {
                    Text(gridColumns.toString())
                    Slider(
                        value = gridColumns.toFloat(),
                        onValueChange = { onGridColumnsChange(it.roundToInt()) },
                        valueRange = 2f..6f,
                        steps = 3,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { gridDialogOpen = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }

    if (moveDialogOpen) {
        AlertDialog(
            onDismissRequest = { moveDialogOpen = false },
            title = { Text(stringResource(R.string.viewer_move_to_album)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    albumOptions.forEach { folder ->
                        TextButton(
                            onClick = {
                                moveDialogOpen = false
                                onMoveMany(selectedPhotos, folder)
                                onSelectedChange(emptySet())
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(folder.ifBlank { stringResource(R.string.folders_root) })
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { moveDialogOpen = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun GroupCard(
    title: String,
    count: Int,
    cover: ScannedPhoto?,
    imageLoader: ImageLoader,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Card(
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick,
        ),
        border = if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
    ) {
        Box {
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.4f)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            )
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(24.dp),
            )
        }
        Column {
            if (cover != null) {
                CachedPhotoImage(
                    photo = cover,
                    imageLoader = imageLoader,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.4f),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.4f)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.folders_count, count),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        }
    }
}

@Composable
private fun FoldersScreen(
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

private val mapPackages = listOf(
    "com.google.android.apps.maps",
    "com.autonavi.minimap",
    "com.baidu.BaiduMap",
    "com.tencent.map",
    "com.here.app.maps",
    "com.mapswithme.maps.pro",
    "ru.yandex.yandexmaps",
)

/**
 * 只打开已知地图应用。不要用裸 geo: Intent：设备上的 Aves 也注册了 geo:，
 * 会被系统当成默认处理者，看起来像“地图”其实是相册。
 */
private fun openInMap(context: Context, latitude: Double, longitude: Double): Boolean {
    val geo = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
    val pm = context.packageManager
    val candidates = mapPackages.mapNotNull { pkg ->
        Intent(Intent.ACTION_VIEW, geo).setPackage(pkg)
            .takeIf { it.resolveActivity(pm) != null }
    }
    if (candidates.isEmpty()) return false
    val intent = if (candidates.size == 1) {
        candidates.first()
    } else {
        Intent.createChooser(candidates.first(), null).apply {
            putExtra(Intent.EXTRA_INITIAL_INTENTS, candidates.drop(1).toTypedArray())
        }
    }
    return try {
        context.startActivity(intent)
        true
    } catch (error: ActivityNotFoundException) {
        false
    }
}

@Composable
private fun PhotoViewer(
    photos: List<ScannedPhoto>,
    events: List<EventEntity>,
    initialIndex: Int,
    imageLoader: ImageLoader,
    initialInfo: Boolean,
    showShare: Boolean,
    showEdit: Boolean,
    showDelete: Boolean,
    albumOptions: List<String>,
    onDismiss: () -> Unit,
    onShare: (ScannedPhoto) -> Unit,
    onEdit: (ScannedPhoto) -> Unit,
    onDelete: (ScannedPhoto) -> Unit,
    onRename: (ScannedPhoto, String) -> Unit,
    onToggleFavorite: (ScannedPhoto) -> Unit,
    onCopyToAlbum: (ScannedPhoto, String) -> Unit,
    onMoveToAlbum: (ScannedPhoto, String) -> Unit,
) {
    val start = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = start,
        pageCount = { photos.size },
    )
    var showInfo by remember { mutableStateOf(initialInfo) }
    var renameOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var albumAction by remember { mutableStateOf<AlbumAction?>(null) }
    val current = photos[pagerState.currentPage]

    val whenText = Instant.ofEpochMilli(current.displayTime)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    val sizeText = if (current.width != null && current.height != null) {
        "${current.width} × ${current.height}"
    } else {
        "—"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            val screenHeightPx = constraints.maxHeight.toFloat()
            val panelHeightPx = screenHeightPx * 0.94f
            val panelScope = rememberCoroutineScope()
            var panelOffset by remember { mutableFloatStateOf(panelHeightPx) }
            val closeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
            val closeVelocityPx = with(LocalDensity.current) { 125.dp.toPx() }

            LaunchedEffect(showInfo, panelHeightPx) {
                animate(
                    initialValue = panelOffset,
                    targetValue = if (showInfo) 0f else panelHeightPx,
                    animationSpec = tween<Float>(200),
                ) { value, _ -> panelOffset = value }
            }

            BackHandler(enabled = showInfo) {
                showInfo = false
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1}/${photos.size}  ${current.name}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$whenText  ·  $sizeText",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                    )
                }

                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { page ->
                    val photo = photos[page]
                    if (photo.isVideo) {
                        VideoPage(
                            photo = photo,
                            onInfo = { showInfo = true },
                            onDismiss = { onDismiss() },
                        )
                    } else if (isHuge(photo)) {
                        SubsamplingImage(photo = photo)
                    } else {
                        ZoomableImage(
                            photo = photo,
                            imageLoader = imageLoader,
                            onDismiss = { onDismiss() },
                            onInfo = { showInfo = true },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black)
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showEdit && !current.isVideo) {
                        ViewerAction(
                            icon = Icons.Default.Edit,
                            label = stringResource(R.string.viewer_edit),
                            modifier = Modifier.weight(1f),
                            onClick = { onEdit(current) },
                        )
                    }
                    ViewerAction(
                        icon = Icons.Default.DriveFileRenameOutline,
                        label = stringResource(R.string.viewer_rename),
                        modifier = Modifier.weight(1f),
                        onClick = { renameOpen = true },
                    )
                    ViewerAction(
                        icon = if (current.favorite) {
                            Icons.Default.Star
                        } else {
                            Icons.Default.StarBorder
                        },
                        label = stringResource(R.string.viewer_favorite),
                        modifier = Modifier.weight(1f),
                        onClick = { onToggleFavorite(current) },
                    )
                    if (showShare) {
                        ViewerAction(
                            icon = Icons.Default.Share,
                            label = stringResource(R.string.viewer_share),
                            modifier = Modifier.weight(1f),
                            onClick = { onShare(current) },
                        )
                    }
                    if (showDelete) {
                        ViewerAction(
                            icon = Icons.Default.Delete,
                            label = stringResource(R.string.viewer_delete),
                            modifier = Modifier.weight(1f),
                            onClick = { onDelete(current) },
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        ViewerAction(
                            icon = Icons.Default.MoreVert,
                            label = stringResource(R.string.viewer_more),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { moreOpen = true },
                        )
                        DropdownMenu(
                            expanded = moreOpen,
                            onDismissRequest = { moreOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.viewer_copy_to_album)) },
                                onClick = {
                                    moreOpen = false
                                    albumAction = AlbumAction.Copy
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.viewer_move_to_album)) },
                                onClick = {
                                    moreOpen = false
                                    albumAction = AlbumAction.Move
                                },
                            )
                        }
                    }
                }
            }

            if (showInfo || panelOffset < panelHeightPx - 0.5f) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.94f)
                        .offset { IntOffset(0, panelOffset.roundToInt()) }
                        .draggable(
                            state = rememberDraggableState { delta ->
                                panelOffset = (panelOffset + delta)
                                    .coerceIn(0f, panelHeightPx)
                            },
                            orientation = Orientation.Vertical,
                            onDragStopped = { velocity ->
                                val close =
                                    panelOffset > closeThresholdPx ||
                                        velocity > closeVelocityPx
                                if (close) {
                                    showInfo = false
                                } else {
                                    panelScope.launch {
                                        animate(
                                            initialValue = panelOffset,
                                            targetValue = 0f,
                                            animationSpec = tween<Float>(180),
                                        ) { value, _ -> panelOffset = value }
                                    }
                                }
                            },
                        )
                        .clip(
                            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        ),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    PhotoInfoScreen(
                        photo = current,
                        event = events.firstOrNull { it.id == current.eventId },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        }

    if (renameOpen) {
        var input by remember(current.uri) {
            mutableStateOf(current.name.substringBeforeLast('.', current.name))
        }
        AlertDialog(
            onDismissRequest = { renameOpen = false },
            title = { Text(stringResource(R.string.rename_title)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.rename_hint)) },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        renameOpen = false
                        onRename(current, input)
                    },
                ) {
                    Text(stringResource(R.string.rename_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { renameOpen = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    albumAction?.let { action ->
        AlertDialog(
            onDismissRequest = { albumAction = null },
            title = {
                Text(
                    stringResource(
                        if (action == AlbumAction.Copy) {
                            R.string.viewer_copy_to_album
                        } else {
                            R.string.viewer_move_to_album
                        },
                    ),
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    albumOptions.forEach { folder ->
                        TextButton(
                            onClick = {
                                albumAction = null
                                if (action == AlbumAction.Copy) {
                                    onCopyToAlbum(current, folder)
                                } else {
                                    onMoveToAlbum(current, folder)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(folder.ifBlank { stringResource(R.string.folders_root) })
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { albumAction = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private enum class AlbumAction { Copy, Move }

@Composable
private fun ViewerAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

@Composable
private fun VideoPage(
    photo: ScannedPhoto,
    onInfo: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val openFailed = stringResource(R.string.video_open_failed)
    var errorMessage by remember(photo.uri) { mutableStateOf<String?>(null) }
    var positionMs by remember(photo.uri) { mutableLongStateOf(0L) }
    var durationMs by remember(photo.uri) { mutableLongStateOf(photo.durationMs ?: 0L) }
    var playing by remember(photo.uri) { mutableStateOf(true) }
    var dragging by remember(photo.uri) { mutableStateOf(false) }
    var dragValue by remember(photo.uri) { mutableFloatStateOf(0f) }
    var swipeY by remember(photo.uri) { mutableFloatStateOf(0f) }
    val player = remember(photo.uri) {
        ExoPlayer.Builder(context).build().apply {
            addListener(
                object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        errorMessage = error.cause?.message ?: error.message
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        playing = isPlaying
                    }
                },
            )
            setMediaItem(MediaItem.fromUri(photo.uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    LaunchedEffect(player) {
        while (true) {
            val duration = player.duration
            if (duration > 0) durationMs = duration
            if (!dragging) {
                positionMs = player.currentPosition.coerceAtLeast(0L)
            }
            withFrameNanos { }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(photo.uri) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (swipeY < -120f) {
                                onInfo()
                            } else if (swipeY > 160f) {
                                onDismiss()
                            }
                            swipeY = 0f
                        },
                        onVerticalDrag = { _, delta -> swipeY += delta },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val videoWidth = photo.width ?: 0
            val videoHeight = photo.height ?: 0
            val aspect = if (videoWidth > 0 && videoHeight > 0) {
                videoWidth.toFloat() / videoHeight
            } else {
                16f / 9f
            }
            val fittedWidth = if (maxWidth / aspect <= maxHeight) {
                maxWidth
            } else {
                maxHeight * aspect
            }
            val fittedHeight = fittedWidth / aspect
            if (errorMessage == null) {
                AndroidView(
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            this.player = player
                            useController = false
                        }
                    },
                    modifier = Modifier
                        .width(fittedWidth)
                        .height(fittedHeight),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.video_playback_failed),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    errorMessage?.let { detail ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = detail,
                            color = Color.White.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(photo.uri, photo.mimeType.ifBlank { "video/*" })
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            try {
                                context.startActivity(intent)
                            } catch (error: ActivityNotFoundException) {
                                Toast.makeText(context, openFailed, Toast.LENGTH_SHORT).show()
                            }
                        },
                    ) {
                        Text(stringResource(R.string.video_open_external))
                    }
                }
            }
        }
        if (errorMessage == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = formatPlayerTime(positionMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                )
                val duration = durationMs.coerceAtLeast(1L).toFloat()
                val sliderState = remember(duration) {
                    SliderState(value = 0f, trackRange = 0f..duration)
                }
                SideEffect {
                    sliderState.value = (if (dragging) {
                        dragValue
                    } else {
                        positionMs.toFloat()
                    }).coerceIn(0f, duration)
                }
                Slider(
                    state = sliderState,
                    onValueChange = {
                        dragging = true
                        dragValue = it
                    },
                    onValueChangeFinished = {
                        player.seekTo(dragValue.toLong())
                        positionMs = dragValue.toLong()
                        dragging = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                    ),
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                    },
                    track = { trackState ->
                        val progress = (trackState.value / duration).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.3f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .background(Color.White),
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatPlayerTime(durationMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                )
                IconButton(
                    onClick = {
                        if (player.isPlaying) {
                            player.pause()
                        } else {
                            if (player.playbackState == Player.STATE_ENDED) {
                                player.seekTo(0L)
                                positionMs = 0L
                            }
                            player.play()
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (playing) {
                            Icons.Default.Pause
                        } else {
                            Icons.Default.PlayArrow
                        },
                        contentDescription = stringResource(
                            if (playing) R.string.viewer_pause else R.string.viewer_play,
                        ),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

private fun formatPlayerTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

@Composable
private fun PhotoInfoScreen(
    photo: ScannedPhoto,
    event: EventEntity? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val date = Instant.ofEpochMilli(photo.displayTime).atZone(ZoneId.systemDefault())
    val title = photo.name.substringBeforeLast('.', photo.name)
    val format = photo.name.substringAfterLast('.', "").uppercase(Locale.US)
    val resolution = if (photo.width != null && photo.height != null) {
        val megapixels = (photo.width.toLong() * photo.height) / 1_000_000.0
        "${photo.width} × ${photo.height} · ${String.format(Locale.US, "%.0f", megapixels)} MP"
    } else {
        null
    }
    val dateText = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    val size = android.text.format.Formatter.formatShortFileSize(context, photo.size)
    val weekday = date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
    val owner = photo.camera?.takeIf { it.isNotBlank() }
    val address = listOfNotNull(
        photo.city?.takeIf { it.isNotBlank() },
        photo.region?.takeIf { it.isNotBlank() },
        photo.country?.takeIf { it.isNotBlank() },
    ).distinct().joinToString(", ")
    val latitude = photo.latitude
    val longitude = photo.longitude
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.info_title),
            style = MaterialTheme.typography.titleLarge,
        )
        InfoRow(stringResource(R.string.info_title_row), title)
        InfoRow(stringResource(R.string.info_date), dateText)
        resolution?.let { InfoRow(stringResource(R.string.info_resolution), it) }
        photo.durationMs?.takeIf { it > 0 }?.let {
            InfoRow(stringResource(R.string.info_duration), formatVideoDuration(it))
        }
        InfoRow(stringResource(R.string.info_size), size)
        InfoRow(stringResource(R.string.info_uri), photo.uri.toString(), maxLines = 2)
        InfoRow(stringResource(R.string.info_path), photo.relPath)
        InfoRow(
            stringResource(R.string.info_owner),
            owner ?: stringResource(R.string.info_owner_camera),
        )
        event?.let {
            InfoRow(stringResource(R.string.info_event), it.name)
            InfoRow(
                stringResource(R.string.info_event_kind),
                stringResource(EventKind.fromId(it.kind).label),
            )
            it.startedOn?.takeIf { value -> value.isNotBlank() }?.let { value ->
                InfoRow(stringResource(R.string.event_started_on), value)
            }
            it.endedOn?.takeIf { value -> value.isNotBlank() }?.let { value ->
                InfoRow(stringResource(R.string.event_ended_on), value)
            }
            it.note?.takeIf { value -> value.isNotBlank() }?.let { value ->
                InfoRow(stringResource(R.string.event_note), value)
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (format.isNotBlank()) InfoChip(format)
            owner?.let { InfoChip(it, Icons.Default.PhotoCamera) }
            photo.lens?.takeIf { it.isNotBlank() }?.let {
                InfoChip(it, Icons.Default.PhotoCamera)
            }
            InfoChip(dateText.substringBefore(' '), Icons.Default.CalendarMonth)
            InfoChip(weekday, Icons.Default.CalendarMonth)
        }

        if (latitude != null && longitude != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = stringResource(R.string.drawer_places),
                style = MaterialTheme.typography.titleMedium,
            )
            LocationCard(
                latitude = latitude,
                longitude = longitude,
                address = address,
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, maxLines: Int = Int.MAX_VALUE) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            modifier = Modifier.width(84.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InfoChip(text: String, icon: ImageVector? = null) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LocationCard(
    latitude: Double,
    longitude: Double,
    address: String,
) {
    val context = LocalContext.current
    val mapUnavailable = stringResource(R.string.map_unavailable)
    val coordinates = formatCoordinates(latitude, longitude)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = address.ifBlank { coordinates },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (address.isNotBlank()) {
                        Text(
                            text = coordinates,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            FilledTonalButton(
                onClick = {
                    if (!openInMap(context, latitude, longitude)) {
                        Toast.makeText(context, mapUnavailable, Toast.LENGTH_SHORT).show()
                    }
                },
            ) {
                Icon(
                    imageVector = Icons.Default.Map,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.info_open_map))
            }
        }
    }
}

private fun formatCoordinates(latitude: Double, longitude: Double): String {
    fun dms(value: Double, positive: String, negative: String): String {
        val absolute = kotlin.math.abs(value)
        val degrees = absolute.toInt()
        val minutesFull = (absolute - degrees) * 60
        val minutes = minutesFull.toInt()
        val seconds = (minutesFull - minutes) * 60
        val direction = if (value >= 0) positive else negative
        return String.format(
            Locale.US,
            "%d°%02d'%05.2f\"%s",
            degrees,
            minutes,
            seconds,
            direction,
        )
    }
    return "${dms(latitude, "N", "S")} ${dms(longitude, "E", "W")}"
}

private fun formatVideoDuration(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

@Composable
private fun SubsamplingImage(photo: ScannedPhoto) {
    AndroidView(
        factory = { context ->
            android.util.Log.d(
                "Gallery",
                "subsampling: ${photo.name} (${photo.width}x${photo.height})",
            )
            SubsamplingScaleImageView(context).apply {
                setImage(ImageSource.uri(photo.uri))
                setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE)
                setDoubleTapZoomScale(2f)
                setPanLimit(SubsamplingScaleImageView.PAN_LIMIT_INSIDE)
            }
        },
        modifier = Modifier.fillMaxSize(),
    )
}

private fun isHuge(photo: ScannedPhoto): Boolean {
    val pixels = (photo.width ?: 0).toLong() * (photo.height ?: 0)
    return pixels > 20_000_000L || photo.size > 15L * 1024 * 1024
}

@Composable
private fun ZoomableImage(
    photo: ScannedPhoto,
    imageLoader: ImageLoader,
    onDismiss: (() -> Unit)? = null,
    onInfo: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var dragSettleJob by remember(photo.uri) { mutableStateOf<Job?>(null) }
    var scale by remember(photo.uri) { mutableFloatStateOf(1f) }
    var offset by remember(photo.uri) { mutableStateOf(Offset.Zero) }
    var dragY by remember(photo.uri) { mutableFloatStateOf(0f) }
    var dragUp by remember(photo.uri) { mutableFloatStateOf(0f) }
    var infoHandled by remember(photo.uri) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(photo.uri) {
                val infoTrigger = viewConfiguration.touchSlop * 2f
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var axis = 0 // 0 未定，1 横向（交给 pager），2 纵向（大图手势）
                    var pinchSeen = false
                    var totalX = 0f
                    var totalY = 0f
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed == 0) break
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (pressed >= 2 || zoom != 1f) {
                            pinchSeen = true
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offset += pan
                                dragY = 0f
                                dragUp = 0f
                            }
                            event.changes.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                            continue
                        }
                        if (pinchSeen) {
                            if (scale > 1f) {
                                offset += pan
                                event.changes.forEach { change ->
                                    if (change.position != change.previousPosition) {
                                        change.consume()
                                    }
                                }
                            }
                            continue
                        }
                        totalX += pan.x
                        totalY += pan.y
                        if (axis == 0) {
                            if (abs(totalX) > viewConfiguration.touchSlop ||
                                abs(totalY) > viewConfiguration.touchSlop
                            ) {
                                axis = if (abs(totalX) > abs(totalY)) 1 else 2
                            }
                        }
                        if (axis == 2) {
                            if (pan.y >= 0f) {
                                dragSettleJob?.cancel()
                                dragUp = 0f
                                dragY = (dragY + pan.y).coerceAtLeast(0f)
                            } else {
                                dragUp = (dragUp - pan.y).coerceAtLeast(0f)
                                if (!infoHandled && dragUp > infoTrigger) {
                                    infoHandled = true
                                    onInfo?.invoke()
                                }
                            }
                            event.changes.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                        }
                    } while (true)

                    if (dragY > 0f) {
                        dragSettleJob?.cancel()
                        dragSettleJob = scope.launch {
                            if (dragY > 140f) {
                                dragY = 0f
                                onDismiss?.invoke()
                            } else {
                                animate(
                                    initialValue = dragY,
                                    targetValue = 0f,
                                    animationSpec = tween<Float>(180),
                                ) { value, _ -> dragY = value }
                            }
                        }
                    }
                    dragUp = 0f
                    infoHandled = false
                }
            }
            .pointerInput(photo.uri) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    },
                )
            },
    ) {
        AsyncImage(
            model = photo.uri,
            imageLoader = imageLoader,
            contentDescription = photo.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y + dragY,
                ),
        )
    }
}

@Composable
private fun VideoPlayer(uri: Uri, mimeType: String) {
    val context = LocalContext.current
    val openFailed = stringResource(R.string.video_open_failed)
    var errorMessage by remember(uri) { mutableStateOf<String?>(null) }
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            addListener(
                object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        errorMessage = error.cause?.message ?: error.message
                    }
                },
            )
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        if (errorMessage == null) {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = true
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.video_playback_failed),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
                errorMessage?.let { detail ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = detail,
                        color = Color.White.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                    )
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, mimeType.ifBlank { "video/*" })
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        try {
                            context.startActivity(intent)
                        } catch (error: ActivityNotFoundException) {
                            Toast.makeText(context, openFailed, Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text(stringResource(R.string.video_open_external))
                }
            }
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

private fun sharePhotos(context: Context, photos: List<ScannedPhoto>) {
    if (photos.isEmpty()) return
    if (photos.size == 1) {
        sharePhoto(context, photos.first())
        return
    }
    val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "*/*"
        putParcelableArrayListExtra(
            Intent.EXTRA_STREAM,
            ArrayList(photos.map { it.uri }),
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
}

@Preview(showBackground = true)
@Composable
private fun GalleryAppPreview() {
    GalleryTheme {
        GalleryApp()
    }
}

package io.github.shaoxianshi.gallery.ui.gallery

import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.ScanService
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
import io.github.shaoxianshi.gallery.core.data.saf.DesktopEventSync
import io.github.shaoxianshi.gallery.core.data.saf.DesktopIndexSync
import io.github.shaoxianshi.gallery.core.data.saf.SafPhotoScanner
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
import io.github.shaoxianshi.gallery.ui.components.GalleryDrawerAction
import io.github.shaoxianshi.gallery.ui.components.GalleryShell
import io.github.shaoxianshi.gallery.ui.components.GalleryDrawerHost
import io.github.shaoxianshi.gallery.ui.components.GalleryDrawerModel
import io.github.shaoxianshi.gallery.ui.screens.FoldersScreen
import io.github.shaoxianshi.gallery.ui.screens.PhotosScreen
import io.github.shaoxianshi.gallery.ui.screens.PhotoViewer
import io.github.shaoxianshi.gallery.ui.share.sharePhoto
import io.github.shaoxianshi.gallery.ui.share.sharePhotos
import io.github.shaoxianshi.gallery.ui.dialogs.EventEditorDialog
import io.github.shaoxianshi.gallery.ui.dialogs.AssignEventDialog
import io.github.shaoxianshi.gallery.ui.dialogs.DeleteConfirmDialog
import io.github.shaoxianshi.gallery.ui.dialogs.EditEventsDialog
import io.github.shaoxianshi.gallery.ui.dialogs.EditSingleEventDialog
import io.github.shaoxianshi.gallery.ui.dialogs.GridColumnsDialog
import io.github.shaoxianshi.gallery.ui.dialogs.NewEventDialog
import io.github.shaoxianshi.gallery.ui.dialogs.SettingsOverlay
import io.github.shaoxianshi.gallery.ui.dialogs.SortDialog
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

@Composable
fun GalleryApp() {
    val nav = GalleryNavigationState.remember()
    var startupNavApplied by rememberSaveable { mutableStateOf(false) }
    var navConfigLoaded by remember { mutableStateOf(false) }
    var libraryUri by remember { mutableStateOf("") }
    var navConfig by remember { mutableStateOf(NavigationConfig()) }
    var showSettings by remember { mutableStateOf(false) }
    var probe by remember { mutableStateOf<LibraryProbe?>(null) }
    var photos by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var folderCount by remember { mutableIntStateOf(0) }
    var scanning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var viewerPhotos by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var deleteRequest by remember { mutableStateOf<DeleteRequest?>(null) }
    var pendingTrash by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    val photosGridState = rememberLazyGridState()
    val groupGridState = rememberLazyGridState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var pendingPermissionDelete by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var lastScanAt by remember { mutableStateOf(0L) }
    var viewerInitialInfo by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showGridDialog by remember { mutableStateOf(false) }
    fun pushCurrentLevel() {
        nav.pushLevel(nav.currentLevel(photosGridState, groupGridState, navConfig))
    }
    var events by remember { mutableStateOf<List<EventEntity>>(emptyList()) }
    var showNewEvent by remember { mutableStateOf(false) }
    var showEditEvents by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<EventEntity?>(null) }
    var assignEventRequest by remember { mutableStateOf<List<ScannedPhoto>?>(null) }
    var pendingEventGroup by remember { mutableStateOf<Pair<GroupMode, String>?>(null) }
    var pendingEventGroups by remember {
        mutableStateOf<List<Pair<GroupMode, String>>>(emptyList())
    }
    var eventNamePrefill by remember { mutableStateOf("") }
    val page = nav.page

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
            nav.pageName = first.page.name
            first.group?.let { nav.groupIndex = it.ordinal }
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
            val eventStatus = withContext(Dispatchers.IO) {
                DesktopEventSync.import(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                )
            }
            if (eventStatus.ok) {
                events = withContext(Dispatchers.IO) { photoDao.events() }
            }
            val indexStatus = withContext(Dispatchers.IO) {
                DesktopIndexSync.import(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                )
            }
            if (!indexStatus.ok) {
                android.util.Log.w("Gallery", "desktop index: ${indexStatus.error}")
            }
            val stored = withContext(Dispatchers.IO) {
                photoDao.all().associateBy { it.uri }
            }
            photos = photos.map { it.withStored(stored[it.uri.toString()]) }
        }
    }

    LaunchedEffect(libraryUri) {
        scanError = null
        nav.folderFilter = null
        nav.dateFilter = null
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
        page == Page.Photos && nav.levelStack.any { it.pageName == Page.Calendar.name } ->
            NavigationConfig.CALENDAR
        page == Page.Photos -> NavItem.entries.firstOrNull {
            it.group == GroupMode.entries[nav.groupIndex] && it.key in navConfig.tabs
        }?.key

        else -> null
    }
    // 返回键按层级栈走：照片多选 → 分组多选 → 分组内部 → 其他页面。
    BackHandler(
        enabled = nav.selectedPaths.isNotEmpty() ||
            nav.selectedGroupKeys.isNotEmpty() ||
            nav.levelStack.isNotEmpty() ||
            nav.selectedGroupKey != null ||
            nav.returnToCalendarOnBack ||
            page != Page.Photos,
    ) {
        when {
            nav.selectedPaths.isNotEmpty() -> nav.selectedPaths = emptySet()
            nav.selectedGroupKeys.isNotEmpty() -> nav.selectedGroupKeys = emptySet()
            nav.levelStack.isNotEmpty() -> nav.popLevel()
            nav.selectedGroupKey != null -> {
                nav.selectedGroupModeName = null
                nav.selectedGroupKey = null
                nav.folderFilter = null
                nav.dateFilter = null
                nav.eventFilterName = null
                nav.facetFilterModeName = null
                nav.facetFilterKey = null
                nav.placeOnly = false
                nav.kindFilter = MediaKind.All
            }

            nav.returnToCalendarOnBack -> {
                nav.folderFilter = null
                nav.dateFilter = null
                nav.eventFilterName = null
                nav.facetFilterModeName = null
                nav.facetFilterKey = null
                nav.placeOnly = false
                nav.kindFilter = MediaKind.All
                nav.returnToCalendarOnBack = false
                nav.pageName = Page.Calendar.name
            }

            else -> nav.pageName = Page.Photos.name
        }
    }

    val scanController = remember(context, photoDao) {
        LibraryScanController(
            context = context,
            scope = scope,
            photoDao = photoDao,
            libraryUri = { libraryUri },
            scanning = { scanning },
            photos = { photos },
            onScanning = { scanning = it },
            onError = { scanError = it },
            onPhotos = { photos = it },
            onFolderCount = { folderCount = it },
            onLastScan = { lastScanAt = it },
            onEvents = { events = it },
        )
    }
    val startScanInternal: () -> Unit = { scanController.start() }

    val startScan = rememberLibraryScanStarter(context, scanController::start)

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
            nav.sortIndex = when (facet) {
                "name" -> 0
                "captured" -> 1
                "size" -> 2
                "camera" -> 3
                "lens" -> 4
                "format" -> 5
                "place" -> 6
                "added" -> 7
                else -> nav.sortIndex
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
            nav.groupIndex = when (facet) {
                "" -> 0
                "date" -> 1
                "folder" -> 2
                "camera" -> 3
                "lens" -> 4
                "format" -> 5
                "place" -> 6
                "region" -> 7
                "event" -> 8
                else -> nav.groupIndex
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
        nav.sortIndex,
        nav.groupIndex,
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
                    sortDescending = navConfig.sortDescendingFor(GroupMode.entries[nav.groupIndex]),
                    sortDirections = navConfig.sortDirections.entries.joinToString(";") {
                        (mode, descending) -> "$mode=$descending"
                    },
                    sortFacet = when (PhotoSort.entries[nav.sortIndex]) {
                        PhotoSort.Name -> "name"
                        PhotoSort.Date -> "captured"
                        PhotoSort.Size -> "size"
                        PhotoSort.Camera -> "camera"
                        PhotoSort.Lens -> "lens"
                        PhotoSort.Format -> "format"
                        PhotoSort.Place -> "place"
                        PhotoSort.Added -> "added"
                    },
                    groupFacet = when (GroupMode.entries[nav.groupIndex]) {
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
                        navConfig.groupLayoutFor(GroupMode.entries[nav.groupIndex]) == GroupLayout.Groups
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

    val deleteActions = remember(context, photoDao) {
        DeleteActions(
            context = context,
            scope = scope,
            photoDao = photoDao,
            libraryUri = { libraryUri },
            photos = { photos },
            viewerPhotos = { viewerPhotos },
            onPhotos = { photos = it },
            onViewerPhotos = { viewerPhotos = it },
            onViewerClosed = { viewerIndex = null },
            onPrepared = { deleteRequest = it },
        )
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val items = pendingPermissionDelete
        pendingPermissionDelete = emptyList()
        deleteActions.prepare(items)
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
            deleteActions.prepare(items)
        } else {
            pendingPermissionDelete = items
            mediaPermissionLauncher.launch(permissions)
        }
    }

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val items = pendingTrash
        pendingTrash = emptyList()
        if (result.resultCode == Activity.RESULT_OK) {
            deleteActions.finishTrash(items)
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

    val photoActions = remember(context, photoDao) {
        PhotoWriteActions(
            context = context,
            scope = scope,
            photoDao = photoDao,
            libraryUri = { libraryUri },
            photos = { photos },
            viewerPhotos = { viewerPhotos },
            onPhotos = { photos = it },
            onViewerPhotos = { viewerPhotos = it },
            onViewerClosed = { viewerIndex = null },
            onScan = startScan,
            onToast = { toast(it) },
        )
    }
    val toggleFavorite: (ScannedPhoto) -> Unit = photoActions::toggleFavorite
    val renamePhoto: (ScannedPhoto, String) -> Unit = photoActions::rename
    val copyToAlbum: (ScannedPhoto, String) -> Unit = photoActions::copyToAlbum
    val moveToAlbum: (ScannedPhoto, String) -> Unit = photoActions::moveToAlbum
    fun moveManyToAlbum(items: List<ScannedPhoto>, folder: String) {
        photoActions.moveMany(items, folder)
    }

    val albumOptions = remember(photos) {
        photos.map { it.folder }.distinct().sorted()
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

    val eventActions = remember(context, photoDao) {
        EventActions(
            context = context,
            scope = scope,
            photoDao = photoDao,
            libraryUri = { libraryUri },
            photos = { photos },
            viewerPhotos = { viewerPhotos },
            onPhotos = { photos = it },
            onViewerPhotos = { viewerPhotos = it },
            onEvents = { events = it },
            onToast = { toast(it) },
        )
    }

    fun clearGroupFilter() {
        nav.selectedGroupModeName = null
        nav.selectedGroupKey = null
        nav.selectedGroupKeys = emptySet()
        nav.folderFilter = null
        nav.dateFilter = null
        nav.eventFilterName = null
        nav.facetFilterModeName = null
        nav.facetFilterKey = null
        nav.placeOnly = false
        nav.kindFilter = MediaKind.All
        nav.returnToCalendarOnBack = false
    }

    // 只在配置首次加载完成时校正一次。之后用户可能故意从抽屉打开“所有媒体/图像/视频”，
    // 这些视图的分组模式不一定在底栏里，不能每次状态变化都把用户拽回第一个 tab。
    LaunchedEffect(navConfigLoaded) {
        if (!navConfigLoaded) return@LaunchedEffect
        if (page == Page.Photos && navItems.isNotEmpty() && !nav.temporaryLevel) {
            val current = GroupMode.entries[nav.groupIndex]
            if (navItems.none { it.group == current }) {
                nav.selectNavItem(navItems.first())
            }
        }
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
        eventActions.setCover(event, cover.uri.toString())
    }

    fun clearLibrary() {
        libraryUri = ""
        probe = null
        photos = emptyList()
        folderCount = 0
        nav.folderFilter = null
        nav.dateFilter = null
        nav.favoriteOnly = false
        lastScanAt = 0L
        scope.launch {
            photoDao.clear()
            AppSettings.saveLibraryUri(context, "")
            AppSettings.saveLastScan(context, 0L)
        }
    }


    fun openDrawer() {
        scope.launch { drawerState.open() }
    }

    fun closeDrawer() {
        scope.launch { drawerState.close() }
    }

    fun handleDrawerAction(action: GalleryDrawerAction) {
        when (action) {
            GalleryDrawerAction.ToggleGroupLayout -> navConfig = nav.toggledGroupLayout(navConfig)
            GalleryDrawerAction.Sort -> showSortDialog = true
            GalleryDrawerAction.GridColumns -> showGridDialog = true
            GalleryDrawerAction.ClearFilters -> nav.clearFiltersOrPop()
            GalleryDrawerAction.Rescan -> startScan()
            GalleryDrawerAction.Pick -> picker.launch(null)
            GalleryDrawerAction.ClearLibrary -> clearLibrary()
            GalleryDrawerAction.Settings -> showSettings = true
            GalleryDrawerAction.AllMedia -> nav.openAllMedia()
            GalleryDrawerAction.Recent -> nav.openRecent()
            GalleryDrawerAction.Images -> nav.openImages()
            GalleryDrawerAction.Videos -> nav.openVideos()
            GalleryDrawerAction.Search -> nav.openSearch()
            GalleryDrawerAction.Favorites -> nav.openFavorites()
            GalleryDrawerAction.NewEvent -> {
                eventNamePrefill = ""
                pendingEventGroup = null
                assignEventRequest = null
                showNewEvent = true
            }
            GalleryDrawerAction.EditEvents -> showEditEvents = true
        }
    }
    val drawerContent: @Composable () -> Unit = {
        GalleryDrawerHost(
            model = GalleryDrawerModel(
                selected = nav.drawerEntry,
                libraryName = probe?.displayName.orEmpty(),
                photoCount = photos.size,
                imageCount = photos.count { !it.isVideo },
                videoCount = photos.count { it.isVideo },
                albumCount = folderCount,
                eventCount = events.size,
                favoriteCount = photos.count { it.favorite },
                groupLayout = navConfig.groupLayoutFor(GroupMode.entries[nav.groupIndex]),
            ),
            onClose = { closeDrawer() },
            onAction = ::handleDrawerAction,
        )
    }

    GalleryShell(
        drawerState = drawerState,
        drawerContent = drawerContent,
        navItems = navItems,
        selectedNavKey = selectedNavKey,
        onSelectNav = { nav.selectNavItem(it) },
    ) { padding ->
        GalleryPageRouter(
            state = GalleryPageState(
                page = page,
                libraryUri = libraryUri,
                probe = probe,
                photos = photos,
                events = events,
                selected = nav.selectedPaths,
                selectedGroups = nav.selectedGroupKeys,
                folderFilter = nav.folderFilter,
                dateFilter = nav.dateFilter,
                kindFilter = nav.kindFilter,
                placeOnly = nav.placeOnly,
                favoriteOnly = nav.favoriteOnly,
                eventFilterName = nav.eventFilterName,
                facetFilterMode = nav.facetFilterModeName?.let { GroupMode.valueOf(it) },
                facetFilterKey = nav.facetFilterKey,
                sortMode = PhotoSort.entries[nav.sortIndex],
                sortDescending = navConfig.sortDescendingFor(GroupMode.entries[nav.groupIndex]),
                groupColumns = navConfig.groupColumns,
                groupMode = GroupMode.entries[nav.groupIndex],
                groupLayout = navConfig.groupLayoutFor(GroupMode.entries[nav.groupIndex]),
                selectedGroupMode = nav.selectedGroupModeName?.let { GroupMode.valueOf(it) },
                selectedGroupKey = nav.selectedGroupKey,
                gridColumns = navConfig.gridColumns,
                gridState = photosGridState,
                groupGridState = groupGridState,
                pendingScroll = nav.pendingScroll,
                scanning = scanning,
                scanError = scanError,
                imageLoader = imageLoader,
                albumOptions = albumOptions,
                searchAllLibrary = navConfig.searchAllLibrary,
                ftsSearch = ftsSearch,
            ),
            actions = GalleryPageActions(
                onSelectedChange = { nav.selectedPaths = it },
                onSelectedGroupsChange = { nav.selectedGroupKeys = it },
                onSelectSort = { nav.sortIndex = PhotoSort.entries.indexOf(it) },
                onSortDescendingChange = {
                    navConfig = navConfig.withSortDescending(GroupMode.entries[nav.groupIndex], it)
                },
                onGroupColumnsChange = {
                    navConfig = navConfig.copy(groupColumns = it).normalized()
                },
                onSelectGroup = { nav.groupIndex = GroupMode.entries.indexOf(it) },
                onToggleGroupLayout = { navConfig = nav.toggledGroupLayout(navConfig) },
                onGridColumnsChange = {
                    navConfig = navConfig.copy(gridColumns = it).normalized()
                },
                onPendingScrollConsumed = { nav.pendingScroll = null },
                onOpenDrawer = { openDrawer() },
                onOpenSearch = {
                    pushCurrentLevel()
                    nav.pageName = Page.Search.name
                },
                onPick = { picker.launch(null) },
                onClearFilters = { nav.clearFiltersOrPop() },
                onOpenGroup = { mode, key -> nav.openGroup(mode, key) { pushCurrentLevel() } },
                onEditEventGroup = { mode, key -> editEventForGroup(mode, key) },
                onSetEventCoverGroup = { mode, key -> setCoverForGroup(mode, key) },
                onEditEventGroups = { mode, keys -> editEventForGroups(mode, keys) },
                onSetEventCover = { event, uri -> eventActions.setCover(event, uri) },
                onBackToGroups = {
                    if (!nav.popLevel()) nav.clearGroupFilter()
                },
                onOpenPhoto = { list, index ->
                    nav.selectedPaths = emptySet()
                    viewerPhotos = list
                    viewerIndex = index
                    viewerInitialInfo = false
                },
                onShowInfo = { photo ->
                    viewerPhotos = listOf(photo) + photos.filterNot {
                        it.relPath == photo.relPath
                    }
                    viewerIndex = 0
                    viewerInitialInfo = true
                },
                onShareMany = shareMany,
                onDeleteMany = { items -> requestDelete(items) },
                onAssignEvent = { items -> assignEventRequest = items },
                onMoveMany = { items, folder -> moveManyToAlbum(items, folder) },
                onScan = startScan,
                onOpenFolder = { folder ->
                    pushCurrentLevel()
                    nav.folderFilter = folder
                    nav.dateFilter = null
                    nav.pageName = Page.Photos.name
                },
                onOpenDay = { day -> nav.openCalendarDay(day) { pushCurrentLevel() } },
                onExitCalendar = {
                    nav.levelStack = emptyList()
                    nav.pageName = Page.Photos.name
                },
            ),
            contentPadding = padding,
        )
    }
    if (showSortDialog) {
        SortDialog(
            sortMode = PhotoSort.entries[nav.sortIndex],
            descending = navConfig.sortDescendingFor(GroupMode.entries[nav.groupIndex]),
            onSelectSort = { nav.sortIndex = it.ordinal },
            onDescendingChange = { navConfig = navConfig.withSortDescending(GroupMode.entries[nav.groupIndex], it) },
            onDismiss = { showSortDialog = false },
        )
    }

    if (showGridDialog) {
        GridColumnsDialog(
            columns = navConfig.gridColumns,
            onColumnsChange = {
                navConfig = navConfig.copy(gridColumns = it).normalized()
            },
            onDismiss = { showGridDialog = false },
        )
    }

    if (showSettings) {
        SettingsOverlay(
            libraryUri = libraryUri,
            libraryName = probe?.displayName.orEmpty(),
            config = navConfig,
            onConfigChange = { navConfig = it },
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
            onDismiss = { showSettings = false },
        )
    }

    deleteRequest?.let { request ->
        DeleteConfirmDialog(
            photoCount = request.photos.size,
            usesTrash = request.trashIntent != null,
            onConfirm = {
                val items = request.photos
                val sender = request.trashIntent
                deleteRequest = null
                if (sender != null) {
                    pendingTrash = items
                    trashLauncher.launch(IntentSenderRequest.Builder(sender).build())
                } else {
                    deleteActions.permanentDelete(items)
                }
            },
            onDismiss = { deleteRequest = null },
        )
    }

    if (showNewEvent) {
        val targets = remember(showNewEvent) { currentEventTargets() }
        NewEventDialog(
            targets = targets,
            titlePrefill = eventNamePrefill,
            onDismiss = {
                showNewEvent = false
                pendingEventGroup = null
                pendingEventGroups = emptyList()
                assignEventRequest = null
            },
            onSave = { draft ->
                showNewEvent = false
                eventActions.create(draft, targets) {
                    assignEventRequest = null
                    pendingEventGroup = null
                    pendingEventGroups = emptyList()
                }
            },
        )
    }

    if (showEditEvents) {
        EditEventsDialog(
            events = events,
            onEdit = { event ->
                showEditEvents = false
                editingEvent = event
            },
            onDelete = eventActions::delete,
            onDismiss = { showEditEvents = false },
        )
    }

    editingEvent?.let { event ->
        EditSingleEventDialog(
            event = event,
            onDismiss = { editingEvent = null },
            onSave = { draft ->
                editingEvent = null
                eventActions.update(event, draft)
            },
        )
    }

    assignEventRequest?.takeIf { !showNewEvent }?.let { targets ->
        AssignEventDialog(
            events = events,
            onAssign = { event ->
                eventActions.assign(targets, event) { assignEventRequest = null }
            },
            onNewEvent = {
                eventNamePrefill = ""
                pendingEventGroup = null
                showNewEvent = true
            },
            onDismiss = { assignEventRequest = null },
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

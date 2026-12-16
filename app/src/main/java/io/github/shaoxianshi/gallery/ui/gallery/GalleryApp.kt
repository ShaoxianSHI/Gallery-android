package io.github.shaoxianshi.gallery.ui.gallery

import io.github.shaoxianshi.gallery.R
import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateViewModelFactory
import androidx.savedstate.SavedStateRegistryOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import coil3.ImageLoader
import coil3.video.VideoFrameDecoder
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.SafLibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.DesktopEventSync
import io.github.shaoxianshi.gallery.core.data.saf.DesktopIndexSync
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.SafFolders
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.calendar.CalendarLauncher
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.events.MovieLinks
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.index.GalleryDatabase
import io.github.shaoxianshi.gallery.core.data.index.allWithEvents
import io.github.shaoxianshi.gallery.core.data.index.toScannedPhoto
import io.github.shaoxianshi.gallery.core.data.index.withEventBindings
import io.github.shaoxianshi.gallery.core.data.index.withStored
import io.github.shaoxianshi.gallery.ui.gallery.DeleteRequest
import io.github.shaoxianshi.gallery.ui.gallery.GroupLayout
import io.github.shaoxianshi.gallery.ui.gallery.GroupMode
import io.github.shaoxianshi.gallery.ui.gallery.MediaKind
import io.github.shaoxianshi.gallery.ui.gallery.NavItem
import io.github.shaoxianshi.gallery.ui.gallery.Page
import io.github.shaoxianshi.gallery.ui.gallery.PhotoSort
import io.github.shaoxianshi.gallery.ui.gallery.parseSortDirections
import io.github.shaoxianshi.gallery.ui.gallery.photoMatchesGroup
import io.github.shaoxianshi.gallery.core.data.saf.persistPermission
import io.github.shaoxianshi.gallery.ui.components.GalleryDrawerAction
import io.github.shaoxianshi.gallery.ui.components.GalleryShell
import io.github.shaoxianshi.gallery.ui.components.GalleryDrawerHost
import io.github.shaoxianshi.gallery.ui.components.GalleryDrawerModel
import io.github.shaoxianshi.gallery.ui.share.sharePhoto
import io.github.shaoxianshi.gallery.ui.share.sharePhotos
import io.github.shaoxianshi.gallery.ui.dialogs.AlbumNameDialog
import io.github.shaoxianshi.gallery.ui.dialogs.DeleteConfirmDialog
import io.github.shaoxianshi.gallery.ui.dialogs.GridColumnsDialog
import io.github.shaoxianshi.gallery.ui.dialogs.PhotoRenameDialog
import io.github.shaoxianshi.gallery.ui.dialogs.SettingsOverlay
import io.github.shaoxianshi.gallery.ui.dialogs.SortDialog
import io.github.shaoxianshi.gallery.ui.screens.SlideshowLaunch
import io.github.shaoxianshi.gallery.ui.screens.SlideshowOverlay
import io.github.shaoxianshi.gallery.core.data.settings.ActionContext
import io.github.shaoxianshi.gallery.core.data.settings.AppSettings
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.ThemeStyle
import io.github.shaoxianshi.gallery.ui.theme.GalleryTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

private data class AlbumNameRequest(
    val isNew: Boolean,
    val folder: String,
    val initialName: String,
)

@Composable
fun GalleryApp() {
    val themeContext = LocalContext.current
    val themeScope = rememberCoroutineScope()
    var themeStyle by remember { mutableStateOf(ThemeStyle.Default) }
    LaunchedEffect(Unit) {
        themeStyle = AppSettings.loadThemeStyle(themeContext)
    }
    GalleryTheme(style = themeStyle) {
        GalleryAppContent(
            themeStyle = themeStyle,
            onThemeStyleChange = { style ->
                if (style != themeStyle) {
                    themeStyle = style
                    themeScope.launch {
                        AppSettings.saveThemeStyle(themeContext, style)
                    }
                }
            },
        )
    }
}

@Composable
private fun GalleryAppContent(
    themeStyle: ThemeStyle,
    onThemeStyleChange: (ThemeStyle) -> Unit,
) {
    val contextForVm = LocalContext.current
    val owner = contextForVm as ViewModelStoreOwner
    val vmFactory = SavedStateViewModelFactory(
        contextForVm.applicationContext as Application,
        owner as SavedStateRegistryOwner,
    )
    val vm = ViewModelProvider(owner, vmFactory)[GalleryViewModel::class.java]
    val libraryUri by vm.libraryUri.collectAsState()
    val libraryReady by vm.libraryReady.collectAsState()
    val probe by vm.probe.collectAsState()
    val photos by vm.photos.collectAsState()
    val events by vm.events.collectAsState()
    val folders by vm.folders.collectAsState()
    val folderCount by vm.folderCount.collectAsState()
    val scanning by vm.scanning.collectAsState()
    val scanError by vm.scanError.collectAsState()
    val lastScanAt by vm.lastScanAt.collectAsState()
    val viewerPhotos by vm.viewerPhotos.collectAsState()
    val viewerIndex by vm.viewerIndex.collectAsState()

    val nav = GalleryNavigationState.remember().also {
        // 多选集合由 ViewModel 的 SavedStateHandle 持有，旋转/进程恢复后仍在。
        it.selectedPaths = vm.selectedPaths
        it.selectedGroupKeys = vm.selectedGroupKeys
    }
    var startupNavApplied by rememberSaveable { mutableStateOf(false) }
    fun applyFirstNavigation(config: NavigationConfig) {
        val first = config.tabs.firstNotNullOfOrNull(NavItem::byKey) ?: NavItem.All
        nav.selectNavItem(first)
        nav.sortIndex = PhotoSort.Date.ordinal
        nav.pendingScroll = null
        startupNavApplied = true
    }
    var navConfigLoaded by remember { mutableStateOf(false) }
    // 启动阶段禁止写回：必须等 libraryUri 与 navConfig 都加载完，否则会把库级配置
    // 误写到应用级 NAV_TABS，表现为重装后底部导航被重置。
    var settingsStartupLoaded by remember { mutableStateOf(false) }
    var navConfig by remember { mutableStateOf(NavigationConfig()) }
    var showSettings by remember { mutableStateOf(false) }
    var slideshowLaunch by remember { mutableStateOf<SlideshowLaunch?>(null) }
    var deleteRequest by remember { mutableStateOf<DeleteRequest?>(null) }
    var pendingTrash by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    val photosGridState = rememberLazyGridState()
    val groupGridState = rememberLazyGridState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    fun resetPhotoGridScroll() {
        photosGridState.requestScrollToItem(0, 0)
    }
    fun resetGroupGridScroll() {
        groupGridState.requestScrollToItem(0, 0)
    }
    // 切换分组、换库等整页级变化：两块网格都回到顶部，并丢掉可能还没消费的恢复位置。
    fun resetAllGridScrolls() {
        resetPhotoGridScroll()
        resetGroupGridScroll()
        nav.pendingScroll = null
        vm.setPhotoScroll(0, 0)
        vm.setGroupScroll(0, 0)
    }

    // 多选与滚动位置写入 ViewModel 的 SavedStateHandle，进程被杀后仍可恢复。
    LaunchedEffect(Unit) {
        snapshotFlow { nav.selectedPaths }
            .distinctUntilChanged()
            .collect { vm.setSelectedPaths(it) }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { nav.selectedGroupKeys }
            .distinctUntilChanged()
            .collect { vm.setSelectedGroupKeys(it) }
    }
    LaunchedEffect(Unit) {
        snapshotFlow {
            photosGridState.firstVisibleItemIndex to photosGridState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            vm.setPhotoScroll(index, offset)
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow {
            groupGridState.firstVisibleItemIndex to groupGridState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            vm.setGroupScroll(index, offset)
        }
    }
    var scrollRestored by remember { mutableStateOf(false) }
    LaunchedEffect(photos.size) {
        if (scrollRestored || photos.isEmpty()) return@LaunchedEffect
        if (vm.photoScrollIndex > 0) {
            photosGridState.scrollToItem(vm.photoScrollIndex, vm.photoScrollOffset)
        }
        if (vm.groupScrollIndex > 0) {
            groupGridState.scrollToItem(vm.groupScrollIndex, vm.groupScrollOffset)
        }
        scrollRestored = true
    }

    var pendingPermissionDelete by remember { mutableStateOf<List<ScannedPhoto>>(emptyList()) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showGridDialog by remember { mutableStateOf(false) }
    var albumDialog by remember { mutableStateOf<AlbumNameRequest?>(null) }
    var renamePhotoRequest by remember { mutableStateOf<ScannedPhoto?>(null) }
    fun pushCurrentLevel() {
        nav.pushLevel(nav.currentLevel(photosGridState, groupGridState, navConfig))
    }
    var showNewEvent by remember { mutableStateOf(false) }
    var newEventKind by remember { mutableStateOf(EventKind.Trip) }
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
            vm.setLibraryReady(false)
            vm.setLibraryUri(uri.toString())
            vm.setPhotos(emptyList())
            vm.setEvents(emptyList())
            vm.setLastScanAt(0L)
            resetAllGridScrolls()
            navConfigLoaded = false
            scope.launch {
                navConfig = AppSettings.loadLibraryNavigation(context, uri.toString())
                    ?: NavigationConfig()
                navConfigLoaded = true
                photoDao.resetLibrary()
                AppSettings.saveLibraryUri(context, uri.toString())
                AppSettings.saveLastScan(context, 0L)
                AppSettings.saveAlbumFolders(context, emptyList())
                applyFirstNavigation(navConfig)
                vm.setLibraryReady(true)
            }
        }
    }

    LaunchedEffect(Unit) {
        // 不能用 libraryUri：它来自 collectAsState，本协程里刚 set 还没重组，仍是旧值，
        // 会导致永远读应用级配置、再把应用级配置写回库级，覆盖用户按库保存的导航。
        val loadedUri = AppSettings.loadLibraryUri(context)
        vm.setLibraryUri(loadedUri)
        val loadedNav = resolveInitialNavigation(
            libraryUri = loadedUri,
            libraryConfig = { AppSettings.loadLibraryNavigation(context, it) },
            appConfig = { AppSettings.loadNavigation(context) },
        )
        navConfig = loadedNav
        navConfigLoaded = true
        // 库 URI 与库级配置都已就绪，允许后续的用户修改落盘。
        settingsStartupLoaded = true
        // 首次进入按底栏第一项落位，不要再停在“全部”这种可能不在底栏的模式上。
        if (!startupNavApplied) {
            applyFirstNavigation(loadedNav)
        }
        vm.setLastScanAt(AppSettings.loadLastScan(context))
        val (loaded, loadedEvents, loadedFolders) = withContext(Dispatchers.IO) {
            Triple(
                photoDao.allWithEvents(),
                photoDao.events(),
                AppSettings.loadAlbumFolders(context),
            )
        }
        vm.setPhotos(loaded)
        vm.setEvents(loadedEvents)
        vm.setFolders(loadedFolders)
        vm.setFolderCount(loadedFolders.size.takeIf { it > 0 }
            ?: loaded.map { it.folder }.filter { it.isNotBlank() }.distinct().size)
        if (libraryUri.isNotBlank()) {
            val eventStatus = withContext(Dispatchers.IO) {
                DesktopEventSync.import(
                    context = context,
                    treeUri = Uri.parse(libraryUri),
                    dao = photoDao,
                )
            }
            if (eventStatus.ok) {
                vm.setEvents(withContext(Dispatchers.IO) { photoDao.events() })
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
            val bindings = withContext(Dispatchers.IO) {
                photoDao.eventBindings().groupBy { it.relPath }
            }
            vm.setPhotos(photos.map { photo ->
                photo.withStored(stored[photo.uri.toString()])
                    .withEventBindings(bindings[photo.relPath].orEmpty())
            })
        }
    }

    LaunchedEffect(libraryUri) {
        vm.setScanError(null)
        nav.folderFilter = null
        nav.dateFilter = null
        nav.dateGroupFilter = null
        if (libraryUri.isBlank()) {
            vm.setProbe(null)
            return@LaunchedEffect
        }
        vm.setProbe(withContext(Dispatchers.IO) {
            SafLibraryProbe.probe(context, Uri.parse(libraryUri))
        })
    }

    val navItems = remember(navConfig.tabs) {
        navConfig.tabs.mapNotNull(NavItem::byKey)
            .ifEmpty { listOf(NavItem.All) }
    }
    val selectedNavKey = when {
        page == Page.Calendar -> NavigationConfig.CALENDAR
        page == Page.Photos && nav.levelStack.any { it.pageName == Page.Calendar.name } ->
            NavigationConfig.CALENDAR
        page == Page.Photos -> {
            val kind = nav.eventKindFilterName
            if (kind != null) {
                NavItem.entries.firstOrNull {
                    it.eventKind?.id == kind && it.key in navConfig.tabs
                }?.key
            } else {
                NavItem.entries.firstOrNull {
                    it.eventKind == null &&
                        it.group == GroupMode.entries[nav.groupIndex] &&
                        it.key in navConfig.tabs
                }?.key
            }
        }

        else -> null
    }
    // 返回键/手势统一在这里处理：抽屉优先，其次选择与层级，最后才退出。
    val activity = context as? Activity
    BackHandler {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            nav.selectedPaths.isNotEmpty() -> nav.selectedPaths = emptySet()
            nav.selectedGroupKeys.isNotEmpty() -> nav.selectedGroupKeys = emptySet()
            nav.levelStack.isNotEmpty() -> {
                resetPhotoGridScroll()
                nav.popLevel()
            }
            nav.selectedGroupKey != null -> {
                resetPhotoGridScroll()
                nav.selectedGroupModeName = null
                nav.selectedGroupKey = null
                nav.folderFilter = null
                nav.dateFilter = null
                nav.dateGroupFilter = null
                nav.eventFilterName = null
                nav.facetFilterModeName = null
                nav.facetFilterKey = null
                nav.placeOnly = false
                nav.kindFilter = MediaKind.All
            }

            nav.returnToCalendarOnBack -> {
                resetPhotoGridScroll()
                nav.folderFilter = null
                nav.dateFilter = null
                nav.dateGroupFilter = null
                nav.eventFilterName = null
                nav.facetFilterModeName = null
                nav.facetFilterKey = null
                nav.placeOnly = false
                nav.kindFilter = MediaKind.All
                nav.returnToCalendarOnBack = false
                nav.pageName = Page.Calendar.name
            }

            page != Page.Photos -> nav.pageName = Page.Photos.name
            else -> activity?.finish()
        }
    }

    val scanController = remember(context, photoDao) {
        LibraryScanController(
            context = context,
            scope = scope,
            photoDao = photoDao,
            libraryUri = vm.libraryUri,
            scanning = vm.scanning,
            photos = vm.photos,
            sink = vm,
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
                val bindings = photoDao.eventBindings().groupBy { it.relPath }
                photoDao.searchFts(query).map { entity ->
                    entity.toScannedPhoto()
                        .withEventBindings(bindings[entity.relPath].orEmpty())
                }
            }
        }
    }

    val editLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        startScan()
    }

    LaunchedEffect(libraryUri, probe?.ok, libraryReady) {
        val stale = System.currentTimeMillis() - lastScanAt > 5 * 60_000L
        if (libraryReady && libraryUri.isNotBlank() && probe?.ok == true &&
            (photos.isEmpty() || stale) && !scanning
        ) {
            startScan()
        }
    }

    // 显示设置按库保存：切库时各自读取，互不覆盖。
    LaunchedEffect(navConfig, navConfigLoaded, libraryUri, settingsStartupLoaded) {
        if (!navConfigLoaded || !settingsStartupLoaded) return@LaunchedEffect
        delay(250)
        // 启动时 libraryUri 组合状态可能比 settingsStartupLoaded 晚一帧更新，
        // 这里直接取 ViewModel 的同步值，避免把库级配置写到应用级。
        val currentUri = vm.libraryUri.value
        if (currentUri.isNotBlank()) {
            AppSettings.saveLibraryNavigation(context, currentUri, navConfig)
        } else {
            AppSettings.saveNavigation(context, navConfig)
        }
    }

    val deleteActions = remember(context, photoDao) {
        DeleteActions(
            context = context,
            scope = scope,
            photoDao = photoDao,
            libraryUri = vm.libraryUri,
            photos = vm.photos,
            viewerPhotos = vm.viewerPhotos,
            sink = vm,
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

    fun toastText(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    fun openFolderExternal(folder: String?) {
        val tree = libraryUri.takeIf { it.isNotBlank() }?.let(Uri::parse) ?: return
        if (!SafFolders.openFolder(context, tree, folder)) {
            toast(R.string.folder_open_failed)
        }
    }

    fun openCalendarExternal(date: LocalDate) {
        val millis = date.atTime(12, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        if (!CalendarLauncher.openAt(context, millis, navConfig.calendarApp)) {
            toast(R.string.calendar_open_failed)
        }
    }

    fun openMovie(event: EventEntity) {
        val target = MovieLinks.target(
            event = event,
            movieSite = probe?.sharedConfig?.movieSite,
            allowAdultSources = navConfig.movieAdultSources,
        )
        if (target == null) {
            toast(R.string.movie_link_unavailable)
            return
        }
        fun launch(intent: Intent): Boolean {
            return runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
        val pm = context.packageManager
        val appIntent = target.appLinks.firstNotNullOfOrNull { link ->
            Intent(Intent.ACTION_VIEW, Uri.parse(link.uri))
                .setPackage(link.packageName)
                .takeIf { it.resolveActivity(pm) != null }
        }
        if (appIntent != null && launch(appIntent)) return
        if (!launch(Intent(Intent.ACTION_VIEW, Uri.parse(target.webUrl)))) {
            toast(R.string.movie_link_open_failed)
        }
    }

    val photoActions = remember(context, photoDao) {
        PhotoWriteActions(
            context = context,
            scope = scope,
            photoDao = photoDao,
            libraryUri = vm.libraryUri,
            photos = vm.photos,
            viewerPhotos = vm.viewerPhotos,
            sink = vm,
            onScan = startScan,
            onToast = { toast(it) },
            onToastText = { toastText(it) },
        )
    }
    val toggleFavorite: (ScannedPhoto) -> Unit = photoActions::toggleFavorite
    val renamePhoto: (ScannedPhoto, String) -> Unit = photoActions::rename
    val copyToAlbum: (ScannedPhoto, String) -> Unit = photoActions::copyToAlbum
    val moveToAlbum: (ScannedPhoto, String) -> Unit = photoActions::moveToAlbum
    fun moveManyToAlbum(items: List<ScannedPhoto>, folder: String) {
        photoActions.moveMany(items, folder)
    }

    val copyMany: (List<ScannedPhoto>, String) -> Unit = photoActions::copyMany

    val albumOptions = remember(photos, folders) {
        (folders + photos.map { it.folder })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    // 事件分组 key 可能与事件名不同（同名事件用城市/日期区分），
    // 这里统一从 key 反查事件。
    val eventLookup = remember(events) { EventLookup(events) }
    fun eventForGroupKey(key: String): EventEntity? = eventLookup.eventsByKey[key]

    fun currentEventTargets(): List<ScannedPhoto> = when {
        assignEventRequest != null -> assignEventRequest.orEmpty()
        pendingEventGroups.isNotEmpty() -> pendingEventGroups.flatMap { (mode, key) ->
            photos.filter { photoMatchesGroup(it, mode, key, events) }
        }

        pendingEventGroup != null -> {
            val (mode, key) = pendingEventGroup!!
            photos.filter { photoMatchesGroup(it, mode, key, events) }
        }

        else -> emptyList()
    }

    val eventActions = remember(context, photoDao) {
        EventActions(
            context = context,
            scope = scope,
            photoDao = photoDao,
            libraryUri = vm.libraryUri,
            photos = vm.photos,
            viewerPhotos = vm.viewerPhotos,
            sink = vm,
            onToast = { toast(it) },
        )
    }

    fun clearGroupFilter() {
        nav.selectedGroupModeName = null
        nav.selectedGroupKey = null
        nav.selectedGroupKeys = emptySet()
        nav.folderFilter = null
        nav.dateFilter = null
        nav.dateGroupFilter = null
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
            val kind = nav.eventKindFilterName
            val available = if (kind != null) {
                navItems.any { it.eventKind?.id == kind }
            } else {
                navItems.any { it.group == current }
            }
            if (!available) {
                nav.selectNavItem(navItems.first())
                resetAllGridScrolls()
            }
        }
    }

    fun eventNameForGroup(mode: GroupMode, key: String): String {
        return if (mode == GroupMode.Event) {
            eventForGroupKey(key)?.name ?: key
        } else {
            key.ifBlank { resources.getString(R.string.folders_root) }
        }
    }

    fun editEventForGroup(mode: GroupMode, key: String) {
        val name = eventNameForGroup(mode, key)
        val existing = if (mode == GroupMode.Event) {
            eventForGroupKey(key)
        } else {
            events.firstOrNull { it.name == name }
        }
        if (existing != null) {
            editingEvent = existing
        } else {
            pendingEventGroup = mode to key
            eventNamePrefill = name
            newEventKind = EventKind.Trip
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
            newEventKind = EventKind.Trip
            showNewEvent = true
        }
    }

    fun clearEventCoverForGroup(mode: GroupMode, key: String) {
        if (mode != GroupMode.Event) return
        val event = eventForGroupKey(key) ?: return
        eventActions.clearCover(event)
    }

    fun setCoverForGroup(mode: GroupMode, key: String) {
        val event = eventForGroupKey(key)
        if (event == null) {
            toast(R.string.event_cover_need_event)
            return
        }
        val cover = photos.firstOrNull { photoMatchesGroup(it, mode, key, events) } ?: return
        eventActions.setCover(event, cover.uri.toString())
    }

    fun clearLibrary() {
        vm.setLibraryReady(false)
        vm.setLibraryUri("")
        vm.setProbe(null)
        vm.setPhotos(emptyList())
        vm.setEvents(emptyList())
        vm.setFolders(emptyList())
        vm.setFolderCount(0)
        nav.folderFilter = null
        nav.dateFilter = null
        nav.dateGroupFilter = null
        nav.favoriteOnly = false
        resetAllGridScrolls()
        vm.setLastScanAt(0L)
        scope.launch {
            photoDao.resetLibrary()
            AppSettings.saveLibraryUri(context, "")
            AppSettings.saveLastScan(context, 0L)
            vm.setLibraryReady(true)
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
            GalleryDrawerAction.ToggleGroupLayout -> {
                navConfig = nav.toggledGroupLayout(navConfig)
                resetAllGridScrolls()
            }
            GalleryDrawerAction.Sort -> showSortDialog = true
            GalleryDrawerAction.GridColumns -> showGridDialog = true
            GalleryDrawerAction.Rescan -> startScan()
            GalleryDrawerAction.Pick -> picker.launch(null)
            GalleryDrawerAction.ClearLibrary -> clearLibrary()
            GalleryDrawerAction.Settings -> showSettings = true
            GalleryDrawerAction.NewEvent -> {
                eventNamePrefill = ""
                newEventKind = EventKind.Trip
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
                libraryName = probe?.displayName.orEmpty(),
                photoCount = photos.size,
                albumCount = folderCount,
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
        onSelectNav = { item ->
            val pageBefore = nav.page
            val groupBefore = GroupMode.entries[nav.groupIndex]
            val kindBefore = nav.eventKindFilterName
            val temporaryBefore = nav.temporaryLevel
            nav.selectNavItem(item)
            val changed = pageBefore != nav.page ||
                groupBefore != GroupMode.entries[nav.groupIndex] ||
                kindBefore != nav.eventKindFilterName ||
                temporaryBefore
            if (changed) resetAllGridScrolls()
        },
    ) { padding ->
        GalleryPageRouter(
            state = GalleryPageState(
                page = page,
                libraryUri = libraryUri,
                probe = probe,
                photos = photos,
                folders = folders,
                events = events,
                selected = nav.selectedPaths,
                selectedGroups = nav.selectedGroupKeys,
                folderFilter = nav.folderFilter,
                dateFilter = nav.dateFilter,
                dateGroupFilter = nav.dateGroupFilter,
                kindFilter = nav.kindFilter,
                placeOnly = nav.placeOnly,
                favoriteOnly = nav.favoriteOnly,
                eventFilterName = nav.eventFilterName,
                eventKindFilter = nav.eventKindFilterName?.let { id ->
                    EventKind.entries.firstOrNull { it.id == id }
                },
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
                photoMosaic = navConfig.photoMosaic,
                mosaicColumns = navConfig.mosaicColumns,
                gridState = photosGridState,
                groupGridState = groupGridState,
                pendingScroll = nav.pendingScroll,
                scanning = scanning,
                scanError = scanError,
                imageLoader = imageLoader,
                albumOptions = albumOptions,
                searchAllLibrary = navConfig.searchAllLibrary,
                displayConfig = navConfig,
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
                onSelectGroup = {
                    nav.groupIndex = GroupMode.entries.indexOf(it)
                    resetAllGridScrolls()
                },
                onToggleGroupLayout = {
                    navConfig = nav.toggledGroupLayout(navConfig)
                    resetAllGridScrolls()
                },
                onGridColumnsChange = {
                    navConfig = navConfig.copy(gridColumns = it).normalized()
                },
                onPendingScrollConsumed = { nav.pendingScroll = null },
                onOpenDrawer = { openDrawer() },
                onOpenSearch = {
                    pushCurrentLevel()
                    nav.pageName = Page.Search.name
                },
                onOpenSortDialog = { showSortDialog = true },
                onOpenGridDialog = { showGridDialog = true },
                onToggleMosaic = {
                    navConfig = navConfig.copy(photoMosaic = !navConfig.photoMosaic)
                        .normalized()
                    resetAllGridScrolls()
                },
                onMosaicColumnsChange = { columns ->
                    navConfig = navConfig.copy(mosaicColumns = columns).normalized()
                },
                onOpenFolderExternal = ::openFolderExternal,
                onOpenCalendarExternal = ::openCalendarExternal,
                onPick = { picker.launch(null) },
                onClearFilters = {
                    resetPhotoGridScroll()
                    nav.clearFiltersOrPop()
                },
                onOpenGroup = { mode, key ->
                    resetPhotoGridScroll()
                    nav.openGroup(mode, key) { pushCurrentLevel() }
                },
                onEditEventGroup = { mode, key -> editEventForGroup(mode, key) },
                onSetEventCoverGroup = { mode, key -> setCoverForGroup(mode, key) },
                onEditEventGroups = { mode, keys -> editEventForGroups(mode, keys) },
                onSetEventCover = { selected, uri -> eventActions.setCoverMany(selected, uri) },
                onBackToGroups = {
                    resetPhotoGridScroll()
                    if (!nav.popLevel()) nav.clearGroupFilter()
                },
                onOpenPhoto = { list, index ->
                    nav.selectedPaths = emptySet()
                    vm.setViewerPhotos(list)
                    vm.setViewerIndex(index)
                },
                onShareMany = shareMany,
                onDeleteMany = { items -> requestDelete(items) },
                onAssignEvent = { items -> assignEventRequest = items },
                onMoveMany = { items, folder -> moveManyToAlbum(items, folder) },
                onCopyMany = copyMany,
                onLeaveEvents = { targets, selected ->
                    eventActions.leaveMany(targets, selected) {
                        nav.selectedPaths = emptySet()
                    }
                },
                onClearEventCoverGroup = { mode, key -> clearEventCoverForGroup(mode, key) },
                onScan = startScan,
                onOpenFolder = { folder ->
                    resetPhotoGridScroll()
                    pushCurrentLevel()
                    nav.folderFilter = folder
                    nav.dateFilter = null
                    nav.dateGroupFilter = null
                    nav.pageName = Page.Photos.name
                },
                onOpenDay = { day ->
                    resetPhotoGridScroll()
                    nav.openCalendarDay(day) { pushCurrentLevel() }
                },
                onExitCalendar = {
                    nav.levelStack = emptyList()
                    nav.pageName = Page.Photos.name
                    resetAllGridScrolls()
                },
                onNewAlbum = { folder ->
                    albumDialog = AlbumNameRequest(
                        isNew = true,
                        folder = folder,
                        initialName = "",
                    )
                },
                onRenamePhoto = { photo -> renamePhotoRequest = photo },
                onOpenMovie = { event -> openMovie(event) },
                onRenameAlbum = { folder ->
                    albumDialog = AlbumNameRequest(
                        isNew = false,
                        folder = folder,
                        initialName = folder.substringAfterLast('/'),
                    )
                },
            ),
            contentPadding = padding,
        )
    }
    // 抽屉的返回处理放在页面内容之后注册，确保日历/大图等页面自己的 BackHandler
    // 不会抢在抽屉之前消费返回手势。
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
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
            themeStyle = themeStyle,
            onThemeStyleChange = onThemeStyleChange,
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

    GalleryEventOverlay(
        showNewEvent = showNewEvent,
        newEventKind = newEventKind,
        currentTargets = ::currentEventTargets,
        titlePrefill = eventNamePrefill,
        showEditEvents = showEditEvents,
        events = events,
        editingEvent = editingEvent,
        assignTargets = assignEventRequest,
        onDismissNew = {
            showNewEvent = false
            pendingEventGroup = null
            pendingEventGroups = emptyList()
            assignEventRequest = null
        },
        onSaveNew = { draft, targets ->
            showNewEvent = false
            eventActions.create(draft, targets) {
                assignEventRequest = null
                pendingEventGroup = null
                pendingEventGroups = emptyList()
            }
        },
        onDismissEditEvents = { showEditEvents = false },
        onChooseEditEvent = { event ->
            showEditEvents = false
            editingEvent = event
        },
        onDeleteEvent = eventActions::delete,
        onDismissEditingEvent = { editingEvent = null },
        onSaveEvent = { event, draft ->
            editingEvent = null
            eventActions.update(event, draft)
        },
        onAssign = { targets, selected ->
            eventActions.assignMany(targets, selected) { assignEventRequest = null }
        },
        onNewEventFromAssign = { kind ->
            eventNamePrefill = ""
            newEventKind = kind
            pendingEventGroup = null
            showNewEvent = true
        },
        onDismissAssign = { assignEventRequest = null },
    )

    renamePhotoRequest?.let { photo ->
        PhotoRenameDialog(
            photo = photo,
            onDismiss = { renamePhotoRequest = null },
            onConfirm = { name ->
                renamePhotoRequest = null
                renamePhoto(photo, name)
            },
        )
    }

    albumDialog?.let { request ->
        AlbumNameDialog(
            isNew = request.isNew,
            initialName = request.initialName,
            onDismiss = { albumDialog = null },
            onConfirm = { name ->
                albumDialog = null
                if (request.isNew) {
                    photoActions.createAlbum(request.folder, name)
                } else {
                    photoActions.renameAlbum(request.folder, name) {
                        nav.selectedGroupKeys = emptySet()
                        if (nav.folderFilter == request.folder) {
                            resetPhotoGridScroll()
                            if (!nav.popLevel()) nav.clearGroupFilter()
                        }
                    }
                }
            },
        )
    }

    PhotoViewerOverlay(
        photos = viewerPhotos,
        events = events,
        initialIndex = viewerIndex,
        initialInfo = false,
        imageLoader = imageLoader,
        showShare = navConfig.viewerShare,
        showEdit = navConfig.viewerEdit,
        showDelete = navConfig.viewerDelete,
        albumOptions = albumOptions,
        onDismiss = {
            vm.setViewerIndex(null)
        },
        onShare = { photo -> sharePhoto(context, photo) },
        onEdit = editPhoto,
        onDelete = { photo -> requestDelete(listOf(photo)) },
        onRename = renamePhoto,
        onToggleFavorite = toggleFavorite,
        onAssignEvent = { photo -> assignEventRequest = listOf(photo) },
        onSetEventCover = { selected, uri -> eventActions.setCoverMany(selected, uri) },
        onSlideshow = { list, index ->
            SlideshowLaunch.from(list, index)?.let { launch ->
                vm.setViewerIndex(null)
                slideshowLaunch = launch
            }
        },
        viewerActions = navConfig.actions(ActionContext.Viewer),
        viewerPlacements = navConfig.placements(ActionContext.Viewer),
        onCopyToAlbum = copyToAlbum,
        onMoveToAlbum = moveToAlbum,
    )

    slideshowLaunch?.let { launch ->
        SlideshowOverlay(
            launch = launch,
            intervalSeconds = probe?.sharedConfig?.slideshowIntervalSeconds ?: 3,
            keepScreenOn = probe?.sharedConfig?.slideshowKeepScreenOn ?: true,
            imageLoader = imageLoader,
            onDismiss = { slideshowLaunch = null },
        )
    }

}

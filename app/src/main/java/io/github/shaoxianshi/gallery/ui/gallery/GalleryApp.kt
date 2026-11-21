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
import io.github.shaoxianshi.gallery.ui.dialogs.GridColumnsDialog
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
        SortDialog(
            sortMode = PhotoSort.entries[sortIndex],
            descending = sortDescendingFor(GroupMode.entries[groupIndex]),
            onSelectSort = { sortIndex = it.ordinal },
            onDescendingChange = { setSortDescendingFor(GroupMode.entries[groupIndex], it) },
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

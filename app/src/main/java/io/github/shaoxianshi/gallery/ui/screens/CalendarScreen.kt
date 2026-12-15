package io.github.shaoxianshi.gallery.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.displayTime
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.UiAction
import io.github.shaoxianshi.gallery.ui.components.CachedPhotoImage
import io.github.shaoxianshi.gallery.ui.dialogs.AlbumPickerDialog
import io.github.shaoxianshi.gallery.ui.share.copyPhotoUrisToClipboard
import io.github.shaoxianshi.gallery.ui.share.copyTextToClipboard
import io.github.shaoxianshi.gallery.ui.components.CalendarTopBar
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class CalendarLevel { Week, Month }

// 月 / 周翻页使用固定 epoch 映射到 Pager 页码，这样按钮、滑动和「今天」都能落到同一套
// 可保存的页码上；范围覆盖 1900–2299 年，足够日常照片库使用。
private val MONTH_EPOCH: YearMonth = YearMonth.of(1900, 1)
private const val MONTH_PAGE_COUNT = 4_800
private val WEEK_EPOCH: LocalDate = LocalDate.of(1900, 1, 7) // 周日
private const val WEEK_PAGE_COUNT = 20_880

internal fun monthAtPage(page: Int): YearMonth = MONTH_EPOCH.plusMonths(page.toLong())

internal fun pageOfMonth(month: YearMonth): Int =
    ChronoUnit.MONTHS.between(MONTH_EPOCH, month).toInt()
        .coerceIn(0, MONTH_PAGE_COUNT - 1)

internal fun weekStartAtPage(page: Int): LocalDate = WEEK_EPOCH.plusWeeks(page.toLong())

internal fun pageOfWeekStart(start: LocalDate): Int =
    ChronoUnit.WEEKS.between(WEEK_EPOCH, start).toInt()
        .coerceIn(0, WEEK_PAGE_COUNT - 1)

internal fun currentWeekStart(today: LocalDate): LocalDate =
    today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))

private data class CalendarAlbumTransfer(
    val photos: List<ScannedPhoto>,
    val copy: Boolean,
)

private fun cellKey(date: LocalDate, hour: Int? = null): String {
    return if (hour == null) date.toString() else "$date#$hour"
}

private fun weekdayLabel(dayOfWeek: DayOfWeek, locale: Locale): String {
    val short = dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
    return if (locale.language.startsWith("zh")) short.takeLast(1) else short
}

@Composable
fun CalendarScreen(
    photos: List<ScannedPhoto>,
    imageLoader: ImageLoader,
    albumOptions: List<String>,
    displayConfig: NavigationConfig,
    onOpenDay: (LocalDate) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCalendarExternal: (LocalDate) -> Unit,
    onOpenSortDialog: () -> Unit,
    onOpenGridDialog: () -> Unit,
    onShareMany: (List<ScannedPhoto>) -> Unit,
    onDeleteMany: (List<ScannedPhoto>) -> Unit,
    onMoveMany: (List<ScannedPhoto>, String) -> Unit,
    onCopyMany: (List<ScannedPhoto>, String) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var levelName by rememberSaveable { mutableStateOf(CalendarLevel.Month.name) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var albumTransfer by remember { mutableStateOf<CalendarAlbumTransfer?>(null) }
    val level = CalendarLevel.valueOf(levelName)
    val today = LocalDate.now()
    val todayWeekStart = remember(today) { currentWeekStart(today) }
    val monthPager = rememberPagerState(
        initialPage = pageOfMonth(YearMonth.now()),
        pageCount = { MONTH_PAGE_COUNT },
    )
    val weekPager = rememberPagerState(
        initialPage = pageOfWeekStart(todayWeekStart),
        pageCount = { WEEK_PAGE_COUNT },
    )
    // 页面切换完成（settledPage）才更新标题和筛选，拖动未过阈值时保持原状态。
    val month = remember(monthPager.settledPage) { monthAtPage(monthPager.settledPage) }
    val weekStart = remember(weekPager.settledPage) {
        weekStartAtPage(weekPager.settledPage)
    }
    val periodPager: PagerState = if (level == CalendarLevel.Month) monthPager else weekPager
    val scope = rememberCoroutineScope()
    val byDate = remember(photos) { photos.groupBy { it.localDate() } }
    val byHour = remember(byDate) {
        val map = HashMap<Pair<LocalDate, Int>, List<ScannedPhoto>>()
        byDate.forEach { (date, items) ->
            items.groupBy { photo ->
                Instant.ofEpochMilli(photo.displayTime)
                    .atZone(ZoneId.systemDefault())
                    .hour
            }.forEach { (hour, photosAtHour) ->
                map[date to hour] = photosAtHour
            }
        }
        map
    }
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current
    val hasSelection = selectedKeys.isNotEmpty()

    val selectableKeys = remember(level, month, weekStart, byDate, byHour) {
        when (level) {
            CalendarLevel.Month -> (1..month.lengthOfMonth()).mapNotNull { day ->
                val date = month.atDay(day)
                date.toString().takeIf { byDate[date].orEmpty().isNotEmpty() }
            }.toSet()

            CalendarLevel.Week -> buildSet {
                for (offset in 0..6) {
                    val date = weekStart.plusDays(offset.toLong())
                    for (hour in 0..23) {
                        if (byHour[date to hour].orEmpty().isNotEmpty()) {
                            add(cellKey(date, hour))
                        }
                    }
                }
            }
        }
    }
    val selectedPhotos = remember(selectedKeys, level, byDate, byHour) {
        buildList {
            selectedKeys.forEach { key ->
                when (level) {
                    CalendarLevel.Month -> byDate[LocalDate.parse(key)]?.let(::addAll)
                    CalendarLevel.Week -> {
                        val parts = key.split('#')
                        val date = parts.getOrNull(0)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                        val hour = parts.getOrNull(1)?.toIntOrNull()
                        if (date != null && hour != null) {
                            byHour[date to hour]?.let(::addAll)
                        }
                    }
                }
            }
        }
    }
    val allSelected = selectableKeys.isNotEmpty() && selectedKeys.containsAll(selectableKeys)

    fun clearSelection() {
        selectedKeys = emptySet()
    }

    fun toggleCell(key: String) {
        selectedKeys = if (key in selectedKeys) selectedKeys - key else selectedKeys + key
    }

    fun performAction(action: UiAction) {
        when (action) {
            UiAction.Search -> onOpenSearch()
            UiAction.SelectAll -> selectedKeys = selectableKeys
            UiAction.External -> onOpenCalendarExternal(
                // 选中一个格子就打开那一天；多选时退回当前月/周的锚点。
                selectedKeys.singleOrNull()?.let { key ->
                    key.substringBefore('#').let { raw ->
                        runCatching { LocalDate.parse(raw) }.getOrNull()
                    }
                } ?: when (level) {
                    CalendarLevel.Month -> month.atDay(1)
                    CalendarLevel.Week -> weekStart
                },
            )
            UiAction.ToggleGroupLayout -> {
                levelName = if (level == CalendarLevel.Month) {
                    CalendarLevel.Week.name
                } else {
                    CalendarLevel.Month.name
                }
                clearSelection()
            }
            UiAction.Sort -> onOpenSortDialog()
            UiAction.GridColumns -> onOpenGridDialog()
            UiAction.ShareGroup -> onShareMany(selectedPhotos)
            UiAction.Copy -> copyPhotoUrisToClipboard(context, selectedPhotos)
            UiAction.CopyPath -> copyTextToClipboard(
                context,
                selectedPhotos.joinToString("\n") { it.relPath },
            )
            UiAction.CopyToAlbum -> albumTransfer = CalendarAlbumTransfer(selectedPhotos, true)
            UiAction.MoveToAlbum -> albumTransfer = CalendarAlbumTransfer(selectedPhotos, false)
            UiAction.Delete -> {
                onDeleteMany(selectedPhotos)
                clearSelection()
            }
            else -> Unit
        }
    }

    fun previousPeriod() {
        clearSelection()
        val target = (periodPager.targetPage - 1).coerceIn(0, periodPager.pageCount - 1)
        scope.launch { periodPager.animateScrollToPage(target) }
    }

    fun nextPeriod() {
        clearSelection()
        val target = (periodPager.targetPage + 1).coerceIn(0, periodPager.pageCount - 1)
        scope.launch { periodPager.animateScrollToPage(target) }
    }

    fun goToday() {
        clearSelection()
        scope.launch {
            monthPager.scrollToPage(pageOfMonth(YearMonth.now()))
            weekPager.scrollToPage(pageOfWeekStart(currentWeekStart(LocalDate.now())))
        }
    }

    // 翻页真正落到新的一页后才清空选择；拖动不足阈值回弹时 settledPage 不变，选择保留。
    LaunchedEffect(level, monthPager.settledPage, weekPager.settledPage) {
        selectedKeys = emptySet()
    }

    BackHandler {
        if (hasSelection) clearSelection() else onExit()
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CalendarTopBar(
            title = if (hasSelection) {
                stringResource(R.string.selected_count, selectedKeys.size)
            } else {
                stringResource(R.string.calendar_title)
            },
            hasSelection = hasSelection,
            level = level,
            config = displayConfig,
            selectAllEnabled = selectableKeys.isNotEmpty() && !allSelected,
            onOpenDrawer = onOpenDrawer,
            onCancelSelection = ::clearSelection,
            onSelectAll = { selectedKeys = selectableKeys },
            onToday = ::goToday,
            onAction = ::performAction,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { previousPeriod() },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = when (level) {
                    CalendarLevel.Week -> stringResource(
                        R.string.calendar_week_range,
                        weekStart.monthValue,
                        weekStart.dayOfMonth,
                        weekStart.plusDays(6).monthValue,
                        weekStart.plusDays(6).dayOfMonth,
                    )

                    CalendarLevel.Month ->
                        stringResource(R.string.calendar_month, month.year, month.monthValue)
                },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = { nextPeriod() },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(4.dp))
            CalendarLevelToggle(
                level = level,
                onSelect = { next ->
                    if (next != level) {
                        levelName = next.name
                        clearSelection()
                    }
                },
            )
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = ::goToday,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Today,
                    contentDescription = stringResource(R.string.calendar_today),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        HorizontalPager(
            state = periodPager,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp),
        ) { page ->
            // 每个页面自带星期标题和日期格子，翻页时整块内容一起平移。
            when (level) {
                CalendarLevel.Week -> WeekView(
                    start = weekStartAtPage(page),
                    isCurrent = page == weekPager.settledPage,
                    byHour = byHour,
                    selectedKeys = selectedKeys,
                    selectionActive = hasSelection,
                    onToggleCell = ::toggleCell,
                    imageLoader = imageLoader,
                    locale = locale,
                    onOpenDay = onOpenDay,
                    modifier = Modifier.fillMaxSize(),
                )

                CalendarLevel.Month -> MonthView(
                    month = monthAtPage(page),
                    today = today,
                    byDate = byDate,
                    selectedKeys = selectedKeys,
                    selectionActive = hasSelection,
                    onToggleCell = ::toggleCell,
                    imageLoader = imageLoader,
                    locale = locale,
                    onOpenDay = onOpenDay,
                )
            }
        }
    }

    albumTransfer?.let { transfer ->
        AlbumPickerDialog(
            title = stringResource(
                if (transfer.copy) R.string.viewer_copy_to_album
                else R.string.viewer_move_to_album,
            ),
            albumOptions = albumOptions,
            onPick = { folder ->
                albumTransfer = null
                clearSelection()
                if (transfer.copy) {
                    onCopyMany(transfer.photos, folder)
                } else {
                    onMoveMany(transfer.photos, folder)
                }
            },
            onDismiss = { albumTransfer = null },
        )
    }
}

@Composable
private fun CalendarLevelToggle(
    level: CalendarLevel,
    onSelect: (CalendarLevel) -> Unit,
) {
    val outerShape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .clip(outerShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, outerShape)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CalendarLevel.entries.forEach { entry ->
            val selected = level == entry
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    )
                    .clickable { onSelect(entry) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (entry == CalendarLevel.Month) {
                            R.string.calendar_month_view
                        } else {
                            R.string.calendar_week_view
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun MonthView(
    month: YearMonth,
    today: LocalDate,
    byDate: Map<LocalDate, List<ScannedPhoto>>,
    selectedKeys: Set<String>,
    selectionActive: Boolean,
    onToggleCell: (String) -> Unit,
    imageLoader: ImageLoader,
    locale: Locale,
    onOpenDay: (LocalDate) -> Unit,
) {
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value % 7
    val total = leading + month.lengthOfMonth()
    val rows = (total + 6) / 7
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (day in 0..6) {
                Text(
                    text = weekdayLabel(
                        LocalDate.of(2024, 1, 7 + day).dayOfWeek,
                        locale,
                    ),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (column in 0..6) {
                    val dayNumber = row * 7 + column - leading + 1
                    if (dayNumber in 1..month.lengthOfMonth()) {
                        val date = month.atDay(dayNumber)
                        val key = cellKey(date)
                        DayCell(
                            date = date,
                            isToday = date == today,
                            photos = byDate[date].orEmpty(),
                            selected = key in selectedKeys,
                            selectionActive = selectionActive,
                            onClick = {
                                if (selectionActive) onToggleCell(key) else onOpenDay(date)
                            },
                            onLongClick = { onToggleCell(key) },
                            imageLoader = imageLoader,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekView(
    start: LocalDate,
    isCurrent: Boolean,
    byHour: Map<Pair<LocalDate, Int>, List<ScannedPhoto>>,
    selectedKeys: Set<String>,
    selectionActive: Boolean,
    onToggleCell: (String) -> Unit,
    imageLoader: ImageLoader,
    locale: Locale,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    val firstHour = remember(byHour, start) {
        (0..23).firstOrNull { hour ->
            (0..6).any { offset ->
                byHour.containsKey(start.plusDays(offset.toLong()) to hour)
            }
        } ?: 8
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = firstHour)

    // 预加载相邻页面时列表可能还没真正布局，滚动会被忽略；
    // 等这一页成为当前页后再对齐一次，确保每次都落在有照片的第一个小时。
    LaunchedEffect(start, firstHour, isCurrent) {
        if (isCurrent) {
            listState.scrollToItem(firstHour)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.width(44.dp))
            for (offset in 0..6) {
                val date = start.plusDays(offset.toLong())
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = weekdayLabel(date.dayOfWeek, locale),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (date == today) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = if (date == today) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (date == today) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            items(24) { hour ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = String.format(Locale.US, "%02d:00", hour),
                        modifier = Modifier
                            .width(44.dp)
                            .padding(top = 4.dp, end = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    for (offset in 0..6) {
                        val date = start.plusDays(offset.toLong())
                        val photos = byHour[date to hour].orEmpty()
                        val key = cellKey(date, hour)
                        val selected = key in selectedKeys
                        val shape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .padding(1.5.dp)
                                .clip(shape)
                                .background(
                                    if (date == today) {
                                        lerp(
                                            MaterialTheme.colorScheme.surfaceContainer,
                                            MaterialTheme.colorScheme.primary,
                                            0.10f,
                                        )
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                )
                                .combinedClickable(
                                    enabled = photos.isNotEmpty(),
                                    onClick = {
                                        if (selectionActive) {
                                            onToggleCell(key)
                                        } else {
                                            onOpenDay(date)
                                        }
                                    },
                                    onLongClick = { onToggleCell(key) },
                                ),
                        ) {
                            val cover = photos.firstOrNull()
                            if (cover != null) {
                                CachedPhotoImage(
                                    photo = cover,
                                    imageLoader = imageLoader,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (photos.size > 1) {
                                    Text(
                                        text = photos.size.toString(),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .background(
                                                Color.Black.copy(alpha = 0.55f),
                                                RoundedCornerShape(4.dp),
                                            )
                                            .padding(horizontal = 3.dp, vertical = 1.dp),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .border(
                                            2.dp,
                                            MaterialTheme.colorScheme.primary,
                                            shape,
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    photos: List<ScannedPhoto>,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    val hasPhotos = photos.isNotEmpty()
    val cover = photos.firstOrNull()
    val primary = MaterialTheme.colorScheme.primary
    val dayColor = when {
        cover != null -> Color.White
        selected -> MaterialTheme.colorScheme.onPrimary
        isToday -> primary
        hasPhotos -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    }
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(shape)
            .background(
                if (selected) {
                    primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            )
            .then(
                if (isToday && !selected) {
                    Modifier.border(1.dp, primary, shape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                enabled = hasPhotos,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        if (cover != null) {
            CachedPhotoImage(
                photo = cover,
                imageLoader = imageLoader,
                modifier = Modifier.fillMaxSize(),
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(primary.copy(alpha = 0.16f)),
                )
            }
        }
        Text(
            text = date.dayOfMonth.toString(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp)
                .then(
                    if (cover != null) {
                        Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                if (selected) {
                                    primary
                                } else {
                                    Color.Black.copy(alpha = 0.52f)
                                },
                            )
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    } else {
                        Modifier.padding(2.dp)
                    },
                ),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFeatureSettings = "tnum",
                fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium,
            ),
            color = dayColor,
            maxLines = 1,
        )
        if (photos.size > 1) {
            Text(
                text = if (photos.size > 99) "99+" else photos.size.toString(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (selected) primary else Color.Black.copy(alpha = 0.55f),
                    )
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
        if (selected && cover != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(2.5.dp, primary, shape),
            )
        }
    }
}

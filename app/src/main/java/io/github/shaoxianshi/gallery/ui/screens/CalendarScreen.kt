package io.github.shaoxianshi.gallery.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.displayTime
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class CalendarLevel { Week, Month }

@Composable
fun CalendarScreen(
    photos: List<ScannedPhoto>,
    imageLoader: ImageLoader,
    onOpenDay: (LocalDate) -> Unit,
    onOpenDrawer: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var weekStartText by rememberSaveable {
        mutableStateOf(
            LocalDate.now()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                .toString(),
        )
    }
    var levelName by rememberSaveable { mutableStateOf(CalendarLevel.Month.name) }
    val level = CalendarLevel.valueOf(levelName)
    val month = remember(monthText) { YearMonth.parse(monthText) }
    val weekStart = remember(weekStartText) { LocalDate.parse(weekStartText) }
    val byDate = remember(photos) { photos.groupBy { it.localDate() } }
    val today = LocalDate.now()
    val locale = LocalLocale.current.platformLocale

    BackHandler { onExit() }

    fun previousPeriod() {
        when (level) {
            CalendarLevel.Week -> weekStartText = weekStart.minusWeeks(1).toString()
            CalendarLevel.Month -> monthText = month.minusMonths(1).toString()
        }
    }

    fun nextPeriod() {
        when (level) {
            CalendarLevel.Week -> weekStartText = weekStart.plusWeeks(1).toString()
            CalendarLevel.Month -> monthText = month.plusMonths(1).toString()
        }
    }

    var swipeX by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onOpenDrawer) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = stringResource(R.string.drawer_open),
                )
            }
            Text(
                text = stringResource(R.string.calendar_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { previousPeriod() }) {
                Text("◀", fontSize = 26.sp)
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
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = { nextPeriod() }) {
                Text("▶", fontSize = 26.sp)
            }
            TextButton(
                onClick = {
                    monthText = YearMonth.now().toString()
                    weekStartText = today
                        .with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                        .toString()
                },
            ) {
                Text(stringResource(R.string.calendar_today))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CalendarLevel.entries.forEach { entry ->
                TextButton(onClick = { levelName = entry.name }) {
                    Text(
                        text = when (entry) {
                            CalendarLevel.Week -> stringResource(R.string.calendar_week_view)
                            CalendarLevel.Month -> stringResource(R.string.calendar_month_view)
                        },
                        fontWeight = if (entry == level) FontWeight.Bold else FontWeight.Normal,
                        color = if (entry == level) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(level, monthText, weekStartText) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            when {
                                swipeX > 80f -> previousPeriod()
                                swipeX < -80f -> nextPeriod()
                            }
                            swipeX = 0f
                        },
                        onHorizontalDrag = { _, delta -> swipeX += delta },
                    )
                },
        ) {
            when (level) {
                CalendarLevel.Week -> WeekView(
                    start = weekStart,
                    byDate = byDate,
                    imageLoader = imageLoader,
                    locale = locale,
                    onOpenDay = onOpenDay,
                    modifier = Modifier.fillMaxSize(),
                )

                CalendarLevel.Month -> MonthView(
                    month = month,
                    today = today,
                    byDate = byDate,
                    imageLoader = imageLoader,
                    locale = locale,
                    onOpenDay = onOpenDay,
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
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            for (day in 0..6) {
                Text(
                    text = LocalDate.of(2024, 1, 7 + day)
                        .dayOfWeek
                        .getDisplayName(TextStyle.SHORT, locale),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                for (column in 0..6) {
                    val dayNumber = row * 7 + column - leading + 1
                    if (dayNumber in 1..month.lengthOfMonth()) {
                        val date = month.atDay(dayNumber)
                        DayCell(
                            date = date,
                            isToday = date == today,
                            photos = byDate[date].orEmpty(),
                            imageLoader = imageLoader,
                            onClick = { onOpenDay(date) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekView(
    start: LocalDate,
    byDate: Map<LocalDate, List<ScannedPhoto>>,
    imageLoader: ImageLoader,
    locale: Locale,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    val byHour = remember(byDate) {
        val map = HashMap<Pair<LocalDate, Int>, List<ScannedPhoto>>()
        byDate.forEach { (date, photos) ->
            photos.groupBy { photo ->
                Instant.ofEpochMilli(photo.displayTime)
                    .atZone(ZoneId.systemDefault())
                    .hour
            }.forEach { (hour, items) ->
                map[date to hour] = items
            }
        }
        map
    }
    val firstHour = remember(byHour, start) {
        (0..23).firstOrNull { hour ->
            (0..6).any { offset ->
                byHour.containsKey(start.plusDays(offset.toLong()) to hour)
            }
        } ?: 0
    }
    val listState = rememberLazyListState()

    LaunchedEffect(start, firstHour) {
        listState.scrollToItem(firstHour)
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
                        text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (date == today) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Text(
                        text = "${date.monthValue}/${date.dayOfMonth}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (date == today) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            items(24) { hour ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = String.format(Locale.US, "%02d:00", hour),
                        modifier = Modifier
                            .width(44.dp)
                            .padding(top = 3.dp, end = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    for (offset in 0..6) {
                        val date = start.plusDays(offset.toLong())
                        val photos = byHour[date to hour].orEmpty()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .padding(1.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (date == today) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                )
                                .clickable(enabled = photos.isNotEmpty()) {
                                    onOpenDay(date)
                                },
                        ) {
                            val cover = photos.firstOrNull()
                            if (cover != null) {
                                AsyncImage(
                                    model = cover.uri,
                                    imageLoader = imageLoader,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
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
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (isToday) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            )
            .clickable(enabled = photos.isNotEmpty(), onClick = onClick),
    ) {
        if (photos.isNotEmpty()) {
            AsyncImage(
                model = photos.first().uri,
                imageLoader = imageLoader,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
            )
        }
        Text(
            text = date.dayOfMonth.toString(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (photos.isNotEmpty()) {
                Color.White
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (photos.isNotEmpty()) {
            Text(
                text = photos.size.toString(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
            )
        }
    }
}

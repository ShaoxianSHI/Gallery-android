package io.github.shaoxianshi.gallery.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class CalendarLevel { Week, Month, Year }

@Composable
fun CalendarScreen(
    photos: List<ScannedPhoto>,
    imageLoader: ImageLoader,
    onOpenDay: (LocalDate) -> Unit,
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

    fun stepUp() {
        when (level) {
            CalendarLevel.Week -> levelName = CalendarLevel.Month.name
            CalendarLevel.Month -> levelName = CalendarLevel.Year.name
            CalendarLevel.Year -> onExit()
        }
    }

    BackHandler { stepUp() }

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
            IconButton(onClick = { stepUp() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.calendar_back),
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
            TextButton(
                onClick = {
                    when (level) {
                        CalendarLevel.Week ->
                            weekStartText = weekStart.minusWeeks(1).toString()

                        CalendarLevel.Month ->
                            monthText = month.minusMonths(1).toString()

                        CalendarLevel.Year ->
                            monthText = month.minusYears(1).toString()
                    }
                },
            ) {
                Text("‹")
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

                    CalendarLevel.Year -> stringResource(R.string.calendar_year, month.year)
                },
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(
                onClick = {
                    when (level) {
                        CalendarLevel.Week -> weekStartText = weekStart.plusWeeks(1).toString()
                        CalendarLevel.Month -> monthText = month.plusMonths(1).toString()
                        CalendarLevel.Year -> monthText = month.plusYears(1).toString()
                    }
                },
            ) {
                Text("›")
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
                TextButton(
                    onClick = { levelName = entry.name },
                ) {
                    Text(
                        text = when (entry) {
                            CalendarLevel.Week -> stringResource(R.string.calendar_week_view)
                            CalendarLevel.Month -> stringResource(R.string.calendar_month_view)
                            CalendarLevel.Year -> stringResource(R.string.calendar_year_view)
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

        when (level) {
            CalendarLevel.Week -> WeekView(
                start = weekStart,
                byDate = byDate,
                imageLoader = imageLoader,
                locale = locale,
                onOpenDay = onOpenDay,
                modifier = Modifier.weight(1f),
            )

            CalendarLevel.Month -> MonthView(
                month = month,
                today = today,
                byDate = byDate,
                imageLoader = imageLoader,
                locale = locale,
                onOpenDay = onOpenDay,
            )

            CalendarLevel.Year -> YearGrid(
                photos = photos,
                year = month.year,
                locale = locale,
                onPick = { pickedMonth ->
                    monthText = YearMonth.of(month.year, pickedMonth).toString()
                    levelName = CalendarLevel.Month.name
                },
                modifier = Modifier.weight(1f),
            )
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
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value % 7
    val total = leading + month.lengthOfMonth()
    val rows = (total + 6) / 7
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

@Composable
private fun WeekView(
    start: LocalDate,
    byDate: Map<LocalDate, List<ScannedPhoto>>,
    imageLoader: ImageLoader,
    locale: Locale,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (offset in 0..6) {
            val date = start.plusDays(offset.toLong())
            val photos = byDate[date].orEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = photos.isNotEmpty()) { onOpenDay(date) }
                    .padding(vertical = 4.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.width(72.dp)) {
                    Text(
                        text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = "${date.monthValue}/${date.dayOfMonth}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    photos.take(4).forEach { photo ->
                        AsyncImage(
                            model = photo.uri,
                            imageLoader = imageLoader,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                    }
                }
                Text(
                    text = photos.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun YearGrid(
    photos: List<ScannedPhoto>,
    year: Int,
    locale: Locale,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items((1..12).toList()) { m ->
            val count = photos.count {
                val date = it.localDate()
                date.year == year && date.monthValue == m
            }
            Card(
                onClick = { onPick(m) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = Month.of(m).getDisplayName(TextStyle.SHORT, locale),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.calendar_count, count),
                        style = MaterialTheme.typography.bodySmall,
                    )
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

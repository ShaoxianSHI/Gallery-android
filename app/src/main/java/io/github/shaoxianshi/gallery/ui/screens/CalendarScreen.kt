package io.github.shaoxianshi.gallery.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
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
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    photos: List<ScannedPhoto>,
    imageLoader: ImageLoader,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var yearMode by rememberSaveable { mutableStateOf(false) }
    val month = remember(monthText) { YearMonth.parse(monthText) }
    val byDate = remember(photos) { photos.groupBy { it.localDate() } }
    val today = LocalDate.now()
    val locale = LocalLocale.current.platformLocale

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.calendar_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    monthText = if (yearMode) {
                        month.minusYears(1).toString()
                    } else {
                        month.minusMonths(1).toString()
                    }
                },
            ) {
                Text("‹")
            }
            Text(
                text = if (yearMode) {
                    stringResource(R.string.calendar_year, month.year)
                } else {
                    stringResource(R.string.calendar_month, month.year, month.monthValue)
                },
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(
                onClick = {
                    monthText = if (yearMode) {
                        month.plusYears(1).toString()
                    } else {
                        month.plusMonths(1).toString()
                    }
                },
            ) {
                Text("›")
            }
            TextButton(
                onClick = {
                    monthText = YearMonth.now().toString()
                    yearMode = false
                },
            ) {
                Text(stringResource(R.string.calendar_today))
            }
            TextButton(onClick = { yearMode = !yearMode }) {
                Text(
                    stringResource(
                        if (yearMode) {
                            R.string.calendar_month_view
                        } else {
                            R.string.calendar_year_view
                        },
                    ),
                )
            }
        }
        if (yearMode) {
            YearGrid(
                photos = photos,
                year = month.year,
                locale = locale,
                onPick = { pickedMonth ->
                    monthText = YearMonth.of(month.year, pickedMonth).toString()
                    yearMode = false
                },
                modifier = Modifier.weight(1f),
            )
        } else {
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
                            val dayPhotos = byDate[date].orEmpty()
                            DayCell(
                                date = date,
                                isToday = date == today,
                                photos = dayPhotos,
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

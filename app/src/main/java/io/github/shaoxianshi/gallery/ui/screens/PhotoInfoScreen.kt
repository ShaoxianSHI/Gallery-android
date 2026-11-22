package io.github.shaoxianshi.gallery.ui.screens

import io.github.shaoxianshi.gallery.R
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.core.data.places.Gcj02
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.displayTime
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import kotlin.math.abs
import java.util.Locale
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle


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
private fun mapIntent(
    pkg: String,
    latitude: Double,
    longitude: Double,
    label: String,
): Intent? {
    // 国内底图是 GCJ-02；EXIF 是 WGS-84，先转换再交给地图，避免偏几百米。
    val (gcjLat, gcjLon) = Gcj02.wgsToGcj(latitude, longitude)
    val lat = String.format(Locale.US, "%.6f", gcjLat)
    val lon = String.format(Locale.US, "%.6f", gcjLon)
    val encodedLabel = Uri.encode(label)
    val uri = when (pkg) {
        "com.autonavi.minimap" ->
            Uri.parse(
                "androidamap://viewMap?sourceApplication=Gallery" +
                    "&poiname=$encodedLabel&lat=$lat&lon=$lon&dev=0",
            )

        "com.baidu.BaiduMap" ->
            Uri.parse(
                "baidumap://map/marker?location=$lat,$lon" +
                    "&title=$encodedLabel&content=$encodedLabel" +
                    "&coord_type=gcj02&src=android.gallery",
            )

        "com.tencent.map" ->
            Uri.parse(
                "qqmap://map/marker?marker=coord:$lat,$lon;title:$encodedLabel" +
                    "&referer=Gallery",
            )

        else -> Uri.parse("geo:$lat,$lon?q=$lat,$lon($encodedLabel)")
    }
    return Intent(Intent.ACTION_VIEW, uri).setPackage(pkg)
}

private fun openInMap(
    context: Context,
    latitude: Double,
    longitude: Double,
    label: String,
): Boolean {
    val pm = context.packageManager
    val candidates = mapPackages.mapNotNull { pkg ->
        mapIntent(pkg, latitude, longitude, label)
            ?.takeIf { it.resolveActivity(pm) != null }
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
internal fun PhotoInfoScreen(
    photo: ScannedPhoto,
    events: List<EventEntity> = emptyList(),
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
        InfoRow(stringResource(R.string.info_date), "$dateText · $weekday")
        if (format.isNotBlank()) InfoRow(stringResource(R.string.info_format), format)
        photo.lens?.takeIf { it.isNotBlank() }?.let {
            InfoRow(stringResource(R.string.info_lens), it)
        }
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
        if (events.isNotEmpty()) {
            InfoRow(
                stringResource(R.string.info_event),
                events.joinToString("、") { it.name },
            )
            InfoRow(
                stringResource(R.string.info_event_kind),
                events.map { stringResource(EventKind.fromId(it.kind).label) }
                    .distinct()
                    .joinToString("、"),
            )
            val primary = events.first()
            primary.startedOn?.takeIf { value -> value.isNotBlank() }?.let { value ->
                InfoRow(stringResource(R.string.event_started_on), value)
            }
            primary.endedOn?.takeIf { value -> value.isNotBlank() }?.let { value ->
                InfoRow(stringResource(R.string.event_ended_on), value)
            }
            primary.note?.takeIf { value -> value.isNotBlank() }?.let { value ->
                InfoRow(stringResource(R.string.event_note), value)
            }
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
                    if (!openInMap(context, latitude, longitude, address.ifBlank { "Gallery" })) {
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

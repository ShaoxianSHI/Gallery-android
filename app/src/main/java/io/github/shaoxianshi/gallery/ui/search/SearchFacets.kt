package io.github.shaoxianshi.gallery.ui.search

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WrongLocation
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import io.github.shaoxianshi.gallery.ui.gallery.eventNamesOf
import java.time.YearMonth
import java.util.Locale

/**
 * 搜索页的取值面板。和 Aves 一样，只列**库里真实出现过**的字段取值，
 * 用户直接点选；输入框仍然保留文件名与 `#字段 值` 搜索。
 */
enum class SearchFacetGroup { Quick, Date, Format, Camera, Lens, Folder, Region, Place, Event, Missing }

data class SearchFacet(
    val id: String,
    val group: SearchFacetGroup,
    @StringRes val labelRes: Int? = null,
    val label: String = "",
    val icon: ImageVector,
    /** 同一个 matchKey 的多个选中值按 OR 合并，不同 matchKey 之间按 AND 合并。 */
    val matchKey: String,
    val matches: (ScannedPhoto) -> Boolean,
)

data class SearchFacetSection(
    val group: SearchFacetGroup,
    @StringRes val titleRes: Int?,
    val facets: List<SearchFacet>,
)

fun buildSearchFacetSections(
    photos: List<ScannedPhoto>,
    rootFolderLabel: String,
): List<SearchFacetSection> {
    if (photos.isEmpty()) return emptyList()
    val sections = mutableListOf<SearchFacetSection>()

    val quick = buildList {
        if (photos.any { it.favorite }) {
            add(
                SearchFacet(
                    id = "quick:favorite",
                    group = SearchFacetGroup.Quick,
                    labelRes = R.string.search_facet_favorites,
                    icon = Icons.Default.FavoriteBorder,
                    matchKey = "favorite",
                    matches = { it.favorite },
                ),
            )
        }
        if (photos.any { !it.isVideo }) {
            add(
                SearchFacet(
                    id = "quick:image",
                    group = SearchFacetGroup.Quick,
                    labelRes = R.string.search_facet_images,
                    icon = Icons.Default.Image,
                    matchKey = "kind",
                    matches = { !it.isVideo },
                ),
            )
        }
        if (photos.any { it.isVideo }) {
            add(
                SearchFacet(
                    id = "quick:video",
                    group = SearchFacetGroup.Quick,
                    labelRes = R.string.search_facet_videos,
                    icon = Icons.Default.Movie,
                    matchKey = "kind",
                    matches = { it.isVideo },
                ),
            )
        }
        if (photos.any { it.isAnimated() }) {
            add(
                SearchFacet(
                    id = "quick:animated",
                    group = SearchFacetGroup.Quick,
                    labelRes = R.string.search_facet_animated,
                    icon = Icons.Default.Gif,
                    matchKey = "animated",
                    matches = { it.isAnimated() },
                ),
            )
        }
    }
    if (quick.isNotEmpty()) {
        sections += SearchFacetSection(SearchFacetGroup.Quick, null, quick)
    }

    val months = photos.map { YearMonth.from(it.localDate()) }.distinct().sortedDescending()
    if (months.isNotEmpty()) {
        sections += SearchFacetSection(
            group = SearchFacetGroup.Date,
            titleRes = R.string.search_facet_date,
            facets = months.map { month ->
                SearchFacet(
                    id = "date:$month",
                    group = SearchFacetGroup.Date,
                    label = month.toString(),
                    icon = Icons.Default.CalendarMonth,
                    matchKey = "date",
                    matches = { YearMonth.from(it.localDate()) == month },
                )
            },
        )
    }

    val formats = photos.mapNotNull { it.extension().takeIf(String::isNotBlank) }
        .distinct()
        .sorted()
    if (formats.isNotEmpty()) {
        sections += SearchFacetSection(
            group = SearchFacetGroup.Format,
            titleRes = R.string.search_facet_format,
            facets = formats.map { format ->
                SearchFacet(
                    id = "format:$format",
                    group = SearchFacetGroup.Format,
                    label = format,
                    icon = Icons.Default.Code,
                    matchKey = "format",
                    matches = { it.extension().equals(format, ignoreCase = true) },
                )
            },
        )
    }

    val cameras = photos.distinctValues { it.camera }
    if (cameras.isNotEmpty()) {
        sections += SearchFacetSection(
            group = SearchFacetGroup.Camera,
            titleRes = R.string.search_facet_camera,
            facets = cameras.map { camera ->
                SearchFacet(
                    id = "camera:$camera",
                    group = SearchFacetGroup.Camera,
                    label = camera,
                    icon = Icons.Default.PhotoCamera,
                    matchKey = "camera",
                    matches = { option -> option.camera.equals(camera, ignoreCase = true) },
                )
            },
        )
    }

    val lenses = photos.distinctValues { it.lens }
    if (lenses.isNotEmpty()) {
        sections += SearchFacetSection(
            group = SearchFacetGroup.Lens,
            titleRes = R.string.search_facet_lens,
            facets = lenses.map { lens ->
                SearchFacet(
                    id = "lens:$lens",
                    group = SearchFacetGroup.Lens,
                    label = lens,
                    icon = Icons.Default.CameraAlt,
                    matchKey = "lens",
                    matches = { option -> option.lens.equals(lens, ignoreCase = true) },
                )
            },
        )
    }

    val folders = photos.map { it.folder }.distinct().sorted()
    if (folders.isNotEmpty()) {
        sections += SearchFacetSection(
            group = SearchFacetGroup.Folder,
            titleRes = R.string.search_facet_folder,
            facets = folders.map { folder ->
                SearchFacet(
                    id = "folder:$folder",
                    group = SearchFacetGroup.Folder,
                    label = folder.ifBlank { rootFolderLabel },
                    icon = Icons.Default.Folder,
                    matchKey = "folder",
                    matches = { it.folder == folder },
                )
            },
        )
    }

    val regions = photos.mapNotNull { photo ->
        photo.country?.trim()?.takeIf { it.isNotEmpty() }
            ?: photo.region?.trim()?.takeIf { it.isNotEmpty() }
    }.distinct().sorted()
    if (regions.isNotEmpty()) {
        sections += SearchFacetSection(
            group = SearchFacetGroup.Region,
            titleRes = R.string.search_facet_region,
            facets = regions.map { region ->
                SearchFacet(
                    id = "region:$region",
                    group = SearchFacetGroup.Region,
                    label = region,
                    icon = Icons.Default.Public,
                    matchKey = "region",
                    matches = { photo ->
                        photo.country.equals(region, ignoreCase = true) ||
                            photo.region.equals(region, ignoreCase = true)
                    },
                )
            },
        )
    }

    val places = photos.distinctValues { it.city }
    if (places.isNotEmpty()) {
        sections += SearchFacetSection(
            group = SearchFacetGroup.Place,
            titleRes = R.string.search_facet_place,
            facets = places.map { place ->
                SearchFacet(
                    id = "place:$place",
                    group = SearchFacetGroup.Place,
                    label = place,
                    icon = Icons.Default.Place,
                    matchKey = "place",
                    matches = { it.city.equals(place, ignoreCase = true) },
                )
            },
        )
    }

    val events = photos.flatMap { eventNamesOf(it) }.distinct()
    if (events.isNotEmpty()) {
        sections += SearchFacetSection(
            group = SearchFacetGroup.Event,
            titleRes = R.string.search_facet_event,
            facets = events.map { event ->
                SearchFacet(
                    id = "event:$event",
                    group = SearchFacetGroup.Event,
                    label = event,
                    icon = Icons.Default.Celebration,
                    matchKey = "event",
                    matches = { photo ->
                        eventNamesOf(photo).any { it.equals(event, ignoreCase = true) }
                    },
                )
            },
        )
    }

    val missing = buildList {
        if (photos.any { it.capturedAt == null }) {
            add(
                SearchFacet(
                    id = "missing:date",
                    group = SearchFacetGroup.Missing,
                    labelRes = R.string.search_facet_missing_date,
                    icon = Icons.Default.EventBusy,
                    matchKey = "missingDate",
                    matches = { it.capturedAt == null },
                ),
            )
        }
        if (photos.any { it.latitude == null || it.longitude == null }) {
            add(
                SearchFacet(
                    id = "missing:location",
                    group = SearchFacetGroup.Missing,
                    labelRes = R.string.search_facet_missing_location,
                    icon = Icons.Default.WrongLocation,
                    matchKey = "missingLocation",
                    matches = { it.latitude == null || it.longitude == null },
                ),
            )
        }
        if (photos.any {
                it.city.isNullOrBlank() &&
                    it.region.isNullOrBlank() &&
                    it.country.isNullOrBlank()
            }
        ) {
            add(
                SearchFacet(
                    id = "missing:place",
                    group = SearchFacetGroup.Missing,
                    labelRes = R.string.search_facet_missing_place,
                    icon = Icons.Default.LocationOff,
                    matchKey = "missingPlace",
                    matches = {
                        it.city.isNullOrBlank() &&
                            it.region.isNullOrBlank() &&
                            it.country.isNullOrBlank()
                    },
                ),
            )
        }
    }
    if (missing.isNotEmpty()) {
        sections += SearchFacetSection(
            group = SearchFacetGroup.Missing,
            titleRes = R.string.search_facet_missing,
            facets = missing,
        )
    }

    return sections
}

fun matchesSearchFacets(
    photo: ScannedPhoto,
    selectedIds: Set<String>,
    facetsById: Map<String, SearchFacet>,
): Boolean {
    if (selectedIds.isEmpty()) return true
    val selected = selectedIds.mapNotNull(facetsById::get)
    if (selected.isEmpty()) return true
    return selected.groupBy { it.matchKey }.values.all { group ->
        group.any { it.matches(photo) }
    }
}

private fun List<ScannedPhoto>.distinctValues(
    selector: (ScannedPhoto) -> String?,
): List<String> {
    return mapNotNull { selector(it)?.trim()?.takeIf(String::isNotEmpty) }
        .distinct()
        .sorted()
}

private fun ScannedPhoto.extension(): String {
    return name.substringAfterLast('.', "").uppercase(Locale.ROOT)
}

private fun ScannedPhoto.isAnimated(): Boolean {
    return mimeType.equals("image/gif", ignoreCase = true) || extension() == "GIF"
}

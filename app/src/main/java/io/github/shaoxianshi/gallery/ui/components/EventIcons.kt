package io.github.shaoxianshi.gallery.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.shaoxianshi.gallery.core.data.events.EventKind

/** 事件类型图标：设置页、事件选择器共用。 */
internal fun eventKindIcon(kind: EventKind): ImageVector = when (kind) {
    EventKind.Trip -> Icons.Default.FlightTakeoff
    EventKind.Show -> Icons.Default.TheaterComedy
    EventKind.Movie -> Icons.Default.Movie
    EventKind.Game -> Icons.Default.SportsEsports
}

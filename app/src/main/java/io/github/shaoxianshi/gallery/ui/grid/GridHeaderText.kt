package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle

/** 网格分区标题：主网格与切档过渡 overlay 共用这一份，避免两处文字样式漂移。 */
@Composable
fun GridHeaderText(
    title: String,
    kind: GridHeaderKind,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val day = if (kind == GridHeaderKind.Date) {
        runCatching { LocalDate.parse(title) }.getOrNull()
    } else {
        null
    }
    val text = when {
        day != null -> stringResource(
            R.string.date_header,
            day.monthValue,
            day.dayOfMonth,
            day.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale),
        )
        kind == GridHeaderKind.Folder && title.isBlank() ->
            stringResource(R.string.folders_root)
        kind == GridHeaderKind.Event && title == "未分组事件" ->
            stringResource(R.string.event_unassigned)
        else -> title
    }
    Text(
        text = text,
        style = if (kind == GridHeaderKind.Date) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.titleSmall
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
    )
}

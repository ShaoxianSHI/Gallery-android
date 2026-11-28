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

/** 日期分组 key（年 / 月 / 日）对应的标题文字。 */
@Composable
fun dateGroupText(key: String): String {
    val locale = LocalLocale.current.platformLocale
    return when (key.length) {
        4 -> key.toIntOrNull()?.let { stringResource(R.string.date_header_year, it) } ?: key
        7 -> {
            val year = key.take(4).toIntOrNull()
            val month = key.substring(5).toIntOrNull()
            if (year != null && month != null) {
                stringResource(R.string.date_header_month, year, month)
            } else {
                key
            }
        }
        else -> runCatching { LocalDate.parse(key) }.getOrNull()?.let { day ->
            // 今年只显示月日；非今年加年份，避免跨年照片的日期标题看起来像今年。
            if (day.year == LocalDate.now().year) {
                stringResource(
                    R.string.date_header,
                    day.monthValue,
                    day.dayOfMonth,
                    day.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale),
                )
            } else {
                stringResource(
                    R.string.date_header_with_year,
                    day.year,
                    day.monthValue,
                    day.dayOfMonth,
                    day.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale),
                )
            }
        } ?: key
    }
}

/** 网格分区标题：主网格与切档过渡 overlay 共用这一份，避免两处文字样式漂移。 */
@Composable
fun GridHeaderText(
    title: String,
    kind: GridHeaderKind,
    modifier: Modifier = Modifier,
) {
    val text = when {
        kind == GridHeaderKind.Date -> dateGroupText(title)
        kind == GridHeaderKind.Folder && title.isBlank() ->
            stringResource(R.string.folders_root)
        kind == GridHeaderKind.Event && title == "未分组事件" ->
            stringResource(R.string.event_unassigned)
        else -> title
    }
    Text(
        text = text,
        // 日期分组和其它分组保持同一字号，避免日期标题比周围分组更抢眼。
        style = MaterialTheme.typography.titleSmall,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
    )
}

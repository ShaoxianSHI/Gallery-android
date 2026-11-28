package io.github.shaoxianshi.gallery.core.data.settings

import androidx.annotation.StringRes
import io.github.shaoxianshi.gallery.R
import java.time.LocalDate
import java.time.YearMonth

/** 日期分组按年 / 月 / 日聚合。 */
enum class DateGrouping(@param:StringRes val label: Int) {
    Year(R.string.date_group_year),
    Month(R.string.date_group_month),
    Day(R.string.date_group_day),
}

/** 分组 key 的格式只由粒度决定：`2024` / `2024-05` / `2024-05-03`。 */
fun LocalDate.toDateGroupKey(grouping: DateGrouping): String = when (grouping) {
    DateGrouping.Year -> year.toString()
    DateGrouping.Month -> YearMonth.from(this).toString()
    DateGrouping.Day -> toString()
}

/** 判断某个日期是否落在分组 key 对应的年 / 月 / 日内；key 格式本身携带粒度。 */
fun dateGroupKeyMatches(date: LocalDate, key: String): Boolean = when (key.length) {
    4 -> key.toIntOrNull()?.let { date.year == it } == true
    7 -> runCatching { YearMonth.from(date) == YearMonth.parse(key) }.getOrDefault(false)
    else -> date.toString() == key
}

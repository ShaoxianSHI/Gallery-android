package io.github.shaoxianshi.gallery.core.search

import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import java.time.LocalDate
import java.util.Locale

/**
 * 手机端的最小搜索语法。
 *
 * 与桌面端共享字段名的思路，但只实现当前索引里真有的字段：
 * `#名称`、`#文件夹`、`#格式`、`#大小`、`#时间`。不带 `#` 的按文件名。
 */
object PhotoSearch {
    private val SIZE_PATTERN = Regex(
        """^(>=|<=|>|<|=)?\s*([0-9]+(?:\.[0-9]+)?)\s*(B|KB|MB|GB)?$""",
        RegexOption.IGNORE_CASE,
    )
    private val DATE_PATTERN = Regex("""^(\d{4})(?:-(\d{1,2}))?(?:-(\d{1,2}))?$""")

    fun matcher(raw: String): (ScannedPhoto) -> Boolean {
        val tokens = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return { true }

        val conditions = mutableListOf<(ScannedPhoto) -> Boolean>()
        var index = 0
        while (index < tokens.size) {
            val token = tokens[index]
            if (token.startsWith("#") && index + 1 < tokens.size) {
                val field = token.drop(1)
                val value = tokens[index + 1]
                conditions += condition(field, value)
                index += 2
            } else {
                conditions += { photo -> photo.name.contains(token, ignoreCase = true) }
                index += 1
            }
        }
        return { photo -> conditions.all { it(photo) } }
    }

    private fun condition(field: String, value: String): (ScannedPhoto) -> Boolean {
        return when (field.lowercase(Locale.ROOT)) {
            "名称", "文件名", "name" -> { photo ->
                photo.name.contains(value, ignoreCase = true)
            }

            "文件夹", "相册", "folder" -> { photo ->
                photo.folder.contains(value, ignoreCase = true)
            }

            "格式", "format" -> { photo ->
                photo.name.substringAfterLast('.', "").equals(
                    value.removePrefix("."),
                    ignoreCase = true,
                )
            }

            "相机", "camera" -> { photo ->
                photo.camera?.contains(value, ignoreCase = true) == true
            }

            "镜头", "lens" -> { photo ->
                photo.lens?.contains(value, ignoreCase = true) == true
            }

            "地点", "城市", "place", "city" -> { photo ->
                listOfNotNull(photo.city, photo.region, photo.country)
                    .any { it.contains(value, ignoreCase = true) }
            }

            "大小", "size" -> sizeCondition(value)

            "时间", "日期", "date" -> dateCondition(value)

            else -> { photo ->
                photo.name.contains(value, ignoreCase = true)
            }
        }
    }

    private fun sizeCondition(raw: String): (ScannedPhoto) -> Boolean {
        val match = SIZE_PATTERN.matchEntire(raw) ?: return { false }
        val operator = match.groupValues[1].ifBlank { "=" }
        val number = match.groupValues[2].toDoubleOrNull() ?: return { false }
        val unit = match.groupValues[3].uppercase(Locale.ROOT).ifBlank { "B" }
        val multiplier = when (unit) {
            "KB" -> 1024.0
            "MB" -> 1024.0 * 1024.0
            "GB" -> 1024.0 * 1024.0 * 1024.0
            else -> 1.0
        }
        val target = number * multiplier
        return { photo ->
            when (operator) {
                ">" -> photo.size > target
                ">=" -> photo.size >= target
                "<" -> photo.size < target
                "<=" -> photo.size <= target
                else -> photo.size.toDouble() == target
            }
        }
    }

    private fun dateCondition(raw: String): (ScannedPhoto) -> Boolean {
        val match = DATE_PATTERN.matchEntire(raw) ?: return { false }
        val year = match.groupValues[1].toIntOrNull() ?: return { false }
        val month = match.groupValues[2].toIntOrNull()
        val day = match.groupValues[3].toIntOrNull()
        return { photo ->
            val date = photo.localDate()
            date.year == year &&
                (month == null || date.monthValue == month) &&
                (day == null || date.dayOfMonth == day)
        }
    }

    fun dateOf(photo: ScannedPhoto): LocalDate = photo.localDate()
}

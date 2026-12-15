package io.github.shaoxianshi.gallery.core.data.settings

import androidx.annotation.StringRes
import io.github.shaoxianshi.gallery.R

/** 应用外观主题。设备本地设置，不随图库切换。 */
enum class ThemeStyle(@param:StringRes val label: Int) {
    /** 原有风格：Android 12+ 跟随系统动态取色，旧系统使用默认绿色。 */
    Classic(R.string.theme_classic),

    /** 仿 Things 3 的蓝色强调、分组浅灰底与白色圆角卡片。 */
    Things3(R.string.theme_things3);

    companion object {
        val Default = Things3

        fun fromStorage(raw: String?): ThemeStyle =
            entries.firstOrNull { it.name == raw } ?: Default
    }
}

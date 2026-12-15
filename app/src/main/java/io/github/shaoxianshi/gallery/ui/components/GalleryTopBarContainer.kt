package io.github.shaoxianshi.gallery.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.core.data.settings.ThemeStyle
import io.github.shaoxianshi.gallery.ui.theme.LocalThemeStyle

/**
 * 顶栏容器。
 *
 * 经典主题保留圆角卡片；Things 3 风格则把标题直接放在分组灰底上，
 * 更接近 Things 3 的大标题工具栏。
 */
@Composable
internal fun GalleryTopBarContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (LocalThemeStyle.current == ThemeStyle.Things3) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            content()
        }
    } else {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            content()
        }
    }
}

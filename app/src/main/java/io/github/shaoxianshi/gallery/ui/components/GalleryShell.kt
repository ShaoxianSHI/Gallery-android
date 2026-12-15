package io.github.shaoxianshi.gallery.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.core.data.settings.ThemeStyle
import io.github.shaoxianshi.gallery.ui.gallery.NavItem
import io.github.shaoxianshi.gallery.ui.theme.LocalThemeStyle

/** 顶部导航容器：抽屉 + 底栏。页面内容由调用方通过 [content] 提供。 */
@Composable
internal fun GalleryShell(
    drawerState: DrawerState,
    drawerContent: @Composable () -> Unit,
    navItems: List<NavItem>,
    selectedNavKey: String?,
    onSelectNav: (NavItem) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val thingsStyle = LocalThemeStyle.current == ThemeStyle.Things3
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = { drawerContent() },
    ) {
        Scaffold(
            bottomBar = {
                if (thingsStyle) {
                    // Things 3 风格：全宽工具栏 + 细分隔线，选中项只用蓝色图标和文字。
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 0.dp,
                        ) {
                            navItems.forEach { item ->
                                val label = stringResource(item.label)
                                NavigationBarItem(
                                    selected = selectedNavKey == item.key,
                                    onClick = { onSelectNav(item) },
                                    icon = { Icon(item.icon, contentDescription = label) },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = Color.Transparent,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        val navBarInset = WindowInsets.navigationBars
                            .asPaddingValues()
                            .calculateBottomPadding()
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(bottom = navBarInset + 8.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer),
                        )
                        NavigationBar(
                            // 留出与圆角底板的内边距，避免首尾选中指示条贴住底板边缘。
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                        ) {
                            navItems.forEach { item ->
                                val label = stringResource(item.label)
                                NavigationBarItem(
                                    selected = selectedNavKey == item.key,
                                    onClick = { onSelectNav(item) },
                                    icon = { Icon(item.icon, contentDescription = label) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            },
            content = content,
        )
    }
}

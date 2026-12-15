package io.github.shaoxianshi.gallery.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.calendar.CalendarLauncher
import io.github.shaoxianshi.gallery.core.data.places.MapLauncher
import io.github.shaoxianshi.gallery.core.data.settings.ActionContext
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.UiAction
import io.github.shaoxianshi.gallery.ui.screens.CalendarLevel

/** 日历视图顶栏：复用分组视图的动作配置，但只执行日历支持的动作。 */
@Composable
internal fun CalendarTopBar(
    title: String,
    hasSelection: Boolean,
    level: CalendarLevel,
    config: NavigationConfig,
    selectAllEnabled: Boolean,
    onOpenDrawer: () -> Unit,
    onCancelSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onToday: () -> Unit,
    onAction: (UiAction) -> Unit,
) {
    var moreOpen by remember { mutableStateOf(false) }
    val localContext = LocalContext.current
    val context = if (hasSelection) ActionContext.GroupSelected else ActionContext.GroupUnselected
    // 外部打开按钮显示真正会启动的那一款日历图标（Google / 系统）。
    val calendarPackage = remember(config.calendarApp) {
        CalendarLauncher.packageFor(localContext, config.calendarApp)
    }
    val folderPackage = remember { resolveFolderPackage(localContext) }
    val mapPackage = remember { MapLauncher.installedPackage(localContext) }
    PreloadPackageIcons(listOf(calendarPackage, folderPackage, mapPackage))
    val supported = if (hasSelection) SELECTION_ACTIONS else CALENDAR_ACTIONS
    val outside = config.actions(context).filter { action ->
        action in supported && config.placement(context, action) == "outside"
    }
    val more = config.actions(context).filter { action ->
        action in supported && config.placement(context, action) == "more"
    }
    GalleryTopBarContainer {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = if (hasSelection) onCancelSelection else onOpenDrawer,
            ) {
                Icon(
                    imageVector = if (hasSelection) {
                        Icons.AutoMirrored.Filled.ArrowBack
                    } else {
                        Icons.Default.Menu
                    },
                    contentDescription = stringResource(
                        if (hasSelection) R.string.selection_cancel else R.string.drawer_open,
                    ),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp),
            )
            outside.forEach { action ->
                key(action) {
                    IconButton(
                        enabled = action != UiAction.SelectAll || selectAllEnabled,
                        onClick = {
                            if (action == UiAction.SelectAll) onSelectAll() else onAction(action)
                        },
                    ) {
                        if (action == UiAction.External) {
                            PackageIcon(
                                packageName = calendarPackage,
                                fallback = Icons.Default.CalendarMonth,
                                contentDescription = calendarActionLabel(action, level),
                            )
                        } else {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = calendarActionLabel(action, level),
                            )
                        }
                    }
                }
            }
            Box {
                IconButton(onClick = { moreOpen = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.action_more),
                    )
                }
                DropdownMenu(
                    expanded = moreOpen,
                    onDismissRequest = { moreOpen = false },
                ) {
                    more.forEach { action ->
                        key(action) {
                            DropdownMenuItem(
                                text = { Text(calendarActionLabel(action, level)) },
                                leadingIcon = {
                                    if (action == UiAction.External) {
                                        PackageIcon(
                                            packageName = calendarPackage,
                                            fallback = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                        )
                                    } else {
                                        Icon(action.icon, contentDescription = null)
                                    }
                                },
                                enabled = action != UiAction.SelectAll || selectAllEnabled,
                                onClick = {
                                    moreOpen = false
                                    if (action == UiAction.SelectAll) {
                                        onSelectAll()
                                    } else {
                                        onAction(action)
                                    }
                                },
                            )
                        }
                        if (action == UiAction.ToggleGroupLayout) {
                            HorizontalDivider()
                        }
                    }
                    if (hasSelection) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.selection_cancel)) },
                            leadingIcon = {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                moreOpen = false
                                onCancelSelection()
                            },
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.calendar_today)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Today,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                moreOpen = false
                                onToday()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun calendarActionLabel(action: UiAction, level: CalendarLevel): String {
    return when (action) {
        UiAction.ToggleGroupLayout -> stringResource(
            if (level == CalendarLevel.Month) {
                R.string.calendar_switch_week
            } else {
                R.string.calendar_switch_month
            },
        )
        UiAction.ShareGroup -> stringResource(R.string.viewer_share)
        else -> stringResource(action.label)
    }
}

private val CALENDAR_ACTIONS = setOf(
    UiAction.Search,
    UiAction.SelectAll,
    UiAction.External,
    UiAction.ToggleGroupLayout,
    UiAction.Sort,
    UiAction.GridColumns,
)

private val SELECTION_ACTIONS = setOf(
    UiAction.SelectAll,
    UiAction.External,
    UiAction.ShareGroup,
    UiAction.Copy,
    UiAction.CopyPath,
    UiAction.CopyToAlbum,
    UiAction.MoveToAlbum,
    UiAction.Delete,
)

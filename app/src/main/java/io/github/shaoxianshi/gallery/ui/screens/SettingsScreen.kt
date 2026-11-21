package io.github.shaoxianshi.gallery.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    libraryUri: String,
    libraryName: String,
    config: NavigationConfig,
    onConfigChange: (NavigationConfig) -> Unit,
    onPick: () -> Unit,
    onClearLibrary: () -> Unit,
    onRescan: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.settings_close),
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_library),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = libraryName.ifBlank {
                        if (libraryUri.isBlank()) {
                            stringResource(R.string.settings_no_library)
                        } else {
                            libraryUri.substringAfterLast('/')
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPick) {
                        Text(stringResource(R.string.settings_change))
                    }
                    OutlinedButton(onClick = onClearLibrary) {
                        Text(stringResource(R.string.settings_clear))
                    }
                }
                OutlinedButton(onClick = onRescan) {
                    Text(stringResource(R.string.settings_rescan))
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_nav),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "${config.tabs.size}/${NavigationConfig.MAX_TABS}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val atLimit = config.tabs.size >= NavigationConfig.MAX_TABS
                for (key in NavigationConfig.ALL_TABS) {
                    val checked = key in config.tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            enabled = checked || !atLimit,
                            onCheckedChange = { value ->
                                val next = if (value) {
                                    config.tabs + key
                                } else {
                                    config.tabs - key
                                }
                                onConfigChange(config.copy(tabs = next).normalized())
                            },
                        )
                        Text(navLabel(key))
                    }
                }
                HorizontalDivider()
                Text(
                    text = stringResource(
                        R.string.settings_columns,
                        config.gridColumns,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = config.gridColumns.toFloat(),
                    onValueChange = {
                        onConfigChange(
                            config.copy(gridColumns = it.roundToInt()).normalized(),
                        )
                    },
                    valueRange = 2f..6f,
                    steps = 3,
                )
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.settings_photo_actions),
                    style = MaterialTheme.typography.titleSmall,
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_sort),
                    checked = config.photoSort,
                    onChange = { onConfigChange(config.copy(photoSort = it)) },
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_group),
                    checked = config.photoGroup,
                    onChange = { onConfigChange(config.copy(photoGroup = it)) },
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_viewer),
                    style = MaterialTheme.typography.titleMedium,
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_share),
                    checked = config.viewerShare,
                    onChange = { onConfigChange(config.copy(viewerShare = it)) },
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_edit),
                    checked = config.viewerEdit,
                    onChange = { onConfigChange(config.copy(viewerEdit = it)) },
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_delete),
                    checked = config.viewerDelete,
                    onChange = { onConfigChange(config.copy(viewerDelete = it)) },
                )
            }
        }
    }
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun navLabel(key: String): String {
    return when (key) {
        NavigationConfig.ALL -> stringResource(R.string.nav_all)
        NavigationConfig.DATE -> stringResource(R.string.nav_date)
        NavigationConfig.FOLDER -> stringResource(R.string.nav_folder)
        NavigationConfig.CAMERA -> stringResource(R.string.nav_camera)
        NavigationConfig.LENS -> stringResource(R.string.nav_lens)
        NavigationConfig.FORMAT -> stringResource(R.string.nav_format)
        NavigationConfig.PLACE -> stringResource(R.string.nav_place)
        NavigationConfig.REGION -> stringResource(R.string.nav_region)
        NavigationConfig.CALENDAR -> stringResource(R.string.tab_calendar)
        else -> key
    }
}

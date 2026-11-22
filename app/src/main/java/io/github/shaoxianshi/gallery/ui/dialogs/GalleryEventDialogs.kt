package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.events.EventDraft
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.events.prefillEventDraft
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto

@Composable
internal fun NewEventDialog(
    targets: List<ScannedPhoto>,
    titlePrefill: String,
    kind: EventKind = EventKind.Trip,
    onDismiss: () -> Unit,
    onSave: (EventDraft) -> Unit,
) {
    val initial = remember(targets, titlePrefill, kind) {
        prefillEventDraft(kind, targets, titlePrefill)
    }
    EventEditorDialog(
        initial = initial,
        photoCount = targets.size,
        isNew = true,
        onDismiss = onDismiss,
        onSave = onSave,
    )
}

@Composable
internal fun EditSingleEventDialog(
    event: EventEntity,
    onDismiss: () -> Unit,
    onSave: (EventDraft) -> Unit,
) {
    val initial = remember(
        event.id,
        event.name,
        event.kind,
        event.startedOn,
        event.endedOn,
        event.note,
        event.fieldsJson,
    ) {
        EventDraft.fromEntity(event)
    }
    EventEditorDialog(
        initial = initial,
        photoCount = 0,
        isNew = false,
        onDismiss = onDismiss,
        onSave = onSave,
    )
}

@Composable
internal fun EditEventsDialog(
    events: List<EventEntity>,
    onEdit: (EventEntity) -> Unit,
    onDelete: (EventEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    EventPickerDialog(
        title = stringResource(R.string.event_edit_title),
        closeLabel = R.string.settings_close,
        events = events,
        onPick = onEdit,
        onDelete = onDelete,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun AssignEventDialog(
    events: List<EventEntity>,
    onAssign: (List<EventEntity>) -> Unit,
    onNewEvent: (EventKind) -> Unit,
    onDismiss: () -> Unit,
) {
    EventPickerDialog(
        title = stringResource(R.string.event_choose),
        closeLabel = R.string.cancel,
        events = events,
        multiSelect = true,
        confirmLabel = R.string.event_assign_confirm,
        onConfirm = onAssign,
        onNewEvent = onNewEvent,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun SetEventCoverDialog(
    events: List<EventEntity>,
    onSetCover: (List<EventEntity>) -> Unit,
    onDismiss: () -> Unit,
) {
    EventPickerDialog(
        title = stringResource(R.string.event_set_cover),
        closeLabel = R.string.cancel,
        events = events,
        multiSelect = true,
        confirmLabel = R.string.event_cover_confirm,
        onConfirm = onSetCover,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun LeaveEventsDialog(
    events: List<EventEntity>,
    onRemove: (List<EventEntity>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val selected = events.filter { it.id in selectedIds }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.event_leave)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (events.isEmpty()) {
                    Text(
                        text = stringResource(R.string.event_none),
                        modifier = Modifier.padding(8.dp),
                    )
                }
                events.forEach { event ->
                    EventRow(
                        event = event,
                        checked = event.id in selectedIds,
                        showCheckbox = true,
                        onDelete = null,
                        onClick = {
                            selectedIds = if (event.id in selectedIds) {
                                selectedIds - event.id
                            } else {
                                selectedIds + event.id
                            }
                        },
                    )
                }
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = selected.isNotEmpty(),
                    onClick = { onRemove(selected) },
                ) {
                    Text(stringResource(R.string.event_leave_confirm))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        },
    )
}

/**
 * 事件选择器：先选旅行 / 演出 / 影片 / 游戏，再选具体事件。
 *
 * - 编辑事件：点一行进入编辑，右侧是删除。
 * - 记录为事件 / 设置事件封面：右侧是勾选框，可跨类型多选。
 */
@Composable
private fun EventPickerDialog(
    title: String,
    closeLabel: Int,
    events: List<EventEntity>,
    onDismiss: () -> Unit,
    onPick: ((EventEntity) -> Unit)? = null,
    onDelete: ((EventEntity) -> Unit)? = null,
    multiSelect: Boolean = false,
    confirmLabel: Int? = null,
    onConfirm: ((List<EventEntity>) -> Unit)? = null,
    onNewEvent: ((EventKind) -> Unit)? = null,
) {
    var selectedKind by remember { mutableStateOf<EventKind?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val selectedEvents = events.filter { it.id in selectedIds }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            val kind = selectedKind
            if (kind == null) {
                Text(title)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedKind = null }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.event_back),
                        )
                    }
                    Text(stringResource(kind.label))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                val kind = selectedKind
                if (kind == null) {
                    Text(
                        text = stringResource(R.string.event_kind_choose),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    EventKind.entries.forEach { entry ->
                        val count = events.count { EventKind.fromId(it.kind) == entry }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedKind = entry }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = eventKindIcon(entry),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = stringResource(entry.label),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    val filtered = events.filter { EventKind.fromId(it.kind) == kind }
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(R.string.event_none),
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                    filtered.forEach { event ->
                        EventRow(
                            event = event,
                            checked = event.id in selectedIds,
                            showCheckbox = multiSelect,
                            onDelete = onDelete?.let { delete -> { delete(event) } },
                            onClick = {
                                if (multiSelect) {
                                    selectedIds = if (event.id in selectedIds) {
                                        selectedIds - event.id
                                    } else {
                                        selectedIds + event.id
                                    }
                                } else {
                                    onPick?.invoke(event)
                                }
                            },
                        )
                    }
                    if (onNewEvent != null) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        TextButton(
                            onClick = { onNewEvent(kind) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.event_new_title))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (multiSelect && confirmLabel != null) {
                    TextButton(
                        enabled = selectedEvents.isNotEmpty(),
                        onClick = { onConfirm?.invoke(selectedEvents) },
                    ) {
                        Text(stringResource(confirmLabel))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(closeLabel))
                }
            }
        },
    )
}

@Composable
private fun EventRow(
    event: EventEntity,
    checked: Boolean,
    showCheckbox: Boolean,
    onDelete: (() -> Unit)?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = eventKindIcon(EventKind.fromId(event.kind)),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(event.name)
                val meta = listOfNotNull(event.startedOn, event.endedOn)
                    .joinToString(" – ")
                    .takeIf { it.isNotBlank() }
                if (meta != null) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        when {
            showCheckbox -> Checkbox(
                checked = checked,
                onCheckedChange = { onClick() },
            )
            onDelete != null -> IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.event_delete),
                )
            }
        }
    }
}

private fun eventKindIcon(kind: EventKind): ImageVector = when (kind) {
    EventKind.Trip -> Icons.Default.FlightTakeoff
    EventKind.Show -> Icons.Default.TheaterComedy
    EventKind.Movie -> Icons.Default.Movie
    EventKind.Game -> Icons.Default.SportsEsports
}

package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onDismiss: () -> Unit,
    onSave: (EventDraft) -> Unit,
) {
    val initial = remember(targets, titlePrefill) {
        prefillEventDraft(EventKind.Trip, targets, titlePrefill)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.event_edit_title)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (events.isEmpty()) {
                    Text(stringResource(R.string.event_none))
                }
                events.forEach { event ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onEdit(event) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start,
                            ) {
                                Text(event.name)
                                val meta = listOfNotNull(
                                    stringResource(EventKind.fromId(event.kind).label),
                                    listOfNotNull(event.startedOn, event.endedOn)
                                        .joinToString(" – ")
                                        .takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { onDelete(event) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.event_delete),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_close))
            }
        },
    )
}

@Composable
internal fun AssignEventDialog(
    events: List<EventEntity>,
    onAssign: (EventEntity) -> Unit,
    onNewEvent: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.event_choose)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (events.isEmpty()) {
                    Text(stringResource(R.string.event_none))
                }
                events.forEach { event ->
                    TextButton(
                        onClick = { onAssign(event) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(event.name)
                    }
                }
                HorizontalDivider()
                TextButton(
                    onClick = onNewEvent,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.event_new_title))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

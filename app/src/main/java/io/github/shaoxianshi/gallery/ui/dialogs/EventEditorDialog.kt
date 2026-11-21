package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.events.EventDraft
import io.github.shaoxianshi.gallery.core.data.events.EventField
import io.github.shaoxianshi.gallery.core.data.events.EventFieldType
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.events.fieldsFor

/** 新建/编辑事件：公共列 + 当前类型独有字段。字段由 [fieldsFor] 生成。 */
@Composable
fun EventEditorDialog(
    initial: EventDraft,
    photoCount: Int,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (EventDraft) -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }

    fun changeKind(kind: EventKind) {
        if (kind == draft.kind) return
        val place = draft.placeValue()
        val allowed = fieldsFor(kind).mapTo(HashSet()) { it.id }
        val nextFields = draft.fields.filterKeys { it in allowed }.toMutableMap()
        val placeField = fieldsFor(kind).firstOrNull { it.place }
        if (place.isNotBlank() && placeField != null) {
            nextFields[placeField.id] = place
        }
        draft = draft.copy(
            kind = kind,
            title = if (draft.title.isBlank() && kind == EventKind.Trip) place else draft.title,
            fields = nextFields,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (isNew) R.string.event_new_title else R.string.event_edit_title,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (photoCount > 0) {
                    Text(
                        text = stringResource(R.string.event_prefill_hint, photoCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.event_kind),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EventKind.entries.forEach { kind ->
                        FilterChip(
                            selected = draft.kind == kind,
                            onClick = { changeKind(kind) },
                            label = { Text(stringResource(kind.label)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { draft = draft.copy(title = it) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.event_name)) },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.startedOn,
                        onValueChange = { draft = draft.copy(startedOn = it) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.event_started_on)) },
                        placeholder = { Text("2026-11-07") },
                    )
                    OutlinedTextField(
                        value = draft.endedOn,
                        onValueChange = { draft = draft.copy(endedOn = it) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.event_ended_on)) },
                        placeholder = { Text("2026-11-07") },
                    )
                }
                OutlinedTextField(
                    value = draft.note,
                    onValueChange = { draft = draft.copy(note = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.event_note)) },
                    minLines = 2,
                )
                fieldsFor(draft.kind).forEach { field ->
                    EventFieldEditor(
                        field = field,
                        value = draft.field(field.id),
                        onValueChange = { value -> draft = draft.withField(field.id, value) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = draft.title.isNotBlank(),
                onClick = { onSave(draft) },
            ) {
                Text(
                    stringResource(
                        if (isNew) R.string.event_create else R.string.event_save,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun EventFieldEditor(
    field: EventField,
    value: String,
    onValueChange: (String) -> Unit,
) {
    if (field.type == EventFieldType.Choice) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(field.label),
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                field.choices.forEach { choice ->
                    FilterChip(
                        selected = value == choice.value,
                        onClick = {
                            onValueChange(if (value == choice.value) "" else choice.value)
                        },
                        label = {
                            Text(choice.label?.let { stringResource(it) } ?: choice.value)
                        },
                    )
                }
            }
        }
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(field.label)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = when (field.type) {
                    EventFieldType.Integer -> KeyboardType.Number
                    EventFieldType.Decimal -> KeyboardType.Decimal
                    else -> KeyboardType.Text
                },
            ),
            supportingText = if (field.multiple) {
                { Text(stringResource(R.string.event_multi_value_hint)) }
            } else {
                null
            },
        )
    }
}

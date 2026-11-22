package io.github.shaoxianshi.gallery.ui.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.shaoxianshi.gallery.core.data.events.EventDraft
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.ui.dialogs.AssignEventDialog
import io.github.shaoxianshi.gallery.ui.dialogs.EditEventsDialog
import io.github.shaoxianshi.gallery.ui.dialogs.EditSingleEventDialog
import io.github.shaoxianshi.gallery.ui.dialogs.NewEventDialog

/** 事件相关对话框：新建、管理、编辑单个事件、把选中照片分配给事件。 */
@Composable
internal fun GalleryEventOverlay(
    showNewEvent: Boolean,
    newEventKind: EventKind,
    currentTargets: () -> List<ScannedPhoto>,
    titlePrefill: String,
    showEditEvents: Boolean,
    events: List<EventEntity>,
    editingEvent: EventEntity?,
    assignTargets: List<ScannedPhoto>?,
    onDismissNew: () -> Unit,
    onSaveNew: (EventDraft, List<ScannedPhoto>) -> Unit,
    onDismissEditEvents: () -> Unit,
    onChooseEditEvent: (EventEntity) -> Unit,
    onDeleteEvent: (EventEntity) -> Unit,
    onDismissEditingEvent: () -> Unit,
    onSaveEvent: (EventEntity, EventDraft) -> Unit,
    onAssign: (List<ScannedPhoto>, List<EventEntity>) -> Unit,
    onNewEventFromAssign: (EventKind) -> Unit,
    onDismissAssign: () -> Unit,
) {
    if (showNewEvent) {
        val targets = remember(showNewEvent, titlePrefill) { currentTargets() }
        NewEventDialog(
            targets = targets,
            titlePrefill = titlePrefill,
            kind = newEventKind,
            onDismiss = onDismissNew,
            onSave = { draft -> onSaveNew(draft, targets) },
        )
    }

    if (showEditEvents) {
        EditEventsDialog(
            events = events,
            onEdit = onChooseEditEvent,
            onDelete = onDeleteEvent,
            onDismiss = onDismissEditEvents,
        )
    }

    editingEvent?.let { event ->
        EditSingleEventDialog(
            event = event,
            onDismiss = onDismissEditingEvent,
            onSave = { draft -> onSaveEvent(event, draft) },
        )
    }

    assignTargets?.takeIf { !showNewEvent }?.let { targets ->
        AssignEventDialog(
            events = events,
            onAssign = { selected -> onAssign(targets, selected) },
            onNewEvent = onNewEventFromAssign,
            onDismiss = onDismissAssign,
        )
    }
}

package io.github.shaoxianshi.gallery.ui.gallery

import android.content.Context
import android.net.Uri
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.events.EventDraft
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.index.PhotoDao
import io.github.shaoxianshi.gallery.core.data.index.withEventBindings
import io.github.shaoxianshi.gallery.core.data.index.withStored
import io.github.shaoxianshi.gallery.core.data.saf.DesktopEventSync
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 事件的读写。桌面 events.db 是数据源，Room/照片状态只是刷新出来的镜像。 */
internal class EventActions(
    private val context: Context,
    private val scope: CoroutineScope,
    private val photoDao: PhotoDao,
    private val libraryUri: () -> String,
    private val photos: () -> List<ScannedPhoto>,
    private val viewerPhotos: () -> List<ScannedPhoto>,
    private val onPhotos: (List<ScannedPhoto>) -> Unit,
    private val onViewerPhotos: (List<ScannedPhoto>) -> Unit,
    private val onEvents: (List<EventEntity>) -> Unit,
    private val onToast: (Int) -> Unit,
) {
    fun create(
        draft: EventDraft,
        targets: List<ScannedPhoto>,
        onSuccess: () -> Unit = {},
    ) {
        if (draft.title.isBlank()) return
        write(
            operation = {
                DesktopEventSync.create(
                    context = context,
                    treeUri = Uri.parse(libraryUri()),
                    dao = photoDao,
                    draft = draft,
                    targets = targets.map { it.relPath },
                )
            },
            successToast = R.string.event_saved,
            onSuccess = onSuccess,
        )
    }

    fun update(event: EventEntity, draft: EventDraft) {
        if (draft.title.isBlank()) return
        write(
            operation = {
                DesktopEventSync.update(
                    context = context,
                    treeUri = Uri.parse(libraryUri()),
                    dao = photoDao,
                    event = event,
                    draft = draft,
                )
            },
            successToast = R.string.event_saved,
        )
    }

    fun delete(event: EventEntity) {
        write(
            operation = {
                DesktopEventSync.delete(
                    context = context,
                    treeUri = Uri.parse(libraryUri()),
                    dao = photoDao,
                    event = event,
                )
            },
            successToast = R.string.event_deleted,
        )
    }

    fun assign(targets: List<ScannedPhoto>, event: EventEntity, onSuccess: () -> Unit = {}) {
        assignMany(targets, listOf(event), onSuccess)
    }

    fun assignMany(
        targets: List<ScannedPhoto>,
        events: List<EventEntity>,
        onSuccess: () -> Unit = {},
    ) {
        if (events.isEmpty()) return
        write(
            operation = {
                var failure: String? = null
                events.forEach { event ->
                    val status = DesktopEventSync.assign(
                        context = context,
                        treeUri = Uri.parse(libraryUri()),
                        dao = photoDao,
                        event = event,
                        targets = targets.map { it.relPath },
                    )
                    if (!status.ok) failure = status.error
                }
                DesktopEventSync.Status(error = failure)
            },
            successToast = R.string.event_saved,
            onSuccess = onSuccess,
        )
    }

    fun setCover(event: EventEntity, photoUri: String, onSuccess: () -> Unit = {}) {
        setCoverMany(listOf(event), photoUri, onSuccess)
    }

    fun setCoverMany(
        events: List<EventEntity>,
        photoUri: String,
        onSuccess: () -> Unit = {},
    ) {
        if (events.isEmpty()) return
        val relPath = photos().firstOrNull { it.uri.toString() == photoUri }?.relPath
        if (relPath == null) {
            onToast(R.string.event_sync_failed)
            return
        }
        write(
            operation = {
                var failure: String? = null
                events.forEach { event ->
                    val status = DesktopEventSync.setCover(
                        context = context,
                        treeUri = Uri.parse(libraryUri()),
                        dao = photoDao,
                        event = event,
                        relPath = relPath,
                    )
                    if (!status.ok) failure = status.error
                }
                DesktopEventSync.Status(error = failure)
            },
            successToast = R.string.event_cover_done,
            onSuccess = onSuccess,
        )
    }


    fun leave(
        targets: List<ScannedPhoto>,
        event: EventEntity,
        onSuccess: () -> Unit = {},
    ) {
        leaveMany(targets, listOf(event), onSuccess)
    }

    fun leaveMany(
        targets: List<ScannedPhoto>,
        events: List<EventEntity>,
        onSuccess: () -> Unit = {},
    ) {
        if (events.isEmpty()) return
        write(
            operation = {
                var failure: String? = null
                events.forEach { event ->
                    val status = DesktopEventSync.leave(
                        context = context,
                        treeUri = Uri.parse(libraryUri()),
                        dao = photoDao,
                        event = event,
                        targets = targets.map { it.relPath },
                    )
                    if (!status.ok) failure = status.error
                }
                DesktopEventSync.Status(error = failure)
            },
            successToast = R.string.event_left,
            onSuccess = onSuccess,
        )
    }

    fun clearCover(event: EventEntity, onSuccess: () -> Unit = {}) {
        write(
            operation = {
                DesktopEventSync.clearCover(
                    context = context,
                    treeUri = Uri.parse(libraryUri()),
                    dao = photoDao,
                    event = event,
                )
            },
            successToast = R.string.event_cover_cleared,
            onSuccess = onSuccess,
        )
    }

    private fun write(
        operation: suspend () -> DesktopEventSync.Status,
        successToast: Int,
        onSuccess: () -> Unit = {},
    ) {
        scope.launch {
            val status = withContext(Dispatchers.IO) { operation() }
            if (!status.ok) {
                android.util.Log.w("Gallery", "desktop event write failed: ${status.error}")
                onToast(R.string.event_sync_failed)
                return@launch
            }
            refreshAfterSync()
            onSuccess()
            onToast(successToast)
        }
    }

    private suspend fun refreshAfterSync() {
        onEvents(withContext(Dispatchers.IO) { photoDao.events() })
        val stored = withContext(Dispatchers.IO) {
            photoDao.all().associateBy { it.uri }
        }
        val bindings = withContext(Dispatchers.IO) {
            photoDao.eventBindings().groupBy { it.relPath }
        }
        fun ScannedPhoto.refreshed(): ScannedPhoto {
            return withStored(stored[uri.toString()])
                .withEventBindings(bindings[relPath].orEmpty())
        }
        onPhotos(photos().map { it.refreshed() })
        onViewerPhotos(viewerPhotos().map { it.refreshed() })
    }
}

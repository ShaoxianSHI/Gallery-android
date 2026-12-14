package io.github.shaoxianshi.gallery.ui.gallery

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.index.PhotoDao
import io.github.shaoxianshi.gallery.core.data.saf.DesktopEventSync
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.SafJournal
import io.github.shaoxianshi.gallery.core.data.saf.TrashService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 删除流程：准备系统回收站请求、永久删除、确认回收站后的索引清理。 */
internal class DeleteActions(
    private val context: Context,
    private val scope: CoroutineScope,
    private val photoDao: PhotoDao,
    private val libraryUri: StateFlow<String>,
    private val photos: StateFlow<List<ScannedPhoto>>,
    private val viewerPhotos: StateFlow<List<ScannedPhoto>>,
    private val sink: GalleryStateSink,
    private val onPrepared: (DeleteRequest) -> Unit,
) {
    fun prepare(items: List<ScannedPhoto>) {
        if (items.isEmpty()) return
        scope.launch {
            val sender = withContext(Dispatchers.IO) {
                TrashService.prepareTrash(context, items)
            }
            onPrepared(DeleteRequest(items, sender))
        }
    }

    fun permanentDelete(items: List<ScannedPhoto>) {
        scope.launch {
            val succeeded = withContext(Dispatchers.IO) {
                items.filter { photo ->
                    runCatching {
                        DocumentsContract.deleteDocument(context.contentResolver, photo.uri)
                    }.getOrDefault(false)
                }
            }
            val paths = succeeded.map { it.relPath }.toSet()
            withContext(Dispatchers.IO) {
                photoDao.deleteWithFts(
                    succeeded.map { it.uri.toString() },
                    succeeded.map { DesktopEventSync.normalizeRelPath(it.relPath) },
                )
                succeeded.forEach { photo ->
                    SafJournal.appendDelete(
                        context,
                        Uri.parse(libraryUri.value),
                        photo.relPath,
                        photo.size,
                        "permanent",
                    )
                }
            }
            sink.setPhotos(photos.value.filterNot { it.relPath in paths })
            sink.setViewerPhotos(viewerPhotos.value.filterNot { it.relPath in paths })
            if (succeeded.isNotEmpty()) sink.setViewerIndex(null)
            if (succeeded.size < items.size) {
                Toast.makeText(
                    context,
                    context.getString(
                        R.string.delete_some_failed,
                        succeeded.size,
                        items.size,
                    ),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    fun finishTrash(items: List<ScannedPhoto>) {
        if (items.isEmpty()) return
        scope.launch {
            val paths = items.map { it.relPath }.toSet()
            withContext(Dispatchers.IO) {
                photoDao.deleteWithFts(
                    items.map { it.uri.toString() },
                    items.map { DesktopEventSync.normalizeRelPath(it.relPath) },
                )
                items.forEach { photo ->
                    SafJournal.appendDelete(
                        context,
                        Uri.parse(libraryUri.value),
                        photo.relPath,
                        photo.size,
                        "system_trash",
                    )
                }
            }
            sink.setPhotos(photos.value.filterNot { it.relPath in paths })
            sink.setViewerPhotos(viewerPhotos.value.filterNot { it.relPath in paths })
            sink.setViewerIndex(null)
        }
    }
}

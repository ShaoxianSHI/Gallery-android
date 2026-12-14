package io.github.shaoxianshi.gallery.ui.gallery

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.collation.PinyinKey
import io.github.shaoxianshi.gallery.core.data.index.PhotoDao
import io.github.shaoxianshi.gallery.core.data.index.toEntity
import io.github.shaoxianshi.gallery.core.data.saf.DesktopEventSync
import io.github.shaoxianshi.gallery.core.data.saf.DocumentPaths
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 单张/批量文件的写操作：收藏、重命名、复制/移动到相册。 */
internal class PhotoWriteActions(
    private val context: Context,
    private val scope: CoroutineScope,
    private val photoDao: PhotoDao,
    private val libraryUri: StateFlow<String>,
    private val photos: StateFlow<List<ScannedPhoto>>,
    private val viewerPhotos: StateFlow<List<ScannedPhoto>>,
    private val sink: GalleryStateSink,
    private val onScan: () -> Unit,
    private val onToast: (Int) -> Unit,
    private val onToastText: (String) -> Unit,
) {
    fun toggleFavorite(photo: ScannedPhoto) {
        val next = !photo.favorite
        sink.setPhotos(
            photos.value.map { if (it.relPath == photo.relPath) it.copy(favorite = next) else it },
        )
        sink.setViewerPhotos(
            viewerPhotos.value.map {
                if (it.relPath == photo.relPath) it.copy(favorite = next) else it
            },
        )
        scope.launch {
            withContext(Dispatchers.IO) {
                photoDao.setFavorite(photo.uri.toString(), next)
            }
        }
    }

    fun rename(photo: ScannedPhoto, raw: String) {
        val newName = resolveRenameTarget(photo.name, raw)
        when {
            newName == null -> onToast(R.string.rename_failed)
            newName == photo.name -> Unit
            else -> scope.launch {
                val renamed = withContext(Dispatchers.IO) {
                    runCatching {
                        DocumentsContract.renameDocument(
                            context.contentResolver,
                            photo.uri,
                            newName,
                        )
                    }.onFailure {
                        android.util.Log.w("Gallery", "rename failed: $newName", it)
                    }.getOrNull()
                }
                if (renamed == null) {
                    onToast(R.string.rename_failed)
                    return@launch
                }
                val folder = photo.relPath.substringBeforeLast('/', "")
                val newRelPath = if (folder.isEmpty()) newName else "$folder/$newName"
                val updated = photo.copy(
                    uri = renamed,
                    name = newName,
                    relPath = newRelPath,
                    namePinyin = PinyinKey.of(newName),
                )
                withContext(Dispatchers.IO) {
                    photoDao.deleteWithFts(listOf(photo.uri.toString()))
                    photoDao.upsertEnriched(listOf(updated.toEntity()))
                }
                if (photo.hasEventBinding()) {
                    relocateBinding(photo.relPath, newRelPath)
                }
                sink.setPhotos(photos.value.map { if (it.relPath == photo.relPath) updated else it })
                sink.setViewerPhotos(
                    viewerPhotos.value.map { if (it.relPath == photo.relPath) updated else it },
                )
                onToast(R.string.rename_done)
            }
        }
    }

    fun createAlbum(parentFolder: String, rawName: String) {
        val name = rawName.trim()
        if (name.isBlank() || '/' in name || '\\' in name) {
            onToast(R.string.album_create_failed)
            return
        }
        val parent = albumParent(parentFolder)
        if (parent == null) {
            onToast(R.string.album_create_failed)
            return
        }
        scope.launch {
            val created = withContext(Dispatchers.IO) {
                runCatching {
                    DocumentsContract.createDocument(
                        context.contentResolver,
                        parent,
                        Document.MIME_TYPE_DIR,
                        name,
                    )
                }.onFailure {
                    android.util.Log.w("Gallery", "create album failed: $name", it)
                }.getOrNull()
            }
            if (created == null) {
                onToast(R.string.album_create_failed)
            } else {
                onToast(R.string.album_created)
                onScan()
            }
        }
    }

    fun renameAlbum(folder: String, rawName: String, onSuccess: () -> Unit = {}) {
        val name = rawName.trim()
        val current = folder.substringAfterLast('/')
        if (name.isBlank() || '/' in name || '\\' in name) {
            onToast(R.string.album_rename_failed)
            return
        }
        if (name == current) {
            onSuccess()
            return
        }
        val target = albumParent(folder)
        if (target == null) {
            onToast(R.string.album_rename_failed)
            return
        }
        scope.launch {
            val renamed = withContext(Dispatchers.IO) {
                runCatching {
                    DocumentsContract.renameDocument(context.contentResolver, target, name)
                }.onFailure {
                    android.util.Log.w("Gallery", "rename album failed: $folder -> $name", it)
                }.getOrNull()
            }
            if (renamed == null) {
                onToast(R.string.album_rename_failed)
            } else {
                onSuccess()
                onToast(R.string.album_renamed)
                onScan()
            }
        }
    }


    fun copyMany(items: List<ScannedPhoto>, folder: String) {
        if (items.isEmpty()) return
        val parent = albumParent(folder)
        if (parent == null) {
            onToast(R.string.copy_failed)
            return
        }
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                items.count { photo -> copyFile(photo, parent, photo.name) }
            }
            if (copied > 0) {
                onToast(R.string.copy_done)
                onScan()
            } else {
                onToast(R.string.copy_failed)
            }
        }
    }

    private fun copyFile(photo: ScannedPhoto, parent: Uri?, name: String): Boolean {
        if (parent == null) return false
        var created: Uri? = null
        return runCatching {
            val resolver = context.contentResolver
            val target = DocumentsContract.createDocument(
                resolver,
                parent,
                photo.mimeType.ifBlank { "application/octet-stream" },
                name,
            ) ?: return@runCatching false
            created = target
            resolver.openInputStream(photo.uri)?.use { input ->
                resolver.openOutputStream(target)?.use { output -> input.copyTo(output) }
                    ?: return@runCatching false
            } ?: return@runCatching false
            true
        }.onFailure {
            android.util.Log.w("Gallery", "copy failed: ${photo.name}", it)
        }.getOrDefault(false).also { ok ->
            // 拷贝失败不留空文件/半截文件；下一次扫描也不会把它当成有效照片。
            if (!ok) {
                created?.let { target ->
                    runCatching {
                        DocumentsContract.deleteDocument(context.contentResolver, target)
                    }
                }
            }
        }
    }

    fun copyToAlbum(photo: ScannedPhoto, folder: String) {
        val parent = albumParent(folder)
        if (parent == null) {
            onToast(R.string.copy_failed)
            return
        }
        scope.launch {
            val copied = withContext(Dispatchers.IO) { copyFile(photo, parent, photo.name) }
            if (copied) {
                onToast(R.string.copy_done)
                onScan()
            } else {
                onToast(R.string.copy_failed)
            }
        }
    }

    fun moveToAlbum(photo: ScannedPhoto, folder: String) {
        val parent = albumParent(folder)
        val tree = Uri.parse(libraryUri.value)
        val sourceParent = runCatching {
            DocumentPaths.parentDocumentId(DocumentsContract.getDocumentId(photo.uri))
                ?.let { DocumentsContract.buildDocumentUriUsingTree(tree, it) }
        }.getOrNull()
        if (parent == null || sourceParent == null) {
            onToast(R.string.move_failed)
            return
        }
        scope.launch {
            val moved = withContext(Dispatchers.IO) {
                runCatching {
                    DocumentsContract.moveDocument(
                        context.contentResolver,
                        photo.uri,
                        sourceParent,
                        parent,
                    )
                }.getOrNull()
            }
            if (moved == null) {
                onToast(R.string.move_failed)
                return@launch
            }
            val newRelPath = if (folder.isBlank()) photo.name else "$folder/${photo.name}"
            val updated = photo.copy(uri = moved, folder = folder, relPath = newRelPath)
            withContext(Dispatchers.IO) {
                photoDao.deleteWithFts(listOf(photo.uri.toString()))
                photoDao.upsertEnriched(listOf(updated.toEntity()))
            }
            if (photo.hasEventBinding()) {
                relocateBinding(photo.relPath, newRelPath)
            }
            onToast(R.string.move_done)
            sink.setViewerIndex(null)
            onScan()
        }
    }

    fun moveMany(items: List<ScannedPhoto>, folder: String) {
        val parent = albumParent(folder)
        if (parent == null) {
            onToast(R.string.move_failed)
            return
        }
        val tree = Uri.parse(libraryUri.value)
        scope.launch {
            val moved = withContext(Dispatchers.IO) {
                items.mapNotNull { photo ->
                    runCatching {
                        val parentId = DocumentPaths.parentDocumentId(
                            DocumentsContract.getDocumentId(photo.uri),
                        ) ?: return@runCatching null
                        val sourceParent = DocumentsContract.buildDocumentUriUsingTree(tree, parentId)
                        val newUri = DocumentsContract.moveDocument(
                            context.contentResolver,
                            photo.uri,
                            sourceParent,
                            parent,
                        )
                        if (newUri != null) photo to newUri else null
                    }.onFailure {
                        android.util.Log.w("Gallery", "batch move failed", it)
                    }.getOrNull()
                }
            }
            val bindingMoves = HashMap<String, String>(moved.size)
            moved.forEach { (photo, uri) ->
                val newRelPath = if (folder.isBlank()) photo.name else "$folder/${photo.name}"
                val updated = photo.copy(uri = uri, folder = folder, relPath = newRelPath)
                if (photo.hasEventBinding()) {
                    bindingMoves[DesktopEventSync.normalizeRelPath(photo.relPath)] =
                        DesktopEventSync.normalizeRelPath(newRelPath)
                }
                withContext(Dispatchers.IO) {
                    photoDao.deleteWithFts(listOf(photo.uri.toString()))
                    photoDao.upsertEnriched(listOf(updated.toEntity()))
                }
            }
            relocateBindings(bindingMoves)
            val failed = items.size - moved.size
            when {
                moved.isEmpty() -> onToast(R.string.move_failed)
                failed > 0 -> onToastText(
                    context.getString(R.string.move_some_failed, moved.size, failed),
                )
                else -> onToast(R.string.move_done)
            }
            if (moved.isNotEmpty()) onScan()
        }
    }

    /** 文件路径变了以后，把桌面 events.db 与本地 photo_events 的绑定一起迁移。 */
    private suspend fun relocateBindings(mapping: Map<String, String>) {
        if (mapping.isEmpty()) return
        val tree = libraryUri.value.takeIf { it.isNotBlank() }?.let(Uri::parse) ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                DesktopEventSync.relocatePaths(context, tree, photoDao, mapping)
            }.onFailure {
                android.util.Log.w("Gallery", "relocate event paths failed", it)
            }
        }
    }

    private suspend fun relocateBinding(oldPath: String, newPath: String) {
        val oldNormalized = DesktopEventSync.normalizeRelPath(oldPath)
        val newNormalized = DesktopEventSync.normalizeRelPath(newPath)
        if (oldNormalized == newNormalized) return
        withContext(Dispatchers.IO) {
            photoDao.updatePhotoEventPath(oldNormalized, newNormalized)
        }
        relocateBindings(mapOf(oldNormalized to newNormalized))
    }

    private fun ScannedPhoto.hasEventBinding(): Boolean =
        eventIds.isNotEmpty() || !eventName.isNullOrBlank() || eventId != null

    private fun albumParent(folder: String): Uri? {
        return runCatching {
            val tree = Uri.parse(libraryUri.value)
            val rootId = DocumentsContract.getTreeDocumentId(tree)
            val targetId = DocumentPaths.childDocumentId(rootId, folder) ?: return@runCatching null
            DocumentsContract.buildDocumentUriUsingTree(tree, targetId)
        }.getOrNull()
    }
}

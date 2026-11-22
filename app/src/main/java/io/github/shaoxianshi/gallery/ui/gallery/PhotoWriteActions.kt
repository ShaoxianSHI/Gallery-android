package io.github.shaoxianshi.gallery.ui.gallery

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.collation.PinyinKey
import io.github.shaoxianshi.gallery.core.data.index.PhotoDao
import io.github.shaoxianshi.gallery.core.data.index.toEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 单张/批量文件的写操作：收藏、重命名、复制/移动到相册。 */
internal class PhotoWriteActions(
    private val context: Context,
    private val scope: CoroutineScope,
    private val photoDao: PhotoDao,
    private val libraryUri: () -> String,
    private val photos: () -> List<ScannedPhoto>,
    private val viewerPhotos: () -> List<ScannedPhoto>,
    private val onPhotos: (List<ScannedPhoto>) -> Unit,
    private val onViewerPhotos: (List<ScannedPhoto>) -> Unit,
    private val onViewerClosed: () -> Unit,
    private val onScan: () -> Unit,
    private val onToast: (Int) -> Unit,
) {
    fun toggleFavorite(photo: ScannedPhoto) {
        val next = !photo.favorite
        onPhotos(
            photos().map { if (it.relPath == photo.relPath) it.copy(favorite = next) else it },
        )
        onViewerPhotos(
            viewerPhotos().map {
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
        val trimmed = raw.trim()
        val extension = photo.name.substringAfterLast('.', "")
        val newName = when {
            trimmed.isBlank() || '/' in trimmed || '\\' in trimmed -> null
            '.' in trimmed -> trimmed
            extension.isNotBlank() -> "$trimmed.$extension"
            else -> trimmed
        }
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
                onPhotos(photos().map { if (it.relPath == photo.relPath) updated else it })
                onViewerPhotos(
                    viewerPhotos().map { if (it.relPath == photo.relPath) updated else it },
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


    fun duplicateMany(items: List<ScannedPhoto>) {
        if (items.isEmpty()) return
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                items.count { photo -> copyFile(photo, photoParent(photo), duplicateName(photo.name)) }
            }
            if (copied > 0) {
                onToast(R.string.duplicate_done)
                onScan()
            } else {
                onToast(R.string.duplicate_failed)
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

    private fun duplicateName(name: String): String {
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val extension = if (dot > 0) name.substring(dot) else ""
        return context.getString(R.string.duplicate_name, base) + extension
    }

    private fun photoParent(photo: ScannedPhoto): Uri? {
        return runCatching {
            val tree = Uri.parse(libraryUri())
            val sourceId = DocumentsContract.getDocumentId(photo.uri)
            val parentId = sourceId.substringBeforeLast('/', "")
            if (parentId.isBlank()) null
            else DocumentsContract.buildDocumentUriUsingTree(tree, parentId)
        }.getOrNull()
    }

    private fun copyFile(photo: ScannedPhoto, parent: Uri?, name: String): Boolean {
        if (parent == null) return false
        return runCatching {
            val resolver = context.contentResolver
            val created = DocumentsContract.createDocument(
                resolver,
                parent,
                photo.mimeType.ifBlank { "application/octet-stream" },
                name,
            ) ?: return@runCatching false
            resolver.openInputStream(photo.uri)?.use { input ->
                resolver.openOutputStream(created)?.use { output -> input.copyTo(output) }
            } ?: return@runCatching false
            true
        }.onFailure {
            android.util.Log.w("Gallery", "copy failed: ${photo.name}", it)
        }.getOrDefault(false)
    }

    fun copyToAlbum(photo: ScannedPhoto, folder: String) {
        val parent = albumParent(folder)
        if (parent == null) {
            onToast(R.string.copy_failed)
            return
        }
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val created = DocumentsContract.createDocument(
                        resolver,
                        parent,
                        photo.mimeType.ifBlank { "application/octet-stream" },
                        photo.name,
                    ) ?: return@runCatching false
                    resolver.openInputStream(photo.uri)?.use { input ->
                        resolver.openOutputStream(created)?.use { output ->
                            input.copyTo(output)
                        }
                    } ?: return@runCatching false
                    true
                }.onFailure {
                    android.util.Log.w("Gallery", "copy failed", it)
                }.getOrDefault(false)
            }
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
        val tree = Uri.parse(libraryUri())
        val sourceParent = runCatching {
            val sourceId = DocumentsContract.getDocumentId(photo.uri)
            val sourceParentId = sourceId.substringBeforeLast('/', "")
            if (sourceParentId.isBlank()) {
                null
            } else {
                DocumentsContract.buildDocumentUriUsingTree(tree, sourceParentId)
            }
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
            onToast(R.string.move_done)
            onViewerClosed()
            onScan()
        }
    }

    fun moveMany(items: List<ScannedPhoto>, folder: String) {
        val parent = albumParent(folder)
        if (parent == null) {
            onToast(R.string.move_failed)
            return
        }
        val tree = Uri.parse(libraryUri())
        scope.launch {
            val moved = withContext(Dispatchers.IO) {
                items.mapNotNull { photo ->
                    runCatching {
                        val sourceId = DocumentsContract.getDocumentId(photo.uri)
                        val sourceParentId = sourceId.substringBeforeLast('/', "")
                        if (sourceParentId.isBlank()) return@runCatching null
                        val sourceParent = DocumentsContract.buildDocumentUriUsingTree(
                            tree,
                            sourceParentId,
                        )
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
            moved.forEach { (photo, uri) ->
                val newRelPath = if (folder.isBlank()) photo.name else "$folder/${photo.name}"
                val updated = photo.copy(uri = uri, folder = folder, relPath = newRelPath)
                withContext(Dispatchers.IO) {
                    photoDao.deleteWithFts(listOf(photo.uri.toString()))
                    photoDao.upsertEnriched(listOf(updated.toEntity()))
                }
            }
            if (moved.isNotEmpty()) {
                onToast(R.string.move_done)
                onScan()
            } else {
                onToast(R.string.move_failed)
            }
        }
    }

    private fun albumParent(folder: String): Uri? {
        return runCatching {
            val tree = Uri.parse(libraryUri())
            val rootId = DocumentsContract.getTreeDocumentId(tree)
            val targetId = if (folder.isBlank()) rootId else "$rootId/$folder"
            DocumentsContract.buildDocumentUriUsingTree(tree, targetId)
        }.getOrNull()
    }
}

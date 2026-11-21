package io.github.shaoxianshi.gallery.core.data.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.File

/**
 * `.gallery` 下 SQLite 文件的只读快照工具。events.db / index.db 共用：
 * 复制主文件与 WAL/SHM，读写都按 SAF 文档 id 找人，不猜真实路径。
 */
internal object DesktopDbSnapshot {
    data class Snapshot(
        val main: ByteArray,
        val wal: ByteArray? = null,
        val shm: ByteArray? = null,
    )

    data class Files(
        val main: File,
        val wal: File,
        val shm: File,
    )

    fun read(context: Context, treeUri: Uri, fileName: String): Snapshot? {
        val resolver = context.contentResolver
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val gallery = findChild(resolver, treeUri, rootId, ".gallery", directory = true)
            ?: return null
        val mainId = findChild(resolver, treeUri, gallery, fileName, directory = false)
            ?: return null
        val main = readBytes(resolver, documentUri(treeUri, mainId)) ?: return null
        val walId = findChild(resolver, treeUri, gallery, "$fileName-wal", directory = false)
        val shmId = findChild(resolver, treeUri, gallery, "$fileName-shm", directory = false)
        return Snapshot(
            main = main,
            wal = walId?.let { readBytes(resolver, documentUri(treeUri, it)) },
            shm = shmId?.let { readBytes(resolver, documentUri(treeUri, it)) },
        )
    }

    fun materialize(
        context: Context,
        dirName: String,
        fileName: String,
        snapshot: Snapshot,
    ): Files {
        val dir = File(context.cacheDir, dirName).apply {
            deleteRecursively()
            mkdirs()
        }
        val main = File(dir, fileName)
        val wal = File(dir, "$fileName-wal")
        val shm = File(dir, "$fileName-shm")
        main.writeBytes(snapshot.main)
        snapshot.wal?.let { wal.writeBytes(it) }
        snapshot.shm?.let { shm.writeBytes(it) }
        return Files(main, wal, shm)
    }

    fun cleanup(files: Files) {
        files.main.delete()
        files.wal.delete()
        files.shm.delete()
    }

    fun documentUri(treeUri: Uri, documentId: String): Uri {
        return DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
    }

    fun readBytes(resolver: ContentResolver, uri: Uri): ByteArray? {
        return runCatching {
            resolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
    }

    fun findChild(
        resolver: ContentResolver,
        treeUri: Uri,
        parentId: String,
        name: String,
        directory: Boolean,
    ): String? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        resolver.query(
            childrenUri,
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_DOCUMENT_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) != name) continue
                val isDir = cursor.getString(mimeIndex) == Document.MIME_TYPE_DIR
                if (isDir == directory) return cursor.getString(idIndex)
            }
        }
        return null
    }
}

package io.github.shaoxianshi.gallery.core.data.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import org.json.JSONObject
import java.time.LocalDate
import java.time.OffsetDateTime

/**
 * 把 Android 的写操作记到 `.gallery/journal/android/YYYY-MM-DD.jsonl`。
 *
 * 桌面端的撤销栈只读 `journal/` 顶层 `*.jsonl`，所以子目录不会污染它。
 * 记账失败不影响删除本身，返回 `false` 由调用方决定是否提示。
 */
object SafJournal {
    fun appendDelete(
        context: Context,
        treeUri: Uri,
        relPath: String,
        size: Long,
        mode: String,
    ): Boolean {
        val line = JSONObject()
            .put("ts", OffsetDateTime.now().toString())
            .put("action", "delete")
            .put("path", relPath)
            .put("size", size)
            .put("result", "ok")
            .put("mode", mode)
            .toString()
        return append(context, treeUri, line)
    }

    private fun append(context: Context, treeUri: Uri, line: String): Boolean {
        return runCatching {
            val resolver = context.contentResolver
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            val gallery = findChild(resolver, treeUri, rootId, ".gallery", directory = true)
                ?: return false
            val journal = findOrCreateDir(resolver, treeUri, gallery, "journal")
                ?: return false
            val android = findOrCreateDir(resolver, treeUri, journal, "android")
                ?: return false
            val fileName = "${LocalDate.now()}.jsonl"
            val fileId = findChild(resolver, treeUri, android, fileName, directory = false)
                ?: DocumentsContract.createDocument(
                    resolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, android),
                    "application/octet-stream",
                    fileName,
                )?.let { DocumentsContract.getDocumentId(it) }
                ?: return false
            val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, fileId)
            resolver.openOutputStream(fileUri, "wa")?.bufferedWriter(Charsets.UTF_8)?.use {
                it.appendLine(line)
            }
            true
        }.getOrDefault(false)
    }

    private fun findOrCreateDir(
        resolver: ContentResolver,
        treeUri: Uri,
        parentId: String,
        name: String,
    ): String? {
        findChild(resolver, treeUri, parentId, name, directory = true)?.let { return it }
        val created = DocumentsContract.createDocument(
            resolver,
            DocumentsContract.buildDocumentUriUsingTree(treeUri, parentId),
            Document.MIME_TYPE_DIR,
            name,
        ) ?: return null
        return DocumentsContract.getDocumentId(created)
    }

    private fun findChild(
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

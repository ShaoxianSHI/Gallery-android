package io.github.shaoxianshi.gallery.core.data.saf

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

/**
 * 在系统文件管理器中打开 SAF 目录。
 *
 * Android 没有统一的“打开文件夹”标准 action，DocumentsUI 支持用
 * `ACTION_VIEW` + 目录 document URI 打开指定目录；其他文件管理器不一定支持，
 * 所以优先显式启动 DocumentsUI，失败时退回普通 chooser。
 */
object SafFolders {
    private const val DOCUMENTS_UI_PACKAGE = "com.android.documentsui"

    fun folderUri(treeUri: Uri, folder: String?): Uri? {
        if (treeUri.scheme != "content") return null
        return runCatching {
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            val path = folder?.trim('/')?.takeIf { it.isNotBlank() }
            val documentId = if (path == null) rootId else "$rootId/$path"
            DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
        }.getOrNull()
    }

    fun openFolder(context: Context, treeUri: Uri, folder: String?): Boolean {
        val uri = folderUri(treeUri, folder) ?: return false
        val base = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val direct = Intent(base).setPackage(DOCUMENTS_UI_PACKAGE)
        if (runCatching { context.startActivity(direct) }.isSuccess) return true
        return runCatching {
            context.startActivity(Intent.createChooser(base, null))
            true
        }.getOrDefault(false)
    }
}

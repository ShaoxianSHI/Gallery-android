package io.github.shaoxianshi.gallery.core.data.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document

/**
 * 移动端专属配置 `.gallery/config-mobile.toml`。
 *
 * **只有 Android 写这个文件**；桌面端不读它（见 docs/01-数据契约.md）。
 * 这里只放“这台手机怎么看这个库”，不放库的语义；库级共享配置仍然只读 `config.toml`。
 */
object SafMobileConfig {
    data class MobileConfig(
        val columns: Int? = null,
        val groupColumns: Int? = null,
        val sortFacet: String? = null,
        val sortDescending: Boolean? = null,
        val sortDirections: String? = null,
        val groupFacet: String? = null,
    )

    fun read(context: Context, treeUri: Uri): MobileConfig? {
        return runCatching {
            val resolver = context.contentResolver
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            val gallery = findChild(resolver, treeUri, rootId, ".gallery", directory = true)
                ?: return null
            val fileId = findChild(
                resolver,
                treeUri,
                gallery,
                "config-mobile.toml",
                directory = false,
            ) ?: return null
            val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, fileId)
            val text = resolver.openInputStream(fileUri)?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() } ?: return null
            val parsed = org.tomlj.Toml.parse(text)
            if (parsed.hasErrors()) return null
            MobileConfig(
                columns = parsed.getTable("display")?.getLong("columns")?.toInt(),
                groupColumns = parsed.getTable("display")?.getLong("group_columns")?.toInt(),
                sortFacet = parsed.getTable("ui")?.getString("sort_facet"),
                sortDescending = parsed.getTable("ui")?.getBoolean("sort_descending"),
                sortDirections = parsed.getTable("ui")?.getString("sort_directions"),
                groupFacet = parsed.getTable("ui")?.getString("group_facet"),
            )
        }.getOrNull()
    }

    fun write(
        context: Context,
        treeUri: Uri,
        columns: Int,
        groupColumns: Int = 2,
        sortFacet: String,
        sortDescending: Boolean = false,
        sortDirections: String = "",
        groupFacet: String,
        searchScope: String = "library",
        groupLayout: String = "sections",
        groupLayouts: String = "",
    ): Boolean {
        return runCatching {
            val resolver = context.contentResolver
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            val gallery = findChild(resolver, treeUri, rootId, ".gallery", directory = true)
                ?: run {
                    android.util.Log.w("Gallery", "config-mobile: .gallery not found")
                    return false
                }
            val fileName = "config-mobile.toml"
            val existing = findChild(resolver, treeUri, gallery, fileName, directory = false)
            val created = existing == null
            val fileId = existing ?: DocumentsContract.createDocument(
                resolver,
                DocumentsContract.buildDocumentUriUsingTree(treeUri, gallery),
                "application/octet-stream",
                fileName,
            )?.let { DocumentsContract.getDocumentId(it) } ?: run {
                android.util.Log.w("Gallery", "config-mobile: createDocument returned null")
                return false
            }
            android.util.Log.d(
                "Gallery",
                "config-mobile: existing=$existing created=$created id=$fileId",
            )
            val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, fileId)
            resolver.openOutputStream(fileUri, "w")?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(
                    render(
                        columns = columns,
                        groupColumns = groupColumns,
                        sortFacet = sortFacet,
                        sortDescending = sortDescending,
                        sortDirections = sortDirections,
                        groupFacet = groupFacet,
                        searchScope = searchScope,
                        groupLayout = groupLayout,
                        groupLayouts = groupLayouts,
                    ),
                )
            }
            true
        }.onFailure {
            android.util.Log.w("Gallery", "config-mobile 写入失败", it)
        }.getOrDefault(false)
    }

    private fun render(
        columns: Int,
        groupColumns: Int,
        sortFacet: String,
        sortDescending: Boolean,
        sortDirections: String,
        groupFacet: String,
        searchScope: String,
        groupLayout: String,
        groupLayouts: String,
    ): String {
        return buildString {
            appendLine("# Gallery Android 的设备级配置。")
            appendLine("# 桌面端不读这个文件；这里只放“这台手机怎么看这个库”。")
            appendLine("schema = 1")
            appendLine()
            appendLine("[display]")
            appendLine("# 0 = 按屏幕宽度自动；2..6 = 固定列数")
            appendLine("columns = ${columns.coerceIn(2, 6)}")
            appendLine("group_columns = ${groupColumns.coerceIn(2, 4)}")
            appendLine("thumbnail_max_edge = 512")
            appendLine("theme = \"system\"")
            appendLine("dynamic_color = true")
            appendLine()
            appendLine("[ui]")
            appendLine("browse_mode = \"flat\"")
            appendLine("calendar_level = \"month\"")
            appendLine("sort_facet = \"$sortFacet\"")
            appendLine("sort_descending = $sortDescending")
            if (sortDirections.isNotBlank()) {
                appendLine("sort_directions = \"$sortDirections\"")
            }
            appendLine("group_facet = \"$groupFacet\"")
            appendLine("group_layout = \"$groupLayout\"")
            if (groupLayouts.isNotBlank()) {
                appendLine("group_layouts = \"$groupLayouts\"")
            }
            appendLine("search_scope = \"$searchScope\"")
            appendLine()
            appendLine("[viewer]")
            appendLine("show_chrome = true")
            appendLine("video_autoplay = false")
        }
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

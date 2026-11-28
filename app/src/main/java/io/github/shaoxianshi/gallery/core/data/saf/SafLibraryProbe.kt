package io.github.shaoxianshi.gallery.core.data.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import org.tomlj.Toml

/**
 * M1/M2 的 SAF 探针：只读地看一眼用户选的文件夹。
 *
 * 它不建索引、不改文件，只回答：
 * 1. 这个树 URI 能不能列目录；
 * 2. 直接子项有多少；
 * 3. 有没有 `.gallery/`、`config.toml`、`config-mobile.toml`；
 * 4. `config.toml` 里那几项共享配置读出来是什么。
 *
 * 这些答案决定 M2 能不能按设计继续走。
 */
data class LibraryProbe(
    val displayName: String?,
    val childCount: Int,
    val hasGalleryDir: Boolean,
    val hasConfigToml: Boolean,
    val hasConfigMobileToml: Boolean,
    val sharedConfig: SharedConfig? = null,
    val configError: String? = null,
    val error: String? = null,
) {
    val ok: Boolean get() = error == null
}

/**
 * `config.toml` 里 Android 需要读的那几项。
 *
 * **这是只读快照**：Android 不写这个文件（见 docs/01-数据契约.md）。
 * 字段为 `null` 表示文件里没写，按桌面端默认值处理。
 */
data class SharedConfig(
    val recursive: Boolean,
    val thumbnailMaxEdge: Long?,
    val maxCacheBytes: Long?,
    val movieSite: String?,
    val albumCovers: Map<String, String>,
    /** 放映间隔，1..30 秒；桌面默认 3 秒。 */
    val slideshowIntervalSeconds: Int,
    /** 放映时是否让屏幕常亮，桌面默认开。 */
    val slideshowKeepScreenOn: Boolean,
)

object SafLibraryProbe {
    private val CHILD_COLUMNS = arrayOf(
        Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_MIME_TYPE,
        Document.COLUMN_DOCUMENT_ID,
        Document.COLUMN_SIZE,
        Document.COLUMN_LAST_MODIFIED,
    )

    fun probe(context: Context, treeUri: Uri): LibraryProbe {
        return try {
            probeOrThrow(context.contentResolver, treeUri)
        } catch (error: Exception) {
            LibraryProbe(
                displayName = null,
                childCount = 0,
                hasGalleryDir = false,
                hasConfigToml = false,
                hasConfigMobileToml = false,
                error = error.message ?: error::class.java.simpleName,
            )
        }
    }

    private fun probeOrThrow(
        resolver: ContentResolver,
        treeUri: Uri,
    ): LibraryProbe {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = queryDocumentName(resolver, treeUri, rootId)
        val rootChildren = listChildren(resolver, treeUri, rootId)

        val gallery = rootChildren.firstOrNull {
            it.name == ".gallery" && it.isDirectory
        }

        var hasConfig = false
        var hasMobileConfig = false
        var sharedConfig: SharedConfig? = null
        var configError: String? = null
        if (gallery != null) {
            val galleryChildren = listChildren(resolver, treeUri, gallery.documentId)
            val config = galleryChildren.firstOrNull {
                it.name == "config.toml" && !it.isDirectory
            }
            hasConfig = config != null
            hasMobileConfig = galleryChildren.any {
                it.name == "config-mobile.toml" && !it.isDirectory
            }
            if (config != null) {
                try {
                    val text = readText(resolver, treeUri, config.documentId)
                    sharedConfig = parseSharedConfig(text)
                } catch (error: Exception) {
                    configError = error.message ?: error::class.java.simpleName
                }
            }
        }

        return LibraryProbe(
            displayName = rootName,
            childCount = rootChildren.size,
            hasGalleryDir = gallery != null,
            hasConfigToml = hasConfig,
            hasConfigMobileToml = hasMobileConfig,
            sharedConfig = sharedConfig,
            configError = configError,
        )
    }

    private fun parseSharedConfig(text: String): SharedConfig {
        val result = Toml.parse(text)
        if (result.hasErrors()) {
            throw IllegalArgumentException(
                result.errors().joinToString("；") { it.toString() },
            )
        }
        val covers = linkedMapOf<String, String>()
        result.getTable("album_covers")?.let { table ->
            for (key in table.keySet()) {
                table.getString(key)?.let { covers[key] = it }
            }
        }
        val slideshow = result.getTable("slideshow")
        return SharedConfig(
            recursive = result.getBoolean("recursive") ?: true,
            thumbnailMaxEdge = result.getLong("thumbnail_max_edge"),
            maxCacheBytes = result.getLong("max_cache_bytes"),
            movieSite = result.getString("movie_site"),
            albumCovers = covers,
            slideshowIntervalSeconds = (slideshow?.getLong("interval_seconds") ?: 3L)
                .toInt()
                .coerceIn(1, 30),
            slideshowKeepScreenOn = slideshow?.getBoolean("keep_screen_on") ?: true,
        )
    }

    private fun readText(
        resolver: ContentResolver,
        treeUri: Uri,
        documentId: String,
    ): String {
        val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
        return resolver.openInputStream(documentUri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        } ?: throw IllegalStateException("无法打开 $documentId")
    }

    private fun queryDocumentName(
        resolver: ContentResolver,
        treeUri: Uri,
        documentId: String,
    ): String? {
        val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
        resolver.query(
            documentUri,
            arrayOf(Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getString(0)
            }
        }
        return null
    }

    private fun listChildren(
        resolver: ContentResolver,
        treeUri: Uri,
        parentDocumentId: String,
    ): List<Child> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            parentDocumentId,
        )
        val result = mutableListOf<Child>()
        resolver.query(childrenUri, CHILD_COLUMNS, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_MIME_TYPE)
            val idIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_DOCUMENT_ID)
            while (cursor.moveToNext()) {
                result += Child(
                    name = cursor.getString(nameIndex) ?: "",
                    mimeType = cursor.getString(mimeIndex) ?: "",
                    documentId = cursor.getString(idIndex) ?: "",
                )
            }
        }
        return result
    }

    private data class Child(
        val name: String,
        val mimeType: String,
        val documentId: String,
    ) {
        val isDirectory: Boolean get() = mimeType == Document.MIME_TYPE_DIR
    }
}

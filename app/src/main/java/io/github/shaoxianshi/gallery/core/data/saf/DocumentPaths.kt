package io.github.shaoxianshi.gallery.core.data.saf

/**
 * SAF document ID 的路径推导。抽成纯函数以便单测，并统一修复两个边界：
 * - 根目录文件的父目录是 `primary:`，不是 null；
 * - 库根是存储根 `primary:` 时，子目录不能拼成 `primary:/Trip`。
 */
object DocumentPaths {
    /** `primary:IMG.jpg` → `primary:`；`primary:DCIM/A/IMG.jpg` → `primary:DCIM/A`。 */
    fun parentDocumentId(documentId: String): String? {
        val separator = documentId.indexOf(':')
        if (separator < 0) return null
        val volume = documentId.substring(0, separator + 1)
        val path = documentId.substring(separator + 1)
        val parent = path.substringBeforeLast('/', "")
        return volume + parent
    }

    /** 库根 [rootId] 下相对路径 [folder] 的 document ID；[folder] 为空表示库根本身。 */
    fun childDocumentId(rootId: String, folder: String): String? {
        if (folder.isBlank()) return rootId
        val cleaned = folder.trim('/')
        if (cleaned.isEmpty()) return rootId
        if (cleaned.split('/').any { it == ".." }) return null
        val base = if (rootId.endsWith(':')) rootId else "$rootId/"
        return base + cleaned
    }
}

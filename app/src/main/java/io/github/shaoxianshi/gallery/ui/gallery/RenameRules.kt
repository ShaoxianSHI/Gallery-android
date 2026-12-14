package io.github.shaoxianshi.gallery.ui.gallery

/**
 * 重命名输入 → 目标文件名。抽成纯函数以便覆盖边界。
 *
 * - 输入含 `.` 时视为用户显式指定了扩展名（包括 `IMG.v2` 这类改名）；
 * - 输入以 `.` 结尾属于手误，补回原扩展名或去掉多余的点；
 * - 输入没有 `.` 时沿用原扩展名。
 */
internal fun resolveRenameTarget(oldName: String, raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isBlank() || '/' in trimmed || '\\' in trimmed) return null
    val oldExtension = oldName.substringAfterLast('.', "")

    if (trimmed.endsWith('.')) {
        val base = trimmed.trimEnd('.')
        if (base.isBlank()) return null
        return if (oldExtension.isNotBlank()) "$base.$oldExtension" else base
    }
    if ('.' in trimmed) return trimmed
    return if (oldExtension.isNotBlank()) "$trimmed.$oldExtension" else trimmed
}

package io.github.shaoxianshi.gallery.core.data.saf

/**
 * SQLite LIKE 里的 `%`、`_` 是通配符，库路径含这些字符时会误匹配别的目录。
 * 先转义再配合 `ESCAPE '\'` 使用；Kotlin 侧仍会做一次 `startsWith` 精确校验。
 */
internal fun escapeLikeLiteral(value: String): String {
    return value
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
}

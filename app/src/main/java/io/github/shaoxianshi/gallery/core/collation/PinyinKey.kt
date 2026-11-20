package io.github.shaoxianshi.gallery.core.collation

import com.github.promeg.pinyinhelper.Pinyin

/**
 * 名称排序键：中文按拼音、非中文原样保留，统一小写。
 *
 * 用 TinyPinyin 而不是 ICU Collator，是为了把结果写进索引、在 SQL/内存里都能稳定重现，
 * 也便于 JVM 单测。多音字取 TinyPinyin 的默认读音。
 */
object PinyinKey {
    fun of(name: String): String {
        val builder = StringBuilder(name.length * 2)
        for (char in name) {
            if (Pinyin.isChinese(char)) {
                builder.append(Pinyin.toPinyin(char))
            } else {
                builder.append(char)
            }
        }
        return builder.toString().lowercase()
    }
}

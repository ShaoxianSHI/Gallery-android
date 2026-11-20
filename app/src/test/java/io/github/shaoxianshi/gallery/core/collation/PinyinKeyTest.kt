package io.github.shaoxianshi.gallery.core.collation

import org.junit.Assert.assertEquals
import org.junit.Test

class PinyinKeyTest {
    @Test
    fun chineseNamesSortByPinyin() {
        val names = listOf("张三", "李四", "王五", "阿宝", "北京", "上海")
        assertEquals(
            listOf("阿宝", "北京", "李四", "上海", "王五", "张三"),
            names.sortedBy(PinyinKey::of),
        )
    }

    @Test
    fun mixedNamesKeepNonChineseCharacters() {
        val names = listOf("2024 杭州", "2023 北京", "abc", "北京 abc")
        assertEquals(
            listOf("2023 北京", "2024 杭州", "abc", "北京 abc"),
            names.sortedBy(PinyinKey::of),
        )
    }

    @Test
    fun pinyinKeyIsLowercase() {
        assertEquals("beijing", PinyinKey.of("北京"))
        assertEquals("hangzhou 2024", PinyinKey.of("杭州 2024"))
    }
}

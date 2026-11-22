package io.github.shaoxianshi.gallery.core.data.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MovieLinksTest {
    @Test
    fun adultSourcesStayClosedByDefault() {
        assertNull(MovieLinks.targetForFields("JavDB", "ipx-660", null, false))
        assertNull(MovieLinks.targetForFields("Pornhub", "abc123", null, false))
    }

    @Test
    fun javdbUsesLibraryMovieSitePrefix() {
        val target = MovieLinks.targetForFields(
            "JavDB",
            "IPX660",
            "https://jable.tv/videos/",
            true,
        )
        assertEquals("https://jable.tv/videos/ipx-660/", target?.webUrl)
    }

    @Test
    fun mobileAppsArePreferredWithWebFallback() {
        val douyin = MovieLinks.targetForFields("抖音", "7345", null, true)
        assertEquals("https://www.douyin.com/video/7345", douyin?.webUrl)
        assertEquals("com.ss.android.ugc.aweme", douyin?.appLinks?.first()?.packageName)

        val tencent = MovieLinks.targetForFields("腾讯视频", "mzc00200", null, true)
        assertEquals("https://v.qq.com/x/page/mzc00200.html", tencent?.webUrl)
        assertEquals("com.tencent.qqlive", tencent?.appLinks?.first()?.packageName)
    }

    @Test
    fun unsupportedOrIncompleteEventsProduceNoLink() {
        assertNull(MovieLinks.targetForFields("YouTube", "", null, true))
        assertNull(MovieLinks.targetForFields("Unknown", "x", null, true))
    }
}

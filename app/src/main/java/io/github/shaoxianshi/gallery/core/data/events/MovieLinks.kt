package io.github.shaoxianshi.gallery.core.data.events

import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer

internal data class MovieAppLink(
    val packageName: String,
    val uri: String,
)

internal data class MovieLinkTarget(
    val webUrl: String,
    val appLinks: List<MovieAppLink> = emptyList(),
)

/**
 * 影片事件的「打开影片网站」。
 *
 * JavDB 使用库配置里的 movie_site 前缀（默认 jable.tv）；JavDB 与 Pornhub 只有在设置里
 * 明确开启后才会返回链接。有移动端 App 的来源会先给 App deep link，失败再由调用方跳网页。
 */
internal object MovieLinks {
    const val JAVDB = "JavDB"
    const val PORNHUB = "Pornhub"
    private const val DEFAULT_MOVIE_SITE = "https://jable.tv/videos/"
    private val javCodePattern = Regex("[A-Z]+\\d+")

    fun isMovie(event: EventEntity): Boolean = event.kind == EventKind.Movie.id

    fun target(
        event: EventEntity,
        movieSite: String?,
        allowAdultSources: Boolean,
    ): MovieLinkTarget? {
        if (!isMovie(event)) return null
        return targetForFields(
            sourceText = field(event, "source"),
            codeText = field(event, "code"),
            movieSite = movieSite,
            allowAdultSources = allowAdultSources,
        )
    }

    internal fun targetForFields(
        sourceText: String,
        codeText: String,
        movieSite: String?,
        allowAdultSources: Boolean,
    ): MovieLinkTarget? {
        val source = sourceText.ifBlank { JAVDB }
        val rawCode = codeText.trim()
        if (rawCode.isBlank()) return null
        return when (source) {
            JAVDB -> {
                if (!allowAdultSources) return null
                val code = normalizeJavCode(rawCode)
                val base = movieSite?.takeIf { it.isNotBlank() } ?: DEFAULT_MOVIE_SITE
                MovieLinkTarget("${base.trimEnd('/')}/${code.lowercase()}/")
            }

            PORNHUB -> {
                if (!allowAdultSources) return null
                val code = rawCode.lowercase()
                MovieLinkTarget(
                    "https://www.pornhub.com/view_video.php?viewkey=${encode(code)}",
                )
            }

            "YouTube" -> MovieLinkTarget(
                webUrl = "https://www.youtube.com/watch?v=${encode(rawCode)}",
                appLinks = listOf(
                    MovieAppLink("com.google.android.youtube", "vnd.youtube://${encode(rawCode)}"),
                ),
            )

            "抖音" -> MovieLinkTarget(
                webUrl = "https://www.douyin.com/video/${encode(rawCode)}",
                appLinks = listOf(
                    MovieAppLink(
                        "com.ss.android.ugc.aweme",
                        "snssdk1128://aweme/detail/${encode(rawCode)}",
                    ),
                    MovieAppLink(
                        "com.ss.android.ugc.aweme.lite",
                        "snssdk2329://aweme/detail/${encode(rawCode)}",
                    ),
                ),
            )

            "TikTok" -> MovieLinkTarget(
                webUrl = "https://www.tiktok.com/@i/video/${encode(rawCode)}",
                appLinks = listOf(
                    MovieAppLink(
                        "com.zhiliaoapp.musically",
                        "snssdk1233://aweme/detail/${encode(rawCode)}",
                    ),
                    MovieAppLink(
                        "com.ss.android.ugc.trill",
                        "snssdk1233://aweme/detail/${encode(rawCode)}",
                    ),
                ),
            )

            "腾讯视频" -> MovieLinkTarget(
                webUrl = "https://v.qq.com/x/page/${encode(rawCode)}.html",
                appLinks = listOf(
                    MovieAppLink(
                        "com.tencent.qqlive",
                        "tenvideo2://?vid=${encode(rawCode)}",
                    ),
                ),
            )

            "Bilibili" -> MovieLinkTarget(
                webUrl = "https://www.bilibili.com/video/${encode(rawCode)}/?t=0.001",
                appLinks = listOf(
                    MovieAppLink("tv.danmaku.bili", "bilibili://video/${encode(rawCode)}"),
                    MovieAppLink(
                        "com.bilibili.app.in",
                        "bilibili://video/${encode(rawCode)}",
                    ),
                ),
            )

            "爱奇艺" -> MovieLinkTarget(
                "https://www.iqiyi.com/v_${encode(rawCode)}.html",
            )

            "优酷" -> MovieLinkTarget(
                "https://v.youku.com/v_show/id_${encode(rawCode)}.html",
            )

            "芒果TV" -> {
                if (!rawCode.contains('/')) return null
                MovieLinkTarget("https://www.mgtv.com/b/${encode(rawCode)}.html")
            }

            else -> null
        }
    }

    private fun encode(value: String): String {
        return URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }

    private fun field(event: EventEntity, key: String): String {
        return runCatching { JSONObject(event.fieldsJson).optString(key, "") }.getOrDefault("")
    }

    private fun normalizeJavCode(text: String): String {
        var code = Normalizer.normalize(text, Normalizer.Form.NFKC)
            .trim()
            .uppercase()
            .replace(Regex("\\s+"), "")
            .replace('_', '-')
        if (javCodePattern.matches(code)) {
            code = code.replace(Regex("^([A-Z]+)(\\d+)$"), "$1-$2")
        }
        return code
    }
}

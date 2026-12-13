package io.github.shaoxianshi.gallery.core.data.calendar

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract

/**
 * 打开系统 / Google 日历到指定日期。
 *
 * Android 的标准接口只支持“打开到某个时间点”，没有 month/week/day 视图参数；
 * 具体显示哪种视图由日历应用自己决定。这里传入目标日期或周期起始日，
 * 如果日历应用当前是周/日视图，就会落到对应周/日。
 */
object CalendarLauncher {
    const val SYSTEM = "system"
    const val GOOGLE = "google"

    private const val GOOGLE_PACKAGE = "com.google.android.calendar"

    private val SYSTEM_CALENDARS = listOf(
        "com.coloros.calendar",
        "com.oppo.calendar",
        "com.android.calendar",
        "com.samsung.android.calendar",
        "com.sec.android.app.calendar",
        "com.miui.calendar",
        "com.huawei.calendar",
        "com.vivo.calendar",
    )

    /** 当前偏好实际会落到哪个日历包；一个都没装或都接不了这个日期时返回 null。 */
    fun packageFor(context: Context, preferred: String): String? {
        val uri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath("0")
            .build()
        return candidatePackages(preferred).firstOrNull { pkg ->
            isInstalled(context, pkg) &&
                runCatching {
                    Intent(Intent.ACTION_VIEW, uri)
                        .setPackage(pkg)
                        .resolveActivity(context.packageManager) != null
                }.getOrDefault(false)
        }
    }

    fun openAt(context: Context, millis: Long, preferred: String): Boolean {
        val uri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(millis.toString())
            .build()
        val base = Intent(Intent.ACTION_VIEW, uri)
        candidatePackages(preferred).forEach { pkg ->
            if (!isInstalled(context, pkg)) return@forEach
            val direct = Intent(base).setPackage(pkg)
            if (runCatching { context.startActivity(direct) }.isSuccess) return true
        }
        return runCatching {
            context.startActivity(Intent.createChooser(base, null))
            true
        }.getOrDefault(false)
    }

    private fun candidatePackages(preferred: String): List<String> = buildList {
        if (preferred == GOOGLE) add(GOOGLE_PACKAGE)
        addAll(SYSTEM_CALENDARS)
        if (preferred != GOOGLE) add(GOOGLE_PACKAGE)
    }.distinct()

    private fun isInstalled(context: Context, pkg: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)
    }
}

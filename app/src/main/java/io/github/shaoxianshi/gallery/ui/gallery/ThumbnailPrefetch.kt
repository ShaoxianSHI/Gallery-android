package io.github.shaoxianshi.gallery.ui.gallery

/** 滚动时希望提前解码的可见范围。 */
internal data class PrefetchWindow(val first: Int, val last: Int, val ahead: Int)

/**
 * 预取目标：只覆盖视野前后有限窗口，跳过可见格子和已完成/在途项，
 * 并按到可见范围的距离由近到远排序。
 *
 * 可见格子会自己发起高优先级请求，预取不能再重复解码它们；快速滑动时，
 * 若把整段范围一次性排进解码队列，远的、已经划过去的照片会占住名额，
 * 真正即将进入视野的格子反而要等。这里限制窗口与数量，并把最近的排在前面。
 */
internal fun prefetchTargets(
    window: PrefetchWindow,
    itemCount: Int,
    done: Set<Int>,
    inProgress: Set<Int>,
    limit: Int = 24,
): List<Int> {
    if (itemCount <= 0) return emptyList()
    val from = (window.first - window.ahead).coerceAtLeast(0)
    val to = (window.last + window.ahead).coerceAtMost(itemCount - 1)
    if (from > to) return emptyList()
    return (from..to).asSequence()
        .filter { it < window.first || it > window.last }
        .filter { it !in done && it !in inProgress }
        .sortedBy { index ->
            if (index < window.first) window.first - index else index - window.last
        }
        .take(limit)
        .toList()
}

/** 批次执行前判断：窗口是否仍是最新的（否则旧批次应放弃）。 */
internal fun isStillCurrent(latest: PrefetchWindow?, batch: PrefetchWindow): Boolean =
    latest == null || latest == batch

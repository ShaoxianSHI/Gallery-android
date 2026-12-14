package io.github.shaoxianshi.gallery.ui.gallery

import java.util.concurrent.atomic.AtomicBoolean

/**
 * 扫描入口的原子防重入。
 *
 * `scanning` 是 Compose 状态：检查它与置位之间隔了一次协程调度，
 * 快速连续触发（下拉刷新 + 权限回调 + 编辑返回）会启动两轮扫描。
 */
internal class ScanGuard {
    private val active = AtomicBoolean(false)

    val isActive: Boolean get() = active.get()

    /** 成功占位返回 true；已有扫描在跑时返回 false。 */
    fun acquire(): Boolean = active.compareAndSet(false, true)

    fun release() {
        active.set(false)
    }
}

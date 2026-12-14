package io.github.shaoxianshi.gallery.ui.gallery

import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig

/**
 * 启动时选择导航配置。必须用「刚从 DataStore 读出的 libraryUri」，
 * 不能用尚未重组的 Compose 状态，否则会永远读应用级配置并把它写回库级。
 */
internal suspend fun resolveInitialNavigation(
    libraryUri: String,
    libraryConfig: suspend (String) -> NavigationConfig?,
    appConfig: suspend () -> NavigationConfig,
): NavigationConfig {
    return if (libraryUri.isNotBlank()) {
        libraryConfig(libraryUri) ?: appConfig()
    } else {
        appConfig()
    }
}

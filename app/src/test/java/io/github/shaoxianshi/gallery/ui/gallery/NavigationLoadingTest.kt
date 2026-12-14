package io.github.shaoxianshi.gallery.ui.gallery

import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import org.junit.Assert.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.Test

class NavigationLoadingTest {
    private val app = NavigationConfig(tabs = listOf("all", "folder", "calendar", "place"))
    private val library = NavigationConfig(tabs = listOf("date", "folder", "calendar"))

    @Test
    fun libraryConfigWinsWhenLibraryIsAlreadyLoaded() = runBlocking {
        assertEquals(
            library.tabs,
            resolveInitialNavigation(
                libraryUri = "content://tree/DCIM",
                libraryConfig = { library },
                appConfig = { app },
            ).tabs,
        )
    }

    @Test
    fun fallsBackToAppConfigWhenLibraryHasNoConfig() = runBlocking {
        assertEquals(
            app.tabs,
            resolveInitialNavigation(
                libraryUri = "content://tree/DCIM",
                libraryConfig = { null },
                appConfig = { app },
            ).tabs,
        )
    }

    @Test
    fun noLibraryUsesAppConfig() = runBlocking {
        assertEquals(
            app.tabs,
            resolveInitialNavigation(
                libraryUri = "",
                libraryConfig = { error("不应读取库级配置") },
                appConfig = { app },
            ).tabs,
        )
    }
}

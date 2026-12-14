package io.github.shaoxianshi.gallery.ui.gallery

import android.app.Application
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 验证 ViewModel 的 StateFlow 驱动 Compose，且 SavedStateHandle 保留滚动/多选状态。 */
@RunWith(AndroidJUnit4::class)
class GalleryViewModelComposeTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun newViewModel(handle: SavedStateHandle): GalleryViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        return GalleryViewModel(app, handle)
    }

    @Test
    fun stateFlowDrivesCompose() {
        val vm = newViewModel(SavedStateHandle())
        rule.setContent {
            val photos by vm.photos.collectAsState()
            Text("count=${photos.size}")
        }
        rule.onNodeWithText("count=0").assertExists()

        vm.setPhotos(
            listOf(
                ScannedPhoto(
                    uri = Uri.parse("content://test/a.jpg"),
                    name = "a.jpg",
                    relPath = "a.jpg",
                    folder = "",
                    mimeType = "image/jpeg",
                    size = 1,
                    lastModified = 1,
                ),
            ),
        )
        rule.onNodeWithText("count=1").assertExists()
    }

    @Test
    fun savedStateRetainsSelectionAndScroll() {
        val handle = SavedStateHandle()
        val first = newViewModel(handle)
        first.setSelectedPaths(setOf("a.jpg", "b.jpg"))
        first.setSelectedGroupKeys(setOf("Trip"))
        first.setPhotoScroll(12, 34)
        first.setGroupScroll(5, 6)

        // 用同一个 handle 重建 ViewModel，模拟进程被杀后的恢复。
        val restored = newViewModel(handle)
        assertEquals(setOf("a.jpg", "b.jpg"), restored.selectedPaths)
        assertEquals(setOf("Trip"), restored.selectedGroupKeys)
        assertEquals(12, restored.photoScrollIndex)
        assertEquals(34, restored.photoScrollOffset)
        assertEquals(5, restored.groupScrollIndex)
        assertEquals(6, restored.groupScrollOffset)
    }
}

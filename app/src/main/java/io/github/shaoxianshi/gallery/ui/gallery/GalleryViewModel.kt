package io.github.shaoxianshi.gallery.ui.gallery

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 库级状态。原先这些字段散落在 GalleryApp 的 31 个 Compose 状态里，
 * 旋转或进程恢复后无法保留。这里用 ViewModel 持有，Compose 侧只做 collect。
 *
 * 纯界面状态（弹窗开关、多选集合、查看器索引等）仍留在 Composable 中，
 * 避免一次性改动全部导航与返回栈逻辑。
 */
class GalleryViewModel(
    application: Application,
    private val saved: SavedStateHandle,
) : AndroidViewModel(application), GalleryStateSink {

    companion object {
        private const val PHOTO_SCROLL_INDEX = "photo_scroll_index"
        private const val PHOTO_SCROLL_OFFSET = "photo_scroll_offset"
        private const val GROUP_SCROLL_INDEX = "group_scroll_index"
        private const val GROUP_SCROLL_OFFSET = "group_scroll_offset"
        private const val SELECTED_PATHS = "selected_paths"
        private const val SELECTED_GROUP_KEYS = "selected_group_keys"
    }
    private val _libraryUri = MutableStateFlow("")
    val libraryUri: StateFlow<String> = _libraryUri

    private val _libraryReady = MutableStateFlow(true)
    val libraryReady: StateFlow<Boolean> = _libraryReady

    private val _photos = MutableStateFlow<List<ScannedPhoto>>(emptyList())
    val photos: StateFlow<List<ScannedPhoto>> = _photos

    private val _events = MutableStateFlow<List<EventEntity>>(emptyList())
    val events: StateFlow<List<EventEntity>> = _events

    private val _folders = MutableStateFlow<List<String>>(emptyList())
    val folders: StateFlow<List<String>> = _folders

    private val _folderCount = MutableStateFlow(0)
    val folderCount: StateFlow<Int> = _folderCount

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError

    private val _lastScanAt = MutableStateFlow(0L)
    val lastScanAt: StateFlow<Long> = _lastScanAt

    private val _probe = MutableStateFlow<LibraryProbe?>(null)
    val probe: StateFlow<LibraryProbe?> = _probe

    private val _viewerPhotos = MutableStateFlow<List<ScannedPhoto>>(emptyList())
    val viewerPhotos: StateFlow<List<ScannedPhoto>> = _viewerPhotos

    private val _viewerIndex = MutableStateFlow<Int?>(null)
    val viewerIndex: StateFlow<Int?> = _viewerIndex

    override fun setLibraryUri(value: String) {
        _libraryUri.value = value
    }

    override fun setLibraryReady(value: Boolean) {
        _libraryReady.value = value
    }

    override fun setPhotos(value: List<ScannedPhoto>) {
        _photos.value = value
    }

    override fun setEvents(value: List<EventEntity>) {
        _events.value = value
    }

    override fun setFolders(value: List<String>) {
        _folders.value = value
    }

    override fun setFolderCount(value: Int) {
        _folderCount.value = value
    }

    override fun setScanning(value: Boolean) {
        _scanning.value = value
    }

    override fun setScanError(value: String?) {
        _scanError.value = value
    }

    override fun setLastScanAt(value: Long) {
        _lastScanAt.value = value
    }

    override fun setProbe(value: LibraryProbe?) {
        _probe.value = value
    }

    override fun setViewerPhotos(value: List<ScannedPhoto>) {
        _viewerPhotos.value = value
    }

    override fun setViewerIndex(value: Int?) {
        _viewerIndex.value = value
    }

    // 以下状态走 SavedStateHandle：进程被杀后仍能恢复滚动位置与多选集合。

    var photoScrollIndex: Int
        get() = saved[PHOTO_SCROLL_INDEX] ?: 0
        private set(value) { saved[PHOTO_SCROLL_INDEX] = value }

    var photoScrollOffset: Int
        get() = saved[PHOTO_SCROLL_OFFSET] ?: 0
        private set(value) { saved[PHOTO_SCROLL_OFFSET] = value }

    var groupScrollIndex: Int
        get() = saved[GROUP_SCROLL_INDEX] ?: 0
        private set(value) { saved[GROUP_SCROLL_INDEX] = value }

    var groupScrollOffset: Int
        get() = saved[GROUP_SCROLL_OFFSET] ?: 0
        private set(value) { saved[GROUP_SCROLL_OFFSET] = value }

    val selectedPaths: Set<String> get() = saved[SELECTED_PATHS] ?: emptySet()
    val selectedGroupKeys: Set<String> get() = saved[SELECTED_GROUP_KEYS] ?: emptySet()

    override fun setPhotoScroll(index: Int, offset: Int) {
        photoScrollIndex = index
        photoScrollOffset = offset
    }

    override fun setGroupScroll(index: Int, offset: Int) {
        groupScrollIndex = index
        groupScrollOffset = offset
    }

    override fun setSelectedPaths(value: Set<String>) {
        saved[SELECTED_PATHS] = value
    }

    override fun setSelectedGroupKeys(value: Set<String>) {
        saved[SELECTED_GROUP_KEYS] = value
    }
}

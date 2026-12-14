package io.github.shaoxianshi.gallery.ui.gallery

import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.LibraryProbe
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto

/**
 * 各 Action 类回写状态的统一出口。
 *
 * 之前控制器直接持有 Composable 的 setter lambda，导致每次重组都会创建新实例；
 * 现在读取走 StateFlow、写入走这个稳定接口，Action 不再依赖 Compose 作用域。
 */
internal interface GalleryStateSink {
    fun setLibraryUri(value: String)
    fun setLibraryReady(value: Boolean)
    fun setPhotos(value: List<ScannedPhoto>)
    fun setEvents(value: List<EventEntity>)
    fun setFolders(value: List<String>)
    fun setFolderCount(value: Int)
    fun setScanning(value: Boolean)
    fun setScanError(value: String?)
    fun setLastScanAt(value: Long)
    fun setProbe(value: LibraryProbe?)
    fun setViewerPhotos(value: List<ScannedPhoto>)
    fun setViewerIndex(value: Int?)
    fun setPhotoScroll(index: Int, offset: Int)
    fun setGroupScroll(index: Int, offset: Int)
    fun setSelectedPaths(value: Set<String>)
    fun setSelectedGroupKeys(value: Set<String>)
}

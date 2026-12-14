package io.github.shaoxianshi.gallery.ui.gallery

import android.content.Context
import android.net.Uri
import io.github.shaoxianshi.gallery.ScanService
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.index.PhotoDao
import io.github.shaoxianshi.gallery.core.data.index.PhotoEntity
import io.github.shaoxianshi.gallery.core.data.index.PhotoEventBinding
import io.github.shaoxianshi.gallery.core.data.index.toEntity
import io.github.shaoxianshi.gallery.core.data.index.withEventBindings
import io.github.shaoxianshi.gallery.core.data.index.withFallback
import io.github.shaoxianshi.gallery.core.data.index.withStored
import io.github.shaoxianshi.gallery.core.data.saf.DesktopEventSync
import io.github.shaoxianshi.gallery.core.data.saf.DesktopIndexSync
import io.github.shaoxianshi.gallery.core.data.saf.SafPhotoScanner
import io.github.shaoxianshi.gallery.core.data.saf.ThumbnailStore
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * 库扫描流水线：结构扫描 → 同步共享 events/index → 分批补 EXIF/GPS/视频时长。
 * 只负责扫描和状态回调，不持有 Compose 页面状态。
 */
internal class LibraryScanController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val photoDao: PhotoDao,
    private val libraryUri: StateFlow<String>,
    private val scanning: StateFlow<Boolean>,
    private val photos: StateFlow<List<ScannedPhoto>>,
    private val sink: GalleryStateSink,
) {
    private val guard = ScanGuard()

    fun start() {
        val uriText = libraryUri.value
        if (uriText.isBlank() || scanning.value || !guard.acquire()) return
        scope.launch {
            ScanService.start(context)
            try {
                sink.setScanning(true)
                sink.setScanError(null)
                val treeUri = Uri.parse(uriText)
                val structural = withContext(Dispatchers.IO) {
                    SafPhotoScanner.scan(
                        context = context,
                        treeUri = treeUri,
                        withMetadata = false,
                    )
                }
                if (!structural.ok) {
                    sink.setScanError(structural.error)
                    sink.setScanning(false)
                    return@launch
                }
                val previous = withContext(Dispatchers.IO) {
                    photoDao.all().associateBy { it.uri }
                }
                val bindings = withContext(Dispatchers.IO) {
                    photoDao.eventBindings().groupBy { it.relPath }
                }
                val merged = structural.photos.map { photo ->
                    photo.withStored(previous[photo.uri.toString()])
                        .withEventBindings(bindings[photo.relPath].orEmpty())
                }
                // 发布点 1：结构扫描结果，网格立刻可用。
                var current = merged
                sink.setPhotos(current)
                sink.setFolderCount(structural.folderCount)
                sink.setFolders(structural.folders)
                sink.setScanning(false)
                val now = System.currentTimeMillis()
                sink.setLastScanAt(now)
                AppSettings.saveLastScan(context, now)
                AppSettings.saveAlbumFolders(context, structural.folders)
                withContext(Dispatchers.IO) {
                    photoDao.syncAll(merged.map { it.toEntity() })
                }

                withContext(Dispatchers.IO) {
                    DesktopEventSync.import(context, treeUri, photoDao)
                }
                sink.setEvents(withContext(Dispatchers.IO) { photoDao.events() })
                val indexStatus = withContext(Dispatchers.IO) {
                    DesktopIndexSync.import(context, treeUri, photoDao)
                }
                if (!indexStatus.ok) {
                    android.util.Log.w("Gallery", "desktop index: ${indexStatus.error}")
                }
                // 桌面数据先累积到本地快照，不逐阶段发布，避免反复触发整页重算。
                current = withContext(Dispatchers.IO) {
                    val stored: Map<String, PhotoEntity> = photoDao.all().associateBy { it.uri }
                    val eventBindings: Map<String, List<PhotoEventBinding>> =
                        photoDao.eventBindings().groupBy { it.relPath }
                    current.map {
                        it.withStored(stored[it.uri.toString()])
                            .withEventBindings(eventBindings[it.relPath].orEmpty())
                    }
                }

                // 第二阶段：网格已经可用，只补新增/变更/缺尺寸的照片。
                // 文件没变且宽高已齐的照片没有必要每次重扫都读 512KB 头。
                val toEnrich = structural.photos.filter { photo ->
                    needsEnrich(photo, previous[photo.uri.toString()])
                }
                android.util.Log.d(
                    "Gallery",
                    "scan: enrich ${toEnrich.size}/${structural.photos.size}",
                )
                val enrichedByPath = HashMap<String, ScannedPhoto>(toEnrich.size)
                // 一次构建，批次之间原地更新；不再每 16 张重建一次全表 Map。
                val currentByPath = HashMap(current.associateBy { it.relPath })
                val ioLimit = Semaphore(4)
                for (batch in toEnrich.chunked(16)) {
                    val enriched = coroutineScope {
                        batch.map { base ->
                            async(Dispatchers.IO) {
                                ioLimit.withPermit {
                                    SafPhotoScanner.enrich(context, base)
                                        .withFallback(currentByPath[base.relPath])
                                }
                            }
                        }.awaitAll()
                    }
                    enriched.forEach { item ->
                        enrichedByPath[item.relPath] = item
                        currentByPath[item.relPath] = item
                    }
                    if (enriched.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            photoDao.upsertEnriched(enriched.map { it.toEntity() })
                        }
                    }
                }
                current = current.map { photo ->
                    enrichedByPath[photo.relPath]?.withFallback(photo) ?: photo
                }
                // 发布点 2：桌面导入 + 补全后的最终状态。
                current = withContext(Dispatchers.IO) {
                    val finalState: Map<String, PhotoEntity> =
                        photoDao.all().associateBy { it.uri }
                    val finalBindings: Map<String, List<PhotoEventBinding>> =
                        photoDao.eventBindings().groupBy { it.relPath }
                    current.map {
                        it.withStored(finalState[it.uri.toString()])
                            .withEventBindings(finalBindings[it.relPath].orEmpty())
                    }
                }
                sink.setPhotos(current)
                ThumbnailStore.prune(context, current)
            } finally {
                guard.release()
                ScanService.stop(context)
            }
        }
    }

    /** 文件没变、尺寸已齐且视频时长已知时，跳过昂贵的 EXIF / MediaRetriever 读取。 */
    private fun needsEnrich(photo: ScannedPhoto, stored: PhotoEntity?): Boolean {
        if (stored == null) return true
        if (stored.size != photo.size || stored.lastModified != photo.lastModified) return true
        if (stored.width == null || stored.height == null) return true
        if (photo.isVideo && stored.durationMs == null) return true
        return false
    }
}

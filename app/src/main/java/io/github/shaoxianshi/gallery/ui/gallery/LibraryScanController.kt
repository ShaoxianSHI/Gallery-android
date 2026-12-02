package io.github.shaoxianshi.gallery.ui.gallery

import android.content.Context
import android.net.Uri
import io.github.shaoxianshi.gallery.ScanService
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.index.PhotoDao
import io.github.shaoxianshi.gallery.core.data.index.PhotoEntity
import io.github.shaoxianshi.gallery.core.data.index.toEntity
import io.github.shaoxianshi.gallery.core.data.index.withEventBindings
import io.github.shaoxianshi.gallery.core.data.index.withFallback
import io.github.shaoxianshi.gallery.core.data.index.withStored
import io.github.shaoxianshi.gallery.core.data.saf.DesktopEventSync
import io.github.shaoxianshi.gallery.core.data.saf.DesktopIndexSync
import io.github.shaoxianshi.gallery.core.data.saf.SafPhotoScanner
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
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
    private val libraryUri: () -> String,
    private val scanning: () -> Boolean,
    private val photos: () -> List<ScannedPhoto>,
    private val onScanning: (Boolean) -> Unit,
    private val onError: (String?) -> Unit,
    private val onPhotos: (List<ScannedPhoto>) -> Unit,
    private val onFolderCount: (Int) -> Unit,
    private val onFolders: (List<String>) -> Unit,
    private val onLastScan: (Long) -> Unit,
    private val onEvents: (List<EventEntity>) -> Unit,
) {
    fun start() {
        val uriText = libraryUri()
        if (uriText.isBlank() || scanning()) return
        scope.launch {
            ScanService.start(context)
            try {
                onScanning(true)
                onError(null)
                val treeUri = Uri.parse(uriText)
                val structural = withContext(Dispatchers.IO) {
                    SafPhotoScanner.scan(
                        context = context,
                        treeUri = treeUri,
                        withMetadata = false,
                    )
                }
                if (!structural.ok) {
                    onError(structural.error)
                    onScanning(false)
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
                onPhotos(merged)
                onFolderCount(structural.folderCount)
                onFolders(structural.folders)
                onScanning(false)
                val now = System.currentTimeMillis()
                onLastScan(now)
                AppSettings.saveLastScan(context, now)
                AppSettings.saveAlbumFolders(context, structural.folders)
                withContext(Dispatchers.IO) {
                    photoDao.syncAll(merged.map { it.toEntity() })
                }

                withContext(Dispatchers.IO) {
                    DesktopEventSync.import(context, treeUri, photoDao)
                }
                onEvents(withContext(Dispatchers.IO) { photoDao.events() })
                val indexStatus = withContext(Dispatchers.IO) {
                    DesktopIndexSync.import(context, treeUri, photoDao)
                }
                if (!indexStatus.ok) {
                    android.util.Log.w("Gallery", "desktop index: ${indexStatus.error}")
                }
                val desktopStored = withContext(Dispatchers.IO) {
                    photoDao.all().associateBy { it.uri }
                }
                val desktopBindings = withContext(Dispatchers.IO) {
                    photoDao.eventBindings().groupBy { it.relPath }
                }
                onPhotos(
                    photos().map {
                        it.withStored(desktopStored[it.uri.toString()])
                            .withEventBindings(desktopBindings[it.relPath].orEmpty())
                    },
                )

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
                val ioLimit = Semaphore(4)
                for (batch in toEnrich.chunked(16)) {
                    val currentByPath = photos().associateBy { it.relPath }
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
                    enriched.forEach { enrichedByPath[it.relPath] = it }
                    val currentPaths = currentByPath.keys
                    val changed = enriched.filter { it.relPath in currentPaths }
                    if (changed.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            photoDao.upsertEnriched(changed.map { it.toEntity() })
                        }
                    }
                }
                onPhotos(
                    photos().map { photo ->
                        enrichedByPath[photo.relPath]?.withFallback(photo) ?: photo
                    },
                )
                val finalState = withContext(Dispatchers.IO) {
                    photoDao.all().associateBy { it.uri }
                }
                val finalBindings = withContext(Dispatchers.IO) {
                    photoDao.eventBindings().groupBy { it.relPath }
                }
                onPhotos(
                    photos().map {
                        it.withStored(finalState[it.uri.toString()])
                            .withEventBindings(finalBindings[it.relPath].orEmpty())
                    },
                )
            } finally {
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

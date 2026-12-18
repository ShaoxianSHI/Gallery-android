package io.github.shaoxianshi.gallery.core.data.saf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** 验证可见请求在低优先级预取排队时仍能拿到缩略图（不被预取阻塞）。 */
@RunWith(AndroidJUnit4::class)
class ThumbnailStoreInstrumentedTest {
    private fun sampleJpeg(name: String): File {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = File(context.cacheDir, name)
        val bitmap = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        return file
    }

    private fun photo(file: File) = ScannedPhoto(
        uri = Uri.fromFile(file),
        name = file.name,
        relPath = file.name,
        folder = "",
        mimeType = "image/jpeg",
        size = file.length(),
        lastModified = file.lastModified(),
    )

    @Test
    fun visibleRequestForQueuedPrefetchDoesNotWaitBehindIt(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        // 同一张图：先作为低优先级预取排队，再用可见请求取同一文件。
        val shared = sampleJpeg("shared.jpg")
        val queued = (1..8).map { i ->
            async { ThumbnailStore.ensure(context, photo(sampleJpeg("pf_$i.jpg")), 256, lowPriority = true) }
        }
        val prefetchOfShared = async {
            ThumbnailStore.ensure(context, photo(shared), 256, lowPriority = true)
        }
        val visible = withTimeout(10_000) {
            ThumbnailStore.ensure(context, photo(shared), 256, lowPriority = false)
        }
        assertNotNull(visible)
        assertTrue(visible!!.isFile && visible.length() > 0L)
        queued.awaitAll()
        prefetchOfShared.await()
        Unit
    }

    @Test
    fun concurrentWritersForSamePhotoKeepValidFile(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val shared = sampleJpeg("shared_concurrent.jpg")
        val photo = photo(shared)
        val results = withTimeout(10_000) {
            (1..16).map { i ->
                async {
                    ThumbnailStore.ensure(context, photo, 256, lowPriority = i % 2 == 0)
                }
            }.awaitAll()
        }
        val target = results.firstNotNullOf { it }
        assertTrue(target.isFile && target.length() > 0L)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(target.path, options)
        assertTrue(options.outWidth > 0 && options.outHeight > 0)
    }
}

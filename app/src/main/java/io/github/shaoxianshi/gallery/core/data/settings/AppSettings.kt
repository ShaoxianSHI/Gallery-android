package io.github.shaoxianshi.gallery.core.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.galleryDataStore by preferencesDataStore(name = "gallery")

/**
 * 应用级设置。**设备本地，不进 `.gallery/`**。
 *
 * 现在只存上次打开的库；导航配置、语言、删除偏好以后也放这里。
 * 与桌面端的 app-level / library-level 拆分保持一致。
 */
object AppSettings {
    private val LIBRARY_URI = stringPreferencesKey("library_uri")

    suspend fun loadLibraryUri(context: Context): String {
        return context.galleryDataStore.data.first()[LIBRARY_URI].orEmpty()
    }

    suspend fun saveLibraryUri(context: Context, value: String) {
        context.galleryDataStore.edit { prefs ->
            if (value.isBlank()) {
                prefs.remove(LIBRARY_URI)
            } else {
                prefs[LIBRARY_URI] = value
            }
        }
    }
}

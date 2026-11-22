package io.github.shaoxianshi.gallery.core.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.galleryDataStore by preferencesDataStore(name = "gallery")

/**
 * 应用级设置。**设备本地，不进 `.gallery/`**。
 *
 * 与桌面端的 app-level / library-level 拆分保持一致。
 */
object AppSettings {
    private val LIBRARY_URI = stringPreferencesKey("library_uri")
    private val NAV_TABS = stringPreferencesKey("nav_tabs")
    private val GRID_COLUMNS = intPreferencesKey("grid_columns")
    private val SEARCH_ALL_LIBRARY = booleanPreferencesKey("search_all_library")
    private val GROUP_COLUMNS = intPreferencesKey("group_columns")
    private val GROUP_LAYOUTS = stringPreferencesKey("group_layouts")
    private val SORT_DIRECTIONS = stringPreferencesKey("sort_directions")
    private val VIEWER_SHARE = booleanPreferencesKey("viewer_share")
    private val VIEWER_EDIT = booleanPreferencesKey("viewer_edit")
    private val VIEWER_DELETE = booleanPreferencesKey("viewer_delete")
    private val MOVIE_ADULT_SOURCES = booleanPreferencesKey("movie_adult_sources")
    private val PHOTO_SORT = booleanPreferencesKey("photo_sort")
    private val PHOTO_GROUP = booleanPreferencesKey("photo_group")
    private val SEARCH_HISTORY = stringPreferencesKey("search_history")
    private val LAST_SCAN = longPreferencesKey("last_scan_at")
    private val ALBUM_FOLDERS = stringPreferencesKey("album_folders")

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

    suspend fun loadNavigation(context: Context): NavigationConfig {
        val prefs = context.galleryDataStore.data.first()
        val tabs = prefs[NAV_TABS]
            ?.split(',')
            ?.filter { it.isNotBlank() }
            ?: NavigationConfig.DEFAULT_TABS
        return NavigationConfig(
            tabs = tabs,
            gridColumns = prefs[GRID_COLUMNS] ?: 3,
            groupColumns = prefs[GROUP_COLUMNS] ?: 2,
            searchAllLibrary = prefs[SEARCH_ALL_LIBRARY] ?: true,
            groupLayouts = decodeGroupLayouts(prefs[GROUP_LAYOUTS].orEmpty()),
            sortDirections = decodeSortDirections(prefs[SORT_DIRECTIONS].orEmpty()),
            viewerShare = prefs[VIEWER_SHARE] ?: true,
            viewerEdit = prefs[VIEWER_EDIT] ?: true,
            viewerDelete = prefs[VIEWER_DELETE] ?: true,
            movieAdultSources = prefs[MOVIE_ADULT_SOURCES] ?: false,
            photoSort = prefs[PHOTO_SORT] ?: true,
            photoGroup = prefs[PHOTO_GROUP] ?: true,
        ).normalized()
    }

    suspend fun saveNavigation(context: Context, config: NavigationConfig) {
        val normalized = config.normalized()
        context.galleryDataStore.edit { prefs ->
            prefs[NAV_TABS] = normalized.tabs.joinToString(",")
            prefs[GRID_COLUMNS] = normalized.gridColumns
            prefs[GROUP_COLUMNS] = normalized.groupColumns
            prefs[SEARCH_ALL_LIBRARY] = normalized.searchAllLibrary
            prefs[GROUP_LAYOUTS] = encodeGroupLayouts(normalized.groupLayouts)
            prefs[SORT_DIRECTIONS] = encodeSortDirections(normalized.sortDirections)
            prefs[VIEWER_SHARE] = normalized.viewerShare
            prefs[VIEWER_EDIT] = normalized.viewerEdit
            prefs[VIEWER_DELETE] = normalized.viewerDelete
            prefs[MOVIE_ADULT_SOURCES] = normalized.movieAdultSources
            prefs[PHOTO_SORT] = normalized.photoSort
            prefs[PHOTO_GROUP] = normalized.photoGroup
        }
    }

    suspend fun loadLastScan(context: Context): Long {
        return context.galleryDataStore.data.first()[LAST_SCAN] ?: 0L
    }

    suspend fun saveLastScan(context: Context, value: Long) {
        context.galleryDataStore.edit { prefs -> prefs[LAST_SCAN] = value }
    }

    suspend fun loadAlbumFolders(context: Context): List<String> {
        return context.galleryDataStore.data.first()[ALBUM_FOLDERS]
            ?.split('\u001f')
            ?.filter { it.isNotBlank() }
            .orEmpty()
    }

    suspend fun saveAlbumFolders(context: Context, folders: List<String>) {
        context.galleryDataStore.edit { prefs ->
            val value = folders.filter { it.isNotBlank() }.distinct().joinToString("\u001f")
            if (value.isBlank()) {
                prefs.remove(ALBUM_FOLDERS)
            } else {
                prefs[ALBUM_FOLDERS] = value
            }
        }
    }

    suspend fun loadSearchHistory(context: Context): List<String> {
        return context.galleryDataStore.data.first()[SEARCH_HISTORY]
            ?.split('\u001f')
            ?.filter { it.isNotBlank() }
            .orEmpty()
    }

    suspend fun addSearchHistory(context: Context, query: String) {
        val text = query.trim()
        if (text.isBlank()) return
        context.galleryDataStore.edit { prefs ->
            val current = prefs[SEARCH_HISTORY]
                ?.split('\u001f')
                ?.filter { it.isNotBlank() }
                .orEmpty()
            prefs[SEARCH_HISTORY] = (listOf(text) + current.filterNot { it == text })
                .take(10)
                .joinToString("\u001f")
        }
    }

    suspend fun clearSearchHistory(context: Context) {
        context.galleryDataStore.edit { prefs -> prefs.remove(SEARCH_HISTORY) }
    }
private fun encodeGroupLayouts(layouts: Map<String, String>): String {
    return layouts.entries.joinToString(";") { (key, value) -> "$key=$value" }
}

private fun encodeSortDirections(directions: Map<String, Boolean>): String {
    return directions.entries.joinToString(";") { (key, value) -> "$key=$value" }
}

private fun decodeSortDirections(raw: String): Map<String, Boolean> {
    if (raw.isBlank()) return emptyMap()
    return raw.split(';')
        .mapNotNull { part ->
            val index = part.indexOf('=')
            if (index <= 0) return@mapNotNull null
            val key = part.substring(0, index).trim()
            val value = part.substring(index + 1).trim().toBooleanStrictOrNull()
            if (key.isEmpty() || value == null) null else key to value
        }
        .toMap()
}

private fun decodeGroupLayouts(raw: String): Map<String, String> {
    if (raw.isBlank()) return emptyMap()
    return raw.split(';')
        .mapNotNull { part ->
            val index = part.indexOf('=')
            if (index <= 0) return@mapNotNull null
            val key = part.substring(0, index).trim()
            val value = part.substring(index + 1).trim()
            if (key.isEmpty() || value !in setOf("sections", "groups")) {
                null
            } else {
                key to value
            }
        }
        .toMap()
}

}

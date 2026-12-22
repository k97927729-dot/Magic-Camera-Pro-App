package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.camera.filters.GridMode
import com.example.camera.filters.VideoQualityOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cameraDataStore by preferencesDataStore(name = "magic_camera_prefs")

data class CameraPrefs(
    val favoriteFilterIds: Set<String> = setOf("cine_teal_orange", "film_portra400", "beauty_silk", "bw_leica", "hdr_vivid"),
    val lastFilterId: String = "original",
    val gridMode: GridMode = GridMode.THIRDS,
    val preferredVideoQuality: VideoQualityOption = VideoQualityOption.FHD_1080,
    val mirrorFrontPhoto: Boolean = true,
    val shutterSound: Boolean = true,
    val autoColorOnLaunch: Boolean = false
)

class CameraPreferencesRepository(private val context: Context) {

    private object Keys {
        val FAVORITES = stringSetPreferencesKey("favorite_filters")
        val LAST_FILTER = stringPreferencesKey("last_filter_id")
        val GRID_MODE = stringPreferencesKey("grid_mode")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val MIRROR_FRONT = booleanPreferencesKey("mirror_front_photo")
        val SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        val AUTO_COLOR = booleanPreferencesKey("auto_color_on_launch")
    }

    val prefsFlow: Flow<CameraPrefs> = context.cameraDataStore.data.map { prefs ->
        val defaultFavs = setOf("cine_teal_orange", "film_portra400", "beauty_silk", "bw_leica", "hdr_vivid")
        CameraPrefs(
            favoriteFilterIds = prefs[Keys.FAVORITES] ?: defaultFavs,
            lastFilterId = prefs[Keys.LAST_FILTER] ?: "original",
            gridMode = runCatching { GridMode.valueOf(prefs[Keys.GRID_MODE] ?: GridMode.THIRDS.name) }
                .getOrDefault(GridMode.THIRDS),
            preferredVideoQuality = runCatching {
                VideoQualityOption.valueOf(prefs[Keys.VIDEO_QUALITY] ?: VideoQualityOption.FHD_1080.name)
            }.getOrDefault(VideoQualityOption.FHD_1080),
            mirrorFrontPhoto = prefs[Keys.MIRROR_FRONT] ?: true,
            shutterSound = prefs[Keys.SHUTTER_SOUND] ?: true,
            autoColorOnLaunch = prefs[Keys.AUTO_COLOR] ?: false
        )
    }

    suspend fun toggleFavorite(filterId: String) {
        context.cameraDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITES]
                ?: setOf("cine_teal_orange", "film_portra400", "beauty_silk", "bw_leica", "hdr_vivid")).toMutableSet()
            if (!current.add(filterId)) {
                current.remove(filterId)
            }
            prefs[Keys.FAVORITES] = current
        }
    }

    suspend fun setLastFilter(filterId: String) {
        context.cameraDataStore.edit { it[Keys.LAST_FILTER] = filterId }
    }

    suspend fun setGridMode(mode: GridMode) {
        context.cameraDataStore.edit { it[Keys.GRID_MODE] = mode.name }
    }

    suspend fun setVideoQuality(quality: VideoQualityOption) {
        context.cameraDataStore.edit { it[Keys.VIDEO_QUALITY] = quality.name }
    }

    suspend fun setMirrorFrontPhoto(mirror: Boolean) {
        context.cameraDataStore.edit { it[Keys.MIRROR_FRONT] = mirror }
    }

    suspend fun setShutterSound(enabled: Boolean) {
        context.cameraDataStore.edit { it[Keys.SHUTTER_SOUND] = enabled }
    }

    suspend fun setAutoColorOnLaunch(enabled: Boolean) {
        context.cameraDataStore.edit { it[Keys.AUTO_COLOR] = enabled }
    }
}

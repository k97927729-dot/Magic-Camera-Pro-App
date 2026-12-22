package com.example.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "MediaStoreRepository"
private const val ALBUM_FOLDER = "MagicCameraPro"

data class GalleryItem(
    val uri: Uri,
    val displayName: String,
    val isVideo: Boolean,
    val dateAddedSec: Long,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val width: Int = 0,
    val height: Int = 0
)

/**
 * Play-policy compliant scoped-storage MediaStore repository for saving and browsing
 * Magic Camera Pro photos and videos without broad READ_MEDIA_* permissions.
 */
class MediaStoreRepository(private val context: Context) {

    private val resolver = context.contentResolver

    private fun timestampName(prefix: String, ext: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return "${prefix}_$stamp.$ext"
    }

    suspend fun savePhotoToGallery(bitmap: Bitmap, filterTag: String): Uri? = withContext(Dispatchers.IO) {
        val safeTag = filterTag.replace(Regex("[^a-zA-Z0-9_]"), "").take(16).ifBlank { "Magic" }
        val fileName = timestampName("MCP_$safeTag", "jpg")
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$ALBUM_FOLDER")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        var itemUri: Uri? = null
        return@withContext try {
            itemUri = resolver.insert(collection, values) ?: return@withContext null
            resolver.openOutputStream(itemUri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }
            itemUri
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save photo to MediaStore", e)
            itemUri?.let { runCatching { resolver.delete(it, null, null) } }
            null
        }
    }

    suspend fun saveVideoFileToGallery(tempFile: File, modeTag: String): Uri? = withContext(Dispatchers.IO) {
        if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
        val safeTag = modeTag.replace(Regex("[^a-zA-Z0-9_]"), "").take(12).ifBlank { "VID" }
        val fileName = timestampName("MCP_$safeTag", "mp4")
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$ALBUM_FOLDER")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        var itemUri: Uri? = null
        return@withContext try {
            itemUri = resolver.insert(collection, values) ?: return@withContext null
            resolver.openOutputStream(itemUri)?.use { out ->
                FileInputStream(tempFile).use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }
            runCatching { tempFile.delete() }
            itemUri
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save video to MediaStore", e)
            itemUri?.let { runCatching { resolver.delete(it, null, null) } }
            null
        }
    }

    /**
     * Queries photos & videos created by Magic Camera Pro (zero broad permissions needed
     * on API 29+ because the app owns its own MediaStore entries!).
     */
    suspend fun loadAppMedia(): List<GalleryItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<GalleryItem>()

        // Photos
        try {
            val photoCols = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT
            )
            val selection = "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?"
            val args = arrayOf("MCP_%")
            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                photoCols,
                selection,
                args,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { c ->
                val idIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val wIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val hIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                while (c.moveToNext()) {
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(idIdx))
                    items.add(
                        GalleryItem(
                            uri = uri,
                            displayName = c.getString(nameIdx) ?: "Photo",
                            isVideo = false,
                            dateAddedSec = c.getLong(dateIdx),
                            sizeBytes = c.getLong(sizeIdx),
                            width = c.getInt(wIdx),
                            height = c.getInt(hIdx)
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Photo query warning", e)
        }

        // Videos
        try {
            val videoCols = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT
            )
            val selection = "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
            val args = arrayOf("MCP_%")
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                videoCols,
                selection,
                args,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { c ->
                val idIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val dateIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val durIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val wIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                while (c.moveToNext()) {
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, c.getLong(idIdx))
                    items.add(
                        GalleryItem(
                            uri = uri,
                            displayName = c.getString(nameIdx) ?: "Video",
                            isVideo = true,
                            dateAddedSec = c.getLong(dateIdx),
                            durationMs = c.getLong(durIdx),
                            sizeBytes = c.getLong(sizeIdx),
                            width = c.getInt(wIdx),
                            height = c.getInt(hIdx)
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Video query warning", e)
        }

        items.sortedByDescending { it.dateAddedSec }
    }

    suspend fun deleteItem(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            resolver.delete(uri, null, null) > 0
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete media item", e)
            false
        }
    }
}

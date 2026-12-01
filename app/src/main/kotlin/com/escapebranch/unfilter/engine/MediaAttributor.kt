package com.escapebranch.unfilter.engine

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaAttributor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    data class MediaAttribution(
        val images: Long = 0L,
        val videos: Long = 0L,
        val audio: Long = 0L,
        val documents: Long = 0L,
        val totalMedia: Long = 0L,
        val accessible: Boolean = true,
        val limitation: String? = null,
    )

    fun attributeMedia(packageName: String): MediaAttribution {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return MediaAttribution(
                accessible = false,
                limitation = "Media attribution requires Android 10+",
            )
        }

        return try {
            val imagesSize = queryMediaSize(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, packageName)
            val videosSize = queryMediaSize(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, packageName)
            val audioSize = queryMediaSize(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, packageName)
            val documentsSize = queryMediaSize(MediaStore.Downloads.EXTERNAL_CONTENT_URI, packageName)
            val total = imagesSize + videosSize + audioSize + documentsSize

            MediaAttribution(
                images = imagesSize,
                videos = videosSize,
                audio = audioSize,
                documents = documentsSize,
                totalMedia = total,
                accessible = true,
            )
        } catch (_: SecurityException) {
            MediaAttribution(
                accessible = false,
                limitation = "Storage permission required for media attribution",
            )
        } catch (e: Exception) {
            MediaAttribution(
                accessible = false,
                limitation = "Media query failed: ${e.message}",
            )
        }
    }

    private fun queryMediaSize(uri: Uri, packageName: String): Long {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return 0L
        var cursor: Cursor? = null
        var totalSize = 0L
        try {
            val projection = arrayOf(MediaStore.MediaColumns.SIZE)
            val selection = "${MediaStore.MediaColumns.OWNER_PACKAGE_NAME} = ?"
            val selectionArgs = arrayOf(packageName)

            cursor = context.contentResolver.query(uri, projection, selection, selectionArgs, null)
            if (cursor != null && cursor.moveToFirst()) {
                val sizeIndex = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                if (sizeIndex >= 0) {
                    do {
                        val size = cursor.getLong(sizeIndex)
                        if (size > 0) totalSize += size
                    } while (cursor.moveToNext())
                }
            }
        } catch (_: SecurityException) {
            return 0L
        } catch (_: Exception) {
            return totalSize
        } finally {
            cursor?.close()
        }
        return totalSize
    }

    fun isMediaAttributionSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
}

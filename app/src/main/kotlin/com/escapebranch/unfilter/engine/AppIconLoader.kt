package com.escapebranch.unfilter.engine

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads and caches installed application icons natively without Binder byte-array serialization.
 */
@Singleton
class AppIconLoader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val packageManager: PackageManager = context.packageManager

    // Cache up to ~12MB of scaled 128x128 ARGB_8888 bitmaps (~64KB each => ~180 icons)
    private val memoryCache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun loadIconBitmap(packageName: String, sizePx: Int = DEFAULT_ICON_SIZE): Bitmap? {
        val cacheKey = "$packageName:$sizePx"
        memoryCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            memoryCache.get(cacheKey)?.let { return@withContext it }
            try {
                val appInfo = packageManager.getApplicationInfoCompat(packageName, 0)
                val drawable = packageManager.getApplicationIcon(appInfo)
                val bitmap = drawableToScaledBitmap(drawable, sizePx)
                if (bitmap != null) {
                    memoryCache.put(cacheKey, bitmap)
                }
                bitmap
            } catch (_: Throwable) {
                null
            }
        }
    }

    suspend fun loadImageBitmap(packageName: String, sizePx: Int = DEFAULT_ICON_SIZE): ImageBitmap? =
        loadIconBitmap(packageName, sizePx)?.asImageBitmap()

    fun getCachedImageBitmap(packageName: String, sizePx: Int = DEFAULT_ICON_SIZE): ImageBitmap? =
        memoryCache.get("$packageName:$sizePx")?.asImageBitmap()

    fun clear() {
        memoryCache.evictAll()
    }

    private fun drawableToScaledBitmap(drawable: Drawable, targetSize: Int): Bitmap? {
        return try {
            val sourceBitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                drawable.bitmap
            } else {
                val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: targetSize
                val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: targetSize
                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                }
            }
            if (sourceBitmap.width == targetSize && sourceBitmap.height == targetSize) {
                sourceBitmap
            } else {
                Bitmap.createScaledBitmap(sourceBitmap, targetSize, targetSize, true)
            }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        const val DEFAULT_ICON_SIZE = 128
    }
}

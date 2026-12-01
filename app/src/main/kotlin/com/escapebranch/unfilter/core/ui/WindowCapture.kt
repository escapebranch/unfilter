package com.escapebranch.unfilter.core.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.Window
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.view.drawToBitmap
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Captures the rendered contents of [view] on demand without keeping a permanent offscreen
 * GraphicsLayer recording active across idle frames.
 */
suspend fun captureViewBitmap(view: View): ImageBitmap? {
    val width = view.width
    val height = view.height
    if (width <= 0 || height <= 0 || !view.isAttachedToWindow) return null

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val window = view.context.findWindow()
        if (window != null) {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val location = IntArray(2).also { view.getLocationInWindow(it) }
            val bounds = Rect(
                location[0],
                location[1],
                location[0] + width,
                location[1] + height,
            )
            val copied = suspendCancellableCoroutine<Boolean> { continuation ->
                try {
                    PixelCopy.request(
                        window,
                        bounds,
                        bitmap,
                        { result ->
                            if (continuation.isActive) {
                                continuation.resume(result == PixelCopy.SUCCESS)
                            }
                        },
                        Handler(Looper.getMainLooper()),
                    )
                } catch (_: IllegalArgumentException) {
                    if (continuation.isActive) {
                        continuation.resume(false)
                    }
                }
            }
            if (copied) {
                return bitmap.asImageBitmap()
            }
            bitmap.recycle()
        }
    }

    return runCatching { view.drawToBitmap().asImageBitmap() }.getOrNull()
}

private tailrec fun Context.findWindow(): Window? = when (this) {
    is Activity -> window
    is ContextWrapper -> baseContext.findWindow()
    else -> null
}

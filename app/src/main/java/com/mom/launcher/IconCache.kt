package com.mom.launcher

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.VectorDrawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

object IconCache {
    private const val MAX_ICON_PX = 128
    // 8 MB cap in KB (~128 icons at 128x128 ARGB_8888)
    private const val MAX_CACHE_KB = 8 * 1024

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val bytes = value.width * value.height * 4
            return max(1, bytes / 1024)
        }
    }

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun remove(packageName: String) {
        cache.remove(packageName)
    }

    fun clear() {
        cache.evictAll()
    }

    suspend fun loadIcon(pm: PackageManager, packageName: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            cache.get(packageName)?.let { return@withContext it }

            val drawable = loadDrawableSafely(pm, packageName) ?: return@withContext null
            val imageBitmap = drawableToImageBitmap(drawable, MAX_ICON_PX) ?: return@withContext null
            cache.put(packageName, imageBitmap)
            imageBitmap
        }

    private fun loadDrawableSafely(pm: PackageManager, packageName: String): Drawable? {
        return try {
            pm.getApplicationIcon(packageName)
        } catch (_: Throwable) {
            try {
                val appInfo = pm.getApplicationInfo(
                    packageName,
                    PackageManager.MATCH_UNINSTALLED_PACKAGES
                )
                appInfo.loadIcon(pm)
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable, maxSizePx: Int): ImageBitmap? {
        return try {
            when (drawable) {
                is BitmapDrawable -> {
                    val src = drawable.bitmap
                    if (src == null || src.isRecycled) return null
                    if (src.config == Bitmap.Config.HARDWARE) {
                        // Hardware bitmaps cannot be drawn onto a software Canvas directly; copy first.
                        val software = src.copy(Bitmap.Config.ARGB_8888, false) ?: return null
                        val scaled = scaleDownBitmap(software, maxSizePx)
                        if (scaled !== software) {
                            software.recycle()
                        }
                        scaled.asImageBitmap()
                    } else {
                        scaleDownBitmap(src, maxSizePx).asImageBitmap()
                    }
                }

                is AdaptiveIconDrawable -> {
                    renderDrawableToBitmap(drawable, maxSizePx, maxSizePx)?.asImageBitmap()
                }

                is VectorDrawable -> {
                    val (w, h) = computeTargetSize(drawable.intrinsicWidth, drawable.intrinsicHeight, maxSizePx)
                    renderDrawableToBitmap(drawable, w, h)?.asImageBitmap()
                }

                else -> {
                    val (w, h) = computeTargetSize(drawable.intrinsicWidth, drawable.intrinsicHeight, maxSizePx)
                    renderDrawableToBitmap(drawable, w, h)?.asImageBitmap()
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun scaleDownBitmap(src: Bitmap, maxSizePx: Int): Bitmap {
        val width = src.width
        val height = src.height
        if (width <= 0 || height <= 0) return src
        if (width <= maxSizePx && height <= maxSizePx) return src

        val ratio = maxSizePx.toFloat() / max(width, height).toFloat()
        val targetW = max(1, (width * ratio).roundToInt())
        val targetH = max(1, (height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }

    private fun computeTargetSize(intrinsicW: Int, intrinsicH: Int, maxSizePx: Int): Pair<Int, Int> {
        if (intrinsicW <= 0 || intrinsicH <= 0) {
            return maxSizePx to maxSizePx
        }
        if (intrinsicW <= maxSizePx && intrinsicH <= maxSizePx) {
            return intrinsicW to intrinsicH
        }
        val ratio = maxSizePx.toFloat() / max(intrinsicW, intrinsicH).toFloat()
        return max(1, (intrinsicW * ratio).roundToInt()) to max(1, (intrinsicH * ratio).roundToInt())
    }

    private fun renderDrawableToBitmap(drawable: Drawable, width: Int, height: Int): Bitmap? {
        val safeW = width.coerceIn(1, MAX_ICON_PX)
        val safeH = height.coerceIn(1, MAX_ICON_PX)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val oldBounds = drawable.copyBounds()
        return try {
            drawable.setBounds(0, 0, safeW, safeH)
            drawable.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            bitmap.recycle()
            null
        } finally {
            drawable.bounds = oldBounds
        }
    }
}

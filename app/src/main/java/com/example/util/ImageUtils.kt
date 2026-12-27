package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream

object ImageUtils {
    private const val BITMAP_CACHE_BYTES = 12 * 1024 * 1024 // 12 MB bounded avatar/photo cache

    private val bitmapCache = object : LruCache<String, Bitmap>(BITMAP_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            value.byteCount.coerceAtLeast(1)
    }

    private fun cacheKey(base64: String, maxDim: Int): String {
        val sampleHead = if (base64.length > 24) base64.substring(0, 24) else base64
        val sampleTail = if (base64.length > 48) base64.substring(base64.length - 24) else ""
        return "${base64.length}:$maxDim:${base64.hashCode()}:$sampleHead:$sampleTail"
    }

    @Volatile
    private var cachedOfficialLogo: Bitmap? = null

    fun invalidateBitmapCache() {
        bitmapCache.evictAll()
    }

    /**
     * Loads the official high-resolution Jamiah Muhammadia Badaria logo (1024x1024)
     * with density scaling disabled so it remains crystal clear in UI headers,
     * login screens, cards, and exported PDFs. Caller must NOT recycle this shared bitmap.
     */
    fun loadOfficialLogoBitmap(context: Context): Bitmap? {
        cachedOfficialLogo?.takeIf { !it.isRecycled }?.let { return it }
        return synchronized(this) {
            cachedOfficialLogo?.takeIf { !it.isRecycled } ?: run {
                val opts = BitmapFactory.Options().apply {
                    inScaled = false
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val bmp = runCatching {
                    BitmapFactory.decodeResource(
                        context.applicationContext.resources,
                        com.example.R.drawable.logo_jamiah_official,
                        opts
                    )
                }.getOrNull()
                if (bmp != null) {
                    cachedOfficialLogo = bmp
                }
                bmp
            }
        }
    }

    @Volatile
    private var cachedOfficialLogoThumb: Bitmap? = null

    /**
     * Loads a memory-friendly scaled copy of the official Jamiah Muhammadia Badaria logo
     * for compact UI indicators and overlays without redrawing a 4 MB 1024x1024 bitmap.
     */
    fun loadOfficialLogoLoaderBitmap(context: Context, maxDim: Int = 256): Bitmap? {
        val safeMax = maxDim.coerceIn(64, 512)
        cachedOfficialLogoThumb?.takeIf { !it.isRecycled && it.width >= safeMax }?.let { return it }
        return synchronized(this) {
            cachedOfficialLogoThumb?.takeIf { !it.isRecycled && it.width >= safeMax } ?: run {
                val full = loadOfficialLogoBitmap(context) ?: return@run null
                val scale = minOf(safeMax.toFloat() / full.width, safeMax.toFloat() / full.height, 1f)
                val targetW = (full.width * scale).toInt().coerceAtLeast(1)
                val targetH = (full.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (targetW < full.width || targetH < full.height) {
                    runCatching { Bitmap.createScaledBitmap(full, targetW, targetH, true) }.getOrNull() ?: full
                } else {
                    full
                }
                if (scaled != full) {
                    cachedOfficialLogoThumb = scaled
                }
                scaled
            }
        }
    }

    fun uriToCompressedBase64(context: Context, uri: Uri, maxDim: Int = 256, quality: Int = 76): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
            val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
            val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(original, targetW, targetH, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(45, 95), baos)
            if (scaled != original) scaled.recycle()
            original.recycle()
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        val key = cacheKey(base64, 0)
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                bitmapCache.put(key, bmp)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64Scaled(base64: String, maxDim: Int = 240): Bitmap? {
        if (base64.isBlank()) return null
        val key = cacheKey(base64, maxDim)
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxSrc = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxSrc / (sampleSize * 2) >= maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
            val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
            val result = if (ratio >= 0.99f) {
                decoded
            } else {
                val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                if (scaled != decoded) decoded.recycle()
                scaled
            }
            bitmapCache.put(key, result)
            result
        } catch (_: Exception) {
            null
        }
    }
    fun loadBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1200): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxSrc = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxSrc / (sampleSize * 2) >= maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees % 360f == 0f) return bitmap
        val matrix = android.graphics.Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun bitmapToCompressedBase64(bitmap: Bitmap, maxDim: Int = 360, quality: Int = 80): String? {
        return try {
            val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
            val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            val scaled = if (targetW != bitmap.width || targetH != bitmap.height) {
                Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            } else {
                bitmap
            }
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 95), baos)
            if (scaled != bitmap) scaled.recycle()
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun cropAndProcessBitmap(
        source: Bitmap,
        rotationDegrees: Float,
        normX: Float,
        normY: Float,
        normW: Float,
        normH: Float,
        targetDim: Int = 360,
        quality: Int = 80
    ): String? {
        return try {
            val rotated = rotateBitmap(source, rotationDegrees)
            val left = (normX * rotated.width).toInt().coerceIn(0, rotated.width - 1)
            val top = (normY * rotated.height).toInt().coerceIn(0, rotated.height - 1)
            val width = (normW * rotated.width).toInt().coerceIn(1, rotated.width - left)
            val height = (normH * rotated.height).toInt().coerceIn(1, rotated.height - top)

            val cropped = Bitmap.createBitmap(rotated, left, top, width, height)
            val base64 = bitmapToCompressedBase64(cropped, maxDim = targetDim, quality = quality)
            if (cropped != rotated) cropped.recycle()
            if (rotated != source) rotated.recycle()
            base64
        } catch (_: Exception) {
            null
        }
    }
}

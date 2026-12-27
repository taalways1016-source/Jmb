package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Normalized quad corner points in [0..1] image coordinates:
 * topLeft, topRight, bottomRight, bottomLeft.
 */
data class ScanQuad(
    val topLeft: Pair<Float, Float> = 0.06f to 0.06f,
    val topRight: Pair<Float, Float> = 0.94f to 0.06f,
    val bottomRight: Pair<Float, Float> = 0.94f to 0.94f,
    val bottomLeft: Pair<Float, Float> = 0.06f to 0.94f,
) {
    fun toPointsList(): List<Pair<Float, Float>> = listOf(topLeft, topRight, bottomRight, bottomLeft)
}

enum class ScanFilterMode(val label: String) {
    ORIGINAL("Original"),
    COLOR_ENHANCE("Enhanced"),
    GRAYSCALE("Grayscale"),
    BLACK_AND_WHITE("B&W Crisp");
}

data class ScannedPage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val originalBitmap: Bitmap,
    val quad: ScanQuad = ScanQuad(),
    val rotationDegrees: Int = 0,
    val filterMode: ScanFilterMode = ScanFilterMode.COLOR_ENHANCE,
    val brightness: Float = 0f, // -50..50
    val contrast: Float = 1.15f, // 0.5..2.0
    val processedBitmap: Bitmap? = null,
)

/**
 * Pure Kotlin offline CamScanner-style document processing engine:
 * - Automatic paper edge / boundary quad detection using luminance gradient scanning
 * - Real 4-point projective perspective warp (Android Matrix.setPolyToPoly)
 * - Rotation (90-degree increments)
 * - Original, Color Enhancement, Grayscale, and Crisp B&W thresholding filters
 * - Brightness & Contrast adjustment
 * - Multi-page A4 PDF assembly via native android.graphics.pdf.PdfDocument
 */
object DocumentScannerProcessor {

    /**
     * Automatically detects paper document boundaries on a downscaled copy by measuring
     * luminance gradients inward from each quadrant/edge toward the center.
     * Falls back gracefully to a safe inset rectangle if contrast is uniform.
     */
    fun detectDocumentEdges(bitmap: Bitmap): ScanQuad {
        val sampleW = 160
        val sampleH = ((bitmap.height.toFloat() / bitmap.width.coerceAtLeast(1).toFloat()) * sampleW)
            .roundToInt().coerceIn(80, 240)
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)

        val luma = Array(sampleH) { IntArray(sampleW) }
        val pixels = IntArray(sampleW * sampleH)
        scaled.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH)
        for (y in 0 until sampleH) {
            val rowOff = y * sampleW
            for (x in 0 until sampleW) {
                val c = pixels[rowOff + x]
                luma[y][x] = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
            }
        }
        if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()

        // Find dominant bright paper region using edge-gradient + brightness transition
        val centerLuma = run {
            var sum = 0L
            var cnt = 0
            val y0 = sampleH / 3
            val y1 = (sampleH * 2) / 3
            val x0 = sampleW / 3
            val x1 = (sampleW * 2) / 3
            for (y in y0 until y1) {
                for (x in x0 until x1) {
                    sum += luma[y][x]
                    cnt++
                }
            }
            if (cnt > 0) (sum / cnt).toInt() else 180
        }

        val threshold = (centerLuma * 0.72f).roundToInt().coerceIn(60, 210)
        val minBand = 2
        var topY = sampleH / 16
        var bottomY = sampleH - sampleH / 16
        var leftX = sampleW / 16
        var rightX = sampleW - sampleW / 16

        fun rowPaperFraction(y: Int): Float {
            var bright = 0
            for (x in (sampleW / 8) until (sampleW * 7 / 8)) {
                if (luma[y][x] >= threshold) bright++
            }
            val total = (sampleW * 6 / 8).coerceAtLeast(1)
            return bright.toFloat() / total.toFloat()
        }

        fun colPaperFraction(x: Int): Float {
            var bright = 0
            for (y in (sampleH / 8) until (sampleH * 7 / 8)) {
                if (luma[y][x] >= threshold) bright++
            }
            val total = (sampleH * 6 / 8).coerceAtLeast(1)
            return bright.toFloat() / total.toFloat()
        }

        for (y in minBand until sampleH / 3) {
            if (rowPaperFraction(y) >= 0.45f) {
                topY = y
                break
            }
        }
        for (y in (sampleH - minBand - 1) downTo (sampleH * 2 / 3)) {
            if (rowPaperFraction(y) >= 0.45f) {
                bottomY = y
                break
            }
        }
        for (x in minBand until sampleW / 3) {
            if (colPaperFraction(x) >= 0.45f) {
                leftX = x
                break
            }
        }
        for (x in (sampleW - minBand - 1) downTo (sampleW * 2 / 3)) {
            if (colPaperFraction(x) >= 0.45f) {
                rightX = x
                break
            }
        }

        val lx = (leftX.toFloat() / sampleW).coerceIn(0.02f, 0.30f)
        val rx = (rightX.toFloat() / sampleW).coerceIn(0.70f, 0.98f)
        val ty = (topY.toFloat() / sampleH).coerceIn(0.02f, 0.30f)
        val by = (bottomY.toFloat() / sampleH).coerceIn(0.70f, 0.98f)

        // Ensure a sane document area (at least 40% of image width & height)
        if ((rx - lx) < 0.40f || (by - ty) < 0.40f) {
            return ScanQuad()
        }
        return ScanQuad(
            topLeft = lx to ty,
            topRight = rx to ty,
            bottomRight = rx to by,
            bottomLeft = lx to by,
        )
    }

    fun rotateBitmap(bitmap: Bitmap, degrees: Int): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return bitmap
        val m = Matrix().apply { postRotate(norm.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }

    /**
     * Applies 4-point perspective correction warping the arbitrary quad into a clean rectangle.
     */
    fun applyPerspectiveCrop(source: Bitmap, quad: ScanQuad, maxOutDim: Int = 1800): Bitmap {
        val w = source.width.toFloat()
        val h = source.height.toFloat()

        val x0 = (quad.topLeft.first.coerceIn(0f, 1f)) * w
        val y0 = (quad.topLeft.second.coerceIn(0f, 1f)) * h
        val x1 = (quad.topRight.first.coerceIn(0f, 1f)) * w
        val y1 = (quad.topRight.second.coerceIn(0f, 1f)) * h
        val x2 = (quad.bottomRight.first.coerceIn(0f, 1f)) * w
        val y2 = (quad.bottomRight.second.coerceIn(0f, 1f)) * h
        val x3 = (quad.bottomLeft.first.coerceIn(0f, 1f)) * w
        val y3 = (quad.bottomLeft.second.coerceIn(0f, 1f)) * h

        val topWidth = hypot(x1 - x0, y1 - y0)
        val bottomWidth = hypot(x2 - x3, y2 - y3)
        val leftHeight = hypot(x3 - x0, y3 - y0)
        val rightHeight = hypot(x2 - x1, y2 - y1)

        var outW = max(topWidth, bottomWidth).roundToInt().coerceAtLeast(200)
        var outH = max(leftHeight, rightHeight).roundToInt().coerceAtLeast(200)

        if (max(outW, outH) > maxOutDim) {
            val scale = maxOutDim.toFloat() / max(outW, outH).toFloat()
            outW = (outW * scale).roundToInt().coerceAtLeast(200)
            outH = (outH * scale).roundToInt().coerceAtLeast(200)
        }

        val srcPoly = floatArrayOf(x0, y0, x1, y1, x2, y2, x3, y3)
        val dstPoly = floatArrayOf(0f, 0f, outW.toFloat(), 0f, outW.toFloat(), outH.toFloat(), 0f, outH.toFloat())

        val matrix = Matrix()
        val ok = matrix.setPolyToPoly(srcPoly, 0, dstPoly, 0, 4)
        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        output.eraseColor(Color.WHITE)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (ok) {
            canvas.drawBitmap(source, matrix, paint)
        } else {
            // Safe axis-aligned crop fallback if quad is degenerate
            val left = min(x0, x3).coerceIn(0f, w - 1f)
            val top = min(y0, y1).coerceIn(0f, h - 1f)
            val right = max(x1, x2).coerceIn(left + 1f, w)
            val bottom = max(y2, y3).coerceIn(top + 1f, h)
            val srcRect = android.graphics.Rect(left.toInt(), top.toInt(), right.toInt(), bottom.toInt())
            canvas.drawBitmap(source, srcRect, RectF(0f, 0f, outW.toFloat(), outH.toFloat()), paint)
        }
        return output
    }

    /**
     * Applies full scan enhancement pipeline: rotation -> perspective crop -> filter -> brightness/contrast.
     */
    fun processPage(page: ScannedPage): Bitmap {
        val cropped = applyPerspectiveCrop(page.originalBitmap, page.quad)
        val rotated = rotateBitmap(cropped, page.rotationDegrees)
        if (rotated !== cropped && !cropped.isRecycled) cropped.recycle()
        val filtered = applyFilterAndTone(rotated, page.filterMode, page.brightness, page.contrast)
        if (filtered !== rotated && !rotated.isRecycled) rotated.recycle()
        return filtered
    }

    fun applyFilterAndTone(
        bitmap: Bitmap,
        filterMode: ScanFilterMode,
        brightness: Float = 0f,
        contrast: Float = 1.0f,
    ): Bitmap {
        if (filterMode == ScanFilterMode.BLACK_AND_WHITE) {
            return applyAdaptiveBlackAndWhite(bitmap, brightness, contrast)
        }

        val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val cm = ColorMatrix()
        when (filterMode) {
            ScanFilterMode.ORIGINAL -> {
                // Keep natural tones
            }
            ScanFilterMode.COLOR_ENHANCE -> {
                cm.setSaturation(1.22f)
            }
            ScanFilterMode.GRAYSCALE -> {
                cm.setSaturation(0f)
            }
            ScanFilterMode.BLACK_AND_WHITE -> Unit
        }

        val c = if (filterMode == ScanFilterMode.COLOR_ENHANCE) (contrast * 1.12f).coerceIn(0.5f, 2.5f) else contrast.coerceIn(0.5f, 2.5f)
        val b = brightness.coerceIn(-80f, 80f) + if (filterMode == ScanFilterMode.COLOR_ENHANCE) 8f else 0f
        val translate = (-0.5f * c + 0.5f) * 255f + b
        val toneMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, translate,
                0f, c, 0f, 0f, translate,
                0f, 0f, c, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(toneMatrix)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return out
    }

    private fun applyAdaptiveBlackAndWhite(
        bitmap: Bitmap,
        brightness: Float,
        contrast: Float,
    ): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var sumLuma = 0L
        val gray = IntArray(w * h)
        for (i in pixels.indices) {
            val px = pixels[i]
            val l = (Color.red(px) * 299 + Color.green(px) * 587 + Color.blue(px) * 114) / 1000
            val adjusted = (((l - 128) * contrast) + 128 + brightness).roundToInt().coerceIn(0, 255)
            gray[i] = adjusted
            sumLuma += adjusted
        }
        val mean = (sumLuma / pixels.size.coerceAtLeast(1)).toInt()
        val cut = (mean * 0.86f).roundToInt().coerceIn(70, 200)

        for (i in pixels.indices) {
            val v = gray[i]
            pixels[i] = when {
                v < cut -> Color.rgb(20, 24, 32) // Crisp dark ink
                v < cut + 28 -> Color.rgb(190, 194, 202) // Smooth anti-alias edge
                else -> Color.WHITE // Clean paper background
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Combines ordered scanned pages into a single multi-page A4 PDF ready for JMB Document Vault.
     */
    fun buildMultiPagePdf(pages: List<Bitmap>): Result<ByteArray> = runCatching {
        require(pages.isNotEmpty()) { "Add at least one scanned page before creating PDF." }

        fun renderPdf(scaleCap: Int): ByteArray {
            val doc = PdfDocument()
            val a4W = 595
            val a4H = 842
            val margin = 20f
            try {
                pages.forEachIndexed { idx, rawBmp ->
                    val bmp = if (scaleCap > 0 && (rawBmp.width > scaleCap || rawBmp.height > scaleCap)) {
                        val factor = min(
                            scaleCap.toFloat() / rawBmp.width.coerceAtLeast(1),
                            scaleCap.toFloat() / rawBmp.height.coerceAtLeast(1)
                        )
                        val w = (rawBmp.width * factor).roundToInt().coerceAtLeast(1)
                        val h = (rawBmp.height * factor).roundToInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(rawBmp, w, h, true)
                    } else {
                        rawBmp
                    }
                    try {
                        val isLandscape = bmp.width > bmp.height
                        val pageW = if (isLandscape) a4H else a4W
                        val pageH = if (isLandscape) a4W else a4H
                        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
                        val page = doc.startPage(pageInfo)
                        val canvas = page.canvas
                        canvas.drawColor(Color.WHITE)

                        val maxW = pageW - margin * 2f
                        val maxH = pageH - margin * 2f
                        val scale = min(maxW / bmp.width.coerceAtLeast(1), maxH / bmp.height.coerceAtLeast(1))
                        val drawW = bmp.width * scale
                        val drawH = bmp.height * scale
                        val left = (pageW - drawW) / 2f
                        val top = (pageH - drawH) / 2f
                        val dst = RectF(left, top, left + drawW, top + drawH)
                        canvas.drawBitmap(bmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                        doc.finishPage(page)
                    } finally {
                        if (bmp !== rawBmp && !bmp.isRecycled) bmp.recycle()
                    }
                }
                val baos = ByteArrayOutputStream()
                doc.writeTo(baos)
                return baos.toByteArray()
            } finally {
                doc.close()
            }
        }

        val maxAllowed = com.example.data.model.StudentDocument.MAX_FILE_BYTES.toInt()
        var bytes = renderPdf(0)
        if (bytes.size > maxAllowed) {
            bytes = renderPdf(1200)
        }
        if (bytes.size > maxAllowed) {
            bytes = renderPdf(850)
        }
        require(bytes.isNotEmpty()) { "Generated PDF was empty." }
        require(bytes.size <= maxAllowed) {
            "Scanned PDF (${com.example.data.model.StudentDocumentDefaults.formatFileSize(bytes.size.toLong())}) exceeds maximum JMB Document Vault size (${com.example.data.model.StudentDocumentDefaults.formatFileSize(com.example.data.model.StudentDocument.MAX_FILE_BYTES)}). Try splitting into fewer pages."
        }
        bytes
    }
}

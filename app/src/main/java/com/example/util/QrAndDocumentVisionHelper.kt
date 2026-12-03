package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.data.model.ParsedQrInfo
import com.example.data.model.QrInfoParser
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class DocumentBoundary(
    val detected: Boolean,
    val topLeft: PointF,
    val topRight: PointF,
    val bottomRight: PointF,
    val bottomLeft: PointF,
    val confidence: Float,
) {
    companion object {
        fun defaultGuide(): DocumentBoundary = DocumentBoundary(
            detected = false,
            topLeft = PointF(0.10f, 0.14f),
            topRight = PointF(0.90f, 0.14f),
            bottomRight = PointF(0.90f, 0.86f),
            bottomLeft = PointF(0.10f, 0.86f),
            confidence = 0f,
        )
    }
}

data class ScannedPageItem(
    val id: String,
    val rawBitmap: Bitmap,
    val processedBitmap: Bitmap,
    val boundary: DocumentBoundary,
    val enhanced: Boolean = true,
    val qrInfo: ParsedQrInfo? = null,
)

data class PdfRenderResult(
    val pages: List<Bitmap>,
    val totalPageCount: Int,
    val detectedQr: ParsedQrInfo?,
    val localOcrSample: String,
)

object QrAndDocumentVisionHelper {

    private val barcodeScanner by lazy {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    private val latinTextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    /**
     * Generates a clean QR bitmap encoding [payload] using ZXing.
     */
    fun generateQrCodeBitmap(payload: String, sizePx: Int = 220): Bitmap? {
        if (payload.isBlank()) return null
        return runCatching {
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.rgb(18, 59, 114) else Color.WHITE
                }
            }
            bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            bmp
        }.getOrNull()
    }

    /**
     * Decodes QR code from an InputImage (live camera frame) using ML Kit Barcode Scanning locally.
     */
    suspend fun decodeQrFromInputImage(image: InputImage): ParsedQrInfo? =
        suspendCancellableCoroutine { cont ->
            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val qr = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                    if (cont.isActive) {
                        cont.resume(qr?.let { QrInfoParser.parse(it.rawValue, "QR_CODE") })
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    /**
     * Decodes QR locally from a Bitmap using ZXing first (pure local, zero latency) and ML Kit fallback.
     */
    suspend fun decodeQrFromBitmap(bitmap: Bitmap): ParsedQrInfo? {
        decodeQrWithZxing(bitmap)?.let { return it }
        return runCatching {
            suspendCancellableCoroutine { cont ->
                val img = InputImage.fromBitmap(bitmap, 0)
                barcodeScanner.process(img)
                    .addOnSuccessListener { list ->
                        val first = list.firstOrNull { !it.rawValue.isNullOrBlank() }
                        if (cont.isActive) {
                            cont.resume(first?.let { QrInfoParser.parse(it.rawValue, "QR_CODE") })
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }.getOrNull()
    }

    /**
     * Pure local ZXing QR decoder (also callable directly in JVM / Robolectric tests).
     */
    fun decodeQrWithZxing(bitmap: Bitmap): ParsedQrInfo? {
        val scaled = if (max(bitmap.width, bitmap.height) > 1200) {
            val factor = 1200f / max(bitmap.width, bitmap.height).toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * factor).roundToInt().coerceAtLeast(1),
                (bitmap.height * factor).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }

        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== bitmap) scaled.recycle()

        val source = RGBLuminanceSource(w, h, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        )
        return runCatching {
            val res = QRCodeReader().decode(binary, hints)
            QrInfoParser.parse(res.text, "QR_CODE")
        }.getOrNull()
    }

    /**
     * Local ML Kit OCR pre-pass (English / Latin scripts) for fast instant feedback.
     */
    suspend fun extractLocalLatinText(bitmap: Bitmap): String {
        return runCatching {
            suspendCancellableCoroutine { cont ->
                val image = InputImage.fromBitmap(bitmap, 0)
                latinTextRecognizer.process(image)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.text.trim())
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume("")
                    }
            }
        }.getOrDefault("")
    }

    /**
     * Renders pages from an uploaded PDF URI via Android's built-in PdfRenderer, checks for QR codes
     * across rendered pages locally, and runs fast local OCR sample on page 1.
     */
    suspend fun renderPdfAndScanQr(
        context: Context,
        pdfUri: Uri,
        maxPages: Int = 5,
    ): Result<PdfRenderResult> = runCatching {
        val tempPdf = File(context.cacheDir, "tmp_exam_import_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(pdfUri)?.use { input ->
            FileOutputStream(tempPdf).use { output -> input.copyTo(output) }
        } ?: error("Unable to open selected PDF file.")

        try {
            ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val total = renderer.pageCount
                    if (total <= 0) error("Selected PDF contains no readable pages.")

                    val pagesToRender = min(total, maxPages)
                    val renderedBitmaps = mutableListOf<Bitmap>()
                    var detectedQr: ParsedQrInfo? = null

                    for (idx in 0 until pagesToRender) {
                        renderer.openPage(idx).use { page ->
                            val targetW = 1190
                            val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                            val targetH = (targetW * ratio).roundToInt().coerceIn(400, 1800)
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            renderedBitmaps += bmp

                            if (detectedQr == null || !detectedQr!!.isValid) {
                                detectedQr = decodeQrFromBitmap(bmp)
                            }
                        }
                    }

                    val localOcr = renderedBitmaps.firstOrNull()?.let { extractLocalLatinText(it) }.orEmpty()
                    PdfRenderResult(
                        pages = renderedBitmaps,
                        totalPageCount = total,
                        detectedQr = detectedQr,
                        localOcrSample = localOcr
                    )
                }
            }
        } finally {
            runCatching { tempPdf.delete() }
        }
    }

    /**
     * Loads an image URI safely with Exif-safe downscaling (< 1600px) and decodes any embedded QR.
     */
    suspend fun loadImageAndScanQr(
        context: Context,
        imageUri: Uri,
    ): Result<Pair<Bitmap, ParsedQrInfo?>> = runCatching {
        val rawBytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: error("Unable to read selected image.")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxDim / sample > 1800) sample *= 2

        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: error("Selected file is not a valid image.")

        val qr = decodeQrFromBitmap(decoded)
        decoded to qr
    }

    /**
     * Real-time document boundary detector on camera luma plane (rotated upright into viewport coords [0..1]).
     * Samples the frame into a fast grid, computes edge gradient contrast and bright-sheet bounds,
     * and returns an estimated 4-corner quadrilateral of the document sheet.
     */
    fun detectDocumentBoundaryFromLuma(
        yBytes: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int,
        rotationDegrees: Int,
    ): DocumentBoundary {
        if (width <= 0 || height <= 0 || yBytes.isEmpty()) return DocumentBoundary.defaultGuide()

        val gw = 64
        val gh = 64
        val luma = IntArray(gw * gh)

        for (gy in 0 until gh) {
            for (gx in 0 until gw) {
                val u = (gx + 0.5f) / gw
                val v = (gy + 0.5f) / gh
                val (sx, sy) = mapNormalizedToSource(u, v, width, height, rotationDegrees)
                val idx = sy * rowStride + sx
                luma[gy * gw + gx] = if (idx in yBytes.indices) (yBytes[idx].toInt() and 0xFF) else 0
            }
        }
        return detectBoundaryOn64Grid(luma, gw, gh)
    }

    /**
     * Document boundary detection directly on a Bitmap (usable on captured frames & tests).
     */
    fun detectDocumentBoundary(bitmap: Bitmap): DocumentBoundary {
        if (bitmap.width < 16 || bitmap.height < 16) return DocumentBoundary.defaultGuide()
        val gw = 64
        val gh = 64
        val tiny = Bitmap.createScaledBitmap(bitmap, gw, gh, true)
        val pixels = IntArray(gw * gh)
        tiny.getPixels(pixels, 0, gw, 0, 0, gw, gh)
        if (tiny !== bitmap) tiny.recycle()

        val luma = IntArray(gw * gh) { i ->
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            ((r * 77 + g * 150 + b * 29) shr 8)
        }
        return detectBoundaryOn64Grid(luma, gw, gh)
    }

    private fun detectBoundaryOn64Grid(luma: IntArray, gw: Int, gh: Int): DocumentBoundary {
        var sum = 0L
        var minL = 255
        var maxL = 0
        for (v in luma) {
            sum += v
            if (v < minL) minL = v
            if (v > maxL) maxL = v
        }
        val contrastRange = maxL - minL
        if (contrastRange < 28) {
            // Flat / featureless wall or covered lens -> no document boundary present
            return DocumentBoundary.defaultGuide()
        }

        // Compute Sobel gradient magnitude grid
        val grad = IntArray(gw * gh)
        var maxGrad = 0
        for (y in 1 until gh - 1) {
            for (x in 1 until gw - 1) {
                val gx = -luma[(y - 1) * gw + (x - 1)] + luma[(y - 1) * gw + (x + 1)] -
                    2 * luma[y * gw + (x - 1)] + 2 * luma[y * gw + (x + 1)] -
                    luma[(y + 1) * gw + (x - 1)] + luma[(y + 1) * gw + (x + 1)]
                val gy = -luma[(y - 1) * gw + (x - 1)] - 2 * luma[(y - 1) * gw + x] - luma[(y - 1) * gw + (x + 1)] +
                    luma[(y + 1) * gw + (x - 1)] + 2 * luma[(y + 1) * gw + x] + luma[(y + 1) * gw + (x + 1)]
                val mag = abs(gx) + abs(gy)
                grad[y * gw + x] = mag
                if (mag > maxGrad) maxGrad = mag
            }
        }
        if (maxGrad < 80) return DocumentBoundary.defaultGuide()

        val mean = (sum / luma.size).toInt()
        val threshold = ((mean + maxL) / 2).coerceIn(95, 225)

        // Identify candidate foreground/document border edge points
        val edgeThresh = (maxGrad * 0.24f).toInt().coerceAtLeast(35)
        var minSum = Float.MAX_VALUE
        var maxSum = -Float.MAX_VALUE
        var minDiff = Float.MAX_VALUE
        var maxDiff = -Float.MAX_VALUE

        var tl = PointF(0.08f, 0.12f)
        var br = PointF(0.92f, 0.88f)
        var tr = PointF(0.92f, 0.12f)
        var bl = PointF(0.08f, 0.88f)
        var edgeHits = 0

        for (y in 3 until gh - 3) {
            for (x in 3 until gw - 3) {
                val isEdge = grad[y * gw + x] >= edgeThresh
                val isBrightNear = luma[y * gw + x] >= threshold - 25 ||
                    luma[(y + 1) * gw + x] >= threshold ||
                    luma[y * gw + (x + 1)] >= threshold ||
                    luma[(y - 1) * gw + x] >= threshold ||
                    luma[y * gw + (x - 1)] >= threshold
                if (isEdge && isBrightNear) {
                    edgeHits++
                    val fx = x.toFloat() / (gw - 1)
                    val fy = y.toFloat() / (gh - 1)
                    val s = fx + fy
                    val d = fx - fy
                    if (s < minSum) {
                        minSum = s; tl = PointF(fx, fy)
                    }
                    if (s > maxSum) {
                        maxSum = s; br = PointF(fx, fy)
                    }
                    if (d > maxDiff) {
                        maxDiff = d; tr = PointF(fx, fy)
                    }
                    if (d < minDiff) {
                        minDiff = d; bl = PointF(fx, fy)
                    }
                }
            }
        }

        val widthTop = hypot((tr.x - tl.x).toDouble(), (tr.y - tl.y).toDouble()).toFloat()
        val widthBot = hypot((br.x - bl.x).toDouble(), (br.y - bl.y).toDouble()).toFloat()
        val heightLeft = hypot((bl.x - tl.x).toDouble(), (bl.y - tl.y).toDouble()).toFloat()
        val heightRight = hypot((br.x - tr.x).toDouble(), (br.y - tr.y).toDouble()).toFloat()

        val validQuad = edgeHits >= 24 &&
            widthTop > 0.25f && widthBot > 0.25f &&
            heightLeft > 0.25f && heightRight > 0.25f

        if (!validQuad) {
            return DocumentBoundary.defaultGuide()
        }

        val areaApprox = 0.5f * (widthTop + widthBot) * 0.5f * (heightLeft + heightRight)
        val conf = (areaApprox * 1.4f).coerceIn(0.45f, 0.99f)
        return DocumentBoundary(
            detected = true,
            topLeft = tl,
            topRight = tr,
            bottomRight = br,
            bottomLeft = bl,
            confidence = conf
        )
    }

    private fun mapNormalizedToSource(
        u: Float,
        v: Float,
        srcW: Int,
        srcH: Int,
        rotationDegrees: Int,
    ): Pair<Int, Int> {
        val (nx, ny) = when (((rotationDegrees % 360) + 360) % 360) {
            90 -> v to (1f - u)
            180 -> (1f - u) to (1f - v)
            270 -> (1f - v) to u
            else -> u to v
        }
        val sx = (nx * (srcW - 1)).roundToInt().coerceIn(0, srcW - 1)
        val sy = (ny * (srcH - 1)).roundToInt().coerceIn(0, srcH - 1)
        return sx to sy
    }

    /**
     * Straightens, perspective-crops using [Matrix.setPolyToPoly], and optionally boosts contrast/brightness
     * + cleans shadows for crisp printed/handwritten readability.
     */
    fun processScannedDocumentPage(
        sourceBitmap: Bitmap,
        boundary: DocumentBoundary,
        enhanceContrast: Boolean = true,
    ): Bitmap {
        val w = sourceBitmap.width.toFloat()
        val h = sourceBitmap.height.toFloat()

        val warped = if (boundary.detected) {
            val tlX = (boundary.topLeft.x * w).coerceIn(0f, w)
            val tlY = (boundary.topLeft.y * h).coerceIn(0f, h)
            val trX = (boundary.topRight.x * w).coerceIn(0f, w)
            val trY = (boundary.topRight.y * h).coerceIn(0f, h)
            val brX = (boundary.bottomRight.x * w).coerceIn(0f, w)
            val brY = (boundary.bottomRight.y * h).coerceIn(0f, h)
            val blX = (boundary.bottomLeft.x * w).coerceIn(0f, w)
            val blY = (boundary.bottomLeft.y * h).coerceIn(0f, h)

            val outW = max(
                hypot((trX - tlX).toDouble(), (trY - tlY).toDouble()),
                hypot((brX - blX).toDouble(), (brY - blY).toDouble())
            ).roundToInt().coerceIn(320, 1600)
            val outH = max(
                hypot((blX - tlX).toDouble(), (blY - tlY).toDouble()),
                hypot((brX - trX).toDouble(), (brY - trY).toDouble())
            ).roundToInt().coerceIn(320, 2200)

            val srcPts = floatArrayOf(tlX, tlY, trX, trY, brX, brY, blX, blY)
            val dstPts = floatArrayOf(
                0f, 0f,
                outW.toFloat(), 0f,
                outW.toFloat(), outH.toFloat(),
                0f, outH.toFloat()
            )
            val matrix = Matrix()
            val mapped = matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)
            if (mapped) {
                val outBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(outBmp)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(sourceBitmap, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                outBmp
            } else {
                sourceBitmap.copy(Bitmap.Config.ARGB_8888, false)
            }
        } else {
            sourceBitmap.copy(Bitmap.Config.ARGB_8888, false)
        }

        if (!enhanceContrast) return warped

        val enhanced = Bitmap.createBitmap(warped.width, warped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(enhanced)
        val cm = ColorMatrix().apply {
            // Slight contrast & paper brightening curve
            val contrast = 1.28f
            val brightness = -18f
            set(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, brightness,
                    0f, contrast, 0f, 0f, brightness,
                    0f, 0f, contrast, 0f, brightness,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(warped, 0f, 0f, paint)
        warped.recycle()
        return enhanced
    }

    /**
     * Rotates a bitmap cleanly by 90 degrees clockwise (for user review adjustments).
     */
    fun rotateBitmap90(bitmap: Bitmap): Bitmap {
        val m = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }
}

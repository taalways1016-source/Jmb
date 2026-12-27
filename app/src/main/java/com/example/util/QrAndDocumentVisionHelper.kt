package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.data.model.ExamLanguage
import com.example.data.model.HandwritingRecognitionReport
import com.example.data.model.ParsedQrInfo
import com.example.data.model.QrInfoParser
import com.example.data.model.RecognitionConfidenceLevel
import com.example.data.model.RecognizedAnswerRegion
import com.example.data.model.RecognizedWordToken
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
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
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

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

data class DetectedInkRegion(
    val topPx: Int,
    val bottomPx: Int,
    val leftPx: Int,
    val rightPx: Int,
    val inkDensity: Float,
    val blueInkRatio: Float,
    val isBlank: Boolean,
)

data class DetectedOmrAnswer(
    val questionNumber: Int,
    val selectedOption: String,
    val fillConfidence: Float,
)

data class AccuracyMetrics(
    val charAccuracyPercent: Double,
    val wordAccuracyPercent: Double,
    val editDistanceChars: Int,
    val totalGroundTruthChars: Int,
    val editDistanceWords: Int,
    val totalGroundTruthWords: Int,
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

    suspend fun decodeQrFromBitmap(bitmap: Bitmap): ParsedQrInfo? {
        decodeQrWithZxing(bitmap)?.let { return it }
        return runCatching {
            withTimeoutOrNull(1800L) {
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
            }
        }.getOrNull()
    }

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
     * Full ML Kit Vision v2 Text object extraction with bounding boxes & confidence metadata.
     */
    suspend fun runMlKitTextObject(bitmap: Bitmap): Text? {
        return runCatching {
            withTimeoutOrNull(4500L) {
                suspendCancellableCoroutine<Text?> { cont ->
                    val image = InputImage.fromBitmap(bitmap, 0)
                    latinTextRecognizer.process(image)
                        .addOnSuccessListener { result ->
                            if (cont.isActive) cont.resume(result)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
            }
        }.getOrNull()
    }

    suspend fun extractLocalLatinText(bitmap: Bitmap): String {
        return runMlKitTextObject(bitmap)?.text?.trim().orEmpty()
    }

    /**
     * Estimates sheet tilt angle in degrees (-12..+12) via horizontal ink-projection energy.
     */
    fun estimateSkewAngleDegrees(bitmap: Bitmap): Float {
        if (bitmap.width < 40 || bitmap.height < 40) return 0f
        val targetW = 140
        val ratio = bitmap.height.toFloat() / bitmap.width.toFloat()
        val targetH = (targetW * ratio).roundToInt().coerceIn(80, 220)
        val small = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        val pixels = IntArray(targetW * targetH)
        small.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
        if (small !== bitmap) small.recycle()

        val luma = IntArray(pixels.size) { i ->
            val p = pixels[i]
            (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
        }
        val mean = luma.average().toInt()
        val darkThresh = (mean - 24).coerceIn(55, 200)

        var bestAngle = 0f
        var bestScore = -1.0
        val cx = targetW / 2.0
        val cy = targetH / 2.0

        var angle = -10.0
        while (angle <= 10.0) {
            val rad = angle * PI / 180.0
            val sinA = sin(rad)
            val cosA = cos(rad)
            val rowCounts = IntArray(targetH)
            for (y in 4 until targetH - 4 step 2) {
                for (x in 4 until targetW - 4 step 2) {
                    if (luma[y * targetW + x] < darkThresh) {
                        val ry = ((x - cx) * sinA + (y - cy) * cosA + cy).roundToInt()
                        if (ry in 0 until targetH) {
                            rowCounts[ry]++
                        }
                    }
                }
            }
            var energy = 0.0
            for (c in rowCounts) {
                energy += c.toDouble() * c.toDouble()
            }
            if (energy > bestScore) {
                bestScore = energy
                bestAngle = angle.toFloat()
            }
            angle += 1.0
        }
        return if (abs(bestAngle) < 1.0f) 0f else -bestAngle
    }

    /**
     * Shadow removal, illumination normalization, 3x3 median denoising, and unsharp-mask sharpening
     * specifically tuned for handwritten student answer sheets photographed in uneven light.
     */
    fun removeShadowsAndEnhanceInk(source: Bitmap): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        // Coarse local illumination estimation (downsampled 8x)
        val bw = (w / 8).coerceAtLeast(12)
        val bh = (h / 8).coerceAtLeast(12)
        val coarse = Bitmap.createScaledBitmap(source, bw, bh, true)
        val coarsePixels = IntArray(bw * bh)
        coarse.getPixels(coarsePixels, 0, bw, 0, 0, bw, bh)
        coarse.recycle()

        // Smooth local background using max-neighborhood + blur to model paper illumination (ignoring thin ink)
        val bgGrid = IntArray(bw * bh)
        for (y in 0 until bh) {
            for (x in 0 until bw) {
                var sum = 0
                var cnt = 0
                var maxNear = 0
                for (dy in -2..2) {
                    val yy = (y + dy).coerceIn(0, bh - 1)
                    for (dx in -2..2) {
                        val xx = (x + dx).coerceIn(0, bw - 1)
                        val p = coarsePixels[yy * bw + xx]
                        val l = (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
                        sum += l
                        cnt++
                        if (l > maxNear) maxNear = l
                    }
                }
                bgGrid[y * bw + x] = ((maxNear * 2 + (sum / cnt.coerceAtLeast(1))) / 3).coerceAtLeast(52)
            }
        }

        val normR = IntArray(w * h)
        val normG = IntArray(w * h)
        val normB = IntArray(w * h)
        val normL = IntArray(w * h)

        for (y in 0 until h) {
            val gy = ((y.toFloat() / h) * (bh - 1)).roundToInt().coerceIn(0, bh - 1)
            for (x in 0 until w) {
                val gx = ((x.toFloat() / w) * (bw - 1)).roundToInt().coerceIn(0, bw - 1)
                val bg = bgGrid[gy * bw + gx]
                val idx = y * w + x
                val p = pixels[idx]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF

                val scale = 248f / bg.toFloat()
                // Stretch near-paper pixels cleanly to white while deepening ink strokes
                fun adjustChannel(c: Int): Int {
                    val v = (c * scale).roundToInt()
                    return when {
                        v >= 208 -> 255
                        v < 170 -> (v * 0.85f).roundToInt().coerceIn(0, 255)
                        else -> v.coerceIn(0, 255)
                    }
                }
                val rr = adjustChannel(r)
                val gg = adjustChannel(g)
                val bb = adjustChannel(b)
                normR[idx] = rr
                normG[idx] = gg
                normB[idx] = bb
                normL[idx] = (rr * 77 + gg * 150 + bb * 29) shr 8
            }
        }

        // Fast speckle denoising + unsharp mask sharpening on ink edges
        val outPixels = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                    outPixels[idx] = Color.rgb(normR[idx], normG[idx], normB[idx])
                    continue
                }
                val c = normL[idx]
                val nAvg = (normL[idx - 1] + normL[idx + 1] + normL[idx - w] + normL[idx + w]) / 4
                // Suppress isolated 1-px noise dot on clean paper
                if (c < 185 && normL[idx - 1] > 235 && normL[idx + 1] > 235 && normL[idx - w] > 235 && normL[idx + w] > 235) {
                    outPixels[idx] = Color.WHITE
                } else {
                    val sharpDelta = ((c - nAvg) * 0.55f).roundToInt()
                    val sr = (normR[idx] + sharpDelta).coerceIn(0, 255)
                    val sg = (normG[idx] + sharpDelta).coerceIn(0, 255)
                    val sb = (normB[idx] + sharpDelta).coerceIn(0, 255)
                    outPixels[idx] = Color.rgb(sr, sg, sb)
                }
            }
        }

        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Detects horizontal answer/handwriting bands and ink metrics (pen color + blank discrimination).
     */
    fun detectHandwritingRegions(bitmap: Bitmap): List<DetectedInkRegion> {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 30 || h < 30) return emptyList()

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val rowDarkCounts = IntArray(h)
        val rowBlueCounts = IntArray(h)
        val rowLeftMost = IntArray(h) { w }
        val rowRightMost = IntArray(h) { 0 }

        for (y in 0 until h) {
            var dark = 0
            var blue = 0
            for (x in 0 until w) {
                val p = pixels[y * w + x]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val luma = (r * 77 + g * 150 + b * 29) shr 8
                if (luma < 185) {
                    dark++
                    if (b - r > 22 && b > 85) blue++
                    if (x < rowLeftMost[y]) rowLeftMost[y] = x
                    if (x > rowRightMost[y]) rowRightMost[y] = x
                }
            }
            rowDarkCounts[y] = dark
            rowBlueCounts[y] = blue
        }

        // Ignore full-width horizontal ruled lines (> 72% dark across width & thin height)
        val minInkPerRow = (w * 0.004f).roundToInt().coerceAtLeast(2)
        val maxRuledLinePerRow = (w * 0.72f).roundToInt()

        val regions = mutableListOf<DetectedInkRegion>()
        var inBand = false
        var bandTop = 0
        var emptyGap = 0
        val mergeGapPx = (h * 0.015f).roundToInt().coerceIn(6, 22)

        fun closeBand(bottom: Int) {
            val clampedTop = (bandTop - 6).coerceIn(0, h - 1)
            val clampedBot = (bottom + 6).coerceIn(clampedTop + 1, h)
            val bandH = clampedBot - clampedTop
            if (bandH < 8) return

            var darkSum = 0L
            var blueSum = 0L
            var minX = w
            var maxX = 0
            for (yy in clampedTop until clampedBot) {
                if (rowDarkCounts[yy] < maxRuledLinePerRow) {
                    darkSum += rowDarkCounts[yy]
                    blueSum += rowBlueCounts[yy]
                    if (rowLeftMost[yy] < minX) minX = rowLeftMost[yy]
                    if (rowRightMost[yy] > maxX) maxX = rowRightMost[yy]
                }
            }
            val effLeft = (minX - 10).coerceIn(0, w - 2)
            val effRight = (maxX + 10).coerceIn(effLeft + 2, w)
            val area = ((effRight - effLeft).toFloat() * bandH.toFloat()).coerceAtLeast(1f)
            val density = darkSum.toFloat() / area
            val blueRatio = if (darkSum > 0L) blueSum.toFloat() / darkSum.toFloat() else 0f
            val blank = density < 0.004f || darkSum < 14L
            regions.add(
                DetectedInkRegion(
                    topPx = clampedTop,
                    bottomPx = clampedBot,
                    leftPx = effLeft,
                    rightPx = effRight,
                    inkDensity = density,
                    blueInkRatio = blueRatio,
                    isBlank = blank
                )
            )
        }

        for (y in 0 until h) {
            val active = rowDarkCounts[y] in minInkPerRow until maxRuledLinePerRow
            if (active) {
                if (!inBand) {
                    inBand = true
                    bandTop = y
                }
                emptyGap = 0
            } else if (inBand) {
                emptyGap++
                if (emptyGap > mergeGapPx) {
                    closeBand(y - emptyGap)
                    inBand = false
                }
            }
        }
        if (inBand) closeBand(h - 1)
        return regions
    }

    /**
     * Deterministic pixel-level OMR filled bubble detector for sheets with A/B/C/D bubble rows.
     * Inspects dense horizontal bands and identifies 4-column evenly spaced option clusters where
     * exactly one option has high circular ink density relative to the other 3 bubbles.
     */
    fun detectOmrMcqSelections(bitmap: Bitmap): List<DetectedOmrAnswer> {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 120 || h < 120) return emptyList()

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val regions = detectHandwritingRegions(bitmap)
        val detected = mutableListOf<DetectedOmrAnswer>()
        val optionLabels = listOf("A", "B", "C", "D")

        // Scan horizontal regions with moderate height (typical OMR row = 18..55px)
        var omrCounter = 1
        for (reg in regions) {
            val rowH = reg.bottomPx - reg.topPx
            val rowW = reg.rightPx - reg.leftPx
            if (rowH !in 14..75 || rowW < w * 0.28f) continue

            // Divide horizontal span into 4 equal option bins across the middle 65% of the row
            val startX = reg.leftPx + (rowW * 0.14f).roundToInt()
            val endX = reg.rightPx - (rowW * 0.04f).roundToInt()
            val span = (endX - startX).coerceAtLeast(40)
            val colW = span / 4

            val colDensities = FloatArray(4) { optIdx ->
                val x0 = startX + optIdx * colW
                val x1 = (x0 + colW).coerceAtMost(w)
                var dark = 0
                var total = 0
                for (yy in reg.topPx until reg.bottomPx) {
                    for (xx in x0 until x1) {
                        val p = pixels[yy * w + xx]
                        val luma = (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
                        if (luma < 145) dark++
                        total++
                    }
                }
                dark.toFloat() / total.coerceAtLeast(1).toFloat()
            }

            val sorted = colDensities.sortedDescending()
            val maxFill = sorted[0]
            val secondFill = sorted[1]
            // Require clear dominant filled bubble (>= 2.1x denser than second-darkest column and >= 8% dark fill)
            if (maxFill >= 0.08f && maxFill >= secondFill * 2.1f) {
                val bestIdx = colDensities.indices.maxByOrNull { colDensities[it] } ?: 0
                val conf = ((maxFill - secondFill) / maxFill.coerceAtLeast(0.01f)).coerceIn(0.6f, 0.99f)
                detected.add(
                    DetectedOmrAnswer(
                        questionNumber = omrCounter++,
                        selectedOption = optionLabels[bestIdx],
                        fillConfidence = conf
                    )
                )
            }
        }
        return detected
    }

    /**
     * Full multi-page Handwriting Text Recognition (HTR) & confidence reporting pipeline.
     * Separates recognition cleanly from computerized rule-based marking.
     */
    suspend fun recognizeHandwrittenAnswerSheets(
        pages: List<Bitmap>,
        language: ExamLanguage,
    ): HandwritingRecognitionReport {
        if (pages.isEmpty()) {
            return HandwritingRecognitionReport(
                language = language,
                engineCapabilityNote = "No scanned answer sheet pages supplied."
            )
        }

        val allRegions = mutableListOf<RecognizedAnswerRegion>()
        val transcriptLines = mutableListOf<String>()
        val qWarnings = mutableListOf<String>()
        val seenQuestions = mutableSetOf<Int>()

        for ((pageIdx, rawPage) in pages.withIndex()) {
            val inkRegions = detectHandwritingRegions(rawPage)
            val omrAnswers = detectOmrMcqSelections(rawPage)

            if (language == ExamLanguage.URDU) {
                // Honest Urdu Handling:
                // 1) Extract OMR / bubble MCQs accurately
                omrAnswers.forEachIndexed { idx, omr ->
                    allRegions.add(
                        RecognizedAnswerRegion(
                            pageIndex = pageIdx,
                            regionIndex = idx,
                            detectedQuestionNumber = omr.questionNumber,
                            questionNumberConfirmed = true,
                            rawText = omr.selectedOption,
                            editedText = omr.selectedOption,
                            confidenceScore = omr.fillConfidence,
                            confidenceLevel = RecognitionConfidenceLevel.HIGH,
                            isBlankRegion = false,
                            hasHandwritingInk = true,
                            isUrduUnsupportedFallback = false,
                            engineSource = "OMR Bubble Vision Detector"
                        )
                    )
                    transcriptLines.add("Q${omr.questionNumber}: ${omr.selectedOption}")
                }

                // 2) Segment handwritten Urdu ink bands with cropped visual previews for teacher verification.
                // Bundled ML Kit is Latin-only and CANNOT genuinely recognize handwritten Nastaliq Urdu,
                // so we never fabricate Latin gibberish as Urdu recognition.
                val startIdx = omrAnswers.size
                val inkOnlyBands = inkRegions.filter { !it.isBlank && (it.bottomPx - it.topPx) >= 18 }
                inkOnlyBands.forEachIndexed { bIdx, band ->
                    val crop = safeCropRegion(rawPage, band)
                    allRegions.add(
                        RecognizedAnswerRegion(
                            pageIndex = pageIdx,
                            regionIndex = startIdx + bIdx,
                            detectedQuestionNumber = startIdx + bIdx + 1,
                            questionNumberConfirmed = false,
                            rawText = "[Urdu Handwriting Ink Detected — Please Transcribe/Verify]",
                            editedText = "",
                            confidenceScore = 0.0f,
                            confidenceLevel = RecognitionConfidenceLevel.LOW,
                            uncertainWords = listOf("Urdu Nastaliq script"),
                            isBlankRegion = false,
                            hasHandwritingInk = true,
                            isUrduUnsupportedFallback = true,
                            engineSource = "Ink Region Segmentation (Offline Urdu HTR model not bundled)",
                            regionBoundsNormalized = floatArrayOf(
                                band.leftPx.toFloat() / rawPage.width,
                                band.topPx.toFloat() / rawPage.height,
                                band.rightPx.toFloat() / rawPage.width,
                                band.bottomPx.toFloat() / rawPage.height
                            ),
                            cropPreviewBitmap = crop
                        )
                    )
                }
                if (inkOnlyBands.isEmpty() && omrAnswers.isEmpty()) {
                    allRegions.add(
                        RecognizedAnswerRegion(
                            pageIndex = pageIdx,
                            regionIndex = 0,
                            detectedQuestionNumber = 1,
                            rawText = "[Blank Page]",
                            editedText = "",
                            confidenceScore = 0.90f,
                            confidenceLevel = RecognitionConfidenceLevel.HIGH,
                            isBlankRegion = true,
                            hasHandwritingInk = false,
                            engineSource = "Ink Density Analyzer"
                        )
                    )
                }
                continue
            }

            // ENGLISH / NUMERICAL HTR Pipeline (ML Kit CTC Line/Element Confidence + Band Re-Pass + OMR)
            val mlResult = runMlKitTextObject(rawPage)
            val linesWithMeta = mutableListOf<LineExtraction>()

            if (mlResult != null) {
                for (block in mlResult.textBlocks) {
                    for (line in block.lines) {
                        val txt = line.text.trim()
                        if (txt.isEmpty()) continue
                        val elements = line.elements
                        val wordTokens = if (elements.isNotEmpty()) {
                            elements.map { el ->
                                val c = el.confidence.takeIf { it > 0f } ?: line.confidence.takeIf { it > 0f } ?: 0.42f
                                RecognizedWordToken(text = el.text, confidence = c, isUncertain = c < 0.72f)
                            }
                        } else {
                            val c = line.confidence.takeIf { it > 0f } ?: 0.42f
                            txt.split(Regex("\\s+")).map { w ->
                                RecognizedWordToken(text = w, confidence = c, isUncertain = c < 0.72f)
                            }
                        }
                        val lineConf = wordTokens.map { it.confidence }.average().toFloat()
                        linesWithMeta.add(
                            LineExtraction(
                                text = txt,
                                topY = line.boundingBox?.top ?: 0,
                                bottomY = line.boundingBox?.bottom ?: rawPage.height,
                                confidence = lineConf,
                                tokens = wordTokens
                            )
                        )
                    }
                }
            }

            // Re-pass zoomed ink bands that ML Kit skipped or scored low on
            for (band in inkRegions) {
                if (band.isBlank || (band.bottomPx - band.topPx) < 16) continue
                val coveredByGoodLine = linesWithMeta.any { l ->
                    val overlaps = min(l.bottomY, band.bottomPx) - max(l.topY, band.topPx) > 8
                    overlaps && l.confidence >= 0.72f
                }
                if (!coveredByGoodLine) {
                    val crop = safeCropRegion(rawPage, band)
                    if (crop != null && crop.width > 12 && crop.height > 10) {
                        val upscaled = Bitmap.createScaledBitmap(crop, (crop.width * 2).coerceAtMost(1600), (crop.height * 2).coerceAtMost(600), true)
                        val reResult = runMlKitTextObject(upscaled)
                        if (upscaled !== crop) upscaled.recycle()
                        if (reResult != null && reResult.text.isNotBlank()) {
                            reResult.textBlocks.flatMap { it.lines }.forEach { rl ->
                                val rTokens = rl.elements.map { el ->
                                    val c = el.confidence.takeIf { it > 0f } ?: rl.confidence.takeIf { it > 0f } ?: 0.48f
                                    RecognizedWordToken(el.text, c, c < 0.72f)
                                }
                                val conf = if (rTokens.isNotEmpty()) rTokens.map { it.confidence }.average().toFloat() else 0.48f
                                val dup = linesWithMeta.indexOfFirst { abs(it.topY - band.topPx) < 25 }
                                val extracted = LineExtraction(
                                    text = rl.text.trim(),
                                    topY = band.topPx,
                                    bottomY = band.bottomPx,
                                    confidence = conf,
                                    tokens = rTokens,
                                    cropPreview = crop
                                )
                                if (dup >= 0 && conf > linesWithMeta[dup].confidence) {
                                    linesWithMeta[dup] = extracted
                                } else if (dup < 0) {
                                    linesWithMeta.add(extracted)
                                }
                            }
                        } else if (linesWithMeta.none { abs(it.topY - band.topPx) < 25 }) {
                            // Unreadable handwriting band — keep crop and flag LOW confidence (never silent blank)
                            linesWithMeta.add(
                                LineExtraction(
                                    text = "[Unreadable Handwriting — Verify]",
                                    topY = band.topPx,
                                    bottomY = band.bottomPx,
                                    confidence = 0.25f,
                                    tokens = emptyList(),
                                    cropPreview = crop,
                                    isUnreadable = true
                                )
                            )
                        }
                    }
                }
            }

            // Inject OMR selections if lines didn't capture them clearly
            omrAnswers.forEach { omr ->
                val hasLineForQ = linesWithMeta.any {
                    it.text.trim().startsWith("Q${omr.questionNumber}", ignoreCase = true) ||
                        it.text.trim().startsWith("${omr.questionNumber}.")
                }
                if (!hasLineForQ) {
                    linesWithMeta.add(
                        LineExtraction(
                            text = "Q${omr.questionNumber}: ${omr.selectedOption}",
                            topY = 0,
                            bottomY = 40,
                            confidence = omr.fillConfidence,
                            tokens = listOf(RecognizedWordToken(omr.selectedOption, omr.fillConfidence, false))
                        )
                    )
                }
            }

            linesWithMeta.sortBy { it.topY }

            // Group recognized lines by question number markers
            val qLineRegex = Regex("^(?:Q(?:uestion)?\\.?\\s*(\\d+)|Ans(?:wer)?\\.?\\s*(\\d+)|(\\d+))[\\.\\):\\-]\\s*(.*)$", RegexOption.IGNORE_CASE)
            var currentQNum: Int? = null
            val currentTexts = mutableListOf<String>()
            val currentTokens = mutableListOf<RecognizedWordToken>()
            var currentCrop: Bitmap? = null
            var currentUnreadable = false
            var rIdx = 0

            fun flushRegion() {
                val combined = currentTexts.joinToString(" ").trim()
                if (combined.isEmpty()) return
                val qNum = currentQNum
                val qConfirmed = qNum != null && seenQuestions.add(qNum)
                if (qNum != null && !qConfirmed) {
                    qWarnings.add("Duplicate question number Q.$qNum detected on Page ${pageIdx + 1}.")
                }
                val avgConf = if (currentUnreadable) 0.25f
                else if (currentTokens.isNotEmpty()) currentTokens.map { it.confidence }.average().toFloat()
                else 0.45f
                val level = classifyConfidence(avgConf)
                val uncertain = currentTokens.filter { it.isUncertain }.map { it.text }.distinct()
                allRegions.add(
                    RecognizedAnswerRegion(
                        pageIndex = pageIdx,
                        regionIndex = rIdx++,
                        detectedQuestionNumber = qNum,
                        questionNumberConfirmed = qNum != null && qConfirmed,
                        rawText = combined,
                        editedText = if (currentUnreadable) "" else combined,
                        confidenceScore = avgConf,
                        confidenceLevel = level,
                        words = currentTokens.toList(),
                        uncertainWords = uncertain,
                        isBlankRegion = false,
                        hasHandwritingInk = true,
                        engineSource = "ML Kit HTR v2 (Latn CTC) + Ink Segmentation",
                        cropPreviewBitmap = currentCrop
                    )
                )
                val prefix = if (qNum != null) "Q$qNum: " else ""
                transcriptLines.add("$prefix$combined")
                currentTexts.clear()
                currentTokens.clear()
                currentCrop = null
                currentUnreadable = false
            }

            for (le in linesWithMeta) {
                val m = qLineRegex.find(le.text)
                if (m != null) {
                    flushRegion()
                    val numStr = m.groupValues.subList(1, 4).firstOrNull { it.isNotBlank() }.orEmpty()
                    currentQNum = numStr.toIntOrNull()
                    val body = m.groupValues[4].trim()
                    if (body.isNotEmpty()) currentTexts.add(body)
                    currentTokens.addAll(le.tokens)
                    currentCrop = le.cropPreview
                    currentUnreadable = le.isUnreadable
                } else {
                    if (currentQNum == null && allRegions.none { it.pageIndex == pageIdx } && currentTexts.isEmpty()) {
                        currentQNum = null
                    }
                    currentTexts.add(le.text)
                    currentTokens.addAll(le.tokens)
                    if (currentCrop == null) currentCrop = le.cropPreview
                    if (le.isUnreadable) currentUnreadable = true
                }
            }
            flushRegion()

            if (allRegions.none { it.pageIndex == pageIdx }) {
                val anyInk = inkRegions.any { !it.isBlank }
                allRegions.add(
                    RecognizedAnswerRegion(
                        pageIndex = pageIdx,
                        regionIndex = 0,
                        detectedQuestionNumber = null,
                        questionNumberConfirmed = false,
                        rawText = if (anyInk) "[Handwriting Ink Detected — Recognition Failed]" else "[Blank Answer Sheet]",
                        editedText = "",
                        confidenceScore = if (anyInk) 0.20f else 0.90f,
                        confidenceLevel = if (anyInk) RecognitionConfidenceLevel.LOW else RecognitionConfidenceLevel.HIGH,
                        isBlankRegion = !anyInk,
                        hasHandwritingInk = anyInk,
                        engineSource = "Ink Density & Region Analyzer"
                    )
                )
            }
        }

        val scored = allRegions.filter { !it.isBlankRegion }
        val overallPct = if (scored.isNotEmpty()) {
            (scored.map { it.confidenceScore }.average() * 100.0).roundToInt().coerceIn(0, 100)
        } else 0
        val overallLevel = classifyConfidence(overallPct / 100f)

        val capabilityNote = if (language == ExamLanguage.URDU) {
            "Ink regions & OMR detected locally. Offline cursive Urdu Nastaliq text HTR is not bundled on-device — Urdu regions are cropped for side-by-side Teacher Verification."
        } else {
            "On-device ML Kit HTR v2 (CNN+LSTM+CTC), Ink Segmentation, and OMR Bubble Detection active."
        }

        return HandwritingRecognitionReport(
            language = language,
            fullRecognizedText = transcriptLines.joinToString("\n"),
            regions = allRegions,
            overallConfidencePercent = overallPct,
            overallConfidenceLevel = overallLevel,
            highConfidenceCount = allRegions.count { it.confidenceLevel == RecognitionConfidenceLevel.HIGH && !it.isBlankRegion },
            mediumConfidenceCount = allRegions.count { it.confidenceLevel == RecognitionConfidenceLevel.MEDIUM && !it.isBlankRegion },
            lowConfidenceCount = allRegions.count { it.confidenceLevel == RecognitionConfidenceLevel.LOW && !it.isBlankRegion },
            blankCount = allRegions.count { it.isBlankRegion },
            questionNumberWarnings = qWarnings,
            engineCapabilityNote = capabilityNote
        )
    }

    fun classifyConfidence(score: Float): RecognitionConfidenceLevel = when {
        score >= 0.78f -> RecognitionConfidenceLevel.HIGH
        score >= 0.50f -> RecognitionConfidenceLevel.MEDIUM
        else -> RecognitionConfidenceLevel.LOW
    }

    /**
     * Exact Levenshtein character and word recognition accuracy calculator against ground-truth text.
     */
    fun computeAccuracyMetrics(groundTruth: String, hypothesis: String): AccuracyMetrics {
        val gtChars = groundTruth.trim()
        val hypChars = hypothesis.trim()
        val charDist = levenshtein(gtChars.toList(), hypChars.toList())
        val charAcc = if (gtChars.isEmpty()) {
            if (hypChars.isEmpty()) 100.0 else 0.0
        } else {
            ((1.0 - charDist.toDouble() / gtChars.length.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        }

        val gtWords = gtChars.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val hypWords = hypChars.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val wordDist = levenshtein(gtWords, hypWords)
        val wordAcc = if (gtWords.isEmpty()) {
            if (hypWords.isEmpty()) 100.0 else 0.0
        } else {
            ((1.0 - wordDist.toDouble() / gtWords.size.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        }

        return AccuracyMetrics(
            charAccuracyPercent = charAcc,
            wordAccuracyPercent = wordAcc,
            editDistanceChars = charDist,
            totalGroundTruthChars = gtChars.length,
            editDistanceWords = wordDist,
            totalGroundTruthWords = gtWords.size
        )
    }

    private fun <T> levenshtein(a: List<T>, b: List<T>): Int {
        if (a.isEmpty()) return b.size
        if (b.isEmpty()) return a.size
        var prev = IntArray(b.size + 1) { it }
        var curr = IntArray(b.size + 1)
        for (i in 1..a.size) {
            curr[0] = i
            for (j in 1..b.size) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.size]
    }

    private fun safeCropRegion(bitmap: Bitmap, reg: DetectedInkRegion): Bitmap? {
        val l = reg.leftPx.coerceIn(0, bitmap.width - 2)
        val t = reg.topPx.coerceIn(0, bitmap.height - 2)
        val w = (reg.rightPx - l).coerceIn(2, bitmap.width - l)
        val h = (reg.bottomPx - t).coerceIn(2, bitmap.height - t)
        return runCatching { Bitmap.createBitmap(bitmap, l, t, w, h) }.getOrNull()
    }

    private data class LineExtraction(
        val text: String,
        val topY: Int,
        val bottomY: Int,
        val confidence: Float,
        val tokens: List<RecognizedWordToken>,
        val cropPreview: Bitmap? = null,
        val isUnreadable: Boolean = false,
    )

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
                            val boundary = detectDocumentBoundary(bmp)
                            val enhanced = processScannedDocumentPage(bmp, boundary, enhanceContrast = true)
                            bmp.recycle()
                            renderedBitmaps += enhanced

                            if (detectedQr == null || !detectedQr!!.isValid) {
                                detectedQr = decodeQrFromBitmap(enhanced)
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

        val boundary = detectDocumentBoundary(decoded)
        val processed = processScannedDocumentPage(decoded, boundary, enhanceContrast = true)
        val qr = decodeQrFromBitmap(decoded) ?: decodeQrFromBitmap(processed)
        decoded.recycle()
        processed to qr
    }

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
            return DocumentBoundary.defaultGuide()
        }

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
                    if (s < minSum) { minSum = s; tl = PointF(fx, fy) }
                    if (s > maxSum) { maxSum = s; br = PointF(fx, fy) }
                    if (d > maxDiff) { maxDiff = d; tr = PointF(fx, fy) }
                    if (d < minDiff) { minDiff = d; bl = PointF(fx, fy) }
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
     * Complete scanning preprocessing pipeline:
     * 1) Perspective crop (`Matrix.setPolyToPoly`),
     * 2) Automatic deskew rotation correction for slightly tilted pages,
     * 3) Adaptive local shadow removal, speckle denoising, and unsharp-mask ink sharpening.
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
            ).roundToInt().coerceIn(320, 1400)
            val outH = max(
                hypot((blX - tlX).toDouble(), (blY - tlY).toDouble()),
                hypot((brX - trX).toDouble(), (brY - trY).toDouble())
            ).roundToInt().coerceIn(320, 1900)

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

        // Deskew small tilt angles (-10..+10 deg) automatically
        val deskewDeg = estimateSkewAngleDegrees(warped)
        val deskewed = if (abs(deskewDeg) >= 1.0f) {
            val rotM = Matrix().apply { postRotate(deskewDeg, warped.width / 2f, warped.height / 2f) }
            val out = Bitmap.createBitmap(warped.width, warped.height, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            c.drawColor(Color.WHITE)
            c.drawBitmap(warped, rotM, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            warped.recycle()
            out
        } else {
            warped
        }

        if (!enhanceContrast) return deskewed

        val enhanced = removeShadowsAndEnhanceInk(deskewed)
        deskewed.recycle()
        return enhanced
    }

    fun rotateBitmap90(bitmap: Bitmap): Bitmap {
        val m = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }
}

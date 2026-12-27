package com.example.util

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.StudentIdCard
import com.example.data.model.StudentIdCardConstants
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

/**
 * Generates real ZXing QR codes and exact CR80 (85.6 mm x 54 mm) Digital Student ID Card
 * bitmaps, PDFs, PNGs, bulk ZIPs, and native print jobs for Jamiah Muhammadia Badaria.
 */
object StudentIdCardPdfAndQrHelper {

    /** 300 DPI exact CR80 landscape canvas: 85.6mm = 1011px, 54.0mm = 638px. */
    const val CARD_BITMAP_WIDTH = 1011
    const val CARD_BITMAP_HEIGHT = 638

    private const val COLOR_NAVY_DEEP = 0xFF0A244D.toInt()
    private const val COLOR_NAVY_MID = 0xFF0F3B7A.toInt()
    private const val COLOR_CYAN_PRIMARY = 0xFF0097B2.toInt()
    private const val COLOR_CYAN_LIGHT = 0xFFE0F7FA.toInt()
    private const val COLOR_GOLD = 0xFFC5962B.toInt()
    private const val COLOR_GOLD_LIGHT = 0xFFF9EBC8.toInt()
    private const val COLOR_GREEN_VERIFIED = 0xFF0E7A4B.toInt()
    private const val COLOR_RED_REVOKED = 0xFFB3261E.toInt()
    private const val COLOR_AMBER_INACTIVE = 0xFFB26A00.toInt()
    private const val COLOR_SLATE = 0xFF475569.toInt()
    private const val COLOR_BORDER = 0xFFCBD5E1.toInt()
    private const val COLOR_SURFACE = 0xFFF8FAFC.toInt()

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val safeContent = content.trim().ifBlank { StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix = QRCodeWriter().encode(safeContent, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    /** Draws [src] inside [dst] preserving exact aspect ratio (never stretching or cropping). */
    private fun Canvas.drawBitmapFit(src: Bitmap, dst: RectF, paint: Paint? = null) {
        if (src.width <= 0 || src.height <= 0 || dst.width() <= 0f || dst.height() <= 0f) return
        val scale = minOf(dst.width() / src.width.toFloat(), dst.height() / src.height.toFloat())
        val drawW = src.width * scale
        val drawH = src.height * scale
        val left = dst.left + (dst.width() - drawW) / 2f
        val top = dst.top + (dst.height() - drawH) / 2f
        drawBitmap(src, null, RectF(left, top, left + drawW, top + drawH), paint)
    }

    private fun statusColor(status: String): Int = when (status.uppercase()) {
        StudentIdCardConstants.STATUS_ACTIVE -> COLOR_GREEN_VERIFIED
        StudentIdCardConstants.STATUS_REVOKED -> COLOR_RED_REVOKED
        else -> COLOR_AMBER_INACTIVE
    }

    private fun statusLabel(status: String): String = when (status.uppercase()) {
        StudentIdCardConstants.STATUS_ACTIVE -> "VERIFIED"
        StudentIdCardConstants.STATUS_REVOKED -> "REVOKED"
        else -> "INACTIVE"
    }

    fun renderCardFrontBitmap(context: Context, card: StudentIdCard): Bitmap {
        val w = CARD_BITMAP_WIDTH
        val h = CARD_BITMAP_HEIGHT
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Pure crisp white background with subtle cyan wash
        paint.color = Color.WHITE
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        // Subtle Islamic geometric watermark pattern on right half
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = 0x120097B2
        val cx = w * 0.78f
        val cy = h * 0.56f
        for (r in listOf(120f, 165f, 210f)) {
            canvas.drawCircle(cx, cy, r, paint)
        }
        val starPath = Path()
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45).toDouble())
            val x = (cx + kotlin.math.cos(angle) * 140f).toFloat()
            val y = (cy + kotlin.math.sin(angle) * 140f).toFloat()
            if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
        }
        starPath.close()
        canvas.drawPath(starPath, paint)
        paint.style = Paint.Style.FILL

        // Header banner with deep navy to cyan gradient
        val headerH = 148f
        paint.shader = LinearGradient(
            0f, 0f, w.toFloat(), headerH,
            intArrayOf(COLOR_NAVY_DEEP, COLOR_NAVY_MID, COLOR_CYAN_PRIMARY),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), headerH, paint)
        paint.shader = null

        // Gold accent stripe under header
        paint.color = COLOR_GOLD
        canvas.drawRect(0f, headerH, w.toFloat(), headerH + 8f, paint)

        // Official untouched logo in clean rounded white badge
        val logoBadge = RectF(28f, 18f, 138f, 128f)
        paint.color = Color.WHITE
        canvas.drawRoundRect(logoBadge, 18f, 18f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = COLOR_GOLD
        canvas.drawRoundRect(logoBadge, 18f, 18f, paint)
        paint.style = Paint.Style.FILL
        ImageUtils.loadOfficialLogoBitmap(context)
            ?.let { logoBmp ->
                canvas.drawBitmapFit(logoBmp, RectF(34f, 24f, 132f, 122f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            }

        // Institution title text
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.textSize = 36f
        canvas.drawText("JAMIAH MUHAMMADIA BADARIA", 160f, 66f, paint)

        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_GOLD_LIGHT
        paint.textSize = 22f
        canvas.drawText("OFFICIAL DIGITAL STUDENT IDENTITY CARD", 160f, 102f, paint)

        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        paint.color = 0xFFE2E8F0.toInt()
        paint.textSize = 18f
        canvas.drawText("Ilm  •  Amal  •  Islah  |  Session ${card.academicSession}", 160f, 130f, paint)

        // Student photo box (preserves aspect ratio with Fit, never crops/distorts)
        val photoFrame = RectF(34f, 184f, 260f, 444f)
        paint.color = COLOR_SURFACE
        canvas.drawRoundRect(photoFrame, 16f, 16f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = COLOR_NAVY_MID
        canvas.drawRoundRect(photoFrame, 16f, 16f, paint)
        paint.style = Paint.Style.FILL

        val photoBitmap = if (card.photoBase64.isNotBlank()) ImageUtils.decodeBase64Bitmap(card.photoBase64) else null
        if (photoBitmap != null) {
            val innerRect = RectF(photoFrame.left + 8f, photoFrame.top + 8f, photoFrame.right - 8f, photoFrame.bottom - 8f)
            canvas.drawBitmapFit(photoBitmap, innerRect, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            paint.color = COLOR_CYAN_LIGHT
            canvas.drawCircle(photoFrame.centerX(), photoFrame.centerY() - 28f, 46f, paint)
            paint.color = COLOR_NAVY_MID
            paint.textSize = 56f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            paint.textAlign = Paint.Align.CENTER
            val initial = card.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
            canvas.drawText(initial, photoFrame.centerX(), photoFrame.centerY() - 10f, paint)
            paint.textSize = 18f
            paint.color = COLOR_SLATE
            canvas.drawText("STUDENT PHOTO", photoFrame.centerX(), photoFrame.bottom - 38f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        // Verification status pill under photo
        val stColor = statusColor(card.status)
        val stRect = RectF(34f, 460f, 260f, 508f)
        paint.color = stColor
        canvas.drawRoundRect(stRect, 12f, 12f, paint)
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 21f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("● ${statusLabel(card.status)}", stRect.centerX(), stRect.centerY() + 7f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Student details block (middle column)
        val infoX = 290f
        var y = 214f
        paint.color = COLOR_CYAN_PRIMARY
        paint.textSize = 17f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("STUDENT FULL NAME", infoX, y, paint)
        y += 38f
        paint.color = COLOR_NAVY_DEEP
        val nameIsUrdu = UrduDateSheetFontProvider.containsUrdu(card.fullName)
        paint.textSize = if (nameIsUrdu) 34f else 33f
        paint.typeface = if (nameIsUrdu) {
            UrduDateSheetFontProvider.getUrduBoldTypeface(context)
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(fitText(card.fullName.ifBlank { "Student Name" }, 28), infoX, y, paint)

        y += 38f
        drawDetailLine(context, canvas, paint, infoX, y, "FATHER'S NAME", card.fatherName.ifBlank { "—" }, 490f)
        y += 58f
        drawDetailLine(context, canvas, paint, infoX, y, "ROLL NUMBER", card.rollNumber.ifBlank { "—" }, 240f)
        drawDetailLine(context, canvas, paint, infoX + 245f, y, "SESSION", card.academicSession.ifBlank { "—" }, 240f)
        y += 58f
        drawDetailLine(context, canvas, paint, infoX, y, "CLASS / DARAJAH", card.className.ifBlank { "—" }, 490f)
        y += 58f
        drawDetailLine(context, canvas, paint, infoX, y, "STUDENT ID", card.studentId.take(20).ifBlank { "—" }, 490f)

        // Compact unique QR code on right side
        val qrSize = 172
        val qrBmp = generateQrBitmap(card.verificationUrl.ifBlank { card.qrToken }, qrSize)
        val qrBox = RectF(798f, 316f, 978f, 496f)
        paint.color = Color.WHITE
        canvas.drawRoundRect(qrBox, 12f, 12f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = COLOR_CYAN_PRIMARY
        canvas.drawRoundRect(qrBox, 12f, 12f, paint)
        paint.style = Paint.Style.FILL
        canvas.drawBitmap(qrBmp, null, RectF(qrBox.left + 8f, qrBox.top + 8f, qrBox.right - 8f, qrBox.bottom - 8f), null)
        qrBmp.recycle()

        paint.color = COLOR_NAVY_MID
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 14f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("SCAN TO VERIFY", qrBox.centerX(), qrBox.bottom + 20f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Bottom bar
        paint.color = COLOR_NAVY_DEEP
        canvas.drawRect(0f, h - 54f, w.toFloat(), h.toFloat(), paint)
        paint.color = COLOR_GOLD
        canvas.drawRect(0f, h - 58f, w.toFloat(), h - 54f, paint)
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 17f
        canvas.drawText("CR80 Standard (85.6 × 54 mm)  •  Property of Jamiah Muhammadia Badaria", 30f, h - 20f, paint)
        paint.textAlign = Paint.Align.RIGHT
        paint.color = COLOR_GOLD_LIGHT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("FRONT", w - 30f, h - 20f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Subtle outer border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = COLOR_NAVY_DEEP
        canvas.drawRect(2f, 2f, w - 2f, h - 2f, paint)

        return bitmap
    }

    fun renderCardBackBitmap(context: Context, card: StudentIdCard): Bitmap {
        val w = CARD_BITMAP_WIDTH
        val h = CARD_BITMAP_HEIGHT
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.WHITE
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        // Top stripe
        paint.shader = LinearGradient(
            0f, 0f, w.toFloat(), 0f,
            COLOR_NAVY_DEEP, COLOR_CYAN_PRIMARY,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), 86f, paint)
        paint.shader = null
        paint.color = COLOR_GOLD
        canvas.drawRect(0f, 86f, w.toFloat(), 92f, paint)

        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.textSize = 30f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("VERIFICATION & INSTITUTION GUIDELINES", w / 2f, 55f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Left: Large high-res QR code
        val qrBmp = generateQrBitmap(card.verificationUrl.ifBlank { card.qrToken }, 360)
        val qrFrame = RectF(46f, 126f, 386f, 466f)
        paint.color = COLOR_SURFACE
        canvas.drawRoundRect(qrFrame, 18f, 18f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = COLOR_NAVY_MID
        canvas.drawRoundRect(qrFrame, 18f, 18f, paint)
        paint.style = Paint.Style.FILL
        canvas.drawBitmap(qrBmp, null, RectF(qrFrame.left + 16f, qrFrame.top + 16f, qrFrame.right - 16f, qrFrame.bottom - 16f), null)
        qrBmp.recycle()

        paint.color = COLOR_NAVY_DEEP
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 18f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("Scan QR to Verify Authenticity", qrFrame.centerX(), qrFrame.bottom + 30f, paint)
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = COLOR_SLATE
        paint.textSize = 14f
        canvas.drawText("No personal contact or financial data inside QR", qrFrame.centerX(), qrFrame.bottom + 54f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Right: Logo + Rules + Signature
        ImageUtils.loadOfficialLogoBitmap(context)
            ?.let { logo ->
                canvas.drawBitmapFit(logo, RectF(440f, 124f, 526f, 210f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            }

        paint.color = COLOR_NAVY_DEEP
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.textSize = 27f
        canvas.drawText("Jamiah Muhammadia Badaria", 542f, 162f, paint)
        paint.color = COLOR_CYAN_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 18f
        canvas.drawText("Ilm, Amal, Islah  •  ${card.academicSession}", 542f, 194f, paint)

        var ry = 250f
        paint.color = COLOR_NAVY_DEEP
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 19f
        canvas.drawText("Important Instructions:", 440f, ry, paint)
        ry += 32f
        paint.color = COLOR_SLATE
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 17f
        val rules = listOf(
            "1. This card is strictly non-transferable and valid only while active.",
            "2. Present this card during examinations and campus verification.",
            "3. Public QR scan confirms live institutional record & card status.",
            "4. If found, please return to Jamiah Muhammadia Badaria office.",
        )
        rules.forEach { line ->
            canvas.drawText(line, 440f, ry, paint)
            ry += 29f
        }

        // Token short reference (opaque token, zero PII)
        ry += 12f
        paint.color = COLOR_CYAN_LIGHT
        canvas.drawRoundRect(RectF(440f, ry - 20f, 964f, ry + 18f), 8f, 8f, paint)
        paint.color = COLOR_NAVY_DEEP
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 15f
        canvas.drawText("Ref Token: ${card.qrToken.take(12)}…${card.qrToken.takeLast(6)}", 454f, ry + 4f, paint)

        // Principal signature block
        runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.img_principal_signature) }
            .getOrNull()
            ?.let { sig ->
                canvas.drawBitmapFit(sig, RectF(712f, 448f, 956f, 526f), Paint(Paint.FILTER_BITMAP_FLAG))
            }
        paint.color = COLOR_NAVY_DEEP
        paint.strokeWidth = 2f
        canvas.drawLine(702f, 530f, 964f, 530f, paint)
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 17f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("Authorized Principal Signature", 833f, 554f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Bottom bar
        paint.color = COLOR_NAVY_DEEP
        canvas.drawRect(0f, h - 54f, w.toFloat(), h.toFloat(), paint)
        paint.color = COLOR_GOLD
        canvas.drawRect(0f, h - 58f, w.toFloat(), h - 54f, paint)
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 16f
        canvas.drawText(fitText(card.verificationUrl.ifBlank { StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL }, 74), 30f, h - 20f, paint)
        paint.textAlign = Paint.Align.RIGHT
        paint.color = COLOR_GOLD_LIGHT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("BACK", w - 30f, h - 20f, paint)
        paint.textAlign = Paint.Align.LEFT

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = COLOR_NAVY_DEEP
        canvas.drawRect(2f, 2f, w - 2f, h - 2f, paint)

        return bitmap
    }

    private fun drawDetailLine(
        context: Context,
        canvas: Canvas,
        paint: Paint,
        x: Float,
        y: Float,
        label: String,
        value: String,
        maxWidth: Float,
    ) {
        paint.color = COLOR_CYAN_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 15f
        canvas.drawText(label, x, y, paint)

        paint.color = COLOR_NAVY_DEEP
        val isUrdu = UrduDateSheetFontProvider.containsUrdu(value)
        paint.typeface = if (isUrdu) {
            UrduDateSheetFontProvider.getUrduBoldTypeface(context)
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        paint.textSize = if (isUrdu) 24f else 23f
        val maxChars = (maxWidth / 12.5f).roundToInt().coerceAtLeast(10)
        canvas.drawText(fitText(value, maxChars), x, y + 27f, paint)
    }

    private fun fitText(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"

    /** Builds a real 2-page (Front + Back) CR80 PdfDocument (242.65 x 153.07 pt). */
    fun buildCr80CardPdfDocument(context: Context, cards: List<StudentIdCard>): PdfDocument {
        val doc = PdfDocument()
        val pageW = StudentIdCardConstants.CR80_WIDTH_PT.roundToInt() // 243 pt
        val pageH = StudentIdCardConstants.CR80_HEIGHT_PT.roundToInt() // 153 pt
        var pageNum = 1
        for (card in cards) {
            val frontBmp = renderCardFrontBitmap(context, card)
            val frontInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum++).create()
            val frontPage = doc.startPage(frontInfo)
            frontPage.canvas.drawBitmap(frontBmp, null, Rect(0, 0, pageW, pageH), Paint(Paint.FILTER_BITMAP_FLAG))
            doc.finishPage(frontPage)
            frontBmp.recycle()

            val backBmp = renderCardBackBitmap(context, card)
            val backInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum++).create()
            val backPage = doc.startPage(backInfo)
            backPage.canvas.drawBitmap(backBmp, null, Rect(0, 0, pageW, pageH), Paint(Paint.FILTER_BITMAP_FLAG))
            doc.finishPage(backPage)
            backBmp.recycle()
        }
        return doc
    }

    fun exportCardPdf(context: Context, card: StudentIdCard, share: Boolean = true): Result<Uri> = runCatching {
        val doc = buildCr80CardPdfDocument(context, listOf(card))
        val safeRoll = sanitize(card.rollNumber.ifBlank { card.studentId })
        val fileName = "IDCard_CR80_${safeRoll}_${System.currentTimeMillis()}.pdf"
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, fileName)
        try {
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        copyToDownloads(context, file, fileName, "application/pdf")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        if (share) openOrShare(context, uri, "application/pdf", "Student ID Card - ${card.fullName}")
        uri
    }

    fun exportBulkCardsPdf(context: Context, cards: List<StudentIdCard>, share: Boolean = true): Result<Uri> = runCatching {
        require(cards.isNotEmpty()) { "No student ID cards available to export." }
        val doc = buildCr80CardPdfDocument(context, cards)
        val fileName = "Jamiah_ID_Cards_CR80_${cards.size}_${System.currentTimeMillis()}.pdf"
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, fileName)
        try {
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        copyToDownloads(context, file, fileName, "application/pdf")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        if (share) openOrShare(context, uri, "application/pdf", "Bulk Student ID Cards (${cards.size})")
        uri
    }

    fun exportCardPng(context: Context, card: StudentIdCard, share: Boolean = true): Result<Uri> = runCatching {
        val front = renderCardFrontBitmap(context, card)
        val back = renderCardBackBitmap(context, card)
        val pad = 36
        val combined = Bitmap.createBitmap(
            CARD_BITMAP_WIDTH,
            CARD_BITMAP_HEIGHT * 2 + pad * 3,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(combined)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(front, 0f, pad.toFloat(), null)
        canvas.drawBitmap(back, 0f, (CARD_BITMAP_HEIGHT + pad * 2).toFloat(), null)
        front.recycle()
        back.recycle()

        val safeRoll = sanitize(card.rollNumber.ifBlank { card.studentId })
        val fileName = "IDCard_${safeRoll}_${System.currentTimeMillis()}.png"
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            combined.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        combined.recycle()
        copyToDownloads(context, file, fileName, "image/png")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        if (share) openOrShare(context, uri, "image/png", "Student ID Card Image - ${card.fullName}")
        uri
    }

    fun exportSingleQrPng(context: Context, card: StudentIdCard, share: Boolean = true): Result<Uri> = runCatching {
        val qr = generateQrBitmap(card.verificationUrl.ifBlank { card.qrToken }, 800)
        val safeRoll = sanitize(card.rollNumber.ifBlank { card.studentId })
        val fileName = "QR_${safeRoll}_${sanitize(card.fullName).take(20)}_${System.currentTimeMillis()}.png"
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out -> qr.compress(Bitmap.CompressFormat.PNG, 100, out) }
        qr.recycle()
        copyToDownloads(context, file, fileName, "image/png")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        if (share) openOrShare(context, uri, "image/png", "QR Code - ${card.fullName}")
        uri
    }

    fun exportBulkQrZip(context: Context, cards: List<StudentIdCard>, share: Boolean = true): Result<Uri> = runCatching {
        require(cards.isNotEmpty()) { "No QR codes available to export." }
        val fileName = "Jamiah_QR_Vault_${cards.size}_${System.currentTimeMillis()}.zip"
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val zipFile = File(dir, fileName)
        val usedNames = mutableSetOf<String>()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            cards.forEachIndexed { index, card ->
                val qr = generateQrBitmap(card.verificationUrl.ifBlank { card.qrToken }, 600)
                val baos = ByteArrayOutputStream()
                qr.compress(Bitmap.CompressFormat.PNG, 100, baos)
                qr.recycle()
                var entryName = "QR_${sanitize(card.rollNumber)}_${sanitize(card.fullName).take(24)}.png"
                if (!usedNames.add(entryName)) {
                    entryName = "QR_${sanitize(card.rollNumber)}_${index + 1}.png"
                    usedNames.add(entryName)
                }
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(baos.toByteArray())
                zos.closeEntry()
            }
        }
        copyToDownloads(context, zipFile, fileName, "application/zip")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
        if (share) openOrShare(context, uri, "application/zip", "QR Code Vault Export (${cards.size} codes)")
        uri
    }

    fun printCardAtCr80Size(context: Context, card: StudentIdCard): Result<Unit> = runCatching {
        val activity = context.findActivity()
            ?: throw IllegalStateException("Printing requires an active screen.")
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: throw IllegalStateException("Print service is unavailable on this device.")
        val cr80MediaSize = PrintAttributes.MediaSize(
            "CR80_LANDSCAPE",
            "CR80 ID Card (85.6 × 54 mm)",
            3370, // 85.6 mm in mils (thousandths of an inch)
            2126, // 54.0 mm in mils
        )
        val attrs = PrintAttributes.Builder()
            .setMediaSize(cr80MediaSize)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()

        val jobName = "Jamiah_ID_Card_${sanitize(card.rollNumber)}"
        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                private var pdfDocument: PrintedPdfDocument? = null
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?,
                ) {
                    pdfDocument = PrintedPdfDocument(activity, newAttributes)
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(2)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback,
                ) {
                    val doc = pdfDocument ?: run {
                        callback.onWriteFailed("PDF document was not initialized.")
                        return
                    }
                    try {
                        val front = renderCardFrontBitmap(activity, card)
                        val p1 = doc.startPage(0)
                        p1.canvas.drawBitmapFit(
                            front,
                            RectF(0f, 0f, p1.canvas.width.toFloat(), p1.canvas.height.toFloat()),
                            Paint(Paint.FILTER_BITMAP_FLAG)
                        )
                        doc.finishPage(p1)
                        front.recycle()

                        val back = renderCardBackBitmap(activity, card)
                        val p2 = doc.startPage(1)
                        p2.canvas.drawBitmapFit(
                            back,
                            RectF(0f, 0f, p2.canvas.width.toFloat(), p2.canvas.height.toFloat()),
                            Paint(Paint.FILTER_BITMAP_FLAG)
                        )
                        doc.finishPage(p2)
                        back.recycle()

                        FileOutputStream(destination.fileDescriptor).use { out -> doc.writeTo(out) }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message ?: "Failed to print ID card.")
                    } finally {
                        doc.close()
                        pdfDocument = null
                    }
                }
            },
            attrs,
        )
    }

    private fun copyToDownloads(context: Context, sourceFile: File, displayName: String, mimeType: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/JamiahBadaria")
                }
                val resolver = context.contentResolver
                val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (destUri != null) {
                    resolver.openOutputStream(destUri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    }
                }
            }
        }
    }

    private fun openOrShare(context: Context, uri: Uri, mimeType: String, title: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun Context.findActivity(): Activity? {
        var ctx = this
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    private fun sanitize(raw: String): String =
        raw.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "card" }
}

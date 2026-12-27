package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.data.model.SavedRewardListRecord
import java.io.ByteArrayOutputStream
import java.util.Locale

/**
 * Generates printable A4 PDF Reward Lists with transparent scoring weights legend,
 * real student scores (Exam, 3-status Homework, Behaviour, Cleanliness), and tied ranks.
 * Reuses UrduAwardListPdfGenerator for print, preview, and Downloads export.
 */
object RewardListPdfGenerator {
    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842

    private const val COLOR_NAVY = 0xFF0A2447.toInt()
    private const val COLOR_BLUE = 0xFF1A52A8.toInt()
    private const val COLOR_GOLD = 0xFFB88A1E.toInt()
    private const val COLOR_SKY = 0xFFDBEAFE.toInt()
    private const val COLOR_ROW_ALT = 0xFFF5F9FF.toInt()
    private const val COLOR_BORDER = 0xFFCBD5E1.toInt()
    private const val COLOR_TEXT_DARK = 0xFF0F172A.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF475569.toInt()

    fun generatePdfBytes(context: Context, record: SavedRewardListRecord): ByteArray {
        val urduTf = UrduDateSheetFontProvider.getUrduTypeface(context)
        val latinTf = UrduDateSheetFontProvider.getLatinTypeface(context)
        val logo = ImageUtils.loadOfficialLogoBitmap(context)

        val rowsPerPage = 22
        val chunks = if (record.entries.isEmpty()) listOf(emptyList()) else record.entries.chunked(rowsPerPage)
        val totalPages = chunks.size

        val pdf = PdfDocument()
        try {
            chunks.forEachIndexed { pageIdx, entries ->
                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIdx + 1).create()
                val page = pdf.startPage(pageInfo)
                drawPage(page.canvas, record, entries, urduTf, latinTf, logo, pageIdx + 1, totalPages)
                pdf.finishPage(page)
            }
            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos)
            return baos.toByteArray()
        } finally {
            pdf.close()
        }
    }

    private fun drawPage(
        canvas: Canvas,
        record: SavedRewardListRecord,
        entries: List<com.example.data.model.RewardListEntrySnapshot>,
        urduTf: Typeface,
        latinTf: Typeface,
        logo: Bitmap?,
        pageNumber: Int,
        totalPages: Int,
    ) {
        val w = A4_WIDTH_PT.toFloat()
        val h = A4_HEIGHT_PT.toFloat()
        canvas.drawColor(Color.WHITE)

        // Frame
        canvas.drawRoundRect(RectF(14f, 14f, w - 14f, h - 14f), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = COLOR_BLUE; strokeWidth = 1.8f
        })
        canvas.drawRoundRect(RectF(18f, 18f, w - 18f, h - 18f), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = COLOR_GOLD; strokeWidth = 0.8f
        })

        // Header with large prominent Madrasah heading
        val hdrRect = RectF(22f, 22f, w - 22f, 108f)
        canvas.drawRoundRect(hdrRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY })
        if (logo != null) {
            val logoBox = RectF(30f, 34f, 88f, 92f)
            canvas.drawRoundRect(logoBox, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            val scale = minOf((logoBox.width() - 5f) / logo.width, (logoBox.height() - 5f) / logo.height)
            val dw = logo.width * scale
            val dh = logo.height * scale
            val left = logoBox.left + (logoBox.width() - dw) / 2f
            val top = logoBox.top + (logoBox.height() - dh) / 2f
            canvas.drawBitmap(logo, Rect(0, 0, logo.width, logo.height), RectF(left, top, left + dw, top + dh), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        drawCenteredText(canvas, "جامعہ محمدیہ بدریہ", 96f, 26f, w - 126f, 25f, Color.WHITE, urduTf, true)
        drawLatinCentered(canvas, "REWARD LIST  •  ${record.title}  |  ${record.className.ifBlank { "All Classes" }}  |  ${record.periodLabel}", 96f, 77f, w - 126f, 9.6f, COLOR_SKY, latinTf, true)
        val weightsLine = "Weights: Exam ${record.examWeight.toInt()}% • HW ${record.homeworkWeight.toInt()}% (Partial=${record.partialHomeworkScorePercent.toInt()}%) • Behaviour ${record.behaviourWeight.toInt()}% • Cleanliness ${record.cleanlinessWeight.toInt()}%"
        drawLatinCentered(canvas, weightsLine, 96f, 94f, w - 126f, 8.4f, 0xFFFDE68A.toInt(), latinTf, false)

        // Note clarifying Reward List != Official Exam Result
        drawLatinCentered(
            canvas,
            "Note: This is a combined Reward List ranking (not an official examination result card).",
            24f,
            124f,
            w - 48f,
            8.4f,
            COLOR_TEXT_MUTED,
            latinTf,
            false
        )

        // Table columns (LTR clean institutional layout)
        val tLeft = 24f
        val tRight = w - 24f
        val cols = listOf(38f, 46f, 128f, 72f, 48f, 48f, 48f, 48f, tRight - tLeft - 476f)
        val headers = listOf("Rank", "Roll", "Student Name", "Class", "Exam", "HW", "Beh.", "Cln.", "Score")
        val xs = mutableListOf<Float>()
        var cx = tLeft
        cols.forEach { xs.add(cx); cx += it }

        var y = 134f
        val thH = 28f
        canvas.drawRect(RectF(tLeft, y, tRight, y + thH), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BLUE })
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.6f }
        canvas.drawRect(RectF(tLeft, y, tRight, y + thH), stroke)
        headers.forEachIndexed { idx, label ->
            drawLatinCentered(canvas, label, xs[idx], y + 18f, cols[idx], 9.2f, Color.WHITE, latinTf, true)
        }
        y += thH

        if (entries.isEmpty()) {
            val emptyRect = RectF(tLeft, y, tRight, y + 44f)
            canvas.drawRect(emptyRect, stroke)
            drawLatinCentered(canvas, "No real student records available for this reward list.", tLeft, y + 26f, tRight - tLeft, 10f, COLOR_TEXT_MUTED, latinTf, false)
        } else {
            val rowH = 27f
            val fmt: (Double?) -> String = { v -> v?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—" }
            entries.forEachIndexed { idx, e ->
                val rr = RectF(tLeft, y, tRight, y + rowH)
                if (idx % 2 == 1) canvas.drawRect(rr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT })
                canvas.drawRect(rr, stroke)
                xs.drop(1).forEach { dx -> canvas.drawLine(dx, y, dx, y + rowH, stroke) }

                val base = y + 17.5f
                drawLatinCentered(canvas, if (e.rank > 0) "#${e.rank}" else "—", xs[0], base, cols[0], 9.2f, COLOR_NAVY, latinTf, true)
                drawLatinCentered(canvas, e.rollNumber, xs[1], base, cols[1], 9.0f, COLOR_TEXT_DARK, latinTf, false)
                drawCenteredText(canvas, e.studentName, xs[2] + 3f, y + 4f, (cols[2] - 6f).toInt().toFloat(), 9.4f, COLOR_TEXT_DARK, urduTf, true)
                drawCenteredText(canvas, e.className, xs[3] + 2f, y + 4.5f, (cols[3] - 4f).toInt().toFloat(), 8.6f, COLOR_TEXT_MUTED, urduTf, false)
                drawLatinCentered(canvas, fmt(e.examPercent), xs[4], base, cols[4], 8.8f, COLOR_TEXT_DARK, latinTf, false)
                drawLatinCentered(canvas, fmt(e.homeworkPercent), xs[5], base, cols[5], 8.8f, COLOR_TEXT_DARK, latinTf, false)
                drawLatinCentered(canvas, fmt(e.behaviourPercent), xs[6], base, cols[6], 8.8f, COLOR_TEXT_DARK, latinTf, false)
                drawLatinCentered(canvas, fmt(e.cleanlinessPercent), xs[7], base, cols[7], 8.8f, COLOR_TEXT_DARK, latinTf, false)
                drawLatinCentered(
                    canvas,
                    e.weightedScore?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—",
                    xs[8],
                    base,
                    cols[8],
                    9.4f,
                    COLOR_BLUE,
                    latinTf,
                    true
                )
                y += rowH
            }
        }

        // Footer
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_MUTED
            textSize = 8.2f
            typeface = latinTf
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Jamiah Muhammadia Badaria  •  Session: ${record.academicSession}  •  Page $pageNumber of $totalPages",
            w / 2f,
            h - 22f,
            fp
        )
    }

    private fun drawCenteredText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        textSize: Float,
        color: Int,
        typeface: Typeface,
        isBold: Boolean,
    ) {
        if (text.isBlank() || maxWidth <= 6f) return
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = typeface
            this.isFakeBoldText = isBold
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, maxWidth.toInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setIncludePad(true)
            .setMaxLines(1)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawLatinCentered(
        canvas: Canvas,
        text: String,
        left: Float,
        baselineY: Float,
        colW: Float,
        textSize: Float,
        color: Int,
        typeface: Typeface,
        isBold: Boolean,
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = typeface
            this.isFakeBoldText = isBold
            this.textAlign = Paint.Align.CENTER
        }
        canvas.drawText(text, left + colW / 2f, baselineY, p)
    }
}

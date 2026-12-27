package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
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
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.CombinedMonthlyReportData
import com.example.data.model.MonthlyPerformanceSummary
import com.example.data.model.MonthlyStudentCardData
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.ceil

/**
 * Generates ONE combined A4 Monthly Report PDF covering ALL existing classes together:
 * - Exactly 8 student cards per page (2 columns x 4 rows) wherever sufficient records exist
 * - Automatic multi-page pagination with page numbers (صفحہ X از Y)
 * - Compact blue/white/gold Jamiah Muhammadia Badaria Urdu RTL header with sharp 1024x1024 logo
 * - Actual student photo (or neat initials placeholder), name, roll number, class name
 * - Real Attendance %, Cleanliness %, Behaviour %, Homework %
 * - Full subject-wise monthly marks table + Total Obtained / Possible / Overall % / Grade
 */
object MonthlyPerformancePdfGenerator {
    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842
    const val CARDS_PER_PAGE = 8
    const val COLUMNS = 2
    const val ROWS = 4

    private const val COLOR_NAVY = 0xFF0A2447.toInt()
    private const val COLOR_BLUE = 0xFF1A52A8.toInt()
    private const val COLOR_SKY = 0xFFDBEAFE.toInt()
    private const val COLOR_GOLD = 0xFFB88A1E.toInt()
    private const val COLOR_PALE = 0xFFF0F6FF.toInt()
    private const val COLOR_ROW_ALT = 0xFFF8FAFC.toInt()
    private const val COLOR_BORDER = 0xFF93C5FD.toInt()
    private const val COLOR_GRID = 0xFFCBD5E1.toInt()
    private const val COLOR_TEXT_DARK = 0xFF0F172A.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF475569.toInt()
    private const val COLOR_GREEN = 0xFF15803D.toInt()

    fun computePageCount(cardCount: Int): Int {
        if (cardCount <= 0) return 1
        return ceil(cardCount / CARDS_PER_PAGE.toDouble()).toInt()
    }

    fun generateCombinedPdfBytes(context: Context, report: CombinedMonthlyReportData): ByteArray {
        val urduTf = UrduDateSheetFontProvider.getUrduTypeface(context)
        val arabicTf = UrduDateSheetFontProvider.getArabicTypeface(context)
        val latinTf = UrduDateSheetFontProvider.getLatinTypeface(context)
        val logo = ImageUtils.loadOfficialLogoBitmap(context)

        val chunks = if (report.cards.isEmpty()) {
            listOf(emptyList())
        } else {
            report.cards.chunked(CARDS_PER_PAGE)
        }
        val totalPages = chunks.size

        val pdf = PdfDocument()
        try {
            chunks.forEachIndexed { pageIndex, pageCards ->
                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIndex + 1).create()
                val page = pdf.startPage(pageInfo)
                drawCombinedPage(
                    canvas = page.canvas,
                    report = report,
                    pageCards = pageCards,
                    pageNumber = pageIndex + 1,
                    totalPages = totalPages,
                    urduTf = urduTf,
                    arabicTf = arabicTf,
                    latinTf = latinTf,
                    logo = logo,
                )
                pdf.finishPage(page)
            }
            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos)
            return baos.toByteArray()
        } finally {
            pdf.close()
        }
    }

    /** Backwards-compatible single-student wrapper that delegates to the combined 8-box layout. */
    fun generatePdfBytes(context: Context, summary: MonthlyPerformanceSummary): ByteArray {
        val card = MonthlyStudentCardData(
            studentId = summary.studentId,
            studentName = summary.studentName,
            fatherName = "",
            rollNumber = summary.rollNumber,
            classId = "",
            className = summary.className,
            photoBase64 = "",
            attendancePercent = summary.attendancePercentage,
            cleanlinessPercent = summary.cleanlinessScorePercent,
            behaviourPercent = summary.behaviourScorePercent,
            homeworkPercent = summary.homeworkCompletionRate,
            subjectRows = emptyList(),
            totalObtained = 0.0,
            totalMax = 0.0,
            overallPercent = summary.overallScorePercent,
            overallGrade = summary.overallGrade,
        )
        return generateCombinedPdfBytes(
            context = context,
            report = CombinedMonthlyReportData(
                monthYear = summary.monthYear,
                academicYear = "2026-2027",
                cards = listOf(card),
            )
        )
    }

    fun renderPreviewBitmaps(context: Context, pdfBytes: ByteArray, widthPx: Int = 1100): List<Bitmap> {
        val result = mutableListOf<Bitmap>()
        var tmpFile: File? = null
        try {
            tmpFile = File(context.cacheDir, "monthly_preview_${System.nanoTime()}.pdf")
            FileOutputStream(tmpFile).use { it.write(pdfBytes) }
            ParcelFileDescriptor.open(tmpFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount.coerceAtMost(30)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val heightPx = ((widthPx.toFloat() * page.height) / page.width.coerceAtLeast(1)).toInt()
                            val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            result.add(bmp)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            tmpFile?.delete()
        }
        return result
    }

    fun savePdfToDownloads(context: Context, fileName: String, pdfBytes: ByteArray): Result<Uri> = runCatching {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]+"), "_").trim('_')
            .let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
        val cacheDir = File(context.cacheDir, "monthlyreports").apply { mkdirs() }
        val cacheFile = File(cacheDir, safeName)
        FileOutputStream(cacheFile).use { it.write(pdfBytes) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/JamiahBadaria/MonthlyReports")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create download entry.")
            resolver.openOutputStream(uri)?.use { it.write(pdfBytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
        }
    }

    fun printPdf(context: Context, jobName: String, pdfBytes: ByteArray): Result<Unit> = runCatching {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: throw IllegalStateException("Print service is unavailable on this device.")
        val cacheDir = File(context.cacheDir, "monthlyreports").apply { mkdirs() }
        val file = File(cacheDir, "print_monthly_${System.nanoTime()}.pdf")
        FileOutputStream(file).use { it.write(pdfBytes) }

        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()

        pm.print(jobName, object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?,
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("Missing output destination.")
                    return
                }
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }, attrs)
    }

    private fun drawCombinedPage(
        canvas: Canvas,
        report: CombinedMonthlyReportData,
        pageCards: List<MonthlyStudentCardData>,
        pageNumber: Int,
        totalPages: Int,
        urduTf: Typeface,
        arabicTf: Typeface,
        latinTf: Typeface,
        logo: Bitmap?,
    ) {
        val w = A4_WIDTH_PT.toFloat()
        val h = A4_HEIGHT_PT.toFloat()
        canvas.drawColor(Color.WHITE)

        // Outer crisp blue & gold printable frame
        canvas.drawRoundRect(RectF(12f, 12f, w - 12f, h - 12f), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = COLOR_BLUE; strokeWidth = 1.8f
        })
        canvas.drawRoundRect(RectF(16f, 16f, w - 16f, h - 16f), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = COLOR_GOLD; strokeWidth = 0.8f
        })

        // Prominent official header sized so 8 cards still fit comfortably below!
        val headerRect = RectF(20f, 20f, w - 20f, 94f)
        canvas.drawRoundRect(headerRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY })
        canvas.drawLine(24f, 94f, w - 24f, 94f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GOLD; strokeWidth = 2.2f })

        if (logo != null) {
            val logoBox = RectF(28f, 30f, 82f, 84f)
            canvas.drawRoundRect(logoBox, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            drawBitmapFit(canvas, logo, RectF(logoBox.left + 2.5f, logoBox.top + 2.5f, logoBox.right - 2.5f, logoBox.bottom - 2.5f))
        }

        drawRtlText(canvas, report.jamiahNameUrdu, 88f, 22f, (w - 194f).toInt(), 23f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawLatinCenter(canvas, "${report.jamiahNameEnglish}  •  ماہانہ رپورٹ / Monthly Report", 88f, 68f, w - 194f, 9.5f, COLOR_SKY, latinTf, true)
        drawLatinCenter(canvas, "Month: ${report.monthYear}  |  Academic Year: ${report.academicYear}  |  Total Students: ${report.cards.size}", 88f, 83f, w - 194f, 8.2f, 0xFFE2E8F0.toInt(), latinTf, false)

        // Small right-side Arabic Motto
        drawRtlText(canvas, "علم، عمل، اصلاح", w - 104f, 48f, 78, 9.8f, 0xFFFDE68A.toInt(), arabicTf, Layout.Alignment.ALIGN_CENTER, false)

        if (pageCards.isEmpty()) {
            drawRtlText(canvas, "کوئی طالب علم ریکارڈ موجود نہیں۔", 40f, 380f, (w - 80f).toInt(), 15f, COLOR_TEXT_MUTED, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        } else {
            // 2 columns x 4 rows grid occupying y = 100..806 (706 pt height)
            val gridLeft = 20f
            val gridTop = 100f
            val gridRight = w - 20f
            val gridBottom = 806f
            val hGap = 9f
            val vGap = 8f
            val cardW = (gridRight - gridLeft - hGap) / COLUMNS
            val cardH = (gridBottom - gridTop - (ROWS - 1) * vGap) / ROWS

            // RTL visual order: col 0 on right, col 1 on left
            pageCards.forEachIndexed { idx, card ->
                val row = idx / COLUMNS
                val colVisual = idx % COLUMNS
                val left = if (colVisual == 0) gridLeft + cardW + hGap else gridLeft
                val top = gridTop + row * (cardH + vGap)
                drawStudentCard(
                    canvas = canvas,
                    card = card,
                    rect = RectF(left, top, left + cardW, top + cardH),
                    urduTf = urduTf,
                    latinTf = latinTf,
                )
            }
        }

        // Compact Footer with page numbers
        canvas.drawLine(20f, h - 30f, w - 20f, h - 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GRID; strokeWidth = 0.7f })
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_MUTED
            textSize = 8.0f
            typeface = latinTf
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("Jamiah Muhammadia Badaria • Combined All-Classes Monthly Report", 24f, h - 18f, fp)
        drawRtlText(
            canvas = canvas,
            text = "صفحہ $pageNumber از $totalPages  |  Page $pageNumber of $totalPages",
            x = w - 184f,
            y = h - 27f,
            maxWidth = 160,
            textSize = 8.2f,
            color = COLOR_NAVY,
            typeface = urduTf,
            alignment = Layout.Alignment.ALIGN_NORMAL,
            isBold = true,
        )
    }

    private fun drawStudentCard(
        canvas: Canvas,
        card: MonthlyStudentCardData,
        rect: RectF,
        urduTf: Typeface,
        latinTf: Typeface,
    ) {
        val cardRadius = 5f
        // Card surface & border
        canvas.drawRoundRect(rect, cardRadius, cardRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(rect, cardRadius, cardRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BLUE; style = Paint.Style.STROKE; strokeWidth = 1.0f
        })

        // Top mini header strip inside card
        val headerH = 39f
        val hdrRect = RectF(rect.left, rect.top, rect.right, rect.top + headerH)
        canvas.save()
        val clipPath = Path().apply { addRoundRect(hdrRect, floatArrayOf(cardRadius, cardRadius, cardRadius, cardRadius, 0f, 0f, 0f, 0f), Path.Direction.CW) }
        canvas.clipPath(clipPath)
        canvas.drawRect(hdrRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_PALE })
        canvas.restore()
        canvas.drawLine(rect.left, rect.top + headerH, rect.right, rect.top + headerH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BORDER; strokeWidth = 0.7f })

        // Student Photo (or clean initials placeholder) on right side for RTL
        val photoSize = 31f
        val photoRect = RectF(rect.right - photoSize - 5f, rect.top + 4f, rect.right - 5f, rect.top + 4f + photoSize)
        val photoBmp = if (card.photoBase64.isNotBlank()) ImageUtils.decodeBase64Scaled(card.photoBase64, maxDim = 160) else null
        canvas.drawRoundRect(photoRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SKY })
        if (photoBmp != null) {
            canvas.save()
            val pClip = Path().apply { addRoundRect(photoRect, 5f, 5f, Path.Direction.CW) }
            canvas.clipPath(pClip)
            drawBitmapCenterCrop(canvas, photoBmp, photoRect)
            canvas.restore()
        } else {
            val initials = card.studentName.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "S" }
            drawLatinCenter(canvas, initials, photoRect.left, photoRect.centerY() + 3.5f, photoRect.width(), 9.5f, COLOR_NAVY, latinTf, true)
        }
        canvas.drawRoundRect(photoRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BLUE; style = Paint.Style.STROKE; strokeWidth = 0.7f })

        // Name, Roll No, Class
        val infoRight = photoRect.left - 5f
        val infoLeft = rect.left + 5f
        val infoW = (infoRight - infoLeft).toInt().coerceAtLeast(20)
        drawRtlText(canvas, card.studentName, infoLeft, rect.top + 3.5f, infoW, 9.6f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_NORMAL, true)
        val metaLine = "رول: ${card.rollNumber}  •  درجہ: ${card.className}"
        drawRtlText(canvas, metaLine, infoLeft, rect.top + 20f, infoW, 7.9f, COLOR_TEXT_MUTED, urduTf, Layout.Alignment.ALIGN_NORMAL, false)

        // 4 KPI Mini Badges: حاضری | صفائی | اخلاق | ہوم ورک
        val kpiTop = rect.top + headerH + 3.5f
        val kpiH = 22f
        val kpiGap = 3f
        val kpiInnerW = rect.width() - 10f
        val kpiW = (kpiInnerW - kpiGap * 3) / 4f
        val kpis = listOf(
            "حاضری" to card.attendancePercent,
            "صفائی" to card.cleanlinessPercent,
            "اخلاق" to card.behaviourPercent,
            "ہوم ورک" to card.homeworkPercent,
        )
        kpis.forEachIndexed { i, (label, pct) ->
            // Right-to-left order
            val x = rect.right - 5f - (i + 1) * kpiW - i * kpiGap
            val box = RectF(x, kpiTop, x + kpiW, kpiTop + kpiH)
            val bgCol = if (pct != null) 0xFFEFF6FF.toInt() else 0xFFF8FAFC.toInt()
            canvas.drawRoundRect(box, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgCol })
            canvas.drawRoundRect(box, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GRID; style = Paint.Style.STROKE; strokeWidth = 0.5f })
            drawRtlText(canvas, label, box.left + 1f, box.top + 1.2f, (box.width() - 2f).toInt(), 6.5f, COLOR_TEXT_MUTED, urduTf, Layout.Alignment.ALIGN_CENTER, false)
            val pctText = if (pct != null) String.format(Locale.US, "%.0f%%", pct) else "—"
            val valColor = when {
                pct == null -> COLOR_TEXT_MUTED
                pct >= 80.0 -> COLOR_GREEN
                pct >= 60.0 -> COLOR_BLUE
                else -> 0xFFB91C1C.toInt()
            }
            drawLatinCenter(canvas, pctText, box.left, box.bottom - 3.2f, box.width(), 8.0f, valColor, latinTf, true)
        }

        // Subject-Wise Monthly Test Marks Table
        val tableTop = kpiTop + kpiH + 4f
        val bottomBarH = 18f
        val tableBottom = rect.bottom - bottomBarH - 3f
        val tLeft = rect.left + 5f
        val tRight = rect.right - 5f
        val tW = tRight - tLeft

        val colPctW = 34f
        val colTotW = 32f
        val colObtW = 34f
        val colSubjW = tW - (colPctW + colTotW + colObtW)

        val xPct = tLeft
        val xTot = xPct + colPctW
        val xObt = xTot + colTotW
        val xSubj = xObt + colObtW

        val thH = 13f
        val thRect = RectF(tLeft, tableTop, tRight, tableTop + thH)
        canvas.drawRect(thRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BLUE })
        val gridStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GRID; style = Paint.Style.STROKE; strokeWidth = 0.45f }
        canvas.drawRect(thRect, gridStroke)
        for (dx in listOf(xTot, xObt, xSubj)) {
            canvas.drawLine(dx, tableTop, dx, tableTop + thH, gridStroke)
        }
        drawRtlText(canvas, "مضمون", xSubj + 2f, tableTop + 1.2f, (colSubjW - 4f).toInt(), 7.0f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "حاصل", xObt + 1f, tableTop + 1.2f, (colObtW - 2f).toInt(), 7.0f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "کل", xTot + 1f, tableTop + 1.2f, (colTotW - 2f).toInt(), 7.0f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawLatinCenter(canvas, "%", xPct, tableTop + 9.5f, colPctW, 7.0f, Color.WHITE, latinTf, true)

        var ry = tableTop + thH
        val availableH = (tableBottom - ry).coerceAtLeast(10f)
        if (card.subjectRows.isEmpty()) {
            val emptyRow = RectF(tLeft, ry, tRight, tableBottom)
            canvas.drawRect(emptyRow, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT })
            canvas.drawRect(emptyRow, gridStroke)
            drawRtlText(canvas, "امتحانی نمبر ابھی درج نہیں ہوئے", tLeft + 4f, ry + availableH / 2f - 6f, (tW - 8f).toInt(), 7.5f, COLOR_TEXT_MUTED, urduTf, Layout.Alignment.ALIGN_CENTER, false)
        } else {
            val maxVisibleRows = card.subjectRows.size.coerceAtMost(7)
            val rowH = (availableH / maxVisibleRows).coerceIn(9.5f, 13.5f)
            card.subjectRows.take(maxVisibleRows).forEachIndexed { rIdx, row ->
                val rr = RectF(tLeft, ry, tRight, (ry + rowH).coerceAtMost(tableBottom))
                if (rIdx % 2 == 1) {
                    canvas.drawRect(rr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT })
                }
                canvas.drawRect(rr, gridStroke)
                for (dx in listOf(xTot, xObt, xSubj)) {
                    canvas.drawLine(dx, rr.top, dx, rr.bottom, gridStroke)
                }
                val textBase = rr.centerY() + 2.4f
                drawRtlText(canvas, row.subjectName, xSubj + 2f, rr.top + 0.5f, (colSubjW - 4f).toInt(), 6.8f, COLOR_TEXT_DARK, urduTf, Layout.Alignment.ALIGN_NORMAL, false)
                drawLatinCenter(canvas, row.obtainedMarks?.let { formatNum(it) } ?: "—", xObt, textBase, colObtW, 7.0f, COLOR_BLUE, latinTf, true)
                drawLatinCenter(canvas, row.totalMarks?.let { formatNum(it) } ?: "—", xTot, textBase, colTotW, 7.0f, COLOR_TEXT_MUTED, latinTf, false)
                drawLatinCenter(canvas, row.percentage?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—", xPct, textBase, colPctW, 7.0f, COLOR_NAVY, latinTf, true)
                ry += rowH
            }
        }

        // Bottom Summary Bar: Total Obtained / Total Possible / Overall % / Grade
        val sumRect = RectF(rect.left + 5f, rect.bottom - bottomBarH - 2f, rect.right - 5f, rect.bottom - 2.5f)
        canvas.drawRoundRect(sumRect, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY })
        val totStr = if (card.totalMax > 0.0) "${formatNum(card.totalObtained)}/${formatNum(card.totalMax)}" else "—"
        val overallStr = card.overallPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"
        val summaryLine = "Total: $totStr  |  Overall: $overallStr  |  Grade: ${card.overallGrade}"
        drawLatinCenter(canvas, summaryLine, sumRect.left, sumRect.centerY() + 2.8f, sumRect.width(), 7.4f, Color.WHITE, latinTf, true)
    }

    private fun formatNum(v: Double): String =
        if (v == v.toLong().toDouble()) "${v.toLong()}" else String.format(Locale.US, "%.1f", v)

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Int,
        textSize: Float,
        color: Int,
        typeface: Typeface,
        alignment: Layout.Alignment,
        isBold: Boolean,
    ) {
        if (text.isBlank() || maxWidth <= 6) return
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = typeface
            this.isFakeBoldText = isBold
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, maxWidth)
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(true)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.clipRect(x, y, x + maxWidth.toFloat(), y + layout.height.toFloat())
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawLatinCenter(
        canvas: Canvas,
        text: String,
        left: Float,
        baselineY: Float,
        colWidth: Float,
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
        canvas.drawText(text, left + colWidth / 2f, baselineY, p)
    }

    private fun drawBitmapFit(canvas: Canvas, bitmap: Bitmap, dst: RectF) {
        val srcW = bitmap.width.toFloat()
        val srcH = bitmap.height.toFloat()
        if (srcW <= 0f || srcH <= 0f) return
        val scale = minOf(dst.width() / srcW, dst.height() / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = dst.left + (dst.width() - drawW) / 2f
        val top = dst.top + (dst.height() - drawH) / 2f
        canvas.drawBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), RectF(left, top, left + drawW, top + drawH), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawBitmapCenterCrop(canvas: Canvas, bitmap: Bitmap, dst: RectF) {
        val srcW = bitmap.width.toFloat()
        val srcH = bitmap.height.toFloat()
        if (srcW <= 0f || srcH <= 0f) return
        val scale = maxOf(dst.width() / srcW, dst.height() / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = dst.left + (dst.width() - drawW) / 2f
        val top = dst.top + (dst.height() - drawH) / 2f
        canvas.drawBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), RectF(left, top, left + drawW, top + drawH), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }
}

package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import com.example.data.model.ReportDataHelpers
import com.example.data.model.UrduAwardList
import com.example.data.model.UrduAwardListEntry
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

/**
 * Generates printable A4 Urdu RTL Examination Award List PDFs using ONLY real database records:
 * - Zero hardcoded/dummy fallback students
 * - Lists ALL students together strictly in natural roll-number order (no class sections or class column)
 * - Properly handles tied marks/positions (1st, 1st, 3rd...)
 * - Automatic multi-page pagination (supports 17, 30, 100+ students without truncating)
 * - Prominent large Madrasah heading and balanced printable font sizes
 */
object UrduAwardListPdfGenerator {
    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842

    private const val COLOR_NAVY = 0xFF0A2447.toInt()
    private const val COLOR_BLUE = 0xFF1A52A8.toInt()
    private const val COLOR_SKY = 0xFFDBEAFE.toInt()
    private const val COLOR_GOLD = 0xFFB88A1E.toInt()
    private const val COLOR_PALE = 0xFFF0F6FF.toInt()
    private const val COLOR_ROW_ALT = 0xFFF7FAFF.toInt()
    private const val COLOR_SECTION_BG = 0xFFE0ECFF.toInt()
    private const val COLOR_BORDER = 0xFFCBD5E1.toInt()
    private const val COLOR_TEXT_DARK = 0xFF0F172A.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF475569.toInt()

    sealed class AwardListRowItem {
        data class SectionHeader(val className: String, val studentCount: Int) : AwardListRowItem()
        data class StudentRow(val serialNumber: Int, val entry: UrduAwardListEntry) : AwardListRowItem()
    }

    /**
     * Produces a flat list of ALL entries ordered strictly by natural roll number
     * (no class headings or class grouping), with standard tied competition positions.
     */
    fun buildSectionedRows(entries: List<UrduAwardListEntry>, fallbackClassName: String = ""): List<AwardListRowItem> {
        if (entries.isEmpty()) return emptyList()
        val withPositions = ReportDataHelpers.assignTiedPositions(entries)
            .sortedWith { a, b -> ReportDataHelpers.compareRollNumbers(a.rollNumber, b.rollNumber) }
        return withPositions.mapIndexed { idx, entry ->
            AwardListRowItem.StudentRow(idx + 1, entry)
        }
    }

    fun generatePdfBytes(context: Context, awardList: UrduAwardList): ByteArray {
        val urduTf = UrduDateSheetFontProvider.getUrduTypeface(context)
        val arabicTf = UrduDateSheetFontProvider.getArabicTypeface(context)
        val latinTf = UrduDateSheetFontProvider.getLatinTypeface(context)
        val logo = ImageUtils.loadOfficialLogoBitmap(context)

        val allRows = buildSectionedRows(awardList.entries, awardList.className)

        // Paginate dynamically so zero students are ever dropped
        val firstPageStartY = 142f
        val contPageStartY = 100f
        val tableHeaderH = 28f
        val pageBottomLimit = 770f
        val sectionRowH = 22f
        val studentRowH = 26f

        val pages = mutableListOf<List<AwardListRowItem>>()
        if (allRows.isEmpty()) {
            pages.add(emptyList())
        } else {
            var currentPage = mutableListOf<AwardListRowItem>()
            var y = firstPageStartY + tableHeaderH
            for (item in allRows) {
                val h = when (item) {
                    is AwardListRowItem.SectionHeader -> sectionRowH
                    is AwardListRowItem.StudentRow -> studentRowH
                }
                if (currentPage.isNotEmpty() && y + h > pageBottomLimit) {
                    pages += currentPage
                    currentPage = mutableListOf()
                    y = contPageStartY + tableHeaderH
                }
                currentPage += item
                y += h
            }
            if (currentPage.isNotEmpty()) pages += currentPage
        }

        val totalPages = pages.size
        val pdf = PdfDocument()
        try {
            pages.forEachIndexed { pageIdx, pageRows ->
                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIdx + 1).create()
                val page = pdf.startPage(pageInfo)
                drawAwardListPage(
                    canvas = page.canvas,
                    awardList = awardList,
                    pageRows = pageRows,
                    isFirstPage = pageIdx == 0,
                    isLastPage = pageIdx == totalPages - 1,
                    pageNumber = pageIdx + 1,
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

    fun renderPreviewBitmaps(context: Context, pdfBytes: ByteArray, widthPx: Int = 1100): List<Bitmap> {
        val result = mutableListOf<Bitmap>()
        var tmpFile: File? = null
        try {
            tmpFile = File(context.cacheDir, "award_preview_${System.nanoTime()}.pdf")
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
        val cacheDir = File(context.cacheDir, "awardlists").apply { mkdirs() }
        val cacheFile = File(cacheDir, safeName)
        FileOutputStream(cacheFile).use { it.write(pdfBytes) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/JamiahBadaria/AwardLists")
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
        val cacheDir = File(context.cacheDir, "awardlists").apply { mkdirs() }
        val file = File(cacheDir, "print_award_${System.nanoTime()}.pdf")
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

    private fun drawAwardListPage(
        canvas: Canvas,
        awardList: UrduAwardList,
        pageRows: List<AwardListRowItem>,
        isFirstPage: Boolean,
        isLastPage: Boolean,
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

        // Outer border
        canvas.drawRoundRect(RectF(14f, 14f, w - 14f, h - 14f), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = COLOR_NAVY; strokeWidth = 1.9f
        })
        canvas.drawRoundRect(RectF(18f, 18f, w - 18f, h - 18f), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = COLOR_GOLD; strokeWidth = 0.9f
        })

        // Prominent header with large Madrasah heading
        val headerH = if (isFirstPage) 82f else 66f
        val headerRect = RectF(22f, 22f, w - 22f, 22f + headerH)
        canvas.drawRoundRect(headerRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY })
        canvas.drawLine(26f, headerRect.bottom, w - 26f, headerRect.bottom, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GOLD; strokeWidth = 2.2f })

        if (logo != null) {
            val lSize = if (isFirstPage) 58f else 48f
            val logoBox = RectF(30f, headerRect.centerY() - lSize / 2f, 30f + lSize, headerRect.centerY() + lSize / 2f)
            canvas.drawRoundRect(logoBox, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            drawBitmapFit(canvas, logo, RectF(logoBox.left + 2.5f, logoBox.top + 2.5f, logoBox.right - 2.5f, logoBox.bottom - 2.5f))
        }

        drawRtlText(canvas, awardList.jamiahNameUrdu.ifBlank { "جامعہ محمدیہ بدریہ" }, 94f, if (isFirstPage) 25f else 24f, (w - 190f).toInt(), if (isFirstPage) 26f else 21f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "امتحانی ایوارڈ لسٹ — ${awardList.examTitleUrdu}", 94f, if (isFirstPage) 71f else 59f, (w - 190f).toInt(), if (isFirstPage) 11.5f else 10.5f, COLOR_SKY, urduTf, Layout.Alignment.ALIGN_CENTER, false)
        drawRtlText(canvas, "علم، عمل، اصلاح", w - 106f, headerRect.centerY() - 7f, 78, 10f, 0xFFFDE68A.toInt(), arabicTf, Layout.Alignment.ALIGN_CENTER, false)

        var cursorY = headerRect.bottom + 8f
        if (isFirstPage) {
            val metaRect = RectF(24f, cursorY, w - 24f, cursorY + 26f)
            canvas.drawRoundRect(metaRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_PALE })
            canvas.drawRoundRect(metaRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BLUE; style = Paint.Style.STROKE; strokeWidth = 0.7f })
            val metaStr = "مضمون: ${awardList.subjectNameUrdu.ifBlank { "مجموعی نتائج" }}   |   تعلیمی سال: ${awardList.academicSession}   |   ترتیب: رول نمبر   |   کل طلباء: ${awardList.entries.size}"
            drawRtlText(canvas, metaStr, 30f, cursorY + 4.5f, (w - 60f).toInt(), 9.6f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)
            cursorY += 34f
        }

        // RTL Table Columns (Right to Left — NO class column):
        // نمبر | رول نمبر | طالب علم کا نام | حاصل | کل | فیصد | پوزیشن | گریڈ
        val tLeft = 24f
        val tRight = w - 24f
        val tW = tRight - tLeft // 547 pt

        val colSrW = 34f
        val colRollW = 72f
        val colNameW = 185f
        val colObtW = 54f
        val colMaxW = 50f
        val colPctW = 54f
        val colPosW = 58f
        val colGradeW = tW - (colSrW + colRollW + colNameW + colObtW + colMaxW + colPctW + colPosW) // 40 pt

        val xGrade = tLeft
        val xPos = xGrade + colGradeW
        val xPct = xPos + colPosW
        val xMax = xPct + colPctW
        val xObt = xMax + colMaxW
        val xName = xObt + colObtW
        val xRoll = xName + colNameW
        val xSr = xRoll + colRollW
        val dividers = listOf(xPos, xPct, xMax, xObt, xName, xRoll, xSr)

        val thH = 28f
        val thRect = RectF(tLeft, cursorY, tRight, cursorY + thH)
        canvas.drawRect(thRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BLUE })
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.6f }
        canvas.drawRect(thRect, stroke)
        dividers.forEach { dx -> canvas.drawLine(dx, cursorY, dx, cursorY + thH, stroke) }

        drawRtlText(canvas, "نمبر", xSr + 1f, cursorY + 4.5f, (colSrW - 2f).toInt(), 9.8f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "رول نمبر", xRoll + 2f, cursorY + 4.5f, (colRollW - 4f).toInt(), 9.8f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "طالب علم کا نام", xName + 2f, cursorY + 4.5f, (colNameW - 4f).toInt(), 9.8f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "حاصل", xObt + 2f, cursorY + 4.5f, (colObtW - 4f).toInt(), 9.8f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "کل", xMax + 2f, cursorY + 4.5f, (colMaxW - 4f).toInt(), 9.8f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "فیصد", xPct + 2f, cursorY + 4.5f, (colPctW - 4f).toInt(), 9.8f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "پوزیشن", xPos + 2f, cursorY + 4.5f, (colPosW - 4f).toInt(), 9.8f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawRtlText(canvas, "گریڈ", xGrade + 1f, cursorY + 4.5f, (colGradeW - 2f).toInt(), 9.8f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        cursorY += thH

        if (pageRows.isEmpty()) {
            val emptyRect = RectF(tLeft, cursorY, tRight, cursorY + 52f)
            canvas.drawRect(emptyRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT })
            canvas.drawRect(emptyRect, stroke)
            drawRtlText(canvas, "کوئی حقیقی طالب علم یا امتحانی نتیجہ موجود نہیں ہے۔", tLeft + 10f, cursorY + 15f, (tW - 20f).toInt(), 12f, COLOR_TEXT_MUTED, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        } else {
            var zebra = 0
            pageRows.forEach { item ->
                if (item is AwardListRowItem.StudentRow) {
                    val entry = item.entry
                    val rRect = RectF(tLeft, cursorY, tRight, cursorY + 26f)
                    if (zebra % 2 == 1) {
                        canvas.drawRect(rRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT })
                    }
                    canvas.drawRect(rRect, stroke)
                    dividers.forEach { dx -> canvas.drawLine(dx, cursorY, dx, cursorY + 26f, stroke) }

                    val base = cursorY + 16.5f
                    drawLatinCenter(canvas, "${item.serialNumber}", xSr, base, colSrW, 9.2f, COLOR_TEXT_DARK, latinTf, true)
                    drawLatinCenter(canvas, entry.rollNumber.ifBlank { "—" }, xRoll, base, colRollW, 9.2f, COLOR_NAVY, latinTf, true)
                    drawRtlText(canvas, entry.studentNameUrdu, xName + 4f, cursorY + 4f, (colNameW - 8f).toInt(), 9.6f, COLOR_TEXT_DARK, urduTf, Layout.Alignment.ALIGN_NORMAL, true)
                    drawLatinCenter(canvas, if (entry.hasResult) formatNum(entry.obtainedMarks) else "—", xObt, base, colObtW, 9.4f, COLOR_BLUE, latinTf, true)
                    drawLatinCenter(canvas, if (entry.hasResult && entry.maxMarks > 0) formatNum(entry.maxMarks) else "—", xMax, base, colMaxW, 9.1f, COLOR_TEXT_DARK, latinTf, false)
                    drawLatinCenter(canvas, if (entry.hasResult && entry.maxMarks > 0) String.format(Locale.US, "%.1f%%", entry.percentage) else "—", xPct, base, colPctW, 9.0f, COLOR_NAVY, latinTf, true)
                    drawRtlText(canvas, entry.positionLabel.ifBlank { "—" }, xPos + 2f, cursorY + 4.5f, (colPosW - 4f).toInt(), 8.6f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)
                    drawLatinCenter(canvas, entry.grade.ifBlank { "—" }, xGrade, base, colGradeW, 9.4f, COLOR_NAVY, latinTf, true)

                    cursorY += 26f
                    zebra++
                }
            }
        }

        // Signatures on the final page
        if (isLastPage) {
            val sigTop = 790f
            canvas.drawLine(36f, sigTop, 172f, sigTop, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY; strokeWidth = 0.9f })
            drawRtlText(canvas, "دستخطِ ممتحن", 36f, sigTop + 2f, 136, 9.5f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)

            canvas.drawLine(w / 2f - 68f, sigTop, w / 2f + 68f, sigTop, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY; strokeWidth = 0.9f })
            drawRtlText(canvas, "دستخطِ ناظم امتحانات", w / 2f - 68f, sigTop + 2f, 136, 9.5f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)

            canvas.drawLine(w - 172f, sigTop, w - 36f, sigTop, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY; strokeWidth = 0.9f })
            drawRtlText(canvas, "دستخطِ مہتمم", w - 172f, sigTop + 2f, 136, 9.5f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        }

        // Footer with clear pagination
        canvas.drawLine(24f, h - 26f, w - 24f, h - 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BORDER; strokeWidth = 0.6f })
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_TEXT_MUTED; textSize = 8.0f; typeface = latinTf; textAlign = Paint.Align.LEFT }
        canvas.drawText("Jamiah Muhammadia Badaria • Urdu Examination Award List", 28f, h - 15f, fp)
        drawRtlText(canvas, "صفحہ $pageNumber از $totalPages  |  Page $pageNumber of $totalPages", w - 186f, h - 24f, 162, 8.2f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_NORMAL, true)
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
            .setIncludePad(false)
            .setMaxLines(1)
            .build()
        canvas.save()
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
}

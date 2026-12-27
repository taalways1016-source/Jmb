package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import com.example.R
import com.example.data.model.DateSheetEntry
import com.example.data.model.DateSheetHelpers
import com.example.data.model.UrduDateSheet
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Generates official A4 RTL Urdu Date Sheets matching the blue & white
 * Jamiah Muhammadia Badaria examination schedule design:
 * - Royal blue outer ornamental frame with decorative Islamic corners
 * - Sharp unscaled official 1024x1024 logo on the left
 * - Centered Urdu title (جامعہ محمدیہ بدریہ) + motto (علم، عمل، اصلاح)
 * - Navy ribbon badge for exam title + sky-blue ribbon pill for شیڈول امتحانات
 * - Metadata row: جماعت | تعلیمی سال | امتحان کا وقت
 * - RTL table: شمار | مضمون | تاریخ امتحان | دن | وقت (multi-page paginated so NO subject is ever dropped!)
 * - 3 signature lines: دستخطِ ممتحن | دستخطِ ناظم امتحانات | دستخطِ مہتمم
 */
object UrduDateSheetPdfGenerator {
    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842

    private const val COLOR_NAVY = 0xFF062C6E.toInt()
    private const val COLOR_BLUE = 0xFF0B4EA2.toInt()
    private const val COLOR_SKY_FILL = 0xFFCFE8FF.toInt()
    private const val COLOR_SKY_BORDER = 0xFF1D6EC7.toInt()
    private const val COLOR_GOLD = 0xFFB88A1E.toInt()
    private const val COLOR_ROW_ALT = 0xFFF5F9FF.toInt()
    private const val COLOR_TEXT_DARK = 0xFF0F172A.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF475569.toInt()

    fun generateSinglePdfBytes(context: Context, sheet: UrduDateSheet): ByteArray =
        generateBulkPdfBytes(context, listOf(sheet))

    private data class MeasuredRow(
        val serial: Int,
        val entry: DateSheetEntry,
        val srH: Float,
        val subjUrduLayout: StaticLayout,
        val subjArabicLayout: StaticLayout?,
        val dateStr: String,
        val dayLayout: StaticLayout,
        val timeLayout: StaticLayout,
        val rowHeight: Float,
    )

    private data class PagePlan(
        val sheet: UrduDateSheet,
        val rows: List<MeasuredRow>,
        val isLastPageOfSheet: Boolean,
        val instrHeight: Float,
        val headerBottomY: Float,
        val tableHeaderH: Float,
    )

    fun generateBulkPdfBytes(context: Context, sheets: List<UrduDateSheet>): ByteArray {
        require(sheets.isNotEmpty()) { "At least one date sheet is required." }
        val urduTypeface = UrduDateSheetFontProvider.getUrduTypeface(context)
        val arabicTypeface = UrduDateSheetFontProvider.getArabicTypeface(context)
        val latinTypeface = UrduDateSheetFontProvider.getLatinTypeface(context)
        val logoBitmap = ImageUtils.loadOfficialLogoBitmap(context)
        val sigBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_principal_signature)
        }.getOrNull()

        val w = A4_WIDTH_PT.toFloat()
        val tableLeft = 32f
        val tableRight = w - 32f
        val tableW = tableRight - tableLeft
        val colSrW = 44f
        val colSubjW = 178f
        val colDateW = 98f
        val colDayW = 78f
        val colTimeW = tableW - (colSrW + colSubjW + colDateW + colDayW)
        val sigAreaTop = 736f

        val renderPages = mutableListOf<PagePlan>()

        sheets.forEach { sheet ->
            val sortedEntries = sheet.entries.sortedWith(compareBy({ it.dateIso }, { it.startTime }))
            val headerBottomY = measureHeaderBottomY(sheet, sortedEntries.firstOrNull(), urduTypeface, arabicTypeface, w)
            val thH = maxOf(
                measureRtlHeight("شمار", (colSrW - 6f).toInt(), 12.2f, urduTypeface, true),
                measureRtlHeight("مضمون", (colSubjW - 10f).toInt(), 12.2f, urduTypeface, true),
                measureRtlHeight("تاریخ امتحان", (colDateW - 8f).toInt(), 12.2f, urduTypeface, true),
                measureRtlHeight("دن", (colDayW - 8f).toInt(), 12.2f, urduTypeface, true),
                measureRtlHeight("وقت", (colTimeW - 8f).toInt(), 12.2f, urduTypeface, true),
            ) + 14f

            val instrText = sheet.instructionsUrdu.ifBlank { DateSheetHelpers.DEFAULT_INSTRUCTIONS_URDU }
            val instrLabelH = measureRtlHeight("ضروری ہدایات:", (w - 84f).toInt(), 10.0f, urduTypeface, true)
            val instrBodyH = measureRtlHeight(instrText, (w - 84f).toInt(), 9.0f, urduTypeface, false, lineSpacingExtra = 2.0f)
            val instrHeight = (instrLabelH + instrBodyH + 18f).coerceAtMost(220f)

            val measuredRows = sortedEntries.mapIndexed { idx, entry ->
                val subjLayout = buildRtlLayout(entry.subjectUrdu.ifBlank { "—" }, (colSubjW - 12f).toInt(), 11.4f, COLOR_TEXT_DARK, urduTypeface, Layout.Alignment.ALIGN_CENTER, true)
                val arabLayout = if (entry.subjectArabic.isNotBlank()) {
                    buildRtlLayout(entry.subjectArabic, (colSubjW - 12f).toInt(), 9.6f, COLOR_BLUE, arabicTypeface, Layout.Alignment.ALIGN_CENTER, false)
                } else null
                val dayName = entry.urduDayName.ifBlank { DateSheetHelpers.computeUrduDayName(entry.dateIso) }.ifBlank { "—" }
                val dayLayout = buildRtlLayout(dayName, (colDayW - 10f).toInt(), 10.8f, COLOR_NAVY, urduTypeface, Layout.Alignment.ALIGN_CENTER, true)
                val timeRange = "${DateSheetHelpers.formatUrduTime(entry.startTime)} تا ${DateSheetHelpers.formatUrduTime(entry.endTime)}"
                val timeLayout = buildRtlLayout(timeRange, (colTimeW - 10f).toInt(), 9.4f, COLOR_TEXT_DARK, urduTypeface, Layout.Alignment.ALIGN_CENTER, false)
                val subjTotalH = subjLayout.height + (arabLayout?.let { it.height + 2 } ?: 0)
                val contentH = maxOf(subjTotalH, dayLayout.height, timeLayout.height, 18)
                val rowH = maxOf(36f, contentH + 14f)
                MeasuredRow(
                    serial = idx + 1,
                    entry = entry,
                    srH = 18f,
                    subjUrduLayout = subjLayout,
                    subjArabicLayout = arabLayout,
                    dateStr = entry.dateIso,
                    dayLayout = dayLayout,
                    timeLayout = timeLayout,
                    rowHeight = rowH,
                )
            }

            if (measuredRows.isEmpty()) {
                renderPages += PagePlan(sheet, emptyList(), isLastPageOfSheet = true, instrHeight = instrHeight, headerBottomY = headerBottomY, tableHeaderH = thH)
            } else {
                var currentRows = mutableListOf<MeasuredRow>()
                var cursorY = headerBottomY + thH
                val maxTableBottomNoInstr = sigAreaTop - 16f
                measuredRows.forEach { mr ->
                    val available = maxTableBottomNoInstr - cursorY
                    if (currentRows.isNotEmpty() && mr.rowHeight > available) {
                        renderPages += PagePlan(sheet, currentRows, isLastPageOfSheet = false, instrHeight = instrHeight, headerBottomY = headerBottomY, tableHeaderH = thH)
                        currentRows = mutableListOf()
                        cursorY = headerBottomY + thH
                    }
                    currentRows += mr
                    cursorY += mr.rowHeight
                }
                // Check if instructions box fits on the last page; if not, push a clean continuation page for instructions + signatures
                if (cursorY + 12f + instrHeight > sigAreaTop - 6f && currentRows.isNotEmpty()) {
                    renderPages += PagePlan(sheet, currentRows, isLastPageOfSheet = false, instrHeight = instrHeight, headerBottomY = headerBottomY, tableHeaderH = thH)
                    renderPages += PagePlan(sheet, emptyList(), isLastPageOfSheet = true, instrHeight = instrHeight, headerBottomY = headerBottomY, tableHeaderH = thH)
                } else {
                    renderPages += PagePlan(sheet, currentRows, isLastPageOfSheet = true, instrHeight = instrHeight, headerBottomY = headerBottomY, tableHeaderH = thH)
                }
            }
        }

        val totalPages = renderPages.size
        val pdf = PdfDocument()
        try {
            renderPages.forEachIndexed { pageIdx, plan ->
                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIdx + 1).create()
                val page = pdf.startPage(pageInfo)
                drawDateSheetPage(
                    canvas = page.canvas,
                    plan = plan,
                    urduTf = urduTypeface,
                    arabicTf = arabicTypeface,
                    latinTf = latinTypeface,
                    logo = logoBitmap,
                    signature = if (plan.sheet.includePrincipalSignature) sigBitmap else null,
                    pageNumber = pageIdx + 1,
                    totalPages = totalPages,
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
            tmpFile = File(context.cacheDir, "ds_preview_${System.nanoTime()}.pdf")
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
        val cacheDir = File(context.cacheDir, "datesheets").apply { mkdirs() }
        val cacheFile = File(cacheDir, safeName)
        FileOutputStream(cacheFile).use { it.write(pdfBytes) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/JamiahBadaria/DateSheets")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create PDF download entry.")
            resolver.openOutputStream(uri)?.use { it.write(pdfBytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
        }
    }

    fun printDateSheetPdf(context: Context, jobName: String, pdfBytes: ByteArray): Result<Unit> = runCatching {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: throw IllegalStateException("Print service is unavailable on this device.")
        val cacheDir = File(context.cacheDir, "datesheets").apply { mkdirs() }
        val file = File(cacheDir, "print_datesheet_${System.nanoTime()}.pdf")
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

    private fun measureHeaderBottomY(
        sheet: UrduDateSheet,
        firstEntry: DateSheetEntry?,
        urduTf: Typeface,
        arabicTf: Typeface,
        w: Float,
    ): Float {
        val titleH = measureRtlHeight(sheet.jamiahNameUrdu.ifBlank { "جامعہ محمدیہ بدریہ" }, (w - 182f).toInt(), 31f, urduTf, true)
        val mottoH = measureRtlHeight("علم، عمل، اصلاح", 150, 14.5f, arabicTf, true)
        val examTitleH = measureRtlHeight(sheet.examTitleUrdu.ifBlank { sheet.examType.urduLabel }, 300, 18.0f, urduTf, true)
        val pillH = measureRtlHeight("شیڈول امتحانات", 210, 14.5f, urduTf, true)
        val timeSummary = firstEntry?.let {
            "${DateSheetHelpers.formatUrduTime(it.startTime)} تا ${DateSheetHelpers.formatUrduTime(it.endTime)}"
        } ?: "—"
        val classDisplay = buildString {
            append(sheet.className.ifBlank { "—" })
            if (sheet.section.isNotBlank()) append(" (${sheet.section})")
        }
        val metaH = maxOf(
            measureRtlHeight("جماعت: $classDisplay", 180, 11.4f, urduTf, true),
            measureRtlHeight("تعلیمی سال: ${sheet.academicSession}", 160, 11.4f, urduTf, true),
            measureRtlHeight("امتحان کا وقت: $timeSummary", 172, 10.6f, urduTf, true),
        )
        return 28f + titleH + 6f + mottoH + 8f + (examTitleH + 14f) + 8f + (pillH + 10f) + 10f + metaH + 12f
    }

    private fun drawDateSheetPage(
        canvas: Canvas,
        plan: PagePlan,
        urduTf: Typeface,
        arabicTf: Typeface,
        latinTf: Typeface,
        logo: Bitmap?,
        signature: Bitmap?,
        pageNumber: Int,
        totalPages: Int,
    ) {
        val sheet = plan.sheet
        val w = A4_WIDTH_PT.toFloat()
        val h = A4_HEIGHT_PT.toFloat()
        canvas.drawColor(Color.WHITE)

        // Outer royal-blue ornamental frame
        canvas.drawRoundRect(RectF(14f, 14f, w - 14f, h - 14f), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = COLOR_BLUE; strokeWidth = 2.6f
        })
        canvas.drawRoundRect(RectF(20f, 20f, w - 20f, h - 20f), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = COLOR_SKY_BORDER; strokeWidth = 1.0f
        })
        drawCornerFlourish(canvas, 22f, 22f, 1f, 1f)
        drawCornerFlourish(canvas, w - 22f, 22f, -1f, 1f)
        drawCornerFlourish(canvas, 22f, h - 22f, 1f, -1f)
        drawCornerFlourish(canvas, w - 22f, h - 22f, -1f, -1f)

        // Sharp Official Logo on the Left
        if (logo != null) {
            val logoRect = RectF(36f, 34f, 124f, 122f)
            canvas.drawRoundRect(logoRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            drawBitmapFit(canvas, logo, RectF(logoRect.left + 3f, logoRect.top + 3f, logoRect.right - 3f, logoRect.bottom - 3f))
        }

        // Dynamic vertically stacked header blocks (ZERO overlap even with tall Nastaleeq glyphs)
        var hy = 28f
        val titleLayout = buildRtlLayout(sheet.jamiahNameUrdu.ifBlank { "جامعہ محمدیہ بدریہ" }, (w - 182f).toInt(), 31f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        drawLayoutClipped(canvas, titleLayout, 134f, hy, (w - 182f), titleLayout.height.toFloat())
        hy += titleLayout.height + 6f

        val mottoLayout = buildRtlLayout("علم، عمل، اصلاح", 150, 14.5f, COLOR_BLUE, arabicTf, Layout.Alignment.ALIGN_CENTER, true)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BLUE; strokeWidth = 1.4f }
        val mottoCenterY = hy + mottoLayout.height / 2f
        canvas.drawLine(146f, mottoCenterY, 250f, mottoCenterY, linePaint)
        canvas.drawLine(414f, mottoCenterY, w - 42f, mottoCenterY, linePaint)
        drawLayoutClipped(canvas, mottoLayout, 257f, hy, 150f, mottoLayout.height.toFloat())
        hy += mottoLayout.height + 8f

        val examTitleLayout = buildRtlLayout(sheet.examTitleUrdu.ifBlank { sheet.examType.urduLabel }, 300, 18.0f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        val ribbonH = examTitleLayout.height + 14f
        val examRibbon = RectF(168f, hy, 496f, hy + ribbonH)
        canvas.drawRoundRect(examRibbon, ribbonH / 2f, ribbonH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY })
        canvas.drawRoundRect(RectF(examRibbon.left + 3f, examRibbon.top + 3f, examRibbon.right - 3f, examRibbon.bottom - 3f), (ribbonH - 6f) / 2f, (ribbonH - 6f) / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 0.8f
        })
        drawLayoutClipped(canvas, examTitleLayout, examRibbon.left + 14f, examRibbon.top + 7f, examRibbon.width() - 28f, examTitleLayout.height.toFloat())
        hy += ribbonH + 8f

        val pillLayout = buildRtlLayout("شیڈول امتحانات", 210, 14.5f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        val pillH = pillLayout.height + 10f
        val pillRect = RectF(216f, hy, 448f, hy + pillH)
        canvas.drawLine(146f, pillRect.centerY(), pillRect.left - 8f, pillRect.centerY(), linePaint)
        canvas.drawLine(pillRect.right + 8f, pillRect.centerY(), w - 42f, pillRect.centerY(), linePaint)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SKY_FILL })
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SKY_BORDER; style = Paint.Style.STROKE; strokeWidth = 1.2f })
        drawLayoutClipped(canvas, pillLayout, pillRect.left + 11f, pillRect.top + 5f, pillRect.width() - 22f, pillLayout.height.toFloat())
        hy += pillH + 10f

        // Metadata row with measured dynamic height
        val timeSummary = plan.rows.firstOrNull()?.entry?.let {
            "${DateSheetHelpers.formatUrduTime(it.startTime)} تا ${DateSheetHelpers.formatUrduTime(it.endTime)}"
        } ?: "—"
        val classDisplay = buildString {
            append(sheet.className.ifBlank { "—" })
            if (sheet.section.isNotBlank()) append(" (${sheet.section})")
        }
        val mClassL = buildRtlLayout("جماعت: $classDisplay", 180, 11.4f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_NORMAL, true)
        val mSessL = buildRtlLayout("تعلیمی سال: ${sheet.academicSession}", 160, 11.4f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)
        val mTimeL = buildRtlLayout("امتحان کا وقت: $timeSummary", 172, 10.6f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_NORMAL, true)
        val metaRowH = maxOf(mClassL.height, mSessL.height, mTimeL.height).toFloat()
        drawLayoutClipped(canvas, mClassL, 380f, hy + (metaRowH - mClassL.height) / 2f, 180f, mClassL.height.toFloat())
        drawLayoutClipped(canvas, mSessL, 212f, hy + (metaRowH - mSessL.height) / 2f, 160f, mSessL.height.toFloat())
        drawLayoutClipped(canvas, mTimeL, 34f, hy + (metaRowH - mTimeL.height) / 2f, 172f, mTimeL.height.toFloat())
        hy += metaRowH + 5f
        canvas.drawLine(34f, hy, w - 34f, hy, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SKY_BORDER; strokeWidth = 0.8f })
        hy += 7f

        // RTL Table: شمار | مضمون | تاریخ امتحان | دن | وقت
        var cursorY = hy
        val tableLeft = 32f
        val tableRight = w - 32f
        val tableW = tableRight - tableLeft

        val colSrW = 44f
        val colSubjW = 178f
        val colDateW = 98f
        val colDayW = 78f
        val colTimeW = tableW - (colSrW + colSubjW + colDateW + colDayW)

        val xTime = tableLeft
        val xDay = xTime + colTimeW
        val xDate = xDay + colDayW
        val xSubj = xDate + colDateW
        val xSr = xSubj + colSubjW
        val dividers = listOf(xDay, xDate, xSubj, xSr)

        val cellStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BLUE; style = Paint.Style.STROKE; strokeWidth = 1.0f }
        if (plan.rows.isNotEmpty() || !plan.isLastPageOfSheet) {
            val thH = plan.tableHeaderH
            val thRect = RectF(tableLeft, cursorY, tableRight, cursorY + thH)
            canvas.drawRect(thRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY })
            canvas.drawRect(thRect, cellStroke)
            dividers.forEach { dx -> canvas.drawLine(dx, cursorY, dx, cursorY + thH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 0.9f }) }

            val hSr = buildRtlLayout("شمار", (colSrW - 6f).toInt(), 12.2f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
            val hSubj = buildRtlLayout("مضمون", (colSubjW - 10f).toInt(), 12.2f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
            val hDate = buildRtlLayout("تاریخ امتحان", (colDateW - 8f).toInt(), 12.2f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
            val hDay = buildRtlLayout("دن", (colDayW - 8f).toInt(), 12.2f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)
            val hTime = buildRtlLayout("وقت", (colTimeW - 8f).toInt(), 12.2f, Color.WHITE, urduTf, Layout.Alignment.ALIGN_CENTER, true)

            drawLayoutClipped(canvas, hSr, xSr + 3f, cursorY + (thH - hSr.height) / 2f, colSrW - 6f, thH)
            drawLayoutClipped(canvas, hSubj, xSubj + 5f, cursorY + (thH - hSubj.height) / 2f, colSubjW - 10f, thH)
            drawLayoutClipped(canvas, hDate, xDate + 4f, cursorY + (thH - hDate.height) / 2f, colDateW - 8f, thH)
            drawLayoutClipped(canvas, hDay, xDay + 4f, cursorY + (thH - hDay.height) / 2f, colDayW - 8f, thH)
            drawLayoutClipped(canvas, hTime, xTime + 4f, cursorY + (thH - hTime.height) / 2f, colTimeW - 8f, thH)
            cursorY += thH

            plan.rows.forEachIndexed { idx, mr ->
                val rowH = mr.rowHeight
                val rRect = RectF(tableLeft, cursorY, tableRight, cursorY + rowH)
                if (idx % 2 == 1) canvas.drawRect(rRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT })
                canvas.drawRect(rRect, cellStroke)
                dividers.forEach { dx -> canvas.drawLine(dx, cursorY, dx, cursorY + rowH, cellStroke) }

                drawLatinCenter(canvas, "${mr.serial}", xSr, cursorY + rowH / 2f + 4f, colSrW, 11.2f, COLOR_NAVY, latinTf, true)

                val arabL = mr.subjArabicLayout
                if (arabL != null) {
                    val blockH = mr.subjUrduLayout.height + 2f + arabL.height
                    val startY = cursorY + (rowH - blockH) / 2f
                    drawLayoutClipped(canvas, mr.subjUrduLayout, xSubj + 6f, startY, colSubjW - 12f, mr.subjUrduLayout.height.toFloat())
                    drawLayoutClipped(canvas, arabL, xSubj + 6f, startY + mr.subjUrduLayout.height + 2f, colSubjW - 12f, arabL.height.toFloat())
                } else {
                    drawLayoutClipped(canvas, mr.subjUrduLayout, xSubj + 6f, cursorY + (rowH - mr.subjUrduLayout.height) / 2f, colSubjW - 12f, rowH)
                }

                drawLatinCenter(canvas, mr.dateStr, xDate, cursorY + rowH / 2f + 3.5f, colDateW, 10.2f, COLOR_TEXT_DARK, latinTf, true)
                drawLayoutClipped(canvas, mr.dayLayout, xDay + 5f, cursorY + (rowH - mr.dayLayout.height) / 2f, colDayW - 10f, rowH)
                drawLayoutClipped(canvas, mr.timeLayout, xTime + 5f, cursorY + (rowH - mr.timeLayout.height) / 2f, colTimeW - 10f, rowH)
                cursorY += rowH
            }
        }

        // Dynamic instructions box on the last page of each date sheet (never overlaps table or signatures!)
        val sigLineY = 776f
        if (plan.isLastPageOfSheet) {
            val instrText = sheet.instructionsUrdu.ifBlank { DateSheetHelpers.DEFAULT_INSTRUCTIONS_URDU }
            val instrLabelL = buildRtlLayout("ضروری ہدایات:", (w - 84f).toInt(), 10.0f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_NORMAL, true)
            val instrBodyL = buildRtlLayout(instrText, (w - 84f).toInt(), 9.0f, COLOR_TEXT_DARK, urduTf, Layout.Alignment.ALIGN_NORMAL, false, lineSpacingExtra = 2.0f)
            val boxH = (instrLabelL.height + instrBodyL.height + 18f).coerceAtMost(sigLineY - 52f - (cursorY + 10f)).coerceAtLeast(42f)
            val instrTop = maxOf(cursorY + 12f, sigLineY - 54f - boxH).coerceAtMost(sigLineY - 48f - boxH)
            val instrRect = RectF(32f, instrTop, w - 32f, instrTop + boxH)
            canvas.drawRoundRect(instrRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT })
            canvas.drawRoundRect(instrRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SKY_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.8f })
            drawLayoutClipped(canvas, instrLabelL, 42f, instrTop + 6f, w - 84f, instrLabelL.height.toFloat())
            drawLayoutClipped(canvas, instrBodyL, 42f, instrTop + 8f + instrLabelL.height, w - 84f, (boxH - instrLabelL.height - 14f).coerceAtLeast(16f))
        }

        // 3 Signature Lines
        if (signature != null) {
            drawBitmapFit(canvas, signature, RectF(66f, sigLineY - 38f, 168f, sigLineY - 2f))
        }
        val sigLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY; strokeWidth = 1.0f }
        canvas.drawLine(46f, sigLineY, 186f, sigLineY, sigLinePaint)
        drawRtlText(canvas, "دستخطِ مہتمم", 46f, sigLineY + 4f, 140, 11.0f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)

        canvas.drawLine(w / 2f - 70f, sigLineY, w / 2f + 70f, sigLineY, sigLinePaint)
        drawRtlText(canvas, "دستخطِ ناظم امتحانات", w / 2f - 70f, sigLineY + 4f, 140, 11.0f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)

        canvas.drawLine(w - 186f, sigLineY, w - 46f, sigLineY, sigLinePaint)
        drawRtlText(canvas, "دستخطِ ممتحن", w - 186f, sigLineY + 4f, 140, 10f, COLOR_NAVY, urduTf, Layout.Alignment.ALIGN_CENTER, true)

        // Bottom accent + page counter
        canvas.drawLine(90f, h - 30f, w - 90f, h - 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BLUE; strokeWidth = 1.0f })
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_TEXT_MUTED; textSize = 7.2f; typeface = latinTf; textAlign = Paint.Align.CENTER }
        canvas.drawText("Jamiah Muhammadia Badaria  •  Issue Date: ${sheet.issueDateIso.ifBlank { DateSheetHelpers.todayIso() }}  •  Page $pageNumber of $totalPages", w / 2f, h - 20f, fp)
    }

    private fun drawCornerFlourish(canvas: Canvas, cx: Float, cy: Float, sx: Float, sy: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BLUE
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
        }
        val path = Path().apply {
            moveTo(cx, cy + sy * 28f)
            quadTo(cx + sx * 12f, cy + sy * 12f, cx + sx * 28f, cy)
            moveTo(cx, cy + sy * 18f)
            quadTo(cx + sx * 10f, cy + sy * 10f, cx + sx * 18f, cy)
        }
        canvas.drawPath(path, p)
        canvas.drawCircle(cx + sx * 8f, cy + sy * 8f, 2.4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SKY_BORDER })
    }

    private fun buildRtlLayout(
        text: String,
        maxWidth: Int,
        textSize: Float,
        color: Int,
        typeface: Typeface,
        alignment: Layout.Alignment,
        isBold: Boolean,
        lineSpacingExtra: Float = 0f,
    ): StaticLayout {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = typeface
            this.isFakeBoldText = isBold
        }
        val safeW = maxWidth.coerceAtLeast(16)
        return StaticLayout.Builder.obtain(text.ifBlank { " " }, 0, text.ifBlank { " " }.length, tp, safeW)
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(lineSpacingExtra, 1.0f)
            .setIncludePad(true)
            .build()
    }

    private fun measureRtlHeight(
        text: String,
        maxWidth: Int,
        textSize: Float,
        typeface: Typeface,
        isBold: Boolean,
        lineSpacingExtra: Float = 0f,
    ): Float = buildRtlLayout(text, maxWidth, textSize, Color.BLACK, typeface, Layout.Alignment.ALIGN_CENTER, isBold, lineSpacingExtra).height.toFloat()

    private fun drawLayoutClipped(canvas: Canvas, layout: StaticLayout, x: Float, y: Float, clipW: Float, clipH: Float) {
        canvas.save()
        canvas.clipRect(x, y, x + clipW, y + clipH)
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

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
        lineSpacingExtra: Float = 0f,
    ) {
        if (text.isBlank() || maxWidth <= 8) return
        val layout = buildRtlLayout(text, maxWidth, textSize, color, typeface, alignment, isBold, lineSpacingExtra)
        drawLayoutClipped(canvas, layout, x, y, maxWidth.toFloat(), layout.height.toFloat())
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

package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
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
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.EidSkinPortalSummary
import com.example.data.model.EidSkinStudentSummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private data class PdfCollectionRow(
    val serialNumber: Int,
    val recordCode: String,
    val studentId: String,
    val studentName: String,
    val studentTotalSkins: Int,
    val studentPhotoBase64: String,
    val skinName: String,
    val skinPhotoBase64: String,
    val hasSkinRecord: Boolean,
    val quantity: Int = 1,
)

object EidSkinPdfReportGenerator {

    // Exact Jamiah Blue/Cyan & Clean White palette
    private val deepNavyBlue = Color.rgb(18, 59, 114)
    private val royalBlue = Color.rgb(29, 79, 145)
    private val primaryBlue = Color.rgb(36, 107, 206)
    private val brightBlue = Color.rgb(59, 130, 246)
    private val skyBlueAccent = Color.rgb(96, 165, 250)
    private val paleBlueFill = Color.rgb(234, 243, 255)
    private val paperWhite = Color.rgb(255, 255, 255)
    private val rowLight = Color.rgb(255, 255, 255)
    private val rowAlt = Color.rgb(245, 248, 252)
    private val darkInk = Color.rgb(23, 43, 77)
    private val mutedInk = Color.rgb(113, 128, 150)
    private val borderBlue = Color.rgb(226, 234, 243)

    private val isGeneratingReport = AtomicBoolean(false)

    fun generateAndShareCompleteReport(
        context: Context,
        instituteName: String,
        summary: EidSkinPortalSummary,
    ): Result<Uri> {
        if (!isGeneratingReport.compareAndSet(false, true)) {
            return Result.failure(IllegalStateException("PDF report generation is already in progress."))
        }
        var doc: PdfDocument? = null
        return try {
            doc = buildCompletePdfDocument(context, instituteName, summary)
            val fileName = "EidSkinReport_JMB_${System.currentTimeMillis()}.pdf"
            val uri = saveSinglePdfToStorage(context, doc, fileName)
            openOrSharePdf(context, uri, "Eid Skin Collection Report - $instituteName")
            Result.success(uri)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { doc?.close() }
            isGeneratingReport.set(false)
        }
    }

    fun buildCompletePdfDocument(
        context: Context,
        instituteName: String,
        summary: EidSkinPortalSummary,
    ): PdfDocument {
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842

        val nastaliqBold = loadUrduNastaliqBold(context)
        val naskhRegular = loadNaskhRegular(context)
        val naskhBold = Typeface.create(naskhRegular, Typeface.BOLD)
        val latinBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val logoBitmap = ImageUtils.loadOfficialLogoBitmap(context)
        val sigBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_principal_signature)

        val studentPhotoCache = mutableMapOf<String, Bitmap?>()
        summary.studentSummaries.forEach { stuSum ->
            if (stuSum.resolvedPhotoBase64.isNotBlank() && !studentPhotoCache.containsKey(stuSum.student.id)) {
                studentPhotoCache[stuSum.student.id] = ImageUtils.decodeBase64Scaled(
                    stuSum.resolvedPhotoBase64,
                    maxDim = 180
                )
            }
        }

        val allRows = mutableListOf<PdfCollectionRow>()
        var recordCounter = 1
        var serialCounter = 1
        summary.studentSummaries.forEach { stuSum ->
            val displayStudentName = stuSum.resolvedUrduName.ifBlank {
                UrduNameHelper.resolveUrduStudentName(
                    urduName = "",
                    englishName = stuSum.student.name
                )
            }
            if (stuSum.records.isEmpty()) {
                allRows += PdfCollectionRow(
                    serialNumber = serialCounter++,
                    recordCode = "—",
                    studentId = stuSum.student.id,
                    studentName = displayStudentName,
                    studentTotalSkins = 0,
                    studentPhotoBase64 = stuSum.resolvedPhotoBase64,
                    skinName = "کوئی کھال درج نہیں (0)",
                    skinPhotoBase64 = "",
                    hasSkinRecord = false
                )
            } else {
                stuSum.records.forEach { rec ->
                    val code = String.format(Locale.US, "SK-%03d", recordCounter++)
                    val qty = rec.effectiveQuantity
                    val displaySkin = buildString {
                        append(rec.skinName)
                        if (qty != 1) append(" (x$qty)")
                        if (rec.entryDate.isNotBlank()) append(" • ${rec.entryDate}")
                    }
                    allRows += PdfCollectionRow(
                        serialNumber = serialCounter++,
                        recordCode = code,
                        studentId = stuSum.student.id,
                        studentName = displayStudentName,
                        studentTotalSkins = stuSum.skinCount,
                        studentPhotoBase64 = stuSum.resolvedPhotoBase64,
                        skinName = displaySkin,
                        skinPhotoBase64 = rec.photoBase64,
                        hasSkinRecord = true,
                        quantity = qty,
                    )
                }
            }
        }

        val anySkinPhotoPresent = allRows.any { it.skinPhotoBase64.isNotBlank() }
        val rowsPerPage = if (anySkinPhotoPresent) 10 else 13
        val rowChunks = if (allRows.isEmpty()) listOf(emptyList()) else allRows.chunked(rowsPerPage)

        val summaryRowsPerPage = 14
        val studentSummaryChunks = if (summary.studentSummaries.isNotEmpty()) {
            summary.studentSummaries.chunked(summaryRowsPerPage)
        } else {
            emptyList()
        }
        val totalPages = rowChunks.size + studentSummaryChunks.size

        try {
            rowChunks.forEachIndexed { pageIdx, pageRows ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas

                drawPageOrnamentalFrameAndHeader(
                    canvas = canvas,
                    instituteName = instituteName,
                    logoBitmap = logoBitmap,
                    nastaliqBold = nastaliqBold,
                    latinBold = latinBold,
                    sansBold = sansBold
                )
                drawKpiSummaryRow(
                    canvas = canvas,
                    summary = summary,
                    naskhBold = naskhBold,
                    sansBold = sansBold
                )

                val pageSkinCount = pageRows.filter { it.hasSkinRecord }.sumOf { it.quantity }
                val pageStudentCount = pageRows.map { it.studentName }.distinct().size

                drawCollectionTable(
                    canvas = canvas,
                    rows = pageRows,
                    showSkinPhotoColumn = anySkinPhotoPresent,
                    summary = summary,
                    studentPhotoCache = studentPhotoCache,
                    naskhRegular = naskhRegular,
                    naskhBold = naskhBold,
                    sansBold = sansBold
                )

                drawBottomSummaryAndFooter(
                    canvas = canvas,
                    pageStudentCount = pageStudentCount,
                    pageSkinCount = pageSkinCount,
                    grandTotalSkins = summary.totalCollectedSkins,
                    dateStr = dateStr,
                    pageNumber = pageIdx + 1,
                    totalPages = totalPages,
                    sigBitmap = sigBitmap,
                    naskhBold = naskhBold,
                    sansBold = sansBold
                )

                doc.finishPage(page)
            }

            studentSummaryChunks.forEachIndexed { sumIdx, stuChunk ->
                val pageNumber = rowChunks.size + sumIdx + 1
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas

                drawPageOrnamentalFrameAndHeader(
                    canvas = canvas,
                    instituteName = instituteName,
                    logoBitmap = logoBitmap,
                    nastaliqBold = nastaliqBold,
                    latinBold = latinBold,
                    sansBold = sansBold
                )
                drawKpiSummaryRow(
                    canvas = canvas,
                    summary = summary,
                    naskhBold = naskhBold,
                    sansBold = sansBold
                )

                drawStudentWiseSummaryTable(
                    canvas = canvas,
                    studentsChunk = stuChunk,
                    startIndex = sumIdx * summaryRowsPerPage,
                    studentPhotoCache = studentPhotoCache,
                    naskhRegular = naskhRegular,
                    naskhBold = naskhBold,
                    sansBold = sansBold
                )

                drawBottomSummaryAndFooter(
                    canvas = canvas,
                    pageStudentCount = stuChunk.size,
                    pageSkinCount = stuChunk.sumOf { it.skinCount },
                    grandTotalSkins = summary.totalCollectedSkins,
                    dateStr = dateStr,
                    pageNumber = pageNumber,
                    totalPages = totalPages,
                    sigBitmap = sigBitmap,
                    naskhBold = naskhBold,
                    sansBold = sansBold
                )

                doc.finishPage(page)
            }
        } finally {
            studentPhotoCache.values.forEach { it?.recycle() }
            logoBitmap?.recycle()
            sigBitmap?.recycle()
        }

        return doc
    }

    private fun drawPageOrnamentalFrameAndHeader(
        canvas: Canvas,
        instituteName: String,
        logoBitmap: Bitmap?,
        nastaliqBold: Typeface,
        latinBold: Typeface,
        sansBold: Typeface,
    ) {
        val pageW = 595f
        val pageH = 842f
        val margin = 10f

        canvas.drawColor(paperWhite)

        // Outer Deep Navy Frame
        canvas.drawRect(
            margin,
            margin,
            pageW - margin,
            pageH - margin,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = royalBlue
                style = Paint.Style.STROKE
                strokeWidth = 3.0f
            }
        )
        // Inner Cyan Accent Frame
        canvas.drawRect(
            margin + 4.5f,
            margin + 4.5f,
            pageW - margin - 4.5f,
            pageH - margin - 4.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = skyBlueAccent
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
        )

        drawCornerOrnament(canvas, margin, margin, 1f, 1f)
        drawCornerOrnament(canvas, pageW - margin, margin, -1f, 1f)
        drawCornerOrnament(canvas, margin, pageH - margin, 1f, -1f)
        drawCornerOrnament(canvas, pageW - margin, pageH - margin, -1f, -1f)

        drawHangingLantern(canvas, 56f, margin + 5f, 30f)
        drawHangingLantern(canvas, 84f, margin + 5f, 20f)
        drawHangingLantern(canvas, pageW - 56f, margin + 5f, 30f)
        drawHangingLantern(canvas, pageW - 84f, margin + 5f, 20f)

        // Centered Official Jamiah Crest with crisp rounded-corner clipping
        val crestSize = 60f
        val crestLeft = (pageW - crestSize) / 2f
        val crestTop = 14f
        val crestBox = RectF(crestLeft, crestTop, crestLeft + crestSize, crestTop + crestSize)
        canvas.drawRoundRect(
            crestBox,
            15f,
            15f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paperWhite }
        )
        if (logoBitmap != null) {
            val innerBox = RectF(crestBox.left + 3f, crestBox.top + 3f, crestBox.right - 3f, crestBox.bottom - 3f)
            drawBitmapProportionallyFitted(
                canvas = canvas,
                bitmap = logoBitmap,
                box = innerBox,
                cornerRadius = 12f,
                borderColor = skyBlueAccent,
                borderWidth = 1.2f
            )
        } else {
            canvas.drawRoundRect(
                crestBox,
                15f,
                15f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = skyBlueAccent
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                }
            )
        }

        drawTextBlock(
            canvas = canvas,
            text = "جامعہ محمدیہ بدریہ",
            rect = RectF(72f, 75f, pageW - 72f, 117f),
            paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepNavyBlue
                textSize = 27f
                typeface = nastaliqBold
            }
        )
        canvas.drawText(
            instituteName.ifBlank { "JAMIAH MUHAMMADIA BADARIA" }.uppercase(Locale.US),
            pageW / 2f,
            128.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryBlue
                textSize = 11.5f
                typeface = latinBold
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.06f
            }
        )

        // Blue/Cyan Pill Banner
        val bannerRect = RectF(56f, 134f, pageW - 56f, 184f)
        canvas.drawRoundRect(
            bannerRect,
            24f,
            24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    bannerRect.left,
                    bannerRect.top,
                    bannerRect.right,
                    bannerRect.bottom,
                    intArrayOf(deepNavyBlue, royalBlue, primaryBlue),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRoundRect(
            bannerRect,
            24f,
            24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = skyBlueAccent
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
            }
        )
        drawBannerRosette(canvas, bannerRect.left + 22f, bannerRect.centerY(), 11f)
        drawBannerRosette(canvas, bannerRect.right - 22f, bannerRect.centerY(), 11f)

        drawTextBlock(
            canvas = canvas,
            text = "عید کی کھالوں کا حساب",
            rect = RectF(bannerRect.left + 44f, bannerRect.top + 1f, bannerRect.right - 44f, bannerRect.top + 35f),
            paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 17.5f
                typeface = nastaliqBold
            }
        )
        canvas.drawText(
            "EID SKIN COLLECTION REPORT",
            pageW / 2f,
            bannerRect.bottom - 7f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = paleBlueFill
                textSize = 9.5f
                typeface = sansBold
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
            }
        )
    }

    private fun drawKpiSummaryRow(
        canvas: Canvas,
        summary: EidSkinPortalSummary,
        naskhBold: Typeface,
        sansBold: Typeface,
    ) {
        val leftMargin = 22f
        val rightMargin = 573f
        val gap = 8f
        val totalW = rightMargin - leftMargin
        val cardW = (totalW - gap * 3f) / 4f
        val topY = 192f
        val bottomY = 232f

        val kpis = listOf(
            "کل طلباء" to summary.totalStudents.toString(),
            "کل کھالیں" to summary.totalCollectedSkins.toString(),
            "رجسٹرڈ طلباء" to summary.registeredStudentsCount.toString(),
            "دستی شامل طلباء" to summary.manualStudentsCount.toString(),
        )

        kpis.forEachIndexed { idx, (label, value) ->
            val x1 = leftMargin + idx * (cardW + gap)
            val x2 = x1 + cardW
            val cardRect = RectF(x1, topY, x2, bottomY)
            val headerRect = RectF(x1, topY, x2, topY + 18f)
            val valueRect = RectF(x1, topY + 18f, x2, bottomY)

            canvas.drawRoundRect(
                cardRect,
                6f,
                6f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill }
            )
            canvas.drawRect(
                x1,
                topY + 18f,
                x2,
                bottomY - 4f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = royalBlue }
            )
            canvas.drawRoundRect(
                RectF(x1, topY + 16f, x2, bottomY),
                6f,
                6f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = royalBlue }
            )
            canvas.drawRoundRect(
                cardRect,
                6f,
                6f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = brightBlue
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f
                }
            )
            drawTextBlock(
                canvas = canvas,
                text = label,
                rect = headerRect,
                paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = deepNavyBlue
                    textSize = 9.5f
                    typeface = naskhBold
                }
            )
            drawTextBlock(
                canvas = canvas,
                text = value,
                rect = valueRect,
                paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 14f
                    typeface = sansBold
                }
            )
        }
    }

    private fun drawCollectionTable(
        canvas: Canvas,
        rows: List<PdfCollectionRow>,
        showSkinPhotoColumn: Boolean,
        summary: EidSkinPortalSummary,
        studentPhotoCache: Map<String, Bitmap?>,
        naskhRegular: Typeface,
        naskhBold: Typeface,
        sansBold: Typeface,
    ) {
        val left = 22f
        val right = 573f
        val tableTop = 240f
        val headerH = 26f
        val rowH = if (showSkinPhotoColumn) 44f else 36f

        // Column layout adapts cleanly depending on whether any skin photos exist
        val col1R: Float
        val col2R: Float
        val col3R: Float
        val col4R: Float
        val col5R: Float
        val headers: List<Triple<Float, Float, String>>

        if (showSkinPhotoColumn) {
            col1R = left + 66f        // Record ID
            col2R = col1R + 116f      // Skin Photo
            col3R = col2R + 120f      // Skin Name
            col4R = col3R + 68f       // Student Photo (expanded uniform block)
            col5R = right - 40f       // Student Name (Serial is right - 40..right)
            headers = listOf(
                Triple(left, col1R, "ریکارڈ نمبر"),
                Triple(col1R, col2R, "کھال کی تصویر"),
                Triple(col2R, col3R, "کھال کا نام"),
                Triple(col3R, col4R, "طالب علم کی تصویر"),
                Triple(col4R, col5R, "طالب علم کا نام"),
                Triple(col5R, right, "شمار نمبر"),
            )
        } else {
            col1R = left + 76f        // Record ID
            col2R = col1R             // Collapsed (no Skin Photo column)
            col3R = col1R + 180f      // Skin Name
            col4R = col3R + 72f       // Student Photo (expanded uniform block)
            col5R = right - 42f       // Student Name (Serial is right - 42..right)
            headers = listOf(
                Triple(left, col1R, "ریکارڈ نمبر"),
                Triple(col1R, col3R, "کھال کا نام"),
                Triple(col3R, col4R, "طالب علم کی تصویر"),
                Triple(col4R, col5R, "طالب علم کا نام"),
                Triple(col5R, right, "شمار نمبر"),
            )
        }

        val headerRect = RectF(left, tableTop, right, tableTop + headerH)
        canvas.drawRoundRect(
            headerRect,
            5f,
            5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue }
        )
        canvas.drawRect(left, tableTop + 14f, right, tableTop + headerH, Paint().apply { color = deepNavyBlue })

        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = naskhBold
        }
        headers.forEach { (cL, cR, title) ->
            drawTextBlock(canvas, title, RectF(cL + 2f, tableTop, cR - 2f, tableTop + headerH), thPaint)
        }

        val gridPaint = Paint().apply { color = skyBlueAccent.let { Color.rgb(191, 214, 242) }; strokeWidth = 0.85f }
        val cellBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 9.8f
            typeface = naskhBold
        }
        val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepNavyBlue
            textSize = 9.5f
            typeface = sansBold
        }
        val subCountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBlue
            textSize = 7.8f
            typeface = naskhBold
        }

        if (rows.isEmpty()) {
            val emptyRect = RectF(left, tableTop + headerH, right, tableTop + headerH + 64f)
            canvas.drawRect(emptyRect, Paint().apply { color = rowLight })
            canvas.drawRect(emptyRect, Paint().apply { color = brightBlue; style = Paint.Style.STROKE; strokeWidth = 1f })
            drawTextBlock(
                canvas,
                "ابھی کوئی ریکارڈ موجود نہیں ہے • No Eid skin records added yet",
                emptyRect,
                cellBoldPaint
            )
            return
        }

        var curY = tableTop + headerH

        // Header vertical dividers
        val headerDividers = if (showSkinPhotoColumn) {
            listOf(col1R, col2R, col3R, col4R, col5R)
        } else {
            listOf(col1R, col3R, col4R, col5R)
        }
        headerDividers.forEach { vx ->
            canvas.drawLine(vx, tableTop, vx, tableTop + headerH, gridPaint)
        }

        rows.forEachIndexed { idx, row ->
            val bg = if (idx % 2 == 0) rowLight else rowAlt
            canvas.drawRect(left, curY, right, curY + rowH, Paint().apply { color = bg })

            // Record Code
            drawTextBlock(
                canvas,
                row.recordCode,
                RectF(left + 2f, curY, col1R - 2f, curY + rowH),
                codePaint
            )

            // Skin Photo (strictly optional — hidden cleanly without any placeholder when absent)
            val skinBitmap = if (showSkinPhotoColumn && row.skinPhotoBase64.isNotBlank()) {
                ImageUtils.decodeBase64Scaled(row.skinPhotoBase64, maxDim = 320)
            } else null

            if (skinBitmap != null) {
                val skinPhotoBox = RectF(col1R + 6f, curY + 3f, col2R - 6f, curY + rowH - 3f)
                drawBitmapProportionallyFitted(
                    canvas = canvas,
                    bitmap = skinBitmap,
                    box = skinPhotoBox,
                    cornerRadius = 7f,
                    borderColor = brightBlue,
                    borderWidth = 0.8f
                )
                skinBitmap.recycle()

                drawTextBlock(
                    canvas,
                    row.skinName,
                    RectF(col2R + 4f, curY + 2f, col3R - 4f, curY + rowH - 2f),
                    cellBoldPaint
                )
            } else {
                // No skin photo: automatically merge across skin column(s) with no blank box or placeholder text
                drawTextBlock(
                    canvas,
                    row.skinName,
                    RectF(col1R + 6f, curY + 2f, col3R - 6f, curY + rowH - 2f),
                    cellBoldPaint
                )
            }

            // Student Profile Photo (expanded block with uniform aspect ratio across ALL students)
            val cellW = col4R - col3R
            val targetW = (cellW * 0.58f).coerceIn(28f, 36f)
            val targetH = (targetW * 1.18f).coerceAtMost(rowH - 4f)
            val cx = (col3R + col4R) / 2f
            val cy = curY + rowH / 2f
            val stuPhotoBox = RectF(cx - targetW / 2f, cy - targetH / 2f, cx + targetW / 2f, cy + targetH / 2f)

            val cachedStuBmp = studentPhotoCache[row.studentId]
                ?: if (row.studentPhotoBase64.isNotBlank()) {
                    ImageUtils.decodeBase64Scaled(row.studentPhotoBase64, maxDim = 200)
                } else null
            if (cachedStuBmp != null) {
                drawBitmapUniformCrop(
                    canvas = canvas,
                    bitmap = cachedStuBmp,
                    box = stuPhotoBox,
                    cornerRadius = 6.5f,
                    borderColor = brightBlue,
                    borderWidth = 0.9f
                )
                if (studentPhotoCache[row.studentId] == null) {
                    cachedStuBmp.recycle()
                }
            } else {
                drawStudentInitialsThumb(canvas, stuPhotoBox, row.studentName)
            }

            // Student Name + Total Skins
            drawTextBlock(
                canvas,
                row.studentName,
                RectF(col4R + 4f, curY + 2f, col5R - 4f, curY + rowH - 12f),
                cellBoldPaint
            )
            drawTextBlock(
                canvas,
                "کل کھالیں: ${row.studentTotalSkins}",
                RectF(col4R + 4f, curY + rowH - 13f, col5R - 4f, curY + rowH - 1f),
                subCountPaint
            )

            // Serial #
            drawTextBlock(
                canvas,
                row.serialNumber.toString(),
                RectF(col5R + 2f, curY, right - 2f, curY + rowH),
                cellBoldPaint
            )

            // Row vertical lines (omit col2R divider on rows without a skin photo so space merges cleanly)
            val rowDividers = if (skinBitmap != null) {
                listOf(col1R, col2R, col3R, col4R, col5R)
            } else {
                listOf(col1R, col3R, col4R, col5R)
            }
            rowDividers.forEach { vx ->
                canvas.drawLine(vx, curY, vx, curY + rowH, gridPaint)
            }

            curY += rowH
            canvas.drawLine(left, curY, right, curY, gridPaint)
        }

        // Outer table border
        canvas.drawRoundRect(
            RectF(left, tableTop, right, curY),
            5f,
            5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = royalBlue
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
        )
    }

    private fun drawStudentWiseSummaryTable(
        canvas: Canvas,
        studentsChunk: List<EidSkinStudentSummary>,
        startIndex: Int,
        studentPhotoCache: Map<String, Bitmap?>,
        naskhRegular: Typeface,
        naskhBold: Typeface,
        sansBold: Typeface,
    ) {
        val left = 22f
        val right = 573f
        val titleTop = 240f

        drawTextBlock(
            canvas,
            "طلباء وار مکمل حساب و خلاصہ  •  Student-Wise Collection Summary",
            RectF(left, titleTop, right, titleTop + 20f),
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepNavyBlue
                textSize = 11f
                typeface = naskhBold
            }
        )

        val tableTop = titleTop + 22f
        val headerH = 24f
        val rowH = 32f

        val col1R = left + 92f
        val col2R = col1R + 116f
        val col3R = col2R + 68f
        val col4R = right - 46f

        val headerRect = RectF(left, tableTop, right, tableTop + headerH)
        canvas.drawRoundRect(headerRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue })
        canvas.drawRect(left, tableTop + 12f, right, tableTop + headerH, Paint().apply { color = deepNavyBlue })

        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = naskhBold
        }
        drawTextBlock(canvas, "کل کھالیں", RectF(left, tableTop, col1R, tableTop + headerH), thPaint)
        drawTextBlock(canvas, "کیٹیگری / حیثیت", RectF(col1R, tableTop, col2R, tableTop + headerH), thPaint)
        drawTextBlock(canvas, "تصویر", RectF(col2R, tableTop, col3R, tableTop + headerH), thPaint)
        drawTextBlock(canvas, "طالب علم کا نام", RectF(col3R, tableTop, col4R, tableTop + headerH), thPaint)
        drawTextBlock(canvas, "شمار نمبر", RectF(col4R, tableTop, right, tableTop + headerH), thPaint)

        val gridPaint = Paint().apply { color = Color.rgb(191, 214, 242); strokeWidth = 0.85f }
        val cellBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 9.5f
            typeface = naskhBold
        }
        val cellRegPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 9f
            typeface = naskhRegular
        }
        val countPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepNavyBlue
            textSize = 10.5f
            typeface = sansBold
        }

        var curY = tableTop + headerH
        studentsChunk.forEachIndexed { idx, stuSum ->
            val bg = if (idx % 2 == 0) rowLight else rowAlt
            canvas.drawRect(left, curY, right, curY + rowH, Paint().apply { color = bg })

            drawTextBlock(canvas, "${stuSum.skinCount}", RectF(left, curY, col1R, curY + rowH), countPaint)
            val sourceLabel = if (stuSum.student.isRegisteredSource) "رجسٹرڈ (Registered)" else "دستی شامل (Manual)"
            drawTextBlock(canvas, sourceLabel, RectF(col1R + 3f, curY, col2R - 3f, curY + rowH), cellRegPaint)

            val cellW = col3R - col2R
            val targetW = (cellW * 0.52f).coerceIn(24f, 32f)
            val targetH = (targetW * 1.18f).coerceAtMost(rowH - 4f)
            val cx = (col2R + col3R) / 2f
            val cy = curY + rowH / 2f
            val photoBox = RectF(cx - targetW / 2f, cy - targetH / 2f, cx + targetW / 2f, cy + targetH / 2f)

            val bmp = studentPhotoCache[stuSum.student.id]
            if (bmp != null) {
                drawBitmapUniformCrop(
                    canvas = canvas,
                    bitmap = bmp,
                    box = photoBox,
                    cornerRadius = 6f,
                    borderColor = brightBlue,
                    borderWidth = 0.85f
                )
            } else {
                drawStudentInitialsThumb(canvas, photoBox, stuSum.student.name)
            }

            drawTextBlock(canvas, stuSum.student.name, RectF(col3R + 4f, curY, col4R - 4f, curY + rowH), cellBoldPaint)
            drawTextBlock(canvas, "${startIndex + idx + 1}", RectF(col4R, curY, right, curY + rowH), cellBoldPaint)

            curY += rowH
            canvas.drawLine(left, curY, right, curY, gridPaint)
        }

        listOf(col1R, col2R, col3R, col4R).forEach { vx ->
            canvas.drawLine(vx, tableTop, vx, curY, gridPaint)
        }
        canvas.drawRoundRect(
            RectF(left, tableTop, right, curY),
            5f,
            5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = royalBlue
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
        )
    }

    private fun drawBottomSummaryAndFooter(
        canvas: Canvas,
        pageStudentCount: Int,
        pageSkinCount: Int,
        grandTotalSkins: Int,
        dateStr: String,
        pageNumber: Int,
        totalPages: Int,
        sigBitmap: Bitmap?,
        naskhBold: Typeface,
        sansBold: Typeface,
    ) {
        val left = 22f
        val right = 573f
        val sumTop = 710f
        val sumHeadH = 20f
        val sumBodyH = 38f

        canvas.drawRoundRect(
            RectF(left, sumTop, right, sumTop + sumHeadH),
            6f,
            6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue }
        )
        canvas.drawRect(left, sumTop + 10f, right, sumTop + sumHeadH, Paint().apply { color = deepNavyBlue })
        drawTextBlock(
            canvas,
            "طلباء کی مجموعی تفصیلات",
            RectF(left, sumTop, right, sumTop + sumHeadH),
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 10.5f
                typeface = naskhBold
            }
        )

        val bodyTop = sumTop + sumHeadH
        val bodyBottom = bodyTop + sumBodyH
        canvas.drawRect(left, bodyTop, right, bodyBottom, Paint().apply { color = paleBlueFill })
        canvas.drawRect(
            left,
            bodyTop,
            right,
            bodyBottom,
            Paint().apply {
                color = brightBlue
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
        )
        val col1 = left + (right - left) / 3f
        val col2 = left + ((right - left) * 2f) / 3f
        val linePaint = Paint().apply { color = skyBlueAccent; strokeWidth = 1f }
        canvas.drawLine(left, bodyTop + 18f, right, bodyTop + 18f, linePaint)
        canvas.drawLine(col1, bodyTop, col1, bodyBottom, linePaint)
        canvas.drawLine(col2, bodyTop, col2, bodyBottom, linePaint)

        val sumLblPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepNavyBlue
            textSize = 9.5f
            typeface = naskhBold
        }
        val sumValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 13f
            typeface = sansBold
        }

        drawTextBlock(canvas, "مجموعی تعداد", RectF(left, bodyTop, col1, bodyTop + 18f), sumLblPaint)
        drawTextBlock(canvas, "اس صفحہ کی کھالیں", RectF(col1, bodyTop, col2, bodyTop + 18f), sumLblPaint)
        drawTextBlock(canvas, "اس صفحہ کے طلباء", RectF(col2, bodyTop, right, bodyTop + 18f), sumLblPaint)

        drawTextBlock(canvas, "$grandTotalSkins", RectF(left, bodyTop + 18f, col1, bodyBottom), sumValPaint)
        drawTextBlock(canvas, "$pageSkinCount", RectF(col1, bodyTop + 18f, col2, bodyBottom), sumValPaint)
        drawTextBlock(canvas, "$pageStudentCount", RectF(col2, bodyTop + 18f, right, bodyBottom), sumValPaint)

        val sigTop = 773f
        if (sigBitmap != null) {
            val sigW = 78f
            val sigH = sigW * (sigBitmap.height.toFloat() / sigBitmap.width.toFloat())
            val sigDst = RectF(46f, sigTop, 46f + sigW, sigTop + sigH.coerceAtMost(24f))
            canvas.drawBitmap(sigBitmap, Rect(0, 0, sigBitmap.width, sigBitmap.height), sigDst, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        canvas.drawLine(42f, 800f, 134f, 800f, Paint().apply { color = darkInk; strokeWidth = 1f })
        drawTextBlock(
            canvas,
            "مدیر انتظامی",
            RectF(42f, 801f, 134f, 822f),
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepNavyBlue
                textSize = 11f
                typeface = naskhBold
            }
        )

        drawOfficialCircularStamp(canvas, 297.5f, 797f, 27f, naskhBold)

        drawTextBlock(
            canvas,
            "تاریخ: $dateStr",
            RectF(412f, 774f, 558f, 796f),
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 10.5f
                typeface = naskhBold
            }
        )
        val pagePill = RectF(426f, 800f, 554f, 820f)
        canvas.drawRoundRect(pagePill, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = royalBlue })
        canvas.drawRoundRect(
            pagePill,
            10f,
            10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = skyBlueAccent
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
        )
        drawTextBlock(
            canvas,
            "صفحہ نمبر : $pageNumber / $totalPages",
            pagePill,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = naskhBold
            }
        )
    }

    private fun drawOfficialCircularStamp(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        urduBold: Typeface,
    ) {
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBlue
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        canvas.drawCircle(cx, cy, radius, ringPaint)
        canvas.drawCircle(cx, cy, radius - 4f, Paint(ringPaint).apply { strokeWidth = 0.8f })

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepNavyBlue
            textSize = 6.8f
            typeface = urduBold
        }
        drawTextBlock(
            canvas,
            "جامعہ محمدیہ بدریہ",
            RectF(cx - radius + 4f, cy - 14f, cx + radius - 4f, cy - 1f),
            textPaint
        )
        drawTextBlock(
            canvas,
            "علم • عمل • اصلاح",
            RectF(cx - radius + 4f, cy + 1f, cx + radius - 4f, cy + 14f),
            textPaint
        )
    }

    private fun drawCornerOrnament(
        canvas: Canvas,
        cornerX: Float,
        cornerY: Float,
        dirX: Float,
        dirY: Float,
    ) {
        val size = 46f
        val cornerPath = Path().apply {
            moveTo(cornerX, cornerY)
            lineTo(cornerX + dirX * size, cornerY)
            quadTo(
                cornerX + dirX * size * 0.42f,
                cornerY + dirY * size * 0.42f,
                cornerX,
                cornerY + dirY * size
            )
            close()
        }
        canvas.drawPath(cornerPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = royalBlue })
        canvas.drawPath(
            cornerPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = skyBlueAccent
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
        )
        canvas.drawCircle(
            cornerX + dirX * 14f,
            cornerY + dirY * 14f,
            4.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill }
        )
    }

    private fun drawHangingLantern(canvas: Canvas, cx: Float, topY: Float, chainLen: Float) {
        val ropePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBlue
            strokeWidth = 1.1f
        }
        canvas.drawLine(cx, topY, cx, topY + chainLen, ropePaint)

        val bodyTop = topY + chainLen
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = royalBlue }
        val innerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill }

        val domePath = Path().apply {
            moveTo(cx - 5f, bodyTop + 5f)
            lineTo(cx, bodyTop)
            lineTo(cx + 5f, bodyTop + 5f)
            lineTo(cx + 4f, bodyTop + 14f)
            lineTo(cx, bodyTop + 17f)
            lineTo(cx - 4f, bodyTop + 14f)
            close()
        }
        canvas.drawPath(domePath, bodyPaint)
        canvas.drawRect(cx - 2.3f, bodyTop + 6f, cx + 2.3f, bodyTop + 13f, innerGlow)
    }

    private fun drawBannerRosette(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue })
        canvas.drawCircle(
            cx,
            cy,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = skyBlueAccent
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
        )
        canvas.drawCircle(cx, cy, radius * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill })
    }

    /**
     * Fits [bitmap] proportionally inside [box] (preserving exact aspect ratio, never cropping or distorting),
     * pre-bakes anti-aliased rounded corners into an ARGB_8888 bitmap via BitmapShader so corners render cleanly
     * across all PDF engines/viewers, and draws a crisp matching rounded border.
     */
    internal fun drawBitmapProportionallyFitted(
        canvas: Canvas,
        bitmap: Bitmap,
        box: RectF,
        cornerRadius: Float,
        borderColor: Int = brightBlue,
        borderWidth: Float = 0.8f,
    ) {
        if (bitmap.width <= 0 || bitmap.height <= 0 || box.width() <= 0f || box.height() <= 0f) return
        val scale = minOf(box.width() / bitmap.width.toFloat(), box.height() / bitmap.height.toFloat())
        val drawW = bitmap.width * scale
        val drawH = bitmap.height * scale
        val dx = box.left + (box.width() - drawW) / 2f
        val dy = box.top + (box.height() - drawH) / 2f
        val dst = RectF(dx, dy, dx + drawW, dy + drawH)

        val clampedRadius = cornerRadius.coerceAtMost(minOf(drawW, drawH) * 0.25f)
        val bitmapRadiusPx = (clampedRadius / scale).coerceAtLeast(1f)
        val rounded = createRoundedBitmap(bitmap, bitmapRadiusPx)
        try {
            canvas.drawBitmap(
                rounded,
                Rect(0, 0, rounded.width, rounded.height),
                dst,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
        } finally {
            rounded.recycle()
        }

        if (borderWidth > 0f) {
            canvas.drawRoundRect(
                dst,
                clampedRadius,
                clampedRadius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderColor
                    style = Paint.Style.STROKE
                    strokeWidth = borderWidth
                }
            )
        }
    }

    internal fun createRoundedBitmap(source: Bitmap, cornerRadiusPx: Float): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val offscreen = Canvas(out)
        val shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.shader = shader
        }
        val r = cornerRadiusPx.coerceAtMost(minOf(w, h) / 2f)
        offscreen.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, paint)
        return out
    }

    internal fun drawBitmapUniformCrop(
        canvas: Canvas,
        bitmap: Bitmap,
        box: RectF,
        cornerRadius: Float,
        borderColor: Int = brightBlue,
        borderWidth: Float = 0.8f,
    ) {
        if (bitmap.width <= 0 || bitmap.height <= 0 || box.width() <= 0f || box.height() <= 0f) return
        val boxAspect = box.width() / box.height()
        val bmpAspect = bitmap.width.toFloat() / bitmap.height.toFloat()
        val srcRect = if (bmpAspect > boxAspect) {
            val srcW = (bitmap.height * boxAspect).toInt().coerceIn(1, bitmap.width)
            val left = (bitmap.width - srcW) / 2
            Rect(left, 0, left + srcW, bitmap.height)
        } else {
            val srcH = (bitmap.width / boxAspect).toInt().coerceIn(1, bitmap.height)
            val top = (bitmap.height - srcH) / 2
            Rect(0, top, bitmap.width, top + srcH)
        }
        val cropped = Bitmap.createBitmap(bitmap, srcRect.left, srcRect.top, srcRect.width(), srcRect.height())
        val rounded = createRoundedBitmap(cropped, cornerRadius)
        if (cropped !== bitmap) {
            cropped.recycle()
        }
        try {
            canvas.drawBitmap(
                rounded,
                Rect(0, 0, rounded.width, rounded.height),
                box,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
        } finally {
            rounded.recycle()
        }

        if (borderWidth > 0f) {
            canvas.drawRoundRect(
                box,
                cornerRadius,
                cornerRadius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderColor
                    style = Paint.Style.STROKE
                    strokeWidth = borderWidth
                }
            )
        }
    }

    private fun drawStudentInitialsThumb(canvas: Canvas, box: RectF, name: String) {
        val radius = (minOf(box.width(), box.height()) * 0.22f).coerceAtLeast(4f)
        canvas.drawRoundRect(box, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = royalBlue })
        canvas.drawRoundRect(
            box,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = skyBlueAccent
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
        )
        val initials = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "J" }
        canvas.drawText(
            initials,
            box.centerX(),
            box.centerY() + 3f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )
    }

    private fun drawTextBlock(
        canvas: Canvas,
        text: String,
        rect: RectF,
        paint: TextPaint,
    ) {
        if (text.isBlank()) return
        val widthInt = rect.width().toInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, widthInt)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setIncludePad(false)
            .setMaxLines(2)
            .build()
        canvas.save()
        val dy = rect.top + ((rect.height() - layout.height) / 2f).coerceAtLeast(0f)
        canvas.translate(rect.left, dy)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun loadUrduNastaliqBold(context: Context): Typeface =
        UrduDateSheetFontProvider.getUrduBoldTypeface(context)

    private fun loadNaskhRegular(context: Context): Typeface =
        UrduDateSheetFontProvider.getUrduTypeface(context)

    /**
     * Writes the PDF strictly ONCE to storage (MediaStore Downloads/JamiahBadaria on API Q+,
     * falling back to cacheDir/pdfs only if MediaStore insert/stream is unavailable).
     */
    private fun saveSinglePdfToStorage(
        context: Context,
        doc: PdfDocument,
        fileName: String,
    ): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/JamiahBadaria")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val downloadUri = runCatching {
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            }.getOrNull()

            if (downloadUri != null) {
                val wrote = runCatching {
                    val out = resolver.openOutputStream(downloadUri)
                        ?: throw IllegalStateException("Unable to open MediaStore output stream.")
                    out.use { doc.writeTo(it) }
                    val publish = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                    resolver.update(downloadUri, publish, null, null)
                }
                if (wrote.isSuccess) {
                    return downloadUri
                } else {
                    runCatching { resolver.delete(downloadUri, null, null) }
                }
            }
        }

        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val cacheFile = File(dir, fileName)
        FileOutputStream(cacheFile).use { out ->
            doc.writeTo(out)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )
    }

    private fun openOrSharePdf(context: Context, uri: Uri, title: String) {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            title
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (viewIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(viewIntent)
            } else {
                context.startActivity(chooser)
            }
        } catch (_: Exception) {
            context.startActivity(chooser)
        }
    }
}

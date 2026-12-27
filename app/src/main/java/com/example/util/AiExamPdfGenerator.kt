package com.example.util

import android.content.ContentValues
import android.content.Context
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
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.AiPaperEvaluationResult
import com.example.data.model.AnswerVerdict
import com.example.data.model.ExamLanguage
import com.example.data.model.QuestionType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object AiExamPdfGenerator {

    private val deepNavyBlue = Color.rgb(13, 44, 92)
    private val royalBlue = Color.rgb(27, 79, 160)
    private val primaryBlue = Color.rgb(36, 107, 206)
    private val skyBlueAccent = Color.rgb(96, 165, 250)
    private val goldAccent = Color.rgb(197, 155, 39)
    private val goldSoftFill = Color.rgb(253, 248, 232)
    private val paleBlueFill = Color.rgb(236, 244, 255)
    private val sectionTintStart = Color.rgb(224, 237, 255)
    private val sectionTintEnd = Color.rgb(203, 224, 253)
    private val darkInk = Color.rgb(20, 36, 66)
    private val mutedInk = Color.rgb(90, 106, 130)
    private val answerLineColor = Color.rgb(203, 213, 225)

    private val isExportLocked = AtomicBoolean(false)

    private inline fun <T> withSinglePdfLock(block: () -> T): Result<T> {
        if (!isExportLocked.compareAndSet(false, true)) {
            return Result.failure(IllegalStateException("PDF generation is already in progress."))
        }
        return try {
            Result.success(block())
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            isExportLocked.set(false)
        }
    }

    fun generateAndShareScannedPagesPdf(
        context: Context,
        pages: List<Bitmap>,
        title: String = "JamiahScan",
    ): Result<Uri> = withSinglePdfLock {
        require(pages.isNotEmpty()) { "No scanned pages to export." }
        val doc = buildScannedPagesPdfDocument(pages)
        val uri = try {
            val safe = title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Scan" }
            saveSinglePdfToStorage(context, doc, "${safe}_${System.currentTimeMillis()}.pdf")
        } finally {
            runCatching { doc.close() }
        }
        openOrSharePdf(context, uri, title)
        uri
    }

    fun buildScannedPagesPdfDocument(pages: List<Bitmap>): PdfDocument {
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val margin = 20f
        val box = RectF(margin, margin, pageW - margin, pageH - margin)

        pages.forEachIndexed { idx, bmp ->
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
            val page = doc.startPage(info)
            val c = page.canvas
            c.drawColor(Color.WHITE)
            EidSkinPdfReportGenerator.drawBitmapProportionallyFitted(
                canvas = c,
                bitmap = bmp,
                box = box,
                cornerRadius = 8f,
                borderColor = skyBlueAccent,
                borderWidth = 0.8f
            )
            doc.finishPage(page)
        }
        return doc
    }

    fun generateAndShareExamPaperPdf(
        context: Context,
        paper: AiGeneratedPaper,
    ): Result<Uri> = withSinglePdfLock {
        val doc = buildExamPaperPdfDocument(context, paper)
        val uri = try {
            val safeSub = paper.subjectName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Paper" }
            saveSinglePdfToStorage(context, doc, "ExamPaper_${safeSub}_${System.currentTimeMillis()}.pdf")
        } finally {
            runCatching { doc.close() }
        }
        openOrSharePdf(context, uri, "${paper.examTitle} - ${paper.subjectName}")
        uri
    }

    fun buildExamPaperPdfDocument(context: Context, paper: AiGeneratedPaper): PdfDocument {
        val isUrdu = paper.language == ExamLanguage.URDU
        val nastaliqBold = loadUrduNastaliqBold(context)
        val naskhRegular = loadNaskhRegular(context)
        val naskhBold = Typeface.create(naskhRegular, Typeface.BOLD)
        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val serifReg = Typeface.create(Typeface.SERIF, Typeface.NORMAL)

        val logoBmp = ImageUtils.loadOfficialLogoBitmap(context)
        val qrPayload = if (paper.includeQrCode) {
            "examId=${paper.paperId}|class=${paper.className}|subject=${paper.subjectName}|exam=${paper.examTitle}|marks=${paper.totalMarks}"
        } else ""
        val qrBmp = if (qrPayload.isNotBlank()) QrAndDocumentVisionHelper.generateQrCodeBitmap(qrPayload, 160) else null

        return try {
            // Pass 1: measure exact total page count cleanly without creating unneeded pages
            val totalPages = renderExamPaperPass(
                doc = null,
                paper = paper,
                logoBmp = logoBmp,
                qrBmp = qrBmp,
                totalPageCountKnown = 1,
                isUrdu = isUrdu,
                nastaliqBold = nastaliqBold,
                naskhRegular = naskhRegular,
                naskhBold = naskhBold,
                serifBold = serifBold,
                serifReg = serifReg
            ).coerceAtLeast(1)

            // Pass 2: render real multi-page A4 PdfDocument with exact "Page X of Y" footers
            val doc = PdfDocument()
            renderExamPaperPass(
                doc = doc,
                paper = paper,
                logoBmp = logoBmp,
                qrBmp = qrBmp,
                totalPageCountKnown = totalPages,
                isUrdu = isUrdu,
                nastaliqBold = nastaliqBold,
                naskhRegular = naskhRegular,
                naskhBold = naskhBold,
                serifBold = serifBold,
                serifReg = serifReg
            )
            doc
        } finally {
            logoBmp?.recycle()
            qrBmp?.recycle()
        }
    }

    private fun renderExamPaperPass(
        doc: PdfDocument?,
        paper: AiGeneratedPaper,
        logoBmp: Bitmap?,
        qrBmp: Bitmap?,
        totalPageCountKnown: Int,
        isUrdu: Boolean,
        nastaliqBold: Typeface,
        naskhRegular: Typeface,
        naskhBold: Typeface,
        serifBold: Typeface,
        serifReg: Typeface,
    ): Int {
        val pageW = 595
        val pageH = 842
        val dummyBmp = if (doc == null) Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888) else null
        val dummyCanvas = dummyBmp?.let { Canvas(it) }

        var pageNum = 1
        var currentPage: PdfDocument.Page? = doc?.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas: Canvas = currentPage?.canvas ?: dummyCanvas!!

        fun drawFrameAndContinueHeader(isContinuation: Boolean): Float {
            drawOrnamentalInstitutionalFrame(canvas, pageW.toFloat(), pageH.toFloat())
            return if (!isContinuation) {
                drawExamPaperHeader(
                    canvas = canvas,
                    paper = paper,
                    logoBmp = logoBmp,
                    isUrdu = isUrdu,
                    nastaliqBold = nastaliqBold,
                    naskhBold = naskhBold,
                    serifBold = serifBold,
                    serifReg = serifReg
                )
            } else {
                drawContinuationMiniHeader(canvas, paper, isUrdu, pageNum, totalPageCountKnown, naskhBold, serifBold)
            }
        }

        fun startFreshPage(): Float {
            drawExamPaperFooter(canvas, isUrdu, pageNum, totalPageCountKnown, nastaliqBold, serifBold, qrBmp)
            currentPage?.let { doc?.finishPage(it) }
            pageNum++
            currentPage = doc?.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = currentPage?.canvas ?: dummyCanvas!!
            return drawFrameAndContinueHeader(isContinuation = true)
        }

        val left = 30f
        val right = pageW - 30f
        val maxY = pageH - 64f

        try {
            var cursorY = drawFrameAndContinueHeader(isContinuation = false)

            // Instructions section
            if (paper.instructions.isNotEmpty()) {
                val instrPillW = 114f
                val instrPillRect = if (isUrdu) {
                    RectF(right - instrPillW, cursorY, right, cursorY + 20f)
                } else {
                    RectF(left, cursorY, left + instrPillW, cursorY + 20f)
                }
                canvas.drawRoundRect(instrPillRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue })
                val pillTxtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = if (isUrdu) 10.5f else 10f
                    typeface = if (isUrdu) naskhBold else serifBold
                }
                drawAlignedText(
                    canvas,
                    if (isUrdu) "ہدایات:" else "Instructions:",
                    instrPillRect,
                    pillTxtPaint,
                    Layout.Alignment.ALIGN_CENTER
                )
                cursorY += 23f

                val instrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = darkInk
                    textSize = if (isUrdu) 10.2f else 9.5f
                    typeface = if (isUrdu) naskhRegular else serifReg
                }
                paper.instructions.forEachIndexed { idx, ins ->
                    val lineText = "${idx + 1}.  $ins"
                    val layout = buildStaticLayout(
                        lineText,
                        instrPaint,
                        (right - left - 18f).toInt(),
                        if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                    )
                    if (cursorY + layout.height + 4f > maxY) {
                        cursorY = startFreshPage()
                    }
                    canvas.save()
                    canvas.translate(if (isUrdu) left + 4f else left + 12f, cursorY)
                    layout.draw(canvas)
                    canvas.restore()
                    cursorY += layout.height + 2.5f
                }
                cursorY += 6f
            }

            val secTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepNavyBlue
                textSize = if (isUrdu) 11.2f else 10.8f
                typeface = if (isUrdu) naskhBold else serifBold
            }
            val qPromptPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = if (isUrdu) 10.5f else 10f
                typeface = if (isUrdu) naskhBold else serifBold
            }
            val optPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = if (isUrdu) 9.8f else 9.5f
                typeface = if (isUrdu) naskhRegular else serifReg
            }

            fun drawSectionHeader(title: String) {
                if (cursorY + 38f > maxY) {
                    cursorY = startFreshPage()
                }
                val secRect = RectF(left, cursorY, right, cursorY + 23f)
                canvas.drawRoundRect(
                    secRect,
                    8f,
                    8f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            secRect.left, secRect.top, secRect.right, secRect.bottom,
                            sectionTintStart, sectionTintEnd, Shader.TileMode.CLAMP
                        )
                    }
                )
                canvas.drawRoundRect(
                    secRect,
                    8f,
                    8f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = goldAccent
                        style = Paint.Style.STROKE
                        strokeWidth = 0.9f
                    }
                )
                drawAlignedText(canvas, title, secRect, secTitlePaint, Layout.Alignment.ALIGN_CENTER)
                cursorY += 28f
            }

            var questionCounter = 1

            // Group cleanly by QuestionType in canonical section order
            QuestionType.entries.forEach { sectionType ->
                val sectionQuestions = paper.questions.filter { it.type == sectionType }
                if (sectionQuestions.isEmpty()) return@forEach

                val secMarks = sectionQuestions.sumOf { it.marks }
                val secTitle = if (isUrdu) {
                    "${sectionType.urduSectionTitle}  ($secMarks نمبر)"
                } else {
                    "${sectionType.englishSectionTitle}  ($secMarks Marks)"
                }
                drawSectionHeader(secTitle)

                when (sectionType) {
                    QuestionType.MCQ -> {
                        sectionQuestions.forEach { mcq ->
                            val qNum = questionCounter++
                            val qText = if (isUrdu) "سوال $qNum:  ${mcq.prompt}" else "Q.$qNum.  ${mcq.prompt}"
                            val marksTag = "(${mcq.marks})"
                            val textW = (right - left - 50f).toInt().coerceAtLeast(100)
                            val promptLayout = buildStaticLayout(
                                qText,
                                qPromptPaint,
                                textW,
                                if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                            )

                            val optionLabels = if (isUrdu) listOf("(الف)", "(ب)", "(ج)", "(د)") else listOf("(A)", "(B)", "(C)", "(D)")
                            val opts = mcq.options.take(4)
                            val useTwoCols = opts.any { it.length > 16 }
                            val optRowsHeight = if (opts.isEmpty()) 4f else if (useTwoCols) 40f else 21f

                            if (cursorY + promptLayout.height + optRowsHeight + 6f > maxY) {
                                cursorY = startFreshPage()
                            }

                            drawQuestionRowWithMarks(
                                canvas = canvas,
                                promptLayout = promptLayout,
                                marksTag = marksTag,
                                marksPaint = qPromptPaint,
                                left = left,
                                right = right,
                                topY = cursorY,
                                isUrdu = isUrdu
                            )
                            cursorY += promptLayout.height + 3f

                            if (opts.isNotEmpty()) {
                                if (useTwoCols) {
                                    val colW = (right - left - 26f) / 2f
                                    opts.forEachIndexed { oIdx, optText ->
                                        val col = oIdx % 2
                                        val row = oIdx / 2
                                        val lbl = optionLabels.getOrElse(oIdx) { "" }
                                        val cellX = if (isUrdu) {
                                            right - 14f - (col + 1) * colW
                                        } else {
                                            left + 16f + col * colW
                                        }
                                        val cellY = cursorY + row * 19f
                                        drawAlignedText(
                                            canvas,
                                            "$lbl $optText",
                                            RectF(cellX, cellY, cellX + colW, cellY + 17f),
                                            optPaint,
                                            if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                                        )
                                    }
                                    cursorY += ((opts.size + 1) / 2) * 19f + 3f
                                } else {
                                    val colW = (right - left - 24f) / 4f
                                    opts.forEachIndexed { oIdx, optText ->
                                        val lbl = optionLabels.getOrElse(oIdx) { "" }
                                        val cellX = if (isUrdu) {
                                            right - 14f - (oIdx + 1) * colW
                                        } else {
                                            left + 16f + oIdx * colW
                                        }
                                        drawAlignedText(
                                            canvas,
                                            "$lbl $optText",
                                            RectF(cellX, cursorY, cellX + colW, cursorY + 17f),
                                            optPaint,
                                            if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                                        )
                                    }
                                    cursorY += 20f
                                }
                            }
                        }
                    }

                    QuestionType.TRUE_FALSE -> {
                        sectionQuestions.forEach { tf ->
                            val qNum = questionCounter++
                            val qText = if (isUrdu) "سوال $qNum:  ${tf.prompt}" else "Q.$qNum.  ${tf.prompt}"
                            val marksTag = "(${tf.marks})"
                            val textW = (right - left - 165f).toInt().coerceAtLeast(100)
                            val layout = buildStaticLayout(
                                qText,
                                optPaint,
                                textW,
                                if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                            )
                            val rowH = layout.height.coerceAtLeast(18) + 6f
                            if (cursorY + rowH > maxY) {
                                cursorY = startFreshPage()
                            }
                            val tfChoice = if (isUrdu) "[  ] صحیح   [  ] غلط" else "[  ] True   [  ] False"
                            if (isUrdu) {
                                drawAlignedText(canvas, marksTag, RectF(left, cursorY, left + 36f, cursorY + rowH), qPromptPaint, Layout.Alignment.ALIGN_NORMAL)
                                drawAlignedText(canvas, tfChoice, RectF(left + 40f, cursorY, left + 150f, cursorY + rowH), optPaint, Layout.Alignment.ALIGN_CENTER)
                                canvas.save()
                                canvas.translate(left + 156f, cursorY)
                                layout.draw(canvas)
                                canvas.restore()
                            } else {
                                canvas.save()
                                canvas.translate(left + 6f, cursorY)
                                layout.draw(canvas)
                                canvas.restore()
                                drawAlignedText(canvas, tfChoice, RectF(right - 155f, cursorY, right - 44f, cursorY + rowH), optPaint, Layout.Alignment.ALIGN_CENTER)
                                drawAlignedText(canvas, marksTag, RectF(right - 40f, cursorY, right, cursorY + rowH), qPromptPaint, Layout.Alignment.ALIGN_OPPOSITE)
                            }
                            cursorY += rowH
                        }
                    }

                    QuestionType.FILL_BLANK, QuestionType.SHORT, QuestionType.LONG -> {
                        sectionQuestions.forEach { q ->
                            val qNum = questionCounter++
                            val prefix = if (isUrdu) "سوال $qNum:" else "Q.$qNum."
                            val marksTag = "(${q.marks})"
                            val textW = (right - left - 54f).toInt().coerceAtLeast(100)
                            val layout = buildStaticLayout(
                                "$prefix  ${q.prompt}",
                                optPaint,
                                textW,
                                if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                            )
                            val linesCount = if (paper.includeAnswerSpaces) q.expectedAnswerLines.coerceIn(0, 8) else 0
                            val linesBlockH = if (linesCount > 0) linesCount * 16f + 6f else 0f

                            if (cursorY + layout.height + linesBlockH + 8f > maxY) {
                                cursorY = startFreshPage()
                            }
                            drawQuestionRowWithMarks(
                                canvas = canvas,
                                promptLayout = layout,
                                marksTag = marksTag,
                                marksPaint = qPromptPaint,
                                left = left,
                                right = right,
                                topY = cursorY,
                                isUrdu = isUrdu
                            )
                            cursorY += layout.height + 5f

                            if (linesCount > 0) {
                                val linePaint = Paint().apply {
                                    color = answerLineColor
                                    strokeWidth = 0.7f
                                }
                                repeat(linesCount) {
                                    cursorY += 15f
                                    if (cursorY < maxY) {
                                        canvas.drawLine(left + 12f, cursorY, right - 12f, cursorY, linePaint)
                                    }
                                }
                                cursorY += 6f
                            }
                        }
                    }
                }
                cursorY += 4f
            }

            drawExamPaperFooter(canvas, isUrdu, pageNum, totalPageCountKnown, nastaliqBold, serifBold, qrBmp)
            currentPage?.let { doc?.finishPage(it) }
            return pageNum
        } finally {
            dummyBmp?.recycle()
        }
    }

    private fun drawQuestionRowWithMarks(
        canvas: Canvas,
        promptLayout: StaticLayout,
        marksTag: String,
        marksPaint: TextPaint,
        left: Float,
        right: Float,
        topY: Float,
        isUrdu: Boolean,
    ) {
        if (isUrdu) {
            drawAlignedText(
                canvas,
                marksTag,
                RectF(left, topY, left + 42f, topY + promptLayout.height.coerceAtLeast(16)),
                marksPaint,
                Layout.Alignment.ALIGN_NORMAL
            )
            canvas.save()
            canvas.translate(left + 46f, topY)
            promptLayout.draw(canvas)
            canvas.restore()
        } else {
            canvas.save()
            canvas.translate(left + 6f, topY)
            promptLayout.draw(canvas)
            canvas.restore()
            drawAlignedText(
                canvas,
                marksTag,
                RectF(right - 42f, topY, right, topY + promptLayout.height.coerceAtLeast(16)),
                marksPaint,
                Layout.Alignment.ALIGN_OPPOSITE
            )
        }
    }

    private fun drawOrnamentalInstitutionalFrame(canvas: Canvas, pageW: Float, pageH: Float) {
        canvas.drawColor(Color.WHITE)
        val margin = 12f
        canvas.drawRect(
            margin,
            margin,
            pageW - margin,
            pageH - margin,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepNavyBlue
                style = Paint.Style.STROKE
                strokeWidth = 2.2f
            }
        )
        canvas.drawRect(
            margin + 4f,
            margin + 4f,
            pageW - margin - 4f,
            pageH - margin - 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = goldAccent
                style = Paint.Style.STROKE
                strokeWidth = 1.0f
            }
        )
        drawCornerFlourish(canvas, margin + 2f, margin + 2f, 1f, 1f)
        drawCornerFlourish(canvas, pageW - margin - 2f, margin + 2f, -1f, 1f)
        drawCornerFlourish(canvas, margin + 2f, pageH - margin - 2f, 1f, -1f)
        drawCornerFlourish(canvas, pageW - margin - 2f, pageH - margin - 2f, -1f, -1f)
    }

    private fun drawCornerFlourish(canvas: Canvas, cx: Float, cy: Float, dx: Float, dy: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepNavyBlue
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val path = Path().apply {
            moveTo(cx, cy)
            lineTo(cx + dx * 28f, cy)
            quadTo(cx + dx * 14f, cy + dy * 9f, cx + dx * 16f, cy + dy * 16f)
            quadTo(cx + dx * 9f, cy + dy * 14f, cx, cy + dy * 28f)
            close()
        }
        canvas.drawPath(path, paint)
        canvas.drawCircle(cx + dx * 9f, cy + dy * 9f, 2.8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldAccent })
    }

    private fun drawContinuationMiniHeader(
        canvas: Canvas,
        paper: AiGeneratedPaper,
        isUrdu: Boolean,
        pageNum: Int,
        totalPages: Int,
        naskhBold: Typeface,
        serifBold: Typeface,
    ): Float {
        val pageW = 595f
        val left = 30f
        val right = pageW - 30f
        val bar = RectF(left, 24f, right, 46f)
        canvas.drawRoundRect(bar, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill })
        canvas.drawRoundRect(bar, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldAccent; style = Paint.Style.STROKE; strokeWidth = 0.8f })
        val title = if (isUrdu) {
            "${paper.urduInstituteName} • ${paper.subjectName} (${paper.className}) — صفحہ $pageNum از $totalPages"
        } else {
            "${paper.instituteName} • ${paper.subjectName} (${paper.className}) — Page $pageNum of $totalPages"
        }
        drawAlignedText(
            canvas,
            title,
            bar,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepNavyBlue
                textSize = 9.8f
                typeface = if (isUrdu) naskhBold else serifBold
            },
            Layout.Alignment.ALIGN_CENTER
        )
        return 56f
    }

    private fun drawExamPaperHeader(
        canvas: Canvas,
        paper: AiGeneratedPaper,
        logoBmp: Bitmap?,
        isUrdu: Boolean,
        nastaliqBold: Typeface,
        naskhBold: Typeface,
        serifBold: Typeface,
        serifReg: Typeface,
    ): Float {
        val pageW = 595f
        val left = 30f
        val right = pageW - 30f

        if (logoBmp != null) {
            EidSkinPdfReportGenerator.drawBitmapProportionallyFitted(
                canvas = canvas,
                bitmap = logoBmp,
                box = RectF(left + 4f, 22f, left + 82f, 100f),
                cornerRadius = 12f,
                borderColor = goldAccent,
                borderWidth = 1.0f
            )
        }

        val titleAreaLeft = left + 90f
        val titleAreaRight = right - 6f

        if (isUrdu) {
            drawAlignedText(
                canvas,
                paper.urduInstituteName,
                RectF(titleAreaLeft, 14f, titleAreaRight, 55f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = deepNavyBlue
                    textSize = 28f
                    typeface = nastaliqBold
                },
                Layout.Alignment.ALIGN_CENTER
            )
            drawAlignedText(
                canvas,
                paper.motto,
                RectF(titleAreaLeft, 55f, titleAreaRight, 74f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = royalBlue
                    textSize = 12f
                    typeface = naskhBold
                },
                Layout.Alignment.ALIGN_CENTER
            )
        } else {
            drawAlignedText(
                canvas,
                paper.instituteName.uppercase(Locale.US),
                RectF(titleAreaLeft, 18f, titleAreaRight, 48f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = deepNavyBlue
                    textSize = 21f
                    typeface = serifBold
                },
                Layout.Alignment.ALIGN_CENTER
            )
            drawAlignedText(
                canvas,
                "${paper.englishSubtitle}  •  ${paper.motto}",
                RectF(titleAreaLeft, 48f, titleAreaRight, 70f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = royalBlue
                    textSize = 11.2f
                    typeface = naskhBold
                },
                Layout.Alignment.ALIGN_CENTER
            )
        }

        // Navy + Gold Exam Title Pill
        val pillRect = RectF(titleAreaLeft + 18f, 75f, titleAreaRight - 18f, 99f)
        canvas.drawRoundRect(
            pillRect,
            12f,
            12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    pillRect.left, pillRect.top, pillRect.right, pillRect.bottom,
                    deepNavyBlue, royalBlue, Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRoundRect(
            pillRect,
            12f,
            12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = goldAccent
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            }
        )
        drawAlignedText(
            canvas,
            paper.examTitle,
            pillRect,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11.8f
                typeface = if (isUrdu) naskhBold else serifBold
            },
            Layout.Alignment.ALIGN_CENTER
        )

        // Metadata Strip (Class & Subject | Date & Time | Total Marks)
        val metaTop = 108f
        val metaBot = 142f
        val metaRect = RectF(left, metaTop, right, metaBot)
        canvas.drawRoundRect(metaRect, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill })
        canvas.drawRoundRect(
            metaRect,
            9f,
            9f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = skyBlueAccent
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
        )
        val c1 = left + (right - left) * 0.38f
        val c2 = left + (right - left) * 0.72f
        val divPaint = Paint().apply { color = primaryBlue; strokeWidth = 0.9f }
        canvas.drawLine(c1, metaTop + 5f, c1, metaBot - 5f, divPaint)
        canvas.drawLine(c2, metaTop + 5f, c2, metaBot - 5f, divPaint)

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepNavyBlue
            textSize = if (isUrdu) 10f else 9.5f
            typeface = if (isUrdu) naskhBold else serifBold
        }

        if (isUrdu) {
            drawAlignedText(canvas, "کل نمبر: ${paper.totalMarks}", RectF(left, metaTop, c1, metaBot), metaPaint, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "وقت: ${paper.timeAllowed}\nتاریخ: ${paper.examDate}", RectF(c1, metaTop, c2, metaBot), metaPaint, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(
                canvas,
                "کلاس: ${paper.className}  •  مضمون: ${paper.subjectName}",
                RectF(c2, metaTop, right, metaBot),
                metaPaint,
                Layout.Alignment.ALIGN_CENTER
            )
        } else {
            drawAlignedText(
                canvas,
                "Class: ${paper.className}\nSubject: ${paper.subjectName}",
                RectF(left, metaTop, c1, metaBot),
                metaPaint,
                Layout.Alignment.ALIGN_CENTER
            )
            drawAlignedText(
                canvas,
                "Time: ${paper.timeAllowed}\nDate: ${paper.examDate}",
                RectF(c1, metaTop, c2, metaBot),
                metaPaint,
                Layout.Alignment.ALIGN_CENTER
            )
            drawAlignedText(canvas, "Total Marks: ${paper.totalMarks}", RectF(c2, metaTop, right, metaBot), metaPaint, Layout.Alignment.ALIGN_CENTER)
        }

        // Student Name & Roll Number Box
        val stuTop = 148f
        val stuBot = 174f
        val stuRect = RectF(left, stuTop, right, stuBot)
        canvas.drawRoundRect(stuRect, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldSoftFill })
        canvas.drawRoundRect(
            stuRect,
            7f,
            7f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = goldAccent
                style = Paint.Style.STROKE
                strokeWidth = 0.85f
            }
        )
        val stuPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = if (isUrdu) 10f else 9.5f
            typeface = if (isUrdu) naskhBold else serifReg
        }
        val studentFields = if (isUrdu) {
            "نام طالب علم: ________________________     رول نمبر: ______________     دستخط نگران: __________"
        } else {
            "Student Name: _________________________     Roll No: ______________     Invigilator Sign: _________"
        }
        drawAlignedText(canvas, studentFields, RectF(left + 8f, stuTop, right - 8f, stuBot), stuPaint, Layout.Alignment.ALIGN_CENTER)

        canvas.drawLine(left, 181f, right, 181f, Paint().apply { color = deepNavyBlue; strokeWidth = 1.3f })
        return 187f
    }

    private fun drawExamPaperFooter(
        canvas: Canvas,
        isUrdu: Boolean,
        pageNumber: Int,
        totalPages: Int,
        nastaliqBold: Typeface,
        serifBold: Typeface,
        qrBmp: Bitmap?,
    ) {
        val pageW = 595f
        val footerY = 800f
        val linePaint = Paint().apply { color = goldAccent; strokeWidth = 1.0f }
        canvas.drawLine(76f, footerY + 12f, 198f, footerY + 12f, linePaint)
        canvas.drawLine(pageW - 198f, footerY + 12f, pageW - 76f, footerY + 12f, linePaint)

        val greeting = if (isUrdu) "اللہ آپ کا حامی و ناصر ہو" else "Best of Luck"
        drawAlignedText(
            canvas,
            greeting,
            RectF(200f, footerY, pageW - 200f, footerY + 22f),
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepNavyBlue
                textSize = if (isUrdu) 12.5f else 12f
                typeface = if (isUrdu) nastaliqBold else serifBold
            },
            Layout.Alignment.ALIGN_CENTER
        )
        val pageLabel = if (isUrdu) "صفحہ $pageNumber / $totalPages" else "Page $pageNumber of $totalPages"
        canvas.drawText(
            pageLabel,
            pageW - 32f,
            footerY + 15f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 8.5f
                textAlign = Paint.Align.RIGHT
            }
        )
        if (qrBmp != null && pageNumber == 1) {
            EidSkinPdfReportGenerator.drawBitmapProportionallyFitted(
                canvas = canvas,
                bitmap = qrBmp,
                box = RectF(28f, footerY - 12f, 64f, footerY + 24f),
                cornerRadius = 5f,
                borderColor = skyBlueAccent,
                borderWidth = 0.8f
            )
        }
    }

    fun generateAndShareCheckedResultPdf(
        context: Context,
        evaluation: AiPaperEvaluationResult,
    ): Result<Uri> = withSinglePdfLock {
        val doc = buildCheckedResultPdfDocument(context, evaluation)
        val uri = try {
            val rollTag = evaluation.rollNumber.ifBlank { evaluation.studentName }
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .ifBlank { "Checked" }
            saveSinglePdfToStorage(context, doc, "CheckedResult_${rollTag}_${System.currentTimeMillis()}.pdf")
        } finally {
            runCatching { doc.close() }
        }
        openOrSharePdf(context, uri, "Checked Paper Result - ${evaluation.studentName.ifBlank { evaluation.rollNumber }}")
        uri
    }

    fun buildCheckedResultPdfDocument(context: Context, eval: AiPaperEvaluationResult): PdfDocument {
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val naskhRegular = loadNaskhRegular(context)
        val naskhBold = Typeface.create(naskhRegular, Typeface.BOLD)
        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val logoBmp = ImageUtils.loadOfficialLogoBitmap(context)
        val sigBmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_principal_signature)
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        try {
            drawOrnamentalInstitutionalFrame(canvas, pageW.toFloat(), pageH.toFloat())
            val left = 26f
            val right = pageW - 26f

            if (logoBmp != null) {
                EidSkinPdfReportGenerator.drawBitmapProportionallyFitted(
                    canvas = canvas,
                    bitmap = logoBmp,
                    box = RectF(left + 4f, 22f, left + 74f, 92f),
                    cornerRadius = 12f,
                    borderColor = goldAccent,
                    borderWidth = 1.0f
                )
            }
            drawAlignedText(
                canvas,
                "جامعہ محمدیہ بدریہ • JAMIAH MUHAMMADIA BADARIA",
                RectF(left + 80f, 16f, right, 46f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue; textSize = 17.5f; typeface = serifBold },
                Layout.Alignment.ALIGN_CENTER
            )
            drawAlignedText(
                canvas,
                "علم • عمل • اصلاح",
                RectF(left + 80f, 45f, right, 64f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = royalBlue; textSize = 12f; typeface = naskhBold },
                Layout.Alignment.ALIGN_CENTER
            )
            val pill = RectF(left + 100f, 68f, right - 20f, 94f)
            canvas.drawRoundRect(pill, 13f, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue })
            drawAlignedText(
                canvas,
                "COMPUTERIZED EXAMINATION RESULT SHEET",
                pill,
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 11.2f; typeface = sansBold },
                Layout.Alignment.ALIGN_CENTER
            )

            // Student & Score Summary Card
            val infoBox = RectF(left, 102f, right, 174f)
            canvas.drawRoundRect(infoBox, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill })
            canvas.drawRoundRect(
                infoBox, 10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldAccent; style = Paint.Style.STROKE; strokeWidth = 1.0f }
            )
            val infoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = darkInk; textSize = 9.8f; typeface = naskhBold }
            val line1 = "Student: ${eval.studentName.ifBlank { "—" }}   |   Roll No: ${eval.rollNumber.ifBlank { "—" }}   |   ID: ${eval.studentId.ifBlank { "—" }}"
            val line2 = "Exam: ${eval.examTitle.ifBlank { eval.examId.ifBlank { "—" } }}   |   Class: ${eval.className.ifBlank { "—" }}   |   Subject: ${eval.subjectName.ifBlank { "—" }}"
            val passFailStr = if (eval.isPassed) "PASS" else "FAIL"
            val line3 = "Total Score: ${formatNum(eval.totalApprovedMarks)} / ${formatNum(eval.totalMaxMarks)}  (${String.format(Locale.US, "%.1f%%", eval.percentage)})   •   Result: $passFailStr"
            val line4 = "HTR Confidence: ${eval.recognitionConfidencePercent}%   •   Verification: ${if (eval.approvedByTeacher) "Teacher Verified & Approved" else "Pending Teacher Sign-Off"}"

            drawAlignedText(canvas, line1, RectF(left + 10f, 106f, right - 10f, 122f), infoPaint, Layout.Alignment.ALIGN_NORMAL)
            drawAlignedText(canvas, line2, RectF(left + 10f, 122f, right - 10f, 138f), infoPaint, Layout.Alignment.ALIGN_NORMAL)
            drawAlignedText(
                canvas,
                line3,
                RectF(left + 10f, 138f, right - 10f, 155f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (eval.isPassed) Color.rgb(21, 128, 61) else Color.rgb(185, 28, 28); textSize = 10.2f; typeface = sansBold },
                Layout.Alignment.ALIGN_NORMAL
            )
            drawAlignedText(
                canvas,
                line4,
                RectF(left + 10f, 155f, right - 10f, 170f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue; textSize = 9.3f; typeface = sansBold },
                Layout.Alignment.ALIGN_NORMAL
            )

            // Question-wise Evaluation Table
            var y = 184f
            val hH = 24f
            val colQ = left + 34f
            val colAns = colQ + 146f
            val colVerdict = colAns + 76f
            val colMarks = colVerdict + 64f

            canvas.drawRoundRect(RectF(left, y, right, y + hH), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue })
            val thP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 9.2f; typeface = sansBold }
            drawAlignedText(canvas, "Q#", RectF(left, y, colQ, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Recognized Answer", RectF(colQ, y, colAns, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Status", RectF(colAns, y, colVerdict, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Marks", RectF(colVerdict, y, colMarks, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Confidence / Feedback", RectF(colMarks, y, right, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            y += hH

            val rowH = 42f
            val cellP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = darkInk; textSize = 8.4f; typeface = naskhRegular }
            val cellBP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue; textSize = 9.0f; typeface = naskhBold }
            val gridP = Paint().apply { color = Color.rgb(191, 214, 242); strokeWidth = 0.8f }

            eval.questionResults.take(11).forEachIndexed { idx, q ->
                val bg = if (idx % 2 == 0) Color.WHITE else Color.rgb(245, 248, 252)
                canvas.drawRect(left, y, right, y + rowH, Paint().apply { color = bg })
                drawAlignedText(canvas, "Q.${q.questionNumber}", RectF(left, y, colQ, y + rowH), cellBP, Layout.Alignment.ALIGN_CENTER)
                drawAlignedText(canvas, q.studentAnswerSummary.ifBlank { q.questionTitle }, RectF(colQ + 4f, y, colAns - 4f, y + rowH), cellP, Layout.Alignment.ALIGN_NORMAL)

                val vColor = when (q.verdict) {
                    AnswerVerdict.CORRECT -> Color.rgb(21, 128, 61)
                    AnswerVerdict.INCOMPLETE -> Color.rgb(217, 119, 6)
                    AnswerVerdict.INCORRECT -> Color.rgb(185, 28, 28)
                    AnswerVerdict.UNCERTAIN -> Color.rgb(180, 83, 9)
                }
                drawAlignedText(
                    canvas,
                    q.verdict.label,
                    RectF(colAns, y, colVerdict, y + rowH),
                    TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = vColor; textSize = 8.6f; typeface = sansBold },
                    Layout.Alignment.ALIGN_CENTER
                )
                drawAlignedText(
                    canvas,
                    "${formatNum(q.approvedMarks)} / ${formatNum(q.maxMarks)}",
                    RectF(colVerdict, y, colMarks, y + rowH),
                    cellBP,
                    Layout.Alignment.ALIGN_CENTER
                )
                val fbStr = "[${q.recognitionConfidenceLevel.label.substringBefore(' ')}] ${q.feedback}"
                drawAlignedText(canvas, fbStr, RectF(colMarks + 4f, y, right - 4f, y + rowH), cellP, Layout.Alignment.ALIGN_NORMAL)

                listOf(colQ, colAns, colVerdict, colMarks).forEach { vx ->
                    canvas.drawLine(vx, y, vx, y + rowH, gridP)
                }
                y += rowH
                canvas.drawLine(left, y, right, y, gridP)
            }

            // Overall Feedback
            val fbTop = (y + 10f).coerceAtMost(692f)
            val fbBox = RectF(left, fbTop, right, fbTop + 54f)
            canvas.drawRoundRect(fbBox, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill })
            drawAlignedText(
                canvas,
                "Summary: ${eval.overallFeedback.ifBlank { "Evaluated using deterministic rule-based criteria." }}",
                RectF(left + 10f, fbTop + 6f, right - 10f, fbTop + 48f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = darkInk; textSize = 9.0f; typeface = naskhRegular },
                Layout.Alignment.ALIGN_NORMAL
            )

            // Signature & Date footer
            if (sigBmp != null) {
                val sigW = 78f
                val sigH = (sigW * (sigBmp.height.toFloat() / sigBmp.width.toFloat())).coerceAtMost(24f)
                canvas.drawBitmap(sigBmp, Rect(0, 0, sigBmp.width, sigBmp.height), RectF(left + 14f, 766f, left + 14f + sigW, 766f + sigH), Paint(Paint.FILTER_BITMAP_FLAG))
            }
            canvas.drawLine(left + 10f, 794f, left + 120f, 794f, Paint().apply { color = darkInk; strokeWidth = 1f })
            drawAlignedText(canvas, "Examiner / Principal", RectF(left + 10f, 796f, left + 120f, 814f), cellBP, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Date: $dateStr", RectF(right - 150f, 788f, right - 10f, 812f), cellBP, Layout.Alignment.ALIGN_OPPOSITE)

            doc.finishPage(page)
        } finally {
            logoBmp?.recycle()
            sigBmp?.recycle()
        }
        return doc
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        widthPx: Int,
        alignment: Layout.Alignment,
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(1))
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setIncludePad(false)
            .build()
    }

    private fun drawAlignedText(
        canvas: Canvas,
        text: String,
        rect: RectF,
        paint: TextPaint,
        alignment: Layout.Alignment,
    ) {
        if (text.isBlank()) return
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, rect.width().toInt().coerceAtLeast(1))
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setIncludePad(false)
            .setMaxLines(3)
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

    private fun formatNum(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else String.format(Locale.US, "%.1f", v)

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
                    resolver.update(downloadUri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
                }
                if (wrote.isSuccess) return downloadUri
                runCatching { resolver.delete(downloadUri, null, null) }
            }
        }

        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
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
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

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

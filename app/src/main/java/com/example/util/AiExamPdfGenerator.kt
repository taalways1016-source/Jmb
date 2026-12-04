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

    private val deepNavyBlue = Color.rgb(18, 59, 114)
    private val royalBlue = Color.rgb(29, 79, 145)
    private val primaryBlue = Color.rgb(36, 107, 206)
    private val brightBlue = Color.rgb(59, 130, 246)
    private val skyBlueAccent = Color.rgb(96, 165, 250)
    private val paleBlueFill = Color.rgb(234, 243, 255)
    private val sectionTintStart = Color.rgb(219, 234, 254)
    private val sectionTintEnd = Color.rgb(191, 219, 254)
    private val darkInk = Color.rgb(23, 43, 77)
    private val mutedInk = Color.rgb(100, 116, 139)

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
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val isUrdu = paper.language == ExamLanguage.URDU

        val nastaliqBold = loadUrduNastaliqBold(context)
        val naskhRegular = loadNaskhRegular(context)
        val naskhBold = Typeface.create(naskhRegular, Typeface.BOLD)
        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val serifReg = Typeface.create(Typeface.SERIF, Typeface.NORMAL)

        val logoBmp = BitmapFactory.decodeResource(context.resources, R.drawable.logo_jamiah_official)
        val qrPayload = if (paper.includeQrCode) {
            "examId=${paper.paperId}|class=${paper.className}|subject=${paper.subjectName}|exam=${paper.examTitle}|marks=${paper.totalMarks}"
        } else ""
        val qrBmp = if (qrPayload.isNotBlank()) QrAndDocumentVisionHelper.generateQrCodeBitmap(qrPayload, 160) else null

        var pageNum = 1
        var currentPage = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = currentPage.canvas

        fun startFreshPage() {
            drawExamPaperFooter(canvas, isUrdu, pageNum, nastaliqBold, serifBold, qrBmp)
            doc.finishPage(currentPage)
            pageNum++
            currentPage = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = currentPage.canvas
            drawOrnamentalBlueFrame(canvas, pageW.toFloat(), pageH.toFloat())
        }

        val left = 28f
        val right = pageW - 28f
        val maxY = pageH - 64f

        try {
            drawOrnamentalBlueFrame(canvas, pageW.toFloat(), pageH.toFloat())
            var cursorY = drawExamPaperHeader(
                canvas = canvas,
                paper = paper,
                logoBmp = logoBmp,
                isUrdu = isUrdu,
                nastaliqBold = nastaliqBold,
                naskhBold = naskhBold,
                serifBold = serifBold,
                serifReg = serifReg
            )

            // Instructions section (on Page 1)
            if (paper.instructions.isNotEmpty()) {
                val instrPillW = 114f
                val instrPillRect = if (isUrdu) {
                    RectF(right - instrPillW, cursorY, right, cursorY + 21f)
                } else {
                    RectF(left, cursorY, left + instrPillW, cursorY + 21f)
                }
                canvas.drawRoundRect(instrPillRect, 10.5f, 10.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue })
                val pillTxtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = if (isUrdu) 11f else 10.5f
                    typeface = if (isUrdu) naskhBold else serifBold
                }
                drawAlignedText(
                    canvas,
                    if (isUrdu) "ہدایات:" else "Instructions:",
                    instrPillRect,
                    pillTxtPaint,
                    Layout.Alignment.ALIGN_CENTER
                )
                cursorY += 25f

                val instrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = darkInk
                    textSize = if (isUrdu) 10.5f else 10f
                    typeface = if (isUrdu) naskhRegular else serifReg
                }
                paper.instructions.forEachIndexed { idx, ins ->
                    val lineText = if (isUrdu) "${idx + 1}.  $ins" else "${idx + 1}.  $ins"
                    val layout = buildStaticLayout(
                        lineText,
                        instrPaint,
                        (right - left - 18f).toInt(),
                        if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                    )
                    if (cursorY + layout.height + 4f > maxY) {
                        startFreshPage()
                        cursorY = 36f
                    }
                    canvas.save()
                    canvas.translate(if (isUrdu) left + 4f else left + 14f, cursorY)
                    layout.draw(canvas)
                    canvas.restore()
                    cursorY += layout.height + 3f
                }
                cursorY += 6f
            }

            val mcqs = paper.questions.filter { it.type == QuestionType.MCQ }
            val shorts = paper.questions.filter { it.type == QuestionType.SHORT }
            val longs = paper.questions.filter { it.type == QuestionType.LONG }

            val secTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepNavyBlue
                textSize = if (isUrdu) 11.5f else 11f
                typeface = if (isUrdu) naskhBold else serifBold
            }
            val qPromptPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = if (isUrdu) 10.5f else 10.2f
                typeface = if (isUrdu) naskhBold else serifBold
            }
            val optPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = if (isUrdu) 9.8f else 9.5f
                typeface = if (isUrdu) naskhRegular else serifReg
            }

            fun drawSectionHeader(title: String) {
                if (cursorY + 34f > maxY) {
                    startFreshPage()
                    cursorY = 36f
                }
                val secRect = RectF(left, cursorY, right, cursorY + 23f)
                canvas.drawRoundRect(
                    secRect,
                    9f,
                    9f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            secRect.left, secRect.top, secRect.right, secRect.bottom,
                            sectionTintStart, sectionTintEnd, Shader.TileMode.CLAMP
                        )
                    }
                )
                canvas.drawRoundRect(
                    secRect,
                    9f,
                    9f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = skyBlueAccent
                        style = Paint.Style.STROKE
                        strokeWidth = 0.9f
                    }
                )
                drawAlignedText(canvas, title, secRect, secTitlePaint, Layout.Alignment.ALIGN_CENTER)
                cursorY += 29f
            }

            var questionCounter = 1

            // Section A: MCQs
            if (mcqs.isNotEmpty()) {
                val mcqMarks = mcqs.sumOf { it.marks }
                val secATitle = if (isUrdu) {
                    "${QuestionType.MCQ.urduSectionTitle}  ($mcqMarks نمبر)"
                } else {
                    "${QuestionType.MCQ.englishSectionTitle}  ($mcqMarks Marks)"
                }
                drawSectionHeader(secATitle)

                val mcqLead = if (isUrdu) {
                    "سوال $questionCounter:  صحیح جواب کا انتخاب کیجیے:  (${mcqs.first().marks} × ${mcqs.size} = $mcqMarks)"
                } else {
                    "Q.$questionCounter.  Choose the correct option:  (${mcqs.first().marks} × ${mcqs.size} = $mcqMarks)"
                }
                questionCounter++
                val leadLayout = buildStaticLayout(
                    mcqLead,
                    qPromptPaint,
                    (right - left).toInt(),
                    if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                )
                canvas.save()
                canvas.translate(left, cursorY)
                leadLayout.draw(canvas)
                canvas.restore()
                cursorY += leadLayout.height + 5f

                mcqs.forEachIndexed { mIdx, mcq ->
                    val qLine = "${mIdx + 1}.  ${mcq.prompt}"
                    val promptLayout = buildStaticLayout(
                        qLine,
                        optPaint,
                        (right - left - 18f).toInt(),
                        if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                    )
                    val neededH = promptLayout.height + 24f
                    if (cursorY + neededH > maxY) {
                        startFreshPage()
                        cursorY = 36f
                    }

                    canvas.save()
                    canvas.translate(if (isUrdu) left + 4f else left + 14f, cursorY)
                    promptLayout.draw(canvas)
                    canvas.restore()
                    cursorY += promptLayout.height + 3f

                    val optionLabels = if (isUrdu) listOf("(الف)", "(ب)", "(ج)", "(د)") else listOf("(A)", "(B)", "(C)", "(D)")
                    val opts = mcq.options.take(4)
                    if (opts.isNotEmpty()) {
                        val colW = (right - left - 26f) / 4f
                        opts.forEachIndexed { oIdx, optText ->
                            val lbl = optionLabels.getOrElse(oIdx) { "" }
                            val cellText = "$lbl $optText"
                            val cellX = if (isUrdu) {
                                right - 18f - (oIdx + 1) * colW
                            } else {
                                left + 22f + oIdx * colW
                            }
                            drawAlignedText(
                                canvas,
                                cellText,
                                RectF(cellX, cursorY, cellX + colW, cursorY + 18f),
                                optPaint,
                                if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                            )
                        }
                        cursorY += 20f
                    } else {
                        cursorY += 4f
                    }
                }
                cursorY += 4f
            }

            // Helper for Short & Long question sections
            fun drawSubjectiveSection(questions: List<AiExamQuestion>, title: String) {
                if (questions.isEmpty()) return
                drawSectionHeader(title)
                questions.forEach { q ->
                    val qNum = questionCounter++
                    val prefix = if (isUrdu) "سوال $qNum:" else "Q.$qNum."
                    val marksTag = "(${q.marks})"
                    val textW = (right - left - 54f).toInt().coerceAtLeast(100)
                    val qText = "$prefix  ${q.prompt}"
                    val layout = buildStaticLayout(
                        qText,
                        optPaint,
                        textW,
                        if (isUrdu) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                    )
                    if (cursorY + layout.height + 8f > maxY) {
                        startFreshPage()
                        cursorY = 36f
                    }

                    if (isUrdu) {
                        drawAlignedText(
                            canvas,
                            marksTag,
                            RectF(left, cursorY, left + 44f, cursorY + layout.height.coerceAtLeast(16)),
                            qPromptPaint,
                            Layout.Alignment.ALIGN_NORMAL
                        )
                        canvas.save()
                        canvas.translate(left + 48f, cursorY)
                        layout.draw(canvas)
                        canvas.restore()
                    } else {
                        canvas.save()
                        canvas.translate(left + 6f, cursorY)
                        layout.draw(canvas)
                        canvas.restore()
                        drawAlignedText(
                            canvas,
                            marksTag,
                            RectF(right - 44f, cursorY, right, cursorY + layout.height.coerceAtLeast(16)),
                            qPromptPaint,
                            Layout.Alignment.ALIGN_OPPOSITE
                        )
                    }
                    cursorY += layout.height + 7f
                }
            }

            if (shorts.isNotEmpty()) {
                val shortMarks = shorts.sumOf { it.marks }
                val secBTitle = if (isUrdu) {
                    "${QuestionType.SHORT.urduSectionTitle}  ($shortMarks نمبر)"
                } else {
                    "${QuestionType.SHORT.englishSectionTitle}  ($shortMarks Marks)"
                }
                drawSubjectiveSection(shorts, secBTitle)
                cursorY += 4f
            }

            if (longs.isNotEmpty()) {
                val longMarks = longs.sumOf { it.marks }
                val secCTitle = if (isUrdu) {
                    "${QuestionType.LONG.urduSectionTitle}  ($longMarks نمبر)"
                } else {
                    "${QuestionType.LONG.englishSectionTitle}  ($longMarks Marks)"
                }
                drawSubjectiveSection(longs, secCTitle)
            }

            drawExamPaperFooter(canvas, isUrdu, pageNum, nastaliqBold, serifBold, qrBmp)
            doc.finishPage(currentPage)
        } finally {
            logoBmp?.recycle()
            qrBmp?.recycle()
        }
        return doc
    }

    private fun drawOrnamentalBlueFrame(canvas: Canvas, pageW: Float, pageH: Float) {
        canvas.drawColor(Color.WHITE)
        val margin = 12f
        canvas.drawRect(
            margin,
            margin,
            pageW - margin,
            pageH - margin,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryBlue
                style = Paint.Style.STROKE
                strokeWidth = 2.4f
            }
        )
        canvas.drawRect(
            margin + 4f,
            margin + 4f,
            pageW - margin - 4f,
            pageH - margin - 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = skyBlueAccent
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
        )
        drawCornerFlourish(canvas, margin + 2f, margin + 2f, 1f, 1f)
        drawCornerFlourish(canvas, pageW - margin - 2f, margin + 2f, -1f, 1f)
        drawCornerFlourish(canvas, margin + 2f, pageH - margin - 2f, 1f, -1f)
        drawCornerFlourish(canvas, pageW - margin - 2f, pageH - margin - 2f, -1f, -1f)
    }

    private fun drawCornerFlourish(canvas: Canvas, cx: Float, cy: Float, dx: Float, dy: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBlue
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        val path = Path().apply {
            moveTo(cx, cy)
            lineTo(cx + dx * 32f, cy)
            quadTo(cx + dx * 16f, cy + dy * 10f, cx + dx * 18f, cy + dy * 18f)
            quadTo(cx + dx * 10f, cy + dy * 16f, cx, cy + dy * 32f)
            close()
        }
        canvas.drawPath(path, paint)
        canvas.drawCircle(cx + dx * 10f, cy + dy * 10f, 3.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = royalBlue })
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
        val left = 28f
        val right = pageW - 28f

        // Official untouched crest on left (consistent with both sides of reference image)
        if (logoBmp != null) {
            EidSkinPdfReportGenerator.drawBitmapProportionallyFitted(
                canvas = canvas,
                bitmap = logoBmp,
                box = RectF(left + 6f, 22f, left + 86f, 102f),
                cornerRadius = 14f,
                borderColor = skyBlueAccent,
                borderWidth = 0.8f
            )
        }

        val titleAreaLeft = left + 96f
        val titleAreaRight = right - 10f

        if (isUrdu) {
            drawAlignedText(
                canvas,
                paper.urduInstituteName,
                RectF(titleAreaLeft, 18f, titleAreaRight, 60f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = deepNavyBlue
                    textSize = 23f
                    typeface = nastaliqBold
                },
                Layout.Alignment.ALIGN_CENTER
            )
            drawAlignedText(
                canvas,
                paper.motto,
                RectF(titleAreaLeft, 58f, titleAreaRight, 78f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = darkInk
                    textSize = 11.5f
                    typeface = naskhBold
                },
                Layout.Alignment.ALIGN_CENTER
            )
        } else {
            drawAlignedText(
                canvas,
                paper.instituteName,
                RectF(titleAreaLeft, 24f, titleAreaRight, 52f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = deepNavyBlue
                    textSize = 18.5f
                    typeface = serifBold
                },
                Layout.Alignment.ALIGN_CENTER
            )
            drawAlignedText(
                canvas,
                paper.motto,
                RectF(titleAreaLeft, 50f, titleAreaRight, 72f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = darkInk
                    textSize = 12f
                    typeface = naskhBold
                },
                Layout.Alignment.ALIGN_CENTER
            )
        }

        // Exam Title Navy Pill Banner
        val pillRect = RectF(titleAreaLeft + 24f, 78f, titleAreaRight - 24f, 103f)
        canvas.drawRoundRect(
            pillRect,
            12.5f,
            12.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    pillRect.left, pillRect.top, pillRect.right, pillRect.bottom,
                    deepNavyBlue, primaryBlue, Shader.TileMode.CLAMP
                )
            }
        )
        drawAlignedText(
            canvas,
            paper.examTitle,
            pillRect,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 12.5f
                typeface = if (isUrdu) naskhBold else serifBold
            },
            Layout.Alignment.ALIGN_CENTER
        )

        // Metadata Strip (Class/Subject | Time | Total Marks)
        val metaTop = 112f
        val metaBot = 148f
        val metaRect = RectF(left, metaTop, right, metaBot)
        canvas.drawRoundRect(metaRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill })
        canvas.drawRoundRect(
            metaRect,
            10f,
            10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = skyBlueAccent
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
        )
        val c1 = left + (right - left) * 0.36f
        val c2 = left + (right - left) * 0.68f
        val divPaint = Paint().apply { color = primaryBlue; strokeWidth = 1f }
        canvas.drawLine(c1, metaTop + 6f, c1, metaBot - 6f, divPaint)
        canvas.drawLine(c2, metaTop + 6f, c2, metaBot - 6f, divPaint)

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepNavyBlue
            textSize = if (isUrdu) 10.5f else 10f
            typeface = if (isUrdu) naskhBold else serifBold
        }

        if (isUrdu) {
            drawAlignedText(canvas, "کل نمبر: ${paper.totalMarks}", RectF(left, metaTop, c1, metaBot), metaPaint, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "وقت: ${paper.timeAllowed}", RectF(c1, metaTop, c2, metaBot), metaPaint, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(
                canvas,
                "کلاس: ${paper.className}\nمضمون: ${paper.subjectName}",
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
            drawAlignedText(canvas, "Time: ${paper.timeAllowed}", RectF(c1, metaTop, c2, metaBot), metaPaint, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Total Marks: ${paper.totalMarks}", RectF(c2, metaTop, right, metaBot), metaPaint, Layout.Alignment.ALIGN_CENTER)
        }

        canvas.drawLine(left, 155f, right, 155f, Paint().apply { color = deepNavyBlue; strokeWidth = 1.4f })
        return 162f
    }

    private fun drawExamPaperFooter(
        canvas: Canvas,
        isUrdu: Boolean,
        pageNumber: Int,
        nastaliqBold: Typeface,
        serifBold: Typeface,
        qrBmp: Bitmap?,
    ) {
        val pageW = 595f
        val footerY = 800f
        val linePaint = Paint().apply { color = deepNavyBlue; strokeWidth = 1.1f }
        canvas.drawLine(76f, footerY + 12f, 200f, footerY + 12f, linePaint)
        canvas.drawLine(pageW - 200f, footerY + 12f, pageW - 76f, footerY + 12f, linePaint)

        val greeting = if (isUrdu) "اللہ آپ کا حامی و ناصر ہو" else "Best of Luck"
        drawAlignedText(
            canvas,
            greeting,
            RectF(204f, footerY, pageW - 204f, footerY + 24f),
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepNavyBlue
                textSize = if (isUrdu) 13f else 12.5f
                typeface = if (isUrdu) nastaliqBold else serifBold
            },
            Layout.Alignment.ALIGN_CENTER
        )
        canvas.drawText(
            "Page $pageNumber",
            pageW - 44f,
            footerY + 16f,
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

    /**
     * Generates a clean Jamiah Blue/Cyan + White Result PDF for AI Paper Checking.
     */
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
        val logoBmp = BitmapFactory.decodeResource(context.resources, R.drawable.logo_jamiah_official)
        val sigBmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_principal_signature)
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        try {
            drawOrnamentalBlueFrame(canvas, pageW.toFloat(), pageH.toFloat())
            val left = 26f
            val right = pageW - 26f

            if (logoBmp != null) {
                EidSkinPdfReportGenerator.drawBitmapProportionallyFitted(
                    canvas = canvas,
                    bitmap = logoBmp,
                    box = RectF(left + 4f, 22f, left + 74f, 92f),
                    cornerRadius = 12f,
                    borderColor = skyBlueAccent,
                    borderWidth = 0.8f
                )
            }
            drawAlignedText(
                canvas,
                "جامعہ محمدیہ بدریہ • JAMIAH MUHAMMADIA BADARIA",
                RectF(left + 80f, 22f, right, 46f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue; textSize = 13.5f; typeface = serifBold },
                Layout.Alignment.ALIGN_CENTER
            )
            drawAlignedText(
                canvas,
                "علم • عمل • اصلاح",
                RectF(left + 80f, 45f, right, 63f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryBlue; textSize = 11f; typeface = naskhBold },
                Layout.Alignment.ALIGN_CENTER
            )
            val pill = RectF(left + 105f, 68f, right - 24f, 92f)
            canvas.drawRoundRect(pill, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue })
            drawAlignedText(
                canvas,
                "AI-ASSISTED EXAM EVALUATION RESULT",
                pill,
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 11f; typeface = sansBold },
                Layout.Alignment.ALIGN_CENTER
            )

            // Student & Score Summary Card
            val infoBox = RectF(left, 104f, right, 166f)
            canvas.drawRoundRect(infoBox, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill })
            canvas.drawRoundRect(
                infoBox, 10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = skyBlueAccent; style = Paint.Style.STROKE; strokeWidth = 1.1f }
            )
            val infoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = darkInk; textSize = 10f; typeface = naskhBold }
            val line1 = "Student: ${eval.studentName.ifBlank { "—" }}   |   Roll No: ${eval.rollNumber.ifBlank { "—" }}   |   ID: ${eval.studentId.ifBlank { "—" }}"
            val line2 = "Exam: ${eval.examTitle.ifBlank { eval.examId.ifBlank { "—" } }}   |   Class: ${eval.className.ifBlank { "—" }}   |   Subject: ${eval.subjectName.ifBlank { "—" }}"
            val line3 = "Final Approved Score: ${formatNum(eval.totalApprovedMarks)} / ${formatNum(eval.totalMaxMarks)}  (${String.format(Locale.US, "%.1f%%", eval.percentage)})   •   Status: ${if (eval.approvedByTeacher) "Teacher Approved" else "Pending Approval"}"

            drawAlignedText(canvas, line1, RectF(left + 10f, 109f, right - 10f, 127f), infoPaint, Layout.Alignment.ALIGN_NORMAL)
            drawAlignedText(canvas, line2, RectF(left + 10f, 127f, right - 10f, 145f), infoPaint, Layout.Alignment.ALIGN_NORMAL)
            drawAlignedText(
                canvas,
                line3,
                RectF(left + 10f, 145f, right - 10f, 163f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue; textSize = 10.5f; typeface = sansBold },
                Layout.Alignment.ALIGN_NORMAL
            )

            // Question-wise Evaluation Table
            var y = 178f
            val hH = 24f
            val colQ = left + 36f
            val colTitle = colQ + 140f
            val colVerdict = colTitle + 76f
            val colMarks = colVerdict + 68f

            canvas.drawRoundRect(RectF(left, y, right, y + hH), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue })
            val thP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 9.5f; typeface = sansBold }
            drawAlignedText(canvas, "Q#", RectF(left, y, colQ, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Question & Answer", RectF(colQ, y, colTitle, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Verdict", RectF(colTitle, y, colVerdict, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Marks", RectF(colVerdict, y, colMarks, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            drawAlignedText(canvas, "Feedback", RectF(colMarks, y, right, y + hH), thP, Layout.Alignment.ALIGN_CENTER)
            y += hH

            val rowH = 44f
            val cellP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = darkInk; textSize = 8.6f; typeface = naskhRegular }
            val cellBP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavyBlue; textSize = 9.2f; typeface = naskhBold }
            val gridP = Paint().apply { color = Color.rgb(191, 214, 242); strokeWidth = 0.8f }

            eval.questionResults.take(11).forEachIndexed { idx, q ->
                val bg = if (idx % 2 == 0) Color.WHITE else Color.rgb(245, 248, 252)
                canvas.drawRect(left, y, right, y + rowH, Paint().apply { color = bg })
                drawAlignedText(canvas, "Q.${q.questionNumber}", RectF(left, y, colQ, y + rowH), cellBP, Layout.Alignment.ALIGN_CENTER)
                drawAlignedText(canvas, q.questionTitle, RectF(colQ + 4f, y, colTitle - 4f, y + rowH), cellP, Layout.Alignment.ALIGN_NORMAL)

                val vColor = when (q.verdict) {
                    AnswerVerdict.CORRECT -> primaryBlue
                    AnswerVerdict.INCOMPLETE -> Color.rgb(217, 119, 6)
                    AnswerVerdict.INCORRECT -> Color.rgb(185, 28, 28)
                    AnswerVerdict.UNCERTAIN -> Color.rgb(202, 138, 4)
                }
                drawAlignedText(
                    canvas,
                    q.verdict.label,
                    RectF(colTitle, y, colVerdict, y + rowH),
                    TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = vColor; textSize = 8.8f; typeface = sansBold },
                    Layout.Alignment.ALIGN_CENTER
                )
                drawAlignedText(
                    canvas,
                    "${formatNum(q.approvedMarks)} / ${formatNum(q.maxMarks)}",
                    RectF(colVerdict, y, colMarks, y + rowH),
                    cellBP,
                    Layout.Alignment.ALIGN_CENTER
                )
                drawAlignedText(canvas, q.feedback, RectF(colMarks + 4f, y, right - 4f, y + rowH), cellP, Layout.Alignment.ALIGN_NORMAL)

                listOf(colQ, colTitle, colVerdict, colMarks).forEach { vx ->
                    canvas.drawLine(vx, y, vx, y + rowH, gridP)
                }
                y += rowH
                canvas.drawLine(left, y, right, y, gridP)
            }

            // Overall Feedback
            val fbTop = (y + 10f).coerceAtMost(690f)
            val fbBox = RectF(left, fbTop, right, fbTop + 56f)
            canvas.drawRoundRect(fbBox, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paleBlueFill })
            drawAlignedText(
                canvas,
                "Overall Feedback: ${eval.overallFeedback.ifBlank { "Evaluated cleanly." }}",
                RectF(left + 10f, fbTop + 6f, right - 10f, fbTop + 50f),
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = darkInk; textSize = 9.2f; typeface = naskhRegular },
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

    private fun loadUrduNastaliqBold(context: Context): Typeface {
        val base = runCatching { ResourcesCompat.getFont(context, R.font.noto_nastaliq_urdu) }
            .getOrNull() ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)
        return Typeface.create(base, Typeface.BOLD)
    }

    private fun loadNaskhRegular(context: Context): Typeface {
        return runCatching { ResourcesCompat.getFont(context, R.font.noto_naskh_arabic) }
            .getOrNull() ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }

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

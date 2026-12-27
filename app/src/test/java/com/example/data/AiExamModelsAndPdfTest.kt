package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.AiGradedQuestionResult
import com.example.data.model.AiPaperEvaluationResult
import com.example.data.model.AnswerVerdict
import com.example.data.model.ExamLanguage
import com.example.data.model.ParsedQrInfo
import com.example.data.model.QrInfoParser
import com.example.data.model.QuestionType
import com.example.data.model.RecognitionConfidenceLevel
import com.example.data.model.RecognizedAnswerRegion
import com.example.util.AiExamPdfGenerator
import com.example.util.ComputerizedCheckingEngine
import com.example.util.DocumentBoundary
import com.example.util.QrAndDocumentVisionHelper
import com.example.util.RawPaperParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [EidPdfDocumentShadow::class])
class AiExamModelsAndPdfTest {

    @Test
    fun qrInfoParser_parsesJsonAndPipeFormatsWithoutInventingMissingFields() {
        val jsonQr = QrInfoParser.parse(
            """{"studentId":"STU-402","rollNumber":"108","examId":"EXM-2026","subject":"Fiqh"}"""
        )
        assertTrue(jsonQr.isValid)
        assertEquals("STU-402", jsonQr.studentId)
        assertEquals("108", jsonQr.rollNumber)
        assertEquals("EXM-2026", jsonQr.examId)
        assertEquals("Fiqh", jsonQr.paperInfo)

        val pipeQr = QrInfoParser.parse("examId=JMB-99|title=Annual Exam")
        assertTrue(pipeQr.isValid)
        assertNull(pipeQr.studentId)
        assertNull(pipeQr.rollNumber)
        assertEquals("JMB-99", pipeQr.examId)
        assertEquals("Annual Exam", pipeQr.paperInfo)
    }

    @Test
    fun qrInfoParser_rejectsBlankAndCorruptPayloads() {
        val empty = QrInfoParser.parse("   ")
        assertFalse(empty.isValid)
        assertNotNull(empty.errorNote)

        val corrupt = QrInfoParser.parse("BAD\u0007\uFFFDQR")
        assertFalse(corrupt.isValid)
        assertTrue(corrupt.errorNote!!.contains("Damaged", ignoreCase = true))
    }

    @Test
    fun zxingQrRoundTrip_decodesGeneratedExamQrLocally() {
        val payload = """{"examId":"EX-55","paperInfo":"Mathematics 10th","studentId":"S-12","rollNumber":"305"}"""
        val qrBitmap = QrAndDocumentVisionHelper.generateQrCodeBitmap(payload, sizePx = 240)
        assertNotNull(qrBitmap)

        val decoded = QrAndDocumentVisionHelper.decodeQrWithZxing(qrBitmap!!)
        assertNotNull(decoded)
        assertTrue(decoded!!.isValid)
        assertEquals("EX-55", decoded.examId)
        assertEquals("S-12", decoded.studentId)
        assertEquals("305", decoded.rollNumber)
    }

    @Test
    fun rawPaperParser_recognizesMixedFormatsPreservesWordingAndValidatesMarks() {
        val mixedPaper = """
            Subject: Science
            Class: 9th Grade
            Exam: Mid-Term Examination – 2026
            Date: 15 Dec 2026
            Time: 2 Hours
            Total Marks: 20

            Section A: MCQs (1 x 1 = 1)
            Q1. The chemical symbol of Gold is: (A) Ag (B) Au (C) Fe (D) Pb [1m]

            Section B: Fill in the Blanks
            Q2. Water boils at _____ degrees Celsius at standard atmospheric pressure. [1m]

            Section C: True / False
            Q3. Sound waves can travel through a vacuum. (True/False) [1m]

            Section D: Short Questions
            Q4. Define Newton's second law of motion with formula. [3m]

            Section E: Long Questions
            Q5. Explain the process of photosynthesis with a balanced chemical equation.
        """.trimIndent()

        val parsed = RawPaperParser.parseRawText(mixedPaper, ExamLanguage.ENGLISH)
        assertEquals("Science", parsed.subjectName)
        assertEquals("9th Grade", parsed.className)
        assertEquals("15 Dec 2026", parsed.examDate)
        assertEquals(5, parsed.questions.size)

        assertEquals(QuestionType.MCQ, parsed.questions[0].type)
        assertEquals("The chemical symbol of Gold is:", parsed.questions[0].prompt)
        assertEquals(listOf("Ag", "Au", "Fe", "Pb"), parsed.questions[0].options)
        assertEquals(1, parsed.questions[0].marks)

        assertEquals(QuestionType.FILL_BLANK, parsed.questions[1].type)
        assertEquals("Water boils at _____ degrees Celsius at standard atmospheric pressure.", parsed.questions[1].prompt)

        assertEquals(QuestionType.TRUE_FALSE, parsed.questions[2].type)
        assertEquals(listOf("True", "False"), parsed.questions[2].options)

        assertEquals(QuestionType.SHORT, parsed.questions[3].type)
        assertEquals(3, parsed.questions[3].marks)

        // Q5 had missing explicit marks -> default Long marks (5), declared header was 20 != 1+1+1+3+5=11
        assertEquals(QuestionType.LONG, parsed.questions[4].type)
        assertFalse(parsed.questions[4].marksSpecifiedExplicitly)
        assertTrue(parsed.marksValidation.hasMismatch)
        assertEquals(11, parsed.marksValidation.calculatedTotalMarks)
        assertEquals(listOf(5), parsed.marksValidation.missingMarksQuestionIndices)
        assertFalse(parsed.marksValidation.isClean)
    }

    @Test
    fun rawPaperParser_importsCsvBulkBank() {
        val csv = """
            Question,Type,Marks,OptA,OptB,OptC,OptD
            "What is the capital of Pakistan?",MCQ,1,Lahore,Islamabad,Karachi,Quetta
            "The Earth revolves around the _____.",FILL,1
            "Define Tajweed.",SHORT,4
        """.trimIndent()

        val imported = RawPaperParser.parseImportedFileContent(csv, "bank.csv", ExamLanguage.ENGLISH)
        assertEquals(3, imported.questions.size)
        assertEquals(QuestionType.MCQ, imported.questions[0].type)
        assertEquals(4, imported.questions[0].options.size)
        assertEquals(QuestionType.FILL_BLANK, imported.questions[1].type)
        assertEquals(QuestionType.SHORT, imported.questions[2].type)
        assertEquals(6, imported.marksValidation.calculatedTotalMarks)
        assertTrue(imported.marksValidation.isClean)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun documentBoundaryDetector_ignoresFlatImageAndDetectsBrightSheet() {
        val flat = Bitmap.createBitmap(200, 260, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.DKGRAY)
        }
        assertFalse(QrAndDocumentVisionHelper.detectDocumentBoundary(flat).detected)

        val sheet = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(35, 30, 25))
            val c = Canvas(this)
            val p = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
            c.drawRect(36f, 44f, 264f, 356f, p)
            val ink = Paint().apply { color = Color.BLACK; textSize = 18f }
            c.drawText("Jamiah Exam Sheet", 70f, 120f, ink)
        }
        val boundary = QrAndDocumentVisionHelper.detectDocumentBoundary(sheet)
        assertTrue(boundary.detected)
        val processed = QrAndDocumentVisionHelper.processScannedDocumentPage(
            sourceBitmap = sheet,
            boundary = DocumentBoundary(
                detected = true,
                topLeft = PointF(0.12f, 0.11f),
                topRight = PointF(0.88f, 0.11f),
                bottomRight = PointF(0.88f, 0.89f),
                bottomLeft = PointF(0.12f, 0.89f),
                confidence = 0.9f
            ),
            enhanceContrast = true
        )
        assertTrue(processed.width >= 320)
        assertTrue(processed.height >= 320)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun visionPipeline_handlesTiltedLowLightShadowsBlankAndInkSegmentation() {
        // 1. Slightly tilted handwritten sheet (+6 degrees)
        val tilted = Bitmap.createBitmap(420, 560, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
            val c = Canvas(this)
            c.save()
            c.rotate(6f, 210f, 280f)
            val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(18, 35, 110)
                strokeWidth = 3.5f
                textSize = 22f
            }
            for (row in 0..5) {
                val y = 90f + row * 72f
                c.drawText("Q${row + 1}. Answer line sample text ${row + 1}", 44f, y, ink)
                c.drawLine(44f, y + 6f, 360f, y + 6f, ink)
            }
            c.restore()
        }
        val skewEstimate = QrAndDocumentVisionHelper.estimateSkewAngleDegrees(tilted)
        assertTrue("Expected positive skew estimate near +6 deg, got $skewEstimate", abs(skewEstimate) >= 1.5f)
        val deskewed = QrAndDocumentVisionHelper.processScannedDocumentPage(
            sourceBitmap = tilted,
            boundary = DocumentBoundary.defaultGuide(),
            enhanceContrast = true
        )
        assertTrue(deskewed.width > 0 && deskewed.height > 0)

        // 2. Low-light + uneven heavy shadow sheet
        val shadowed = Bitmap.createBitmap(400, 480, Bitmap.Config.ARGB_8888).apply {
            val c = Canvas(this)
            // Left side dark low-light shadow, right side medium gray
            for (x in 0 until 400) {
                val bgVal = (65 + (x * 130) / 400).coerceIn(40, 210)
                val p = Paint().apply { color = Color.rgb(bgVal, bgVal, bgVal) }
                c.drawLine(x.toFloat(), 0f, x.toFloat(), 480f, p)
            }
            val darkInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(10, 15, 25)
                textSize = 24f
                strokeWidth = 3f
            }
            c.drawText("1. Answer line one with dark ink", 36f, 120f, darkInk)
            c.drawText("2. Answer line two below shadow", 36f, 260f, darkInk)
        }
        val cleaned = QrAndDocumentVisionHelper.removeShadowsAndEnhanceInk(shadowed)
        // Background corners should now both be near crisp bright paper (>= 200)
        val leftCorner = Color.red(cleaned.getPixel(10, 10))
        val rightCorner = Color.red(cleaned.getPixel(390, 10))
        assertTrue("Expected left low-light shadow cleared, got $leftCorner", leftCorner >= 190)
        assertTrue("Expected right background bright, got $rightCorner", rightCorner >= 190)

        // 3. Multi-region ink detection + Blank sheet detection
        val regions = QrAndDocumentVisionHelper.detectHandwritingRegions(cleaned)
        assertTrue("Expected 2 horizontal ink bands on sheet, got ${regions.size}", regions.size >= 2)
        assertTrue(regions.all { !it.isBlank })

        val blankSheet = Bitmap.createBitmap(320, 420, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }
        assertTrue(QrAndDocumentVisionHelper.detectHandwritingRegions(blankSheet).isEmpty())

        // 4. Urdu script sheet honest capability test (ink detected, NO fake Urdu OCR text claimed)
        val urduReport = runBlocking {
            QrAndDocumentVisionHelper.recognizeHandwrittenAnswerSheets(listOf(cleaned), ExamLanguage.URDU)
        }
        assertTrue(urduReport.regions.isNotEmpty())
        assertTrue(urduReport.regions.all { it.isUrduUnsupportedFallback || it.isBlankRegion })
        assertTrue(urduReport.engineCapabilityNote.contains("not bundled", ignoreCase = true))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun omrDetector_readsFilledMcqBubblesAndAccuracyCalculatorComputesCerWer() {
        val omrBmp = Bitmap.createBitmap(440, 260, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
            val c = Canvas(this)
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 18f
            }
            val qCount = 4
            val expectedCols = listOf(1, 2, 0, 3) // Q1=B, Q2=C, Q3=A, Q4=D
            for (r in 0 until qCount) {
                val cy = 44f + r * 52f
                c.drawText("Q${r + 1}.", 74f, cy + 6f, labelPaint)
                for (col in 0 until 4) {
                    val cx = 143f + col * 62f
                    if (col == expectedCols[r]) {
                        c.drawCircle(cx, cy, 13f, fill)
                    } else {
                        c.drawCircle(cx, cy, 13f, stroke)
                    }
                }
            }
        }
        val detectedOmr = QrAndDocumentVisionHelper.detectOmrMcqSelections(omrBmp)
        assertEquals(4, detectedOmr.size)
        assertEquals("B", detectedOmr[0].selectedOption)
        assertEquals("C", detectedOmr[1].selectedOption)
        assertEquals("A", detectedOmr[2].selectedOption)
        assertEquals("D", detectedOmr[3].selectedOption)

        val metrics = QrAndDocumentVisionHelper.computeAccuracyMetrics(
            groundTruth = "My school is a place of knowledge",
            hypothesis = "My school is place of knowlege"
        )
        assertTrue("Expected CER% < 100 and > 70, got ${metrics.charAccuracyPercent}", metrics.charAccuracyPercent in 70.0..99.9)
        assertTrue("Expected WER% > 60, got ${metrics.wordAccuracyPercent}", metrics.wordAccuracyPercent > 60.0)
    }

    @Test
    fun computerizedChecking_handlesAlternativesNumericTolerancePartialLowConfAndUrduFallback() {
        val regions = listOf(
            RecognizedAnswerRegion(
                detectedQuestionNumber = 1,
                editedText = "B",
                confidenceScore = 0.94f,
                confidenceLevel = RecognitionConfidenceLevel.HIGH,
                isTeacherApproved = true
            ),
            RecognizedAnswerRegion(
                detectedQuestionNumber = 2,
                editedText = "3.14",
                confidenceScore = 0.90f,
                confidenceLevel = RecognitionConfidenceLevel.HIGH
            ),
            RecognizedAnswerRegion(
                detectedQuestionNumber = 3,
                editedText = "A prime has factors",
                confidenceScore = 0.85f,
                confidenceLevel = RecognitionConfidenceLevel.HIGH
            ),
            RecognizedAnswerRegion(
                detectedQuestionNumber = 4,
                editedText = "[Handwriting Ink Detected — Recognition Failed]",
                rawText = "[Handwriting Ink Detected — Recognition Failed]",
                confidenceScore = 0.20f,
                confidenceLevel = RecognitionConfidenceLevel.LOW,
                hasHandwritingInk = true,
                isBlankRegion = false,
                isTeacherApproved = false
            ),
            RecognizedAnswerRegion(
                detectedQuestionNumber = 5,
                editedText = "[Urdu Handwritten Answer — Verify Side-by-Side]",
                confidenceScore = 0.25f,
                confidenceLevel = RecognitionConfidenceLevel.LOW,
                hasHandwritingInk = true,
                isUrduUnsupportedFallback = true,
                isTeacherApproved = false
            )
        )

        val key = """
            Q1 [1m]: (b) | Option B
            Q2 [2m]: 3.1416 | tol=0.05
            Q3 [4m]: Prime number; keywords: prime, two, factors, itself
            Q4 [3m]: Newton second law
            Q5 [5m]: صبر و استقامت
        """.trimIndent()

        val result = ComputerizedCheckingEngine.evaluateWithRecognitionRegions(
            regions = regions,
            fallbackTranscript = "",
            teacherAnswerKey = key,
            examTitle = "Final Exam",
            className = "10th",
            subjectName = "General",
            studentName = "Tariq Mahmood",
            rollNumber = "205",
            studentId = "S-205",
            examId = "EX-9",
            language = ExamLanguage.ENGLISH,
            passingPercentage = 40.0
        )

        assertEquals(5, result.questionResults.size)
        assertEquals(AnswerVerdict.CORRECT, result.questionResults[0].verdict)
        assertEquals(1.0, result.questionResults[0].approvedMarks, 0.01)

        // Numeric tolerance match
        assertEquals(AnswerVerdict.CORRECT, result.questionResults[1].verdict)
        assertEquals(2.0, result.questionResults[1].approvedMarks, 0.01)

        // Partial keyword match (2 of 4 keywords = 50% -> INCOMPLETE partial credit = 2.0 / 4.0)
        assertEquals(AnswerVerdict.INCOMPLETE, result.questionResults[2].verdict)
        assertEquals(2.0, result.questionResults[2].approvedMarks, 0.01)

        // Failed English HTR & Urdu fallback must NEVER auto-fail as INCORRECT; must flag UNCERTAIN
        assertEquals(AnswerVerdict.UNCERTAIN, result.questionResults[3].verdict)
        assertTrue(result.questionResults[3].isUncertain)
        assertEquals(AnswerVerdict.UNCERTAIN, result.questionResults[4].verdict)
        assertTrue(result.questionResults[4].isUncertain)
        assertEquals(3, result.uncertainCount) // Q3 partial + Q4 failed HTR + Q5 Urdu fallback
    }

    @Test
    fun pdfGenerator_buildsEnglishUrduAndMultiPagePapersAndResultPdfCleanly() {
        val context = RuntimeEnvironment.getApplication()
        val questions = (1..24).map { idx ->
            when (idx % 4) {
                1 -> AiExamQuestion(
                    id = "q$idx",
                    type = QuestionType.MCQ,
                    prompt = "MCQ Statement number $idx about Mathematics and Islamic Jurisprudence?",
                    options = listOf("Alpha", "Beta", "Gamma", "Delta"),
                    marks = 1
                )
                2 -> AiExamQuestion(
                    id = "q$idx",
                    type = QuestionType.FILL_BLANK,
                    prompt = "Question $idx: The value of blank _____ is required.",
                    marks = 1
                )
                3 -> AiExamQuestion(
                    id = "q$idx",
                    type = QuestionType.SHORT,
                    prompt = "Short Question $idx: Explain core concept cleanly.",
                    marks = 3,
                    expectedAnswerLines = 3
                )
                else -> AiExamQuestion(
                    id = "q$idx",
                    type = QuestionType.LONG,
                    prompt = "Long Question $idx: Write a comprehensive essay with proofs.",
                    marks = 5,
                    expectedAnswerLines = 5
                )
            }
        }

        val multiPageEnPaper = AiGeneratedPaper(
            language = ExamLanguage.ENGLISH,
            examTitle = "Annual Examination – 2026",
            className = "10th",
            subjectName = "Mathematics",
            examDate = "15 Dec 2026",
            timeAllowed = "3 Hours",
            totalMarks = questions.sumOf { it.marks },
            instructions = listOf("Attempt all questions.", "Write neatly."),
            questions = questions,
            includeQrCode = true,
            includeAnswerSpaces = true
        )
        val enDoc = AiExamPdfGenerator.buildExamPaperPdfDocument(context, multiPageEnPaper)
        assertTrue("Expected multi-page A4 paper >= 2 pages, got ${enDoc.pages.size}", enDoc.pages.size >= 2)
        enDoc.close()

        val urPaper = multiPageEnPaper.copy(
            language = ExamLanguage.URDU,
            examTitle = "سالانہ امتحان – 2026",
            className = "دہم",
            subjectName = "ریاضی",
            timeAllowed = "3 گھنٹے",
            instructions = listOf("تمام سوالات کے جوابات دیں۔"),
            questions = questions.take(6)
        )
        val urDoc = AiExamPdfGenerator.buildExamPaperPdfDocument(context, urPaper)
        assertTrue(urDoc.pages.size >= 1)
        urDoc.close()

        val eval = AiPaperEvaluationResult(
            studentId = "STU-101",
            studentName = "Muhammad Bilal",
            rollNumber = "42",
            examId = "EXM-2026",
            examTitle = "Annual Examination – 2026",
            className = "10th",
            subjectName = "Mathematics",
            qrInfo = ParsedQrInfo(rawValue = "studentId=STU-101|rollNumber=42", isValid = true, studentId = "STU-101", rollNumber = "42"),
            overallFeedback = "Strong algebraic steps.",
            recognitionConfidencePercent = 92,
            passingPercentage = 40.0,
            questionResults = listOf(
                AiGradedQuestionResult(
                    questionNumber = 1,
                    questionTitle = "Linear Equation",
                    studentAnswerSummary = "2x = 8 => x = 4",
                    expectedKeySummary = "x = 4",
                    verdict = AnswerVerdict.CORRECT,
                    maxMarks = 5.0,
                    suggestedMarks = 5.0,
                    approvedMarks = 5.0,
                    feedback = "Exact solution.",
                    recognitionConfidenceScore = 0.92f,
                    recognitionConfidenceLevel = RecognitionConfidenceLevel.HIGH,
                    isTeacherApproved = true
                )
            ),
            approvedByTeacher = true
        )
        assertTrue(eval.isPassed)
        val resDoc = AiExamPdfGenerator.buildCheckedResultPdfDocument(context, eval)
        assertTrue(resDoc.pages.size >= 1)
        resDoc.close()

        val scanDoc = AiExamPdfGenerator.buildScannedPagesPdfDocument(
            listOf(Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888))
        )
        assertEquals(1, scanDoc.pages.size)
        scanDoc.close()
    }
}

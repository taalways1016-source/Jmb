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
import com.example.util.AiExamPdfGenerator
import com.example.util.DocumentBoundary
import com.example.util.QrAndDocumentVisionHelper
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

        // Pipe format with missing studentId/rollNumber must keep missing fields strictly null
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
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun documentBoundaryDetector_ignoresFlatImageAndDetectsBrightSheet() {
        // Uniform dark frame -> no document detected
        val flat = Bitmap.createBitmap(200, 260, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.DKGRAY)
        }
        assertFalse(QrAndDocumentVisionHelper.detectDocumentBoundary(flat).detected)

        // Crisp white paper sheet over dark table -> boundary detected + perspective cropped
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
    fun pdfGenerator_buildsEnglishAndUrduPapersAndCheckedResultPdfCleanly() {
        val context = RuntimeEnvironment.getApplication()
        val questions = listOf(
            AiExamQuestion(
                id = "q1",
                type = QuestionType.MCQ,
                prompt = "The value of pi is approximately:",
                options = listOf("3.14", "2.71", "1.41", "0.57"),
                marks = 2
            ),
            AiExamQuestion(
                id = "q2",
                type = QuestionType.SHORT,
                prompt = "Solve for x: 2x + 3 = 11.",
                marks = 5
            ),
            AiExamQuestion(
                id = "q3",
                type = QuestionType.LONG,
                prompt = "Prove that the sum of angles in a triangle is 180 degrees.",
                marks = 10
            )
        )

        val enPaper = AiGeneratedPaper(
            language = ExamLanguage.ENGLISH,
            examTitle = "Annual Examination – 2026",
            className = "10th",
            subjectName = "Mathematics",
            timeAllowed = "2 Hours",
            totalMarks = 17,
            instructions = listOf("Attempt all questions.", "Write neatly."),
            questions = questions,
            includeQrCode = true
        )
        val enDoc = AiExamPdfGenerator.buildExamPaperPdfDocument(context, enPaper)
        assertTrue(enDoc.pages.size >= 1)
        enDoc.close()

        val urPaper = enPaper.copy(
            language = ExamLanguage.URDU,
            examTitle = "سالانہ امتحان – 2026",
            className = "دہم",
            subjectName = "ریاضی",
            timeAllowed = "2 گھنٹے",
            instructions = listOf("تمام سوالات کے جوابات دیں۔")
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
                    feedback = "Exact solution."
                )
            ),
            approvedByTeacher = true
        )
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

package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.AiGradedQuestionResult
import com.example.data.model.AiPaperEvaluationResult
import com.example.data.model.AnswerVerdict
import com.example.data.model.ExamLanguage
import com.example.data.model.ExamTemplateMetadata
import com.example.data.model.ParsedQrInfo
import com.example.data.model.QuestionType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min

private const val TAG = "AiExamsRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

interface AiExamsEngine {
    suspend fun analyzeTemplatePages(
        pages: List<Bitmap>,
        fileName: String,
        localOcrHint: String,
        detectedQr: ParsedQrInfo?,
    ): ExamTemplateMetadata

    suspend fun arrangeAndGeneratePaper(
        language: ExamLanguage,
        examTitle: String,
        className: String,
        subjectName: String,
        timeAllowed: String,
        totalMarks: Int,
        instructions: List<String>,
        manualQuestions: List<AiExamQuestion>,
        template: ExamTemplateMetadata?,
        includeQrCode: Boolean,
    ): AiGeneratedPaper

    suspend fun extractPaperTextOcr(
        pages: List<Bitmap>,
        languageHint: ExamLanguage,
        localLatinPreScan: String,
    ): String

    suspend fun evaluateAnswerSheet(
        pages: List<Bitmap>,
        reviewedStudentText: String,
        teacherAnswerKey: String,
        examTitle: String,
        className: String,
        subjectName: String,
        studentName: String,
        rollNumber: String,
        studentId: String,
        examId: String,
        language: ExamLanguage,
        qrInfo: ParsedQrInfo?,
    ): AiPaperEvaluationResult
}

/**
 * Production AI Exams engine powered exclusively by Firebase AI Logic (`Firebase.ai`),
 * using `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with split-timeout automatic failover to
 * `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
 */
class FirebaseAiExamsRepository : AiExamsEngine {

    private val templateSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "language" to Schema.enumeration(listOf("ENGLISH", "URDU")),
                "examTitle" to Schema.string(description = "Examination title found on the paper header"),
                "className" to Schema.string(description = "Class or grade level"),
                "subjectName" to Schema.string(description = "Subject name"),
                "timeAllowed" to Schema.string(description = "Allowed duration, e.g., 2 Hours"),
                "totalMarks" to Schema.integer(description = "Total marks as an integer"),
                "instructions" to Schema.array(Schema.string(), "Examination instructions"),
                "sectionStyleSummary" to Schema.string(description = "Short description of template section layout & formatting"),
                "extractedSampleText" to Schema.string(description = "Clean OCR transcription of sample header/questions")
            ),
            optionalProperties = listOf("instructions", "extractedSampleText")
        )
    }

    private val paperSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "examTitle" to Schema.string(),
                "className" to Schema.string(),
                "subjectName" to Schema.string(),
                "timeAllowed" to Schema.string(),
                "totalMarks" to Schema.integer(),
                "instructions" to Schema.array(Schema.string()),
                "questions" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "type" to Schema.enumeration(listOf("MCQ", "SHORT", "LONG")),
                            "prompt" to Schema.string(description = "Polished question statement in requested language"),
                            "options" to Schema.array(Schema.string(), "4 options for MCQ, empty for SHORT/LONG"),
                            "marks" to Schema.integer(description = "Marks allocated to this question")
                        ),
                        optionalProperties = listOf("options")
                    )
                )
            )
        )
    }

    private val evaluationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "overallFeedback" to Schema.string(description = "Overall assessment summary for teacher & student"),
                "questionResults" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "questionNumber" to Schema.integer(),
                            "questionTitle" to Schema.string(),
                            "studentAnswerSummary" to Schema.string(),
                            "expectedKeySummary" to Schema.string(),
                            "verdict" to Schema.enumeration(listOf("CORRECT", "INCOMPLETE", "INCORRECT")),
                            "maxMarks" to Schema.double(),
                            "suggestedMarks" to Schema.double(),
                            "feedback" to Schema.string()
                        )
                    )
                )
            )
        )
    }

    private val primaryTemplateModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, templateSchema) }
    private val fallbackTemplateModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, templateSchema) }

    private val primaryPaperModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, paperSchema) }
    private val fallbackPaperModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, paperSchema) }

    private val primaryOcrModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackOcrModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryEvalModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, evaluationSchema) }
    private val fallbackEvalModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, evaluationSchema) }

    private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun downscaleForAiPayload(bitmap: Bitmap, maxDim: Int = 1150): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    override suspend fun analyzeTemplatePages(
        pages: List<Bitmap>,
        fileName: String,
        localOcrHint: String,
        detectedQr: ParsedQrInfo?,
    ): ExamTemplateMetadata {
        val samplePages = pages.take(2).map { downscaleForAiPayload(it) }
        val promptContent = content {
            text(
                """
                Analyze this Jamiah examination paper template ($fileName) and extract its structure cleanly.
                Read any English or Urdu right-to-left (RTL) text accurately.
                Identify language (ENGLISH or URDU), exam title, class name, subject name, time allowed,
                total marks, exam instructions, and summarize the section layout formatting style.
                Local OCR hint (may be empty or partial for Urdu): $localOcrHint
                """.trimIndent()
            )
            samplePages.forEach { image(it) }
        }

        val jsonStr = runWithFallback(primaryTemplateModel, fallbackTemplateModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonStr.isBlank()) {
            throw IllegalStateException("AI returned an empty template analysis response.")
        }

        val obj = JSONObject(jsonStr)
        val lang = if (obj.optString("language").equals("URDU", ignoreCase = true)) {
            ExamLanguage.URDU
        } else {
            ExamLanguage.ENGLISH
        }
        val instrArr = obj.optJSONArray("instructions") ?: JSONArray()
        val instructions = (0 until instrArr.length()).mapNotNull { idx ->
            instrArr.optString(idx).trim().takeIf { it.isNotEmpty() }
        }

        return ExamTemplateMetadata(
            sourceFileName = fileName,
            pageCount = pages.size,
            detectedLanguage = lang,
            detectedExamTitle = obj.optString("examTitle").trim(),
            detectedClassName = obj.optString("className").trim(),
            detectedSubjectName = obj.optString("subjectName").trim(),
            detectedTimeAllowed = obj.optString("timeAllowed").trim(),
            detectedTotalMarks = obj.optInt("totalMarks", 0).takeIf { it > 0 },
            detectedInstructions = instructions,
            sectionStyleSummary = obj.optString("sectionStyleSummary").trim(),
            extractedSampleText = obj.optString("extractedSampleText").trim(),
            qrInfo = detectedQr,
            previewBitmap = pages.firstOrNull(),
        )
    }

    override suspend fun arrangeAndGeneratePaper(
        language: ExamLanguage,
        examTitle: String,
        className: String,
        subjectName: String,
        timeAllowed: String,
        totalMarks: Int,
        instructions: List<String>,
        manualQuestions: List<AiExamQuestion>,
        template: ExamTemplateMetadata?,
        includeQrCode: Boolean,
    ): AiGeneratedPaper {
        require(manualQuestions.isNotEmpty()) { "Please enter at least one question before generating." }

        val qInputJson = JSONArray().apply {
            manualQuestions.forEach { q ->
                put(
                    JSONObject().apply {
                        put("type", q.type.name)
                        put("prompt", q.prompt)
                        put("marks", q.marks)
                        if (q.options.isNotEmpty()) {
                            put("options", JSONArray(q.options))
                        }
                    }
                )
            }
        }

        val templateContext = if (template != null) {
            """
            Reference Template Info (${template.sourceFileName}):
            - Style summary: ${template.sectionStyleSummary}
            - Sample wording: ${template.extractedSampleText.take(600)}
            """.trimIndent()
        } else {
            "Use the official Jamiah Muhammadia Badaria three-section examination layout (MCQs, Short Questions, Long Questions)."
        }

        val prompt = """
            Arrange and format a professional Jamiah Muhammadia Badaria examination paper.
            Requirements:
            - Language: ${language.name} (${if (language == ExamLanguage.URDU) "Write proper Urdu RTL text cleanly" else "Write proper academic English"})
            - Institution: ${if (language == ExamLanguage.URDU) "جامعہ محمدیہ بدریہ" else "Jamiah Muhammadia Badaria"}
            - Motto: علم • عمل • اصلاح
            - Exam Title: $examTitle
            - Class: $className
            - Subject: $subjectName
            - Time Allowed: $timeAllowed
            - Target Total Marks: $totalMarks
            - Instructions: ${instructions.joinToString("; ")}
            - $templateContext

            Teacher's entered questions JSON:
            $qInputJson

            Tasks:
            1. Preserve every question the teacher entered without inventing unrelated extra questions.
            2. Order questions logically by section: MCQ first, then SHORT, then LONG.
            3. Ensure marks across all questions are clean positive integers that sum accurately to $totalMarks if adjustment was requested or keep teacher marks intact if they already match $totalMarks.
            4. Clean up punctuation, mathematical symbols, and ensure MCQs have 4 crisp options.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryPaperModel, fallbackPaperModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonStr.isBlank()) {
            throw IllegalStateException("AI returned an empty exam paper.")
        }

        val obj = JSONObject(jsonStr)
        val qArr = obj.optJSONArray("questions") ?: JSONArray()
        val arrangedQuestions = (0 until qArr.length()).map { idx ->
            val qObj = qArr.getJSONObject(idx)
            val qType = when (qObj.optString("type").uppercase()) {
                "MCQ" -> QuestionType.MCQ
                "SHORT" -> QuestionType.SHORT
                else -> QuestionType.LONG
            }
            val optArr = qObj.optJSONArray("options") ?: JSONArray()
            val opts = (0 until optArr.length()).mapNotNull { oIdx ->
                optArr.optString(oIdx).trim().takeIf { it.isNotEmpty() }
            }
            AiExamQuestion(
                type = qType,
                prompt = qObj.optString("prompt").trim(),
                options = if (qType == QuestionType.MCQ) opts else emptyList(),
                marks = qObj.optInt("marks", 1).coerceAtLeast(1),
            )
        }

        val instrArr = obj.optJSONArray("instructions") ?: JSONArray()
        val arrangedInstructions = (0 until instrArr.length()).mapNotNull { i ->
            instrArr.optString(i).trim().takeIf { it.isNotEmpty() }
        }.ifEmpty { instructions }

        val computedTotal = arrangedQuestions.sumOf { it.marks }.takeIf { it > 0 } ?: totalMarks

        return AiGeneratedPaper(
            instituteName = "Jamiah Muhammadia Badaria",
            urduInstituteName = "جامعہ محمدیہ بدریہ",
            motto = "علم • عمل • اصلاح",
            language = language,
            examTitle = obj.optString("examTitle").ifBlank { examTitle },
            className = obj.optString("className").ifBlank { className },
            subjectName = obj.optString("subjectName").ifBlank { subjectName },
            timeAllowed = obj.optString("timeAllowed").ifBlank { timeAllowed },
            totalMarks = computedTotal,
            instructions = arrangedInstructions,
            questions = arrangedQuestions,
            includeQrCode = includeQrCode,
            templateSummary = template?.sectionStyleSummary.orEmpty(),
        )
    }

    override suspend fun extractPaperTextOcr(
        pages: List<Bitmap>,
        languageHint: ExamLanguage,
        localLatinPreScan: String,
    ): String {
        require(pages.isNotEmpty()) { "Please upload or scan at least one answer sheet page." }
        val scaledPages = pages.take(6).map { downscaleForAiPayload(it, maxDim = 1280) }
        val promptContent = content {
            text(
                """
                Perform accurate bilingual OCR on these scanned/uploaded student answer sheet page(s).
                Primary language hint: ${languageHint.name}.
                Instructions:
                - Accurately transcribe BOTH printed and handwritten text.
                - Preserve English text and Urdu right-to-left (RTL) text cleanly in natural reading order.
                - Keep question numbers (e.g., Q.1, Q.2, سوال 1, سوال 2) intact.
                - Do NOT invent words that are not visible; mark genuinely illegible words as [illegible].
                ${if (localLatinPreScan.isNotBlank()) "Local English pre-scan hint:\n$localLatinPreScan" else ""}
                """.trimIndent()
            )
            scaledPages.forEachIndexed { idx, bmp ->
                text("Page ${idx + 1}:")
                image(bmp)
            }
        }

        val extracted = runWithFallback(primaryOcrModel, fallbackOcrModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                }
            }
            buf.toString().trim()
        }
        if (extracted.isBlank()) {
            throw IllegalStateException("OCR could not extract readable text from the document.")
        }
        return extracted
    }

    override suspend fun evaluateAnswerSheet(
        pages: List<Bitmap>,
        reviewedStudentText: String,
        teacherAnswerKey: String,
        examTitle: String,
        className: String,
        subjectName: String,
        studentName: String,
        rollNumber: String,
        studentId: String,
        examId: String,
        language: ExamLanguage,
        qrInfo: ParsedQrInfo?,
    ): AiPaperEvaluationResult {
        require(teacherAnswerKey.isNotBlank()) { "Please enter the teacher's answer key." }
        require(reviewedStudentText.isNotBlank() || pages.isNotEmpty()) {
            "Please scan or upload a student answer sheet first."
        }

        val scaledPages = pages.take(min(pages.size, 4)).map { downscaleForAiPayload(it, maxDim = 1100) }
        val promptContent = content {
            text(
                """
                You are an academic examiner assisting a teacher at Jamiah Muhammadia Badaria.
                Compare the student's answer sheet against the Teacher's Answer Key and evaluate EVERY question.

                Metadata:
                - Language: ${language.name}
                - Subject: $subjectName | Class: $className | Exam: $examTitle

                Teacher's Answer Key (with question numbers and marks):
                $teacherAnswerKey

                Teacher-Reviewed Student OCR Transcript:
                $reviewedStudentText

                Instructions:
                1. Evaluate question by question strictly against the Teacher's Answer Key.
                2. Classify each question verdict as CORRECT, INCOMPLETE, or INCORRECT.
                3. Award fair suggestedMarks (0.0 to maxMarks) matching each question's max marks in the answer key.
                4. Provide clear, concise, constructive feedback per question and an overallFeedback summary.
                5. Support English and Urdu RTL accurately.
                """.trimIndent()
            )
            scaledPages.forEach { image(it) }
        }

        val jsonStr = runWithFallback(primaryEvalModel, fallbackEvalModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonStr.isBlank()) {
            throw IllegalStateException("AI returned an empty evaluation result.")
        }

        val obj = JSONObject(jsonStr)
        val overallFeedback = obj.optString("overallFeedback").trim()
        val arr = obj.optJSONArray("questionResults") ?: JSONArray()
        val results = (0 until arr.length()).map { idx ->
            val item = arr.getJSONObject(idx)
            val verdict = when (item.optString("verdict").uppercase()) {
                "CORRECT" -> AnswerVerdict.CORRECT
                "INCOMPLETE" -> AnswerVerdict.INCOMPLETE
                else -> AnswerVerdict.INCORRECT
            }
            val maxM = item.optDouble("maxMarks", 1.0).coerceAtLeast(0.5)
            val sugM = item.optDouble("suggestedMarks", 0.0).coerceIn(0.0, maxM)
            AiGradedQuestionResult(
                questionNumber = item.optInt("questionNumber", idx + 1),
                questionTitle = item.optString("questionTitle").ifBlank { "Question ${idx + 1}" },
                studentAnswerSummary = item.optString("studentAnswerSummary").trim(),
                expectedKeySummary = item.optString("expectedKeySummary").trim(),
                verdict = verdict,
                maxMarks = maxM,
                suggestedMarks = sugM,
                approvedMarks = sugM,
                feedback = item.optString("feedback").trim(),
            )
        }

        return AiPaperEvaluationResult(
            studentId = studentId,
            studentName = studentName,
            rollNumber = rollNumber,
            examId = examId,
            examTitle = examTitle,
            className = className,
            subjectName = subjectName,
            language = language,
            qrInfo = qrInfo,
            extractedAnswerText = reviewedStudentText,
            teacherReviewedText = reviewedStudentText,
            overallFeedback = overallFeedback,
            questionResults = results,
            approvedByTeacher = false,
        )
    }
}

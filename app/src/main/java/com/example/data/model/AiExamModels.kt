package com.example.data.model

import android.graphics.Bitmap
import android.net.Uri
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class ExamLanguage(val displayLabel: String, val urduLabel: String) {
    ENGLISH("English", "انگریزی"),
    URDU("Urdu", "اردو");
}

enum class QuestionType(val label: String, val urduSectionTitle: String, val englishSectionTitle: String) {
    MCQ("MCQ", "حصہ اول: (معروضی سوالات)", "Section A – Multiple Choice Questions"),
    FILL_BLANK("Fill in the Blank", "حصہ دوم: (خالی جگہ پر کریں)", "Section B – Fill in the Blanks"),
    TRUE_FALSE("True / False", "حصہ سوم: (صحیح / غلط)", "Section C – True / False"),
    SHORT("Short Question", "حصہ چہارم: (مختصر جوابات کے سوالات)", "Section D – Short Answer Questions"),
    LONG("Long Question", "حصہ پنجم: (تفصیلی جوابات کے سوالات)", "Section E – Long Answer Questions");

    fun defaultMarks(): Int = when (this) {
        MCQ, FILL_BLANK, TRUE_FALSE -> 1
        SHORT -> 3
        LONG -> 5
    }

    fun defaultAnswerLines(): Int = when (this) {
        MCQ, FILL_BLANK, TRUE_FALSE -> 0
        SHORT -> 3
        LONG -> 6
    }
}

enum class AnswerVerdict(val label: String, val urduLabel: String) {
    CORRECT("Correct", "درست"),
    INCOMPLETE("Partial", "جزوی / نامکمل"),
    INCORRECT("Incorrect", "غلط"),
    UNCERTAIN("Review Needed", "نظر ثانی درکار");
}

enum class RecognitionConfidenceLevel(val label: String, val guidance: String) {
    HIGH("High Confidence", "Eligible for automatic rule-based checking"),
    MEDIUM("Medium Confidence", "Highlighted for teacher verification"),
    LOW("Low Confidence", "Recognition uncertain — teacher correction required");
}

data class AiExamQuestion(
    val id: String = UUID.randomUUID().toString(),
    val type: QuestionType,
    val prompt: String,
    val options: List<String> = emptyList(),
    val marks: Int = type.defaultMarks(),
    val marksSpecifiedExplicitly: Boolean = true,
    val originalNumberLabel: String = "",
    val expectedAnswerLines: Int = type.defaultAnswerLines(),
    val answerKeyHint: String = "",
    val acceptedAlternatives: List<String> = emptyList(),
    val acceptedKeywords: List<String> = emptyList(),
    val rubricPoints: List<String> = emptyList(),
)

data class PaperMarksValidation(
    val declaredTotalMarks: Int? = null,
    val calculatedTotalMarks: Int = 0,
    val sectionTotals: Map<QuestionType, Int> = emptyMap(),
    val missingMarksQuestionIndices: List<Int> = emptyList(),
    val hasMismatch: Boolean = false,
    val warnings: List<String> = emptyList(),
) {
    val isClean: Boolean
        get() = calculatedTotalMarks > 0 && !hasMismatch && missingMarksQuestionIndices.isEmpty()
}

data class QuestionBankItem(
    val id: String = UUID.randomUUID().toString(),
    val className: String = "10th",
    val subjectName: String = "General",
    val chapterName: String = "Chapter 1",
    val examType: String = "Annual",
    val type: QuestionType = QuestionType.SHORT,
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val marks: Int = 5,
    val answerKey: String = "",
    val keywords: List<String> = emptyList(),
)

data class ParsedQrInfo(
    val rawValue: String,
    val formatLabel: String = "QR_CODE",
    val isValid: Boolean = false,
    val studentId: String? = null,
    val rollNumber: String? = null,
    val examId: String? = null,
    val paperInfo: String? = null,
    val errorNote: String? = null,
    val extraFields: Map<String, String> = emptyMap(),
)

object QrInfoParser {
    private val controlCharRegex = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\uFFFD]")

    fun parse(rawValue: String?, formatLabel: String = "QR_CODE"): ParsedQrInfo {
        val raw = rawValue?.trim().orEmpty()
        if (raw.isEmpty()) {
            return ParsedQrInfo(
                rawValue = "",
                formatLabel = formatLabel,
                isValid = false,
                errorNote = "QR code is empty or unreadable."
            )
        }
        if (controlCharRegex.containsMatchIn(raw)) {
            return ParsedQrInfo(
                rawValue = raw,
                formatLabel = formatLabel,
                isValid = false,
                errorNote = "Damaged or unreadable QR data detected."
            )
        }

        val fields = linkedMapOf<String, String>()

        if (raw.startsWith("{") && raw.endsWith("}")) {
            val jsonParsed = runCatching {
                val obj = JSONObject(raw)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.opt(k)?.toString()?.trim().orEmpty()
                    if (v.isNotEmpty() && v != "null") {
                        fields[k] = v
                    }
                }
            }
            if (jsonParsed.isFailure) {
                return ParsedQrInfo(
                    rawValue = raw,
                    formatLabel = formatLabel,
                    isValid = false,
                    errorNote = "Malformed JSON inside QR code."
                )
            }
        } else {
            val queryPart = raw.substringAfter("?", raw)
            val tokens = queryPart.split('&', '|', ';', '\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            var foundPairs = 0
            tokens.forEach { token ->
                val sepIdx = when {
                    token.contains('=') -> token.indexOf('=')
                    token.contains(':') && !token.startsWith("http", ignoreCase = true) -> token.indexOf(':')
                    else -> -1
                }
                if (sepIdx > 0 && sepIdx < token.lastIndex) {
                    val key = Uri.decode(token.substring(0, sepIdx).trim())
                    val value = Uri.decode(token.substring(sepIdx + 1).trim())
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        fields[key] = value
                        foundPairs++
                    }
                }
            }
            if (foundPairs == 0 && !raw.startsWith("http", ignoreCase = true)) {
                if (raw.length > 512) {
                    return ParsedQrInfo(
                        rawValue = raw.take(120),
                        formatLabel = formatLabel,
                        isValid = false,
                        errorNote = "Unrecognized QR payload format."
                    )
                }
            }
        }

        fun findField(vararg candidateKeys: String): String? {
            for ((k, v) in fields) {
                val normalized = k.lowercase().replace("_", "").replace("-", "").replace(" ", "")
                if (candidateKeys.any { normalized == it }) {
                    return v
                }
            }
            return null
        }

        val studentId = findField("studentid", "stuid", "sid", "uid")
        val rollNumber = findField("rollnumber", "rollno", "roll", "rno")
        val examId = findField("examid", "examinationid", "eid")
        val paperInfo = findField("paperinfo", "paperid", "paper", "title", "subject", "examname")
            ?: listOfNotNull(
                findField("examtitle", "exam"),
                findField("subjectname", "subject"),
                findField("classname", "class")
            ).takeIf { it.isNotEmpty() }?.joinToString(" • ")

        val recognizedKeys = setOf(
            "studentid", "stuid", "sid", "uid",
            "rollnumber", "rollno", "roll", "rno",
            "examid", "examinationid", "eid",
            "paperinfo", "paperid", "paper"
        )
        val extra = fields.filterKeys { k ->
            val norm = k.lowercase().replace("_", "").replace("-", "").replace(" ", "")
            norm !in recognizedKeys
        }

        return ParsedQrInfo(
            rawValue = raw,
            formatLabel = formatLabel,
            isValid = true,
            studentId = studentId,
            rollNumber = rollNumber,
            examId = examId,
            paperInfo = paperInfo,
            extraFields = extra
        )
    }
}

data class ExamTemplateMetadata(
    val sourceFileName: String,
    val pageCount: Int = 1,
    val detectedLanguage: ExamLanguage = ExamLanguage.ENGLISH,
    val detectedExamTitle: String = "",
    val detectedClassName: String = "",
    val detectedSubjectName: String = "",
    val detectedTimeAllowed: String = "",
    val detectedTotalMarks: Int? = null,
    val detectedInstructions: List<String> = emptyList(),
    val sectionStyleSummary: String = "",
    val extractedSampleText: String = "",
    val qrInfo: ParsedQrInfo? = null,
    val previewBitmap: Bitmap? = null,
)

data class AiGeneratedPaper(
    val paperId: String = "JMB-EXM-${System.currentTimeMillis() % 100000}",
    val instituteName: String = "Jamiah Muhammadia Badaria",
    val urduInstituteName: String = "جامعہ محمدیہ بدریہ",
    val motto: String = "علم • عمل • اصلاح",
    val englishSubtitle: String = "Knowledge • Discipline • Excellence",
    val language: ExamLanguage = ExamLanguage.ENGLISH,
    val examTitle: String = "Annual Examination – 2026",
    val className: String = "",
    val subjectName: String = "",
    val examDate: String = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()),
    val timeAllowed: String = "2 Hours",
    val totalMarks: Int = 100,
    val instructions: List<String> = emptyList(),
    val questions: List<AiExamQuestion> = emptyList(),
    val includeQrCode: Boolean = true,
    val includeAnswerSpaces: Boolean = true,
    val templateSummary: String = "",
    val rawPastedText: String = "",
    val marksValidation: PaperMarksValidation = PaperMarksValidation(),
)

data class RecognizedWordToken(
    val text: String,
    val confidence: Float,
    val isUncertain: Boolean,
)

data class RecognizedAnswerRegion(
    val id: String = UUID.randomUUID().toString(),
    val pageIndex: Int = 0,
    val regionIndex: Int = 0,
    val detectedQuestionNumber: Int? = null,
    val questionNumberConfirmed: Boolean = true,
    val rawText: String = "",
    val editedText: String = rawText,
    val confidenceScore: Float = 0f,
    val confidenceLevel: RecognitionConfidenceLevel = RecognitionConfidenceLevel.LOW,
    val words: List<RecognizedWordToken> = emptyList(),
    val uncertainWords: List<String> = emptyList(),
    val isBlankRegion: Boolean = false,
    val hasHandwritingInk: Boolean = true,
    val isUrduUnsupportedFallback: Boolean = false,
    val isTeacherApproved: Boolean = false,
    val engineSource: String = "ML Kit HTR + Region Pipeline",
    val regionBoundsNormalized: FloatArray? = null,
    val cropPreviewBitmap: Bitmap? = null,
)

data class HandwritingRecognitionReport(
    val language: ExamLanguage = ExamLanguage.ENGLISH,
    val fullRecognizedText: String = "",
    val regions: List<RecognizedAnswerRegion> = emptyList(),
    val overallConfidencePercent: Int = 0,
    val overallConfidenceLevel: RecognitionConfidenceLevel = RecognitionConfidenceLevel.LOW,
    val highConfidenceCount: Int = 0,
    val mediumConfidenceCount: Int = 0,
    val lowConfidenceCount: Int = 0,
    val blankCount: Int = 0,
    val questionNumberWarnings: List<String> = emptyList(),
    val engineCapabilityNote: String = "",
)

data class AiGradedQuestionResult(
    val questionNumber: Int,
    val questionTitle: String,
    val questionType: QuestionType = QuestionType.SHORT,
    val studentAnswerSummary: String,
    val expectedKeySummary: String,
    val verdict: AnswerVerdict,
    val maxMarks: Double,
    val suggestedMarks: Double,
    val approvedMarks: Double,
    val feedback: String,
    val recognitionConfidenceScore: Float = 1.0f,
    val recognitionConfidenceLevel: RecognitionConfidenceLevel = RecognitionConfidenceLevel.HIGH,
    val uncertainWords: List<String> = emptyList(),
    val isUncertain: Boolean = false,
    val isTeacherApproved: Boolean = false,
)

data class AiPaperEvaluationResult(
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val className: String = "",
    val subjectName: String = "",
    val language: ExamLanguage = ExamLanguage.ENGLISH,
    val qrInfo: ParsedQrInfo? = null,
    val extractedAnswerText: String = "",
    val teacherReviewedText: String = "",
    val overallFeedback: String = "",
    val questionResults: List<AiGradedQuestionResult> = emptyList(),
    val passingPercentage: Double = 40.0,
    val recognitionConfidencePercent: Int = 0,
    val approvedByTeacher: Boolean = false,
) {
    val totalMaxMarks: Double get() = questionResults.sumOf { it.maxMarks }
    val totalSuggestedMarks: Double get() = questionResults.sumOf { it.suggestedMarks }
    val totalApprovedMarks: Double get() = questionResults.sumOf { it.approvedMarks }
    val percentage: Double
        get() = if (totalMaxMarks > 0.0) (totalApprovedMarks / totalMaxMarks) * 100.0 else 0.0
    val isPassed: Boolean
        get() = totalMaxMarks > 0.0 && percentage >= passingPercentage
    val sectionTotals: Map<QuestionType, Pair<Double, Double>>
        get() = questionResults.groupBy { it.questionType }.mapValues { (_, list) ->
            list.sumOf { it.approvedMarks } to list.sumOf { it.maxMarks }
        }
    val correctCount: Int get() = questionResults.count { it.verdict == AnswerVerdict.CORRECT }
    val partialCount: Int get() = questionResults.count { it.verdict == AnswerVerdict.INCOMPLETE }
    val incorrectCount: Int get() = questionResults.count { it.verdict == AnswerVerdict.INCORRECT }
    val uncertainCount: Int get() = questionResults.count { it.isUncertain || it.verdict == AnswerVerdict.UNCERTAIN }
}

enum class DiagnosticStatus {
    PENDING,
    PASSED,
    FAILED
}

data class DiagnosticItem(
    val id: Int,
    val title: String,
    val description: String,
    val status: DiagnosticStatus = DiagnosticStatus.PENDING,
    val detailMessage: String = "",
)

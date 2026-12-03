package com.example.data.model

import android.graphics.Bitmap
import android.net.Uri
import org.json.JSONObject
import java.util.UUID

enum class ExamLanguage(val displayLabel: String, val urduLabel: String) {
    ENGLISH("English", "انگریزی"),
    URDU("Urdu", "اردو");
}

enum class QuestionType(val label: String, val urduSectionTitle: String, val englishSectionTitle: String) {
    MCQ("MCQ", "حصہ اول: (معروضی سوالات)", "Section – A (Multiple Choice Questions)"),
    SHORT("Short Question", "حصہ دوم: (مختصر جوابات کے سوالات)", "Section – B (Short Answer Questions)"),
    LONG("Long Question", "حصہ سوم: (تفصیلی جوابات کے سوالات)", "Section – C (Long Answer Questions)"),
}

enum class AnswerVerdict(val label: String, val urduLabel: String) {
    CORRECT("Correct", "درست"),
    INCOMPLETE("Incomplete", "نامکمل"),
    INCORRECT("Incorrect", "غلط"),
}

data class AiExamQuestion(
    val id: String = UUID.randomUUID().toString(),
    val type: QuestionType,
    val prompt: String,
    val options: List<String> = emptyList(),
    val marks: Int = when (type) {
        QuestionType.MCQ -> 1
        QuestionType.SHORT -> 5
        QuestionType.LONG -> 10
    },
    val answerKeyHint: String = "",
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

    /**
     * Parses whatever structured fields genuinely exist inside a decoded QR payload without
     * fabricating missing attributes. Returns [ParsedQrInfo.isValid] = false on blank,
     * binary/corrupt, or unreadable data.
     */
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

        // 1. Try JSON payload first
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
            // 2. Try URI query params or pipe/semicolon/newline/comma delimited key=value or key:value pairs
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
                // Single plain identifier — expose strictly as raw/paperInfo if non-corrupt ASCII/Unicode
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
    val englishSubtitle: String = "Knowledge • Character • Service",
    val language: ExamLanguage = ExamLanguage.ENGLISH,
    val examTitle: String = "Annual Examination – 2026",
    val className: String = "",
    val subjectName: String = "",
    val timeAllowed: String = "2 Hours",
    val totalMarks: Int = 100,
    val instructions: List<String> = emptyList(),
    val questions: List<AiExamQuestion> = emptyList(),
    val includeQrCode: Boolean = true,
    val templateSummary: String = "",
)

data class AiGradedQuestionResult(
    val questionNumber: Int,
    val questionTitle: String,
    val studentAnswerSummary: String,
    val expectedKeySummary: String,
    val verdict: AnswerVerdict,
    val maxMarks: Double,
    val suggestedMarks: Double,
    val approvedMarks: Double,
    val feedback: String,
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
    val approvedByTeacher: Boolean = false,
) {
    val totalMaxMarks: Double get() = questionResults.sumOf { it.maxMarks }
    val totalSuggestedMarks: Double get() = questionResults.sumOf { it.suggestedMarks }
    val totalApprovedMarks: Double get() = questionResults.sumOf { it.approvedMarks }
    val percentage: Double
        get() = if (totalMaxMarks > 0.0) (totalApprovedMarks / totalMaxMarks) * 100.0 else 0.0
}

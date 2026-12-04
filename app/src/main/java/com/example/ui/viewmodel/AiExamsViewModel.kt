package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.AiPaperEvaluationResult
import com.example.data.model.DiagnosticItem
import com.example.data.model.ExamLanguage
import com.example.data.model.ParsedQrInfo
import com.example.data.model.QuestionBankItem
import com.example.data.model.QuestionType
import com.example.util.ComputerizedCheckingEngine
import com.example.util.FirebaseDiagnosticRunner
import com.example.util.PreloadedQuestionBank
import com.example.util.QrAndDocumentVisionHelper
import com.example.util.RawPaperParser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

private const val VM_TAG = "AiExamsViewModel"

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class PaperGeneratorUiState(
    val language: ExamLanguage = ExamLanguage.ENGLISH,
    val examTitle: String = "Annual Examination – 2026",
    val className: String = "10th",
    val subjectName: String = "Mathematics",
    val chapterName: String = "All Chapters",
    val examType: String = "Annual Examination",
    val timeAllowed: String = "2 Hours",
    val totalMarksText: String = "100",
    val instructionsText: String = "Attempt all questions.\nWrite neatly and legibly.\nAll questions carry marks as indicated.",
    val includeQrCode: Boolean = true,
    val rawPastedText: String = "",
    val questions: List<AiExamQuestion> = emptyList(),
    val questionBank: List<QuestionBankItem> = PreloadedQuestionBank.sampleBank,
    val selectedBankIds: Set<String> = emptySet(),
    val generatedPaperState: AiTaskState<AiGeneratedPaper> = AiTaskState.Idle,
    val isSavingPaper: Boolean = false,
    val paperSavedSuccess: Boolean = false,
)

data class PaperCheckingUiState(
    val language: ExamLanguage = ExamLanguage.ENGLISH,
    val sheetPages: List<Bitmap> = emptyList(),
    val detectedQr: ParsedQrInfo? = null,
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val examId: String = "",
    val examTitle: String = "Annual Examination – 2026",
    val className: String = "10th",
    val subjectName: String = "Mathematics",
    val teacherAnswerKey: String = "",
    val ocrState: AiTaskState<String> = AiTaskState.Idle,
    val reviewedOcrText: String = "",
    val evaluationState: AiTaskState<AiPaperEvaluationResult> = AiTaskState.Idle,
    val isSavingResult: Boolean = false,
    val resultSavedSuccess: Boolean = false,
)

data class DiagnosticsUiState(
    val isRunning: Boolean = false,
    val items: List<DiagnosticItem> = emptyList(),
    val errorNote: String? = null,
)

class AiExamsViewModel : ViewModel() {

    private val _generatorState = MutableStateFlow(PaperGeneratorUiState())
    val generatorState: StateFlow<PaperGeneratorUiState> = _generatorState.asStateFlow()

    private val _checkingState = MutableStateFlow(PaperCheckingUiState())
    val checkingState: StateFlow<PaperCheckingUiState> = _checkingState.asStateFlow()

    private val _diagnosticsState = MutableStateFlow(DiagnosticsUiState())
    val diagnosticsState: StateFlow<DiagnosticsUiState> = _diagnosticsState.asStateFlow()

    init {
        // Pre-populate with default questions for convenience
        val defaultQuestions = PreloadedQuestionBank.sampleBank.take(3).map { item ->
            AiExamQuestion(
                id = item.id,
                type = item.type,
                prompt = item.prompt,
                options = item.options,
                marks = item.marks,
                answerKeyHint = item.answerKey,
                acceptedKeywords = item.keywords
            )
        }
        _generatorState.update { it.copy(questions = defaultQuestions) }
    }

    // --- Paper Generator Operations (100% Computerized, NO AI) ---

    fun setGeneratorLanguage(lang: ExamLanguage) {
        _generatorState.update { curr ->
            val updatedTitle = if (curr.examTitle == "Annual Examination – 2026" && lang == ExamLanguage.URDU) {
                "سالانہ امتحان – 2026"
            } else if (curr.examTitle == "سالانہ امتحان – 2026" && lang == ExamLanguage.ENGLISH) {
                "Annual Examination – 2026"
            } else curr.examTitle

            val updatedInstr = if (lang == ExamLanguage.URDU && curr.instructionsText.startsWith("Attempt all")) {
                "تمام سوالات کے جوابات دیں۔\nصاف اور واضح لکھیں۔\nہر سوال کے سامنے اس کے نمبر درج ہیں۔"
            } else if (lang == ExamLanguage.ENGLISH && curr.instructionsText.startsWith("تمام سوالات")) {
                "Attempt all questions.\nWrite neatly and legibly.\nAll questions carry marks as indicated."
            } else curr.instructionsText

            val updatedTime = if (lang == ExamLanguage.URDU && curr.timeAllowed == "2 Hours") "2 گھنٹے"
            else if (lang == ExamLanguage.ENGLISH && curr.timeAllowed == "2 گھنٹے") "2 Hours"
            else curr.timeAllowed

            curr.copy(
                language = lang,
                examTitle = updatedTitle,
                instructionsText = updatedInstr,
                timeAllowed = updatedTime
            )
        }
    }

    fun updateGeneratorMetadata(
        examTitle: String? = null,
        className: String? = null,
        subjectName: String? = null,
        chapterName: String? = null,
        examType: String? = null,
        timeAllowed: String? = null,
        totalMarksText: String? = null,
        instructionsText: String? = null,
        includeQrCode: Boolean? = null,
    ) {
        _generatorState.update { curr ->
            curr.copy(
                examTitle = examTitle ?: curr.examTitle,
                className = className ?: curr.className,
                subjectName = subjectName ?: curr.subjectName,
                chapterName = chapterName ?: curr.chapterName,
                examType = examType ?: curr.examType,
                timeAllowed = timeAllowed ?: curr.timeAllowed,
                totalMarksText = totalMarksText ?: curr.totalMarksText,
                instructionsText = instructionsText ?: curr.instructionsText,
                includeQrCode = includeQrCode ?: curr.includeQrCode,
                paperSavedSuccess = false
            )
        }
    }

    fun updateRawPastedText(text: String) {
        _generatorState.update { it.copy(rawPastedText = text) }
    }

    fun parseRawMaterialAndAssemblePaper() {
        val snap = _generatorState.value
        val raw = snap.rawPastedText.trim()
        if (raw.isBlank()) {
            _generatorState.update {
                it.copy(generatedPaperState = AiTaskState.Error("Please paste raw examination material into the editor first."))
            }
            return
        }

        val parsed = RawPaperParser.parseRawText(raw, snap.language)
        _generatorState.update { curr ->
            curr.copy(
                examTitle = parsed.examTitle.ifBlank { curr.examTitle },
                className = parsed.className.ifBlank { curr.className },
                subjectName = parsed.subjectName.ifBlank { curr.subjectName },
                timeAllowed = parsed.timeAllowed.ifBlank { curr.timeAllowed },
                totalMarksText = parsed.totalMarks.toString(),
                instructionsText = parsed.instructions.joinToString("\n"),
                questions = parsed.questions.ifEmpty { curr.questions },
                generatedPaperState = AiTaskState.Success(parsed),
                paperSavedSuccess = false
            )
        }
    }

    fun assemblePaperFromQuestions() {
        val snap = _generatorState.value
        if (snap.questions.isEmpty()) {
            _generatorState.update {
                it.copy(generatedPaperState = AiTaskState.Error("Please add at least one question to assemble the paper."))
            }
            return
        }

        val targetMarks = snap.totalMarksText.trim().toIntOrNull()
            ?: snap.questions.sumOf { it.marks }.coerceAtLeast(1)

        val instructionsList = snap.instructionsText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        val assembled = AiGeneratedPaper(
            instituteName = "Jamiah Muhammadia Badaria",
            urduInstituteName = "جامعہ محمدیہ بدریہ",
            motto = "علم • عمل • اصلاح",
            language = snap.language,
            examTitle = snap.examTitle.ifBlank { "Annual Examination – 2026" },
            className = snap.className.ifBlank { "General" },
            subjectName = snap.subjectName.ifBlank { "General Studies" },
            timeAllowed = snap.timeAllowed.ifBlank { "2 Hours" },
            totalMarks = targetMarks,
            instructions = instructionsList,
            questions = snap.questions.sortedBy { it.type.ordinal },
            includeQrCode = snap.includeQrCode,
            rawPastedText = snap.rawPastedText
        )
        _generatorState.update {
            it.copy(
                generatedPaperState = AiTaskState.Success(assembled),
                paperSavedSuccess = false
            )
        }
    }

    fun addOrUpdateQuestion(question: AiExamQuestion) {
        _generatorState.update { curr ->
            val existingIdx = curr.questions.indexOfFirst { it.id == question.id }
            val next = if (existingIdx >= 0) {
                curr.questions.toMutableList().apply { set(existingIdx, question) }
            } else {
                curr.questions + question
            }
            curr.copy(questions = next, paperSavedSuccess = false)
        }
        assemblePaperFromQuestions()
    }

    fun removeQuestion(questionId: String) {
        _generatorState.update { curr ->
            curr.copy(questions = curr.questions.filterNot { it.id == questionId }, paperSavedSuccess = false)
        }
        assemblePaperFromQuestions()
    }

    fun moveQuestionUp(index: Int) {
        if (index <= 0) return
        _generatorState.update { curr ->
            val list = curr.questions.toMutableList()
            val temp = list[index]
            list[index] = list[index - 1]
            list[index - 1] = temp
            curr.copy(questions = list)
        }
        assemblePaperFromQuestions()
    }

    fun moveQuestionDown(index: Int) {
        val currList = _generatorState.value.questions
        if (index < 0 || index >= currList.lastIndex) return
        _generatorState.update { curr ->
            val list = curr.questions.toMutableList()
            val temp = list[index]
            list[index] = list[index + 1]
            list[index + 1] = temp
            curr.copy(questions = list)
        }
        assemblePaperFromQuestions()
    }

    fun addQuestionFromBank(item: QuestionBankItem) {
        val newQ = AiExamQuestion(
            id = UUID.randomUUID().toString(),
            type = item.type,
            prompt = item.prompt,
            options = item.options,
            marks = item.marks,
            answerKeyHint = item.answerKey,
            acceptedKeywords = item.keywords
        )
        addOrUpdateQuestion(newQ)
    }

    fun autoAssembleFromPattern(selectedClass: String, selectedSubject: String) {
        val filtered = PreloadedQuestionBank.sampleBank.filter {
            it.className.equals(selectedClass, ignoreCase = true) &&
                it.subjectName.equals(selectedSubject, ignoreCase = true)
        }.ifEmpty { PreloadedQuestionBank.sampleBank }

        val assembledQuestions = filtered.map { item ->
            AiExamQuestion(
                id = UUID.randomUUID().toString(),
                type = item.type,
                prompt = item.prompt,
                options = item.options,
                marks = item.marks,
                answerKeyHint = item.answerKey,
                acceptedKeywords = item.keywords
            )
        }
        _generatorState.update { curr ->
            curr.copy(
                className = selectedClass,
                subjectName = selectedSubject,
                questions = assembledQuestions,
                totalMarksText = assembledQuestions.sumOf { it.marks }.toString()
            )
        }
        assemblePaperFromQuestions()
    }

    fun savePaperToFirestore(context: Context) {
        val paper = (_generatorState.value.generatedPaperState as? AiTaskState.Success)?.data ?: return
        _generatorState.update { it.copy(isSavingPaper = true, paperSavedSuccess = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val dbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrNull().orEmpty()
                    val db = if (dbId.isNotBlank()) FirebaseFirestore.getInstance(dbId) else FirebaseFirestore.getInstance()

                    val data = hashMapOf(
                        "paperId" to paper.paperId,
                        "examTitle" to paper.examTitle,
                        "className" to paper.className,
                        "subjectName" to paper.subjectName,
                        "timeAllowed" to paper.timeAllowed,
                        "totalMarks" to paper.totalMarks,
                        "language" to paper.language.name,
                        "instructions" to paper.instructions,
                        "questionCount" to paper.questions.size,
                        "rawPastedText" to paper.rawPastedText,
                        "updatedAt" to System.currentTimeMillis()
                    )
                    db.collection("exam_papers").document(paper.paperId).set(data, SetOptions.merge()).await()
                }
                _generatorState.update { it.copy(isSavingPaper = false, paperSavedSuccess = true) }
            } catch (e: Exception) {
                Log.e(VM_TAG, "Failed to save paper to Firestore", e)
                _generatorState.update { it.copy(isSavingPaper = false, paperSavedSuccess = false) }
            }
        }
    }

    fun updateGeneratedPaperDirect(paper: AiGeneratedPaper) {
        _generatorState.update { it.copy(generatedPaperState = AiTaskState.Success(paper)) }
    }

    // --- Paper Checking Operations (100% Computerized Engine, NO AI) ---

    fun setCheckingLanguage(lang: ExamLanguage) {
        _checkingState.update { it.copy(language = lang) }
    }

    fun updateCheckingMetadata(
        studentId: String? = null,
        studentName: String? = null,
        rollNumber: String? = null,
        examId: String? = null,
        examTitle: String? = null,
        className: String? = null,
        subjectName: String? = null,
        teacherAnswerKey: String? = null,
        reviewedOcrText: String? = null,
    ) {
        _checkingState.update { curr ->
            curr.copy(
                studentId = studentId ?: curr.studentId,
                studentName = studentName ?: curr.studentName,
                rollNumber = rollNumber ?: curr.rollNumber,
                examId = examId ?: curr.examId,
                examTitle = examTitle ?: curr.examTitle,
                className = className ?: curr.className,
                subjectName = subjectName ?: curr.subjectName,
                teacherAnswerKey = teacherAnswerKey ?: curr.teacherAnswerKey,
                reviewedOcrText = reviewedOcrText ?: curr.reviewedOcrText,
                resultSavedSuccess = false
            )
        }
    }

    fun importAnswerSheetPdf(context: Context, pdfUri: Uri) {
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val rendered = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.renderPdfAndScanQr(context, pdfUri, maxPages = 6).getOrThrow()
                }
                val ocrBuffer = StringBuilder()
                withContext(Dispatchers.IO) {
                    for ((idx, bmp) in rendered.pages.withIndex()) {
                        val text = QrAndDocumentVisionHelper.extractLocalLatinText(bmp)
                        if (text.isNotBlank()) {
                            ocrBuffer.append("--- Page ${idx + 1} ---\n").append(text).append("\n\n")
                        }
                    }
                }
                val finalOcr = ocrBuffer.toString().trim()
                applyPagesAndLocalOcr(rendered.pages, rendered.detectedQr, finalOcr)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "PDF OCR extraction failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "Failed to read PDF document."))
                }
            }
        }
    }

    fun importAnswerSheetImage(context: Context, imageUri: Uri) {
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val (bmp, qr) = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.loadImageAndScanQr(context, imageUri).getOrThrow()
                }
                val localOcr = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.extractLocalLatinText(bmp)
                }
                applyPagesAndLocalOcr(listOf(bmp), qr, localOcr)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Image OCR extraction failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "Failed to read image document."))
                }
            }
        }
    }

    fun importScannedAnswerSheets(pages: List<Bitmap>, detectedQr: ParsedQrInfo?) {
        if (pages.isEmpty()) return
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val ocrBuf = StringBuilder()
                withContext(Dispatchers.IO) {
                    for ((idx, bmp) in pages.withIndex()) {
                        val txt = QrAndDocumentVisionHelper.extractLocalLatinText(bmp)
                        if (txt.isNotBlank()) {
                            ocrBuf.append("--- Page ${idx + 1} ---\n").append(txt).append("\n\n")
                        }
                    }
                }
                applyPagesAndLocalOcr(pages, detectedQr, ocrBuf.toString().trim())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Scanned pages OCR failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "OCR failed on scanned pages."))
                }
            }
        }
    }

    private fun applyPagesAndLocalOcr(pages: List<Bitmap>, qr: ParsedQrInfo?, ocrText: String) {
        _checkingState.update { curr ->
            val validQr = qr?.takeIf { it.isValid }
            curr.copy(
                sheetPages = pages,
                detectedQr = qr ?: curr.detectedQr,
                studentId = validQr?.studentId ?: curr.studentId,
                rollNumber = validQr?.rollNumber ?: curr.rollNumber,
                examId = validQr?.examId ?: curr.examId,
                subjectName = validQr?.extraFields?.get("subject") ?: curr.subjectName,
                className = validQr?.extraFields?.get("class") ?: curr.className,
                ocrState = AiTaskState.Success(ocrText),
                reviewedOcrText = ocrText.ifBlank { curr.reviewedOcrText },
                evaluationState = AiTaskState.Idle,
                resultSavedSuccess = false
            )
        }
    }

    fun runComputerizedEvaluation() {
        val snap = _checkingState.value
        if (snap.teacherAnswerKey.isBlank()) {
            _checkingState.update {
                it.copy(evaluationState = AiTaskState.Error("Please enter the teacher's answer key or marking scheme."))
            }
            return
        }
        if (snap.reviewedOcrText.isBlank() && snap.sheetPages.isEmpty()) {
            _checkingState.update {
                it.copy(evaluationState = AiTaskState.Error("Please scan or enter student answers first."))
            }
            return
        }

        _checkingState.update { it.copy(evaluationState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    ComputerizedCheckingEngine.evaluateAnswers(
                        studentTranscript = snap.reviewedOcrText,
                        teacherAnswerKey = snap.teacherAnswerKey,
                        examTitle = snap.examTitle,
                        className = snap.className,
                        subjectName = snap.subjectName,
                        studentName = snap.studentName,
                        rollNumber = snap.rollNumber,
                        studentId = snap.studentId,
                        examId = snap.examId,
                        language = snap.language,
                        qrInfo = snap.detectedQr
                    )
                }
                _checkingState.update {
                    it.copy(
                        evaluationState = AiTaskState.Success(result),
                        resultSavedSuccess = false
                    )
                }
            } catch (e: Exception) {
                Log.e(VM_TAG, "Computerized evaluation error", e)
                _checkingState.update {
                    it.copy(evaluationState = AiTaskState.Error("Evaluation error: ${e.localizedMessage}"))
                }
            }
        }
    }

    fun updateQuestionApprovedMarks(questionNumber: Int, newMarks: Double) {
        val currEval = (_checkingState.value.evaluationState as? AiTaskState.Success)?.data ?: return
        val updatedList = currEval.questionResults.map { q ->
            if (q.questionNumber == questionNumber) {
                q.copy(
                    approvedMarks = newMarks.coerceIn(0.0, q.maxMarks),
                    isUncertain = false
                )
            } else q
        }
        _checkingState.update {
            it.copy(evaluationState = AiTaskState.Success(currEval.copy(questionResults = updatedList)))
        }
    }

    fun approveEvaluationResult() {
        val currEval = (_checkingState.value.evaluationState as? AiTaskState.Success)?.data ?: return
        _checkingState.update {
            it.copy(evaluationState = AiTaskState.Success(currEval.copy(approvedByTeacher = true)))
        }
    }

    fun saveEvaluationResultToFirestore(context: Context) {
        val result = (_checkingState.value.evaluationState as? AiTaskState.Success)?.data ?: return
        _checkingState.update { it.copy(isSavingResult = true, resultSavedSuccess = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val dbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrNull().orEmpty()
                    val db = if (dbId.isNotBlank()) FirebaseFirestore.getInstance(dbId) else FirebaseFirestore.getInstance()

                    val resultId = "RES-${result.rollNumber.ifBlank { result.studentId }}-${System.currentTimeMillis() % 100000}"
                    val data = hashMapOf(
                        "resultId" to resultId,
                        "studentId" to result.studentId,
                        "studentName" to result.studentName,
                        "rollNumber" to result.rollNumber,
                        "examId" to result.examId,
                        "examTitle" to result.examTitle,
                        "className" to result.className,
                        "subjectName" to result.subjectName,
                        "totalMaxMarks" to result.totalMaxMarks,
                        "totalObtainedMarks" to result.totalApprovedMarks,
                        "percentage" to result.percentage,
                        "approvedByTeacher" to result.approvedByTeacher,
                        "timestamp" to System.currentTimeMillis()
                    )
                    db.collection("exam_results").document(resultId).set(data, SetOptions.merge()).await()
                }
                _checkingState.update { it.copy(isSavingResult = false, resultSavedSuccess = true) }
            } catch (e: Exception) {
                Log.e(VM_TAG, "Failed to save exam result to Firestore", e)
                _checkingState.update { it.copy(isSavingResult = false, resultSavedSuccess = false) }
            }
        }
    }

    // --- Firebase Diagnostics Self-Test ---

    fun runDiagnostics(context: Context) {
        _diagnosticsState.update { it.copy(isRunning = true, errorNote = null) }
        viewModelScope.launch {
            try {
                val tests = FirebaseDiagnosticRunner.runFullDiagnostics(context)
                _diagnosticsState.update { it.copy(isRunning = false, items = tests) }
            } catch (e: Exception) {
                _diagnosticsState.update { it.copy(isRunning = false, errorNote = e.localizedMessage) }
            }
        }
    }
}

package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiExamsEngine
import com.example.ai.FirebaseAiExamsRepository
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.AiPaperEvaluationResult
import com.example.data.model.ExamLanguage
import com.example.data.model.ExamTemplateMetadata
import com.example.data.model.ParsedQrInfo
import com.example.data.model.QuestionType
import com.example.util.QrAndDocumentVisionHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

private const val AI_EXAMS_VM_TAG = "AiExamsViewModel"

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class PaperGeneratorUiState(
    val language: ExamLanguage = ExamLanguage.ENGLISH,
    val examTitle: String = "Annual Examination – 2026",
    val className: String = "",
    val subjectName: String = "",
    val timeAllowed: String = "2 Hours",
    val totalMarksText: String = "100",
    val instructionsText: String = "Attempt all questions.\nWrite neatly and legibly.\nAll questions carry marks as indicated.",
    val includeQrCode: Boolean = true,
    val questions: List<AiExamQuestion> = emptyList(),
    val templateAnalysisState: AiTaskState<ExamTemplateMetadata> = AiTaskState.Idle,
    val generatedPaperState: AiTaskState<AiGeneratedPaper> = AiTaskState.Idle,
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
    val className: String = "",
    val subjectName: String = "",
    val teacherAnswerKey: String = "",
    val ocrState: AiTaskState<String> = AiTaskState.Idle,
    val reviewedOcrText: String = "",
    val evaluationState: AiTaskState<AiPaperEvaluationResult> = AiTaskState.Idle,
)

class AiExamsViewModel(
    private val aiEngine: AiExamsEngine = FirebaseAiExamsRepository(),
) : ViewModel() {

    private val _generatorState = MutableStateFlow(PaperGeneratorUiState())
    val generatorState: StateFlow<PaperGeneratorUiState> = _generatorState.asStateFlow()

    private val _checkingState = MutableStateFlow(PaperCheckingUiState())
    val checkingState: StateFlow<PaperCheckingUiState> = _checkingState.asStateFlow()

    private val templateLock = AtomicBoolean(false)
    private val generateLock = AtomicBoolean(false)
    private val ocrLock = AtomicBoolean(false)
    private val evalLock = AtomicBoolean(false)

    // --- Paper Generator Form Updates ---

    fun setGeneratorLanguage(lang: ExamLanguage) {
        _generatorState.update { curr ->
            val updatedTitle = if (curr.examTitle == "Annual Examination – 2026" && lang == ExamLanguage.URDU) {
                "سالانہ امتحان – 2026"
            } else if (curr.examTitle == "سالانہ امتحان – 2026" && lang == ExamLanguage.ENGLISH) {
                "Annual Examination – 2026"
            } else {
                curr.examTitle
            }
            val updatedInstr = if (lang == ExamLanguage.URDU && curr.instructionsText.startsWith("Attempt all")) {
                "تمام سوالات کے جوابات دیں۔\nصاف اور واضح لکھیں۔\nہر سوال کے سامنے اس کے نمبر درج ہیں۔"
            } else if (lang == ExamLanguage.ENGLISH && curr.instructionsText.startsWith("تمام سوالات")) {
                "Attempt all questions.\nWrite neatly and legibly.\nAll questions carry marks as indicated."
            } else {
                curr.instructionsText
            }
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
                timeAllowed = timeAllowed ?: curr.timeAllowed,
                totalMarksText = totalMarksText ?: curr.totalMarksText,
                instructionsText = instructionsText ?: curr.instructionsText,
                includeQrCode = includeQrCode ?: curr.includeQrCode,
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
            curr.copy(questions = next)
        }
    }

    fun removeQuestion(questionId: String) {
        _generatorState.update { curr ->
            curr.copy(questions = curr.questions.filterNot { it.id == questionId })
        }
    }

    fun updateGeneratedPaperDirect(paper: AiGeneratedPaper) {
        _generatorState.update { it.copy(generatedPaperState = AiTaskState.Success(paper)) }
    }

    fun importTemplatePdf(context: Context, pdfUri: Uri, fileName: String) {
        if (!templateLock.compareAndSet(false, true)) return
        _generatorState.update { it.copy(templateAnalysisState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val rendered = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.renderPdfAndScanQr(context, pdfUri, maxPages = 3).getOrThrow()
                }
                analyzeTemplateBitmapsInternal(
                    pages = rendered.pages,
                    fileName = fileName.ifBlank { "Template.pdf" },
                    localHint = rendered.localOcrSample,
                    detectedQr = rendered.detectedQr
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_EXAMS_VM_TAG, "Template PDF analysis timed out", e)
                _generatorState.update {
                    it.copy(templateAnalysisState = AiTaskState.Error("Template analysis timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_EXAMS_VM_TAG, "Template PDF import failed", e)
                _generatorState.update {
                    it.copy(templateAnalysisState = AiTaskState.Error(e.localizedMessage ?: "Failed to read PDF template."))
                }
            } finally {
                templateLock.set(false)
            }
        }
    }

    fun importTemplateScannedPages(pages: List<Bitmap>, detectedQr: ParsedQrInfo?) {
        if (pages.isEmpty() || !templateLock.compareAndSet(false, true)) return
        _generatorState.update { it.copy(templateAnalysisState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val localHint = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.extractLocalLatinText(pages.first())
                }
                analyzeTemplateBitmapsInternal(
                    pages = pages,
                    fileName = "Scanned Template (${pages.size} page${if (pages.size == 1) "" else "s"})",
                    localHint = localHint,
                    detectedQr = detectedQr
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_EXAMS_VM_TAG, "Scanned template analysis timed out", e)
                _generatorState.update {
                    it.copy(templateAnalysisState = AiTaskState.Error("Template analysis timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_EXAMS_VM_TAG, "Scanned template import failed", e)
                _generatorState.update {
                    it.copy(templateAnalysisState = AiTaskState.Error(e.localizedMessage ?: "Failed to analyze scanned template."))
                }
            } finally {
                templateLock.set(false)
            }
        }
    }

    private suspend fun analyzeTemplateBitmapsInternal(
        pages: List<Bitmap>,
        fileName: String,
        localHint: String,
        detectedQr: ParsedQrInfo?,
    ) {
        val metadata = withContext(Dispatchers.IO) {
            aiEngine.analyzeTemplatePages(pages, fileName, localHint, detectedQr)
        }
        _generatorState.update { curr ->
            curr.copy(
                language = metadata.detectedLanguage,
                examTitle = metadata.detectedExamTitle.ifBlank { curr.examTitle },
                className = metadata.detectedClassName.ifBlank { curr.className },
                subjectName = metadata.detectedSubjectName.ifBlank { curr.subjectName },
                timeAllowed = metadata.detectedTimeAllowed.ifBlank { curr.timeAllowed },
                totalMarksText = metadata.detectedTotalMarks?.toString() ?: curr.totalMarksText,
                instructionsText = if (metadata.detectedInstructions.isNotEmpty()) {
                    metadata.detectedInstructions.joinToString("\n")
                } else {
                    curr.instructionsText
                },
                templateAnalysisState = AiTaskState.Success(metadata)
            )
        }
    }

    fun generateAiPaper() {
        val snap = _generatorState.value
        if (snap.questions.isEmpty()) {
            _generatorState.update {
                it.copy(generatedPaperState = AiTaskState.Error("Please add at least one MCQ, Short, or Long question."))
            }
            return
        }
        if (!generateLock.compareAndSet(false, true)) return
        _generatorState.update { it.copy(generatedPaperState = AiTaskState.Loading) }

        viewModelScope.launch {
            try {
                val instructions = snap.instructionsText
                    .lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val targetMarks = snap.totalMarksText.trim().toIntOrNull()
                    ?: snap.questions.sumOf { it.marks }.coerceAtLeast(1)
                val template = (snap.templateAnalysisState as? AiTaskState.Success)?.data

                val paper = withContext(Dispatchers.IO) {
                    aiEngine.arrangeAndGeneratePaper(
                        language = snap.language,
                        examTitle = snap.examTitle.ifBlank { "Annual Examination – 2026" },
                        className = snap.className.ifBlank { "General" },
                        subjectName = snap.subjectName.ifBlank { "General Studies" },
                        timeAllowed = snap.timeAllowed.ifBlank { "2 Hours" },
                        totalMarks = targetMarks,
                        instructions = instructions,
                        manualQuestions = snap.questions,
                        template = template,
                        includeQrCode = snap.includeQrCode,
                    )
                }
                _generatorState.update { it.copy(generatedPaperState = AiTaskState.Success(paper)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_EXAMS_VM_TAG, "Paper generation timed out", e)
                _generatorState.update {
                    it.copy(generatedPaperState = AiTaskState.Error("AI Paper generation timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_EXAMS_VM_TAG, "AI Paper generation failed", e)
                _generatorState.update {
                    it.copy(generatedPaperState = AiTaskState.Error(e.localizedMessage ?: "Failed to generate exam paper."))
                }
            } finally {
                generateLock.set(false)
            }
        }
    }

    // --- Paper Checking State & Actions ---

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
            )
        }
    }

    fun importAnswerSheetPdf(context: Context, pdfUri: Uri) {
        if (!ocrLock.compareAndSet(false, true)) return
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val rendered = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.renderPdfAndScanQr(context, pdfUri, maxPages = 6).getOrThrow()
                }
                applyPagesAndRunOcr(rendered.pages, rendered.detectedQr, rendered.localOcrSample)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_EXAMS_VM_TAG, "Answer sheet OCR timed out", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error("OCR timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_EXAMS_VM_TAG, "Answer sheet PDF OCR failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "Failed to process PDF answer sheet."))
                }
            } finally {
                ocrLock.set(false)
            }
        }
    }

    fun importAnswerSheetImage(context: Context, imageUri: Uri) {
        if (!ocrLock.compareAndSet(false, true)) return
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val (bmp, qr) = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.loadImageAndScanQr(context, imageUri).getOrThrow()
                }
                val localLatin = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.extractLocalLatinText(bmp)
                }
                applyPagesAndRunOcr(listOf(bmp), qr, localLatin)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_EXAMS_VM_TAG, "Image answer sheet OCR timed out", e)
                _checkingState.update { it.copy(ocrState = AiTaskState.Error("OCR timed out. Please try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_EXAMS_VM_TAG, "Image answer sheet OCR failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "Failed to read answer sheet image."))
                }
            } finally {
                ocrLock.set(false)
            }
        }
    }

    fun importScannedAnswerSheets(pages: List<Bitmap>, detectedQr: ParsedQrInfo?) {
        if (pages.isEmpty() || !ocrLock.compareAndSet(false, true)) return
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val localLatin = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.extractLocalLatinText(pages.first())
                }
                applyPagesAndRunOcr(pages, detectedQr, localLatin)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_EXAMS_VM_TAG, "Scanned answer sheet OCR timed out", e)
                _checkingState.update { it.copy(ocrState = AiTaskState.Error("OCR timed out. Please try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_EXAMS_VM_TAG, "Scanned answer sheet OCR failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "OCR failed on scanned pages."))
                }
            } finally {
                ocrLock.set(false)
            }
        }
    }

    private suspend fun applyPagesAndRunOcr(
        pages: List<Bitmap>,
        qr: ParsedQrInfo?,
        localLatinSample: String,
    ) {
        _checkingState.update { curr ->
            // Strictly populate ONLY fields genuinely decoded from valid QR (never invent missing fields)
            val validQr = qr?.takeIf { it.isValid }
            curr.copy(
                sheetPages = pages,
                detectedQr = qr ?: curr.detectedQr,
                studentId = validQr?.studentId ?: curr.studentId,
                rollNumber = validQr?.rollNumber ?: curr.rollNumber,
                examId = validQr?.examId ?: curr.examId,
                subjectName = validQr?.extraFields?.get("subject") ?: curr.subjectName,
                className = validQr?.extraFields?.get("class") ?: curr.className,
                evaluationState = AiTaskState.Idle,
            )
        }

        val ocrText = withContext(Dispatchers.IO) {
            aiEngine.extractPaperTextOcr(
                pages = pages,
                languageHint = _checkingState.value.language,
                localLatinPreScan = localLatinSample
            )
        }
        _checkingState.update {
            it.copy(
                ocrState = AiTaskState.Success(ocrText),
                reviewedOcrText = ocrText
            )
        }
    }

    fun runAiEvaluation() {
        val snap = _checkingState.value
        if (snap.teacherAnswerKey.isBlank()) {
            _checkingState.update {
                it.copy(evaluationState = AiTaskState.Error("Please enter the teacher's answer key before evaluating."))
            }
            return
        }
        if (snap.sheetPages.isEmpty() && snap.reviewedOcrText.isBlank()) {
            _checkingState.update {
                it.copy(evaluationState = AiTaskState.Error("Please scan or upload a student answer sheet first."))
            }
            return
        }
        if (!evalLock.compareAndSet(false, true)) return
        _checkingState.update { it.copy(evaluationState = AiTaskState.Loading) }

        viewModelScope.launch {
            try {
                val res = withContext(Dispatchers.IO) {
                    aiEngine.evaluateAnswerSheet(
                        pages = snap.sheetPages,
                        reviewedStudentText = snap.reviewedOcrText,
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
                _checkingState.update { it.copy(evaluationState = AiTaskState.Success(res)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_EXAMS_VM_TAG, "AI paper evaluation timed out", e)
                _checkingState.update {
                    it.copy(evaluationState = AiTaskState.Error("AI evaluation timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_EXAMS_VM_TAG, "AI paper evaluation failed", e)
                _checkingState.update {
                    it.copy(evaluationState = AiTaskState.Error(e.localizedMessage ?: "Failed to evaluate answer sheet."))
                }
            } finally {
                evalLock.set(false)
            }
        }
    }

    fun updateQuestionApprovedMarks(questionNumber: Int, newMarks: Double) {
        val currEval = (_checkingState.value.evaluationState as? AiTaskState.Success)?.data ?: return
        val updatedList = currEval.questionResults.map { q ->
            if (q.questionNumber == questionNumber) {
                q.copy(approvedMarks = newMarks.coerceIn(0.0, q.maxMarks))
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
}

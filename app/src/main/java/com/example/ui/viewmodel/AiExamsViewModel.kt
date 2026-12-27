package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.AiPaperEvaluationResult
import com.example.data.model.DiagnosticItem
import com.example.data.model.ExamLanguage
import com.example.data.model.HandwritingRecognitionReport
import com.example.data.model.PaperMarksValidation
import com.example.data.model.ParsedQrInfo
import com.example.data.model.QuestionBankItem
import com.example.data.model.QuestionType
import com.example.data.model.RecognitionConfidenceLevel
import com.example.ui.theme.BlueSemantic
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    val examDate: String = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()),
    val timeAllowed: String = "2 Hours",
    val totalMarksText: String = "",
    val instructionsText: String = "Attempt all questions.\nWrite neatly and legibly.\nMarks are indicated against each question.",
    val includeQrCode: Boolean = true,
    val includeAnswerSpaces: Boolean = true,
    val rawPastedText: String = "",
    val importedFileName: String? = null,
    val questions: List<AiExamQuestion> = emptyList(),
    val marksValidation: PaperMarksValidation = PaperMarksValidation(),
    val questionBank: List<QuestionBankItem> = PreloadedQuestionBank.sampleBank,
    val selectedBankIds: Set<String> = emptySet(),
    val generatedPaperState: AiTaskState<AiGeneratedPaper> = AiTaskState.Idle,
    val isSavingPaper: Boolean = false,
    val paperSavedSuccess: Boolean = false,
)

data class PaperCheckingUiState(
    val language: ExamLanguage = ExamLanguage.ENGLISH,
    val sheetPages: List<Bitmap> = emptyList(),
    val selectedPageIndex: Int = 0,
    val detectedQr: ParsedQrInfo? = null,
    val recognitionReport: HandwritingRecognitionReport? = null,
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val examId: String = "",
    val examTitle: String = "Annual Examination – 2026",
    val className: String = "10th",
    val subjectName: String = "Mathematics",
    val passingPercentageText: String = "40",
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
        val defaultQuestions = PreloadedQuestionBank.sampleBank.take(4).map { item ->
            AiExamQuestion(
                id = item.id,
                type = item.type,
                prompt = item.prompt,
                options = item.options,
                marks = item.marks,
                marksSpecifiedExplicitly = true,
                expectedAnswerLines = item.type.defaultAnswerLines(),
                answerKeyHint = item.answerKey,
                acceptedKeywords = item.keywords
            )
        }
        val validation = RawPaperParser.validateMarks(defaultQuestions, null)
        _generatorState.update {
            it.copy(
                questions = defaultQuestions,
                totalMarksText = validation.calculatedTotalMarks.toString(),
                marksValidation = validation
            )
        }
    }

    // --- Paper Generator Operations (100% Deterministic, ZERO AI) ---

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
                "Attempt all questions.\nWrite neatly and legibly.\nMarks are indicated against each question."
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
        if (_generatorState.value.generatedPaperState is AiTaskState.Success) {
            assemblePaperFromQuestions()
        }
    }

    fun updateGeneratorMetadata(
        examTitle: String? = null,
        className: String? = null,
        subjectName: String? = null,
        chapterName: String? = null,
        examType: String? = null,
        examDate: String? = null,
        timeAllowed: String? = null,
        totalMarksText: String? = null,
        instructionsText: String? = null,
        includeQrCode: Boolean? = null,
        includeAnswerSpaces: Boolean? = null,
    ) {
        _generatorState.update { curr ->
            val nextMarksText = totalMarksText ?: curr.totalMarksText
            val validation = RawPaperParser.validateMarks(curr.questions, nextMarksText.trim().toIntOrNull())
            curr.copy(
                examTitle = examTitle ?: curr.examTitle,
                className = className ?: curr.className,
                subjectName = subjectName ?: curr.subjectName,
                chapterName = chapterName ?: curr.chapterName,
                examType = examType ?: curr.examType,
                examDate = examDate ?: curr.examDate,
                timeAllowed = timeAllowed ?: curr.timeAllowed,
                totalMarksText = nextMarksText,
                instructionsText = instructionsText ?: curr.instructionsText,
                includeQrCode = includeQrCode ?: curr.includeQrCode,
                includeAnswerSpaces = includeAnswerSpaces ?: curr.includeAnswerSpaces,
                marksValidation = validation,
                paperSavedSuccess = false
            )
        }
    }

    fun syncDeclaredMarksToCalculatedTotal() {
        _generatorState.update { curr ->
            val calc = curr.questions.sumOf { it.marks }
            val nextValidation = RawPaperParser.validateMarks(curr.questions, calc)
            curr.copy(
                totalMarksText = calc.toString(),
                marksValidation = nextValidation
            )
        }
        if (_generatorState.value.generatedPaperState is AiTaskState.Success) {
            assemblePaperFromQuestions()
        }
    }

    fun updateRawPastedText(text: String) {
        _generatorState.update { it.copy(rawPastedText = text) }
    }

    fun loadSampleFormatIntoEditor() {
        val sample = if (_generatorState.value.language == ExamLanguage.URDU) {
            """
            Subject: اسلامیات
            Class: دہم
            Exam: سالانہ امتحان – 2026
            Time: 2 گھنٹے
            Total Marks: 16
            
            Section A: MCQs (1 x 2 = 2)
            Q1. [1m] غزوہ خندق کا دوسرا نام کیا ہے؟ (الف) غزوہ احزاب (ب) غزوہ بدر (ج) غزوہ تبوک (د) غزوہ حنین
            Q2. [1m] قرآن مجید میں کل کتنی سورتیں ہیں؟ (الف) 110 (ب) 114 (ج) 120 (د) 99
            
            Section B: Short Questions
            Q3. [3m] حدیث شریف 'طلب العلم فریضۃ' کی مختصر تشریح لکھیں۔
            Q4. [3m] زکوٰۃ کے کوئی سے تین مصارف تحریر کریں۔
            
            Section C: Long Questions
            Q5. [8m] صبر و استقامت کی اہمیت قرآن و سنت کی روشنی میں تفصیل سے بیان کریں۔
            """.trimIndent()
        } else {
            """
            Subject: Mathematics
            Class: 10th Grade
            Exam: Annual Examination – 2026
            Time: 2 Hours
            Total Marks: 15
            
            Section A: MCQs (1 x 2 = 2)
            Q1. [1m] Standard form of a quadratic equation is: (A) ax^2 + bx + c = 0 (B) ax + b = 0 (C) ax^3 + b = 0 (D) x + y = 0
            Q2. [1m] Which of the following is the only even prime number? (A) 2 (B) 4 (C) 6 (D) 8
            
            Section B: Fill in the Blanks
            Q3. [1m] The sum of angles in any triangle equals _____ degrees.
            
            Section C: True / False
            Q4. [1m] Every rational number is a real number. (True/False)
            
            Section D: Short Questions
            Q5. [3m] Solve by factorization: x^2 - x - 20 = 0.
            Q6. [3m] Define a discriminant and state its formula.
            
            Section E: Long Questions
            Q7. [5m] Prove that the sum of the interior angles of a triangle is 180 degrees.
            """.trimIndent()
        }
        _generatorState.update { it.copy(rawPastedText = sample, importedFileName = null) }
    }

    fun importBulkQuestionsFromFile(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val (fileName, content) = withContext(Dispatchers.IO) {
                    val name = queryFileName(context, uri) ?: "question_bank.txt"
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read selected file.")
                    name to text
                }
                if (content.isBlank()) {
                    _generatorState.update {
                        it.copy(generatedPaperState = AiTaskState.Error("Selected file '$fileName' is empty."))
                    }
                    return@launch
                }
                val snap = _generatorState.value
                val parsed = RawPaperParser.parseImportedFileContent(content, fileName, snap.language)
                _generatorState.update { curr ->
                    curr.copy(
                        language = parsed.language,
                        examTitle = parsed.examTitle.ifBlank { curr.examTitle },
                        className = parsed.className.ifBlank { curr.className },
                        subjectName = parsed.subjectName.ifBlank { curr.subjectName },
                        timeAllowed = parsed.timeAllowed.ifBlank { curr.timeAllowed },
                        totalMarksText = parsed.totalMarks.toString(),
                        instructionsText = parsed.instructions.joinToString("\n"),
                        rawPastedText = content,
                        importedFileName = fileName,
                        questions = parsed.questions.ifEmpty { curr.questions },
                        marksValidation = parsed.marksValidation,
                        generatedPaperState = if (parsed.questions.isNotEmpty()) AiTaskState.Success(parsed) else AiTaskState.Error("No questions detected inside '$fileName'."),
                        paperSavedSuccess = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Bulk file import error", e)
                _generatorState.update {
                    it.copy(generatedPaperState = AiTaskState.Error(e.localizedMessage ?: "Unsupported or unreadable question file."))
                }
            }
        }
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }

    fun parseRawMaterialAndAssemblePaper() {
        val snap = _generatorState.value
        val raw = snap.rawPastedText.trim()
        if (raw.isBlank()) {
            _generatorState.update {
                it.copy(generatedPaperState = AiTaskState.Error("Please paste or import raw examination material first."))
            }
            return
        }

        val parsed = RawPaperParser.parseRawText(raw, snap.language).let { base ->
            if (snap.examDate.isNotBlank() && !raw.contains("Date:", ignoreCase = true) && !raw.contains("تاریخ:")) {
                base.copy(examDate = snap.examDate)
            } else base
        }
        val finalQuestions = parsed.questions.ifEmpty { snap.questions }
        val validation = RawPaperParser.validateMarks(
            finalQuestions,
            parsed.marksValidation.declaredTotalMarks ?: snap.totalMarksText.trim().toIntOrNull()
        )
        val assembled = parsed.copy(
            questions = finalQuestions,
            totalMarks = validation.declaredTotalMarks ?: validation.calculatedTotalMarks,
            marksValidation = validation,
            includeQrCode = snap.includeQrCode,
            includeAnswerSpaces = snap.includeAnswerSpaces
        )
        _generatorState.update { curr ->
            curr.copy(
                language = assembled.language,
                examTitle = assembled.examTitle.ifBlank { curr.examTitle },
                className = assembled.className.ifBlank { curr.className },
                subjectName = assembled.subjectName.ifBlank { curr.subjectName },
                examDate = assembled.examDate.ifBlank { curr.examDate },
                timeAllowed = assembled.timeAllowed.ifBlank { curr.timeAllowed },
                totalMarksText = (assembled.marksValidation.declaredTotalMarks ?: assembled.marksValidation.calculatedTotalMarks).toString(),
                instructionsText = assembled.instructions.joinToString("\n"),
                questions = finalQuestions,
                marksValidation = validation,
                generatedPaperState = if (finalQuestions.isNotEmpty()) AiTaskState.Success(assembled) else AiTaskState.Error("No questions detected. Start questions with Q1., Q2. or 1., 2."),
                paperSavedSuccess = false
            )
        }
    }

    fun assemblePaperFromQuestions() {
        val snap = _generatorState.value
        if (snap.questions.isEmpty()) {
            _generatorState.update {
                it.copy(generatedPaperState = AiTaskState.Error("Please add or paste at least one question to generate the paper."))
            }
            return
        }

        val sortedQuestions = snap.questions.sortedBy { it.type.ordinal }
        val declared = snap.totalMarksText.trim().toIntOrNull()
        val validation = RawPaperParser.validateMarks(sortedQuestions, declared)
        val targetMarks = declared ?: validation.calculatedTotalMarks.coerceAtLeast(1)
        val instructionsList = snap.instructionsText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        val assembled = AiGeneratedPaper(
            instituteName = "Jamiah Muhammadia Badaria",
            urduInstituteName = "جامعہ محمدیہ بدریہ",
            motto = "علم • عمل • اصلاح",
            englishSubtitle = "Knowledge • Discipline • Excellence",
            language = snap.language,
            examTitle = snap.examTitle.ifBlank { "Annual Examination – 2026" },
            className = snap.className.ifBlank { "General" },
            subjectName = snap.subjectName.ifBlank { "General Studies" },
            examDate = snap.examDate,
            timeAllowed = snap.timeAllowed.ifBlank { "2 Hours" },
            totalMarks = targetMarks,
            instructions = instructionsList,
            questions = sortedQuestions,
            includeQrCode = snap.includeQrCode,
            includeAnswerSpaces = snap.includeAnswerSpaces,
            rawPastedText = snap.rawPastedText,
            marksValidation = validation
        )
        _generatorState.update {
            it.copy(
                marksValidation = validation,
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
            val valRes = RawPaperParser.validateMarks(next, curr.totalMarksText.trim().toIntOrNull())
            curr.copy(questions = next, marksValidation = valRes, paperSavedSuccess = false)
        }
        assemblePaperFromQuestions()
    }

    fun removeQuestion(questionId: String) {
        _generatorState.update { curr ->
            val next = curr.questions.filterNot { it.id == questionId }
            val valRes = RawPaperParser.validateMarks(next, curr.totalMarksText.trim().toIntOrNull())
            curr.copy(questions = next, marksValidation = valRes, paperSavedSuccess = false)
        }
        if (_generatorState.value.questions.isNotEmpty()) {
            assemblePaperFromQuestions()
        } else {
            _generatorState.update { it.copy(generatedPaperState = AiTaskState.Idle) }
        }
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
            marksSpecifiedExplicitly = true,
            expectedAnswerLines = item.type.defaultAnswerLines(),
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
                marksSpecifiedExplicitly = true,
                expectedAnswerLines = item.type.defaultAnswerLines(),
                answerKeyHint = item.answerKey,
                acceptedKeywords = item.keywords
            )
        }
        val calcTotal = assembledQuestions.sumOf { it.marks }
        val validation = RawPaperParser.validateMarks(assembledQuestions, calcTotal)
        _generatorState.update { curr ->
            curr.copy(
                className = selectedClass,
                subjectName = selectedSubject,
                questions = assembledQuestions,
                totalMarksText = calcTotal.toString(),
                marksValidation = validation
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
                        "examDate" to paper.examDate,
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

    // --- Paper Checking & HTR Operations (100% Rule-Based Checking, ZERO AI) ---

    fun setCheckingLanguage(lang: ExamLanguage) {
        _checkingState.update { it.copy(language = lang) }
        if (_checkingState.value.sheetPages.isNotEmpty()) {
            reprocessScannedSheets()
        }
    }

    fun selectScannedPage(index: Int) {
        _checkingState.update { curr ->
            val clamped = index.coerceIn(0, (curr.sheetPages.size - 1).coerceAtLeast(0))
            curr.copy(selectedPageIndex = clamped)
        }
    }

    fun updateCheckingMetadata(
        studentId: String? = null,
        studentName: String? = null,
        rollNumber: String? = null,
        examId: String? = null,
        examTitle: String? = null,
        className: String? = null,
        subjectName: String? = null,
        passingPercentageText: String? = null,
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
                passingPercentageText = passingPercentageText ?: curr.passingPercentageText,
                teacherAnswerKey = teacherAnswerKey ?: curr.teacherAnswerKey,
                reviewedOcrText = reviewedOcrText ?: curr.reviewedOcrText,
                resultSavedSuccess = false
            )
        }
    }

    fun importAnswerSheetPdf(context: Context, pdfUri: Uri) {
        val lang = _checkingState.value.language
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val rendered = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.renderPdfAndScanQr(context, pdfUri, maxPages = 8).getOrThrow()
                }
                val report = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.recognizeHandwrittenAnswerSheets(rendered.pages, lang)
                }
                applyRecognitionResults(rendered.pages, rendered.detectedQr, report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "PDF HTR failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "Failed to process PDF document."))
                }
            }
        }
    }

    fun importAnswerSheetImage(context: Context, imageUri: Uri) {
        val lang = _checkingState.value.language
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val (bmp, qr) = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.loadImageAndScanQr(context, imageUri).getOrThrow()
                }
                val report = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.recognizeHandwrittenAnswerSheets(listOf(bmp), lang)
                }
                applyRecognitionResults(listOf(bmp), qr, report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Image HTR failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "Failed to process image."))
                }
            }
        }
    }

    fun importScannedAnswerSheets(pages: List<Bitmap>, detectedQr: ParsedQrInfo?) {
        if (pages.isEmpty()) return
        val lang = _checkingState.value.language
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val report = withContext(Dispatchers.IO) {
                    QrAndDocumentVisionHelper.recognizeHandwrittenAnswerSheets(pages, lang)
                }
                applyRecognitionResults(pages, detectedQr, report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Scanned pages HTR failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "Handwriting recognition failed on scanned pages."))
                }
            }
        }
    }

    fun rotateSelectedScannedPage90() {
        val snap = _checkingState.value
        val idx = snap.selectedPageIndex
        val page = snap.sheetPages.getOrNull(idx) ?: return
        viewModelScope.launch {
            val rotated = withContext(Dispatchers.IO) {
                QrAndDocumentVisionHelper.rotateBitmap90(page)
            }
            val updatedPages = snap.sheetPages.toMutableList().apply { set(idx, rotated) }
            _checkingState.update { it.copy(sheetPages = updatedPages) }
            reprocessScannedSheets()
        }
    }

    fun reprocessScannedSheets() {
        val snap = _checkingState.value
        if (snap.sheetPages.isEmpty()) return
        _checkingState.update { it.copy(ocrState = AiTaskState.Loading) }
        viewModelScope.launch {
            try {
                val (enhancedPages, report) = withContext(Dispatchers.IO) {
                    val processed = snap.sheetPages.map { bmp ->
                        val bounds = QrAndDocumentVisionHelper.detectDocumentBoundary(bmp)
                        QrAndDocumentVisionHelper.processScannedDocumentPage(bmp, bounds, enhanceContrast = true)
                    }
                    val rep = QrAndDocumentVisionHelper.recognizeHandwrittenAnswerSheets(processed, snap.language)
                    processed to rep
                }
                applyRecognitionResults(enhancedPages, snap.detectedQr, report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Reprocess HTR failed", e)
                _checkingState.update {
                    it.copy(ocrState = AiTaskState.Error(e.localizedMessage ?: "Reprocessing failed."))
                }
            }
        }
    }

    private fun applyRecognitionResults(
        pages: List<Bitmap>,
        qr: ParsedQrInfo?,
        report: HandwritingRecognitionReport,
    ) {
        _checkingState.update { curr ->
            val validQr = qr?.takeIf { it.isValid }
            val combinedText = report.fullRecognizedText.ifBlank {
                report.regions.mapNotNull { r ->
                    val txt = r.editedText.ifBlank { r.rawText }
                    if (txt.isBlank()) null else if (r.detectedQuestionNumber != null) "Q${r.detectedQuestionNumber}: $txt" else txt
                }.joinToString("\n")
            }
            curr.copy(
                sheetPages = pages,
                selectedPageIndex = 0,
                detectedQr = qr ?: curr.detectedQr,
                recognitionReport = report,
                studentId = validQr?.studentId ?: curr.studentId,
                rollNumber = validQr?.rollNumber ?: curr.rollNumber,
                examId = validQr?.examId ?: curr.examId,
                subjectName = validQr?.extraFields?.get("subject") ?: curr.subjectName,
                className = validQr?.extraFields?.get("class") ?: curr.className,
                ocrState = AiTaskState.Success(combinedText),
                reviewedOcrText = combinedText.ifBlank { curr.reviewedOcrText },
                evaluationState = AiTaskState.Idle,
                resultSavedSuccess = false
            )
        }
    }

    fun updateRecognizedRegion(
        regionId: String,
        newQuestionNumber: Int? = null,
        newEditedText: String? = null,
        approveRegion: Boolean? = null,
    ) {
        _checkingState.update { curr ->
            val report = curr.recognitionReport ?: return@update curr
            val updatedRegions = report.regions.map { r ->
                if (r.id == regionId) {
                    val approved = approveRegion ?: (newEditedText != null || r.isTeacherApproved)
                    r.copy(
                        detectedQuestionNumber = newQuestionNumber ?: r.detectedQuestionNumber,
                        questionNumberConfirmed = if (newQuestionNumber != null) true else r.questionNumberConfirmed,
                        editedText = newEditedText ?: r.editedText,
                        isTeacherApproved = approved,
                        isUrduUnsupportedFallback = if (approved && !(newEditedText ?: r.editedText).isBlank()) false else r.isUrduUnsupportedFallback,
                        confidenceLevel = if (approved) RecognitionConfidenceLevel.HIGH else r.confidenceLevel,
                        confidenceScore = if (approved) 1.0f else r.confidenceScore
                    )
                } else r
            }
            val syncedText = updatedRegions.mapNotNull { r ->
                val txt = r.editedText.ifBlank { r.rawText }
                if (txt.isBlank()) null else if (r.detectedQuestionNumber != null) "Q${r.detectedQuestionNumber}: $txt" else txt
            }.joinToString("\n")

            val updatedReport = report.copy(
                regions = updatedRegions,
                fullRecognizedText = syncedText,
                highConfidenceCount = updatedRegions.count { it.confidenceLevel == RecognitionConfidenceLevel.HIGH && !it.isBlankRegion },
                mediumConfidenceCount = updatedRegions.count { it.confidenceLevel == RecognitionConfidenceLevel.MEDIUM && !it.isBlankRegion },
                lowConfidenceCount = updatedRegions.count { it.confidenceLevel == RecognitionConfidenceLevel.LOW && !it.isBlankRegion }
            )
            curr.copy(
                recognitionReport = updatedReport,
                reviewedOcrText = syncedText.ifBlank { curr.reviewedOcrText },
                resultSavedSuccess = false
            )
        }
    }

    fun resetCheckingSession() {
        _checkingState.update { curr ->
            curr.copy(
                sheetPages = emptyList(),
                selectedPageIndex = 0,
                detectedQr = null,
                recognitionReport = null,
                ocrState = AiTaskState.Idle,
                reviewedOcrText = "",
                evaluationState = AiTaskState.Idle,
                resultSavedSuccess = false
            )
        }
    }

    fun runComputerizedEvaluation() {
        val snap = _checkingState.value
        if (snap.teacherAnswerKey.isBlank()) {
            _checkingState.update {
                it.copy(evaluationState = AiTaskState.Error("Please enter the teacher's answer key / marking scheme."))
            }
            return
        }
        val regions = snap.recognitionReport?.regions.orEmpty()
        if (snap.reviewedOcrText.isBlank() && regions.isEmpty() && snap.sheetPages.isEmpty()) {
            _checkingState.update {
                it.copy(evaluationState = AiTaskState.Error("Please scan, upload, or enter student answers first."))
            }
            return
        }

        val passPct = snap.passingPercentageText.toDoubleOrNull()?.coerceIn(1.0, 100.0) ?: 40.0
        try {
            val result = ComputerizedCheckingEngine.evaluateWithRecognitionRegions(
                regions = regions,
                fallbackTranscript = snap.reviewedOcrText,
                teacherAnswerKey = snap.teacherAnswerKey,
                examTitle = snap.examTitle,
                className = snap.className,
                subjectName = snap.subjectName,
                studentName = snap.studentName,
                rollNumber = snap.rollNumber,
                studentId = snap.studentId,
                examId = snap.examId,
                language = snap.language,
                passingPercentage = passPct,
                qrInfo = snap.detectedQr
            )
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

    fun updateQuestionApprovedMarks(questionNumber: Int, newMarks: Double) {
        val currEval = (_checkingState.value.evaluationState as? AiTaskState.Success)?.data ?: return
        val updatedList = currEval.questionResults.map { q ->
            if (q.questionNumber == questionNumber) {
                q.copy(
                    approvedMarks = newMarks.coerceIn(0.0, q.maxMarks),
                    isUncertain = false,
                    isTeacherApproved = true
                )
            } else q
        }
        _checkingState.update {
            it.copy(evaluationState = AiTaskState.Success(currEval.copy(questionResults = updatedList)))
        }
    }

    fun approveEvaluationResult() {
        val currEval = (_checkingState.value.evaluationState as? AiTaskState.Success)?.data ?: return
        val approvedQuestions = currEval.questionResults.map { it.copy(isUncertain = false, isTeacherApproved = true) }
        _checkingState.update {
            it.copy(evaluationState = AiTaskState.Success(currEval.copy(questionResults = approvedQuestions, approvedByTeacher = true)))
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
                        "isPassed" to result.isPassed,
                        "recognitionConfidencePercent" to result.recognitionConfidencePercent,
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

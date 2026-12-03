package com.example.ui

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.ai.AiExamsEngine
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.AiGradedQuestionResult
import com.example.data.model.AiPaperEvaluationResult
import com.example.data.model.AnswerVerdict
import com.example.data.model.ExamLanguage
import com.example.data.model.ExamTemplateMetadata
import com.example.data.model.ParsedQrInfo
import com.example.data.model.QuestionType
import com.example.ui.screens.admin.aiexams.AiExamsHubScreen
import com.example.ui.screens.admin.aiexams.AiPaperCheckingScreen
import com.example.ui.screens.admin.aiexams.AiPaperGeneratorScreen
import com.example.ui.theme.JamiahTheme
import com.example.ui.viewmodel.AiExamsViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class AiExamsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeAiExamsEngine : AiExamsEngine {
        override suspend fun analyzeTemplatePages(
            pages: List<Bitmap>,
            fileName: String,
            localOcrHint: String,
            detectedQr: ParsedQrInfo?,
        ): ExamTemplateMetadata = ExamTemplateMetadata(
            sourceFileName = fileName,
            pageCount = pages.size,
            detectedLanguage = ExamLanguage.ENGLISH,
            detectedExamTitle = "Annual Examination – 2026",
            detectedClassName = "10th",
            detectedSubjectName = "Islamiat",
            detectedTimeAllowed = "2 Hours",
            detectedTotalMarks = 50,
            sectionStyleSummary = "Three-section Jamiah paper layout"
        )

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
        ): AiGeneratedPaper = AiGeneratedPaper(
            language = language,
            examTitle = examTitle,
            className = className,
            subjectName = subjectName,
            timeAllowed = timeAllowed,
            totalMarks = manualQuestions.sumOf { it.marks },
            instructions = instructions,
            questions = manualQuestions.sortedBy { it.type.ordinal },
            includeQrCode = includeQrCode
        )

        override suspend fun extractPaperTextOcr(
            pages: List<Bitmap>,
            languageHint: ExamLanguage,
            localLatinPreScan: String,
        ): String = "Q1: Makkah\nQ2: Pillars of Islam are five."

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
        ): AiPaperEvaluationResult = AiPaperEvaluationResult(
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
            overallFeedback = "Good conceptual clarity.",
            questionResults = listOf(
                AiGradedQuestionResult(
                    questionNumber = 1,
                    questionTitle = "Birthplace of Prophet (SAW)",
                    studentAnswerSummary = "Makkah",
                    expectedKeySummary = "Makkah",
                    verdict = AnswerVerdict.CORRECT,
                    maxMarks = 2.0,
                    suggestedMarks = 2.0,
                    approvedMarks = 2.0,
                    feedback = "Accurate answer."
                )
            ),
            approvedByTeacher = false
        )
    }

    @Test
    fun aiExamsHub_containsOnlyPaperGeneratorAndPaperChecking() {
        composeRule.setContent {
            JamiahTheme {
                AiExamsHubScreen(
                    onOpenPaperGenerator = {},
                    onOpenPaperChecking = {}
                )
            }
        }

        composeRule.onNodeWithTag("ai_exams_option_paper_generator").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_exams_option_paper_checking").assertIsDisplayed()
        composeRule.onNodeWithText("AI Paper Generator").assertIsDisplayed()
        composeRule.onNodeWithText("AI Paper Checking").assertIsDisplayed()
        // Unrelated modules must NOT be exposed inside AI Exams hub
        composeRule.onNodeWithText("Fee Management").assertDoesNotExist()
        composeRule.onNodeWithText("Attendance Management").assertDoesNotExist()
        composeRule.onNodeWithText("Eid Skin Portal").assertDoesNotExist()
    }

    @Test
    fun aiPaperGenerator_addsMcqQuestionAndRendersFormattedJamiahPreview() {
        val vm = AiExamsViewModel(FakeAiExamsEngine())
        composeRule.setContent {
            JamiahTheme {
                AiPaperGeneratorScreen(viewModel = vm, onBack = {})
            }
        }

        composeRule.onNodeWithTag("paper_gen_class_input").performScrollTo().performTextInput("10th")
        composeRule.onNodeWithTag("paper_gen_subject_input").performScrollTo().performTextInput("Islamiat")

        composeRule.onNodeWithTag("paper_gen_add_mcq_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("q_editor_prompt").performTextInput("Which Surah is the heart of the Quran?")
        composeRule.onNodeWithTag("q_editor_opt_a").performTextInput("Yaseen")
        composeRule.onNodeWithTag("q_editor_opt_b").performTextInput("Fatiha")
        composeRule.onNodeWithTag("q_editor_save_btn").performClick()

        composeRule.onNodeWithTag("paper_gen_generate_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("paper_gen_preview_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Jamiah Muhammadia Badaria").assertIsDisplayed()
        composeRule.onNodeWithText("Best of Luck").assertIsDisplayed()
    }

    @Test
    fun aiPaperChecking_supportsOcrReviewMarkEditingAndTeacherApproval() {
        val vm = AiExamsViewModel(FakeAiExamsEngine())
        vm.updateCheckingMetadata(
            studentName = "Zaid Ahmad",
            rollNumber = "14",
            reviewedOcrText = "Q1: Makkah",
            teacherAnswerKey = "Q1 [2m]: Makkah"
        )

        composeRule.setContent {
            JamiahTheme {
                AiPaperCheckingScreen(viewModel = vm, onBack = {})
            }
        }

        composeRule.onNodeWithTag("paper_check_evaluate_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("paper_check_result_summary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("graded_q_1_marks_input").performScrollTo().performTextReplacement("1.5")
        composeRule.onNodeWithTag("paper_check_approve_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        val resultState = vm.checkingState.value.evaluationState as com.example.ui.viewmodel.AiTaskState.Success
        assertEquals(true, resultState.data.approvedByTeacher)
        assertEquals(1.5, resultState.data.totalApprovedMarks, 0.01)
    }
}

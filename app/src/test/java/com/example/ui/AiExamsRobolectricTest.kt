package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.data.EidPdfDocumentShadow
import com.example.data.model.AnswerVerdict
import com.example.data.model.ExamLanguage
import com.example.data.model.QuestionType
import com.example.ui.screens.admin.aiexams.ExamPortalHubScreen
import com.example.ui.screens.admin.aiexams.AiPaperCheckingScreen
import com.example.ui.screens.admin.aiexams.AiPaperGeneratorScreen
import com.example.ui.theme.JamiahTheme
import com.example.ui.viewmodel.AiExamsViewModel
import com.example.util.ComputerizedCheckingEngine
import com.example.util.RawPaperParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi", shadows = [EidPdfDocumentShadow::class])
class AiExamsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun examPortalHub_rendersManualPaperGeneratorAndComputerizedCheckingCards() {
        val vm = AiExamsViewModel()
        composeRule.setContent {
            JamiahTheme {
                ExamPortalHubScreen(
                    viewModel = vm,
                    onOpenPaperGenerator = {},
                    onOpenPaperChecking = {}
                )
            }
        }

        composeRule.onNodeWithTag("ai_exams_option_paper_generator").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_exams_option_paper_checking").assertIsDisplayed()
        composeRule.onNodeWithTag("portal_run_diagnostics_card").assertIsDisplayed()
        composeRule.onNodeWithText("Manual Paper Generator").assertIsDisplayed()
        composeRule.onNodeWithText("Computerized Paper Checking").assertIsDisplayed()
    }

    @Test
    fun rawPaperParser_parsesHeaderAndQuestionsAccurately() {
        val rawInput = """
            Subject: Mathematics
            Class: 8th Grade
            Total Marks: 50
            Time: 2 Hours
            
            Q1. [2m] What is a prime number?
            Q2. [5m] Solve the quadratic equation 2x^2 + 4x - 6 = 0.
            Q3. [1m] Which of the following is an even prime?
            (A) 2
            (B) 3
            (C) 5
            (D) 7
        """.trimIndent()

        val parsed = RawPaperParser.parseRawText(rawInput)
        assertEquals("Mathematics", parsed.subjectName)
        assertEquals("8th Grade", parsed.className)
        assertEquals(3, parsed.questions.size)
        assertEquals(QuestionType.SHORT, parsed.questions[0].type)
        assertEquals(2, parsed.questions[0].marks)
        assertEquals(QuestionType.LONG, parsed.questions[1].type)
        assertEquals(5, parsed.questions[1].marks)
        assertEquals(QuestionType.MCQ, parsed.questions[2].type)
        assertEquals(4, parsed.questions[2].options.size)
    }

    @Test
    fun computerizedCheckingEngine_evaluatesMcqAndShortAnswersRuleBased() {
        val studentText = """
            Q1: B
            Q2: A prime number has only two divisors: 1 and itself.
        """.trimIndent()

        val teacherKey = """
            Q1 [1m]: (B)
            Q2 [2m]: key: divisors, itself, divisible
        """.trimIndent()

        val result = ComputerizedCheckingEngine.evaluateAnswers(
            studentTranscript = studentText,
            teacherAnswerKey = teacherKey,
            examTitle = "Mid-Term Examination",
            className = "8th Grade",
            subjectName = "Mathematics",
            studentName = "Ahmad Raza",
            rollNumber = "101",
            studentId = "STU-101",
            examId = "EXM-2026",
            language = ExamLanguage.ENGLISH,
            qrInfo = null
        )

        assertEquals("Ahmad Raza", result.studentName)
        assertEquals("101", result.rollNumber)
        assertEquals(2, result.questionResults.size)
        assertEquals(AnswerVerdict.CORRECT, result.questionResults[0].verdict)
        assertEquals(1.0, result.questionResults[0].suggestedMarks, 0.01)
        assertTrue(result.questionResults[1].suggestedMarks > 0.0)
    }

    @Test
    fun aiPaperGeneratorScreen_formatsRawMaterialAndRendersPreview() {
        val vm = AiExamsViewModel()
        composeRule.setContent {
            JamiahTheme {
                AiPaperGeneratorScreen(viewModel = vm, onBack = {})
            }
        }

        val rawText = """
            Subject: Islamiat
            Class: 10th
            Total Marks: 20
            
            Q1. [5m] Define Tauheed in Islam.
            Q2. [5m] What are the five pillars of Islam?
        """.trimIndent()

        composeRule.onNodeWithTag("paper_gen_raw_editor").performScrollTo().performTextInput(rawText)
        composeRule.onNodeWithTag("paper_gen_format_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("paper_gen_preview_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Jamiah Muhammadia Badaria").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Subject: Islamiat • Class: 10th").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aiPaperCheckingScreen_evaluatesAndAllowsTeacherMarksApproval() {
        val vm = AiExamsViewModel()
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
        vm.updateQuestionApprovedMarks(1, 2.0)
        vm.approveEvaluationResult()

        val resultState = vm.checkingState.value.evaluationState as com.example.ui.viewmodel.AiTaskState.Success
        assertEquals(true, resultState.data.approvedByTeacher)
        assertEquals(2.0, resultState.data.totalApprovedMarks, 0.01)
    }
}

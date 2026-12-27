package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.EidPdfDocumentShadow
import com.example.data.model.AttendanceRecord
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.GradingConfig
import com.example.data.model.HomeworkAssignment
import com.example.data.model.HomeworkStatus
import com.example.data.model.InstituteClass
import com.example.data.model.RewardScoringConfig
import com.example.data.model.Student
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.Subject
import com.example.ui.screens.admin.AdminHomeworkAndConductScreen
import com.example.ui.screens.admin.AdminMonthlyReportPortalScreen
import com.example.ui.theme.JamiahTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi", shadows = [EidPdfDocumentShadow::class])
class V18StrictPortalDesignRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val class7A = InstituteClass(id = "c1", name = "Class 7A", urduName = "ہفتم الف")
    private val class8B = InstituteClass(id = "c2", name = "Class 8B", urduName = "ہشتم ب")
    private val studentsList = listOf(
        Student(id = "s1", name = "Ahmed Ali", fatherName = "Muhammad Ali", rollNumber = "1", classId = "c1", className = "Class 7A"),
        Student(id = "s2", name = "Hassan Raza", fatherName = "Tariq Raza", rollNumber = "2", classId = "c2", className = "Class 8B"),
    )
    private val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private val currentMonthPrefix = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    @Test
    fun homeworkPortalShowsOnlyThreeOptionsAndThreeStatusesWithoutAssignHomework() {
        var classesClicked = false
        var reportsClicked = false
        var studentsClicked = false

        composeTestRule.setContent {
            JamiahTheme {
                AdminHomeworkAndConductScreen(
                    classes = listOf(class7A, class8B),
                    students = studentsList,
                    subjects = listOf(Subject(id = "sub1", name = "Quran Tafseer", classId = "c1", className = "Class 7A")),
                    homeworkRecords = listOf(
                        DailyHomeworkRecord(
                            id = "hw1",
                            studentId = "s1",
                            studentName = "Ahmed Ali",
                            rollNumber = "1",
                            classId = "c1",
                            className = "Class 7A",
                            subjectName = "Quran Tafseer",
                            dateIso = todayIso,
                            status = HomeworkStatus.COMPLETE,
                        )
                    ),
                    behaviourRecords = emptyList(),
                    cleanlinessRecords = emptyList(),
                    isBusy = false,
                    onSaveHomeworkBatch = {},
                    onSaveBehaviourBatch = {},
                    onSaveCleanlinessBatch = {},
                    onOpenClasses = { classesClicked = true },
                    onOpenReports = { reportsClicked = true },
                    onOpenStudents = { studentsClicked = true },
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Homework Portal").assertIsDisplayed()
        composeTestRule.onNodeWithText("جامعہ محمدیہ بدریہ").assertIsDisplayed()

        // Only the 3 requested options exist
        composeTestRule.onNodeWithTag("tab_homework").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_cleanliness").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_behaviour").assertIsDisplayed()

        // Assign Homework option, button, and cards are completely removed
        composeTestRule.onNodeWithText("Assign Homework", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("assign_homework_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("assign_new_homework_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("recent_homework_assignments_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hw_nav_assign").assertDoesNotExist()

        // 3 Homework status options: Done, Not Done, Partially Done
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("hw_status_complete_s1"))
        composeTestRule.onNodeWithTag("hw_status_complete_s1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hw_status_not_done_s1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hw_status_partial_s1").assertIsDisplayed()

        // Switch to Cleanliness and Behavior modes
        composeTestRule.onNodeWithTag("tab_cleanliness").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_behaviour").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("homework_quick_actions_card"))
        composeTestRule.onNodeWithTag("hw_quick_classes_btn").performClick()
        composeTestRule.onNodeWithTag("hw_quick_reports_btn").performClick()
        composeTestRule.onNodeWithTag("hw_quick_students_btn").performClick()
        assertTrue(classesClicked && reportsClicked && studentsClicked)
    }

    @Test
    @Config(qualifiers = "w960dp-h640dp-mdpi")
    fun monthlyPortalTabletWideLayoutSupportsAllClassesAndIndividualClassFilter() {
        composeTestRule.setContent {
            JamiahTheme(darkTheme = false) {
                AdminMonthlyReportPortalScreen(
                    classes = listOf(class7A, class8B),
                    students = studentsList,
                    subjects = emptyList(),
                    results = emptyList(),
                    attendance = listOf(
                        AttendanceRecord(id = "att1", studentId = "s1", date = "$currentMonthPrefix-05", status = "Present"),
                        AttendanceRecord(id = "att2", studentId = "s2", date = "$currentMonthPrefix-05", status = "Absent"),
                    ),
                    homeworkRecords = listOf(
                        DailyHomeworkRecord(id = "hw1", studentId = "s1", dateIso = "$currentMonthPrefix-05", status = HomeworkStatus.COMPLETE),
                    ),
                    behaviourRecords = listOf(
                        StudentBehaviourRecord(id = "beh1", studentId = "s1", dateIso = "$currentMonthPrefix-05"),
                    ),
                    cleanlinessRecords = listOf(
                        StudentCleanlinessRecord(id = "cln1", studentId = "s1", dateIso = "$currentMonthPrefix-05"),
                    ),
                    gradingConfig = GradingConfig(),
                    scoringConfig = RewardScoringConfig(),
                    defaultSession = "2026-2027",
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Monthly Report Portal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Performance Overview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Top Performers").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("monthly_report_preview_card"))
        composeTestRule.onNodeWithText("Monthly Report Preview").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(androidx.compose.ui.test.hasText("Student Monthly Cards (All Classes • 2)"))
        composeTestRule.onNodeWithText("Student Monthly Cards (All Classes • 2)").assertIsDisplayed()

        // Scroll back up to top filter bar & switch from All Classes to Individual Class ("ہفتم الف")
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("monthly_class_dropdown"))
        composeTestRule.onNodeWithTag("monthly_class_dropdown").performClick()
        composeTestRule.onNodeWithText("ہفتم الف").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(androidx.compose.ui.test.hasText("Student Monthly Cards (ہفتم الف • 1)"))
        composeTestRule.onNodeWithText("Student Monthly Cards (ہفتم الف • 1)").assertIsDisplayed()
    }
}

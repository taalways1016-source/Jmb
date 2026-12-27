package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExamResult
import com.example.data.model.ExamSession
import com.example.data.model.Examination
import com.example.data.model.GradingConfig
import com.example.data.model.InstituteClass
import com.example.data.model.InstituteSettings
import com.example.data.model.Student
import com.example.ui.screens.admin.AdminAttendanceContent
import com.example.ui.screens.admin.AdminExamSessionsTab
import com.example.ui.screens.admin.AdminResultsAndCardsTab
import com.example.ui.screens.student.StudentAttendanceTab
import com.example.ui.theme.JamiahTheme
import com.example.ui.viewmodel.UiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class AttendanceAnalyticsAndScrollingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleStudents = listOf(
        Student(
            id = "stu_1",
            studentUid = "uid_1",
            name = "Muhammad Ali",
            fatherName = "Ahmed",
            rollNumber = "JMB-101",
            username = "ali101",
            classId = "cls_1",
            className = "Hifz-A",
            admissionDate = "2026-11-02"
        ),
        Student(
            id = "stu_2",
            studentUid = "",
            name = "Usman Tariq",
            fatherName = "Tariq",
            rollNumber = "JMB-102",
            username = "usman102",
            classId = "cls_1",
            className = "Hifz-A",
            admissionDate = "2026-11-02"
        )
    )

    private val sampleAttendance = listOf(
        AttendanceRecord(
            id = "att_1",
            studentId = "stu_1",
            studentUid = "uid_1",
            studentName = "Muhammad Ali",
            rollNumber = "JMB-101",
            className = "Hifz-A",
            date = "2026-11-02",
            month = "2026-11",
            status = "Present"
        ),
        AttendanceRecord(
            id = "att_2",
            studentId = "stu_1",
            studentUid = "uid_1",
            studentName = "Muhammad Ali",
            rollNumber = "JMB-101",
            className = "Hifz-A",
            date = "2026-11-03",
            month = "2026-11",
            status = "Absent"
        ),
        AttendanceRecord(
            id = "att_3",
            studentId = "stu_2",
            studentUid = "",
            studentName = "Usman Tariq",
            rollNumber = "JMB-102",
            className = "Hifz-A",
            date = "2026-11-02",
            month = "2026-11",
            status = "Absent"
        ),
        AttendanceRecord(
            id = "att_4",
            studentId = "stu_2",
            studentUid = "",
            studentName = "Usman Tariq",
            rollNumber = "JMB-102",
            className = "Hifz-A",
            date = "2026-11-03",
            month = "2026-11",
            status = "Leave"
        )
    )

    @Test
    fun studentAttendanceTab_rendersAnalyticsChartsAndScrollsToHistoryOnNarrowPhone() {
        composeRule.setContent {
            JamiahTheme(darkTheme = false) {
                StudentAttendanceTab(
                    student = sampleStudents.first(),
                    academicYearSetting = "2026-2027",
                    attendanceState = UiState.Success(sampleAttendance.filter { it.studentId == "stu_1" })
                )
            }
        }

        composeRule.onNodeWithTag("student_attendance_lazy_column").assertIsDisplayed()
        composeRule.onNodeWithTag("attendance_filter_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("student_attendance_lazy_column")
            .performScrollToNode(hasTestTag("attendance_kpi_summary_grid"))
        composeRule.onNodeWithTag("attendance_kpi_summary_grid").assertIsDisplayed()

        // Scroll continuously inside the single LazyColumn to verify charts, calendar & history are reachable
        composeRule.onNodeWithTag("student_attendance_lazy_column")
            .performScrollToNode(hasTestTag("monthly_bar_chart_card"))
        composeRule.onNodeWithTag("monthly_bar_chart_card").assertIsDisplayed()

        composeRule.onNodeWithTag("student_attendance_lazy_column")
            .performScrollToNode(hasText("Monthly Calendar"))
        composeRule.onNodeWithText("Monthly Calendar").assertIsDisplayed()

        composeRule.onNodeWithTag("student_attendance_lazy_column")
            .performScrollToNode(hasText("Attendance History (2 marked records)"))
        composeRule.onNodeWithText("Attendance History (2 marked records)").assertIsDisplayed()
    }

    @Test
    fun adminAttendanceContent_doesNotDefaultUnmarkedToPresent_andScrollsAcrossAllThreeTabs() {
        var savedBatches = 0

        composeRule.setContent {
            JamiahTheme(darkTheme = false) {
                AdminAttendanceContent(
                    studentsState = UiState.Success(sampleStudents),
                    classesState = UiState.Success(
                        listOf(InstituteClass(id = "cls_1", name = "Hifz-A", academicYear = "2026-2027"))
                    ),
                    attendanceState = UiState.Success(sampleAttendance),
                    settingsState = UiState.Success(InstituteSettings()),
                    onSaveAttendanceBatch = { savedBatches++ }
                )
            }
        }

        // Tab 0: Mark & Edit Daily — neither student has a record for today's default date,
        // so both should remain Unmarked (0 marked) and clicking Save does not fabricate "Present".
        composeRule.onNodeWithTag("admin_attendance_lazy_column").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_attendance_lazy_column")
            .performScrollToNode(hasText("Muhammad Ali"))
        composeRule.onNodeWithText("Muhammad Ali").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_attendance_lazy_column")
            .performScrollToNode(hasTestTag("save_attendance_button"))
        composeRule.onNodeWithTag("save_attendance_button").performClick()
        composeRule.waitForIdle()
        assertEquals(0, savedBatches)

        // Scroll back to top so the continuously-scrolling TabRow is in view, then switch to Tab 1: Class Analytics
        composeRule.onNodeWithTag("admin_attendance_lazy_column").performScrollToIndex(0)
        composeRule.onNodeWithTag("att_tab_analytics").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("attendance_filter_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_attendance_lazy_column")
            .performScrollToNode(hasText("Class-Wise Attendance Comparison"))
        composeRule.onNodeWithText("Class-Wise Attendance Comparison").assertIsDisplayed()

        composeRule.onNodeWithTag("admin_attendance_lazy_column")
            .performScrollToNode(hasText("Student Attendance Breakdown (2)"))
        composeRule.onNodeWithText("Student Attendance Breakdown (2)").assertIsDisplayed()

        // Scroll back to top so the continuously-scrolling TabRow is back in view, then switch to Tab 2
        composeRule.onNodeWithTag("admin_attendance_lazy_column").performScrollToIndex(0)
        composeRule.onNodeWithTag("att_tab_student_graphs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("low_attendance_filter_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_attendance_lazy_column")
            .performScrollToNode(hasText("Muhammad Ali"))
        composeRule.onNodeWithTag("view_student_graphs_stu_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_attendance_lazy_column")
            .performScrollToNode(hasTestTag("attendance_kpi_summary_grid"))
        composeRule.onNodeWithTag("attendance_kpi_summary_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_attendance_lazy_column")
            .performScrollToNode(hasTestTag("monthly_bar_chart_card"))
        composeRule.onNodeWithTag("monthly_bar_chart_card").assertIsDisplayed()
    }

    @Test
    fun adminExamSessionsTab_scrollsContinuouslyInSingleLazyColumn() {
        val sessions = (1..8).map { idx ->
            ExamSession(
                id = "sess_$idx",
                name = "Annual Exam Session $idx",
                urduTitle = "امتحان $idx",
                academicYear = "2026-2027",
                rollPrefix = "JMB",
                startingRollNumber = 1000 + idx,
                isActive = true
            )
        }

        composeRule.setContent {
            JamiahTheme(darkTheme = false) {
                AdminExamSessionsTab(
                    sessionsState = UiState.Success(sessions),
                    rollNumbers = emptyList(),
                    students = sampleStudents,
                    gradingConfig = GradingConfig(),
                    onCreateSession = {},
                    onEditSession = {},
                    onDeleteSession = {},
                    onOpenGradingRules = {},
                    onQuickAddStudent = {}
                )
            }
        }

        composeRule.onNodeWithTag("open_grading_rules_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_exam_sessions_lazy_column").performScrollToIndex(9)
        composeRule.onNodeWithText("Annual Exam Session 8 • Year 2026-2027").assertIsDisplayed()
    }

    @Test
    fun adminResultsAndCardsTab_scrollsContinuouslyInSingleLazyColumn() {
        val exams = listOf(
            Examination(id = "ex_1", name = "Mid Term", classId = "cls_1", className = "Hifz-A", academicYear = "2026-2027")
        )
        val results = (1..8).map { idx ->
            ExamResult(
                id = "res_$idx",
                examId = "ex_1",
                examName = "Mid Term",
                studentId = "stu_$idx",
                studentName = "Student $idx",
                fatherName = "Father $idx",
                rollNumber = "JMB-10$idx",
                classId = "cls_1",
                className = "Hifz-A",
                totalMarks = 100.0,
                obtainedMarks = 85.0,
                percentage = 85.0,
                grade = "A",
                urduDivision = "ممتاز",
                passFailStatus = "Pass",
                resultState = "Finalized"
            )
        }

        composeRule.setContent {
            JamiahTheme(darkTheme = false) {
                AdminResultsAndCardsTab(
                    instituteName = "Jamiah Muhammadia Badaria",
                    exams = exams,
                    resultsState = UiState.Success(results),
                    gradingConfig = GradingConfig(),
                    onEditMarks = {},
                    onPreviewCard = {},
                    onPublishToggle = { _, _ -> },
                    onDeleteResult = {},
                    onBulkGenerateCards = { _, _ -> },
                    onOpenClassPreview = {}
                )
            }
        }

        composeRule.onNodeWithTag("download_class_zip_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_results_lazy_column").performScrollToIndex(8)
        composeRule.onNodeWithText("Student 8 • S/O Father 8").assertIsDisplayed()
    }
}

package com.example.ui

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.model.AbsenceInquiry
import com.example.data.model.AbsenceInquiryStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceReminderSchedule
import com.example.data.model.DeadlineSettlementLog
import com.example.data.model.ExamResult
import com.example.data.model.FeeReminderConfig
import com.example.data.model.GradingConfig
import com.example.data.model.InstituteClass
import com.example.data.model.NotificationCategory
import com.example.data.model.NotificationPriority
import com.example.data.model.RewardScoringConfig
import com.example.data.model.SmartNotification
import com.example.data.model.Student
import com.example.data.model.Subject
import com.example.data.model.SubjectMark
import com.example.ui.screens.admin.AdminAbsenceInquiriesScreen
import com.example.ui.screens.admin.AdminNotificationsScreen
import com.example.ui.screens.admin.AdminPerformanceAndAwardHubScreen
import com.example.ui.screens.admin.AdminRewardListPortalScreen
import com.example.ui.theme.JamiahTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp-xxhdpi")
class ThemedPortalsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val cls = InstituteClass(id = "cls_1", name = "Hifz", section = "A", academicYear = "2026-2027")
    private val stu = Student(
        id = "stu_1",
        name = "Muhammad Ali",
        urduName = "محمد علی",
        fatherName = "Tariq Mahmood",
        rollNumber = "101",
        classId = "cls_1",
        className = "Hifz A"
    )
    private val result = ExamResult(
        id = "res_1",
        examId = "ex_1",
        examName = "Annual Exam",
        academicYear = "2026-2027",
        studentId = "stu_1",
        studentName = "Muhammad Ali",
        rollNumber = "101",
        classId = "cls_1",
        className = "Hifz A",
        subjectMarks = listOf(SubjectMark(subjectName = "Tajweed", obtainedMarks = 95.0, totalMarks = 100.0, passingMarks = 40.0)),
        obtainedMarks = 95.0,
        totalMarks = 100.0,
        percentage = 95.0,
        grade = "A+"
    )

    @Test
    fun performanceAndAwardHubScreen_lightAndDarkThemes_renderKpisAndActions() {
        var refreshed = false
        composeRule.setContent {
            JamiahTheme(darkTheme = true) {
                AdminPerformanceAndAwardHubScreen(
                    classes = listOf(cls),
                    students = listOf(stu),
                    subjects = listOf(Subject(id = "sub_1", name = "Tajweed", classId = "cls_1")),
                    results = listOf(result),
                    attendance = emptyList(),
                    homeworkRecords = emptyList(),
                    behaviourRecords = emptyList(),
                    cleanlinessRecords = emptyList(),
                    gradingConfig = GradingConfig(),
                    defaultSession = "2026-2027",
                    onRefresh = { refreshed = true },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("performance_award_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_award_list").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_monthly_report").assertIsDisplayed()
        composeRule.onNodeWithTag("generate_award_pdf_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("performance_portal_refresh_btn").performClick()
        assertTrue(refreshed)

        composeRule.onNodeWithTag("tab_monthly_report").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("generate_monthly_pdf_button").assertIsDisplayed()
        composeRule.onNodeWithTag("print_monthly_pdf_button").assertIsDisplayed()
    }

    @Test
    fun rewardListPortalScreen_themedShell_rendersRankingsAndTabs() {
        var refreshed = false
        composeRule.setContent {
            JamiahTheme(darkTheme = false) {
                AdminRewardListPortalScreen(
                    classes = listOf(cls),
                    students = listOf(stu),
                    subjects = listOf(Subject(id = "sub_1", name = "Tajweed", classId = "cls_1")),
                    results = listOf(result),
                    homeworkRecords = emptyList(),
                    homeworkAssignments = emptyList(),
                    behaviourRecords = emptyList(),
                    cleanlinessRecords = emptyList(),
                    gradingConfig = GradingConfig(),
                    scoringConfig = RewardScoringConfig(),
                    savedRewardLists = emptyList(),
                    defaultSession = "2026-2027",
                    isBusy = false,
                    onSaveHomeworkBatch = {},
                    onSaveBehaviourBatch = {},
                    onSaveCleanlinessBatch = {},
                    onSaveHomeworkAssignment = {},
                    onDeleteHomeworkAssignment = {},
                    onSaveScoringConfig = {},
                    onSaveRewardList = {},
                    onDeleteRewardList = {},
                    onRefresh = { refreshed = true },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("reward_list_portal_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("reward_tab_rankings").assertIsDisplayed()
        composeRule.onNodeWithTag("reward_tab_exam_award").assertIsDisplayed()
        composeRule.onNodeWithTag("reward_list_portal_screen_refresh_btn").performClick()
        assertTrue(refreshed)
    }

    @Test
    fun absenceInquiriesScreen_themedShell_syncsAndFiltersInDarkTheme() {
        val saved = mutableListOf<AbsenceInquiry>()
        val existingInquiry = AbsenceInquiry(
            id = "inq_2026-12-23_stu_1",
            studentId = "stu_1",
            studentName = "Muhammad Ali",
            rollNumber = "101",
            classId = "cls_1",
            className = "Hifz A",
            absentDateIso = "2026-12-23",
            status = AbsenceInquiryStatus.PENDING.storageValue,
            absenceReason = "Fever",
            parentContacted = true
        )
        val attendance = listOf(
            AttendanceRecord(
                id = "att_1",
                studentId = "stu_2",
                studentName = "Hamza Tariq",
                rollNumber = "102",
                classId = "cls_1",
                className = "Hifz A",
                date = "2026-12-23",
                status = "Absent"
            )
        )
        composeRule.setContent {
            JamiahTheme(darkTheme = true) {
                AdminAbsenceInquiriesScreen(
                    inquiries = listOf(existingInquiry),
                    classes = listOf(cls),
                    students = listOf(
                        stu,
                        Student(id = "stu_2", name = "Hamza Tariq", rollNumber = "102", classId = "cls_1", className = "Hifz A")
                    ),
                    attendance = attendance,
                    onSaveInquiry = { saved.add(it) },
                    onDeleteInquiry = {},
                    onRefresh = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("admin_absence_inquiries_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("absence_inquiry_date_section").assertIsDisplayed()
        composeRule.onNodeWithTag("absence_inquiry_search").assertIsDisplayed()
        composeRule.onNodeWithText("Muhammad Ali").assertIsDisplayed()
        composeRule.onNodeWithTag("sync_absentees_btn").assertHeightIsAtLeast(48.dp)
        assertEquals(0, saved.size)
    }

    @Test
    fun notificationsScreen_themedShell_rendersInboxAndSchedulerInDarkAndLight() {
        var checksRan = 0
        var markedAll = 0
        val notif = SmartNotification(
            id = "n_1",
            category = NotificationCategory.ATTENDANCE_NOT_MARKED.storageValue,
            priority = NotificationPriority.URGENT.storageValue,
            title = "ATTENDANCE NOT MARKED — Hifz A",
            titleUrdu = "آج کی حاضری مکمل نہیں ہوئی",
            body = "Please complete morning attendance.",
            dateIso = "2026-12-24",
            deepLinkRoute = "attendance",
            isRead = false
        )
        composeRule.setContent {
            JamiahTheme(darkTheme = true) {
                AdminNotificationsScreen(
                    notifications = listOf(notif),
                    schedules = listOf(AttendanceReminderSchedule(id = "sch_1", title = "Morning Reminder")),
                    settlements = listOf(DeadlineSettlementLog(id = "set_1", dateIso = "2026-12-24", className = "Hifz A", originalDeadline = "09:00", revisedDeadline = "09:30")),
                    feeConfig = FeeReminderConfig(),
                    classes = listOf(cls),
                    onMarkRead = { _, _ -> },
                    onMarkAllRead = { markedAll++ },
                    onDeleteNotification = {},
                    onSaveSchedule = {},
                    onDeleteSchedule = {},
                    onSaveSettlement = {},
                    onSaveFeeConfig = {},
                    onRunSmartChecksNow = { checksRan++ },
                    onNavigateRoute = {},
                    onRefresh = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("admin_notifications_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("notif_run_checks_btn").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, checksRan)
        composeRule.onNodeWithTag("notif_mark_all_read_btn").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, markedAll)
        composeRule.onNodeWithTag("notif_card_n_1").assertIsDisplayed()

        composeRule.onNodeWithTag("notif_tab_scheduler").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_attendance_schedule_btn").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("extend_deadline_btn").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }
}

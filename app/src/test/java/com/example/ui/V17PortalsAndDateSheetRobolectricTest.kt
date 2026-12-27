package com.example.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.EidPdfDocumentShadow
import com.example.data.model.AccountClaim
import com.example.data.model.AttendanceRecord
import com.example.data.model.CombinedMonthlyReportData
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.DateSheetEntry
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.data.model.GradingConfig
import com.example.data.model.HomeworkAssignment
import com.example.data.model.HomeworkStatus
import com.example.data.model.InstituteClass
import com.example.data.model.RatingStatus
import com.example.data.model.ReportDataHelpers
import com.example.data.model.RewardScoringConfig
import com.example.data.model.SavedRewardListRecord
import com.example.data.model.Student
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.UrduDateSheet
import com.example.ui.screens.admin.AdminHomeworkAndConductScreen
import com.example.ui.screens.admin.AdminMonthlyReportPortalScreen
import com.example.ui.screens.admin.AdminRewardListPortalScreen
import com.example.ui.screens.admin.AdminStudentPortalPreviewDialog
import com.example.ui.screens.admin.StudentAccountsDashboardContent
import com.example.ui.screens.admin.buildStudentPortalInviteText
import com.example.ui.screens.admin.computeStudentPortalSnapshot
import com.example.ui.theme.JamiahTheme
import com.example.ui.viewmodel.UiState
import com.example.util.MonthlyPerformancePdfGenerator
import com.example.util.RewardListPdfGenerator
import com.example.util.UrduDateSheetPdfGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi", shadows = [EidPdfDocumentShadow::class])
class V17PortalsAndDateSheetRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val sampleClass = InstituteClass(id = "c1", name = "Class 7A", urduName = "ہفتم الف")
    private val sampleStudent = Student(
        id = "stu_1",
        name = "Ahmad Ali",
        fatherName = "Muhammad Ali",
        rollNumber = "101",
        username = "ahmad101",
        classId = "c1",
        className = "Class 7A",
        linkedEmail = "ahmad@example.com",
        studentUid = "uid_123",
        isActive = true,
    )

    @Test
    fun homeworkStatusParsingSupportsThreeStatusesAndLegacyBoolean() {
        assertEquals(HomeworkStatus.COMPLETE, HomeworkStatus.fromStorage("COMPLETE"))
        assertEquals(HomeworkStatus.PARTIAL, HomeworkStatus.fromStorage("PARTIAL"))
        assertEquals(HomeworkStatus.NOT_DONE, HomeworkStatus.fromStorage("NOT_DONE"))
        assertEquals(HomeworkStatus.COMPLETE, HomeworkStatus.fromStorage(null, legacyIsCompleted = true))
        assertEquals(HomeworkStatus.NOT_DONE, HomeworkStatus.fromStorage(null, legacyIsCompleted = false))
        assertEquals("کر لیا ہے", HomeworkStatus.COMPLETE.labelUrdu)
        assertEquals("تھوڑا کیا ہے", HomeworkStatus.PARTIAL.labelUrdu)
        assertEquals("نہیں کیا ہے", HomeworkStatus.NOT_DONE.labelUrdu)
    }

    @Test
    fun computeHomeworkPercentUsesConfigurablePartialScoreAndNullWhenEmpty() {
        assertNull(ReportDataHelpers.computeHomeworkPercent(emptyList()))

        val records = listOf(
            DailyHomeworkRecord(id = "1", studentId = "stu_1", status = HomeworkStatus.COMPLETE),
            DailyHomeworkRecord(id = "2", studentId = "stu_1", status = HomeworkStatus.PARTIAL),
            DailyHomeworkRecord(id = "3", studentId = "stu_1", status = HomeworkStatus.NOT_DONE),
        )
        val defaultPct = ReportDataHelpers.computeHomeworkPercent(records, RewardScoringConfig(partialHomeworkScorePercent = 50.0))
        assertNotNull(defaultPct)
        assertEquals(50.0, defaultPct!!, 0.01)

        val customPct = ReportDataHelpers.computeHomeworkPercent(records, RewardScoringConfig(partialHomeworkScorePercent = 25.0))
        assertNotNull(customPct)
        assertEquals(41.666, customPct!!, 0.01)
    }

    @Test
    fun computeRewardRankingsRenormalizesRealDataAndAssignsTiedRanks() {
        val s1 = sampleStudent.copy(id = "s1", rollNumber = "1")
        val s2 = sampleStudent.copy(id = "s2", rollNumber = "2")
        val s3 = sampleStudent.copy(id = "s3", rollNumber = "3")
        val s4 = sampleStudent.copy(id = "s4", rollNumber = "4") // No records at all

        val hw = listOf(
            DailyHomeworkRecord(id = "h1", studentId = "s1", dateIso = "2026-12-01", status = HomeworkStatus.COMPLETE),
            DailyHomeworkRecord(id = "h2", studentId = "s2", dateIso = "2026-12-01", status = HomeworkStatus.COMPLETE),
            DailyHomeworkRecord(id = "h3", studentId = "s3", dateIso = "2026-12-01", status = HomeworkStatus.PARTIAL),
        )
        val rankings = ReportDataHelpers.computeRewardRankings(
            students = listOf(s1, s2, s3, s4),
            classes = listOf(sampleClass),
            results = emptyList(),
            homeworkRecords = hw,
            behaviourRecords = emptyList(),
            cleanlinessRecords = emptyList(),
            scoringConfig = RewardScoringConfig(partialHomeworkScorePercent = 50.0),
            monthPrefixIso = "2026-12",
        )
        val byId = rankings.associateBy { it.studentId }
        assertEquals(1, byId["s1"]?.rank)
        assertEquals(1, byId["s2"]?.rank)
        assertEquals(3, byId["s3"]?.rank)
        assertEquals(50.0, byId["s3"]?.weightedScore ?: -1.0, 0.01)
        assertNull(byId["s4"]?.weightedScore)
        assertEquals(0, byId["s4"]?.rank)
    }

    @Test
    fun monthlyReportStrictlyFiltersByMonthWithoutBorrowingOtherMonths() {
        val attNov = listOf(
            AttendanceRecord(id = "a1", studentId = "stu_1", date = "2026-11-10", status = "Present")
        )
        val hwNov = listOf(
            DailyHomeworkRecord(id = "h1", studentId = "stu_1", dateIso = "2026-11-10", status = HomeworkStatus.COMPLETE)
        )
        val cardsDec = ReportDataHelpers.computeCombinedMonthlyCards(
            students = listOf(sampleStudent),
            classes = listOf(sampleClass),
            subjects = emptyList(),
            results = emptyList(),
            attendance = attNov,
            homeworkRecords = hwNov,
            behaviourRecords = emptyList(),
            cleanlinessRecords = emptyList(),
            monthPrefixIso = "2026-12",
        )
        assertEquals(1, cardsDec.size)
        assertNull(cardsDec.first().attendancePercent)
        assertNull(cardsDec.first().homeworkPercent)
    }

    @Test
    fun studentPortalSnapshotAndInviteTextAreAccurate() {
        val snapshot = computeStudentPortalSnapshot(
            student = sampleStudent,
            attendance = listOf(
                AttendanceRecord(id = "a1", studentId = "stu_1", date = "2026-12-01", status = "Present"),
                AttendanceRecord(id = "a2", studentId = "stu_1", date = "2026-12-02", status = "Absent"),
            ),
            fees = listOf(
                FeeRecord(id = "f1", studentId = "stu_1", totalAmount = 1000.0, paidAmount = 400.0, pendingAmount = 600.0, status = "Partial")
            ),
            results = listOf(
                ExamResult(id = "r1", studentId = "stu_1", examName = "Midterm", totalMarks = 100.0, obtainedMarks = 85.0, percentage = 85.0, grade = "A+", isPublished = true),
                ExamResult(id = "r2", studentId = "stu_1", examName = "Draft", totalMarks = 100.0, obtainedMarks = 90.0, percentage = 90.0, grade = "A+", isPublished = false),
            ),
            homeworkRecords = listOf(
                DailyHomeworkRecord(id = "h1", studentId = "stu_1", dateIso = "2026-12-01", status = HomeworkStatus.COMPLETE),
                DailyHomeworkRecord(id = "h2", studentId = "stu_1", dateIso = "2026-12-02", status = HomeworkStatus.PARTIAL),
            ),
            behaviourRecords = listOf(StudentBehaviourRecord(id = "b1", studentId = "stu_1", rating = RatingStatus.GOOD)),
            cleanlinessRecords = emptyList(),
        )
        assertEquals(50.0, snapshot.attendancePercent ?: -1.0, 0.01)
        assertEquals(75.0, snapshot.homeworkPercent ?: -1.0, 0.01)
        assertEquals(100.0, snapshot.behaviourPercent ?: -1.0, 0.01)
        assertNull(snapshot.cleanlinessPercent)
        assertEquals(1, snapshot.publishedResultsCount)
        assertEquals(600.0, snapshot.pendingFeeAmount, 0.01)

        val invite = buildStudentPortalInviteText(sampleStudent, "654321", "Jamiah Muhammadia Badaria")
        assertTrue(invite.contains("ahmad101"))
        assertTrue(invite.contains("654321"))
        assertTrue(invite.contains("101"))
    }

    @Test
    fun dateSheetRewardAndMonthlyPdfsGenerateValidPdfBytes() {
        val longRows = (1..16).map { idx ->
            DateSheetEntry(
                id = "e_$idx",
                subjectUrdu = if (idx % 3 == 0) {
                    "ترجمۃ القرآن الکریم اور اصول فقہ و حدیث مبارکہ کے طویل مضمون کا مکمل امتحان $idx"
                } else {
                    "مضمون نمبر $idx"
                },
                dateIso = "2026-12-${(idx + 5).toString().padStart(2, '0')}",
                urduDayName = "پیر",
                startTime = "09:00",
                endTime = "12:00",
            )
        }
        val dateSheet = UrduDateSheet(
            id = "ds_v17",
            examTitleUrdu = "سالانہ امتحانات 2026ء",
            className = "ہفتم الف",
            academicSession = "2026-2027",
            instructionsUrdu = "تمام طلبہ وقت مقررہ سے پندرہ منٹ قبل کمرہ امتحان میں تشریف لائیں۔\nناجائز ذرائع کے استعمال پر سخت کارروائی ہوگی۔\nاپنا شناختی کارڈ اور ضروری سامان ساتھ لائیں۔",
            entries = longRows,
        )
        val dsBytes = UrduDateSheetPdfGenerator.generateSinglePdfBytes(context, dateSheet)
        assertTrue(dsBytes.isNotEmpty())
        assertEquals("%PDF", String(dsBytes.take(4).toByteArray()))

        val rankings = ReportDataHelpers.computeRewardRankings(
            students = listOf(sampleStudent),
            classes = listOf(sampleClass),
            results = emptyList(),
            homeworkRecords = listOf(DailyHomeworkRecord(id = "h1", studentId = "stu_1", status = HomeworkStatus.PARTIAL)),
            behaviourRecords = emptyList(),
            cleanlinessRecords = emptyList(),
        )
        val rewardBytes = RewardListPdfGenerator.generatePdfBytes(
            context,
            SavedRewardListRecord(title = "December Reward List", periodLabel = "Dec 2026", entries = rankings)
        )
        assertTrue(rewardBytes.isNotEmpty())
        assertEquals("%PDF", String(rewardBytes.take(4).toByteArray()))

        val monthlyCards = ReportDataHelpers.computeCombinedMonthlyCards(
            students = listOf(sampleStudent),
            classes = listOf(sampleClass),
            subjects = emptyList(),
            results = emptyList(),
            attendance = listOf(AttendanceRecord(id = "a1", studentId = "stu_1", date = "2026-12-01", status = "Present")),
            homeworkRecords = emptyList(),
            behaviourRecords = emptyList(),
            cleanlinessRecords = emptyList(),
            monthPrefixIso = "2026-12",
        )
        val monthlyBytes = MonthlyPerformancePdfGenerator.generateCombinedPdfBytes(
            context,
            CombinedMonthlyReportData(monthYear = "December 2026", academicYear = "2026-2027", cards = monthlyCards)
        )
        assertTrue(monthlyBytes.isNotEmpty())
        assertEquals("%PDF", String(monthlyBytes.take(4).toByteArray()))
    }

    @Test
    fun upgradedStudentPortalsDashboardAndPreviewDialogRenderCleanly() {
        composeTestRule.setContent {
            JamiahTheme {
                StudentAccountsDashboardContent(
                    studentsState = UiState.Success(listOf(sampleStudent)),
                    claims = listOf(AccountClaim(studentId = "stu_1", accessCode = "987654")),
                    docCategories = StudentDocumentDefaults.BUILT_IN_CATEGORIES,
                    mandatoryCategoryIds = StudentDocumentDefaults.DEFAULT_MANDATORY_CATEGORY_IDS,
                    allDocuments = emptyList(),
                    availableClasses = listOf("All Classes", "Class 7A"),
                    searchQuery = "",
                    onSearchQueryChange = {},
                    statusFilter = "All",
                    onStatusFilterChange = {},
                    classFilter = "All Classes",
                    onClassFilterChange = {},
                    onToggleActive = { _, _ -> },
                    onUnlinkDevice = {},
                    onOpenCredentials = { _, _ -> },
                    onOpenDocuments = {},
                    attendance = listOf(AttendanceRecord(id = "a1", studentId = "stu_1", date = "2026-12-01", status = "Present")),
                    homeworkRecords = listOf(DailyHomeworkRecord(id = "h1", studentId = "stu_1", dateIso = "2026-12-01", status = HomeworkStatus.PARTIAL)),
                    results = listOf(ExamResult(id = "r1", studentId = "stu_1", examName = "Annual", isPublished = true)),
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Student Portals & Accounts").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_preview_portal_btn_stu_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_share_login_btn_stu_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bulk_copy_active_logins_btn").assertIsDisplayed()
    }

    @Test
    fun studentPortalPreviewDialogShowsThreeStatusHomeworkAndReadOnlyBadge() {
        composeTestRule.setContent {
            JamiahTheme {
                AdminStudentPortalPreviewDialog(
                    student = sampleStudent,
                    accessCode = "654321",
                    instituteName = "Jamiah Muhammadia Badaria",
                    docCompletionPercent = 50,
                    docCount = 2,
                    attendance = listOf(AttendanceRecord(id = "a1", studentId = "stu_1", date = "2026-12-01", status = "Present")),
                    fees = emptyList(),
                    results = emptyList(),
                    homeworkRecords = listOf(DailyHomeworkRecord(id = "h1", studentId = "stu_1", subjectName = "Urdu", dateIso = "2026-12-01", status = HomeworkStatus.PARTIAL)),
                    homeworkAssignments = listOf(HomeworkAssignment(id = "ha1", classId = "c1", className = "Class 7A", subjectName = "Urdu", title = "Read Chapter 3", dueDateIso = "2026-12-05")),
                    behaviourRecords = emptyList(),
                    cleanlinessRecords = emptyList(),
                    scoringConfig = RewardScoringConfig(partialHomeworkScorePercent = 50.0),
                    onDismiss = {},
                    onOpenDocuments = {},
                    onOpenIdCard = {},
                    onEditCredentials = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_student_portal_preview_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Read-Only View").assertIsDisplayed()
        composeTestRule.onNodeWithText("تھوڑا کیا ہے (50%)").assertIsDisplayed()
    }

    @Test
    fun homeworkScreenAndIndependentPortalsRenderCleanly() {
        composeTestRule.setContent {
            JamiahTheme {
                AdminHomeworkAndConductScreen(
                    classes = listOf(sampleClass),
                    students = listOf(sampleStudent),
                    subjects = emptyList(),
                    homeworkRecords = emptyList(),
                    behaviourRecords = emptyList(),
                    cleanlinessRecords = emptyList(),
                    isBusy = false,
                    onSaveHomeworkBatch = {},
                    onSaveBehaviourBatch = {},
                    onSaveCleanlinessBatch = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("hw_status_complete_stu_1"))
        composeTestRule.onNodeWithTag("hw_status_complete_stu_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hw_status_partial_stu_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hw_status_not_done_stu_1").assertIsDisplayed()
    }

    @Test
    fun rewardListPortalComposesCleanly() {
        composeTestRule.setContent {
            JamiahTheme {
                AdminRewardListPortalScreen(
                    classes = listOf(sampleClass),
                    students = listOf(sampleStudent),
                    subjects = emptyList(),
                    results = emptyList(),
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
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Reward List Portal", substring = true).assertIsDisplayed()
    }

    @Test
    fun monthlyReportPortalComposesCleanlyWithSevenCoreMetrics() {
        composeTestRule.setContent {
            JamiahTheme {
                AdminMonthlyReportPortalScreen(
                    classes = listOf(sampleClass),
                    students = listOf(sampleStudent),
                    subjects = emptyList(),
                    results = emptyList(),
                    attendance = listOf(AttendanceRecord(id = "a1", studentId = "stu_1", date = "2026-12-01", status = "Present")),
                    homeworkRecords = listOf(DailyHomeworkRecord(id = "h1", studentId = "stu_1", dateIso = "2026-12-01", status = HomeworkStatus.PARTIAL)),
                    behaviourRecords = emptyList(),
                    cleanlinessRecords = emptyList(),
                    gradingConfig = GradingConfig(),
                    scoringConfig = RewardScoringConfig(),
                    defaultSession = "2026-2027",
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Monthly Report Portal", substring = true).assertIsDisplayed()
    }
}

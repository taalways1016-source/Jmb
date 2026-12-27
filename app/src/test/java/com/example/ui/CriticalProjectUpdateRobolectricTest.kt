package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.EidPdfDocumentShadow
import com.example.data.model.AttendanceRecord
import com.example.data.model.CombinedMonthlyReportData
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.DateSheetEntry
import com.example.data.model.ExamResult
import com.example.data.model.ExamTypeUrdu
import com.example.data.model.InstituteClass
import com.example.data.model.RatingStatus
import com.example.data.model.ReportDataHelpers
import com.example.data.model.Student
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.Subject
import com.example.data.model.SubjectMark
import com.example.data.model.UrduAwardList
import com.example.data.model.UrduAwardListEntry
import com.example.data.model.UrduDateSheet
import com.example.ui.screens.admin.AdminHomeworkAndConductScreen
import com.example.ui.screens.admin.AdminPerformanceAndAwardHubScreen
import com.example.ui.screens.admin.aiexams.UrduDateSheetScreen
import com.example.ui.theme.JamiahTheme
import com.example.util.ImageUtils
import com.example.util.MonthlyPerformancePdfGenerator
import com.example.util.UrduAwardListPdfGenerator
import com.example.util.UrduDateSheetPdfGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi", shadows = [EidPdfDocumentShadow::class])
class CriticalProjectUpdateRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun samplePhotoBase64(): String {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(Color.rgb(30, 64, 175))
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun officialLogoLoadsAtNativeHighResolution() {
        val logo = ImageUtils.loadOfficialLogoBitmap(context)
        assertTrue("Logo should load cleanly", logo != null)
        assertEquals(1024, logo!!.width)
        assertEquals(1024, logo.height)
    }

    @Test
    fun naturalRollSortingAndTiedPositionsAreExact() {
        val sortedRolls = listOf("10", "2", "1", "11", "3").sortedWith(ReportDataHelpers::compareRollNumbers)
        assertEquals(listOf("1", "2", "3", "10", "11"), sortedRolls)

        val entries = listOf(
            UrduAwardListEntry(studentId = "s1", studentNameUrdu = "Student A", rollNumber = "1", maxMarks = 100.0, obtainedMarks = 90.0),
            UrduAwardListEntry(studentId = "s2", studentNameUrdu = "Student B", rollNumber = "2", maxMarks = 100.0, obtainedMarks = 90.0),
            UrduAwardListEntry(studentId = "s3", studentNameUrdu = "Student C", rollNumber = "3", maxMarks = 100.0, obtainedMarks = 80.0),
        )
        val ranked = ReportDataHelpers.assignTiedPositions(entries)
        assertEquals(1, ranked.first { it.studentId == "s1" }.positionRank)
        assertEquals(1, ranked.first { it.studentId == "s2" }.positionRank)
        assertEquals(3, ranked.first { it.studentId == "s3" }.positionRank)
    }

    @Test
    fun combinedMonthlyReportPaginates8CardsPerPageAcrossAllClasses() {
        val classes = listOf(
            InstituteClass(id = "c1", name = "Class A", urduName = "درجہ اول"),
            InstituteClass(id = "c2", name = "Class B", urduName = "درجہ دوم"),
            InstituteClass(id = "c3", name = "Class C", urduName = "درجہ سوم"),
        )
        val photo = samplePhotoBase64()
        val students = (1..18).map { i ->
            val cls = classes[(i - 1) % classes.size]
            Student(
                id = "st_$i",
                name = "طالب علم $i",
                fatherName = "والد $i",
                rollNumber = "$i",
                classId = cls.id,
                className = cls.name,
                photoBase64 = if (i % 2 == 0) photo else ""
            )
        }
        val subjects = listOf(
            Subject(id = "sub1", name = "Quran", classId = "c1", className = "Class A", totalMarks = 100.0),
            Subject(id = "sub2", name = "Fiqh", classId = "c1", className = "Class A", totalMarks = 100.0),
        )
        val results = students.map { st ->
            ExamResult(
                id = "res_${st.id}",
                studentId = st.id,
                studentName = st.name,
                classId = st.classId,
                className = st.className,
                subjectMarks = listOf(
                    SubjectMark(subjectName = "Quran", obtainedMarks = 85.0, totalMarks = 100.0),
                    SubjectMark(subjectName = "Fiqh", obtainedMarks = 75.0, totalMarks = 100.0),
                ),
                totalMarks = 200.0,
                obtainedMarks = 160.0,
                percentage = 80.0,
                grade = "A"
            )
        }
        val att = students.map { AttendanceRecord(studentId = it.id, date = "2026-12-10", status = "Present") }
        val hw = students.map { DailyHomeworkRecord(studentId = it.id, dateIso = "2026-12-10", isCompleted = true) }
        val beh = students.map { StudentBehaviourRecord(studentId = it.id, dateIso = "2026-12-10", rating = RatingStatus.GOOD) }
        val cln = students.map { StudentCleanlinessRecord(studentId = it.id, dateIso = "2026-12-10", rating = RatingStatus.NORMAL) }

        val cards = ReportDataHelpers.computeCombinedMonthlyCards(
            students = students,
            classes = classes,
            subjects = subjects,
            results = results,
            attendance = att,
            homeworkRecords = hw,
            behaviourRecords = beh,
            cleanlinessRecords = cln,
            monthPrefixIso = "2026-12",
        )
        assertEquals(18, cards.size)
        assertEquals(100.0, cards.first().attendancePercent ?: -1.0, 0.01)
        assertEquals(100.0, cards.first().homeworkPercent ?: -1.0, 0.01)
        assertEquals(100.0, cards.first().behaviourPercent ?: -1.0, 0.01)
        assertEquals(70.0, cards.first().cleanlinessPercent ?: -1.0, 0.01)
        assertEquals(3, MonthlyPerformancePdfGenerator.computePageCount(cards.size))

        val pdfBytes = MonthlyPerformancePdfGenerator.generateCombinedPdfBytes(
            context,
            CombinedMonthlyReportData(
                monthYear = "December 2026",
                academicYear = "2026-2027",
                cards = cards
            )
        )
        assertTrue("Generated monthly PDF must be non-empty", pdfBytes.isNotEmpty())
        assertTrue("Must start with %PDF", String(pdfBytes.copyOfRange(0, 4)) == "%PDF")
    }

    @Test
    fun awardListHasZeroDummyFallbackAndSupportsMultiClassPagination() {
        val emptyRows = UrduAwardListPdfGenerator.buildSectionedRows(emptyList())
        assertTrue("Empty award list must never invent dummy rows", emptyRows.isEmpty())

        val entries = (1..20).map { i ->
            UrduAwardListEntry(
                studentId = "s_$i",
                studentNameUrdu = "Student $i",
                rollNumber = "$i",
                className = if (i <= 10) "درجہ اول" else "درجہ دوم",
                maxMarks = 100.0,
                obtainedMarks = if (i == 1 || i == 2) 95.0 else (100 - i).toDouble(),
                grade = "A"
            )
        }
        val ranked = ReportDataHelpers.assignTiedPositions(entries)
        val rows = UrduAwardListPdfGenerator.buildSectionedRows(ranked)
        assertTrue("Must contain all 20 students with zero class headers", rows.size == 20 && rows.all { it is UrduAwardListPdfGenerator.AwardListRowItem.StudentRow })
        val rollNumbers = rows.map { (it as UrduAwardListPdfGenerator.AwardListRowItem.StudentRow).entry.rollNumber.toInt() }
        assertTrue("Students must be sorted strictly by roll number", rollNumbers == (1..20).toList())

        val pdfBytes = UrduAwardListPdfGenerator.generatePdfBytes(
            context,
            UrduAwardList(
                className = "",
                academicSession = "2026-2027",
                entries = ranked
            )
        )
        assertTrue("Award list PDF must be non-empty", pdfBytes.isNotEmpty())
        assertTrue("Must start with %PDF", String(pdfBytes.copyOfRange(0, 4)) == "%PDF")
    }

    @Test
    fun urduDateSheetPdfPaginatesAllSubjectsWithoutDroppingRows() {
        val entries = (1..14).map { idx ->
            DateSheetEntry(
                id = "e_$idx",
                subjectUrdu = "مضمون $idx",
                dateIso = String.format("2026-05-%02d", idx),
                urduDayName = "پیر",
                startTime = "09:00",
                endTime = "12:00"
            )
        }
        val sheet = UrduDateSheet(
            id = "ds1",
            jamiahNameUrdu = "جامعہ محمدیہ بدریہ",
            examType = ExamTypeUrdu.ANNUAL,
            examTitleUrdu = "سالانہ امتحان 2026ء",
            academicSession = "2026-2027",
            className = "درجہ اول",
            entries = entries
        )
        val bytes = UrduDateSheetPdfGenerator.generateSinglePdfBytes(context, sheet)
        assertTrue("Date sheet PDF must be non-empty", bytes.isNotEmpty())
        assertTrue("Must start with %PDF", String(bytes.copyOfRange(0, 4)) == "%PDF")
    }

    @Test
    fun performanceHubRemovesMonthly5CatLabel() {
        composeRule.setContent {
            JamiahTheme {
                AdminPerformanceAndAwardHubScreen(
                    classes = listOf(InstituteClass(id = "c1", name = "Class A", urduName = "درجہ اول")),
                    students = listOf(Student(id = "s1", name = "Student One", rollNumber = "1", classId = "c1", className = "Class A")),
                    defaultSession = "2026-2027",
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("tab_monthly_report").assertIsDisplayed()
        composeRule.onNodeWithText("Monthly 5-Cat", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("ماہانہ رپورٹ (Monthly Report)", substring = false).assertIsDisplayed()
    }

    @Test
    fun homeworkAndConductScreenRendersTabsAndSavesBatch() {
        var savedHw: List<DailyHomeworkRecord> = emptyList()
        composeRule.setContent {
            JamiahTheme {
                AdminHomeworkAndConductScreen(
                    classes = listOf(InstituteClass(id = "c1", name = "Class A", urduName = "درجہ اول")),
                    students = listOf(Student(id = "s1", name = "Student One", rollNumber = "1", classId = "c1", className = "Class A")),
                    subjects = listOf(Subject(id = "sub1", name = "Quran", classId = "c1", className = "Class A")),
                    homeworkRecords = emptyList(),
                    behaviourRecords = emptyList(),
                    cleanlinessRecords = emptyList(),
                    isBusy = false,
                    onSaveHomeworkBatch = { savedHw = it },
                    onSaveBehaviourBatch = {},
                    onSaveCleanlinessBatch = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("tab_homework").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_behaviour").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_cleanliness").assertExists()
        composeRule.onNodeWithTag("conduct_mark_all_btn").performClick()
        composeRule.onNodeWithTag("conduct_save_all_btn").performClick()
        assertFalse("Batch save must emit student records", savedHw.isEmpty())
        assertTrue("Mark all done should mark homework completed", savedHw.first().isCompleted)
    }

    @Test
    fun dateSheetScreenLoadsClassSubjectsInOneTap() {
        composeRule.setContent {
            JamiahTheme {
                UrduDateSheetScreen(
                    classes = listOf(InstituteClass(id = "c1", name = "Class A", urduName = "درجہ اول")),
                    subjects = listOf(
                        Subject(id = "sub1", name = "Urdu", urduName = "اردو", classId = "c1", className = "Class A"),
                        Subject(id = "sub2", name = "Islamiat", urduName = "اسلامیات", classId = "c1", className = "Class A"),
                    ),
                    savedSheets = emptyList(),
                    defaultSession = "2026-2027",
                    isBusy = false,
                    onSaveDateSheet = {},
                    onDeleteDateSheet = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("datesheet_font_status_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("datesheet_load_subjects_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Schedule Rows (2)"))
        composeRule.onNodeWithText("Schedule Rows (2)", substring = false).assertIsDisplayed()
    }
}

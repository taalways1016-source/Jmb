package com.example.ui

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.EidPdfDocumentShadow
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.CombinedMonthlyReportData
import com.example.data.model.DateSheetEntry
import com.example.data.model.EidSkinPortalSummary
import com.example.data.model.EidSkinRecord
import com.example.data.model.EidSkinStudent
import com.example.data.model.EidSkinStudentSummary
import com.example.data.model.ExamLanguage
import com.example.data.model.MonthlyStudentCardData
import com.example.data.model.MonthlySubjectMarkRow
import com.example.data.model.QuestionType
import com.example.data.model.RewardListEntrySnapshot
import com.example.data.model.SavedRewardListRecord
import com.example.data.model.SubjectMark
import com.example.data.model.UrduAwardList
import com.example.data.model.UrduAwardListEntry
import com.example.data.model.UrduDateSheet
import com.example.ui.components.OfficialUrduResultCard
import com.example.ui.components.UrduResultCardData
import com.example.ui.theme.JamiahTheme
import com.example.ui.theme.NotoNastaliqFallbackFamily
import com.example.ui.theme.UrduNastaliqFamily
import com.example.util.AiExamPdfGenerator
import com.example.util.EidSkinPdfReportGenerator
import com.example.util.MarksheetPdfData
import com.example.util.MonthlyPerformancePdfGenerator
import com.example.util.PdfExportHelper
import com.example.util.RewardListPdfGenerator
import com.example.util.UrduAwardListPdfGenerator
import com.example.util.UrduDateSheetFontProvider
import com.example.util.UrduDateSheetPdfGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi", shadows = [EidPdfDocumentShadow::class])
class JameelNooriFontVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun bundledJameelNooriFontAssetExistsAndLoadsInProvider() {
        val assetBytes = context.assets.open("fonts/JameelNooriNastaleeq.ttf").use { it.readBytes() }
        assertTrue(
            "Expected licensed JameelNooriNastaleeq.ttf (>10 MB) in assets/fonts/",
            assetBytes.size > 10_000_000
        )

        val status = UrduDateSheetFontProvider.inspectFontStatus(context)
        assertTrue("Jameel Noori Nastaleeq must be detected as available", status.isJameelNooriAvailable)
        assertEquals("Jameel Noori Nastaleeq", status.activeUrduFontName)
        assertNull("Warning message must be null once licensed font is bundled", status.warningMessage)

        val typeface = UrduDateSheetFontProvider.getUrduTypeface(context)
        val boldTypeface = UrduDateSheetFontProvider.getUrduBoldTypeface(context)
        assertNotNull(typeface)
        assertNotNull(boldTypeface)
        assertNotEquals(Typeface.DEFAULT, typeface)

        UrduDateSheetFontProvider.ensureInitialized(context)
        val composeFamily = UrduDateSheetFontProvider.getUrduComposeFontFamily(context)
        assertNotEquals(
            "Primary UrduNastaliqFamily must use JameelNooriNastaleeq instead of Noto fallback",
            NotoNastaliqFallbackFamily,
            composeFamily
        )
        assertSame(composeFamily, UrduNastaliqFamily)
    }

    @Test
    fun jamiahThemeInitializesJameelNooriForRtlUrduResultCard() {
        val sampleCard = UrduResultCardData(
            instituteName = "جامعہ محمدیہ بدریہ",
            examName = "سالانہ امتحان 2026",
            sessionName = "2026-2027",
            academicYear = "2026-2027",
            studentName = "محمد احمد",
            fatherName = "عبدالرحمٰن",
            rollNumber = "101",
            className = "درجہ اول",
            district = "لاہور",
            subjectMarks = listOf(
                SubjectMark(subjectName = "قرآن مجید", totalMarks = 100.0, obtainedMarks = 92.0, passingMarks = 40.0),
                SubjectMark(subjectName = "حدیث شریف", totalMarks = 100.0, obtainedMarks = 88.0, passingMarks = 40.0),
            ),
            totalMarks = 200.0,
            obtainedMarks = 180.0,
            percentage = 90.0,
            grade = "A+",
            urduDivision = "ممتاز",
            passFailStatus = "Pass"
        )

        composeTestRule.setContent {
            JamiahTheme {
                OfficialUrduResultCard(data = sampleCard)
            }
        }

        assertNotEquals(NotoNastaliqFallbackFamily, UrduNastaliqFamily)
        composeTestRule.onNodeWithTag("official_urdu_result_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("محمد احمد", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("قرآن مجید", substring = true).assertIsDisplayed()
    }

    @Test
    fun allUrduPdfGeneratorsProduceValidDocumentsWithJameelNooriLoaded() {
        UrduDateSheetFontProvider.ensureInitialized(context)
        assertTrue(UrduDateSheetFontProvider.inspectFontStatus(context).isJameelNooriAvailable)

        // 1. Official Result Card PDF
        val marksheetFile = PdfExportHelper.createSingleMarksheetPdfFile(
            context,
            MarksheetPdfData(
                instituteName = "جامعہ محمدیہ بدریہ",
                examName = "سالانہ امتحان",
                academicYear = "2026-2027",
                studentName = "حافظ بلال",
                fatherName = "محمد اسلم",
                rollNumber = "201",
                className = "درجہ ثانیہ",
                subjectMarks = listOf(
                    SubjectMark(subjectName = "فقہ", totalMarks = 100.0, obtainedMarks = 85.0, passingMarks = 40.0)
                ),
                totalMarks = 100.0,
                obtainedMarks = 85.0,
                percentage = 85.0,
                grade = "A+",
                passFailStatus = "Pass",
                urduDivision = "ممتاز",
                district = "ملتان",
                sessionName = "2026-2027",
            )
        ).getOrThrow()
        assertTrue("Result card PDF must be generated", marksheetFile.exists() && marksheetFile.length() > 0)

        // 2. Urdu Date Sheet PDF
        val dateSheetBytes = UrduDateSheetPdfGenerator.generateSinglePdfBytes(
            context,
            UrduDateSheet(
                id = "ds_v19",
                examTitleUrdu = "ڈیٹ شیٹ سالانہ امتحان",
                className = "درجہ ثالثہ",
                academicSession = "2026-2027",
                instructionsUrdu = "امتحانی کمرے میں وقت کی پابندی لازمی ہے۔",
                entries = listOf(
                    DateSheetEntry(
                        id = "e1",
                        subjectUrdu = "قرآن مجید و تجوید",
                        dateIso = "2026-12-25",
                        urduDayName = "جمعہ",
                        startTime = "09:00 AM",
                        endTime = "12:00 PM"
                    )
                )
            )
        )
        assertTrue(dateSheetBytes.isNotEmpty())
        assertEquals("%PDF", String(dateSheetBytes.take(4).toByteArray()))

        // 3. Monthly Report Portal PDF
        val monthlyBytes = MonthlyPerformancePdfGenerator.generateCombinedPdfBytes(
            context,
            CombinedMonthlyReportData(
                monthYear = "December 2026",
                academicYear = "2026-2027",
                cards = listOf(
                    MonthlyStudentCardData(
                        studentId = "s1",
                        studentName = "محمد عمر",
                        fatherName = "محمد طارق",
                        rollNumber = "105",
                        classId = "c1",
                        className = "درجہ اول",
                        photoBase64 = "",
                        attendancePercent = 95.0,
                        cleanlinessPercent = 92.0,
                        behaviourPercent = 94.0,
                        homeworkPercent = 100.0,
                        subjectRows = listOf(
                            MonthlySubjectMarkRow("قرآن مجید", 90.0, 100.0),
                            MonthlySubjectMarkRow("حدیث شریف", 90.0, 100.0),
                        ),
                        totalObtained = 180.0,
                        totalMax = 200.0,
                        overallPercent = 90.0,
                        overallGrade = "A+"
                    )
                )
            )
        )
        assertTrue(monthlyBytes.isNotEmpty())
        assertEquals("%PDF", String(monthlyBytes.take(4).toByteArray()))

        // 4. Urdu Award List PDF
        val awardBytes = UrduAwardListPdfGenerator.generatePdfBytes(
            context,
            UrduAwardList(
                examTitleUrdu = "سالانہ امتحان 2026ء",
                className = "درجہ اول",
                subjectNameUrdu = "قرآن مجید",
                academicSession = "2026-2027",
                entries = listOf(
                    UrduAwardListEntry(
                        studentId = "s1",
                        studentNameUrdu = "محمد علی",
                        fatherNameUrdu = "محمد اکرم",
                        rollNumber = "101",
                        classId = "c1",
                        className = "درجہ اول",
                        maxMarks = 100.0,
                        obtainedMarks = 95.0,
                        grade = "A+",
                        positionRank = 1,
                        positionLabel = "اول"
                    )
                )
            )
        )
        assertTrue(awardBytes.isNotEmpty())
        assertEquals("%PDF", String(awardBytes.take(4).toByteArray()))

        // 5. Reward List Portal PDF
        val rewardBytes = RewardListPdfGenerator.generatePdfBytes(
            context = context,
            record = SavedRewardListRecord(
                title = "دسمبر انعامات لسٹ",
                periodLabel = "December 2026",
                className = "درجہ اول",
                entries = listOf(
                    RewardListEntrySnapshot(
                        studentId = "s1",
                        studentName = "محمد زید",
                        rollNumber = "102",
                        className = "درجہ اول",
                        examPercent = 90.0,
                        homeworkPercent = 95.0,
                        behaviourPercent = 92.0,
                        cleanlinessPercent = 90.0,
                        weightedScore = 91.75,
                        rank = 1,
                        positionLabel = "پہلی پوزیشن"
                    )
                )
            )
        )
        assertTrue(rewardBytes.isNotEmpty())
        assertEquals("%PDF", String(rewardBytes.take(4).toByteArray()))

        // 6. AI Exam Paper PDF (Urdu)
        val aiPaperDoc = AiExamPdfGenerator.buildExamPaperPdfDocument(
            context,
            AiGeneratedPaper(
                paperId = "p1",
                examTitle = "سالانہ امتحان 2026",
                className = "درجہ اول",
                subjectName = "اسلامیات",
                language = ExamLanguage.URDU,
                totalMarks = 5,
                timeAllowed = "2 گھنٹے",
                questions = listOf(
                    AiExamQuestion(
                        type = QuestionType.SHORT,
                        prompt = "علم حاصل کرنے کی فضیلت پر دو سطریں لکھیں۔",
                        marks = 5
                    )
                ),
                instructions = listOf("تمام سوالات لازمی ہیں۔")
            )
        )
        assertFalse(aiPaperDoc.pages.isEmpty())
        aiPaperDoc.close()

        // 7. Eid Skin Collection Report PDF
        val eidDoc = EidSkinPdfReportGenerator.buildCompletePdfDocument(
            context = context,
            instituteName = "جامعہ محمدیہ بدریہ",
            summary = EidSkinPortalSummary(
                totalStudents = 1,
                registeredStudentsCount = 0,
                manualStudentsCount = 1,
                totalCollectedSkins = 2,
                studentSummaries = listOf(
                    EidSkinStudentSummary(
                        student = EidSkinStudent(
                            id = "es1",
                            name = "محمد بلال",
                            className = "درجہ اول",
                            rollNumber = "108",
                            totalSkins = 2
                        ),
                        resolvedPhotoBase64 = "",
                        resolvedPhotoUrl = "",
                        records = listOf(
                            EidSkinRecord(
                                id = "r1",
                                studentName = "محمد بلال",
                                skinName = "بکرا کھال",
                                quantity = 2,
                                entryDate = "2026-06-17"
                            )
                        ),
                        skinCount = 2
                    )
                )
            )
        )
        assertFalse(eidDoc.pages.isEmpty())
        eidDoc.close()
    }
}

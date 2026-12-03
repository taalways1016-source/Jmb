package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.InstituteSettings
import com.example.data.model.PublicResult
import com.example.data.model.SubjectMark
import com.example.ui.components.OfficialUrduResultCard
import com.example.ui.components.UrduResultCardData
import com.example.ui.screens.publicportal.PublicResultPortalScreen
import com.example.ui.theme.JamiahTheme
import com.example.ui.viewmodel.PublicPortalUiState
import com.example.util.MarksheetPdfData
import com.example.util.PdfExportHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import java.io.OutputStream
import java.util.zip.ZipFile

@Implements(PdfDocument::class)
class RobolectricPdfDocumentShadow {
    private var lastBitmap: Bitmap? = null

    @Implementation
    protected fun __constructor__() {}

    @Implementation
    protected fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        val bmp = Bitmap.createBitmap(pageInfo.pageWidth.coerceAtLeast(1), pageInfo.pageHeight.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        lastBitmap = bmp
        val canvas = Canvas(bmp)
        return Shadow.newInstance(
            PdfDocument.Page::class.java,
            arrayOf(Canvas::class.java, PdfDocument.PageInfo::class.java),
            arrayOf(canvas, pageInfo)
        )
    }

    @Implementation
    protected fun finishPage(@Suppress("UNUSED_PARAMETER") page: PdfDocument.Page) {}

    @Implementation
    protected fun writeTo(out: OutputStream) {
        out.write("%PDF-1.4\n% Jamiah Muhammadia Badaria Test Stream\n%%EOF\n".toByteArray())
        out.flush()
    }

    @Implementation
    protected fun close() {
        lastBitmap?.recycle()
        lastBitmap = null
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi", shadows = [RobolectricPdfDocumentShadow::class])
class ResultPortalAndCardRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleMarks(count: Int = 6): List<SubjectMark> {
        val baseNames = listOf("قرآن مجید", "تفسیر", "حدیث شریف", "فقہ", "تاریخ", "عقائد", "نحو", "صرف", "بلاغت", "تجوید")
        return (0 until count).map { idx ->
            SubjectMark(
                subjectId = "sub_$idx",
                subjectName = baseNames[idx % baseNames.size],
                urduName = baseNames[idx % baseNames.size],
                obtainedMarks = 90.0,
                totalMarks = 100.0,
                passingMarks = 40.0,
                percentage = 90.0,
                isEntered = true
            )
        }
    }

    @Test
    fun publicPortal_hasSingleRollNumberInputAndViewResultButton_noExamDropdown() {
        var searchedQuery = ""
        var portalState by mutableStateOf(PublicPortalUiState())

        composeRule.setContent {
            JamiahTheme {
                PublicResultPortalScreen(
                    settings = InstituteSettings(),
                    exams = emptyList(),
                    uiState = portalState,
                    onSelectExam = {},
                    onRollQueryChange = { portalState = portalState.copy(rollNumberQuery = it) },
                    onSearch = {
                        searchedQuery = portalState.rollNumberQuery
                        portalState = portalState.copy(
                            hasSearched = true,
                            result = PublicResult(
                                id = "12345",
                                examId = "ex1",
                                examName = "سالانہ امتحان 2026",
                                sessionName = "سالانہ امتحان 2026",
                                academicYear = "2026-2027",
                                studentName = "محمد احمد",
                                fatherName = "محمد اسماعیل",
                                rollNumber = "12345",
                                className = "درس نظامی",
                                district = "لاہور",
                                subjectMarks = sampleMarks(6),
                                totalMarks = 600.0,
                                obtainedMarks = 540.0,
                                percentage = 90.0,
                                grade = "A+",
                                urduDivision = "اول",
                                passFailStatus = "Pass",
                                isPublished = true
                            )
                        )
                    },
                    onBack = {}
                )
            }
        }

        // Verify exact Urdu portal heading and strictly Roll Number field only (no exam selector)
        composeRule.onNodeWithTag("public_portal_heading").assertIsDisplayed()
        composeRule.onNodeWithTag("public_roll_number_input").assertIsDisplayed()
        composeRule.onNodeWithTag("public_search_result_button").assertIsDisplayed()
        composeRule.onNodeWithTag("public_exam_selector").assertDoesNotExist()

        // Enter roll number and click نتیجہ دیکھیں
        composeRule.onNodeWithTag("public_roll_number_input").performTextInput("12345")
        composeRule.onNodeWithTag("public_search_result_button").performClick()
        composeRule.waitForIdle()

        assertEquals("12345", searchedQuery)
        composeRule.onNodeWithTag("official_urdu_result_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("محمد احمد").assertIsDisplayed()
        composeRule.onNodeWithTag("public_download_pdf_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun publicPortal_displaysExactUrduErrorForMissingOrUnpublishedRollNumber() {
        val exactError = "معذرت! اس رول نمبر کا کوئی نتیجہ موجود نہیں۔ براہِ کرم اپنا رول نمبر درست درج کریں۔"
        composeRule.setContent {
            JamiahTheme {
                PublicResultPortalScreen(
                    settings = InstituteSettings(),
                    exams = emptyList(),
                    uiState = PublicPortalUiState(
                        rollNumberQuery = "99999",
                        hasSearched = true,
                        result = null,
                        errorMessage = exactError
                    ),
                    onSelectExam = {},
                    onRollQueryChange = {},
                    onSearch = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("public_portal_error_card").assertIsDisplayed()
        composeRule.onNodeWithText(exactError).assertIsDisplayed()
    }

    @Test
    fun officialUrduResultCard_adaptsToVariableSubjectRowCounts() {
        composeRule.setContent {
            JamiahTheme {
                OfficialUrduResultCard(
                    data = UrduResultCardData(
                        examName = "ششماہی امتحان",
                        sessionName = "ششماہی امتحان 2026",
                        academicYear = "2026-2027",
                        studentName = "عبدالرحمن بن محمد اسلم",
                        fatherName = "محمد اسلم خان",
                        rollNumber = "JMB-1042",
                        className = "حفظ القرآن",
                        district = "ملتان",
                        subjectMarks = sampleMarks(9),
                        totalMarks = 900.0,
                        obtainedMarks = 810.0,
                        percentage = 90.0,
                        grade = "A+",
                        urduDivision = "ممتاز",
                        passFailStatus = "Pass",
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("official_urdu_result_card").assertIsDisplayed()
        composeRule.onNodeWithText("بلاغت").assertIsDisplayed()
        composeRule.onNodeWithText("نتیجہ : پاس").assertIsDisplayed()
        composeRule.onNodeWithText("درجہ : ممتاز").assertIsDisplayed()
    }

    @Test
    fun pdfExportHelper_generatesValidSinglePdfAndClassZipFile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val card1 = MarksheetPdfData(
            instituteName = "جامعہ محمدیہ بدریہ",
            examName = "Annual Exam 2026",
            academicYear = "2026-2027",
            studentName = "محمد احمد",
            fatherName = "محمد اسماعیل",
            rollNumber = "12345",
            className = "درس نظامی",
            subjectMarks = sampleMarks(6),
            totalMarks = 600.0,
            obtainedMarks = 540.0,
            percentage = 90.0,
            grade = "A+",
            passFailStatus = "Pass",
            urduDivision = "اول",
            district = "لاہور",
            sessionName = "سالانہ امتحان 2026"
        )
        val card2 = card1.copy(studentName = "محمد عمر", rollNumber = "12346")

        val singlePdfResult = PdfExportHelper.createSingleMarksheetPdfFile(context, card1)
        assertTrue(
            "PDF creation failed: ${singlePdfResult.exceptionOrNull()?.stackTraceToString()}",
            singlePdfResult.isSuccess
        )
        val pdfFile = singlePdfResult.getOrThrow()
        assertTrue("Expected PDF file to exist", pdfFile.exists())

        val zipResult = PdfExportHelper.createClassResultCardsZipFile(
            context = context,
            examName = "Annual_2026",
            className = "Dars_Nizami",
            cards = listOf(card1, card2)
        )
        assertTrue(
            "ZIP creation failed: ${zipResult.exceptionOrNull()?.stackTraceToString()}",
            zipResult.isSuccess
        )
        val zipFile = zipResult.getOrThrow()
        assertTrue("Expected ZIP file to exist and be non-empty", zipFile.exists() && zipFile.length() > 0L)

        ZipFile(zipFile).use { zip ->
            val entries = zip.entries().toList()
            assertEquals(2, entries.size)
            assertTrue(entries.all { it.name.endsWith(".pdf") })
        }
    }
}

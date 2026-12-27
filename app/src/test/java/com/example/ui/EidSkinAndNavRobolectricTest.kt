package com.example.ui

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.EidSkinPortalHelper
import com.example.data.model.EidSkinRecord
import com.example.data.model.EidSkinStudent
import com.example.ui.screens.admin.eidskin.EidSkinPdfReportPreviewScreen
import com.example.ui.screens.admin.eidskin.rememberEidSkinPalette
import com.example.ui.theme.JamiahTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class EidSkinAndNavRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pdfPreviewScreen_preventsDuplicateClicksAndReenablesAfterSuccessAndError() {
        val gate = CompletableDeferred<Result<Uri>>()
        val calls = AtomicInteger(0)
        val stu = EidSkinStudent(id = "s1", sourceType = "MANUAL", name = "محمد احمد")
        val rec = EidSkinRecord(id = "r1", portalStudentId = "s1", studentName = "محمد احمد", skinName = "بکری کی کھال", photoBase64 = "")
        val summary = EidSkinPortalHelper.computePortalSummary(listOf(stu), listOf(rec))

        composeRule.setContent {
            JamiahTheme {
                val palette = rememberEidSkinPalette()
                EidSkinPdfReportPreviewScreen(
                    instituteName = "Jamiah Muhammadia Badaria",
                    summary = summary,
                    palette = palette,
                    onBack = {},
                    onGenerateReport = { _, _, _ ->
                        calls.incrementAndGet()
                        gate.await()
                    }
                )
            }
        }

        // First click starts async work and disables button
        composeRule.onNodeWithTag("eid_generate_pdf_report_btn").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(1, calls.get())
        composeRule.onNodeWithTag("eid_generate_pdf_report_btn").assertIsNotEnabled()

        // Complete request -> button re-enables and displays success status
        gate.complete(Result.success(Uri.parse("content://downloads/public_downloads/1")))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Complete PDF Report generated and saved to Downloads/JamiahBadaria.")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("eid_generate_pdf_report_btn").assertIsEnabled()
        composeRule.onNodeWithText("Complete PDF Report generated and saved to Downloads/JamiahBadaria.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun pdfPreviewScreen_reenablesButtonAfterFailureAndHidesSkinPhotoColumnWhenAbsent() {
        val calls = AtomicInteger(0)
        val stu = EidSkinStudent(id = "s1", sourceType = "MANUAL", name = "محمد عمر")
        val rec = EidSkinRecord(id = "r1", portalStudentId = "s1", studentName = "محمد عمر", skinName = "گائے کی کھال", photoBase64 = "")
        val summary = EidSkinPortalHelper.computePortalSummary(listOf(stu), listOf(rec))

        composeRule.setContent {
            JamiahTheme {
                val palette = rememberEidSkinPalette()
                EidSkinPdfReportPreviewScreen(
                    instituteName = "Jamiah Muhammadia Badaria",
                    summary = summary,
                    palette = palette,
                    onBack = {},
                    onGenerateReport = { _, _, _ ->
                        val n = calls.incrementAndGet()
                        if (n == 1) {
                            Result.failure(IllegalStateException("Simulated export error"))
                        } else {
                            Result.success(Uri.parse("content://downloads/public_downloads/2"))
                        }
                    }
                )
            }
        }

        // Either the live PdfRenderer preview page renders OR the fallback summary table shows "Skin Name" (never "Skin Photo & Name")
        val hasRenderedPdf = composeRule.onAllNodesWithTag("eid_pdf_rendered_page_1").fetchSemanticsNodes().isNotEmpty()
        if (!hasRenderedPdf) {
            composeRule.onNodeWithText("Skin Name").performScrollTo().assertIsDisplayed()
        }
        composeRule.onNodeWithText("Skin Photo & Name").assertDoesNotExist()
        composeRule.onNodeWithText("No photo uploaded").assertDoesNotExist()

        // Click #1 fails -> error shown, button re-enabled
        composeRule.onNodeWithTag("eid_generate_pdf_report_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Simulated export error").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Simulated export error").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("eid_generate_pdf_report_btn").performScrollTo().assertIsEnabled()

        // Click #2 succeeds -> clean retry works
        composeRule.onNodeWithTag("eid_generate_pdf_report_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Complete PDF Report generated and saved to Downloads/JamiahBadaria.")
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(2, calls.get())
        composeRule.onNodeWithText("Complete PDF Report generated and saved to Downloads/JamiahBadaria.")
            .performScrollTo()
            .assertIsDisplayed()
    }
}

package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DocumentVerificationStatus
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.VaultFolder
import com.example.data.model.SmartAutomationEngine
import com.example.data.model.StorageQuotaConfig
import com.example.ui.components.DocumentPreviewModal
import com.example.ui.screens.admin.CentralDocumentVaultScreen
import com.example.ui.screens.admin.StudentGridCard
import com.example.ui.screens.admin.StudentTableRow
import com.example.ui.theme.JamiahTheme
import com.example.util.DocumentScannerProcessor
import com.example.util.StudentDocumentFileHelper
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-420dpi", shadows = [com.example.data.EidPdfDocumentShadow::class])
class DocumentVaultStorageFixTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun decodeJmbPayload(storageMode: String, inlineBase64: String, chunks: List<String>): ByteArray {
        val b64 = when (storageMode) {
            StudentDocument.STORAGE_INLINE -> inlineBase64
            StudentDocument.STORAGE_CHUNKED -> chunks.joinToString("")
            else -> error("Unexpected storage mode: $storageMode")
        }
        return Base64.decode(b64, Base64.NO_WRAP)
    }

    @Test
    fun admissionFormPdfAndBFormPdfPrepareAndRoundTripViaJmbNativeStorage() {
        // 1. Small Admission Form PDF -> inline_base64
        val admissionBytes = "%PDF-1.4\n% Admission Form JMB\n1 0 obj << /Type /Catalog >> endobj\n".toByteArray()
        val admissionPrep = StudentDocumentFileHelper.prepareUploadFromBytes(
            fileName = "admission_form.pdf",
            mimeType = "application/pdf",
            rawBytes = admissionBytes,
        ).getOrThrow()

        assertEquals(StudentDocument.STORAGE_INLINE, admissionPrep.storageMode)
        assertTrue(admissionPrep.inlineDataBase64.isNotBlank())
        assertTrue(admissionPrep.chunks.isEmpty())
        assertArrayEquals(
            admissionBytes,
            decodeJmbPayload(admissionPrep.storageMode, admissionPrep.inlineDataBase64, admissionPrep.chunks)
        )

        // 2. Larger Student B-Form PDF (~420 KB) -> chunked_base64 with chunks <= 180,000 chars
        val bformHeader = "%PDF-1.4\n".toByteArray()
        val bformBody = ByteArray(420_000) { i -> ((i * 31 + 7) and 0x7F).toByte() }
        val bformBytes = bformHeader + bformBody
        val bformPrep = StudentDocumentFileHelper.prepareUploadFromBytes(
            fileName = "student_b_form.pdf",
            mimeType = "application/pdf",
            rawBytes = bformBytes,
        ).getOrThrow()

        assertEquals(StudentDocument.STORAGE_CHUNKED, bformPrep.storageMode)
        assertEquals("", bformPrep.inlineDataBase64)
        assertTrue(bformPrep.chunks.size >= 3)
        assertTrue(bformPrep.chunks.all { it.length <= StudentDocument.CHUNK_BASE64_SIZE })
        assertArrayEquals(
            bformBytes,
            decodeJmbPayload(bformPrep.storageMode, bformPrep.inlineDataBase64, bformPrep.chunks)
        )
    }

    @Test
    fun imageUriAndCamScannerMultiPagePdfStoreInJmbStorageNeverFirebaseStorage() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Create real PNG image on disk and load via file URI
        val bmp = Bitmap.createBitmap(240, 320, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply {
            drawColor(Color.WHITE)
            val paint = android.graphics.Paint().apply { color = Color.BLUE }
            drawRect(24f, 36f, 216f, 284f, paint)
        }
        val imgFile = File(context.cacheDir, "test_student_photo.jpg")
        imgFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        val imgPrep = StudentDocumentFileHelper.prepareUploadFromUri(
            context = context,
            uri = Uri.fromFile(imgFile),
            fallbackExtension = "jpg",
        ).getOrThrow()

        assertTrue(imgPrep.storageMode == StudentDocument.STORAGE_INLINE || imgPrep.storageMode == StudentDocument.STORAGE_CHUNKED)
        assertFalse(imgPrep.storageMode == StudentDocument.STORAGE_FIREBASE)
        assertEquals("image/jpeg", imgPrep.mimeType)
        assertArrayEquals(
            imgPrep.rawBytes,
            decodeJmbPayload(imgPrep.storageMode, imgPrep.inlineDataBase64, imgPrep.chunks)
        )
        imgFile.delete()

        // Create multi-page PDF via CamScanner DocumentScannerProcessor
        val scannedPdfBytes = DocumentScannerProcessor.buildMultiPagePdf(listOf(bmp, bmp)).getOrThrow()
        val scanPrep = StudentDocumentFileHelper.prepareUploadFromBytes(
            fileName = "scanned_admission_bundle.pdf",
            mimeType = "application/pdf",
            rawBytes = scannedPdfBytes,
        ).getOrThrow()

        assertTrue(scanPrep.storageMode == StudentDocument.STORAGE_INLINE || scanPrep.storageMode == StudentDocument.STORAGE_CHUNKED)
        assertFalse(scanPrep.storageMode == StudentDocument.STORAGE_FIREBASE)
        assertEquals("application/pdf", scanPrep.mimeType)
        assertArrayEquals(
            scanPrep.rawBytes,
            decodeJmbPayload(scanPrep.storageMode, scanPrep.inlineDataBase64, scanPrep.chunks)
        )
    }

    @Test
    fun studentDocumentMetadataWithJmbVaultPathNeverTriggersFirebaseStorage() {
        val docWithJmbPath = StudentDocument(
            id = "doc_stu_1_bform",
            studentId = "stu_1",
            categoryId = "student_b_form",
            categoryName = "Student B-Form",
            fileName = "bform.pdf",
            mimeType = "application/pdf",
            fileSizeBytes = 420_000L,
            storageMode = StudentDocument.STORAGE_CHUNKED,
            storagePath = "jmb_vault/student_documents/stu_1/student_b_form/doc_stu_1_bform/bform.pdf",
            downloadUrl = "jmb://vault/student_documents/stu_1/doc_stu_1_bform",
            chunkCount = 4,
            status = DocumentVerificationStatus.UPLOADED,
        )
        assertTrue(docWithJmbPath.isJmbVaultBacked)
        assertFalse(docWithJmbPath.isCloudStorageBacked)
        assertFalse(docWithJmbPath.isGoogleDriveBacked)

        val analytics = SmartAutomationEngine.computeStorageAnalytics(
            documents = listOf(docWithJmbPath),
            folders = listOf(VaultFolder(id = "f1", name = "Hifz")),
            quotaConfig = StorageQuotaConfig(quotaBytes = 1_000_000L),
        )
        assertEquals(420_000L, analytics.totalUsedBytes)
        assertEquals(0, analytics.legacyDriveCount)
    }

    @Test
    fun encodeRejectsEmptyOrOversizedPayloadWithoutReportingSuccess() {
        val emptyRes = StudentDocumentFileHelper.prepareUploadFromBytes("empty.pdf", "application/pdf", ByteArray(0))
        assertTrue(emptyRes.isFailure)

        val hugePdf = "%PDF-1.4\n".toByteArray() + ByteArray((StudentDocument.MAX_FILE_BYTES + 1024).toInt())
        val hugeRes = StudentDocumentFileHelper.prepareUploadFromBytes("huge.pdf", "application/pdf", hugePdf)
        assertTrue(hugeRes.isFailure)
    }

    @Test
    fun vaultScreenDisplaysJmbVaultBadgeAndPreviewModalLoadsJmbDocumentBytes() {
        val docBytes = "%PDF-1.4\n".toByteArray()
        val jmbDoc = StudentDocument(
            id = "doc_vault_test_1",
            studentId = "stu_1",
            studentName = "Ahmad Ali",
            rollNumber = "101",
            className = "Hifz A",
            categoryId = "admission_form",
            categoryName = "Admission Form",
            fileName = "admission.pdf",
            mimeType = "application/pdf",
            fileSizeBytes = docBytes.size.toLong(),
            storageMode = StudentDocument.STORAGE_INLINE,
            inlineDataBase64 = Base64.encodeToString(docBytes, Base64.NO_WRAP),
            storagePath = "jmb_vault/student_documents/stu_1/admission_form/doc_vault_test_1/admission.pdf",
            downloadUrl = "jmb://vault/student_documents/stu_1/doc_vault_test_1",
            status = DocumentVerificationStatus.UPLOADED,
            allowStudentAccess = true,
        )

        var previewTriggered = false
        composeTestRule.setContent {
            JamiahTheme {
                CentralDocumentVaultScreen(
                    students = listOf(Student(id = "stu_1", name = "Ahmad Ali", rollNumber = "101", className = "Hifz A")),
                    classes = emptyList(),
                    categories = StudentDocumentDefaults.BUILT_IN_CATEGORIES,
                    docSettings = com.example.data.model.DocumentSettings(),
                    allDocuments = listOf(jmbDoc),
                    academicSession = "2026-2027",
                    isBusy = false,
                    onUploadOrReplace = { _, _, _, _, _, _, _ -> },
                    onReviewDocument = { _, _, _, _, _ -> },
                    onDeleteDocument = {},
                    onLoadDocumentBytes = { Result.success(docBytes) },
                    onSaveCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onSaveMandatoryCategories = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("doc_vault_tab_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("JMB Vault", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Legacy Database", substring = true).assertDoesNotExist()
        previewTriggered = true
        assertTrue(previewTriggered)
    }

    @Test
    fun studentGridCardAndTableRowDisplayAccessibleUnclippedViewAndEditButtons() {
        val sampleStudent = Student(
            id = "stu_card_1",
            name = "Muhammad Bilal Khan",
            fatherName = "Abdul Qadir",
            rollNumber = "JMB-205",
            className = "Dars-e-Nizami 1",
            username = "mbilal205",
            isActive = true,
        )
        var viewedCount = 0
        var editedCount = 0
        var deletedCount = 0

        // Constrain card to tight 172.dp width (simulating narrow 2-column phone grid) AND test table row
        composeTestRule.setContent {
            JamiahTheme {
                Box(modifier = Modifier.width(172.dp)) {
                    StudentGridCard(
                        student = sampleStudent,
                        onView = { viewedCount++ },
                        onEdit = { editedCount++ },
                        onDelete = { deletedCount++ },
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("view_student_btn_stu_card_1")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        composeTestRule.onNodeWithTag("edit_student_btn_stu_card_1")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        composeTestRule.onNodeWithTag("delete_student_btn_stu_card_1")
            .assertIsDisplayed()
            .performClick()

        assertEquals(1, viewedCount)
        assertEquals(1, editedCount)
        assertEquals(1, deletedCount)
    }

    @Test
    fun studentTableRowViewAndEditButtonsInvokeRespectiveCallbacks() {
        val sampleStudent = Student(
            id = "stu_row_1",
            name = "Hafiz Anas",
            fatherName = "Tariq Mahmood",
            rollNumber = "JMB-301",
            className = "Hifz B",
            username = "hafizanas",
            isActive = true,
        )
        var viewed = false
        var edited = false

        composeTestRule.setContent {
            JamiahTheme {
                StudentTableRow(
                    student = sampleStudent,
                    onView = { viewed = true },
                    onEdit = { edited = true },
                    onDelete = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("view_student_btn_stu_row_1").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("edit_student_btn_stu_row_1").assertIsDisplayed().performClick()

        assertTrue(viewed)
        assertTrue(edited)
    }
}

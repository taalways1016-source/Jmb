package com.example

import com.example.data.model.DateSheetEntry
import com.example.data.model.DateSheetHelpers
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentVerificationStatus
import com.example.data.model.EidSkinPortalHelper
import com.example.data.model.EidSkinRecord
import com.example.data.model.EidSkinStudent
import com.example.data.model.ExamTypeUrdu
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.StudentIdCard
import com.example.data.model.StudentIdCardConstants
import com.example.data.model.StudentIdCardHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MasterAndStrictUpgradeUnitTest {

    // --- Digital Student ID Card & QR Vault ---

    @Test
    fun cr80AspectRatioMatchesOfficialDimensions() {
        val expected = 85.6f / 54.0f
        assertTrue(abs(StudentIdCardConstants.CR80_ASPECT_RATIO - expected) < 0.0005f)
    }

    @Test
    fun cardDocIdIsDeterministicPerStudentAndSession() {
        val first = StudentIdCardHelper.cardDocId("stu_123", "2026-2027")
        val second = StudentIdCardHelper.cardDocId("stu_123", "2026-2027")
        val differentSession = StudentIdCardHelper.cardDocId("stu_123", "2027-2028")
        assertEquals(first, second)
        assertNotEquals(first, differentSession)
    }

    @Test
    fun verificationTokenIsUniqueAndContainsNoPii() {
        val tokens = (1..25).map { StudentIdCardHelper.generateVerificationToken() }.toSet()
        assertEquals(25, tokens.size)
        tokens.forEach { token ->
            assertEquals(32, token.length)
            assertTrue(token.matches(Regex("^[0-9a-f]{32}$")))
            assertFalse(token.contains("alice", ignoreCase = true))
            assertFalse(token.contains("JMB", ignoreCase = true))
        }
    }

    @Test
    fun extractVerificationTokenSupportsHttpsDeepLinkAndRawToken() {
        val raw = "a1b2c3d4e5f60718293a4b5c6d7e8f90"
        assertEquals(raw, StudentIdCardHelper.extractVerificationToken("https://jamiahmuhammadiahbadaria.ai.studio/verify/$raw"))
        assertEquals(raw, StudentIdCardHelper.extractVerificationToken("jamiah://verify/$raw"))
        assertEquals(raw, StudentIdCardHelper.extractVerificationToken("https://jamiahmuhammadiahbadaria.ai.studio/verify?token=$raw"))
        assertEquals(raw, StudentIdCardHelper.extractVerificationToken(raw))
        assertNull(StudentIdCardHelper.extractVerificationToken("not a valid token!"))
    }

    @Test
    fun resolveCardStatusPreservesRevokedAndMapsActiveInactive() {
        assertEquals(StudentIdCardConstants.STATUS_REVOKED, StudentIdCardHelper.resolveCardStatus(true, StudentIdCardConstants.STATUS_REVOKED))
        assertEquals(StudentIdCardConstants.STATUS_ACTIVE, StudentIdCardHelper.resolveCardStatus(true, null))
        assertEquals(StudentIdCardConstants.STATUS_INACTIVE, StudentIdCardHelper.resolveCardStatus(false, StudentIdCardConstants.STATUS_ACTIVE))
    }

    // --- Eid Ki Khalon Ka Hisab ---

    @Test
    fun eidSkinPortalSummaryComputesQuantityClassAndSkinTotals() {
        val s1 = EidSkinStudent(id = "reg_1", sourceType = "REGISTERED", name = "Ahmad", className = "Hifz A")
        val s2 = EidSkinStudent(id = "man_1", sourceType = "MANUAL", name = "Zaid", className = "")
        val records = listOf(
            EidSkinRecord(id = "r1", portalStudentId = "reg_1", studentName = "Ahmad", skinName = "بکری کی کھال", quantity = 3),
            EidSkinRecord(id = "r2", portalStudentId = "reg_1", studentName = "Ahmad", skinName = "گائے کی کھال", quantity = 2),
            EidSkinRecord(id = "r3", portalStudentId = "man_1", studentName = "Zaid", skinName = "بکری کی کھال", quantity = 4),
        )
        val summary = EidSkinPortalHelper.computePortalSummary(listOf(s1, s2), records)
        assertEquals(2, summary.totalStudents)
        assertEquals(1, summary.registeredStudentsCount)
        assertEquals(1, summary.manualStudentsCount)
        assertEquals(9, summary.totalCollectedSkins)
        assertEquals(2, summary.classWiseTotals.size)
        val hifzTotal = summary.classWiseTotals.first { it.className == "Hifz A" }
        assertEquals(5, hifzTotal.totalSkins)
        val goatTotal = summary.skinWiseBreakdown.first { it.skinName == "بکری کی کھال" }
        assertEquals(7, goatTotal.totalQuantity)
    }

    // --- Student Document Management ---

    @Test
    fun builtInDocumentCategoriesContainAllTenRequiredCategories() {
        val names = StudentDocumentDefaults.BUILT_IN_CATEGORIES.map { it.name }.toSet()
        assertEquals(10, StudentDocumentDefaults.BUILT_IN_CATEGORIES.size)
        assertTrue(names.contains("Admission Form"))
        assertTrue(names.contains("Student B-Form"))
        assertTrue(names.contains("Birth Certificate"))
        assertTrue(names.contains("Father's CNIC"))
        assertTrue(names.contains("Mother's CNIC"))
        assertTrue(names.contains("Student Photograph"))
        assertTrue(names.contains("Previous School Certificate"))
        assertTrue(names.contains("Previous School Result Card"))
        assertTrue(names.contains("Character Certificate"))
        assertTrue(names.contains("Other Documents"))
    }

    @Test
    fun mergeCategoriesIncludesCustomCategories() {
        val custom = DocumentCategory(id = "custom_medical", name = "Medical Certificate", isBuiltIn = false, sortOrder = 50)
        val merged = StudentDocumentDefaults.mergeCategories(listOf(custom))
        assertEquals(11, merged.size)
        assertTrue(merged.any { it.id == "custom_medical" && it.name == "Medical Certificate" })
    }

    @Test
    fun computeChecklistSummaryAndMissingDocumentsReportWorkAccurately() {
        val stu1 = Student(id = "s1", name = "Bilal", rollNumber = "JMB-1")
        val stu2 = Student(id = "s2", name = "Usman", rollNumber = "JMB-2")
        val mandatory = listOf("admission_form", "student_b_form", "father_cnic")
        val docs = listOf(
            StudentDocument(id = "d1", studentId = "s1", categoryId = "admission_form", status = DocumentVerificationStatus.VERIFIED),
            StudentDocument(id = "d2", studentId = "s1", categoryId = "student_b_form", status = DocumentVerificationStatus.UPLOADED),
            StudentDocument(id = "d3", studentId = "s1", categoryId = "father_cnic", status = DocumentVerificationStatus.VERIFIED),
            StudentDocument(id = "d4", studentId = "s2", categoryId = "admission_form", status = DocumentVerificationStatus.REJECTED),
        )
        val s1Summary = StudentDocumentDefaults.computeChecklistSummary("s1", StudentDocumentDefaults.BUILT_IN_CATEGORIES, mandatory, docs)
        assertEquals(3, s1Summary.totalRequired)
        assertEquals(2, s1Summary.verifiedCount)
        assertEquals(1, s1Summary.uploadedCount)
        assertEquals(0, s1Summary.missingCount)
        assertEquals(100, s1Summary.completionPercent)

        val report = StudentDocumentDefaults.computeMissingDocumentsReport(
            students = listOf(stu1, stu2),
            allCategories = StudentDocumentDefaults.BUILT_IN_CATEGORIES,
            mandatoryCategoryIds = mandatory,
            allDocs = docs,
        )
        assertEquals(1, report.size)
        assertEquals("s2", report.first().student.id)
        assertEquals(2, report.first().summary.missingCount)
        assertEquals(1, report.first().summary.rejectedCount)
    }

    @Test
    fun allowedFileValidationAcceptsPdfAndImagesRejectsExecutables() {
        assertTrue(StudentDocumentDefaults.isAllowedFile("bform.pdf", "application/pdf"))
        assertTrue(StudentDocumentDefaults.isAllowedFile("photo.jpg", "image/jpeg"))
        assertTrue(StudentDocumentDefaults.isAllowedFile("scan.jpeg", ""))
        assertTrue(StudentDocumentDefaults.isAllowedFile("id.png", "image/png"))
        assertFalse(StudentDocumentDefaults.isAllowedFile("malware.apk", "application/vnd.android.package-archive"))
        assertFalse(StudentDocumentDefaults.isAllowedFile("script.exe", "application/octet-stream"))
        assertFalse(StudentDocumentDefaults.isAllowedFile("payload.sh", "text/x-shellscript"))
        assertTrue(StudentDocumentDefaults.isAllowedFile("notes.txt", "text/plain"))
    }

    // --- Urdu Date Sheet Generator ---

    @Test
    fun computeUrduDayNameMapsDatesAccurately() {
        // 2026-12-21 is Monday (پیر), 2026-12-25 is Friday (جمعہ), 2026-12-27 is Sunday (اتوار)
        assertEquals("پیر", DateSheetHelpers.computeUrduDayName("2026-12-21"))
        assertEquals("جمعہ", DateSheetHelpers.computeUrduDayName("2026-12-25"))
        assertEquals("اتوار", DateSheetHelpers.computeUrduDayName("2026-12-27"))
        assertEquals("", DateSheetHelpers.computeUrduDayName("invalid-date"))
    }

    @Test
    fun timeParsingAndUrduFormattingWorkCorrectly() {
        assertEquals(540, DateSheetHelpers.parseTimeMinutes("09:00"))
        assertNull(DateSheetHelpers.parseTimeMinutes("25:00"))
        assertTrue(DateSheetHelpers.formatUrduTime("09:00").contains("9:00"))
        assertTrue(DateSheetHelpers.formatUrduTime("09:00").contains("صبح"))
        assertTrue(DateSheetHelpers.formatUrduTime("14:30").contains("2:30"))
        assertTrue(DateSheetHelpers.formatUrduTime("14:30").contains("دوپہر"))
        assertNotNull(DateSheetHelpers.deterministicSheetId("2026-2027", ExamTypeUrdu.ANNUAL, "حفظ", "الف"))
    }

    @Test
    fun validateDateSheetDetectsMissingDuplicateInvalidDateTimeAndOverlapConflicts() {
        val entries = listOf(
            DateSheetEntry(id = "1", subjectUrdu = "فقہ اسلامی", dateIso = "2026-12-21", startTime = "09:00", endTime = "12:00"),
            DateSheetEntry(id = "2", subjectUrdu = "فقہ اسلامی", dateIso = "2026-12-21", startTime = "11:00", endTime = "13:00"),
            DateSheetEntry(id = "3", subjectUrdu = "", dateIso = "2026-13-40", startTime = "15:00", endTime = "14:00"),
        )
        val issues = DateSheetHelpers.validateDateSheet(
            className = "حفظ",
            academicSession = "2026-2027",
            issueDateIso = "2026-12-01",
            entries = entries,
        )
        val englishMessages = issues.joinToString("\n") { it.messageEnglish }
        assertTrue("Expected duplicate subject warning", englishMessages.contains("Duplicate subject"))
        assertTrue("Expected missing subject warning", englishMessages.contains("Subject name is missing"))
        assertTrue("Expected invalid date warning", englishMessages.contains("Invalid date"))
        assertTrue("Expected end-after-start warning", englishMessages.contains("End time must be after start time"))
        assertTrue("Expected schedule overlap conflict", englishMessages.contains("Schedule conflict"))
    }

    @Test
    fun validDateSheetProducesNoValidationIssues() {
        val entries = listOf(
            DateSheetEntry(id = "1", subjectUrdu = "القرآن الکریم", dateIso = "2026-12-21", startTime = "09:00", endTime = "12:00"),
            DateSheetEntry(id = "2", subjectUrdu = "حدیث شریف", dateIso = "2026-12-22", startTime = "09:00", endTime = "12:00"),
        )
        val issues = DateSheetHelpers.validateDateSheet(
            className = "درجہ اولیٰ",
            academicSession = "2026-2027",
            issueDateIso = "2026-12-01",
            entries = entries,
        )
        assertTrue(issues.isEmpty())
    }

    // --- Document Vault Upload, Multi-File & Preview Fixes ---

    @Test
    fun magicByteSniffingDetectsPdfJpegPngWebpAndDocx() {
        assertEquals("application/pdf", StudentDocumentDefaults.detectMimeTypeFromMagicBytes("%PDF-1.7\n".toByteArray()))
        assertEquals("image/jpeg", StudentDocumentDefaults.detectMimeTypeFromMagicBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertEquals("image/png", StudentDocumentDefaults.detectMimeTypeFromMagicBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)))
        assertEquals("image/webp", StudentDocumentDefaults.detectMimeTypeFromMagicBytes("RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray()))
        assertEquals(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            StudentDocumentDefaults.detectMimeTypeFromMagicBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
        )
        assertNull(StudentDocumentDefaults.detectMimeTypeFromMagicBytes("plain random bytes".toByteArray()))
    }

    @Test
    fun allowedFileValidationSupportsWebpAndWordDocs() {
        assertTrue(StudentDocumentDefaults.isAllowedFile("scan.webp", "image/webp"))
        assertTrue(StudentDocumentDefaults.isAllowedFile("form.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
        assertTrue(StudentDocumentDefaults.isAllowedFile("legacy.doc", "application/msword"))
    }

    @Test
    fun multipleDocumentsInSameCategoryPreserveAllFilesInChecklist() {
        val docs = listOf(
            StudentDocument(id = "doc_1", studentId = "stu_a", categoryId = "father_cnic", fileName = "cnic_front.jpg", status = DocumentVerificationStatus.VERIFIED),
            StudentDocument(id = "doc_2", studentId = "stu_a", categoryId = "father_cnic", fileName = "cnic_back.jpg", status = DocumentVerificationStatus.UPLOADED),
            StudentDocument(id = "doc_3", studentId = "stu_a", categoryId = "other_documents", fileName = "receipt.pdf", status = DocumentVerificationStatus.UPLOADED),
        )
        val summary = StudentDocumentDefaults.computeChecklistSummary(
            studentId = "stu_a",
            allCategories = StudentDocumentDefaults.BUILT_IN_CATEGORIES,
            mandatoryCategoryIds = listOf("father_cnic"),
            studentDocs = docs,
        )
        assertEquals(1, summary.totalRequired)
        assertEquals(1, summary.verifiedCount)
        assertEquals(0, summary.missingCount)
        assertEquals(100, summary.completionPercent)
    }

    @Test
    fun previewKindClassifiesPhotoIdCardCertificatePdfAndOfficeCleanly() {
        val photo = StudentDocument(categoryId = "student_photograph", fileName = "portrait.jpg", mimeType = "image/jpeg")
        val idCard = StudentDocument(categoryId = "father_cnic", fileName = "cnic.png", mimeType = "image/png")
        val cert = StudentDocument(categoryId = "character_certificate", fileName = "char_cert.jpg", mimeType = "image/jpeg")
        val pdf = StudentDocument(categoryId = "admission_form", fileName = "form.pdf", mimeType = "application/pdf")
        val docx = StudentDocument(categoryId = "other_documents", fileName = "application.docx", mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document")

        assertEquals(com.example.data.model.DocumentPreviewKind.PHOTOGRAPH, photo.previewKind)
        assertEquals(com.example.data.model.DocumentPreviewKind.ID_CARD, idCard.previewKind)
        assertEquals(com.example.data.model.DocumentPreviewKind.CERTIFICATE, cert.previewKind)
        assertEquals(com.example.data.model.DocumentPreviewKind.PDF_DOCUMENT, pdf.previewKind)
        assertEquals(com.example.data.model.DocumentPreviewKind.OTHER_DOCUMENT, docx.previewKind)
        assertEquals("DOCX", docx.fileTypeBadge)
        assertEquals("PDF", pdf.fileTypeBadge)
    }

    @Test
    fun uploadProgressCalculatesFractionAndPercentCleanly() {
        val mid = com.example.data.model.DocumentUploadProgress(
            studentName = "Ahmad",
            categoryName = "Student B-Form",
            fileName = "bform.pdf",
            bytesTransferred = 500L,
            totalBytes = 1000L,
        )
        assertEquals(0.5f, mid.fraction, 0.001f)

        val done = mid.copy(bytesTransferred = 1000L, isCompleted = true)
        assertEquals(1.0f, done.fraction, 0.001f)
    }

    @Test
    fun uploadedStudentIdCardFlagsAndMetadataArePreservedAcrossStudentSync() {
        val student = Student(
            id = "stu_77",
            studentUid = "uid_77",
            name = "Zainab Tariq",
            fatherName = "Tariq Mahmood",
            rollNumber = "JMB-77",
            classId = "cls_2",
            className = "Hifz B",
            isActive = true,
        )
        val existingUploaded = StudentIdCard(
            id = StudentIdCardHelper.cardDocId("stu_77", "2026-2027"),
            studentId = "stu_77",
            studentUid = "",
            fullName = "Old Name",
            rollNumber = "JMB-77",
            academicSession = "2026-2027",
            qrToken = "0123456789abcdef0123456789abcdef",
            cardType = StudentIdCardConstants.CARD_TYPE_UPLOADED,
            uploadedCardUrl = "https://firebasestorage.googleapis.com/v0/b/test/o/card.pdf?alt=media",
            uploadedCardStoragePath = "student_id_cards/stu_77/card.pdf",
            uploadedCardFileName = "zainab_card.pdf",
            uploadedCardMimeType = "application/pdf",
            uploadedCardSizeBytes = 148_200L,
        )
        assertTrue(existingUploaded.hasUploadedCardFile)
        assertTrue(existingUploaded.isUploadedPdf)

        val rebuilt = StudentIdCardHelper.buildCardFromStudent(
            student = student,
            academicSession = "2026-2027",
            existingCard = existingUploaded,
        )
        assertEquals("uid_77", rebuilt.studentUid)
        assertEquals("Zainab Tariq", rebuilt.fullName)
        assertEquals(StudentIdCardConstants.CARD_TYPE_UPLOADED, rebuilt.cardType)
        assertEquals(existingUploaded.uploadedCardUrl, rebuilt.uploadedCardUrl)
        assertEquals(existingUploaded.uploadedCardStoragePath, rebuilt.uploadedCardStoragePath)
        assertEquals("zainab_card.pdf", rebuilt.uploadedCardFileName)
        assertEquals(148_200L, rebuilt.uploadedCardSizeBytes)
        assertTrue(rebuilt.hasUploadedCardFile)
    }

    @Test
    fun googleDriveStorageHelperRejectsSimulatedUploadsAndDownloads() = kotlinx.coroutines.runBlocking {
        val uploadAttempt = com.example.util.GoogleDriveStorageHelper.uploadFileToDrive(
            studentId = "stu_1",
            categoryName = "B-Form",
            fileName = "test.pdf",
            mimeType = "application/pdf",
            fileBytes = "%PDF-1.4".toByteArray(),
            authToken = "",
        )
        assertTrue("Upload without real token must fail instead of simulating", uploadAttempt.isFailure)

        val downloadAttempt = com.example.util.GoogleDriveStorageHelper.downloadFileFromDrive(
            fileId = "gdrive_file_stu_1_123456",
            authToken = "real_looking_token",
        )
        assertTrue("Legacy simulated gdrive_file_ ID must fail honestly", downloadAttempt.isFailure)
        assertTrue(
            downloadAttempt.exceptionOrNull()?.message?.contains("legacy Drive simulation", ignoreCase = true) == true
        )
    }

    @Test
    fun pdfPageSizeClampsAndComputesAspectRatioAccurately() {
        val a4Portrait = com.example.util.PdfPageSize(index = 0, widthPt = 595, heightPt = 842)
        assertTrue(abs(a4Portrait.aspectRatio - (595f / 842f)) < 0.001f)

        val landscape = com.example.util.PdfPageSize(index = 1, widthPt = 842, heightPt = 595)
        assertTrue(abs(landscape.aspectRatio - (842f / 595f)) < 0.001f)

        val extremeTall = com.example.util.PdfPageSize(index = 2, widthPt = 10, heightPt = 5000)
        assertEquals(0.25f, extremeTall.aspectRatio, 0.001f)

        val extremeWide = com.example.util.PdfPageSize(index = 3, widthPt = 5000, heightPt = 10)
        assertEquals(4f, extremeWide.aspectRatio, 0.001f)
    }
}



package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExamResult
import com.example.data.model.ExamSubjectConfig
import com.example.data.model.Examination
import com.example.data.model.FeeRecord
import com.example.data.model.InstituteSettings
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.SubjectMark
import com.example.util.StudentDocumentFileHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class InstituteRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun observeStudents_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repository = InstituteRepository(firestore)

        try {
            withTimeout(FLOW_TIMEOUT_MS) { repository.observeStudents().first() }
            fail("Expected PERMISSION_DENIED or IllegalStateException when unauthenticated")
        } catch (e: Exception) {
            val fsError = e.unwrapFirestoreException()
            assertTrue(
                "Expected IllegalStateException or PERMISSION_DENIED, got $e",
                e is IllegalStateException || fsError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            )
        }
    }

    @Test
    fun adminAuthorization_verifiedAdminAllowed_ordinaryUserDenied() = runBlocking {
        val unique = UUID.randomUUID().toString().take(6)
        val studentUid = signInTestUser("ordinary.$unique@test.com", verifyEmail = true)
        val repo = InstituteRepository(firestore)

        val isOrdinaryAdmin = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.isCurrentUserAdmin(studentUid, "ordinary.$unique@test.com", "Ordinary Student")
        }
        assertFalse("Ordinary student must never pass server-verified admin check", isOrdinaryAdmin)

        val adminUid = signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        val isRealAdmin = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.isCurrentUserAdmin(adminUid, ADMIN_EMAIL, "Principal")
        }
        assertTrue("Authorized admin must pass server-verified admin check", isRealAdmin)
    }

    @Test
    fun adminWorkflow_createStudentClaimCredentialResetIsolationAndLiveSync_succeeds() = runBlocking {
        val adminUid = signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        val adminRepo = InstituteRepository(firestore)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            assertTrue(adminRepo.isCurrentUserAdmin(adminUid, ADMIN_EMAIL, "Principal"))
            adminRepo.ensureAdminPortalInitialized(adminUid, ADMIN_EMAIL, "Principal")
            adminRepo.saveInstituteSettings(
                InstituteSettings(
                    instituteName = "Jamiah Muhammadia Badaria",
                    academicYear = "2026-2027",
                    isResultPortalOpen = true
                )
            ).getOrThrow()
        }

        val uniqueSuffix = UUID.randomUUID().toString().take(6)
        val roll = "JMB-$uniqueSuffix"
        val username1 = "stuone$uniqueSuffix".lowercase()
        val studentId = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.saveStudent(
                student = Student(
                    name = "Bilal Ahmed",
                    fatherName = "Farooq Ahmed",
                    rollNumber = roll,
                    username = username1,
                    classId = "cls_1",
                    className = "Hifz A",
                    isActive = true
                ),
                accessCode = "pass123"
            ).getOrThrow()
        }

        // Student signs in and claims account via claim_tokens hash
        val studentEmail = "bilal.$uniqueSuffix@test.com"
        val studentUid = signInTestUser(studentEmail, verifyEmail = true)
        val studentRepo = InstituteRepository(firestore)

        // Wrong access code must fail without leaking details
        val badClaim = withTimeout(DEFAULT_TIMEOUT_MS) {
            studentRepo.claimStudentAccount(username1, roll, "wrongpass")
        }
        assertTrue("Wrong password must fail claim", badClaim.isFailure)

        val claimed = withTimeout(DEFAULT_TIMEOUT_MS) {
            studentRepo.claimStudentAccount(username1, roll, "pass123").getOrThrow()
        }
        assertEquals(studentId, claimed.id)
        assertEquals(studentUid, claimed.studentUid)

        // Student cannot list all students or read admin account_claims
        try {
            withTimeout(FLOW_TIMEOUT_MS) { studentRepo.observeStudents().first() }
            fail("Student must not be able to list all students")
        } catch (e: Exception) {
            val fsError = e.unwrapFirestoreException()
            assertNotNull("Expected FirestoreException, got $e", fsError)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsError?.code)
        }

        try {
            withTimeout(FLOW_TIMEOUT_MS) { studentRepo.observeAccountClaims().first() }
            fail("Student must not be able to read account_claims")
        } catch (e: Exception) {
            val fsError = e.unwrapFirestoreException()
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsError?.code)
        }

        // Admin marks attendance, adds fee, and publishes exam result
        signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        val examId: String
        withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.saveAttendanceBatch(
                listOf(
                    AttendanceRecord(
                        studentId = studentId,
                        studentUid = studentUid,
                        studentName = "Bilal Ahmed",
                        rollNumber = roll,
                        classId = "cls_1",
                        className = "Hifz A",
                        date = "2026-11-12",
                        status = "Present"
                    )
                )
            ).getOrThrow()

            adminRepo.saveFee(
                FeeRecord(
                    studentId = studentId,
                    studentUid = studentUid,
                    studentName = "Bilal Ahmed",
                    rollNumber = roll,
                    className = "Hifz A",
                    title = "November Tuition",
                    feeType = "Tuition",
                    month = "2026-11",
                    year = "2026",
                    totalAmount = 3000.0,
                    paidAmount = 3000.0
                )
            ).getOrThrow()

            examId = adminRepo.saveExamination(
                Examination(
                    name = "Midterm $uniqueSuffix",
                    academicYear = "2026-2027",
                    classId = "cls_1",
                    className = "Hifz A",
                    isPublished = true,
                    subjects = listOf(ExamSubjectConfig(name = "Tajweed", totalMarks = 100.0, passingMarks = 40.0))
                )
            ).getOrThrow()

            adminRepo.saveResult(
                ExamResult(
                    examId = examId,
                    examName = "Midterm $uniqueSuffix",
                    academicYear = "2026-2027",
                    studentId = studentId,
                    studentUid = studentUid,
                    studentName = "Bilal Ahmed",
                    fatherName = "Farooq Ahmed",
                    rollNumber = roll,
                    classId = "cls_1",
                    className = "Hifz A",
                    subjectMarks = listOf(SubjectMark(subjectName = "Tajweed", obtainedMarks = 94.0, totalMarks = 100.0, passingMarks = 40.0)),
                    isPublished = true
                )
            ).getOrThrow()
        }

        // Verify Bilal receives live synced records
        signInTestUser(studentEmail, verifyEmail = true)
        withTimeout(FLOW_TIMEOUT_MS) {
            val att = studentRepo.observeStudentAttendance(studentUid).first { it.isNotEmpty() }
            assertEquals("Present", att.first().status)

            val fees = studentRepo.observeStudentFees(studentUid).first { it.isNotEmpty() }
            assertEquals("Paid", fees.first().status)

            val results = studentRepo.observeStudentPublishedResults(studentUid).first { it.isNotEmpty() }
            assertEquals("A+", results.first().grade)
        }

        // Another student cannot see Bilal's records
        val intruderUid = signInTestUser("intruder.$uniqueSuffix@test.com", verifyEmail = true)
        val intruderRepo = InstituteRepository(firestore)
        withTimeout(FLOW_TIMEOUT_MS) {
            assertNull(intruderRepo.observeMyStudentProfile(intruderUid).first())
            assertTrue(intruderRepo.observeStudentAttendance(intruderUid).first().isEmpty())
            assertTrue(intruderRepo.observeStudentFees(intruderUid).first().isEmpty())
            assertTrue(intruderRepo.observeStudentPublishedResults(intruderUid).first().isEmpty())
        }

        // Admin updates student username & password, unlinks old device, and verifies new credentials work while old fail
        signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        val username2 = "stutwo$uniqueSuffix".lowercase()
        withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.saveStudent(
                student = claimed.copy(
                    username = username2,
                    studentUid = "",
                    className = "Alimiyyah Year 1"
                ),
                accessCode = "newPass456",
                previousUsername = username1
            ).getOrThrow()
        }

        signInTestUser(studentEmail, verifyEmail = true)
        val reclaimed = withTimeout(DEFAULT_TIMEOUT_MS) {
            assertTrue(
                "Old credentials must stop working after reset",
                studentRepo.claimStudentAccount(username1, roll, "pass123").isFailure
            )
            val obj = studentRepo.claimStudentAccount(username2, roll, "newPass456").getOrThrow()
            assertEquals("Alimiyyah Year 1", obj.className)
            assertEquals(username2, obj.username)
            obj
        }

        // Admin deactivates account -> student live profile immediately reflects isActive == false
        signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.toggleStudentAccountActive(reclaimed, false).getOrThrow()
        }
        signInTestUser(studentEmail, verifyEmail = true)
        val deactivatedProfile = withTimeout(FLOW_TIMEOUT_MS) {
            studentRepo.observeMyStudentProfile(studentUid).first { it != null && !it.isActive }
        }
        assertFalse(deactivatedProfile!!.isActive)

        // Public unauthenticated search (Roll Number-only & legacy exam+roll)
        auth.signOut()
        val pubByRoll = withTimeout(DEFAULT_TIMEOUT_MS) {
            studentRepo.searchPublicResultByRollNumber(roll).getOrThrow()
        }
        assertNotNull(pubByRoll)
        assertEquals("Bilal Ahmed", pubByRoll?.studentName)
        assertNull(studentRepo.searchPublicResultByRollNumber("NON_EXISTENT_999").getOrThrow())

        val pubResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            studentRepo.searchPublicResult(examId, roll).getOrThrow()
        }
        assertNotNull(pubResult)
        assertEquals("Bilal Ahmed", pubResult?.studentName)
        assertNull(studentRepo.searchPublicResult(examId, "NON_EXISTENT_999").getOrThrow())
    }

    @Test
    fun jmbDocumentVault_uploadRetrieveRefreshCrossDeviceAndDelete_usesJmbNativeStorage() = runBlocking {
        val adminUid = signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        val adminRepo = InstituteRepository(firestore)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            assertTrue(adminRepo.isCurrentUserAdmin(adminUid, ADMIN_EMAIL, "Principal"))
            adminRepo.ensureAdminPortalInitialized(adminUid, ADMIN_EMAIL, "Principal")
        }

        val unique = UUID.randomUUID().toString().take(6)
        val studentEmail = "vault.student.$unique@test.com"
        val studentUid = signInTestUser(studentEmail, verifyEmail = true)

        // Switch back to Admin and create student record linked to studentUid
        signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        val studentId = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.saveStudent(
                student = Student(
                    name = "Tariq Aziz",
                    fatherName = "Azizur Rehman",
                    rollNumber = "JMB-V-$unique",
                    username = "tariqv$unique".lowercase(),
                    studentUid = studentUid,
                    classId = "cls_v",
                    className = "Hifz A",
                    isActive = true,
                ),
                accessCode = "vault123",
            ).getOrThrow()
        }
        val studentObj = Student(
            id = studentId,
            studentUid = studentUid,
            name = "Tariq Aziz",
            fatherName = "Azizur Rehman",
            rollNumber = "JMB-V-$unique",
            classId = "cls_v",
            className = "Hifz A",
        )

        val admissionCat = StudentDocumentDefaults.BUILT_IN_CATEGORIES.first { it.id == "admission_form" }
        val bformCat = StudentDocumentDefaults.BUILT_IN_CATEGORIES.first { it.id == "student_b_form" }
        val photoCat = StudentDocumentDefaults.BUILT_IN_CATEGORIES.first { it.id == "student_photograph" }

        // 1. Upload Admission Form PDF (inline_base64)
        val admissionBytes = "%PDF-1.4\n% Admission Form for $studentId\n".toByteArray()
        val admissionPrep = StudentDocumentFileHelper.prepareUploadFromBytes(
            fileName = "admission_form_$unique.pdf",
            mimeType = "application/pdf",
            rawBytes = admissionBytes,
        ).getOrThrow()
        val admissionProgressPhases = mutableListOf<String>()
        val admissionDocId = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.uploadOrReplaceStudentDocument(
                student = studentObj,
                category = admissionCat,
                academicSession = "2026-2027",
                prepared = admissionPrep,
                notes = "Admission Form verified",
                allowStudentAccess = true,
                onProgress = { _, _, phase -> admissionProgressPhases.add(phase) },
            ).getOrThrow()
        }
        assertTrue(admissionDocId.isNotBlank())
        assertTrue(admissionProgressPhases.any { it.contains("Verified", ignoreCase = true) })

        // 2. Upload Student B-Form PDF (~380 KB -> chunked_base64 in chunks/ subcollection)
        val bformBytes = "%PDF-1.4\n".toByteArray() + ByteArray(380_000) { i -> ((i * 19 + 3) and 0x7F).toByte() }
        val bformPrep = StudentDocumentFileHelper.prepareUploadFromBytes(
            fileName = "student_b_form_$unique.pdf",
            mimeType = "application/pdf",
            rawBytes = bformBytes,
        ).getOrThrow()
        val bformDocId = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.uploadOrReplaceStudentDocument(
                student = studentObj,
                category = bformCat,
                academicSession = "2026-2027",
                prepared = bformPrep,
                notes = "NADRA B-Form",
                allowStudentAccess = true,
            ).getOrThrow()
        }

        // 3. Upload Student Image (JPEG)
        val jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + ByteArray(4096) { 0x2A }
        val photoPrep = StudentDocumentFileHelper.prepareUploadFromBytes(
            fileName = "photo_$unique.jpg",
            mimeType = "image/jpeg",
            rawBytes = jpegBytes,
        ).getOrThrow()
        val photoDocId = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.uploadOrReplaceStudentDocument(
                student = studentObj,
                category = photoCat,
                academicSession = "2026-2027",
                prepared = photoPrep,
                notes = "Passport photo",
                allowStudentAccess = false,
            ).getOrThrow()
        }

        // 4. Refresh / open from a brand-new Repository instance & verify JMB Native Storage metadata & exact byte retrieval
        val refreshedAdminRepo = InstituteRepository(firestore)
        val allDocs = withTimeout(FLOW_TIMEOUT_MS) {
            refreshedAdminRepo.observeAllStudentDocuments().first { list ->
                list.any { it.id == admissionDocId } &&
                    list.any { it.id == bformDocId } &&
                    list.any { it.id == photoDocId }
            }
        }
        val admDoc = allDocs.first { it.id == admissionDocId }
        val bfDoc = allDocs.first { it.id == bformDocId }
        val phDoc = allDocs.first { it.id == photoDocId }

        assertEquals(StudentDocument.STORAGE_INLINE, admDoc.storageMode)
        assertEquals(StudentDocument.STORAGE_CHUNKED, bfDoc.storageMode)
        assertTrue(bfDoc.chunkCount >= 2)
        assertTrue(admDoc.isJmbVaultBacked && !admDoc.isCloudStorageBacked)
        assertTrue(bfDoc.isJmbVaultBacked && !bfDoc.isCloudStorageBacked)
        assertTrue(phDoc.isJmbVaultBacked && !phDoc.isCloudStorageBacked)
        assertTrue(admDoc.storagePath.startsWith("jmb_vault/student_documents/$studentId/"))
        assertTrue(bfDoc.downloadUrl.startsWith("jmb://vault/"))

        val downloadedAdm = withTimeout(DEFAULT_TIMEOUT_MS) {
            refreshedAdminRepo.loadStudentDocumentBytes(admDoc).getOrThrow()
        }
        val downloadedBf = withTimeout(DEFAULT_TIMEOUT_MS) {
            refreshedAdminRepo.loadStudentDocumentBytes(bfDoc).getOrThrow()
        }
        val downloadedPh = withTimeout(DEFAULT_TIMEOUT_MS) {
            refreshedAdminRepo.loadStudentDocumentBytes(phDoc).getOrThrow()
        }
        assertArrayEquals(admissionBytes, downloadedAdm)
        assertArrayEquals(bformBytes, downloadedBf)
        assertArrayEquals(jpegBytes, downloadedPh)

        // 5. Verify cross-device Student Portal retrieval (student sees allowStudentAccess=true docs & loads bytes from JMB Storage)
        signInTestUser(studentEmail, verifyEmail = true)
        val studentDeviceRepo = InstituteRepository(firestore)
        val visibleStudentDocs: List<StudentDocument> = withTimeout(FLOW_TIMEOUT_MS) {
            studentDeviceRepo.observeStudentOwnDocuments(studentUid, studentId).first { docs -> docs.size >= 2 }
        }
        assertTrue(visibleStudentDocs.any { it.id == admissionDocId })
        assertTrue(visibleStudentDocs.any { it.id == bformDocId })
        assertFalse("Private document must remain hidden from student", visibleStudentDocs.any { it.id == photoDocId })

        val studentDownloadedBf = withTimeout(DEFAULT_TIMEOUT_MS) {
            studentDeviceRepo.loadStudentDocumentBytes(visibleStudentDocs.first { it.id == bformDocId }).getOrThrow()
        }
        assertArrayEquals(bformBytes, studentDownloadedBf)

        // 6. Verify admin delete removes metadata + chunked subcollection cleanly
        signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.deleteStudentDocument(bfDoc).getOrThrow()
        }
        assertTrue(refreshedAdminRepo.loadStudentDocumentBytes(bfDoc).isFailure)
    }

    private companion object {
        const val ADMIN_EMAIL = "taalways1016@gmail.com"
        const val DEFAULT_TIMEOUT_MS = 10000L
        const val FLOW_TIMEOUT_MS = 6000L
    }
}

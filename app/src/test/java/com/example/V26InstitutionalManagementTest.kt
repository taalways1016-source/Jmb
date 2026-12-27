package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExamResult
import com.example.data.model.FeaturePermission
import com.example.data.model.FeeRecord
import com.example.data.model.HifzLessonRecord
import com.example.data.model.InstituteClass
import com.example.data.model.InstitutionalAnalyticsEngine
import com.example.data.model.InstitutionalTask
import com.example.data.model.ManagementPortal
import com.example.data.model.PortalAction
import com.example.data.model.PortalFeatureKey
import com.example.data.model.PredefinedPortalTemplates
import com.example.data.model.ReportDataHelpers
import com.example.data.model.ResultValidationEngine
import com.example.data.model.RoleAccessEvaluator
import com.example.data.model.Student
import com.example.data.model.SubjectMark
import com.example.data.model.TaskStatus
import com.example.data.model.Teacher
import com.example.ui.screens.admin.DynamicManagementPortalScreen
import com.example.ui.screens.admin.MuhtamimPortalScreen
import com.example.ui.screens.admin.TeacherIdentityCard
import com.example.ui.theme.JamiahTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class V26InstitutionalManagementTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun version27_metadataMatchesRequiredRelease() {
        assertEquals(27, BuildConfig.VERSION_CODE)
        assertEquals("27", BuildConfig.VERSION_NAME)
    }

    @Test
    fun fileProvider_pathsCoverAllRequiredCacheDirectories() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val xml = context.resources.getXml(R.xml.file_paths)
        val declaredPaths = mutableSetOf<String>()
        var event = xml.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (event == org.xmlpull.v1.XmlPullParser.START_TAG) {
                xml.getAttributeValue(null, "path")?.let { declaredPaths.add(it) }
            }
            event = xml.next()
        }
        assertTrue(
            "Missing required FileProvider paths. Found: $declaredPaths",
            declaredPaths.containsAll(
                listOf("pdfs/", "camera/", "scanner/", "documents/", "datesheets/", "monthlyreports/", "backups/", "jmb_received_media/")
            )
        )
    }

    @Test
    fun predefinedPortalTemplates_containsAllTenRequiredDepartments() {
        assertEquals(10, PredefinedPortalTemplates.all.size)
        val keys = PredefinedPortalTemplates.all.map { it.key }.toSet()
        assertTrue(keys.containsAll(listOf(
            "FINANCE", "EXAMINATION", "ADMISSION", "HIFZ", "ATTENDANCE",
            "DISCIPLINE", "LIBRARY", "STUDENT_AFFAIRS", "ACADEMIC_AFFAIRS", "HR"
        )))
    }

    @Test
    fun dynamicPortal_financeFeeCollectionEnableDisableImmediateEnforcement() {
        val enabledPortal = ManagementPortal(
            id = "fin_1",
            name = "Finance Department",
            isActive = true,
            isArchived = false,
            headEmails = listOf("finance@jmb.edu"),
            featurePermissions = listOf(
                FeaturePermission(PortalFeatureKey.FEE_COLLECTION.storageValue, true, listOf(PortalAction.VIEW.storageValue, PortalAction.CREATE.storageValue)),
                FeaturePermission(PortalFeatureKey.EXPENSE_MANAGEMENT.storageValue, false, listOf(PortalAction.VIEW.storageValue)),
            )
        )
        assertTrue(RoleAccessEvaluator.hasPortalFeatureAccess(listOf(enabledPortal), "u1", "finance@jmb.edu", PortalFeatureKey.FEE_COLLECTION, PortalAction.VIEW))
        assertTrue(RoleAccessEvaluator.hasPortalFeatureAccess(listOf(enabledPortal), "u1", "finance@jmb.edu", PortalFeatureKey.FEE_COLLECTION, PortalAction.CREATE))
        assertFalse(RoleAccessEvaluator.hasPortalFeatureAccess(listOf(enabledPortal), "u1", "finance@jmb.edu", PortalFeatureKey.FEE_COLLECTION, PortalAction.DELETE))
        assertFalse(RoleAccessEvaluator.hasPortalFeatureAccess(listOf(enabledPortal), "u1", "finance@jmb.edu", PortalFeatureKey.EXPENSE_MANAGEMENT, PortalAction.VIEW))

        // Admin disables FEE_COLLECTION -> immediate denial
        val disabledPortal = enabledPortal.copy(
            featurePermissions = enabledPortal.featurePermissions.map {
                if (it.featureKey == PortalFeatureKey.FEE_COLLECTION.storageValue) it.copy(enabled = false) else it
            }
        )
        assertFalse(RoleAccessEvaluator.hasPortalFeatureAccess(listOf(disabledPortal), "u1", "finance@jmb.edu", PortalFeatureKey.FEE_COLLECTION, PortalAction.VIEW))
        assertFalse(RoleAccessEvaluator.hasPortalFeatureAccess(listOf(disabledPortal), "u1", "finance@jmb.edu", PortalFeatureKey.FEE_COLLECTION, PortalAction.CREATE))
    }

    @Test
    fun multiPortal_userReceivesIndependentPermissionsPerPortal() {
        val finPortal = ManagementPortal(
            id = "p_fin", name = "Finance", isActive = true,
            memberEmails = listOf("staff@jmb.edu"),
            featurePermissions = listOf(FeaturePermission(PortalFeatureKey.FEE_RECEIPTS.storageValue, true, listOf("VIEW")))
        )
        val libPortal = ManagementPortal(
            id = "p_lib", name = "Library", isActive = true,
            memberEmails = listOf("staff@jmb.edu"),
            featurePermissions = listOf(FeaturePermission(PortalFeatureKey.LIBRARY.storageValue, true, listOf("VIEW", "CREATE")))
        )
        val archivedPortal = ManagementPortal(
            id = "p_old", name = "Old Portal", isActive = false, isArchived = true,
            memberEmails = listOf("staff@jmb.edu"),
            featurePermissions = listOf(FeaturePermission(PortalFeatureKey.TEACHER_SALARIES.storageValue, true, listOf("VIEW")))
        )
        val all = listOf(finPortal, libPortal, archivedPortal)
        assertEquals(2, RoleAccessEvaluator.assignedActivePortals(all, "u2", "staff@jmb.edu").size)
        assertTrue(RoleAccessEvaluator.hasPortalFeatureAccess(all, "u2", "staff@jmb.edu", PortalFeatureKey.FEE_RECEIPTS, PortalAction.VIEW))
        assertFalse(RoleAccessEvaluator.hasPortalFeatureAccess(all, "u2", "staff@jmb.edu", PortalFeatureKey.FEE_RECEIPTS, PortalAction.DELETE))
        assertTrue(RoleAccessEvaluator.hasPortalFeatureAccess(all, "u2", "staff@jmb.edu", PortalFeatureKey.LIBRARY, PortalAction.CREATE))
        assertFalse(RoleAccessEvaluator.hasPortalFeatureAccess(all, "u2", "staff@jmb.edu", PortalFeatureKey.TEACHER_SALARIES, PortalAction.VIEW))
    }

    @Test
    fun teacherClassIsolation_deniesUnassignedClasses() {
        val teacher = Teacher(
            id = "t1", name = "Ustadh Ali", email = "ali@jmb.edu",
            assignedClasses = listOf("cls_8", "Grade 8")
        )
        assertTrue(RoleAccessEvaluator.isTeacherAssignedToClass(teacher, "cls_8", "Grade 8"))
        assertFalse(RoleAccessEvaluator.isTeacherAssignedToClass(teacher, "cls_9", "Grade 9"))
    }

    @Test
    fun awardsValidation_excludesClassesWithoutFinalizedResults() {
        val c1 = InstituteClass(id = "c1", name = "Class 1")
        val c2 = InstituteClass(id = "c2", name = "Class 2")
        val c3 = InstituteClass(id = "c3", name = "Class 3")
        val students = listOf(
            Student(id = "s1", name = "Ahmed", classId = "c1", className = "Class 1", rollNumber = "1"),
            Student(id = "s2", name = "Bilal", classId = "c2", className = "Class 2", rollNumber = "1"),
            Student(id = "s3", name = "Usman", classId = "c3", className = "Class 3", rollNumber = "1"),
        )
        val results = listOf(
            ExamResult(
                id = "r1", studentId = "s1", classId = "c1", className = "Class 1",
                totalMarks = 100.0, obtainedMarks = 88.0, percentage = 88.0,
                resultState = "Finalized", passFailStatus = "Pass", isPublished = true,
                subjectMarks = listOf(SubjectMark(subjectName = "Quran", obtainedMarks = 88.0, totalMarks = 100.0, isEntered = true))
            ),
            // Incomplete result for Class 2 — must NOT qualify!
            ExamResult(
                id = "r2", studentId = "s2", classId = "c2", className = "Class 2",
                totalMarks = 100.0, obtainedMarks = 0.0, percentage = 0.0,
                resultState = "Incomplete", passFailStatus = "Incomplete", missingSubjectsCount = 1, isPublished = false
            )
            // Class 3 has NO results at all
        )

        val eligible = ResultValidationEngine.filterEligibleClassesForAwards(listOf(c1, c2, c3), students, results)
        assertEquals(listOf("c1"), eligible.map { it.id })

        val rankings = ReportDataHelpers.computeRewardRankings(students, listOf(c1, c2, c3), results, emptyList(), emptyList(), emptyList())
        val s1Rank = rankings.first { it.studentId == "s1" }
        val s2Rank = rankings.first { it.studentId == "s2" }
        assertNotNull(s1Rank.examPercent)
        assertNull(s2Rank.examPercent) // Missing/incomplete marks NEVER treated as zero!
    }

    @Test
    fun analyticsEngine_returnsNullWhenNoRecordsExist_andComputesOverdueTasks() {
        val snap = InstitutionalAnalyticsEngine.computeSnapshot(
            dateIso = "2026-12-26",
            monthPrefixIso = "2026-12",
            students = listOf(Student(id = "s1", name = "A", isActive = true)),
            teachers = listOf(Teacher(id = "t1", name = "T", isActive = true)),
            classes = listOf(InstituteClass(id = "c1", name = "C1")),
            attendance = emptyList(),
            homework = emptyList(),
            results = emptyList(),
            fees = listOf(FeeRecord(id = "f1", totalAmount = 5000.0, paidAmount = 2000.0)),
            approvals = emptyList(),
            tasks = listOf(
                InstitutionalTask(id = "tsk1", title = "Overdue Task", status = "PENDING", deadlineIso = "2026-12-20"),
                InstitutionalTask(id = "tsk2", title = "Done Task", status = "COMPLETED", deadlineIso = "2026-12-20"),
            ),
            portals = emptyList(),
            departments = emptyList(),
            auditLogs = emptyList(),
        )
        assertNull(snap.dailyAttendanceRate)
        assertNull(snap.homeworkCompletionRate)
        assertNull(snap.examAveragePercent)
        assertEquals(2000.0, snap.feeCollected, 0.01)
        assertEquals(3000.0, snap.feeOutstanding, 0.01)
        assertEquals(1, snap.overdueTasks)
        assertEquals(TaskStatus.OVERDUE, InstitutionalTask(deadlineIso = "2026-12-20", status = "PENDING").effectiveStatus("2026-12-26"))
    }

    @Test
    fun teacherProfile_withoutPhoto_rendersNoImagePlaceholder() {
        val teacherWithoutPhoto = Teacher(
            id = "t_no_photo",
            name = "Qari Abdullah",
            subjectSpecialty = "Tajweed",
            departmentName = "Hifz Department",
            photoBase64 = "",
            photoUrl = ""
        )
        composeTestRule.setContent {
            JamiahTheme {
                TeacherIdentityCard(teacher = teacherWithoutPhoto)
            }
        }
        composeTestRule.onNodeWithText("Qari Abdullah").assertIsDisplayed()
        composeTestRule.onNodeWithTag("teacher_profile_photo").assertDoesNotExist()
    }

    @Test
    fun muhtamimPortal_containsNoSupervisoryAdminLabels() {
        composeTestRule.setContent {
            JamiahTheme {
                MuhtamimPortalScreen(
                    displayName = "Maulana Tariq",
                    students = emptyList(),
                    teachers = emptyList(),
                    classes = emptyList(),
                    departments = emptyList(),
                    portals = emptyList(),
                    attendance = emptyList(),
                    homework = emptyList(),
                    results = emptyList(),
                    fees = emptyList(),
                    approvals = emptyList(),
                    tasks = emptyList(),
                    announcements = emptyList(),
                    auditLogs = emptyList(),
                    onDecideApproval = { _, _, _ -> },
                    onSignOut = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("muhtamim_portal_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Admin Only", substring = true, ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Admin supervision", substring = true, ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Suspend Access", substring = true, ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Reset Password by Admin", substring = true, ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun dynamicPortal_rendersHifzAwardsHrTasks_andEnforcesActionPermissions() {
        val portal = ManagementPortal(
            id = "dept_multi",
            name = "Academic & Hifz Wing",
            departmentName = "Academic Affairs",
            isActive = true,
            isArchived = false,
            featurePermissions = listOf(
                FeaturePermission(PortalFeatureKey.HIFZ.storageValue, true, listOf("VIEW", "CREATE")),
                FeaturePermission(PortalFeatureKey.AWARDS.storageValue, true, listOf("VIEW")),
                FeaturePermission(PortalFeatureKey.HR.storageValue, true, listOf("VIEW")),
                FeaturePermission(PortalFeatureKey.TASKS.storageValue, true, listOf("VIEW")) // Notice CREATE is NOT granted!
            )
        )
        val c1 = InstituteClass(id = "c1", name = "Hifz A")
        val c2 = InstituteClass(id = "c2", name = "Dars Nizami B")
        val students = listOf(
            Student(id = "s1", name = "Hafiz Zaid", classId = "c1", className = "Hifz A", rollNumber = "10"),
            Student(id = "s2", name = "Hamza", classId = "c2", className = "Dars Nizami B", rollNumber = "11")
        )
        val teachers = listOf(
            Teacher(id = "t_no", name = "Ustadh Bilal", departmentName = "Hifz", subjectSpecialty = "Hifz", photoBase64 = "", photoUrl = ""),
            Teacher(id = "t_url", name = "Maulana Umar", departmentName = "Hadith", subjectSpecialty = "Hadith", photoUrl = "https://example.com/umar.jpg")
        )
        val results = listOf(
            ExamResult(
                id = "r1", studentId = "s1", studentName = "Hafiz Zaid", classId = "c1", className = "Hifz A",
                examName = "Annual Exam", totalMarks = 100.0, obtainedMarks = 92.0, percentage = 92.0,
                grade = "A+", resultState = "Finalized", passFailStatus = "Pass", isPublished = true,
                subjectMarks = listOf(SubjectMark(subjectName = "Hifz", obtainedMarks = 92.0, totalMarks = 100.0, isEntered = true))
            ),
            ExamResult(
                id = "r2", studentId = "s2", studentName = "Hamza", classId = "c2", className = "Dars Nizami B",
                examName = "Annual Exam", totalMarks = 100.0, obtainedMarks = 0.0, percentage = 0.0,
                resultState = "Incomplete", passFailStatus = "Incomplete", missingSubjectsCount = 1, isPublished = false
            )
        )

        composeTestRule.setContent {
            JamiahTheme {
                DynamicManagementPortalScreen(
                    assignedPortals = listOf(portal),
                    students = students,
                    fees = emptyList(),
                    attendance = emptyList(),
                    teachers = teachers,
                    classes = listOf(c1, c2),
                    hifzLessons = listOf(HifzLessonRecord(id = "h1", studentName = "Hafiz Zaid", dateIso = "2026-12-26", sabak = "Para 5", quality = "Mumtaz")),
                    results = results,
                    tasks = listOf(InstitutionalTask(id = "t1", title = "Prepare Exam Slips", status = "PENDING")),
                    onBack = {},
                    onSaveHifzLesson = {},
                    onSaveTask = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("dynamic_portal_screen").assertIsDisplayed()
        // HIFZ starts selected and has CREATE permission
        composeTestRule.onNodeWithTag("dyn_add_hifz_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dyn_feature_list").performScrollToNode(hasText("Hafiz Zaid • 2026-12-26"))
        composeTestRule.onNodeWithText("Hafiz Zaid • 2026-12-26").assertIsDisplayed()

        // Switch to AWARDS and ensure finalized class counts 1/2
        composeTestRule.onNodeWithTag("dyn_feat_AWARDS").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("dyn_feature_list").performScrollToNode(hasText("1/2", substring = true))
        composeTestRule.onNodeWithText("1/2", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dyn_feature_list").performScrollToNode(hasText("Hafiz Zaid (Hifz A)"))
        composeTestRule.onNodeWithText("Hafiz Zaid (Hifz A)").assertIsDisplayed()

        // Switch to HR and verify strict photo rule (only Maulana Umar has photo contentDescription)
        composeTestRule.onNodeWithTag("dyn_feat_HR").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("dyn_feature_list").performScrollToNode(hasText("Ustadh Bilal"))
        composeTestRule.onNodeWithText("Ustadh Bilal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dyn_feature_list").performScrollToNode(hasText("Maulana Umar"))
        composeTestRule.onNodeWithText("Maulana Umar").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Teacher photo of Ustadh Bilal").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dyn_feature_list").performScrollToNode(hasContentDescription("Teacher photo of Maulana Umar"))
        composeTestRule.onNodeWithContentDescription("Teacher photo of Maulana Umar").assertIsDisplayed()

        // Switch to TASKS where CREATE is not granted -> button hidden, task visible
        composeTestRule.onNodeWithTag("dyn_feat_TASKS").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("dyn_add_task_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dyn_feature_list").performScrollToNode(hasText("Prepare Exam Slips"))
        composeTestRule.onNodeWithText("Prepare Exam Slips").assertIsDisplayed()
    }

    @Test
    fun dynamicPortal_revokedOrArchived_displaysAccessUnavailable() {
        val archivedPortal = ManagementPortal(
            id = "arch_1",
            name = "Archived Finance",
            isActive = false,
            isArchived = true
        )
        composeTestRule.setContent {
            JamiahTheme {
                DynamicManagementPortalScreen(
                    assignedPortals = listOf(archivedPortal),
                    students = emptyList(),
                    fees = emptyList(),
                    attendance = emptyList(),
                    onBack = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Portal Access Unavailable").assertIsDisplayed()
    }

    @Test
    fun approvalsScreen_hidesSubmitFabWhenCallbackNull() {
        composeTestRule.setContent {
            JamiahTheme {
                com.example.ui.screens.admin.AdminApprovalsScreen(
                    approvals = emptyList(),
                    departments = emptyList(),
                    isBusy = false,
                    onSubmitApproval = null,
                    onDecideApproval = { _, _, _ -> },
                    onBack = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("apr_add_fab").assertDoesNotExist()
    }
}


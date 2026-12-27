package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import java.util.Locale
import java.util.UUID

// =========================================================================
// 1. DYNAMIC MANAGEMENT PORTAL BUILDER & FEATURE-LEVEL PERMISSIONS
// =========================================================================

enum class PortalAction(val storageValue: String, val label: String, val urduLabel: String) {
    VIEW("VIEW", "View", "دیکھیں"),
    CREATE("CREATE", "Create", "نیا بنائیں"),
    EDIT("EDIT", "Edit", "ترمیم"),
    DELETE("DELETE", "Delete", "حذف"),
    APPROVE("APPROVE", "Approve", "منظوری"),
    EXPORT("EXPORT", "Export", "برآمد"),
    MANAGE("MANAGE", "Manage", "انتظام");

    companion object {
        fun fromStorage(raw: String?): PortalAction? =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class PortalFeatureKey(
    val storageValue: String,
    val label: String,
    val urduLabel: String,
    val group: String,
) {
    // Finance
    FEE_COLLECTION("FEE_COLLECTION", "Fee Collection", "فیس وصولی", "Finance"),
    FEE_RECEIPTS("FEE_RECEIPTS", "Fee Receipts", "فیس رسیدیں", "Finance"),
    FEE_DEFAULTERS("FEE_DEFAULTERS", "Fee Defaulters", "فیس نادہندگان", "Finance"),
    EXPENSE_MANAGEMENT("EXPENSE_MANAGEMENT", "Expense Management", "اخراجات کا انتظام", "Finance"),
    TEACHER_SALARIES("TEACHER_SALARIES", "Teacher Salaries", "اساتذہ کی تنخواہیں", "Finance"),
    FINANCIAL_REPORTS("FINANCIAL_REPORTS", "Financial Reports", "مالیاتی رپورٹس", "Finance"),

    // Core Academic & Student Affairs
    STUDENTS("STUDENTS", "Student Records", "طلباء ریکارڈ", "Academic"),
    ADMISSIONS("ADMISSIONS", "Admissions", "داخلہ", "Academic"),
    ATTENDANCE("ATTENDANCE", "Attendance", "حاضری", "Academic"),
    HOMEWORK("HOMEWORK", "Homework", "ہوم ورک", "Academic"),
    HIFZ("HIFZ", "Hifz Progress", "حفظ سبق", "Academic"),
    EXAMS("EXAMS", "Examinations", "امتحانات", "Examination"),
    RESULTS("RESULTS", "Results & Marks", "نتائج و نمبر", "Examination"),
    AWARDS("AWARDS", "Awards & Rankings", "انعامات و پوزیشن", "Examination"),
    DISCIPLINE("DISCIPLINE", "Discipline & Conduct", "نظم و ضبط", "Student Affairs"),
    LIBRARY("LIBRARY", "Library", "کتب خانہ", "Library"),
    HR("HR", "Human Resources", "انسانی وسائل", "HR"),
    APPROVALS("APPROVALS", "Approvals", "منظوریاں", "Governance"),
    TASKS("TASKS", "Tasks & Duties", "ذمہ داریاں و ٹاسک", "Governance"),
    ANALYTICS("ANALYTICS", "Institutional Analytics", "ادارہ جاتی تجزیات", "Governance"),
    DOCUMENTS("DOCUMENTS", "Document Vault", "دستاویزات والٹ", "Governance");

    companion object {
        fun fromStorage(raw: String?): PortalFeatureKey? =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) }
    }
}

@Keep
@IgnoreExtraProperties
data class FeaturePermission(
    val featureKey: String = "",
    val enabled: Boolean = false,
    val actions: List<String> = emptyList(), // VIEW, CREATE, EDIT, DELETE, APPROVE, EXPORT, MANAGE
) {
    fun allows(action: PortalAction): Boolean =
        enabled && actions.any { it.equals(action.storageValue, ignoreCase = true) || it.equals(PortalAction.MANAGE.storageValue, ignoreCase = true) }
}

@Keep
@IgnoreExtraProperties
data class ManagementPortal(
    @DocumentId val id: String = "",
    val name: String = "",
    val nameUrdu: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val templateKey: String = "CUSTOM",
    val description: String = "",
    val headEmails: List<String> = emptyList(),
    val headUids: List<String> = emptyList(),
    val memberEmails: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val featurePermissions: List<FeaturePermission> = emptyList(),
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    @field:PropertyName("isArchived") @get:PropertyName("isArchived")
    val isArchived: Boolean = false,
    val createdBy: String = "",
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun isAssignedTo(uid: String, email: String?): Boolean {
        val normEmail = email?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return (uid.isNotBlank() && (uid in headUids || uid in memberUids)) ||
            (normEmail.isNotBlank() && (headEmails.any { it.equals(normEmail, true) } || memberEmails.any { it.equals(normEmail, true) }))
    }

    fun isHead(uid: String, email: String?): Boolean {
        val normEmail = email?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return (uid.isNotBlank() && uid in headUids) ||
            (normEmail.isNotBlank() && headEmails.any { it.equals(normEmail, true) })
    }

    fun permissionFor(feature: PortalFeatureKey): FeaturePermission? =
        featurePermissions.firstOrNull { it.featureKey.equals(feature.storageValue, ignoreCase = true) }

    fun canAccess(feature: PortalFeatureKey, action: PortalAction = PortalAction.VIEW): Boolean {
        if (!isActive || isArchived) return false
        return permissionFor(feature)?.allows(action) == true
    }

    fun enabledFeatures(): List<PortalFeatureKey> {
        if (!isActive || isArchived) return emptyList()
        return featurePermissions.filter { it.enabled && it.actions.isNotEmpty() }
            .mapNotNull { PortalFeatureKey.fromStorage(it.featureKey) }
    }
}

data class PortalTemplate(
    val key: String,
    val name: String,
    val nameUrdu: String,
    val departmentName: String,
    val description: String,
    val defaultFeatures: List<FeaturePermission>,
)

object PredefinedPortalTemplates {
    private fun fp(key: PortalFeatureKey, enabled: Boolean, vararg actions: PortalAction) =
        FeaturePermission(
            featureKey = key.storageValue,
            enabled = enabled,
            actions = actions.map { it.storageValue }
        )

    val all: List<PortalTemplate> = listOf(
        PortalTemplate(
            key = "FINANCE",
            name = "Finance Department",
            nameUrdu = "شعبہ مالیات",
            departmentName = "Finance Department",
            description = "Fee collection, receipts, defaulters, expenses, teacher salaries, and financial reporting.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.FEE_COLLECTION, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
                fp(PortalFeatureKey.FEE_RECEIPTS, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EXPORT),
                fp(PortalFeatureKey.FEE_DEFAULTERS, true, PortalAction.VIEW, PortalAction.EXPORT),
                fp(PortalFeatureKey.EXPENSE_MANAGEMENT, false, PortalAction.VIEW, PortalAction.CREATE),
                fp(PortalFeatureKey.TEACHER_SALARIES, false, PortalAction.VIEW, PortalAction.APPROVE),
                fp(PortalFeatureKey.FINANCIAL_REPORTS, true, PortalAction.VIEW, PortalAction.EXPORT),
            )
        ),
        PortalTemplate(
            key = "EXAMINATION",
            name = "Examination Department",
            nameUrdu = "شعبہ امتحانات",
            departmentName = "Examination Department",
            description = "Exam scheduling, marks verification, result finalization, and validated awards.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.EXAMS, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
                fp(PortalFeatureKey.RESULTS, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT, PortalAction.APPROVE),
                fp(PortalFeatureKey.AWARDS, true, PortalAction.VIEW, PortalAction.EXPORT),
                fp(PortalFeatureKey.STUDENTS, true, PortalAction.VIEW),
            )
        ),
        PortalTemplate(
            key = "ADMISSION",
            name = "Admission Department",
            nameUrdu = "شعبہ داخلہ",
            departmentName = "Admission Department",
            description = "New student admissions, record verification, and document folder collection.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.ADMISSIONS, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT, PortalAction.APPROVE),
                fp(PortalFeatureKey.STUDENTS, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
                fp(PortalFeatureKey.DOCUMENTS, true, PortalAction.VIEW, PortalAction.CREATE),
            )
        ),
        PortalTemplate(
            key = "HIFZ",
            name = "Hifz Department",
            nameUrdu = "شعبہ حفظ القرآن",
            departmentName = "Hifz Department",
            description = "Daily Sabak, Sabqi, Manzil tracking, attendance, and Hifz performance reports.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.HIFZ, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
                fp(PortalFeatureKey.ATTENDANCE, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
                fp(PortalFeatureKey.STUDENTS, true, PortalAction.VIEW),
                fp(PortalFeatureKey.ANALYTICS, true, PortalAction.VIEW),
            )
        ),
        PortalTemplate(
            key = "ATTENDANCE",
            name = "Attendance Department",
            nameUrdu = "شعبہ حاضری",
            departmentName = "Attendance Department",
            description = "Daily attendance compliance, unmarked class tracking, and absence inquiries.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.ATTENDANCE, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT, PortalAction.EXPORT),
                fp(PortalFeatureKey.STUDENTS, true, PortalAction.VIEW),
                fp(PortalFeatureKey.ANALYTICS, true, PortalAction.VIEW, PortalAction.EXPORT),
            )
        ),
        PortalTemplate(
            key = "DISCIPLINE",
            name = "Discipline Department",
            nameUrdu = "شعبہ نظم و ضبط",
            departmentName = "Discipline Department",
            description = "Student conduct, cleanliness, behaviour tracking, and follow-up tasks.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.DISCIPLINE, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
                fp(PortalFeatureKey.STUDENTS, true, PortalAction.VIEW),
                fp(PortalFeatureKey.TASKS, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
            )
        ),
        PortalTemplate(
            key = "LIBRARY",
            name = "Library Department",
            nameUrdu = "شعبہ کتب خانہ",
            departmentName = "Library Department",
            description = "Islamic and academic book inventory, issuing logs, and student library affairs.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.LIBRARY, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT, PortalAction.DELETE),
                fp(PortalFeatureKey.STUDENTS, true, PortalAction.VIEW),
            )
        ),
        PortalTemplate(
            key = "STUDENT_AFFAIRS",
            name = "Student Affairs Department",
            nameUrdu = "شعبہ امور طلباء",
            departmentName = "Student Affairs Department",
            description = "Student welfare, guardian contact, documents, leave reviews, and inquiries.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.STUDENTS, true, PortalAction.VIEW, PortalAction.EDIT),
                fp(PortalFeatureKey.DOCUMENTS, true, PortalAction.VIEW, PortalAction.CREATE),
                fp(PortalFeatureKey.APPROVALS, true, PortalAction.VIEW, PortalAction.APPROVE),
                fp(PortalFeatureKey.DISCIPLINE, true, PortalAction.VIEW),
            )
        ),
        PortalTemplate(
            key = "ACADEMIC_AFFAIRS",
            name = "Academic Affairs Department",
            nameUrdu = "شعبہ تعلیمات",
            departmentName = "Academic Affairs Department",
            description = "Curriculum, syllabus progress, homework oversight, results, and faculty performance.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.HOMEWORK, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
                fp(PortalFeatureKey.EXAMS, true, PortalAction.VIEW),
                fp(PortalFeatureKey.RESULTS, true, PortalAction.VIEW, PortalAction.APPROVE),
                fp(PortalFeatureKey.ANALYTICS, true, PortalAction.VIEW, PortalAction.EXPORT),
                fp(PortalFeatureKey.TASKS, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
            )
        ),
        PortalTemplate(
            key = "HR",
            name = "Human Resources Department",
            nameUrdu = "شعبہ انسانی وسائل",
            departmentName = "Human Resources Department",
            description = "Faculty profiles, leave applications, duty assignments, and HR approvals.",
            defaultFeatures = listOf(
                fp(PortalFeatureKey.HR, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT, PortalAction.MANAGE),
                fp(PortalFeatureKey.APPROVALS, true, PortalAction.VIEW, PortalAction.APPROVE),
                fp(PortalFeatureKey.TASKS, true, PortalAction.VIEW, PortalAction.CREATE, PortalAction.EDIT),
                fp(PortalFeatureKey.ANALYTICS, true, PortalAction.VIEW),
            )
        ),
    )
}

// =========================================================================
// 2. DEPARTMENT MANAGEMENT
// =========================================================================

@Keep
@IgnoreExtraProperties
data class Department(
    @DocumentId val id: String = "",
    val name: String = "",
    val nameUrdu: String = "",
    val description: String = "",
    val headName: String = "",
    val headEmail: String = "",
    val headUid: String = "",
    val memberEmails: List<String> = emptyList(),
    val linkedPortalIds: List<String> = emptyList(),
    val authorizedFeatures: List<String> = emptyList(),
    val responsibilities: String = "",
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

// =========================================================================
// 3. MUHTAMIM (HEAD OF MADRASAH) ADMIN-ONLY ACCESS CONFIG
//    Stored in `muhtamim_controls/{uid}` — readable ONLY by Admin.
//    NEVER expose supervisory UI labels inside MuhtamimPortalScreen!
// =========================================================================

@Keep
@IgnoreExtraProperties
data class MuhtamimAccessConfig(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "Muhtamim",
    @field:PropertyName("isEnabled") @get:PropertyName("isEnabled")
    val isEnabled: Boolean = true,
    @field:PropertyName("isSuspended") @get:PropertyName("isSuspended")
    val isSuspended: Boolean = false,
    val responsibilities: String = "Executive institutional leadership and oversight.",
    val enabledModules: List<String> = defaultModules(),
    val updatedBy: String = "",
    val lastReviewedAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    companion object {
        fun defaultModules(): List<String> = listOf(
            "OVERVIEW",
            "STUDENTS",
            "TEACHERS",
            "DEPARTMENTS",
            "CLASSES",
            "ATTENDANCE",
            "HOMEWORK",
            "EXAMS",
            "FINANCE",
            "PERFORMANCE",
            "REPORTS",
            "ANNOUNCEMENTS",
            "APPROVALS",
            "ACTIVITY",
            "SETTINGS",
        )
    }
}

// =========================================================================
// 4. TEACHER PORTAL EXTENSIONS (LESSONS, SYLLABUS, HIFZ, TIMETABLE)
// =========================================================================

@Keep
@IgnoreExtraProperties
data class LessonPlan(
    @DocumentId val id: String = "",
    val teacherUid: String = "",
    val teacherEmail: String = "",
    val teacherName: String = "",
    val classId: String = "",
    val className: String = "",
    val subjectName: String = "",
    val topic: String = "",
    val objectives: String = "",
    val dateIso: String = "",
    val status: String = "Planned", // Planned | Completed
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SyllabusProgress(
    @DocumentId val id: String = "",
    val teacherUid: String = "",
    val teacherEmail: String = "",
    val classId: String = "",
    val className: String = "",
    val subjectName: String = "",
    val chapterTitle: String = "",
    val completionPercent: Int = 0, // 0..100
    val notes: String = "",
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HifzLessonRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val dateIso: String = "",
    val sabak: String = "",
    val sabqi: String = "",
    val manzil: String = "",
    val quality: String = "Good", // Excellent | Good | Needs Revision
    val teacherEmail: String = "",
    val teacherName: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TimetableEntry(
    @DocumentId val id: String = "",
    val classId: String = "",
    val className: String = "",
    val subjectName: String = "",
    val teacherEmail: String = "",
    val teacherName: String = "",
    val dayOfWeek: String = "Monday",
    val startTime: String = "08:00",
    val endTime: String = "08:45",
    val room: String = "",
    val createdAt: Timestamp? = null,
)

// =========================================================================
// 5. APPROVALS & WORKFLOW MANAGEMENT
// =========================================================================

enum class ApprovalCategory(val storageValue: String, val label: String, val urduLabel: String) {
    LEAVE("LEAVE", "Leave Application", "چھٹی کی درخواست"),
    FEE_DISCOUNT("FEE_DISCOUNT", "Fee Discount", "فیس رعایت"),
    EXPENSE("EXPENSE", "Expense Request", "اخراجات کی منظوری"),
    STUDENT_CORRECTION("STUDENT_CORRECTION", "Student Record Correction", "طالب علم ریکارڈ تصحیح"),
    RESULT_FINALIZATION("RESULT_FINALIZATION", "Result Finalization", "نتائج کی منظوری"),
    STAFF_REQUEST("STAFF_REQUEST", "Staff Request", "عملہ درخواست"),
    ADMIN_CHANGE("ADMIN_CHANGE", "Administrative Change", "انتظامی تبدیلی");

    companion object {
        fun fromStorage(raw: String?): ApprovalCategory =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: STAFF_REQUEST
    }
}

enum class ApprovalStatus(val storageValue: String, val label: String, val urduLabel: String) {
    PENDING("PENDING", "Pending", "زیر التواء"),
    APPROVED("APPROVED", "Approved", "منظور"),
    REJECTED("REJECTED", "Rejected", "مسترد"),
    RETURNED("RETURNED", "Returned for Correction", "تصحیح کے لیے واپس");

    companion object {
        fun fromStorage(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class ApprovalHistoryItem(
    val status: String = "",
    val note: String = "",
    val actorName: String = "",
    val actorEmail: String = "",
    val timestampIso: String = "",
)

@Keep
@IgnoreExtraProperties
data class ApprovalRequest(
    @DocumentId val id: String = "",
    val category: String = ApprovalCategory.LEAVE.storageValue,
    val title: String = "",
    val description: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val requestedByUid: String = "",
    val requestedByEmail: String = "",
    val requestedByName: String = "",
    val requestedByRole: String = "teacher",
    val assignedAuthority: String = "admin", // admin | muhtamim | department_head
    val status: String = ApprovalStatus.PENDING.storageValue,
    val decisionNote: String = "",
    val amount: Double = 0.0,
    val targetRefId: String = "",
    val reviewedByEmail: String = "",
    val reviewedByName: String = "",
    val history: List<ApprovalHistoryItem> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ApprovalCategory get() = ApprovalCategory.fromStorage(category)
    val statusEnum: ApprovalStatus get() = ApprovalStatus.fromStorage(status)
}

// =========================================================================
// 6. IMMUTABLE ACTIVITY LOG & AUDIT SYSTEM
// =========================================================================

@Keep
@IgnoreExtraProperties
data class InstitutionalAuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val action: String = "",
    val entityType: String = "", // PORTAL | PERMISSION | DEPARTMENT | STUDENT | FEE | ATTENDANCE | RESULT | APPROVAL | TASK | ACCOUNT | MUHTAMIM
    val entityId: String = "",
    val summary: String = "",
    val previousValue: String = "",
    val newValue: String = "",
    val approvalRefId: String = "",
    val createdAt: Timestamp? = null,
)

// =========================================================================
// 7. DUTY & TASK MANAGEMENT
// =========================================================================

enum class TaskPriority(val storageValue: String, val label: String) {
    LOW("LOW", "Low"),
    MEDIUM("MEDIUM", "Medium"),
    HIGH("HIGH", "High"),
    URGENT("URGENT", "Urgent");

    companion object {
        fun fromStorage(raw: String?): TaskPriority =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

enum class TaskStatus(val storageValue: String, val label: String) {
    PENDING("PENDING", "Pending"),
    IN_PROGRESS("IN_PROGRESS", "In Progress"),
    COMPLETED("COMPLETED", "Completed"),
    OVERDUE("OVERDUE", "Overdue"),
    CANCELLED("CANCELLED", "Cancelled");

    companion object {
        fun fromStorage(raw: String?): TaskStatus =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class InstitutionalTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val assignedToEmail: String = "",
    val assignedToName: String = "",
    val assignedToUid: String = "",
    val assignedByEmail: String = "",
    val priority: String = TaskPriority.MEDIUM.storageValue,
    val status: String = TaskStatus.PENDING.storageValue,
    val deadlineIso: String = "",
    val progressPercent: Int = 0,
    val completionNote: String = "",
    val reviewedByEmail: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val priorityEnum: TaskPriority get() = TaskPriority.fromStorage(priority)
    val statusEnum: TaskStatus get() = TaskStatus.fromStorage(status)

    fun effectiveStatus(todayIso: String): TaskStatus {
        val st = statusEnum
        if (st == TaskStatus.COMPLETED || st == TaskStatus.CANCELLED) return st
        return if (deadlineIso.length >= 10 && deadlineIso < todayIso) TaskStatus.OVERDUE else st
    }
}

// =========================================================================
// 8. BACKUP & DATA RECOVERY LOGS + NOTIFICATION DELIVERY LOGS
// =========================================================================

@Keep
@IgnoreExtraProperties
data class BackupLog(
    @DocumentId val id: String = "",
    val backupType: String = "MANUAL_JSON_EXPORT", // MANUAL_JSON_EXPORT | SCHEDULED_SNAPSHOT
    val status: String = "COMPLETED", // COMPLETED | FAILED | IN_PROGRESS
    val recordCount: Int = 0,
    val sizeBytes: Long = 0L,
    val fileName: String = "",
    val collectionsIncluded: List<String> = emptyList(),
    val triggeredByEmail: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationDeliveryLog(
    @DocumentId val id: String = "",
    val notificationId: String = "",
    val dedupeKey: String = "",
    val channel: String = "FCM",
    val targetRoles: List<String> = emptyList(),
    val sentCount: Int = 0,
    val failedCount: Int = 0,
    val status: String = "RECORDED", // DELIVERED | RECORDED | FAILED | RETRYING
    val errorMessage: String = "",
    val createdAt: Timestamp? = null,
)

// =========================================================================
// 9. PURE KOTLIN ACCESS EVALUATOR & RESULT VALIDATION ENGINE
// =========================================================================

object RoleAccessEvaluator {
    fun hasPortalFeatureAccess(
        portals: List<ManagementPortal>,
        uid: String,
        email: String?,
        feature: PortalFeatureKey,
        action: PortalAction = PortalAction.VIEW,
        isAdmin: Boolean = false,
    ): Boolean {
        if (isAdmin) return true
        return portals.any { portal ->
            portal.isActive &&
                !portal.isArchived &&
                portal.isAssignedTo(uid, email) &&
                portal.canAccess(feature, action)
        }
    }

    fun assignedActivePortals(
        portals: List<ManagementPortal>,
        uid: String,
        email: String?,
    ): List<ManagementPortal> =
        portals.filter { it.isActive && !it.isArchived && it.isAssignedTo(uid, email) }

    fun isTeacherAssignedToClass(teacher: Teacher, classId: String, className: String = ""): Boolean {
        if (teacher.assignedClasses.isEmpty()) return false
        return teacher.assignedClasses.any { assigned ->
            val trimmed = assigned.trim()
            (classId.isNotBlank() && trimmed.equals(classId.trim(), ignoreCase = true)) ||
                (className.isNotBlank() && trimmed.equals(className.trim(), ignoreCase = true))
        }
    }
}

data class ClassResultEligibility(
    val classId: String,
    val className: String,
    val totalStudents: Int,
    val finalizedResultsCount: Int,
    val publishedResultsCount: Int,
    val incompleteResultsCount: Int,
    val isEligibleForAwards: Boolean,
    val reason: String,
)

object ResultValidationEngine {
    /**
     * Strictly determines whether an ExamResult represents a real entered/finalized result.
     * NEVER treats missing marks or empty subjects as zero scores.
     */
    fun isFinalizedValidResult(result: ExamResult): Boolean {
        if (result.totalMarks <= 0.0) return false
        if (result.resultState.equals("Incomplete", ignoreCase = true)) return false
        if (result.passFailStatus.equals("Incomplete", ignoreCase = true)) return false
        if (result.missingSubjectsCount > 0) return false
        if (result.subjectMarks.isNotEmpty() && result.subjectMarks.none { it.isEntered }) return false
        return true
    }

    fun evaluateClassEligibility(
        classes: List<InstituteClass>,
        students: List<Student>,
        results: List<ExamResult>,
        requirePublished: Boolean = false,
    ): List<ClassResultEligibility> {
        val validResults = results.filter {
            isFinalizedValidResult(it) && (!requirePublished || it.isPublished)
        }
        return classes.map { cls ->
            val clsLabel = "${cls.name} ${cls.section}".trim().ifBlank { cls.name }
            val clsStudents = students.filter {
                it.classId == cls.id || (it.classId.isBlank() && it.className.equals(clsLabel, ignoreCase = true))
            }
            val clsAllResults = results.filter {
                it.classId == cls.id || (it.classId.isBlank() && it.className.equals(clsLabel, ignoreCase = true))
            }
            val clsValid = validResults.filter {
                it.classId == cls.id || (it.classId.isBlank() && it.className.equals(clsLabel, ignoreCase = true))
            }
            val incomplete = clsAllResults.count { !isFinalizedValidResult(it) }
            val published = clsValid.count { it.isPublished }
            val eligible = clsValid.isNotEmpty()
            val reason = when {
                clsValid.isNotEmpty() -> "${clsValid.size} finalized result(s) ready"
                clsAllResults.isEmpty() -> "No exam results entered yet"
                requirePublished && published == 0 -> "Results exist but are not yet published/approved"
                incomplete > 0 -> "All entered results are incomplete"
                else -> "No finalized results available"
            }
            ClassResultEligibility(
                classId = cls.id,
                className = clsLabel,
                totalStudents = clsStudents.size,
                finalizedResultsCount = clsValid.size,
                publishedResultsCount = published,
                incompleteResultsCount = incomplete,
                isEligibleForAwards = eligible,
                reason = reason,
            )
        }
    }

    fun filterEligibleClassesForAwards(
        classes: List<InstituteClass>,
        students: List<Student>,
        results: List<ExamResult>,
        requirePublished: Boolean = false,
    ): List<InstituteClass> {
        val eligibleIds = evaluateClassEligibility(classes, students, results, requirePublished)
            .filter { it.isEligibleForAwards }
            .map { it.classId }
            .toSet()
        return classes.filter { it.id in eligibleIds }
    }

    fun filterEligibleResults(results: List<ExamResult>, requirePublished: Boolean = false): List<ExamResult> =
        results.filter { isFinalizedValidResult(it) && (!requirePublished || it.isPublished) }
}

data class InstitutionalAnalyticsSnapshot(
    val totalStudents: Int,
    val activeStudents: Int,
    val activeTeachers: Int,
    val totalClasses: Int,
    val dailyAttendanceRate: Double?,
    val attendanceMarkedClasses: Int,
    val attendanceTotalClasses: Int,
    val homeworkCompletionRate: Double?,
    val examAveragePercent: Double?,
    val finalizedResultsCount: Int,
    val feeCollected: Double,
    val feeOutstanding: Double,
    val pendingApprovals: Int,
    val overdueTasks: Int,
    val activeTasks: Int,
    val activePortals: Int,
    val departmentCount: Int,
    val departmentActivityCounts: List<Pair<String, Int>>,
)

object InstitutionalAnalyticsEngine {
    /**
     * Computes real, data-driven institutional KPIs.
     * Uses null when no underlying records exist so UI displays "—" instead of fake zeros.
     */
    fun computeSnapshot(
        dateIso: String,
        monthPrefixIso: String,
        students: List<Student>,
        teachers: List<Teacher>,
        classes: List<InstituteClass>,
        attendance: List<AttendanceRecord>,
        homework: List<DailyHomeworkRecord>,
        results: List<ExamResult>,
        fees: List<FeeRecord>,
        approvals: List<ApprovalRequest>,
        tasks: List<InstitutionalTask>,
        portals: List<ManagementPortal>,
        departments: List<Department>,
        auditLogs: List<InstitutionalAuditLog>,
    ): InstitutionalAnalyticsSnapshot {
        val dedupedAtt = AttendanceAnalyticsEngine.deduplicateRecords(attendance)
        val dayAtt = dedupedAtt.filter { it.date == dateIso }
        val attRate = if (dayAtt.isEmpty()) null else {
            (dayAtt.count { it.status.equals("Present", ignoreCase = true) }.toDouble() / dayAtt.size) * 100.0
        }
        val markedClsIds = dayAtt.map { it.classId.ifBlank { it.className } }.toSet()

        val hwFiltered = if (monthPrefixIso.isBlank()) homework else homework.filter { it.dateIso.startsWith(monthPrefixIso) }
        val hwRate = if (hwFiltered.isEmpty()) null else {
            hwFiltered.map { it.effectiveStatus.defaultScore }.average()
        }

        val validResults = ResultValidationEngine.filterEligibleResults(results)
        val examAvg = if (validResults.isEmpty()) null else validResults.map { it.percentage }.average()

        val feeCollected = fees.sumOf { it.paidAmount.coerceAtLeast(0.0) }
        val feeOutstanding = fees.sumOf { SmartAutomationEngine.computeFeeOutstanding(it) }

        val pendingApprovals = approvals.count { it.statusEnum == ApprovalStatus.PENDING }
        val overdueTasks = tasks.count { it.effectiveStatus(dateIso) == TaskStatus.OVERDUE }
        val activeTasks = tasks.count {
            val st = it.effectiveStatus(dateIso)
            st == TaskStatus.PENDING || st == TaskStatus.IN_PROGRESS || st == TaskStatus.OVERDUE
        }

        val deptActivity = auditLogs
            .filter { it.departmentName.isNotBlank() }
            .groupBy { it.departmentName }
            .map { (dept, list) -> dept to list.size }
            .sortedByDescending { it.second }

        return InstitutionalAnalyticsSnapshot(
            totalStudents = students.size,
            activeStudents = students.count { it.isActive },
            activeTeachers = teachers.count { it.isActive },
            totalClasses = classes.size,
            dailyAttendanceRate = attRate,
            attendanceMarkedClasses = markedClsIds.size,
            attendanceTotalClasses = classes.size,
            homeworkCompletionRate = hwRate,
            examAveragePercent = examAvg,
            finalizedResultsCount = validResults.size,
            feeCollected = feeCollected,
            feeOutstanding = feeOutstanding,
            pendingApprovals = pendingApprovals,
            overdueTasks = overdueTasks,
            activeTasks = activeTasks,
            activePortals = portals.count { it.isActive && !it.isArchived },
            departmentCount = departments.count { it.isActive },
            departmentActivityCounts = deptActivity,
        )
    }

    fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"
}

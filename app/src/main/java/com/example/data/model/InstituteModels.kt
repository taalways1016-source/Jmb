package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val role: String = "admin",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class AppUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "student",
    val studentId: String = "",
    val rollNumber: String = "",
    val username: String = "",
    val teacherId: String = "",
    val departmentId: String = "",
    val assignedPortalIds: List<String> = emptyList(),
    val assignedClasses: List<String> = emptyList(),
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val studentUid: String = "",
    val linkedEmail: String = "",
    val name: String = "",
    val urduName: String = "",
    val fatherName: String = "",
    val rollNumber: String = "",
    val username: String = "",
    val classId: String = "",
    val className: String = "",
    val level: String = "",
    val district: String = "",
    val dateOfBirth: String = "",
    val admissionDate: String = "",
    val contactNumber: String = "",
    val address: String = "",
    val photoBase64: String = "",
    val photoUrl: String = "",
    val claimTokenHash: String = "",
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class AccountClaim(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val username: String = "",
    val rollNumber: String = "",
    val accessCode: String = "",
    val claimTokenHash: String = "",
    val linkedEmail: String = "",
    val studentUid: String = "",
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class ClaimToken(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class Teacher(
    @DocumentId val id: String = "",
    val teacherUid: String = "",
    val name: String = "",
    val qualification: String = "",
    val subjectSpecialty: String = "",
    val phone: String = "",
    val email: String = "",
    val assignedClasses: List<String> = emptyList(),
    val teacherCode: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val joiningDate: String = "",
    val employmentStatus: String = "Active",
    val photoBase64: String = "",
    val photoUrl: String = "",
    val responsibilities: String = "",
    val allowedPermissions: List<String> = emptyList(),
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val hasPhoto: Boolean
        get() = photoBase64.isNotBlank() || photoUrl.isNotBlank()
}

@IgnoreExtraProperties
data class InstituteClass(
    @DocumentId val id: String = "",
    val name: String = "",
    val urduName: String = "",
    val level: String = "",
    val section: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val roomNumber: String = "",
    val academicYear: String = "2026-2027",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val name: String = "",
    val urduName: String = "",
    val code: String = "",
    val classId: String = "",
    val className: String = "",
    val totalMarks: Double = 100.0,
    val passingMarks: Double = 40.0,
    val displayOrder: Int = 0,
    val teacherName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class ExamSession(
    @DocumentId val id: String = "",
    val name: String = "",
    val urduTitle: String = "",
    val academicYear: String = "2026-2027",
    val rollPrefix: String = "JMB",
    val startingRollNumber: Int = 1001,
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    @field:PropertyName("isPublished") @get:PropertyName("isPublished")
    val isPublished: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class RollNumberRecord(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val rollNumber: String = "",
    val normalizedRoll: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val className: String = "",
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val date: String = "",
    val month: String = "",
    val status: String = "Present", // Present | Absent | Leave
    val remarks: String = "",
    val markedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class FeeRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val classId: String = "",
    val section: String = "",
    val title: String = "",
    val feeType: String = "Tuition",
    val month: String = "",
    val year: String = "",
    val billingPeriod: String = "",
    val voucherNumber: String = "",
    val issueDate: String = "",
    val dueDate: String = "",
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val pendingAmount: Double = 0.0,
    val status: String = "Unpaid", // Paid | Partial | Unpaid
    val paymentDate: String = "",
    val receiptNumber: String = "",
    val paymentMethod: String = "",
    val remarks: String = "",
    val latestSubmissionStatus: String = "",
    val latestSubmissionId: String = "",
    val latestTransactionId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class EasyPaisaSettings(
    @DocumentId val id: String = "easypaisa",
    @field:PropertyName("isEnabled") @get:PropertyName("isEnabled")
    val isEnabled: Boolean = false,
    val accountNumber: String = "",
    val accountTitle: String = "",
    val instructions: String = "",
    @field:PropertyName("requireProofImage") @get:PropertyName("requireProofImage")
    val requireProofImage: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isConfiguredAndActive(): Boolean = isEnabled && accountNumber.trim().isNotBlank()
}

@IgnoreExtraProperties
data class PaymentSubmission(
    @DocumentId val id: String = "",
    val voucherId: String = "",
    val voucherNumber: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val feeTitle: String = "",
    val billingPeriod: String = "",
    val submittedAmount: Double = 0.0,
    val paymentMethod: String = "EasyPaisa",
    val transactionId: String = "",
    val proofImageBase64: String = "",
    val studentNote: String = "",
    val status: String = "Pending", // Pending | Verified | Rejected | Paid
    val adminNote: String = "",
    val reviewedBy: String = "",
    val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object FeeVoucherHelper {
    fun normalizeBillingPeriodKey(month: String, year: String, feeType: String): String {
        val m = month.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        val y = year.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        val t = feeType.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        return "${y}_${m}_${t}"
    }

    fun duplicateKey(studentId: String, month: String, year: String, feeType: String): String =
        "${studentId.trim()}::${normalizeBillingPeriodKey(month, year, feeType)}"

    fun isDuplicatePeriod(fee: FeeRecord, studentId: String, month: String, year: String, feeType: String): Boolean {
        if (fee.studentId != studentId) return false
        val expectedKey = normalizeBillingPeriodKey(month, year, feeType)
        if (fee.billingPeriod.isNotBlank() && fee.billingPeriod == expectedKey) return true
        return fee.month.trim().equals(month.trim(), ignoreCase = true) &&
            fee.year.trim().equals(year.trim(), ignoreCase = true) &&
            fee.feeType.trim().equals(feeType.trim(), ignoreCase = true)
    }

    fun isOverdue(fee: FeeRecord, todayIso: String): Boolean {
        if (fee.status == "Paid" || fee.pendingAmount <= 0.0) return false
        val due = fee.dueDate.trim()
        return due.length >= 10 && due < todayIso
    }

    fun effectiveStatus(fee: FeeRecord, todayIso: String): String = when {
        fee.status == "Paid" || fee.pendingAmount <= 0.0 && fee.paidAmount >= fee.totalAmount && fee.totalAmount > 0 -> "Paid"
        isOverdue(fee, todayIso) -> "Overdue"
        fee.status == "Partial" || fee.paidAmount > 0.0 -> "Partial"
        else -> "Unpaid"
    }

    fun generateUniqueVoucherNumber(
        month: String,
        rollNumber: String,
        existingVoucherNumbers: MutableSet<String>,
        sequenceHint: Int = 1,
    ): String {
        val periodTag = month.replace(Regex("[^A-Za-z0-9]"), "").take(6).ifBlank { "2026" }
        val rollTag = rollNumber.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").takeLast(6).ifBlank { "STU" }
        var attempt = sequenceHint.coerceAtLeast(1)
        while (true) {
            val suffix = String.format(java.util.Locale.US, "%03d", attempt)
            val candidate = "VCH-$periodTag-$rollTag-$suffix"
            if (existingVoucherNumbers.add(candidate)) {
                return candidate
            }
            attempt++
        }
    }
}

@IgnoreExtraProperties
data class ExamSubjectConfig(
    val subjectId: String = "",
    val name: String = "",
    val urduName: String = "",
    val totalMarks: Double = 100.0,
    val passingMarks: Double = 40.0,
    val displayOrder: Int = 0,
)

@IgnoreExtraProperties
data class Examination(
    @DocumentId val id: String = "",
    val name: String = "",
    val sessionId: String = "",
    val sessionName: String = "",
    val term: String = "",
    val academicYear: String = "2026-2027",
    val classId: String = "",
    val className: String = "",
    val examDate: String = "",
    @field:PropertyName("isPublished") @get:PropertyName("isPublished")
    val isPublished: Boolean = false,
    val subjects: List<ExamSubjectConfig> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class SubjectMark(
    val subjectId: String = "",
    val subjectName: String = "",
    val urduName: String = "",
    val obtainedMarks: Double = 0.0,
    val totalMarks: Double = 100.0,
    val passingMarks: Double = 40.0,
    val percentage: Double = 0.0,
    @field:PropertyName("isEntered") @get:PropertyName("isEntered")
    val isEntered: Boolean = true,
)

@IgnoreExtraProperties
data class SubjectMarkEntry(
    val subjectId: String = "",
    val subjectName: String = "",
    val urduName: String = "",
    val obtainedMarks: Double? = null,
    val maxMarks: Double = 100.0,
    val passingMarks: Double = 40.0,
    @field:PropertyName("isEntered") @get:PropertyName("isEntered")
    val isEntered: Boolean = false,
)

@IgnoreExtraProperties
data class StudentMarksSheet(
    @DocumentId val id: String = "",
    val examId: String = "",
    val sessionId: String = "",
    val studentId: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val entries: List<SubjectMarkEntry> = emptyList(),
    val missingSubjectsCount: Int = 0,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examName: String = "",
    val sessionId: String = "",
    val sessionName: String = "",
    val academicYear: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val fatherName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val district: String = "",
    val subjectMarks: List<SubjectMark> = emptyList(),
    val totalMarks: Double = 0.0,
    val obtainedMarks: Double = 0.0,
    val percentage: Double = 0.0,
    val grade: String = "F",
    val urduDivision: String = "فیل",
    val passFailStatus: String = "Fail", // Pass | Fail | Incomplete
    val resultState: String = "Finalized", // Finalized | Incomplete
    val missingSubjectsCount: Int = 0,
    val cardStatus: String = "Pending", // Pending | Generated
    val cardId: String = "",
    @field:PropertyName("isPublished") @get:PropertyName("isPublished")
    val isPublished: Boolean = false,
    val remarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class GeneratedResultCard(
    @DocumentId val id: String = "",
    val resultId: String = "",
    val examId: String = "",
    val examName: String = "",
    val sessionId: String = "",
    val sessionName: String = "",
    val academicYear: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val fatherName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val district: String = "",
    val subjectMarks: List<SubjectMark> = emptyList(),
    val totalMarks: Double = 0.0,
    val obtainedMarks: Double = 0.0,
    val percentage: Double = 0.0,
    val grade: String = "F",
    val urduDivision: String = "اول",
    val passFailStatus: String = "Pass",
    val templateId: String = "jamiah_urdu_v1",
    @field:PropertyName("isPublished") @get:PropertyName("isPublished")
    val isPublished: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class PublicExam(
    @DocumentId val id: String = "",
    val examName: String = "",
    val academicYear: String = "",
    val className: String = "",
    @field:PropertyName("isPublished") @get:PropertyName("isPublished")
    val isPublished: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class PublicResult(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examName: String = "",
    val sessionId: String = "",
    val sessionName: String = "",
    val academicYear: String = "",
    val studentName: String = "",
    val fatherName: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val district: String = "",
    val subjectMarks: List<SubjectMark> = emptyList(),
    val totalMarks: Double = 0.0,
    val obtainedMarks: Double = 0.0,
    val percentage: Double = 0.0,
    val grade: String = "F",
    val urduDivision: String = "",
    val passFailStatus: String = "Fail",
    val cardId: String = "",
    @field:PropertyName("isPublished") @get:PropertyName("isPublished")
    val isPublished: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class InstituteSettings(
    @DocumentId val id: String = "",
    val instituteName: String = "Jamiah Muhammadia Badaria",
    val tagline: String = "Center for Islamic & Modern Academic Excellence",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val academicYear: String = "2026-2027",
    @field:PropertyName("isResultPortalOpen") @get:PropertyName("isResultPortalOpen")
    val isResultPortalOpen: Boolean = true,
    val portalClosedMessage: String = "The Online Result Portal is currently closed by the administration.",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class GradingBand(
    val grade: String = "A+",
    val minPercentage: Double = 85.0,
    val urduDivision: String = "ممتاز",
)

@IgnoreExtraProperties
data class GradingConfig(
    @DocumentId val id: String = "grading",
    val requireAllSubjectsPassed: Boolean = true,
    val passStatusUrdu: String = "پاس",
    val failStatusUrdu: String = "فیل",
    val bands: List<GradingBand> = defaultBands(),
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        fun defaultBands(): List<GradingBand> = listOf(
            GradingBand(grade = "A+", minPercentage = 85.0, urduDivision = "ممتاز"),
            GradingBand(grade = "A", minPercentage = 70.0, urduDivision = "اول"),
            GradingBand(grade = "B", minPercentage = 55.0, urduDivision = "دوم"),
            GradingBand(grade = "C", minPercentage = 40.0, urduDivision = "سوم"),
            GradingBand(grade = "F", minPercentage = 0.0, urduDivision = "فیل"),
        )
    }
}

@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val audience: String = "All",
    val priority: String = "Normal",
    val postedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val category: String = "",
    val description: String = "",
    val actorEmail: String = "",
    val actorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class ResultAuditEntry(
    @DocumentId val id: String = "",
    val resultId: String = "",
    val examId: String = "",
    val studentId: String = "",
    val rollNumber: String = "",
    val action: String = "",
    val summary: String = "",
    val previousState: String = "",
    val newState: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

object ResultCalculator {
    fun computeGrade(percentage: Double): String = when {
        percentage >= 85.0 -> "A+"
        percentage >= 70.0 -> "A"
        percentage >= 55.0 -> "B"
        percentage >= 40.0 -> "C"
        else -> "F"
    }

    fun normalizeIdPart(raw: String): String =
        raw.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "_")

    fun publicResultKey(examId: String, rollNumber: String): String =
        "${examId.trim()}_${normalizeIdPart(rollNumber)}"

    fun publicRollKey(rollNumber: String): String =
        normalizeIdPart(rollNumber)

    fun sessionRollKey(sessionId: String, rollNumber: String): String =
        "${normalizeIdPart(sessionId)}__${normalizeIdPart(rollNumber)}"
}

@IgnoreExtraProperties
data class EidSkinStudent(
    @DocumentId val id: String = "",
    val sourceType: String = "MANUAL", // REGISTERED | MANUAL
    val registeredStudentId: String = "",
    val name: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val photoBase64: String = "",
    val photoUrl: String = "",
    val totalSkins: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isRegisteredSource: Boolean get() = sourceType == "REGISTERED"
}

@IgnoreExtraProperties
data class EidSkinRecord(
    @DocumentId val id: String = "",
    val portalStudentId: String = "",
    val studentName: String = "",
    val skinName: String = "",
    val photoBase64: String = "",
    val quantity: Int = 1,
    val entryDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    /** Safely coerces quantity so legacy records without quantity default cleanly to 1. */
    val effectiveQuantity: Int get() = quantity.coerceAtLeast(0)
}

data class ClassSkinTotal(
    val className: String,
    val studentCount: Int,
    val totalSkins: Int,
)

data class SkinTypeTotal(
    val skinName: String,
    val entryCount: Int,
    val totalQuantity: Int,
)

data class EidSkinStudentSummary(
    val student: EidSkinStudent,
    val resolvedPhotoBase64: String,
    val resolvedPhotoUrl: String,
    val records: List<EidSkinRecord>,
    val skinCount: Int,
    val resolvedUrduName: String = "",
)

data class EidSkinPortalSummary(
    val totalStudents: Int,
    val registeredStudentsCount: Int,
    val manualStudentsCount: Int,
    val totalCollectedSkins: Int,
    val studentSummaries: List<EidSkinStudentSummary>,
    val classWiseTotals: List<ClassSkinTotal> = emptyList(),
    val skinWiseBreakdown: List<SkinTypeTotal> = emptyList(),
)

object EidSkinPortalHelper {
    fun registeredPortalStudentDocId(studentId: String): String {
        val clean = studentId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "stu" }
        return "reg_$clean".take(128)
    }

    fun normalizeName(name: String): String =
        name.trim().replace(Regex("\\s+"), " ").lowercase()

    fun computePortalSummary(
        portalStudents: List<EidSkinStudent>,
        skinRecords: List<EidSkinRecord>,
        mainStudentsById: Map<String, Student> = emptyMap(),
    ): EidSkinPortalSummary {
        val recordsByStudent = skinRecords.groupBy { it.portalStudentId }
        val sortedStudents = portalStudents.sortedWith(
            compareBy<EidSkinStudent> { it.name.lowercase() }
        )
        val summaries = sortedStudents.map { ps ->
            val linkedMain = if (ps.registeredStudentId.isNotBlank()) {
                mainStudentsById[ps.registeredStudentId]
            } else {
                null
            }
            val resolvedPhoto = ps.photoBase64.ifBlank { linkedMain?.photoBase64.orEmpty() }
            val resolvedUrl = ps.photoUrl.ifBlank { linkedMain?.photoUrl.orEmpty() }
            val studentRecords = recordsByStudent[ps.id].orEmpty().sortedBy {
                it.createdAt?.toDate()?.time ?: Long.MAX_VALUE
            }
            val studentQtyTotal = studentRecords.sumOf { it.effectiveQuantity }
            val resolvedUrdu = com.example.util.UrduNameHelper.resolveUrduStudentName(
                urduName = linkedMain?.urduName.orEmpty(),
                englishName = ps.name
            )
            EidSkinStudentSummary(
                student = ps,
                resolvedPhotoBase64 = resolvedPhoto,
                resolvedPhotoUrl = resolvedUrl,
                records = studentRecords,
                skinCount = studentQtyTotal,
                resolvedUrduName = resolvedUrdu,
            )
        }
        val registeredCount = summaries.count { it.student.isRegisteredSource }
        val manualCount = summaries.count { !it.student.isRegisteredSource }
        val totalSkins = summaries.sumOf { it.skinCount }

        val classWiseTotals = summaries
            .groupBy { it.student.className.trim().ifBlank { "Unassigned / Manual" } }
            .map { (clsName, list) ->
                ClassSkinTotal(
                    className = clsName,
                    studentCount = list.size,
                    totalSkins = list.sumOf { it.skinCount }
                )
            }
            .sortedByDescending { it.totalSkins }

        val skinWiseBreakdown = skinRecords
            .groupBy { normalizeName(it.skinName).ifBlank { "unspecified" } }
            .map { (_, recs) ->
                val displayName = recs.firstOrNull { it.skinName.isNotBlank() }?.skinName?.trim() ?: "Unspecified"
                SkinTypeTotal(
                    skinName = displayName,
                    entryCount = recs.size,
                    totalQuantity = recs.sumOf { it.effectiveQuantity }
                )
            }
            .sortedByDescending { it.totalQuantity }

        return EidSkinPortalSummary(
            totalStudents = summaries.size,
            registeredStudentsCount = registeredCount,
            manualStudentsCount = manualCount,
            totalCollectedSkins = totalSkins,
            studentSummaries = summaries,
            classWiseTotals = classWiseTotals,
            skinWiseBreakdown = skinWiseBreakdown,
        )
    }
}

package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

enum class NotificationCategory(val storageValue: String, val label: String, val urduLabel: String) {
    ATTENDANCE_NOT_MARKED("ATTENDANCE_NOT_MARKED", "Attendance Not Marked", "حاضری درج نہیں ہوئی"),
    ATTENDANCE_DEADLINE_REMINDER("ATTENDANCE_DEADLINE_REMINDER", "Deadline Reminder", "حاضری کی یاد دہانی"),
    YESTERDAY_ABSENT("YESTERDAY_ABSENT", "Yesterday's Absentees", "کل کے غیر حاضر طلباء"),
    PENDING_ABSENCE_INQUIRY("PENDING_ABSENCE_INQUIRY", "Pending Inquiries", "زیر التواء غیر حاضری انکوائری"),
    UNPAID_FEE("UNPAID_FEE", "Unpaid Fees", "بقایا فیس"),
    FEE_DUE_REMINDER("FEE_DUE_REMINDER", "Fee Due Reminder", "فیس ادائیگی کی یاد دہانی"),
    ADMIN_NOTICE("ADMIN_NOTICE", "Admin Notices", "انتظامی نوٹس");

    companion object {
        fun fromStorage(raw: String?): NotificationCategory =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: ADMIN_NOTICE
    }
}

enum class NotificationPriority(val storageValue: String, val label: String) {
    LOW("LOW", "Low"),
    NORMAL("NORMAL", "Normal"),
    HIGH("HIGH", "High"),
    URGENT("URGENT", "Urgent");

    companion object {
        fun fromStorage(raw: String?): NotificationPriority =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
    }
}

enum class AbsenceInquiryStatus(val storageValue: String, val label: String, val urduLabel: String) {
    PENDING("PENDING", "Pending", "زیر التواء"),
    CONTACTED("CONTACTED", "Contacted", "رابطہ ہو گیا"),
    EXPLAINED("EXPLAINED", "Explained", "وضاحت موصول"),
    RESOLVED("RESOLVED", "Resolved", "حل ہو گیا");

    companion object {
        fun fromStorage(raw: String?): AbsenceInquiryStatus =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class SmartNotification(
    @DocumentId val id: String = "",
    val dedupeKey: String = "",
    val title: String = "",
    val titleUrdu: String = "",
    val body: String = "",
    val category: String = NotificationCategory.ADMIN_NOTICE.storageValue,
    val priority: String = NotificationPriority.NORMAL.storageValue,
    val classId: String = "",
    val className: String = "",
    val dateIso: String = "",
    val studentIds: List<String> = emptyList(),
    val rollNumbers: List<String> = emptyList(),
    val outstandingAmount: Double = 0.0,
    val isRead: Boolean = false,
    val targetRole: String = "admin", // admin | teacher | fee_staff | super_admin
    val targetUid: String = "",
    val deepLinkRoute: String = "notifications", // attendance | absence_inquiries | fees | notifications
    val deliveryStatus: String = "RECORDED", // RECORDED | DELIVERED | FAILED
    val deliveryNote: String = "",
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val categoryEnum: NotificationCategory get() = NotificationCategory.fromStorage(category)
    val priorityEnum: NotificationPriority get() = NotificationPriority.fromStorage(priority)
}

@Keep
@IgnoreExtraProperties
data class AttendanceReminderSchedule(
    @DocumentId val id: String = "",
    val title: String = "Daily Morning Attendance",
    val scope: String = "ALL", // ALL | CLASS
    val classId: String = "",
    val className: String = "All Classes",
    val deadlineTime: String = "09:00", // HH:mm (24h)
    val reminderTimes: List<String> = listOf("09:00", "09:15", "09:30", "10:00"),
    val workingDays: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat"),
    val holidays: List<String> = emptyList(), // ISO dates YYYY-MM-DD
    val recipientRoles: List<String> = listOf("teacher", "admin"),
    val intervalMinutes: Int = 15,
    val escalationEnabled: Boolean = true,
    val escalationAfterMinutes: Int = 45,
    val escalationRecipientEmail: String = "",
    val timezone: String = DEFAULT_TIMEZONE,
    val isEnabled: Boolean = true,
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    companion object {
        const val DEFAULT_TIMEZONE = "Asia/Karachi"
        const val MAX_REMINDERS = 24
    }
}

@Keep
@IgnoreExtraProperties
data class DeadlineSettlementLog(
    @DocumentId val id: String = "",
    val dateIso: String = "",
    val classId: String = "",
    val className: String = "All Classes",
    val originalDeadline: String = "09:00",
    val revisedDeadline: String = "09:30",
    val sessionClosed: Boolean = false,
    val reason: String = "",
    val changedBy: String = "",
    val changedByEmail: String = "",
    val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AbsenceInquiry(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val absentDateIso: String = "",
    val status: String = AbsenceInquiryStatus.PENDING.storageValue,
    val absenceReason: String = "",
    val parentContacted: Boolean = false,
    val followUpNotes: String = "",
    val inquiryDateIso: String = "",
    val staffMember: String = "",
    val staffEmail: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val statusEnum: AbsenceInquiryStatus get() = AbsenceInquiryStatus.fromStorage(status)
}

@Keep
@IgnoreExtraProperties
data class FeeReminderConfig(
    @DocumentId val id: String = "fee_reminders",
    val isEnabled: Boolean = true,
    val daysBeforeDue: List<Int> = listOf(3, 1),
    val daysAfterDue: List<Int> = listOf(1, 3, 7, 14),
    val notifyRoles: List<String> = listOf("fee_staff", "admin"),
    val recipientEmails: List<String> = emptyList(),
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VaultFolder(
    @DocumentId val id: String = "",
    val name: String = "",
    val parentFolderId: String = "",
    val classId: String = "",
    val className: String = "",
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DocumentAuditLog(
    @DocumentId val id: String = "",
    val documentId: String = "",
    val fileName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val action: String = "VIEW", // UPLOAD | VIEW | DOWNLOAD | RENAME | MOVE | DELETE | MIGRATE
    val actorEmail: String = "",
    val actorRole: String = "admin",
    val details: String = "",
    val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StorageQuotaConfig(
    @DocumentId val id: String = "storage_quota",
    val quotaBytes: Long = 5L * 1024L * 1024L * 1024L, // 5 GB default (private Firebase Storage)
    val warn80Enabled: Boolean = true,
    val warn90Enabled: Boolean = true,
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null,
)

data class ClassAttendanceStatusSummary(
    val classId: String,
    val className: String,
    val totalStudents: Int,
    val markedCount: Int,
    val presentCount: Int,
    val absentCount: Int,
    val leaveCount: Int,
    val isFinalized: Boolean,
    val teacherName: String = "",
)

data class DailyAttendanceDigest(
    val dateIso: String,
    val totalClasses: Int,
    val markedClasses: Int,
    val unmarkedClasses: Int,
    val totalPresent: Int,
    val totalAbsent: Int,
    val totalLeave: Int,
    val pendingInquiries: Int,
    val classSummaries: List<ClassAttendanceStatusSummary>,
)

data class FeeFollowUpItem(
    val fee: FeeRecord,
    val outstandingBalance: Double,
    val overdueDays: Int,
    val isOverdue: Boolean,
    val isDueSoon: Boolean,
)

data class StorageVaultAnalytics(
    val totalUsedBytes: Long,
    val quotaBytes: Long,
    val remainingBytes: Long,
    val usagePercent: Float,
    val totalDocuments: Int,
    val totalFolders: Int,
    val warningLevel: String, // OK | WARN_80 | WARN_90
    val legacyDriveCount: Int,
    val usageByCategory: List<Pair<String, Long>>,
    val usageByClass: List<Pair<String, Long>>,
    val largestDocuments: List<StudentDocument>,
    val recentDocuments: List<StudentDocument>,
)

/**
 * Pure Kotlin deterministic automation engine for:
 * - Attendance deadline checking & unmarked class alerts (NEVER auto-marks students!)
 * - Next-day absentee report generation strictly from finalized records
 * - Fee due / overdue calculation with partial payment & zero-balance stop rule
 * - JMB Document Vault storage quota analytics & 80%/90% warnings
 */
object SmartAutomationEngine {

    fun nowIsoDate(timezoneId: String = AttendanceReminderSchedule.DEFAULT_TIMEZONE): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = runCatching { TimeZone.getTimeZone(timezoneId) }.getOrDefault(TimeZone.getDefault())
        return fmt.format(Date())
    }

    fun nowTimeHHmm(timezoneId: String = AttendanceReminderSchedule.DEFAULT_TIMEZONE): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        fmt.timeZone = runCatching { TimeZone.getTimeZone(timezoneId) }.getOrDefault(TimeZone.getDefault())
        return fmt.format(Date())
    }

    fun shiftDateIso(dateIso: String, daysDelta: Int): String {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = fmt.parse(dateIso) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.DAY_OF_MONTH, daysDelta)
            }
            fmt.format(cal.time)
        } catch (_: Exception) {
            dateIso
        }
    }

    fun dayOfWeekShort(dateIso: String): String {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = fmt.parse(dateIso) ?: Date()
            SimpleDateFormat("EEE", Locale.US).format(parsed)
        } catch (_: Exception) {
            "Mon"
        }
    }

    fun parseTimeMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun isWorkingDay(schedule: AttendanceReminderSchedule, dateIso: String): Boolean {
        if (dateIso in schedule.holidays) return false
        val day = dayOfWeekShort(dateIso)
        return schedule.workingDays.isEmpty() || schedule.workingDays.any { it.equals(day, ignoreCase = true) }
    }

    /**
     * Computes effective active deadline in HH:mm considering any settlement extensions for [dateIso]/[classId].
     * Also returns whether an authorized admin explicitly closed the attendance session.
     */
    fun resolveEffectiveDeadline(
        schedule: AttendanceReminderSchedule,
        settlements: List<DeadlineSettlementLog>,
        dateIso: String,
        classId: String,
    ): Pair<String, Boolean> {
        val matching = settlements
            .filter {
                it.dateIso == dateIso &&
                    (it.classId.isBlank() || it.classId == classId)
            }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        val latest = matching.firstOrNull() ?: return schedule.deadlineTime to false
        return (latest.revisedDeadline.ifBlank { schedule.deadlineTime }) to latest.sessionClosed
    }

    fun computeDailyDigest(
        dateIso: String,
        classes: List<InstituteClass>,
        students: List<Student>,
        attendance: List<AttendanceRecord>,
        inquiries: List<AbsenceInquiry>,
        teachers: List<Teacher> = emptyList(),
    ): DailyAttendanceDigest {
        val deduped = AttendanceAnalyticsEngine.deduplicateRecords(attendance)
        val dayRecordsByStudent = deduped.filter { it.date == dateIso }.associateBy { it.studentId }

        val classMap = LinkedHashMap<String, String>()
        classes.forEach { cls ->
            val label = "${cls.name} ${cls.section}".trim().ifBlank { cls.name }
            classMap[cls.id.ifBlank { label }] = label
        }
        students.forEach { st ->
            val key = st.classId.ifBlank { st.className }
            if (key.isNotBlank() && !classMap.containsKey(key)) {
                classMap[key] = st.className.ifBlank { "Class" }
            }
        }

        val summaries = classMap.map { (clsKey, clsLabel) ->
            val clsStudents = students.filter {
                it.classId == clsKey || (it.classId.isBlank() && it.className.equals(clsLabel, ignoreCase = true))
            }
            val present = clsStudents.count { dayRecordsByStudent[it.id]?.status.equals("Present", ignoreCase = true) }
            val absent = clsStudents.count { dayRecordsByStudent[it.id]?.status.equals("Absent", ignoreCase = true) }
            val leave = clsStudents.count { dayRecordsByStudent[it.id]?.status.equals("Leave", ignoreCase = true) }
            val marked = present + absent + leave
            val teacher = teachers.firstOrNull { clsKey in it.assignedClasses || clsLabel in it.assignedClasses }?.name.orEmpty()
            ClassAttendanceStatusSummary(
                classId = clsKey,
                className = clsLabel,
                totalStudents = clsStudents.size,
                markedCount = marked,
                presentCount = present,
                absentCount = absent,
                leaveCount = leave,
                isFinalized = clsStudents.isNotEmpty() && marked > 0,
                teacherName = teacher,
            )
        }

        val pendingInq = inquiries.count {
            it.statusEnum == AbsenceInquiryStatus.PENDING || it.statusEnum == AbsenceInquiryStatus.CONTACTED
        }

        return DailyAttendanceDigest(
            dateIso = dateIso,
            totalClasses = summaries.size,
            markedClasses = summaries.count { it.isFinalized },
            unmarkedClasses = summaries.count { !it.isFinalized && it.totalStudents > 0 },
            totalPresent = summaries.sumOf { it.presentCount },
            totalAbsent = summaries.sumOf { it.absentCount },
            totalLeave = summaries.sumOf { it.leaveCount },
            pendingInquiries = pendingInq,
            classSummaries = summaries,
        )
    }

    /**
     * Generates idempotent unmarked attendance reminder/urgent notifications.
     * NEVER auto-marks attendance!
     */
    fun evaluateAttendanceAlerts(
        dateIso: String,
        currentTimeHHmm: String,
        schedules: List<AttendanceReminderSchedule>,
        settlements: List<DeadlineSettlementLog>,
        classes: List<InstituteClass>,
        students: List<Student>,
        attendance: List<AttendanceRecord>,
        teachers: List<Teacher> = emptyList(),
        existingDedupeKeys: Set<String> = emptySet(),
    ): List<SmartNotification> {
        val nowMins = parseTimeMinutes(currentTimeHHmm) ?: return emptyList()
        val digest = computeDailyDigest(dateIso, classes, students, attendance, emptyList(), teachers)
        val out = mutableListOf<SmartNotification>()

        val effectiveSchedules = if (schedules.isEmpty()) listOf(AttendanceReminderSchedule(id = "default")) else schedules
        effectiveSchedules.filter { it.isEnabled && isWorkingDay(it, dateIso) }.forEach { sch ->
            val targetClasses = digest.classSummaries.filter { cs ->
                cs.totalStudents > 0 && (sch.scope == "ALL" || sch.classId.isBlank() || cs.classId == sch.classId)
            }
            targetClasses.forEach { cs ->
                if (cs.isFinalized) return@forEach // Attendance submitted — stop reminders!

                val (effectiveDeadline, sessionClosed) = resolveEffectiveDeadline(sch, settlements, dateIso, cs.classId)
                if (sessionClosed) return@forEach // Authorized admin closed session — stop reminders!

                val deadlineMins = parseTimeMinutes(effectiveDeadline) ?: (9 * 60)
                val sortedReminders = sch.reminderTimes
                    .mapNotNull { t -> parseTimeMinutes(t)?.let { t to it } }
                    .sortedBy { it.second }

                // Fire latest due configured reminder slot (idempotent per slot)
                val dueSlot = sortedReminders.lastOrNull { it.second <= nowMins }
                if (dueSlot != null) {
                    val key = "att_rem_${dateIso}_${cs.classId}_${dueSlot.first}"
                    if (key !in existingDedupeKeys) {
                        val isEscalated = sch.escalationEnabled && nowMins >= deadlineMins + sch.escalationAfterMinutes
                        val isPastFinal = sortedReminders.isNotEmpty() && dueSlot.first == sortedReminders.last().first && nowMins >= dueSlot.second
                        out.add(
                            SmartNotification(
                                dedupeKey = key,
                                title = if (isPastFinal) "ATTENDANCE NOT MARKED – ${cs.className}" else "Attendance Reminder – ${cs.className}",
                                titleUrdu = if (isPastFinal) "حاضری درج نہیں ہوئی – ${cs.className}" else "حاضری کی یاد دہانی – ${cs.className}",
                                body = if (isPastFinal) {
                                    "ATTENDANCE NOT MARKED for ${cs.className} on $dateIso (Deadline: $effectiveDeadline)." +
                                        (if (isEscalated) " Escalated to head administrator." else "") +
                                        " Please complete attendance."
                                } else {
                                    "Attendance has not been marked yet for ${cs.className} on $dateIso (Deadline: $effectiveDeadline). Please complete attendance."
                                },
                                category = if (isPastFinal) NotificationCategory.ATTENDANCE_NOT_MARKED.storageValue else NotificationCategory.ATTENDANCE_DEADLINE_REMINDER.storageValue,
                                priority = if (isPastFinal || isEscalated) NotificationPriority.URGENT.storageValue else NotificationPriority.HIGH.storageValue,
                                classId = cs.classId,
                                className = cs.className,
                                dateIso = dateIso,
                                targetRole = if (isEscalated) "super_admin" else "teacher",
                                deepLinkRoute = "attendance",
                            )
                        )
                    }
                }
            }
        }
        return out
    }

    /**
     * Generates next-day absentee notifications STRICTLY for classes with finalized attendance on [previousDateIso].
     */
    fun generateYesterdayAbsenteeNotifications(
        todayDateIso: String,
        previousDateIso: String,
        classes: List<InstituteClass>,
        students: List<Student>,
        attendance: List<AttendanceRecord>,
        existingDedupeKeys: Set<String> = emptySet(),
    ): List<SmartNotification> {
        val deduped = AttendanceAnalyticsEngine.deduplicateRecords(attendance)
        val prevRecords = deduped.filter { it.date == previousDateIso }
        if (prevRecords.isEmpty()) return emptyList()

        val studentById = students.associateBy { it.id }
        val classGroups = prevRecords.groupBy { it.classId.ifBlank { it.className } }
        val out = mutableListOf<SmartNotification>()

        classGroups.forEach { (clsKey, records) ->
            // Only emit if attendance was actually recorded (finalized) for this class
            if (records.isEmpty()) return@forEach
            val absentees = records.filter { it.status.equals("Absent", ignoreCase = true) }
                .sortedWith { a, b -> ReportDataHelpers.compareRollNumbers(a.rollNumber, b.rollNumber) }
            if (absentees.isEmpty()) return@forEach

            val className = records.firstOrNull()?.className?.ifBlank {
                classes.firstOrNull { it.id == clsKey }?.let { "${it.name} ${it.section}".trim() }.orEmpty()
            }.orEmpty().ifBlank { "Class" }

            val key = "yesterday_absent_${previousDateIso}_${clsKey}"
            if (key in existingDedupeKeys) return@forEach

            val rolls = absentees.map { it.rollNumber.ifBlank { "—" } }
            val names = absentees.map { rec ->
                studentById[rec.studentId]?.name?.ifBlank { rec.studentName } ?: rec.studentName
            }
            out.add(
                SmartNotification(
                    dedupeKey = key,
                    title = "YESTERDAY'S ABSENTEES – $className",
                    titleUrdu = "کل کے غیر حاضر طلباء – $className",
                    body = "Date: $previousDateIso | Roll Numbers: ${rolls.joinToString(", ")}\n" +
                        "Students: ${names.joinToString(", ")}\n" +
                        "These students were absent yesterday. Please follow up and record the necessary inquiry.",
                    category = NotificationCategory.YESTERDAY_ABSENT.storageValue,
                    priority = NotificationPriority.HIGH.storageValue,
                    classId = clsKey,
                    className = className,
                    dateIso = previousDateIso,
                    studentIds = absentees.map { it.studentId },
                    rollNumbers = rolls,
                    targetRole = "teacher",
                    deepLinkRoute = "absence_inquiries",
                )
            )
        }
        return out
    }

    /**
     * Real fee balance accounting for partial payments & zero-balance stop rule.
     */
    fun computeFeeOutstanding(fee: FeeRecord): Double {
        val fromTotal = (fee.totalAmount - fee.paidAmount).coerceAtLeast(0.0)
        return when {
            fee.status.equals("Paid", ignoreCase = true) && fromTotal <= 0.01 -> 0.0
            fee.totalAmount > 0.0 -> fromTotal
            else -> fee.pendingAmount.coerceAtLeast(0.0)
        }
    }

    fun daysBetweenIso(fromIso: String, toIso: String): Int {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val from = fmt.parse(fromIso) ?: return 0
            val to = fmt.parse(toIso) ?: return 0
            ((to.time - from.time) / (24L * 60L * 60L * 1000L)).toInt()
        } catch (_: Exception) {
            0
        }
    }

    fun computeFeeFollowUpItems(
        fees: List<FeeRecord>,
        todayDateIso: String,
        config: FeeReminderConfig = FeeReminderConfig(),
    ): List<FeeFollowUpItem> {
        val soonThreshold = config.daysBeforeDue.maxOrNull() ?: 3
        return fees.mapNotNull { fee ->
            val bal = computeFeeOutstanding(fee)
            if (bal <= 0.01) return@mapNotNull null // NEVER classify a paid account as unpaid!
            val overdueDays = if (fee.dueDate.matches(Regex("""^\d{4}-\d{2}-\d{2}$"""))) {
                daysBetweenIso(fee.dueDate, todayDateIso)
            } else 0
            FeeFollowUpItem(
                fee = fee,
                outstandingBalance = bal,
                overdueDays = overdueDays.coerceAtLeast(0),
                isOverdue = overdueDays > 0,
                isDueSoon = overdueDays in (-soonThreshold)..0,
            )
        }.sortedWith(compareByDescending<FeeFollowUpItem> { it.isOverdue }.thenByDescending { it.overdueDays }.thenByDescending { it.outstandingBalance })
    }

    fun generateFeeReminderNotifications(
        fees: List<FeeRecord>,
        todayDateIso: String,
        config: FeeReminderConfig = FeeReminderConfig(),
        existingDedupeKeys: Set<String> = emptySet(),
    ): List<SmartNotification> {
        if (!config.isEnabled) return emptyList()
        val items = computeFeeFollowUpItems(fees, todayDateIso, config)
        val out = mutableListOf<SmartNotification>()

        val byClass = items.filter { it.isOverdue || it.isDueSoon }
            .groupBy { it.fee.classId.ifBlank { it.fee.className.ifBlank { "General" } } }

        byClass.forEach { (clsKey, list) ->
            val overdueItems = list.filter { it.isOverdue }
            val dueSoonItems = list.filter { !it.isOverdue && it.isDueSoon }
            val className = list.first().fee.className.ifBlank { "All Classes" }

            if (overdueItems.isNotEmpty()) {
                val key = "fee_overdue_${todayDateIso}_${clsKey}"
                if (key !in existingDedupeKeys) {
                    val rolls = overdueItems.map { it.fee.rollNumber.ifBlank { "—" } }.distinct()
                    val totalBal = overdueItems.sumOf { it.outstandingBalance }
                    out.add(
                        SmartNotification(
                            dedupeKey = key,
                            title = "FEE PAYMENT REMINDER – $className",
                            titleUrdu = "بقایا فیس کی یاد دہانی – $className",
                            body = "Roll Numbers: ${rolls.joinToString(", ")}\n" +
                                "${overdueItems.size} student(s) have outstanding fees totaling Rs. ${totalBal.roundToInt()} after due date. Please follow up.",
                            category = NotificationCategory.UNPAID_FEE.storageValue,
                            priority = NotificationPriority.HIGH.storageValue,
                            classId = clsKey,
                            className = className,
                            dateIso = todayDateIso,
                            studentIds = overdueItems.map { it.fee.studentId }.distinct(),
                            rollNumbers = rolls,
                            outstandingAmount = totalBal,
                            targetRole = "fee_staff",
                            deepLinkRoute = "fees",
                        )
                    )
                }
            }

            if (dueSoonItems.isNotEmpty()) {
                val key = "fee_duesoon_${todayDateIso}_${clsKey}"
                if (key !in existingDedupeKeys) {
                    val rolls = dueSoonItems.map { it.fee.rollNumber.ifBlank { "—" } }.distinct()
                    val totalBal = dueSoonItems.sumOf { it.outstandingBalance }
                    out.add(
                        SmartNotification(
                            dedupeKey = key,
                            title = "Upcoming Fee Due – $className",
                            titleUrdu = "فیس ادائیگی کی تاریخ قریب – $className",
                            body = "Roll Numbers: ${rolls.joinToString(", ")}\n" +
                                "${dueSoonItems.size} student(s) have fees due soon (Rs. ${totalBal.roundToInt()}).",
                            category = NotificationCategory.FEE_DUE_REMINDER.storageValue,
                            priority = NotificationPriority.NORMAL.storageValue,
                            classId = clsKey,
                            className = className,
                            dateIso = todayDateIso,
                            studentIds = dueSoonItems.map { it.fee.studentId }.distinct(),
                            rollNumbers = rolls,
                            outstandingAmount = totalBal,
                            targetRole = "fee_staff",
                            deepLinkRoute = "fees",
                        )
                    )
                }
            }
        }
        return out
    }

    fun computeStorageAnalytics(
        documents: List<StudentDocument>,
        folders: List<VaultFolder>,
        quotaConfig: StorageQuotaConfig = StorageQuotaConfig(),
    ): StorageVaultAnalytics {
        val totalUsed = documents.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
        val quota = quotaConfig.quotaBytes.coerceAtLeast(1L)
        val remaining = (quota - totalUsed).coerceAtLeast(0L)
        val pct = ((totalUsed.toDouble() / quota.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
        val warn = when {
            quotaConfig.warn90Enabled && pct >= 90f -> "WARN_90"
            quotaConfig.warn80Enabled && pct >= 80f -> "WARN_80"
            else -> "OK"
        }
        val byCat = documents.groupBy { it.categoryName.ifBlank { "Uncategorized" } }
            .mapValues { (_, list) -> list.sumOf { it.fileSizeBytes.coerceAtLeast(0L) } }
            .entries.sortedByDescending { it.value }
            .map { it.key to it.value }
        val byClass = documents.groupBy { it.className.ifBlank { "Unassigned" } }
            .mapValues { (_, list) -> list.sumOf { it.fileSizeBytes.coerceAtLeast(0L) } }
            .entries.sortedByDescending { it.value }
            .map { it.key to it.value }
        val largest = documents.sortedByDescending { it.fileSizeBytes }.take(8)
        val recent = documents.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }.take(8)
        val legacyDrive = documents.count { it.isGoogleDriveBacked }

        return StorageVaultAnalytics(
            totalUsedBytes = totalUsed,
            quotaBytes = quota,
            remainingBytes = remaining,
            usagePercent = pct,
            totalDocuments = documents.size,
            totalFolders = folders.size,
            warningLevel = warn,
            legacyDriveCount = legacyDrive,
            usageByCategory = byCat,
            usageByClass = byClass,
            largestDocuments = largest,
            recentDocuments = recent,
        )
    }
}

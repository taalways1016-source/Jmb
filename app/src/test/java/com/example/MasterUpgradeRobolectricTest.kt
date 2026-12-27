package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceReminderSchedule
import com.example.data.model.DeadlineSettlementLog
import com.example.data.model.FeeRecord
import com.example.data.model.FeeReminderConfig
import com.example.data.model.InstituteClass
import com.example.data.model.NotificationCategory
import com.example.data.model.SmartAutomationEngine
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.StorageQuotaConfig
import com.example.data.model.VaultFolder
import com.example.util.DocumentScannerProcessor
import com.example.util.ScanFilterMode
import com.example.util.ScanQuad
import com.example.util.ScannedPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [com.example.data.EidPdfDocumentShadow::class])
class MasterUpgradeRobolectricTest {

    private val cls1 = InstituteClass(id = "cls_1", name = "Class 8", section = "A")
    private val cls2 = InstituteClass(id = "cls_2", name = "Class 9", section = "A")

    private val stu1 = Student(id = "s1", name = "Ali Raza", rollNumber = "05", classId = "cls_1", className = "Class 8 A")
    private val stu2 = Student(id = "s2", name = "Usman Khan", rollNumber = "12", classId = "cls_1", className = "Class 8 A")
    private val stu3 = Student(id = "s3", name = "Bilal Ahmed", rollNumber = "03", classId = "cls_2", className = "Class 9 A")

    @Test
    fun attendanceReminder_neverAutoMarks_andStopsAfterFinalized() {
        val schedule = AttendanceReminderSchedule(
            id = "sch_1",
            scope = "ALL",
            deadlineTime = "09:00",
            reminderTimes = listOf("09:00", "09:30", "10:00", "10:30"),
            workingDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat"),
            holidays = emptyList(),
            isEnabled = true,
        )
        // Thursday 2026-12-24 at 09:45: neither class marked -> both alerted
        val alerts = SmartAutomationEngine.evaluateAttendanceAlerts(
            dateIso = "2026-12-24",
            currentTimeHHmm = "09:45",
            schedules = listOf(schedule),
            settlements = emptyList(),
            classes = listOf(cls1, cls2),
            students = listOf(stu1, stu2, stu3),
            attendance = emptyList(),
            existingDedupeKeys = emptySet(),
        )
        assertTrue(alerts.isNotEmpty())
        assertTrue(alerts.all { it.body.contains("Attendance has not been marked yet") })

        // After final configured slot (10:45): urgent ATTENDANCE NOT MARKED alert!
        val urgentAlerts = SmartAutomationEngine.evaluateAttendanceAlerts(
            dateIso = "2026-12-24",
            currentTimeHHmm = "10:45",
            schedules = listOf(schedule),
            settlements = emptyList(),
            classes = listOf(cls1, cls2),
            students = listOf(stu1, stu2, stu3),
            attendance = emptyList(),
            existingDedupeKeys = emptySet(),
        )
        assertTrue(urgentAlerts.isNotEmpty())
        assertTrue(urgentAlerts.all { it.body.contains("ATTENDANCE NOT MARKED") })

        // Deadline settlement extends deadline to 11:00 -> no urgent unmarked alert at 09:45!
        val settlement = DeadlineSettlementLog(
            id = "settle_1",
            dateIso = "2026-12-24",
            classId = "cls_1",
            className = "Class 8 A",
            originalDeadline = "09:00",
            revisedDeadline = "11:00",
            sessionClosed = false,
            reason = "Assembly extended",
        )
        val afterExtend = SmartAutomationEngine.evaluateAttendanceAlerts(
            dateIso = "2026-12-24",
            currentTimeHHmm = "09:45",
            schedules = listOf(schedule),
            settlements = listOf(settlement),
            classes = listOf(cls1),
            students = listOf(stu1, stu2),
            attendance = emptyList(),
            existingDedupeKeys = emptySet(),
        )
        assertTrue(afterExtend.none { it.categoryEnum == NotificationCategory.ATTENDANCE_NOT_MARKED })

        // Once attendance is finalized for cls_1, alerts stop completely!
        val finalizedRecords = listOf(
            AttendanceRecord(id = "r1", studentId = "s1", studentName = "Ali", rollNumber = "05", classId = "cls_1", className = "Class 8 A", date = "2026-12-24", status = "Present"),
            AttendanceRecord(id = "r2", studentId = "s2", studentName = "Usman", rollNumber = "12", classId = "cls_1", className = "Class 8 A", date = "2026-12-24", status = "Absent"),
        )
        val afterMarked = SmartAutomationEngine.evaluateAttendanceAlerts(
            dateIso = "2026-12-24",
            currentTimeHHmm = "12:00",
            schedules = listOf(schedule),
            settlements = emptyList(),
            classes = listOf(cls1),
            students = listOf(stu1, stu2),
            attendance = finalizedRecords,
            existingDedupeKeys = emptySet(),
        )
        assertTrue(afterMarked.isEmpty())
    }

    @Test
    fun yesterdayAbsentees_onlyGeneratedForFinalizedAttendance_andDeduplicated() {
        val finalizedYesterday = listOf(
            AttendanceRecord(id = "r1", studentId = "s1", studentName = "Ali Raza", rollNumber = "05", classId = "cls_1", className = "Class 8 A", date = "2026-12-24", status = "Present"),
            AttendanceRecord(id = "r2", studentId = "s2", studentName = "Usman Khan", rollNumber = "12", classId = "cls_1", className = "Class 8 A", date = "2026-12-24", status = "Absent"),
        )
        // cls_2 has NO attendance marked yesterday -> MUST NOT produce misleading absentee alert!
        val notifs = SmartAutomationEngine.generateYesterdayAbsenteeNotifications(
            todayDateIso = "2026-12-25",
            previousDateIso = "2026-12-24",
            classes = listOf(cls1, cls2),
            students = listOf(stu1, stu2, stu3),
            attendance = finalizedYesterday,
            existingDedupeKeys = emptySet(),
        )
        assertEquals(1, notifs.size)
        assertEquals("cls_1", notifs.first().classId)
        assertTrue(notifs.first().rollNumbers.contains("12"))
        assertFalse(notifs.first().rollNumbers.contains("05"))

        // Duplicate prevention: re-running with same dedupeKey produces 0 new notifications
        val duplicateCheck = SmartAutomationEngine.generateYesterdayAbsenteeNotifications(
            todayDateIso = "2026-12-25",
            previousDateIso = "2026-12-24",
            classes = listOf(cls1, cls2),
            students = listOf(stu1, stu2, stu3),
            attendance = finalizedYesterday,
            existingDedupeKeys = notifs.map { it.dedupeKey }.toSet(),
        )
        assertTrue(duplicateCheck.isEmpty())
    }

    @Test
    fun feeReminders_respectPartialPayments_andStopAtZeroBalance() {
        val paidFee = FeeRecord(
            id = "f_paid", studentId = "s1", studentName = "Ali Raza", rollNumber = "05",
            classId = "cls_1", className = "Class 8 A", totalAmount = 2000.0, paidAmount = 2000.0,
            pendingAmount = 0.0, status = "Paid", dueDate = "2026-12-20",
        )
        val partialOverdue = FeeRecord(
            id = "f_part", studentId = "s2", studentName = "Usman Khan", rollNumber = "12",
            classId = "cls_1", className = "Class 8 A", totalAmount = 2000.0, paidAmount = 750.0,
            pendingAmount = 1250.0, status = "Partial", dueDate = "2026-12-20",
        )
        val config = FeeReminderConfig(isEnabled = true, daysBeforeDue = listOf(3, 1), daysAfterDue = listOf(1, 3, 7))

        assertEquals(0.0, SmartAutomationEngine.computeFeeOutstanding(paidFee), 0.001)
        assertEquals(1250.0, SmartAutomationEngine.computeFeeOutstanding(partialOverdue), 0.001)

        val followUps = SmartAutomationEngine.computeFeeFollowUpItems(listOf(paidFee, partialOverdue), "2026-12-24")
        assertEquals(1, followUps.size)
        assertEquals("f_part", followUps.first().fee.id)
        assertTrue(followUps.first().isOverdue)

        val notifs = SmartAutomationEngine.generateFeeReminderNotifications(
            fees = listOf(paidFee, partialOverdue),
            todayDateIso = "2026-12-24",
            config = config,
            existingDedupeKeys = emptySet(),
        )
        assertTrue(notifs.isNotEmpty())
        assertFalse(notifs.any { it.studentIds.contains("s1") })
        assertTrue(notifs.any { it.studentIds.contains("s2") })
    }

    @Test
    fun storageAnalytics_detects80And90Warnings_andExcelMimeTypes() {
        val quota = StorageQuotaConfig(quotaBytes = 1000L, warn80Enabled = true, warn90Enabled = true)
        val docs85 = listOf(
            StudentDocument(id = "d1", fileName = "sheet.xlsx", mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", fileSizeBytes = 850L, storageMode = StudentDocument.STORAGE_FIREBASE, categoryName = "Fees", className = "Class 8 A"),
        )
        val a85 = SmartAutomationEngine.computeStorageAnalytics(docs85, listOf(VaultFolder(id = "vf1", name = "Reports")), quota)
        assertEquals("WARN_80", a85.warningLevel)
        assertEquals(150L, a85.remainingBytes)
        assertEquals(1, a85.totalFolders)

        val docs95 = docs85 + StudentDocument(id = "d2", fileName = "legacy.pdf", fileSizeBytes = 100L, storageMode = StudentDocument.STORAGE_GOOGLE_DRIVE, categoryName = "B-Form", className = "Class 8 A")
        val a95 = SmartAutomationEngine.computeStorageAnalytics(docs95, emptyList(), quota)
        assertEquals("WARN_90", a95.warningLevel)
        assertEquals(1, a95.legacyDriveCount)

        assertTrue(StudentDocumentDefaults.isAllowedFile("fees.xls", "application/vnd.ms-excel"))
        assertTrue(StudentDocumentDefaults.isAllowedFile("fees.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        assertEquals(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            StudentDocumentDefaults.normalizeMimeType("fees.xlsx", "application/octet-stream")
        )
        assertEquals("xlsx", StudentDocumentDefaults.extensionForMime("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
    }

    @Test
    fun documentScanner_edgeDetection_perspectiveCrop_filters_andMultiPagePdf() {
        val bmp = Bitmap.createBitmap(240, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.DKGRAY)
        val paint = android.graphics.Paint().apply { color = Color.WHITE }
        canvas.drawRect(30f, 40f, 210f, 280f, paint)

        val quad = DocumentScannerProcessor.detectDocumentEdges(bmp)
        assertNotNull(quad)

        val cropped = DocumentScannerProcessor.applyPerspectiveCrop(bmp, ScanQuad())
        assertTrue(cropped.width > 0 && cropped.height > 0)

        val enhanced = DocumentScannerProcessor.applyFilterAndTone(cropped, ScanFilterMode.COLOR_ENHANCE, 0.1f, 1.2f)
        val gray = DocumentScannerProcessor.applyFilterAndTone(cropped, ScanFilterMode.GRAYSCALE, 0f, 1f)
        val bw = DocumentScannerProcessor.applyFilterAndTone(cropped, ScanFilterMode.BLACK_AND_WHITE, 0f, 1f)
        assertEquals(cropped.width, enhanced.width)
        assertEquals(cropped.width, gray.width)
        assertEquals(cropped.width, bw.width)

        val pdfBytes = DocumentScannerProcessor.buildMultiPagePdf(listOf(enhanced, bw)).getOrThrow()
        assertTrue(pdfBytes.isNotEmpty())
        val pdfText = String(pdfBytes)
        assertTrue("Expected %PDF header", pdfText.startsWith("%PDF"))
        assertTrue("Expected 2 pages written", pdfText.contains("(2 pages)"))
    }
}

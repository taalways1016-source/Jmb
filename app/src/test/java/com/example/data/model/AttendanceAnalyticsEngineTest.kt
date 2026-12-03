package com.example.data.model

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceAnalyticsEngineTest {

    private fun makeStudent(
        id: String = "stu_1",
        name: String = "Muhammad Ali",
        roll: String = "JMB-101",
        className: String = "Class 10",
        admissionDate: String = "2026-12-01",
        isActive: Boolean = true,
    ) = Student(
        id = id,
        studentUid = "uid_$id",
        name = name,
        fatherName = "Ahmed",
        rollNumber = roll,
        username = roll.lowercase(),
        classId = "cls_10",
        className = className,
        admissionDate = admissionDate,
        isActive = isActive
    )

    @Test
    fun `deduplicateRecords keeps newest status by updatedAt and drops invalid statuses`() {
        val raw = listOf(
            AttendanceRecord(
                id = "r_old",
                studentId = "stu_1",
                studentName = "Ali",
                rollNumber = "101",
                className = "Class 10",
                date = "2026-12-02",
                month = "2026-12",
                status = "Present",
                updatedAt = Timestamp(1_000L, 0)
            ),
            AttendanceRecord(
                id = "r_new",
                studentId = "stu_1",
                studentName = "Ali",
                rollNumber = "101",
                className = "Class 10",
                date = "2026-12-02",
                month = "2026-12",
                status = "Absent",
                updatedAt = Timestamp(2_000L, 0)
            ),
            AttendanceRecord(
                id = "r_invalid",
                studentId = "stu_1",
                studentName = "Ali",
                rollNumber = "101",
                className = "Class 10",
                date = "2026-12-03",
                month = "2026-12",
                status = "Unmarked"
            ),
            AttendanceRecord(
                id = "r_blank_date",
                studentId = "stu_1",
                studentName = "Ali",
                rollNumber = "101",
                className = "Class 10",
                date = "",
                status = "Present"
            )
        )

        val deduped = AttendanceAnalyticsEngine.deduplicateRecords(raw)
        assertEquals(1, deduped.size)
        assertEquals("Absent", deduped.first().status)
        assertEquals("2026-12-02", deduped.first().date)
    }

    @Test
    fun `partial december month computes Present 0 Absent 1 Working 2 Unmarked 1 and 0 percent`() {
        // 2026-12-01 (Tue) is unmarked, 2026-12-02 (Wed) is Absent -> workingDays=2, unmarked=1, % = 0.0
        val student = makeStudent(admissionDate = "2026-12-01")
        val records = listOf(
            AttendanceRecord(
                id = "d1",
                studentId = student.id,
                studentUid = student.studentUid,
                studentName = student.name,
                rollNumber = student.rollNumber,
                className = student.className,
                date = "2026-12-02",
                month = "2026-12",
                status = "Absent"
            )
        )

        val analytics = AttendanceAnalyticsEngine.computeStudentAnalytics(
            student = student,
            rawRecords = records,
            filter = AttendanceFilter(month = "2026-12"),
            todayDate = "2026-12-02"
        )

        assertEquals(2, analytics.filteredStats.workingDays)
        assertEquals(0, analytics.filteredStats.presentCount)
        assertEquals(1, analytics.filteredStats.absentCount)
        assertEquals(0, analytics.filteredStats.leaveCount)
        assertEquals(1, analytics.filteredStats.unmarkedDays)
        assertEquals(0.0, analytics.filteredStats.attendancePercentage, 0.01)
    }

    @Test
    fun `unmarked days are excluded from attendance percentage denominator`() {
        // Admission date: 2026-06-01 to 2026-12-31 has ~184 Mon-Sat working days.
        // Suppose 77 Present, 15 Absent, 6 Leave (= 98 marked) and remaining days are Unmarked.
        val student = makeStudent(admissionDate = "2026-06-01")
        val records = mutableListOf<AttendanceRecord>()
        var dayCounter = 0
        val cal = AttendanceAnalyticsEngine.parseIsoDate("2026-06-01")!!
        while (dayCounter < 98) {
            if (cal.get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.SUNDAY) {
                val d = AttendanceAnalyticsEngine.formatCalendar(cal)
                val status = when {
                    dayCounter < 77 -> "Present"
                    dayCounter < 92 -> "Absent"
                    else -> "Leave"
                }
                records += AttendanceRecord(
                    id = "rec_$dayCounter",
                    studentId = student.id,
                    studentUid = student.studentUid,
                    studentName = student.name,
                    rollNumber = student.rollNumber,
                    className = student.className,
                    date = d,
                    month = d.take(7),
                    status = status
                )
                dayCounter++
            }
            cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        }

        val analytics = AttendanceAnalyticsEngine.computeStudentAnalytics(
            student = student,
            rawRecords = records,
            filter = AttendanceFilter(),
            todayDate = "2026-12-31"
        )

        assertEquals(77, analytics.overallStats.presentCount)
        assertEquals(15, analytics.overallStats.absentCount)
        assertEquals(6, analytics.overallStats.leaveCount)
        assertEquals(98, analytics.overallStats.markedDays)
        assertTrue(analytics.overallStats.unmarkedDays > 0)
        // Denominator is markedDays (98), NOT total workingDays including unmarked!
        val expectedPct = (77.0 * 100.0) / 98.0
        assertEquals(expectedPct, analytics.overallStats.attendancePercentage, 0.01)
    }

    @Test
    fun `empty records returns zero percentage and never fabricates present`() {
        val student = makeStudent(admissionDate = "")
        val analytics = AttendanceAnalyticsEngine.computeStudentAnalytics(
            student = student,
            rawRecords = emptyList(),
            todayDate = "2026-12-10"
        )
        assertEquals(0, analytics.overallStats.presentCount)
        assertEquals(0, analytics.overallStats.absentCount)
        assertEquals(0, analytics.overallStats.leaveCount)
        assertEquals(0, analytics.overallStats.markedDays)
        assertEquals(0.0, analytics.overallStats.attendancePercentage, 0.001)
    }

    @Test
    fun `working days skip Sundays unless attendance was explicitly marked on Sunday`() {
        // Dec 6, 2026 is Sunday; Dec 1..Dec 7 2026 has 6 Mon-Sat working days + 1 Sunday
        assertEquals(
            6,
            AttendanceAnalyticsEngine.countWorkingDays("2026-12-01", "2026-12-07")
        )
        assertEquals(
            7,
            AttendanceAnalyticsEngine.countWorkingDays(
                "2026-12-01",
                "2026-12-07",
                markedDates = setOf("2026-12-06")
            )
        )
    }

    @Test
    fun `institute analytics computes class comparisons and flags low attendance under 75 percent`() {
        val s1 = makeStudent(id = "s1", name = "Zaid", roll = "101", className = "Class A", admissionDate = "2026-11-02")
        val s2 = makeStudent(id = "s2", name = "Bilal", roll = "102", className = "Class B", admissionDate = "2026-11-02")
        val records = listOf(
            // s1: 3 Present, 1 Absent -> 75% (not < 75%)
            AttendanceRecord(id = "1", studentId = "s1", className = "Class A", date = "2026-11-02", month = "2026-11", status = "Present"),
            AttendanceRecord(id = "2", studentId = "s1", className = "Class A", date = "2026-11-03", month = "2026-11", status = "Present"),
            AttendanceRecord(id = "3", studentId = "s1", className = "Class A", date = "2026-11-04", month = "2026-11", status = "Present"),
            AttendanceRecord(id = "4", studentId = "s1", className = "Class A", date = "2026-11-05", month = "2026-11", status = "Absent"),
            // s2: 1 Present, 3 Absent -> 25% (low attendance!)
            AttendanceRecord(id = "5", studentId = "s2", className = "Class B", date = "2026-11-02", month = "2026-11", status = "Present"),
            AttendanceRecord(id = "6", studentId = "s2", className = "Class B", date = "2026-11-03", month = "2026-11", status = "Absent"),
            AttendanceRecord(id = "7", studentId = "s2", className = "Class B", date = "2026-11-04", month = "2026-11", status = "Absent"),
            AttendanceRecord(id = "8", studentId = "s2", className = "Class B", date = "2026-11-05", month = "2026-11", status = "Absent"),
        )

        val institute = AttendanceAnalyticsEngine.computeInstituteAnalytics(
            students = listOf(s1, s2),
            rawRecords = records,
            filter = AttendanceFilter(month = "2026-11"),
            todayDate = "2026-11-05"
        )

        assertEquals(2, institute.classComparisons.size)
        assertEquals("Class A", institute.classComparisons.first().className)
        assertEquals(75.0, institute.classComparisons.first().stats.attendancePercentage, 0.01)
        assertEquals(1, institute.lowAttendanceStudents.size)
        assertEquals("s2", institute.lowAttendanceStudents.first().student.id)
        assertFalse(institute.studentSummaries.first { it.student.id == "s1" }.isLowAttendance)
        assertEquals(50.0, institute.filteredStats.attendancePercentage, 0.01)

        // Filter by Class B only
        val classBOnly = AttendanceAnalyticsEngine.computeInstituteAnalytics(
            students = listOf(s1, s2),
            rawRecords = records,
            filter = AttendanceFilter(month = "2026-11", className = "Class B"),
            todayDate = "2026-11-05"
        )
        assertEquals(1, classBOnly.studentSummaries.size)
        assertEquals(25.0, classBOnly.filteredStats.attendancePercentage, 0.01)
    }
}

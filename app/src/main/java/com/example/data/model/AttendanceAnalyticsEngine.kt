package com.example.data.model

import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AttendanceFilter(
    val academicYear: String = ALL_YEARS,
    val month: String = ALL_MONTHS, // "All Months" or "YYYY-MM"
    val startDate: String = "",
    val endDate: String = "",
    val className: String = ALL_CLASSES,
) {
    companion object {
        const val ALL_YEARS = "All Years"
        const val ALL_MONTHS = "All Months"
        const val ALL_CLASSES = "All Classes"
    }
}

data class AttendanceSummaryStats(
    val workingDays: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val leaveCount: Int = 0,
    val unmarkedDays: Int = 0,
) {
    val markedDays: Int
        get() = presentCount + absentCount + leaveCount

    val attendancePercentage: Double
        get() = if (markedDays == 0) 0.0 else (presentCount * 100.0) / markedDays

    val absentPercentage: Double
        get() = if (markedDays == 0) 0.0 else (absentCount * 100.0) / markedDays

    val leavePercentage: Double
        get() = if (markedDays == 0) 0.0 else (leaveCount * 100.0) / markedDays
}

data class DailyAttendancePoint(
    val date: String,
    val shortLabel: String,
    val presentCount: Int,
    val absentCount: Int,
    val leaveCount: Int,
    val unmarkedCount: Int,
) {
    val markedCount: Int
        get() = presentCount + absentCount + leaveCount

    val percentage: Double
        get() = if (markedCount == 0) 0.0 else (presentCount * 100.0) / markedCount
}

data class MonthlyAttendancePoint(
    val yearMonth: String,
    val shortLabel: String,
    val stats: AttendanceSummaryStats,
)

data class YearlyAttendancePoint(
    val year: String,
    val stats: AttendanceSummaryStats,
)

data class ClassAttendanceSummary(
    val className: String,
    val studentCount: Int,
    val stats: AttendanceSummaryStats,
)

data class StudentAttendanceRowSummary(
    val student: Student,
    val stats: AttendanceSummaryStats,
    val isLowAttendance: Boolean,
)

data class StudentAttendanceAnalytics(
    val student: Student,
    val filter: AttendanceFilter,
    val overallStats: AttendanceSummaryStats,
    val filteredStats: AttendanceSummaryStats,
    val selectedMonthStats: AttendanceSummaryStats,
    val selectedYearStats: AttendanceSummaryStats,
    val dailyPoints: List<DailyAttendancePoint>,
    val monthlyPoints: List<MonthlyAttendancePoint>,
    val yearlyPoints: List<YearlyAttendancePoint>,
    val filteredRecords: List<AttendanceRecord>,
    val allDeduplicatedRecords: List<AttendanceRecord>,
    val availableYears: List<String>,
    val availableMonths: List<String>,
)

data class InstituteAttendanceAnalytics(
    val filter: AttendanceFilter,
    val overallStats: AttendanceSummaryStats,
    val filteredStats: AttendanceSummaryStats,
    val todayStats: AttendanceSummaryStats,
    val dailyPoints: List<DailyAttendancePoint>,
    val monthlyPoints: List<MonthlyAttendancePoint>,
    val yearlyPoints: List<YearlyAttendancePoint>,
    val classComparisons: List<ClassAttendanceSummary>,
    val studentSummaries: List<StudentAttendanceRowSummary>,
    val lowAttendanceStudents: List<StudentAttendanceRowSummary>,
    val filteredRecords: List<AttendanceRecord>,
    val availableYears: List<String>,
    val availableMonths: List<String>,
)

object AttendanceAnalyticsEngine {

    fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun currentYearMonthString(): String =
        todayDateString().take(7)

    fun normalizeStatus(raw: String?): String? = when (raw?.trim()?.lowercase(Locale.US)) {
        "present", "p" -> "Present"
        "absent", "a" -> "Absent"
        "leave", "l" -> "Leave"
        else -> null
    }

    /**
     * Deduplicates attendance records strictly by (studentIdentity, date).
     * Records with invalid status or blank dates are dropped from marked totals so unmarked slots
     * are never fabricated as "Present" and duplicate DB writes never double-count.
     */
    fun deduplicateRecords(records: List<AttendanceRecord>): List<AttendanceRecord> {
        if (records.isEmpty()) return emptyList()
        val deduped = LinkedHashMap<Pair<String, String>, Pair<Int, AttendanceRecord>>()
        records.forEachIndexed { index, raw ->
            val cleanDate = raw.date.trim()
            val normalized = normalizeStatus(raw.status) ?: return@forEachIndexed
            if (!isValidIsoDate(cleanDate)) return@forEachIndexed

            val studentKey = raw.studentId.trim()
                .ifBlank { raw.rollNumber.trim() }
                .ifBlank { raw.id.trim() }
            if (studentKey.isBlank()) return@forEachIndexed

            val normalizedRecord = raw.copy(
                date = cleanDate,
                month = raw.month.trim().ifBlank { cleanDate.take(7) },
                status = normalized
            )
            val key = studentKey to cleanDate
            val existing = deduped[key]
            if (existing == null || isNewerRecord(normalizedRecord, index, existing.second, existing.first)) {
                deduped[key] = index to normalizedRecord
            }
        }
        return deduped.values
            .map { it.second }
            .sortedWith(compareByDescending<AttendanceRecord> { it.date }.thenBy { it.studentName })
    }

    private fun isNewerRecord(
        candidate: AttendanceRecord,
        candidateIndex: Int,
        current: AttendanceRecord,
        currentIndex: Int,
    ): Boolean {
        val candidateTs = candidate.updatedAt?.seconds ?: candidate.createdAt?.seconds ?: 0L
        val currentTs = current.updatedAt?.seconds ?: current.createdAt?.seconds ?: 0L
        return if (candidateTs != currentTs) {
            candidateTs > currentTs
        } else {
            candidateIndex > currentIndex
        }
    }

    fun isValidIsoDate(dateStr: String): Boolean {
        return parseIsoDate(dateStr) != null
    }

    fun parseIsoDate(dateStr: String): Calendar? {
        val clean = dateStr.trim()
        val match = Regex("""^(\d{4})-(\d{2})-(\d{2})$""").matchEntire(clean) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (year !in 1900..2100 || month !in 1..12 || day !in 1..31) return null
        val cal = Calendar.getInstance().apply {
            isLenient = false
            clear()
            set(year, month - 1, day)
        }
        return try {
            cal.time
            cal
        } catch (_: Exception) {
            null
        }
    }

    fun formatCalendar(cal: Calendar): String = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )

    fun isSunday(dateStr: String): Boolean {
        val cal = parseIsoDate(dateStr) ?: return false
        return cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
    }

    fun shortMonthLabel(yyyyMm: String): String {
        val parts = yyyyMm.split("-")
        val monthIdx = parts.getOrNull(1)?.toIntOrNull()?.minus(1) ?: return yyyyMm
        val names = DateFormatSymbols(Locale.US).shortMonths
        val yearShort = parts.getOrNull(0)?.takeLast(2).orEmpty()
        return if (monthIdx in 0..11) {
            if (yearShort.isNotBlank()) "${names[monthIdx]} '$yearShort" else names[monthIdx]
        } else {
            yyyyMm
        }
    }

    fun matchesAcademicYear(dateStr: String, yearFilter: String): Boolean {
        val cleanFilter = yearFilter.trim()
        if (cleanFilter.isBlank() || cleanFilter == AttendanceFilter.ALL_YEARS) return true
        val recordYear = dateStr.take(4).toIntOrNull() ?: return false
        val rangeParts = cleanFilter.split("-").mapNotNull { it.trim().toIntOrNull() }
        return when (rangeParts.size) {
            1 -> recordYear == rangeParts[0]
            2 -> recordYear in minOf(rangeParts[0], rangeParts[1])..maxOf(rangeParts[0], rangeParts[1])
            else -> dateStr.startsWith(cleanFilter)
        }
    }

    fun filterRecords(
        dedupedRecords: List<AttendanceRecord>,
        filter: AttendanceFilter,
        allowedStudentIds: Set<String>? = null,
    ): List<AttendanceRecord> {
        val cleanStart = filter.startDate.trim().takeIf { isValidIsoDate(it) }
        val cleanEnd = filter.endDate.trim().takeIf { isValidIsoDate(it) }
        val cleanMonth = filter.month.trim()
        val hasMonth = cleanMonth.isNotBlank() && cleanMonth != AttendanceFilter.ALL_MONTHS
        val hasClass = filter.className.isNotBlank() && filter.className != AttendanceFilter.ALL_CLASSES

        return dedupedRecords.filter { rec ->
            val matchStudent = allowedStudentIds == null || rec.studentId in allowedStudentIds
            val matchClass = !hasClass || rec.className.equals(filter.className, ignoreCase = true)
            val matchYear = matchesAcademicYear(rec.date, filter.academicYear)
            val matchMonth = !hasMonth || rec.month == cleanMonth || rec.date.startsWith(cleanMonth)
            val matchStart = cleanStart == null || rec.date >= cleanStart
            val matchEnd = cleanEnd == null || rec.date <= cleanEnd
            matchStudent && matchClass && matchYear && matchMonth && matchStart && matchEnd
        }
    }

    /**
     * Counts institute working days (Mon..Sat, plus any Sunday present in [markedDates]) inside [startDate..endDate].
     */
    fun countWorkingDays(
        startDate: String,
        endDate: String,
        markedDates: Set<String> = emptySet(),
    ): Int {
        val startCal = parseIsoDate(startDate) ?: return 0
        val endCal = parseIsoDate(endDate) ?: return 0
        if (startCal.after(endCal)) return 0

        var working = 0
        val cursor = startCal.clone() as Calendar
        while (!cursor.after(endCal)) {
            val dayStr = formatCalendar(cursor)
            val isSun = cursor.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            if (!isSun || dayStr in markedDates) {
                working++
            }
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        return working
    }

    private fun resolveDateWindow(
        filter: AttendanceFilter,
        records: List<AttendanceRecord>,
        admissionDate: String,
        fallbackStartDate: String?,
        todayDate: String,
    ): Pair<String, String>? {
        val validToday = if (isValidIsoDate(todayDate)) todayDate else todayDateString()
        val maxRecordDate = records.maxOfOrNull { it.date }
        val upperCap = if (maxRecordDate != null && maxRecordDate > validToday && filter.month != AttendanceFilter.ALL_MONTHS) {
            maxRecordDate
        } else {
            validToday
        }

        val cleanMonth = filter.month.trim()
        val (baseStart, baseEnd) = when {
            isValidIsoDate(filter.startDate) || isValidIsoDate(filter.endDate) -> {
                val s = filter.startDate.trim().takeIf { isValidIsoDate(it) }
                    ?: records.minOfOrNull { it.date }
                    ?: admissionDate.takeIf { isValidIsoDate(it) }
                    ?: validToday
                val e = filter.endDate.trim().takeIf { isValidIsoDate(it) } ?: upperCap
                s to minOf(e, maxOf(upperCap, records.maxOfOrNull { it.date } ?: upperCap))
            }
            cleanMonth.matches(Regex("""^\d{4}-\d{2}$""")) -> {
                val monthStart = "$cleanMonth-01"
                val cal = parseIsoDate(monthStart) ?: return null
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val monthEnd = String.format(Locale.US, "%s-%02d", cleanMonth, maxDay)
                val effectiveEnd = minOf(monthEnd, maxOf(validToday, maxRecordDate ?: validToday))
                monthStart to effectiveEnd
            }
            filter.academicYear.isNotBlank() && filter.academicYear != AttendanceFilter.ALL_YEARS -> {
                val years = filter.academicYear.split("-").mapNotNull { it.trim().toIntOrNull() }
                if (years.isEmpty()) return null
                val yStart = "${years.min()}-01-01"
                val yEnd = "${years.max()}-12-31"
                val earliest = listOfNotNull(
                    records.minOfOrNull { it.date },
                    admissionDate.takeIf { isValidIsoDate(it) },
                    fallbackStartDate?.takeIf { isValidIsoDate(it) }
                ).minOrNull()?.let { maxOf(it, yStart) } ?: yStart
                val effectiveEnd = minOf(yEnd, maxOf(validToday, maxRecordDate ?: validToday))
                earliest to effectiveEnd
            }
            else -> {
                val earliest = listOfNotNull(
                    admissionDate.takeIf { isValidIsoDate(it) },
                    records.minOfOrNull { it.date },
                    fallbackStartDate?.takeIf { isValidIsoDate(it) }
                ).minOrNull() ?: return null
                val effectiveEnd = maxOf(validToday, maxRecordDate ?: validToday)
                earliest to effectiveEnd
            }
        }

        val admissionFloor = admissionDate.trim().takeIf { isValidIsoDate(it) }
        val finalStart = if (admissionFloor != null && admissionFloor > baseStart) admissionFloor else baseStart
        if (finalStart > baseEnd) return null
        return finalStart to baseEnd
    }

    fun computeStatsForStudent(
        student: Student,
        studentRecords: List<AttendanceRecord>,
        filter: AttendanceFilter,
        fallbackStartDate: String? = null,
        todayDate: String = todayDateString(),
    ): AttendanceSummaryStats {
        val present = studentRecords.count { it.status == "Present" }
        val absent = studentRecords.count { it.status == "Absent" }
        val leave = studentRecords.count { it.status == "Leave" }
        val markedDates = studentRecords.map { it.date }.toSet()

        val window = resolveDateWindow(
            filter = filter,
            records = studentRecords,
            admissionDate = student.admissionDate,
            fallbackStartDate = fallbackStartDate,
            todayDate = todayDate
        )
        val working = if (window != null) {
            countWorkingDays(window.first, window.second, markedDates)
        } else {
            markedDates.size
        }.coerceAtLeast(markedDates.size)

        val marked = present + absent + leave
        val unmarked = (working - marked).coerceAtLeast(0)

        return AttendanceSummaryStats(
            workingDays = working,
            presentCount = present,
            absentCount = absent,
            leaveCount = leave,
            unmarkedDays = unmarked
        )
    }

    fun computeStudentAnalytics(
        student: Student,
        rawRecords: List<AttendanceRecord>,
        filter: AttendanceFilter = AttendanceFilter(),
        defaultAcademicYear: String = "",
        todayDate: String = todayDateString(),
    ): StudentAttendanceAnalytics {
        val allDeduped = deduplicateRecords(
            rawRecords.filter { rec ->
                rec.studentId == student.id ||
                    (student.studentUid.isNotBlank() && rec.studentUid == student.studentUid)
            }
        )
        val filtered = filterRecords(allDeduped, filter)

        val overallStats = computeStatsForStudent(
            student = student,
            studentRecords = allDeduped,
            filter = AttendanceFilter(),
            todayDate = todayDate
        )
        val filteredStats = computeStatsForStudent(
            student = student,
            studentRecords = filtered,
            filter = filter,
            todayDate = todayDate
        )

        val targetMonth = filter.month.takeIf { it != AttendanceFilter.ALL_MONTHS && it.matches(Regex("""^\d{4}-\d{2}$""")) }
            ?: todayDate.take(7)
        val monthFilter = AttendanceFilter(month = targetMonth)
        val selectedMonthRecords = filterRecords(allDeduped, monthFilter)
        val selectedMonthStats = computeStatsForStudent(
            student = student,
            studentRecords = selectedMonthRecords,
            filter = monthFilter,
            todayDate = todayDate
        )

        val targetYear = filter.academicYear.takeIf { it != AttendanceFilter.ALL_YEARS && it.isNotBlank() }
            ?: defaultAcademicYear.ifBlank { todayDate.take(4) }
        val yearFilter = AttendanceFilter(academicYear = targetYear)
        val selectedYearRecords = filterRecords(allDeduped, yearFilter)
        val selectedYearStats = computeStatsForStudent(
            student = student,
            studentRecords = selectedYearRecords,
            filter = yearFilter,
            todayDate = todayDate
        )

        val dailyPoints = buildDailyPoints(
            records = filtered,
            studentCount = 1,
            window = resolveDateWindow(filter, filtered, student.admissionDate, null, todayDate)
        )
        val monthlyPoints = buildMonthlyPointsForStudent(student, filtered, todayDate)
        val yearlyPoints = buildYearlyPointsForStudent(student, filtered, todayDate)

        val years = collectAvailableYears(allDeduped, defaultAcademicYear, todayDate)
        val months = collectAvailableMonths(allDeduped, filter.academicYear, todayDate)

        return StudentAttendanceAnalytics(
            student = student,
            filter = filter,
            overallStats = overallStats,
            filteredStats = filteredStats,
            selectedMonthStats = selectedMonthStats,
            selectedYearStats = selectedYearStats,
            dailyPoints = dailyPoints,
            monthlyPoints = monthlyPoints,
            yearlyPoints = yearlyPoints,
            filteredRecords = filtered,
            allDeduplicatedRecords = allDeduped,
            availableYears = years,
            availableMonths = months
        )
    }

    fun computeInstituteAnalytics(
        students: List<Student>,
        rawRecords: List<AttendanceRecord>,
        filter: AttendanceFilter = AttendanceFilter(),
        defaultAcademicYear: String = "",
        todayDate: String = todayDateString(),
    ): InstituteAttendanceAnalytics {
        val allDeduped = deduplicateRecords(rawRecords)
        val scopedStudents = students.filter { stu ->
            filter.className == AttendanceFilter.ALL_CLASSES ||
                stu.className.equals(filter.className, ignoreCase = true)
        }
        val scopedIds = scopedStudents.map { it.id }.toSet()
        val filtered = filterRecords(
            dedupedRecords = allDeduped,
            filter = filter,
            allowedStudentIds = if (scopedStudents.isNotEmpty() || filter.className != AttendanceFilter.ALL_CLASSES) scopedIds else null
        )

        val recordsByStudent = filtered.groupBy { it.studentId }
        val allByStudent = allDeduped.groupBy { it.studentId }
        val instituteStartFallback = allDeduped.minOfOrNull { it.date }
        val filteredStartFallback = filtered.minOfOrNull { it.date } ?: instituteStartFallback

        val overallStats = aggregateStudentStats(students, allByStudent, AttendanceFilter(), instituteStartFallback, todayDate, allDeduped)
        val filteredStats = aggregateStudentStats(scopedStudents, recordsByStudent, filter, filteredStartFallback, todayDate, filtered)

        val todayRecords = allDeduped.filter {
            it.date == todayDate && (scopedStudents.isEmpty() || it.studentId in scopedIds)
        }
        val activeStudents = scopedStudents.filter { it.isActive }.ifEmpty { scopedStudents }
        val todayPresent = todayRecords.count { it.status == "Present" }
        val todayAbsent = todayRecords.count { it.status == "Absent" }
        val todayLeave = todayRecords.count { it.status == "Leave" }
        val todayMarked = todayPresent + todayAbsent + todayLeave
        val todayWorking = maxOf(activeStudents.size, todayMarked)
        val todayStats = AttendanceSummaryStats(
            workingDays = todayWorking,
            presentCount = todayPresent,
            absentCount = todayAbsent,
            leaveCount = todayLeave,
            unmarkedDays = (todayWorking - todayMarked).coerceAtLeast(0)
        )

        val studentSummaries = scopedStudents.map { stu ->
            val stuRecords = recordsByStudent[stu.id].orEmpty()
            val stats = computeStatsForStudent(
                student = stu,
                studentRecords = stuRecords,
                filter = filter,
                fallbackStartDate = filteredStartFallback,
                todayDate = todayDate
            )
            StudentAttendanceRowSummary(
                student = stu,
                stats = stats,
                isLowAttendance = stats.markedDays > 0 && stats.attendancePercentage < 75.0
            )
        }.sortedWith(compareBy<StudentAttendanceRowSummary> { it.stats.attendancePercentage }.thenBy { it.student.rollNumber })

        val classComparisons = scopedStudents
            .groupBy { it.className.ifBlank { "Unassigned" } }
            .entries
            .map { (clsName, clsStudents) ->
                val clsStats = aggregateStudentStats(
                    students = clsStudents,
                    recordsByStudent = recordsByStudent,
                    filter = filter,
                    fallbackStartDate = filteredStartFallback,
                    todayDate = todayDate,
                    rawScopeRecords = filtered.filter { it.className.equals(clsName, ignoreCase = true) }
                )
                ClassAttendanceSummary(
                    className = clsName,
                    studentCount = clsStudents.size,
                    stats = clsStats
                )
            }
            .sortedByDescending { it.stats.attendancePercentage }

        val dailyPoints = buildDailyPoints(
            records = filtered,
            studentCount = scopedStudents.size.coerceAtLeast(1),
            window = resolveDateWindow(filter, filtered, "", filteredStartFallback, todayDate)
        )
        val monthlyPoints = buildMonthlyPointsForInstitute(scopedStudents, filtered, filteredStartFallback, todayDate)
        val yearlyPoints = buildYearlyPointsForInstitute(scopedStudents, filtered, filteredStartFallback, todayDate)

        val years = collectAvailableYears(allDeduped, defaultAcademicYear, todayDate)
        val months = collectAvailableMonths(allDeduped, filter.academicYear, todayDate)

        return InstituteAttendanceAnalytics(
            filter = filter,
            overallStats = overallStats,
            filteredStats = filteredStats,
            todayStats = todayStats,
            dailyPoints = dailyPoints,
            monthlyPoints = monthlyPoints,
            yearlyPoints = yearlyPoints,
            classComparisons = classComparisons,
            studentSummaries = studentSummaries,
            lowAttendanceStudents = studentSummaries.filter { it.isLowAttendance },
            filteredRecords = filtered,
            availableYears = years,
            availableMonths = months
        )
    }

    private fun aggregateStudentStats(
        students: List<Student>,
        recordsByStudent: Map<String, List<AttendanceRecord>>,
        filter: AttendanceFilter,
        fallbackStartDate: String?,
        todayDate: String,
        rawScopeRecords: List<AttendanceRecord>,
    ): AttendanceSummaryStats {
        if (students.isEmpty()) {
            val present = rawScopeRecords.count { it.status == "Present" }
            val absent = rawScopeRecords.count { it.status == "Absent" }
            val leave = rawScopeRecords.count { it.status == "Leave" }
            val marked = present + absent + leave
            return AttendanceSummaryStats(
                workingDays = marked,
                presentCount = present,
                absentCount = absent,
                leaveCount = leave,
                unmarkedDays = 0
            )
        }
        var totalWorking = 0
        var totalPresent = 0
        var totalAbsent = 0
        var totalLeave = 0
        var totalUnmarked = 0
        students.forEach { stu ->
            val st = computeStatsForStudent(
                student = stu,
                studentRecords = recordsByStudent[stu.id].orEmpty(),
                filter = filter,
                fallbackStartDate = fallbackStartDate,
                todayDate = todayDate
            )
            totalWorking += st.workingDays
            totalPresent += st.presentCount
            totalAbsent += st.absentCount
            totalLeave += st.leaveCount
            totalUnmarked += st.unmarkedDays
        }
        return AttendanceSummaryStats(
            workingDays = totalWorking,
            presentCount = totalPresent,
            absentCount = totalAbsent,
            leaveCount = totalLeave,
            unmarkedDays = totalUnmarked
        )
    }

    private fun buildDailyPoints(
        records: List<AttendanceRecord>,
        studentCount: Int,
        window: Pair<String, String>?,
    ): List<DailyAttendancePoint> {
        val byDate = records.groupBy { it.date }
        val dateKeys = if (window != null) {
            val startCal = parseIsoDate(window.first)
            val endCal = parseIsoDate(window.second)
            if (startCal != null && endCal != null && !startCal.after(endCal)) {
                val list = mutableListOf<String>()
                val cursor = startCal.clone() as Calendar
                var safety = 0
                while (!cursor.after(endCal) && safety < 400) {
                    val d = formatCalendar(cursor)
                    if (cursor.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY || d in byDate) {
                        list.add(d)
                    }
                    cursor.add(Calendar.DAY_OF_MONTH, 1)
                    safety++
                }
                if (list.size > 31) list.takeLast(31) else list
            } else {
                byDate.keys.sorted().takeLast(31)
            }
        } else {
            byDate.keys.sorted().takeLast(31)
        }

        return dateKeys.map { d ->
            val dayRecs = byDate[d].orEmpty()
            val p = dayRecs.count { it.status == "Present" }
            val a = dayRecs.count { it.status == "Absent" }
            val l = dayRecs.count { it.status == "Leave" }
            val marked = p + a + l
            val u = (studentCount - marked).coerceAtLeast(0)
            DailyAttendancePoint(
                date = d,
                shortLabel = d.takeLast(5), // MM-DD
                presentCount = p,
                absentCount = a,
                leaveCount = l,
                unmarkedCount = u
            )
        }
    }

    private fun buildMonthlyPointsForStudent(
        student: Student,
        records: List<AttendanceRecord>,
        todayDate: String,
    ): List<MonthlyAttendancePoint> {
        if (records.isEmpty()) return emptyList()
        return records.groupBy { it.month.ifBlank { it.date.take(7) } }
            .filterKeys { it.matches(Regex("""^\d{4}-\d{2}$""")) }
            .toSortedMap()
            .map { (ym, list) ->
                val stats = computeStatsForStudent(
                    student = student,
                    studentRecords = list,
                    filter = AttendanceFilter(month = ym),
                    todayDate = todayDate
                )
                MonthlyAttendancePoint(
                    yearMonth = ym,
                    shortLabel = shortMonthLabel(ym),
                    stats = stats
                )
            }
    }

    private fun buildYearlyPointsForStudent(
        student: Student,
        records: List<AttendanceRecord>,
        todayDate: String,
    ): List<YearlyAttendancePoint> {
        if (records.isEmpty()) return emptyList()
        return records.groupBy { it.date.take(4) }
            .filterKeys { it.matches(Regex("""^\d{4}$""")) }
            .toSortedMap()
            .map { (yr, list) ->
                val stats = computeStatsForStudent(
                    student = student,
                    studentRecords = list,
                    filter = AttendanceFilter(academicYear = yr),
                    todayDate = todayDate
                )
                YearlyAttendancePoint(year = yr, stats = stats)
            }
    }

    private fun buildMonthlyPointsForInstitute(
        students: List<Student>,
        records: List<AttendanceRecord>,
        fallbackStart: String?,
        todayDate: String,
    ): List<MonthlyAttendancePoint> {
        if (records.isEmpty()) return emptyList()
        return records.groupBy { it.month.ifBlank { it.date.take(7) } }
            .filterKeys { it.matches(Regex("""^\d{4}-\d{2}$""")) }
            .toSortedMap()
            .map { (ym, list) ->
                val byStu = list.groupBy { it.studentId }
                val stats = aggregateStudentStats(
                    students = students,
                    recordsByStudent = byStu,
                    filter = AttendanceFilter(month = ym),
                    fallbackStartDate = fallbackStart,
                    todayDate = todayDate,
                    rawScopeRecords = list
                )
                MonthlyAttendancePoint(
                    yearMonth = ym,
                    shortLabel = shortMonthLabel(ym),
                    stats = stats
                )
            }
    }

    private fun buildYearlyPointsForInstitute(
        students: List<Student>,
        records: List<AttendanceRecord>,
        fallbackStart: String?,
        todayDate: String,
    ): List<YearlyAttendancePoint> {
        if (records.isEmpty()) return emptyList()
        return records.groupBy { it.date.take(4) }
            .filterKeys { it.matches(Regex("""^\d{4}$""")) }
            .toSortedMap()
            .map { (yr, list) ->
                val byStu = list.groupBy { it.studentId }
                val stats = aggregateStudentStats(
                    students = students,
                    recordsByStudent = byStu,
                    filter = AttendanceFilter(academicYear = yr),
                    fallbackStartDate = fallbackStart,
                    todayDate = todayDate,
                    rawScopeRecords = list
                )
                YearlyAttendancePoint(year = yr, stats = stats)
            }
    }

    private fun collectAvailableYears(
        records: List<AttendanceRecord>,
        defaultAcademicYear: String,
        todayDate: String,
    ): List<String> {
        val set = linkedSetOf(AttendanceFilter.ALL_YEARS)
        if (defaultAcademicYear.isNotBlank()) set.add(defaultAcademicYear.trim())
        val recordYears = records.mapNotNull { it.date.take(4).takeIf { y -> y.matches(Regex("""^\d{4}$""")) } }
            .toSortedSet(compareByDescending { it })
        set.addAll(recordYears)
        val curYear = todayDate.take(4)
        if (curYear.matches(Regex("""^\d{4}$"""))) set.add(curYear)
        return set.toList()
    }

    private fun collectAvailableMonths(
        records: List<AttendanceRecord>,
        yearFilter: String,
        todayDate: String,
    ): List<String> {
        val set = linkedSetOf(AttendanceFilter.ALL_MONTHS)
        val recMonths = records
            .filter { matchesAcademicYear(it.date, yearFilter) }
            .mapNotNull { rec ->
                rec.month.ifBlank { rec.date.take(7) }.takeIf { it.matches(Regex("""^\d{4}-\d{2}$""")) }
            }
            .toSortedSet(compareByDescending { it })
        set.addAll(recMonths)
        val curYm = todayDate.take(7)
        if (matchesAcademicYear(todayDate, yearFilter) && curYm.matches(Regex("""^\d{4}-\d{2}$"""))) {
            set.add(curYm)
        }
        return set.toList()
    }
}

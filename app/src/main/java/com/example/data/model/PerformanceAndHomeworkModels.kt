package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class HomeworkStatus(
    val labelEn: String,
    val labelUrdu: String,
    val defaultScore: Double,
) {
    COMPLETE("Complete", "کر لیا ہے", 100.0),
    PARTIAL("Partial", "تھوڑا کیا ہے", 50.0),
    NOT_DONE("Not Done", "نہیں کیا ہے", 0.0);

    companion object {
        fun fromStorage(rawStatus: String?, legacyIsCompleted: Boolean = false): HomeworkStatus {
            val normalized = rawStatus?.trim()?.uppercase(Locale.ROOT)
            return when (normalized) {
                "COMPLETE", "COMPLETED", "DONE" -> COMPLETE
                "PARTIAL", "PARTIALLY_DONE", "IN_PROGRESS" -> PARTIAL
                "NOT_DONE", "INCOMPLETE", "PENDING", "MISSING" -> NOT_DONE
                else -> if (legacyIsCompleted) COMPLETE else NOT_DONE
            }
        }
    }
}

enum class RatingStatus(val label: String, val urduLabel: String, val weight: Int) {
    GOOD("Good", "بہترین", 100),
    NORMAL("Normal", "مناسب", 70),
    BAD("Needs Improvement", "توجہ طلب", 40);

    companion object {
        fun fromStorage(raw: String?): RatingStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: GOOD
    }
}

@IgnoreExtraProperties
data class HomeworkAssignment(
    @DocumentId val id: String = UUID.randomUUID().toString(),
    val classId: String = "",
    val className: String = "",
    val subjectName: String = "",
    val title: String = "",
    val details: String = "",
    val assignedDateIso: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val dueDateIso: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class DailyHomeworkRecord(
    @DocumentId val id: String = UUID.randomUUID().toString(),
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val subjectName: String = "",
    val assignmentId: String = "",
    val dateIso: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val status: HomeworkStatus = HomeworkStatus.NOT_DONE,
    val isCompleted: Boolean = (status == HomeworkStatus.COMPLETE),
    val teacherNotes: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val effectiveStatus: HomeworkStatus
        get() = if (status == HomeworkStatus.NOT_DONE && isCompleted) HomeworkStatus.COMPLETE else status
}

@IgnoreExtraProperties
data class StudentBehaviourRecord(
    @DocumentId val id: String = UUID.randomUUID().toString(),
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val dateIso: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val rating: RatingStatus = RatingStatus.GOOD,
    val note: String = "",
    val teacherName: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class StudentCleanlinessRecord(
    @DocumentId val id: String = UUID.randomUUID().toString(),
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val dateIso: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val rating: RatingStatus = RatingStatus.GOOD,
    val note: String = "",
    val teacherName: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class UrduAwardListEntry(
    val studentId: String = "",
    val studentNameUrdu: String = "",
    val fatherNameUrdu: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val maxMarks: Double = 100.0,
    val obtainedMarks: Double = 0.0,
    val grade: String = "—",
    val positionRank: Int = 0,
    val positionLabel: String = "—",
    val hasResult: Boolean = true,
    val remarksUrdu: String = "",
) {
    val percentage: Double get() = if (maxMarks > 0.0) (obtainedMarks / maxMarks) * 100.0 else 0.0
}

@IgnoreExtraProperties
data class UrduAwardList(
    @DocumentId val id: String = UUID.randomUUID().toString(),
    val jamiahNameUrdu: String = "جامعہ محمدیہ بدریہ",
    val examTitleUrdu: String = "سالانہ امتحان 2026ء",
    val className: String = "",
    val subjectNameUrdu: String = "",
    val academicSession: String = "2026-2027",
    val examinerName: String = "",
    val issueDateIso: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val entries: List<UrduAwardListEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class MonthlySubjectMarkRow(
    val subjectName: String,
    val obtainedMarks: Double?,
    val totalMarks: Double?,
) {
    val percentage: Double?
        get() = if (obtainedMarks != null && totalMarks != null && totalMarks > 0.0) {
            (obtainedMarks / totalMarks) * 100.0
        } else null
}

data class MonthlyStudentCardData(
    val studentId: String,
    val studentName: String,
    val fatherName: String,
    val rollNumber: String,
    val classId: String,
    val className: String,
    val photoBase64: String,
    val attendancePercent: Double?,
    val cleanlinessPercent: Double?,
    val behaviourPercent: Double?,
    val homeworkPercent: Double?,
    val subjectRows: List<MonthlySubjectMarkRow>,
    val totalObtained: Double,
    val totalMax: Double,
    val overallPercent: Double?,
    val overallGrade: String,
)

data class CombinedMonthlyReportData(
    val jamiahNameUrdu: String = "جامعہ محمدیہ بدریہ",
    val jamiahNameEnglish: String = "Jamiah Muhammadia Badaria",
    val monthYear: String,
    val academicYear: String,
    val cards: List<MonthlyStudentCardData>,
)

data class MonthlyPerformanceSummary(
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val monthYear: String = "",
    val attendancePercentage: Double = 0.0,
    val homeworkCompletionRate: Double = 0.0,
    val behaviourScorePercent: Double = 0.0,
    val cleanlinessScorePercent: Double = 0.0,
    val examAveragePercent: Double = 0.0,
    val overallScorePercent: Double = 0.0,
    val overallGrade: String = "—",
    val teacherRemarksUrdu: String = "",
)

@IgnoreExtraProperties
data class RewardScoringConfig(
    val examWeight: Double = 40.0,
    val homeworkWeight: Double = 20.0,
    val behaviourWeight: Double = 20.0,
    val cleanlinessWeight: Double = 20.0,
    val partialHomeworkScorePercent: Double = 50.0,
    val goodRatingPercent: Double = 100.0,
    val normalRatingPercent: Double = 70.0,
    val badRatingPercent: Double = 40.0,
    val behaviourCriteria: List<String> = listOf("ادب و احترام", "نظم و ضبط", "وقت کی پابندی", "اساتذہ کی اطاعت"),
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val totalWeight: Double get() = examWeight + homeworkWeight + behaviourWeight + cleanlinessWeight

    fun homeworkScoreFor(status: HomeworkStatus): Double = when (status) {
        HomeworkStatus.COMPLETE -> 100.0
        HomeworkStatus.PARTIAL -> partialHomeworkScorePercent.coerceIn(0.0, 100.0)
        HomeworkStatus.NOT_DONE -> 0.0
    }

    fun conductScoreFor(rating: RatingStatus): Double = when (rating) {
        RatingStatus.GOOD -> goodRatingPercent.coerceIn(0.0, 100.0)
        RatingStatus.NORMAL -> normalRatingPercent.coerceIn(0.0, 100.0)
        RatingStatus.BAD -> badRatingPercent.coerceIn(0.0, 100.0)
    }
}

data class RewardListEntrySnapshot(
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val examPercent: Double? = null,
    val homeworkPercent: Double? = null,
    val behaviourPercent: Double? = null,
    val cleanlinessPercent: Double? = null,
    val weightedScore: Double? = null,
    val rank: Int = 0,
    val positionLabel: String = "—",
    val contributingCategories: Int = 0,
)

@IgnoreExtraProperties
data class SavedRewardListRecord(
    @DocumentId val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val periodLabel: String = "",
    val classId: String = "",
    val className: String = "",
    val academicSession: String = "2026-2027",
    val examWeight: Double = 40.0,
    val homeworkWeight: Double = 20.0,
    val behaviourWeight: Double = 20.0,
    val cleanlinessWeight: Double = 20.0,
    val partialHomeworkScorePercent: Double = 50.0,
    val entries: List<RewardListEntrySnapshot> = emptyList(),
    val isPublished: Boolean = false,
    val generatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

/**
 * Shared real-data helper for sorting roll numbers naturally (1, 2, 10 instead of 1, 10, 2),
 * transparent 3-status homework & configurable conduct scoring, and tied competition ranking.
 */
object ReportDataHelpers {
    private val digitsRegex = Regex("\\d+")

    fun compareRollNumbers(a: String, b: String): Int {
        val aTrim = a.trim()
        val bTrim = b.trim()
        val aNum = digitsRegex.find(aTrim)?.value?.toLongOrNull()
        val bNum = digitsRegex.find(bTrim)?.value?.toLongOrNull()
        if (aNum != null && bNum != null && aNum != bNum) {
            return aNum.compareTo(bNum)
        }
        return aTrim.compareTo(bTrim, ignoreCase = true)
    }

    fun formatPositionUrdu(rank: Int): String = when (rank) {
        1 -> "اول (1st)"
        2 -> "دوم (2nd)"
        3 -> "سوم (3rd)"
        in 4..Int.MAX_VALUE -> "${rank}th"
        else -> "—"
    }

    fun computeHomeworkPercent(
        records: List<DailyHomeworkRecord>,
        scoringConfig: RewardScoringConfig = RewardScoringConfig(),
    ): Double? {
        if (records.isEmpty()) return null
        return records.map { scoringConfig.homeworkScoreFor(it.effectiveStatus) }.average()
    }

    fun computeConductPercent(
        ratings: List<RatingStatus>,
        scoringConfig: RewardScoringConfig = RewardScoringConfig(),
    ): Double? {
        if (ratings.isEmpty()) return null
        return ratings.map { scoringConfig.conductScoreFor(it) }.average()
    }

    fun assignTiedPositions(entries: List<UrduAwardListEntry>): List<UrduAwardListEntry> {
        val scored = entries.filter { it.hasResult && it.maxMarks > 0.0 }
            .sortedWith(compareByDescending<UrduAwardListEntry> { it.percentage }.thenByDescending { it.obtainedMarks })
        val rankByStudentKey = mutableMapOf<String, Int>()
        var lastPct: Double? = null
        var lastRank = 0
        scored.forEachIndexed { idx, item ->
            val roundedPct = kotlin.math.round(item.percentage * 100.0) / 100.0
            val rank = if (lastPct != null && roundedPct == lastPct) lastRank else idx + 1
            lastPct = roundedPct
            lastRank = rank
            val key = item.studentId.ifBlank { "${item.className}:${item.rollNumber}:${item.studentNameUrdu}" }
            rankByStudentKey[key] = rank
        }
        return entries.map { item ->
            val key = item.studentId.ifBlank { "${item.className}:${item.rollNumber}:${item.studentNameUrdu}" }
            val rank = rankByStudentKey[key] ?: 0
            item.copy(
                positionRank = rank,
                positionLabel = formatPositionUrdu(rank)
            )
        }
    }

    /**
     * Transparent, configurable weighted reward ranking using ONLY recorded real data.
     * Categories without records for a student are excluded rather than fabricated as 0% or 100%;
     * weights of available categories are renormalized proportionally.
     */
    fun computeRewardRankings(
        students: List<Student>,
        classes: List<InstituteClass>,
        results: List<ExamResult>,
        homeworkRecords: List<DailyHomeworkRecord>,
        behaviourRecords: List<StudentBehaviourRecord>,
        cleanlinessRecords: List<StudentCleanlinessRecord>,
        scoringConfig: RewardScoringConfig = RewardScoringConfig(),
        monthPrefixIso: String = "",
    ): List<RewardListEntrySnapshot> {
        val classMap = classes.associateBy { it.id }
        val hwByStudent = homeworkRecords
            .filter { monthPrefixIso.isBlank() || it.dateIso.startsWith(monthPrefixIso) }
            .groupBy { it.studentId }
        val behByStudent = behaviourRecords
            .filter { monthPrefixIso.isBlank() || it.dateIso.startsWith(monthPrefixIso) }
            .groupBy { it.studentId }
        val clnByStudent = cleanlinessRecords
            .filter { monthPrefixIso.isBlank() || it.dateIso.startsWith(monthPrefixIso) }
            .groupBy { it.studentId }
        val resByStudent = ResultValidationEngine.filterEligibleResults(results).groupBy { it.studentId }

        val raw = students.map { st ->
            val clsObj = classMap[st.classId]
            val resolvedClassName = clsObj?.urduName?.ifBlank { clsObj.name } ?: st.className.ifBlank { "—" }

            val latestRes = resByStudent[st.id].orEmpty()
                .maxByOrNull { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            val examPct = latestRes?.percentage
            val hwPct = computeHomeworkPercent(hwByStudent[st.id].orEmpty(), scoringConfig)
            val behPct = computeConductPercent(behByStudent[st.id].orEmpty().map { it.rating }, scoringConfig)
            val clnPct = computeConductPercent(clnByStudent[st.id].orEmpty().map { it.rating }, scoringConfig)

            val parts = listOfNotNull(
                examPct?.let { it to scoringConfig.examWeight.coerceAtLeast(0.0) },
                hwPct?.let { it to scoringConfig.homeworkWeight.coerceAtLeast(0.0) },
                behPct?.let { it to scoringConfig.behaviourWeight.coerceAtLeast(0.0) },
                clnPct?.let { it to scoringConfig.cleanlinessWeight.coerceAtLeast(0.0) },
            ).filter { it.second > 0.0 }

            val activeWeightSum = parts.sumOf { it.second }
            val weightedScore = if (activeWeightSum > 0.0) {
                parts.sumOf { it.first * it.second } / activeWeightSum
            } else {
                null
            }

            RewardListEntrySnapshot(
                studentId = st.id,
                studentName = com.example.util.UrduNameHelper.resolveUrduStudentName(st),
                rollNumber = st.rollNumber.ifBlank { "—" },
                classId = st.classId,
                className = resolvedClassName,
                examPercent = examPct,
                homeworkPercent = hwPct,
                behaviourPercent = behPct,
                cleanlinessPercent = clnPct,
                weightedScore = weightedScore,
                contributingCategories = parts.size,
            )
        }

        val rankedScored = raw.filter { it.weightedScore != null }
            .sortedWith(
                compareByDescending<RewardListEntrySnapshot> { it.weightedScore ?: 0.0 }
                    .thenByDescending { it.contributingCategories }
                    .thenComparator { a, b -> compareRollNumbers(a.rollNumber, b.rollNumber) }
            )
        val unranked = raw.filter { it.weightedScore == null }
            .sortedWith { a, b -> compareRollNumbers(a.rollNumber, b.rollNumber) }

        var lastScore: Double? = null
        var lastRank = 0
        val assigned = rankedScored.mapIndexed { idx, entry ->
            val rounded = kotlin.math.round((entry.weightedScore ?: 0.0) * 100.0) / 100.0
            val rank = if (lastScore != null && rounded == lastScore) lastRank else idx + 1
            lastScore = rounded
            lastRank = rank
            entry.copy(rank = rank, positionLabel = formatPositionUrdu(rank))
        }
        return assigned + unranked
    }

    fun deterministicRecordId(prefix: String, studentId: String, dateIso: String, subject: String = ""): String {
        val s = studentId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
        val d = dateIso.trim().replace(Regex("[^0-9-]"), "").take(12)
        val sub = if (subject.isBlank()) "" else "_${subject.trim().hashCode().toUInt().toString(16)}"
        return "${prefix}_${s}_${d}$sub"
    }

    fun resolveGrade(percent: Double, gradingConfig: GradingConfig = GradingConfig()): String {
        if (percent <= 0.0) return "—"
        val matched = gradingConfig.bands
            .sortedByDescending { it.minPercentage }
            .firstOrNull { percent >= it.minPercentage }
        return matched?.grade ?: when {
            percent >= 80.0 -> "A+"
            percent >= 70.0 -> "A"
            percent >= 60.0 -> "B"
            percent >= 50.0 -> "C"
            percent >= 40.0 -> "D"
            else -> "F"
        }
    }

    fun computeCombinedMonthlyCards(
        students: List<Student>,
        classes: List<InstituteClass>,
        subjects: List<Subject>,
        results: List<ExamResult>,
        attendance: List<AttendanceRecord>,
        homeworkRecords: List<DailyHomeworkRecord>,
        behaviourRecords: List<StudentBehaviourRecord>,
        cleanlinessRecords: List<StudentCleanlinessRecord>,
        monthPrefixIso: String, // e.g. "2026-12" or "" for all-time
        gradingConfig: GradingConfig = GradingConfig(),
        scoringConfig: RewardScoringConfig = RewardScoringConfig(),
    ): List<MonthlyStudentCardData> {
        val classMap = classes.associateBy { it.id }
        val sortedStudents = students.sortedWith(
            compareBy<Student> {
                val cls = classMap[it.classId]
                (cls?.urduName?.ifBlank { cls.name } ?: it.className).lowercase(Locale.ROOT)
            }.thenComparator { a, b -> compareRollNumbers(a.rollNumber, b.rollNumber) }
        )

        val attByStudent = attendance.groupBy { it.studentId }
        val hwByStudent = homeworkRecords.groupBy { it.studentId }
        val behByStudent = behaviourRecords.groupBy { it.studentId }
        val clnByStudent = cleanlinessRecords.groupBy { it.studentId }
        val resByStudent = results.groupBy { it.studentId }

        return sortedStudents.map { st ->
            val clsObj = classMap[st.classId]
            val resolvedClassName = clsObj?.urduName?.ifBlank { clsObj.name } ?: st.className.ifBlank { "—" }

            // Strictly filter by monthPrefixIso when supplied (do NOT fabricate or substitute other months!)
            val stAttAll = attByStudent[st.id].orEmpty()
            val stAtt = if (monthPrefixIso.isBlank()) stAttAll else stAttAll.filter { it.date.startsWith(monthPrefixIso) }
            val attPct = if (stAtt.isEmpty()) null else (stAtt.count { it.status.equals("Present", ignoreCase = true) }.toDouble() / stAtt.size) * 100.0

            val stHwAll = hwByStudent[st.id].orEmpty()
            val stHw = if (monthPrefixIso.isBlank()) stHwAll else stHwAll.filter { it.dateIso.startsWith(monthPrefixIso) }
            val hwPct = computeHomeworkPercent(stHw, scoringConfig)

            val stBehAll = behByStudent[st.id].orEmpty()
            val stBeh = if (monthPrefixIso.isBlank()) stBehAll else stBehAll.filter { it.dateIso.startsWith(monthPrefixIso) }
            val behPct = computeConductPercent(stBeh.map { it.rating }, scoringConfig)

            val stClnAll = clnByStudent[st.id].orEmpty()
            val stCln = if (monthPrefixIso.isBlank()) stClnAll else stClnAll.filter { it.dateIso.startsWith(monthPrefixIso) }
            val clnPct = computeConductPercent(stCln.map { it.rating }, scoringConfig)

            // Latest exam result for this student supplies subject-wise marks
            val stResults = resByStudent[st.id].orEmpty()
            val latestRes = stResults.maxByOrNull { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }

            val registeredClassSubjects = subjects.filter {
                it.classId.isNotBlank() && it.classId == st.classId
            }

            val marksBySubjectName = latestRes?.subjectMarks.orEmpty()
                .associateBy { it.subjectName.trim().lowercase(Locale.ROOT) }

            val subjectRows: List<MonthlySubjectMarkRow> = when {
                latestRes != null && latestRes.subjectMarks.isNotEmpty() -> {
                    val rows = mutableListOf<MonthlySubjectMarkRow>()
                    val used = mutableSetOf<String>()
                    latestRes.subjectMarks.forEach { sm ->
                        used.add(sm.subjectName.trim().lowercase(Locale.ROOT))
                        rows += MonthlySubjectMarkRow(
                            subjectName = sm.subjectName.trim(),
                            obtainedMarks = sm.obtainedMarks,
                            totalMarks = sm.totalMarks
                        )
                    }
                    registeredClassSubjects.forEach { sub ->
                        val norm = sub.name.trim().lowercase(Locale.ROOT)
                        if (norm !in used) {
                            rows += MonthlySubjectMarkRow(
                                subjectName = sub.name.trim(),
                                obtainedMarks = null,
                                totalMarks = sub.totalMarks.toDouble().takeIf { it > 0 }
                            )
                        }
                    }
                    rows
                }
                registeredClassSubjects.isNotEmpty() -> {
                    registeredClassSubjects.map { sub ->
                        val sm = marksBySubjectName[sub.name.trim().lowercase(Locale.ROOT)]
                        MonthlySubjectMarkRow(
                            subjectName = sub.name.trim(),
                            obtainedMarks = sm?.obtainedMarks,
                            totalMarks = sm?.totalMarks ?: sub.totalMarks.toDouble().takeIf { it > 0 }
                        )
                    }
                }
                else -> emptyList()
            }

            val totalObtained = latestRes?.obtainedMarks ?: subjectRows.mapNotNull { it.obtainedMarks }.sum()
            val totalMax = latestRes?.totalMarks?.takeIf { it > 0.0 }
                ?: subjectRows.filter { it.obtainedMarks != null && it.totalMarks != null }.sumOf { it.totalMarks ?: 0.0 }

            val examPct = when {
                latestRes != null && latestRes.totalMarks > 0.0 -> latestRes.percentage
                totalMax > 0.0 -> (totalObtained / totalMax) * 100.0
                else -> null
            }

            val metricList = listOfNotNull(attPct, clnPct, behPct, hwPct, examPct)
            val overallPct = if (metricList.isEmpty()) null else metricList.average()
            val grade = overallPct?.let { resolveGrade(it, gradingConfig) } ?: "—"

            MonthlyStudentCardData(
                studentId = st.id,
                studentName = com.example.util.UrduNameHelper.resolveUrduStudentName(st),
                fatherName = st.fatherName,
                rollNumber = st.rollNumber.ifBlank { "—" },
                classId = st.classId,
                className = resolvedClassName,
                photoBase64 = st.photoBase64,
                attendancePercent = attPct,
                cleanlinessPercent = clnPct,
                behaviourPercent = behPct,
                homeworkPercent = hwPct,
                subjectRows = subjectRows,
                totalObtained = totalObtained,
                totalMax = totalMax,
                overallPercent = overallPct,
                overallGrade = grade,
            )
        }
    }
}

package com.example.data.model

import kotlin.math.roundToInt

/**
 * Pure domain calculation engine for automatic roll number generation, duplicate checks,
 * subject & aggregate mark calculations, grading rule evaluation, and Urdu result card readiness.
 */
object RollNumberGenerator {

    /**
     * Generates the next globally unique roll number across ALL classes within an examination session.
     * Supports numeric-only roll numbers (e.g., 12345) as well as prefixed formats (e.g., JMB-1001).
     */
    fun generateNextRollNumber(
        existingRolls: Collection<String>,
        prefix: String = "",
        startingNumber: Int = 1001,
    ): String {
        val cleanPrefix = prefix.trim()
        val normalizedSet = existingRolls.map { ResultCalculator.normalizeIdPart(it) }.toSet()

        val highestNumeric = existingRolls.mapNotNull { roll ->
            val trimmed = roll.trim()
            if (cleanPrefix.isEmpty()) {
                trimmed.toIntOrNull()
            } else {
                val stripped = trimmed.removePrefix(cleanPrefix).removePrefix("-")
                stripped.toIntOrNull()
            }
        }.maxOrNull()

        var candidateNum = maxOf(startingNumber, (highestNumeric ?: (startingNumber - 1)) + 1)
        while (true) {
            val formatted = if (cleanPrefix.isEmpty()) {
                candidateNum.toString()
            } else {
                "$cleanPrefix-$candidateNum"
            }
            if (ResultCalculator.normalizeIdPart(formatted) !in normalizedSet) {
                return formatted
            }
            candidateNum++
        }
    }

    /**
     * Checks whether [candidateRoll] collides with any existing roll number in the session,
     * excluding [excludeStudentId].
     */
    fun isDuplicateRollNumber(
        candidateRoll: String,
        records: Collection<RollNumberRecord>,
        excludeStudentId: String = "",
    ): Boolean {
        val targetNorm = ResultCalculator.normalizeIdPart(candidateRoll)
        if (targetNorm.isBlank()) return false
        return records.any { rec ->
            rec.studentId != excludeStudentId &&
                ResultCalculator.normalizeIdPart(rec.rollNumber) == targetNorm
        }
    }

    fun isDuplicateAcrossStudents(
        candidateRoll: String,
        students: Collection<Student>,
        excludeStudentId: String = "",
    ): Boolean {
        val targetNorm = ResultCalculator.normalizeIdPart(candidateRoll)
        if (targetNorm.isBlank()) return false
        return students.any { s ->
            s.id != excludeStudentId &&
                ResultCalculator.normalizeIdPart(s.rollNumber) == targetNorm
        }
    }
}

data class CalculatedResultSummary(
    val subjectMarks: List<SubjectMark>,
    val totalMarks: Double,
    val obtainedMarks: Double,
    val percentage: Double,
    val grade: String,
    val urduDivision: String,
    val passFailStatus: String, // "Pass" | "Fail" | "Incomplete"
    val resultState: String,    // "Finalized" | "Incomplete"
    val missingSubjectsCount: Int,
) {
    val isComplete: Boolean get() = missingSubjectsCount == 0 && subjectMarks.isNotEmpty()
}

object ResultCalculationEngine {

    fun calculate(
        subjects: List<ExamSubjectConfig>,
        entriesBySubjectName: Map<String, Double?>,
        gradingConfig: GradingConfig = GradingConfig(),
    ): CalculatedResultSummary {
        if (subjects.isEmpty()) {
            return CalculatedResultSummary(
                subjectMarks = emptyList(),
                totalMarks = 0.0,
                obtainedMarks = 0.0,
                percentage = 0.0,
                grade = "Incomplete",
                urduDivision = "نامکمل",
                passFailStatus = "Incomplete",
                resultState = "Incomplete",
                missingSubjectsCount = 1,
            )
        }

        var missingCount = 0
        var anySubjectFailed = false
        val computedSubjects = subjects.map { sub ->
            val rawObtained = entriesBySubjectName[sub.name]
            val entered = rawObtained != null && !rawObtained.isNaN()
            if (!entered) {
                missingCount++
            }
            val safeObtained = (rawObtained ?: 0.0).coerceIn(0.0, sub.totalMarks.coerceAtLeast(1.0))
            val subPct = if (sub.totalMarks > 0.0) {
                roundTwoDecimals((safeObtained / sub.totalMarks) * 100.0)
            } else {
                0.0
            }
            if (entered && safeObtained < sub.passingMarks) {
                anySubjectFailed = true
            }
            SubjectMark(
                subjectId = sub.subjectId,
                subjectName = sub.name,
                urduName = sub.urduName.ifBlank { sub.name },
                obtainedMarks = safeObtained,
                totalMarks = sub.totalMarks,
                passingMarks = sub.passingMarks,
                percentage = subPct,
                isEntered = entered,
            )
        }

        val totalMax = computedSubjects.sumOf { it.totalMarks }
        val totalObtained = computedSubjects.filter { it.isEntered }.sumOf { it.obtainedMarks }
        val overallPct = if (totalMax > 0.0 && missingCount == 0) {
            roundTwoDecimals((totalObtained / totalMax) * 100.0)
        } else if (totalMax > 0.0) {
            roundTwoDecimals((totalObtained / totalMax) * 100.0)
        } else {
            0.0
        }

        if (missingCount > 0) {
            return CalculatedResultSummary(
                subjectMarks = computedSubjects,
                totalMarks = totalMax,
                obtainedMarks = totalObtained,
                percentage = overallPct,
                grade = "Incomplete",
                urduDivision = "نامکمل",
                passFailStatus = "Incomplete",
                resultState = "Incomplete",
                missingSubjectsCount = missingCount,
            )
        }

        val sortedBands = gradingConfig.bands.sortedByDescending { it.minPercentage }
        val matchedBand = sortedBands.firstOrNull { overallPct >= it.minPercentage }
            ?: sortedBands.lastOrNull()
            ?: GradingBand(grade = "F", minPercentage = 0.0, urduDivision = "فیل")

        val minPassingBandPct = sortedBands
            .filter { !it.grade.equals("F", ignoreCase = true) }
            .minOfOrNull { it.minPercentage } ?: 40.0

        val failedOverall = overallPct < minPassingBandPct || matchedBand.grade.equals("F", ignoreCase = true)
        val passed = if (gradingConfig.requireAllSubjectsPassed) {
            !anySubjectFailed && !failedOverall
        } else {
            !failedOverall
        }

        val finalGrade = if (passed) matchedBand.grade else "F"
        val finalDivision = if (passed) matchedBand.urduDivision else gradingConfig.failStatusUrdu.ifBlank { "فیل" }
        val finalStatus = if (passed) "Pass" else "Fail"

        return CalculatedResultSummary(
            subjectMarks = computedSubjects,
            totalMarks = totalMax,
            obtainedMarks = totalObtained,
            percentage = overallPct,
            grade = finalGrade,
            urduDivision = finalDivision,
            passFailStatus = finalStatus,
            resultState = "Finalized",
            missingSubjectsCount = 0,
        )
    }

    fun calculateFromSubjectMarks(
        subjectMarks: List<SubjectMark>,
        gradingConfig: GradingConfig = GradingConfig(),
    ): CalculatedResultSummary {
        val configs = subjectMarks.mapIndexed { index, sub ->
            ExamSubjectConfig(
                subjectId = sub.subjectId,
                name = sub.subjectName,
                urduName = sub.urduName.ifBlank { sub.subjectName },
                totalMarks = sub.totalMarks,
                passingMarks = sub.passingMarks,
                displayOrder = index,
            )
        }
        val entries = subjectMarks.associate { sub ->
            sub.subjectName to (if (sub.isEntered) sub.obtainedMarks else null)
        }
        return calculate(configs, entries, gradingConfig)
    }

    fun roundTwoDecimals(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}

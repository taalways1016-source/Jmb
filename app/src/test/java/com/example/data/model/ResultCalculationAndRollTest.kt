package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultCalculationAndRollTest {

    @Test
    fun rollNumberGenerator_generatesGloballyUniqueRollsAcrossClasses() {
        val existingAcrossClasses = listOf("JMB-1001", "JMB-1002", "JMB-1005")
        val next = RollNumberGenerator.generateNextRollNumber(
            existingRolls = existingAcrossClasses,
            prefix = "JMB",
            startingNumber = 1001
        )
        assertEquals("JMB-1006", next)

        val numericNext = RollNumberGenerator.generateNextRollNumber(
            existingRolls = listOf("12345", "12346"),
            prefix = "",
            startingNumber = 12345
        )
        assertEquals("12347", numericNext)
    }

    @Test
    fun rollNumberGenerator_detectsDuplicateAndAllowsSameStudentEdit() {
        val records = listOf(
            RollNumberRecord(id = "s1_1001", sessionId = "s1", rollNumber = "JMB-1001", studentId = "stu_1"),
            RollNumberRecord(id = "s1_1002", sessionId = "s1", rollNumber = "JMB-1002", studentId = "stu_2"),
        )
        assertTrue(RollNumberGenerator.isDuplicateRollNumber(" jmb-1002 ", records, excludeStudentId = "stu_3"))
        assertFalse(RollNumberGenerator.isDuplicateRollNumber("JMB-1002", records, excludeStudentId = "stu_2"))

        val students = listOf(
            Student(id = "stu_1", rollNumber = "12345", className = "درس نظامی"),
            Student(id = "stu_2", rollNumber = "12346", className = "حفظ القرآن"),
        )
        assertTrue(RollNumberGenerator.isDuplicateAcrossStudents("12345", students, excludeStudentId = "stu_2"))
        assertFalse(RollNumberGenerator.isDuplicateAcrossStudents("12345", students, excludeStudentId = "stu_1"))
        assertFalse(RollNumberGenerator.isDuplicateAcrossStudents("12399", students))
    }

    @Test
    fun resultCalculationEngine_calculatesSubjectPercentagesTotalGradeAndUrduDivision() {
        val subjects = listOf(
            ExamSubjectConfig(name = "Quran", urduName = "قرآن مجید", totalMarks = 100.0, passingMarks = 40.0),
            ExamSubjectConfig(name = "Tafseer", urduName = "تفسیر", totalMarks = 100.0, passingMarks = 40.0),
            ExamSubjectConfig(name = "Hadith", urduName = "حدیث شریف", totalMarks = 100.0, passingMarks = 40.0),
            ExamSubjectConfig(name = "Fiqh", urduName = "فقہ", totalMarks = 100.0, passingMarks = 40.0),
            ExamSubjectConfig(name = "Tarikh", urduName = "تاریخ", totalMarks = 100.0, passingMarks = 40.0),
            ExamSubjectConfig(name = "Aqaid", urduName = "عقائد", totalMarks = 100.0, passingMarks = 40.0),
        )
        val entries = mapOf(
            "Quran" to 95.0,
            "Tafseer" to 90.0,
            "Hadith" to 92.0,
            "Fiqh" to 88.0,
            "Tarikh" to 91.0,
            "Aqaid" to 90.0,
        )

        val summary = ResultCalculationEngine.calculate(subjects, entries, GradingConfig())
        assertTrue(summary.isComplete)
        assertEquals(600.0, summary.totalMarks, 0.01)
        assertEquals(546.0, summary.obtainedMarks, 0.01)
        assertEquals(91.0, summary.percentage, 0.01)
        assertEquals("A+", summary.grade)
        assertEquals("ممتاز", summary.urduDivision)
        assertEquals("Pass", summary.passFailStatus)
        assertEquals("Finalized", summary.resultState)
        assertEquals(95.0, summary.subjectMarks[0].percentage, 0.01)
    }

    @Test
    fun resultCalculationEngine_marksIncompleteWhenAnySubjectMissing() {
        val subjects = listOf(
            ExamSubjectConfig(name = "Quran", urduName = "قرآن مجید", totalMarks = 100.0, passingMarks = 40.0),
            ExamSubjectConfig(name = "Fiqh", urduName = "فقہ", totalMarks = 100.0, passingMarks = 40.0),
        )
        val entries = mapOf(
            "Quran" to 85.0,
            "Fiqh" to null, // Missing marks
        )

        val summary = ResultCalculationEngine.calculate(subjects, entries, GradingConfig())
        assertFalse(summary.isComplete)
        assertEquals("Incomplete", summary.resultState)
        assertEquals("Incomplete", summary.passFailStatus)
        assertEquals("نامکمل", summary.urduDivision)
        assertEquals(1, summary.missingSubjectsCount)
    }

    @Test
    fun resultCalculationEngine_respectsConfigurableSubjectPassAndCustomBands() {
        val subjects = listOf(
            ExamSubjectConfig(name = "Quran", urduName = "قرآن مجید", totalMarks = 100.0, passingMarks = 40.0),
            ExamSubjectConfig(name = "Fiqh", urduName = "فقہ", totalMarks = 100.0, passingMarks = 40.0),
        )
        val entries = mapOf(
            "Quran" to 98.0,
            "Fiqh" to 32.0, // Below passing marks 40, though overall is 65%
        )

        val strictConfig = GradingConfig(requireAllSubjectsPassed = true)
        val strictSummary = ResultCalculationEngine.calculate(subjects, entries, strictConfig)
        assertEquals("Fail", strictSummary.passFailStatus)
        assertEquals("F", strictSummary.grade)
        assertEquals("فیل", strictSummary.urduDivision)

        val aggregateConfig = GradingConfig(requireAllSubjectsPassed = false)
        val aggregateSummary = ResultCalculationEngine.calculate(subjects, entries, aggregateConfig)
        assertEquals("Pass", aggregateSummary.passFailStatus)
        assertEquals("B", aggregateSummary.grade)
        assertEquals("دوم", aggregateSummary.urduDivision)
    }
}

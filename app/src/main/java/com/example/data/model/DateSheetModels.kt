package com.example.data.model

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class ExamTypeUrdu(val storageValue: String, val urduLabel: String, val englishLabel: String) {
    ANNUAL("ANNUAL", "سالانہ امتحان", "Annual Exam"),
    MIDTERM("MIDTERM", "ششماہی امتحان", "Mid-Term Exam"),
    MONTHLY("MONTHLY", "ماہانہ امتحان", "Monthly Exam");

    companion object {
        fun fromStorage(raw: String?): ExamTypeUrdu =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: ANNUAL
    }
}

data class DateSheetEntry(
    val id: String = "",
    val subjectUrdu: String = "",
    val subjectArabic: String = "",
    val dateIso: String = "",
    val urduDayName: String = "",
    val startTime: String = "09:00",
    val endTime: String = "12:00",
    val roomOrNote: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "subjectUrdu" to subjectUrdu.trim().take(120),
        "subjectArabic" to subjectArabic.trim().take(120),
        "dateIso" to dateIso.trim().take(20),
        "urduDayName" to urduDayName.trim().take(30),
        "startTime" to startTime.trim().take(10),
        "endTime" to endTime.trim().take(10),
        "roomOrNote" to roomOrNote.trim().take(120),
    )

    companion object {
        fun fromMap(raw: Map<*, *>): DateSheetEntry = DateSheetEntry(
            id = raw["id"] as? String ?: "",
            subjectUrdu = raw["subjectUrdu"] as? String ?: "",
            subjectArabic = raw["subjectArabic"] as? String ?: "",
            dateIso = raw["dateIso"] as? String ?: "",
            urduDayName = raw["urduDayName"] as? String ?: "",
            startTime = raw["startTime"] as? String ?: "09:00",
            endTime = raw["endTime"] as? String ?: "12:00",
            roomOrNote = raw["roomOrNote"] as? String ?: "",
        )
    }
}

data class UrduDateSheet(
    val id: String = "",
    val jamiahNameUrdu: String = "جامعہ محمدیہ بدریہ",
    val examType: ExamTypeUrdu = ExamTypeUrdu.ANNUAL,
    val examTitleUrdu: String = "سالانہ امتحان",
    val academicSession: String = "2026-2027",
    val classId: String = "",
    val className: String = "",
    val section: String = "",
    val entries: List<DateSheetEntry> = emptyList(),
    val instructionsUrdu: String = DateSheetHelpers.DEFAULT_INSTRUCTIONS_URDU,
    val issueDateIso: String = DateSheetHelpers.todayIso(),
    val authorizedSignatureTitle: String = "ناظم امتحانات / مہتمم جامعہ",
    val includePrincipalSignature: Boolean = true,
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

data class DateSheetValidationIssue(
    val messageEnglish: String,
    val messageUrdu: String,
    val isBlocking: Boolean = true,
)

object DateSheetHelpers {
    const val DEFAULT_INSTRUCTIONS_URDU =
        "۱۔ تمام طلبہ مقررہ وقت سے ۱۵ منٹ قبل کمرہ امتحان میں حاضر ہوں۔\n" +
        "۲۔ رول نمبر سلپ اور شناختی کارڈ ساتھ لانا ضروری ہے۔\n" +
        "۳۔ کمرہ امتحان میں موبائل فون یا کسی قسم کے غیر مجاز مواد کی اجازت نہیں ہوگی۔\n" +
        "۴۔ صرف نیلی یا کالی روشنائی کا استعمال کریں۔"

    val URDU_DAYS_OF_WEEK = mapOf(
        Calendar.SUNDAY to "اتوار",
        Calendar.MONDAY to "پیر",
        Calendar.TUESDAY to "منگل",
        Calendar.WEDNESDAY to "بدھ",
        Calendar.THURSDAY to "جمعرات",
        Calendar.FRIDAY to "جمعہ",
        Calendar.SATURDAY to "ہفتہ",
    )

    val SAMPLE_URDU_SUBJECTS = listOf(
        "القرآن الکریم / تجوید",
        "ترجمۃ القرآن",
        "حدیث شریف",
        "فقہ اسلامی",
        "اصول فقہ",
        "عربی صرف و نحو",
        "اردو ادب",
        "انگریزی",
        "ریاضی",
        "سیرت النبی ﷺ",
        "عقائد و کلام",
    )

    fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

    fun isValidIsoDate(dateIso: String): Boolean {
        val trimmed = dateIso.trim()
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            sdf.parse(trimmed) != null
        } catch (_: Exception) {
            false
        }
    }

    fun computeUrduDayName(dateIso: String): String {
        if (!isValidIsoDate(dateIso)) return ""
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val date = sdf.parse(dateIso.trim()) ?: return ""
            val cal = Calendar.getInstance().apply { time = date }
            URDU_DAYS_OF_WEEK[cal.get(Calendar.DAY_OF_WEEK)].orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    fun parseTimeMinutes(hhMm: String): Int? {
        val trimmed = hhMm.trim()
        val match = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$").matchEntire(trimmed) ?: return null
        val h = match.groupValues[1].toInt()
        val m = match.groupValues[2].toInt()
        return h * 60 + m
    }

    fun formatUrduTime(hhMm: String): String {
        val mins = parseTimeMinutes(hhMm) ?: return hhMm
        val h24 = mins / 60
        val m = mins % 60
        val period = if (h24 < 12) "صبح" else if (h24 < 16) "دوپہر" else if (h24 < 19) "شام" else "رات"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, period)
    }

    fun validateDateSheet(
        className: String,
        academicSession: String,
        issueDateIso: String,
        entries: List<DateSheetEntry>,
    ): List<DateSheetValidationIssue> {
        val issues = mutableListOf<DateSheetValidationIssue>()

        if (className.isBlank()) {
            issues += DateSheetValidationIssue(
                "Class name is required.",
                "درجہ / کلاس کا نام درج کرنا ضروری ہے۔",
            )
        }
        if (academicSession.isBlank()) {
            issues += DateSheetValidationIssue(
                "Academic session is required.",
                "تعلیمی سال درج کرنا ضروری ہے۔",
            )
        }
        if (issueDateIso.isNotBlank() && !isValidIsoDate(issueDateIso)) {
            issues += DateSheetValidationIssue(
                "Issue date must be in YYYY-MM-DD format.",
                "تاریخ اجراء درست فارمیٹ (YYYY-MM-DD) میں درج کریں۔",
            )
        }
        if (entries.isEmpty()) {
            issues += DateSheetValidationIssue(
                "Add at least one subject to the date sheet.",
                "ڈیٹ شیٹ میں کم از کم ایک مضمون شامل کریں۔",
            )
            return issues
        }

        val seenSubjects = mutableSetOf<String>()
        val validTimedEntries = mutableListOf<Triple<DateSheetEntry, Int, Int>>()

        entries.forEachIndexed { idx, entry ->
            val rowNum = idx + 1
            val subjNorm = entry.subjectUrdu.trim().lowercase(Locale.ROOT)
            if (subjNorm.isBlank()) {
                issues += DateSheetValidationIssue(
                    "Row $rowNum: Subject name is missing.",
                    "قطار $rowNum: مضمون کا نام خالی ہے۔",
                )
            } else if (!seenSubjects.add(subjNorm)) {
                issues += DateSheetValidationIssue(
                    "Row $rowNum: Duplicate subject '${entry.subjectUrdu}'.",
                    "قطار $rowNum: مضمون '${entry.subjectUrdu}' پہلے ہی شامل ہے۔",
                )
            }

            if (!isValidIsoDate(entry.dateIso)) {
                issues += DateSheetValidationIssue(
                    "Row $rowNum: Invalid date '${entry.dateIso}' (use YYYY-MM-DD).",
                    "قطار $rowNum: تاریخ '${entry.dateIso}' درست نہیں ہے۔",
                )
            }

            val start = parseTimeMinutes(entry.startTime)
            val end = parseTimeMinutes(entry.endTime)
            if (start == null || end == null) {
                issues += DateSheetValidationIssue(
                    "Row $rowNum: Invalid time format (use HH:mm, e.g. 09:00).",
                    "قطار $rowNum: وقت کا فارمیٹ درست نہیں (مثال: 09:00)۔",
                )
            } else if (start >= end) {
                issues += DateSheetValidationIssue(
                    "Row $rowNum: End time must be after start time.",
                    "قطار $rowNum: اختتامی وقت، شروع کے وقت کے بعد ہونا چاہیے۔",
                )
            } else if (isValidIsoDate(entry.dateIso)) {
                validTimedEntries += Triple(entry, start, end)
            }
        }

        // Detect overlapping examination schedules on the same date
        for (i in validTimedEntries.indices) {
            val (a, aStart, aEnd) = validTimedEntries[i]
            for (j in i + 1 until validTimedEntries.size) {
                val (b, bStart, bEnd) = validTimedEntries[j]
                if (a.dateIso.trim() == b.dateIso.trim() && aStart < bEnd && bStart < aEnd) {
                    issues += DateSheetValidationIssue(
                        "Schedule conflict on ${a.dateIso}: '${a.subjectUrdu}' (${a.startTime}-${a.endTime}) overlaps '${b.subjectUrdu}' (${b.startTime}-${b.endTime}).",
                        "وقت کا تصادم (${a.dateIso}): '${a.subjectUrdu}' اور '${b.subjectUrdu}' کے اوقات آپس میں ٹکرا رہے ہیں۔",
                    )
                }
            }
        }

        return issues
    }

    /** Builds a deterministic document ID per (session, examType, class, section) to prevent unnecessary duplicates. */
    fun deterministicSheetId(
        academicSession: String,
        examType: ExamTypeUrdu,
        className: String,
        section: String = "",
    ): String {
        val raw = listOf(academicSession, examType.storageValue, className, section)
            .joinToString("_") { part ->
                part.trim().lowercase(Locale.ROOT)
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifBlank { "all" }
            }
        return "ds_${raw.take(96)}_${(className + academicSession + examType.storageValue + section).hashCode().toUInt().toString(16)}"
    }
}

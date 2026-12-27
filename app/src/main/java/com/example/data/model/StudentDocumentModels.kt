package com.example.data.model

import com.google.firebase.Timestamp
import java.util.Locale

enum class DocumentVerificationStatus(val storageValue: String, val label: String) {
    MISSING("MISSING", "Missing"),
    UPLOADED("UPLOADED", "Uploaded"),
    VERIFIED("VERIFIED", "Verified"),
    REJECTED("REJECTED", "Rejected");

    companion object {
        fun fromStorage(raw: String?): DocumentVerificationStatus =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: UPLOADED
    }
}

enum class DocumentPreviewKind(val label: String) {
    PHOTOGRAPH("Photograph"),
    ID_CARD("CR80 ID Card"),
    CERTIFICATE("Certificate"),
    PDF_DOCUMENT("PDF Document"),
    OTHER_DOCUMENT("Document");
}

enum class VaultCategoryGroup(val id: String, val title: String, val urduLabel: String) {
    STUDENT_PHOTO("photo", "Student Photograph", "طالب علم کی تصویر"),
    BIRTH_CERT("birth_cert", "Birth Certificate", "پیدائشی سرٹیفکیٹ"),
    IDENTITY("identity", "B-Form / Identity Document", "بے فارم / شناختی دستاویزات"),
    ACADEMIC("academic", "Previous Academic Records", "سابقہ تعلیمی ریکارڈ"),
    ADMISSION("admission", "Admission Documents", "داخلہ دستاویزات"),
    CERTIFICATES("certificates", "Certificates", "سرٹیفکیٹس"),
    OTHER("other", "Other Documents", "دیگر دستاویزات");
}

data class DocumentCategory(
    val id: String = "",
    val name: String = "",
    val urduLabel: String = "",
    val isBuiltIn: Boolean = false,
    val sortOrder: Int = 100,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

data class DocumentSettings(
    val mandatoryCategoryIds: List<String> = StudentDocumentDefaults.DEFAULT_MANDATORY_CATEGORY_IDS,
    val updatedAt: Timestamp? = null,
    val updatedBy: String = "",
)

data class DocumentUploadProgress(
    val fileName: String = "",
    val categoryName: String = "",
    val studentName: String = "",
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val phase: String = "Preparing...",
    val errorMessage: String? = null,
    val isCompleted: Boolean = false,
) {
    val fraction: Float
        get() = when {
            isCompleted -> 1f
            totalBytes <= 0L -> 0f
            else -> (bytesTransferred.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        }

    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)
}

data class DocumentVersionEntry(
    val fileName: String = "",
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L,
    val uploadedAtMillis: Long = 0L,
    val uploadedBy: String = "",
    val status: String = DocumentVerificationStatus.UPLOADED.storageValue,
    val notes: String = "",
    val downloadUrl: String = "",
    val storagePath: String = "",
) {
    fun toMap(): Map<String, Any> = buildMap {
        put("fileName", fileName.take(160))
        put("mimeType", mimeType.take(100))
        put("fileSizeBytes", fileSizeBytes.coerceAtLeast(0L))
        put("uploadedAtMillis", uploadedAtMillis)
        put("uploadedBy", uploadedBy.take(160))
        put("status", status)
        put("notes", notes.take(300))
        if (downloadUrl.isNotBlank()) put("downloadUrl", downloadUrl.take(1500))
        if (storagePath.isNotBlank()) put("storagePath", storagePath.take(400))
    }

    companion object {
        fun fromMap(raw: Map<*, *>): DocumentVersionEntry = DocumentVersionEntry(
            fileName = raw["fileName"] as? String ?: "",
            mimeType = raw["mimeType"] as? String ?: "",
            fileSizeBytes = (raw["fileSizeBytes"] as? Number)?.toLong() ?: 0L,
            uploadedAtMillis = (raw["uploadedAtMillis"] as? Number)?.toLong() ?: 0L,
            uploadedBy = raw["uploadedBy"] as? String ?: "",
            status = raw["status"] as? String ?: DocumentVerificationStatus.UPLOADED.storageValue,
            notes = raw["notes"] as? String ?: "",
            downloadUrl = raw["downloadUrl"] as? String ?: "",
            storagePath = raw["storagePath"] as? String ?: "",
        )
    }
}

data class StudentDocument(
    val id: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val academicSession: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L,
    /** JMB Document Vault native storage: "inline_base64" or "chunked_base64" inside Firestore. */
    val storageMode: String = STORAGE_INLINE,
    val googleDriveFileId: String = "",
    val downloadUrl: String = "",
    val storagePath: String = "",
    val inlineDataBase64: String = "",
    val chunkCount: Int = 0,
    val status: DocumentVerificationStatus = DocumentVerificationStatus.UPLOADED,
    val notes: String = "",
    val rejectionReason: String = "",
    /** Backend-enforced permission: students may ONLY read documents explicitly marked true by admin. */
    val allowStudentAccess: Boolean = false,
    val uploadedBy: String = "",
    val reviewedBy: String = "",
    val folderId: String = "",
    val folderName: String = "",
    val migratedFromLegacy: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val reviewedAt: Timestamp? = null,
    val versionHistory: List<DocumentVersionEntry> = emptyList(),
) {
    val isPdf: Boolean
        get() = mimeType.equals("application/pdf", ignoreCase = true) ||
            fileName.endsWith(".pdf", ignoreCase = true)

    val isImage: Boolean
        get() = mimeType.startsWith("image/", ignoreCase = true) ||
            fileName.endsWith(".jpg", ignoreCase = true) ||
            fileName.endsWith(".jpeg", ignoreCase = true) ||
            fileName.endsWith(".png", ignoreCase = true) ||
            fileName.endsWith(".webp", ignoreCase = true)

    val fileTypeBadge: String
        get() = when {
            isPdf -> "PDF"
            mimeType.equals("image/png", ignoreCase = true) || fileName.endsWith(".png", true) -> "PNG"
            mimeType.equals("image/webp", ignoreCase = true) || fileName.endsWith(".webp", true) -> "WEBP"
            isImage -> "JPG"
            fileName.endsWith(".docx", true) || mimeType.contains("wordprocessingml", true) -> "DOCX"
            fileName.endsWith(".doc", true) || mimeType.equals("application/msword", true) -> "DOC"
            fileName.endsWith(".xlsx", true) || mimeType.contains("spreadsheetml", true) -> "XLSX"
            fileName.endsWith(".xls", true) || mimeType.equals("application/vnd.ms-excel", true) -> "XLS"
            else -> fileName.substringAfterLast('.', "FILE").uppercase().take(6)
        }

    val previewKind: DocumentPreviewKind
        get() {
            val cat = categoryId.lowercase()
            val catName = categoryName.lowercase()
            return when {
                isPdf -> DocumentPreviewKind.PDF_DOCUMENT
                !isImage -> DocumentPreviewKind.OTHER_DOCUMENT
                cat == "student_photograph" || catName.contains("photo") -> DocumentPreviewKind.PHOTOGRAPH
                cat == "father_cnic" || cat == "mother_cnic" || cat == "student_b_form" ||
                    catName.contains("cnic") || catName.contains("id card") -> DocumentPreviewKind.ID_CARD
                cat.contains("certificate") || catName.contains("certificate") || catName.contains("result") ->
                    DocumentPreviewKind.CERTIFICATE
                else -> DocumentPreviewKind.OTHER_DOCUMENT
            }
        }

    val isJmbVaultBacked: Boolean
        get() = storageMode == STORAGE_INLINE || storageMode == STORAGE_CHUNKED

    val isCloudStorageBacked: Boolean
        get() = !isJmbVaultBacked && !isGoogleDriveBacked && (
            storageMode == STORAGE_FIREBASE || downloadUrl.startsWith("http", ignoreCase = true)
        )

    val isGoogleDriveBacked: Boolean
        get() = storageMode == STORAGE_GOOGLE_DRIVE || googleDriveFileId.isNotBlank()

    companion object {
        const val STORAGE_FIREBASE = "firebase_storage"
        const val STORAGE_GOOGLE_DRIVE = "google_drive"
        const val STORAGE_INLINE = "inline_base64"
        const val STORAGE_CHUNKED = "chunked_base64"
        const val INLINE_BASE64_MAX_CHARS = 220_000
        const val CHUNK_BASE64_SIZE = 180_000
        const val MAX_CHUNKS = 40
        const val MAX_FILE_BYTES = 5L * 1024L * 1024L // 5 MB per file in JMB Native Document Vault
        const val MAX_LEGACY_FIRESTORE_BYTES = 5L * 1024L * 1024L
    }
}

data class StudentDocumentChecklistSummary(
    val totalRequired: Int,
    val uploadedCount: Int,
    val verifiedCount: Int,
    val rejectedCount: Int,
    val missingCount: Int,
    val missingCategories: List<DocumentCategory>,
) {
    val completionPercent: Int
        get() {
            val totalDocs = uploadedCount + verifiedCount
            if (totalRequired <= 0) return if (totalDocs > 0) 100 else 0
            if (totalDocs <= 0) return 0
            val fulfilled = totalDocs.coerceAtMost(totalRequired)
            return ((fulfilled * 100f) / totalRequired.toFloat()).toInt().coerceIn(1, 100)
        }
}

data class MissingDocumentsReportRow(
    val student: Student,
    val summary: StudentDocumentChecklistSummary,
)

object StudentDocumentDefaults {
    val BUILT_IN_CATEGORIES: List<DocumentCategory> = listOf(
        DocumentCategory("admission_form", "Admission Form", "داخلہ فارم", true, 1),
        DocumentCategory("student_b_form", "Student B-Form", "بے فارم", true, 2),
        DocumentCategory("birth_certificate", "Birth Certificate", "پیدائشی سرٹیفکیٹ", true, 3),
        DocumentCategory("father_cnic", "Father's CNIC", "والد کا شناختی کارڈ", true, 4),
        DocumentCategory("mother_cnic", "Mother's CNIC", "والدہ کا شناختی کارڈ", true, 5),
        DocumentCategory("student_photograph", "Student Photograph", "طالب علم کی تصویر", true, 6),
        DocumentCategory("prev_school_certificate", "Previous School Certificate", "سابقہ مدرسہ/اسکول سرٹیفکیٹ", true, 7),
        DocumentCategory("prev_school_result", "Previous School Result Card", "سابقہ رزلٹ کارڈ", true, 8),
        DocumentCategory("character_certificate", "Character Certificate", "کردار سرٹیفکیٹ", true, 9),
        DocumentCategory("other_documents", "Other Documents", "دیگر دستاویزات", true, 10),
    )

    val DEFAULT_MANDATORY_CATEGORY_IDS: List<String> = listOf(
        "admission_form",
        "student_b_form",
        "father_cnic",
        "student_photograph",
    )

    val ALLOWED_MIME_TYPES: Set<String> = setOf(
        "application/pdf",
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "text/plain",
    )

    val ALLOWED_EXTENSIONS: Set<String> = setOf("pdf", "jpg", "jpeg", "png", "webp", "doc", "docx", "xls", "xlsx", "txt")

    fun groupForCategory(category: DocumentCategory): VaultCategoryGroup = when (category.id) {
        "student_photograph" -> VaultCategoryGroup.STUDENT_PHOTO
        "birth_certificate" -> VaultCategoryGroup.BIRTH_CERT
        "student_b_form", "father_cnic", "mother_cnic" -> VaultCategoryGroup.IDENTITY
        "prev_school_result", "prev_school_certificate" -> VaultCategoryGroup.ACADEMIC
        "admission_form" -> VaultCategoryGroup.ADMISSION
        "character_certificate" -> VaultCategoryGroup.CERTIFICATES
        "other_documents" -> VaultCategoryGroup.OTHER
        else -> {
            val lower = category.name.lowercase()
            when {
                lower.contains("photo") -> VaultCategoryGroup.STUDENT_PHOTO
                lower.contains("birth") -> VaultCategoryGroup.BIRTH_CERT
                lower.contains("b-form") || lower.contains("cnic") || lower.contains("identity") -> VaultCategoryGroup.IDENTITY
                lower.contains("result") || lower.contains("academic") || lower.contains("school") -> VaultCategoryGroup.ACADEMIC
                lower.contains("admission") -> VaultCategoryGroup.ADMISSION
                lower.contains("cert") -> VaultCategoryGroup.CERTIFICATES
                else -> VaultCategoryGroup.OTHER
            }
        }
    }

    fun mergeCategories(custom: List<DocumentCategory>): List<DocumentCategory> {
        val byId = LinkedHashMap<String, DocumentCategory>()
        BUILT_IN_CATEGORIES.forEach { byId[it.id] = it }
        custom.sortedBy { it.sortOrder }.forEach { cat ->
            if (cat.id.isNotBlank() && cat.name.isNotBlank()) {
                byId[cat.id] = cat
            }
        }
        return byId.values.sortedWith(compareBy({ it.sortOrder }, { it.name.lowercase() }))
    }

    fun slugifyCategoryId(rawName: String): String {
        val cleaned = rawName.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return if (cleaned.isNotBlank()) "custom_${cleaned.take(40)}"
        else "custom_${rawName.hashCode().toUInt().toString(16)}"
    }

    fun computeChecklistSummary(
        studentId: String,
        allCategories: List<DocumentCategory>,
        mandatoryCategoryIds: List<String>,
        studentDocs: List<StudentDocument>,
    ): StudentDocumentChecklistSummary {
        val effectiveCategories = if (allCategories.isNotEmpty()) allCategories else StudentDocumentDefaults.BUILT_IN_CATEGORIES
        val mandatorySet = mandatoryCategoryIds.toSet()
        val requiredCats = if (mandatorySet.isNotEmpty()) {
            effectiveCategories.filter { it.id in mandatorySet }
        } else {
            effectiveCategories.take(4)
        }
        val docsByCat = studentDocs.filter { it.studentId == studentId }
            .groupBy { it.categoryId }

        var uploaded = 0
        var verified = 0
        var rejected = 0
        val missingCats = mutableListOf<DocumentCategory>()

        for (cat in requiredCats) {
            val catDocs = docsByCat[cat.id].orEmpty()
            if (catDocs.isEmpty()) {
                missingCats.add(cat)
            } else {
                when {
                    catDocs.any { it.status == DocumentVerificationStatus.VERIFIED } -> verified++
                    catDocs.any { it.status == DocumentVerificationStatus.UPLOADED } -> uploaded++
                    catDocs.any { it.status == DocumentVerificationStatus.REJECTED } -> rejected++
                    else -> missingCats.add(cat)
                }
            }
        }

        val nonRequiredDocs = docsByCat.filterKeys { k -> !requiredCats.any { it.id == k } }
        val extraVerified = nonRequiredDocs.values.count { list -> list.any { it.status == DocumentVerificationStatus.VERIFIED } }
        val extraUploaded = nonRequiredDocs.values.count { list -> list.any { it.status == DocumentVerificationStatus.UPLOADED && !list.any { d -> d.status == DocumentVerificationStatus.VERIFIED } } }

        val totalEffective = (requiredCats.size + (if (requiredCats.isEmpty()) docsByCat.size else 0)).coerceAtLeast(1)

        return StudentDocumentChecklistSummary(
            totalRequired = totalEffective,
            uploadedCount = uploaded + extraUploaded,
            verifiedCount = verified + extraVerified,
            rejectedCount = rejected,
            missingCount = missingCats.size,
            missingCategories = missingCats,
        )
    }

    fun computeMissingDocumentsReport(
        students: List<Student>,
        allCategories: List<DocumentCategory>,
        mandatoryCategoryIds: List<String>,
        allDocs: List<StudentDocument>,
    ): List<MissingDocumentsReportRow> {
        val docsByStudent = allDocs.groupBy { it.studentId }
        return students.mapNotNull { stu ->
            val summary = computeChecklistSummary(
                studentId = stu.id,
                allCategories = allCategories,
                mandatoryCategoryIds = mandatoryCategoryIds,
                studentDocs = docsByStudent[stu.id].orEmpty(),
            )
            if (summary.missingCount > 0 || summary.rejectedCount > 0) {
                MissingDocumentsReportRow(stu, summary)
            } else null
        }.sortedByDescending { it.summary.missingCount * 10 + it.summary.rejectedCount }
    }

    fun isAllowedFile(fileName: String, mimeType: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val mimeOk = mimeType.isNotBlank() && mimeType.lowercase() in ALLOWED_MIME_TYPES
        val extOk = ext in ALLOWED_EXTENSIONS
        return mimeOk || extOk
    }

    fun detectMimeTypeFromMagicBytes(bytes: ByteArray): String? {
        if (bytes.size >= 5 &&
            bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte() &&
            bytes[4] == 0x2D.toByte()
        ) {
            return "application/pdf"
        }
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        ) {
            return "image/jpeg"
        }
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        ) {
            return "image/png"
        }
        if (bytes.size >= 12 &&
            bytes[0] == 0x52.toByte() && bytes[1] == 0x49.toByte() &&
            bytes[2] == 0x46.toByte() && bytes[3] == 0x46.toByte() &&
            bytes[8] == 0x57.toByte() && bytes[9] == 0x45.toByte() &&
            bytes[10] == 0x42.toByte() && bytes[11] == 0x50.toByte()
        ) {
            return "image/webp"
        }
        if (bytes.size >= 8 &&
            bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() && bytes[3] == 0xE0.toByte()
        ) {
            return "application/msword"
        }
        if (bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()
        ) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        }
        return null
    }

    fun extensionForMime(mimeType: String): String = when (mimeType.lowercase().trim()) {
        "application/pdf" -> "pdf"
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/jpeg", "image/jpg" -> "jpg"
        "application/msword" -> "doc"
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
        "application/vnd.ms-excel" -> "xls"
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> "xlsx"
        "text/plain" -> "txt"
        else -> "jpg"
    }

    fun ensureFileExtension(fileName: String, mimeType: String): String {
        val trimmed = fileName.trim().ifBlank { "document" }
        val ext = trimmed.substringAfterLast('.', "").lowercase()
        if (ext in ALLOWED_EXTENSIONS) return trimmed
        return "$trimmed.${extensionForMime(mimeType)}"
    }

    fun normalizeMimeType(fileName: String, mimeType: String): String {
        val lower = mimeType.lowercase().trim()
        if (lower == "application/pdf") return "application/pdf"
        if (lower == "image/png") return "image/png"
        if (lower == "image/webp") return "image/webp"
        if (lower == "image/jpeg" || lower == "image/jpg") return "image/jpeg"
        if (lower == "application/msword") return "application/msword"
        if (lower == "application/vnd.openxmlformats-officedocument.wordprocessingml.document") {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        }
        if (lower == "application/vnd.ms-excel") return "application/vnd.ms-excel"
        if (lower == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") {
            return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        }
        if (lower == "text/plain") return "text/plain"
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "txt" -> "text/plain"
            else -> "image/jpeg"
        }
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}

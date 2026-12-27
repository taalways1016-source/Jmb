package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom

object StudentIdCardConstants {
    /** Official CR80 physical card dimensions in millimeters (ISO/IEC 7810 ID-1). */
    const val CR80_WIDTH_MM = 85.6f
    const val CR80_HEIGHT_MM = 54.0f
    const val CR80_ASPECT_RATIO = CR80_WIDTH_MM / CR80_HEIGHT_MM // ~1.585185f

    /** Official CR80 PDF point dimensions (72 pt per inch, 25.4 mm per inch). */
    const val CR80_WIDTH_PT = 242.65f
    const val CR80_HEIGHT_PT = 153.07f

    /** Configured public verification base URL. */
    const val DEFAULT_VERIFICATION_BASE_URL = "https://jamiahmuhammadiahbadaria.ai.studio"

    const val STATUS_ACTIVE = "ACTIVE"
    const val STATUS_INACTIVE = "INACTIVE"
    const val STATUS_REVOKED = "REVOKED"

    const val CARD_TYPE_GENERATED = "GENERATED"
    const val CARD_TYPE_UPLOADED = "UPLOADED"
}

@IgnoreExtraProperties
data class StudentIdCard(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val academicSession: String = "2026-2027",
    val photoBase64: String = "",
    val photoUrl: String = "",
    val qrToken: String = "",
    val verificationUrl: String = "",
    val status: String = StudentIdCardConstants.STATUS_ACTIVE, // ACTIVE | INACTIVE | REVOKED
    val cardType: String = StudentIdCardConstants.CARD_TYPE_GENERATED, // GENERATED | UPLOADED
    val uploadedCardUrl: String = "",
    val uploadedCardStoragePath: String = "",
    val uploadedCardFileName: String = "",
    val uploadedCardMimeType: String = "",
    val uploadedCardSizeBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isActiveCard: Boolean get() = status == StudentIdCardConstants.STATUS_ACTIVE
    val isRevokedCard: Boolean get() = status == StudentIdCardConstants.STATUS_REVOKED
    val hasUploadedCardFile: Boolean
        get() = cardType == StudentIdCardConstants.CARD_TYPE_UPLOADED &&
            (uploadedCardUrl.isNotBlank() || uploadedCardStoragePath.isNotBlank())
    val isUploadedPdf: Boolean
        get() = uploadedCardMimeType.equals("application/pdf", ignoreCase = true) ||
            uploadedCardFileName.lowercase().endsWith(".pdf")
}

/**
 * Intentionally minimal public verification payload stored at /public_card_verifications/{qrToken}.
 * NEVER contains contact numbers, emails, addresses, DOB, credentials, fees, or internal admin data.
 */
@IgnoreExtraProperties
data class PublicCardVerification(
    @DocumentId val id: String = "",
    val cardId: String = "",
    val studentId: String = "",
    val fullName: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val academicSession: String = "2026-2027",
    val photoBase64: String = "",
    val photoUrl: String = "",
    val status: String = StudentIdCardConstants.STATUS_ACTIVE, // ACTIVE | INACTIVE | REVOKED
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object StudentIdCardHelper {
    private val secureRandom = SecureRandom()
    private val TOKEN_ALPHABET = "0123456789abcdef".toCharArray()

    /**
     * Generates a deterministic document ID scoped to (academicSession, studentId) so duplicate
     * digital ID cards cannot be created for the same student within the same academic session.
     */
    fun cardDocId(studentId: String, academicSession: String): String {
        val cleanSession = academicSession.trim()
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .trim('_')
            .ifBlank { "2026_2027" }
        val cleanStudent = studentId.trim()
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .trim('_')
            .ifBlank { "stu" }
        return "card_${cleanSession}_${cleanStudent}".take(128)
    }

    /**
     * Generates a cryptographically unpredictable 32-character hex token (128 bits of entropy).
     * Encodes zero personally identifiable information inside the QR code itself.
     */
    fun generateVerificationToken(length: Int = 32): String {
        val safeLen = length.coerceIn(24, 64)
        val chars = CharArray(safeLen)
        val bytes = ByteArray(safeLen)
        secureRandom.nextBytes(bytes)
        for (i in 0 until safeLen) {
            chars[i] = TOKEN_ALPHABET[(bytes[i].toInt() and 0xFF) % TOKEN_ALPHABET.size]
        }
        return String(chars)
    }

    fun normalizeBaseUrl(rawBaseUrl: String): String {
        val trimmed = rawBaseUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) return StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL
        return if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun buildVerificationUrl(
        qrToken: String,
        baseUrl: String = StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL,
    ): String {
        val normalizedBase = normalizeBaseUrl(baseUrl)
        val cleanToken = qrToken.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")
        return "$normalizedBase/verify/$cleanToken"
    }

    /**
     * Extracts a verification token from a scanned QR URL (https://.../verify/{token}),
     * custom deep link (jamiah://verify/{token}), or raw alphanumeric token input.
     * Returns null if the string is not a valid token or URL.
     */
    fun extractVerificationToken(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val urlToken = Regex("""/verify/([a-zA-Z0-9_-]{16,128})(?:[/?#]|$)""")
            .find(trimmed)
            ?.groupValues
            ?.getOrNull(1)
        if (!urlToken.isNullOrBlank()) return urlToken

        val queryToken = Regex("""[?&]token=([a-zA-Z0-9_-]{16,128})(?:[&#]|$)""")
            .find(trimmed)
            ?.groupValues
            ?.getOrNull(1)
        if (!queryToken.isNullOrBlank()) return queryToken

        return if (trimmed.matches(Regex("^[a-zA-Z0-9_-]{16,128}$"))) {
            trimmed
        } else {
            null
        }
    }

    fun resolveCardStatus(studentIsActive: Boolean, currentStatus: String? = null): String {
        return when {
            currentStatus == StudentIdCardConstants.STATUS_REVOKED -> StudentIdCardConstants.STATUS_REVOKED
            studentIsActive -> StudentIdCardConstants.STATUS_ACTIVE
            else -> StudentIdCardConstants.STATUS_INACTIVE
        }
    }

    fun normalizeStatusLabel(status: String): String = when (status.uppercase()) {
        StudentIdCardConstants.STATUS_ACTIVE -> "VERIFIED"
        StudentIdCardConstants.STATUS_REVOKED -> "REVOKED"
        else -> "INACTIVE"
    }

    fun buildCardFromStudent(
        student: Student,
        academicSession: String,
        existingCard: StudentIdCard? = null,
        baseUrl: String = StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL,
    ): StudentIdCard {
        val cleanSession = academicSession.trim().ifBlank { "2026-2027" }
        val id = existingCard?.id?.takeIf { it.isNotBlank() } ?: cardDocId(student.id, cleanSession)
        val token = existingCard?.qrToken?.takeIf { it.isNotBlank() } ?: generateVerificationToken()
        val url = buildVerificationUrl(token, baseUrl)
        val status = resolveCardStatus(student.isActive, existingCard?.status)
        return StudentIdCard(
            id = id,
            studentId = student.id,
            studentUid = student.studentUid,
            fullName = student.name.trim(),
            fatherName = student.fatherName.trim(),
            rollNumber = student.rollNumber.trim(),
            classId = student.classId,
            className = student.className.trim(),
            academicSession = cleanSession,
            photoBase64 = student.photoBase64,
            photoUrl = student.photoUrl.trim(),
            qrToken = token,
            verificationUrl = url,
            status = status,
            cardType = existingCard?.cardType?.takeIf { it.isNotBlank() } ?: StudentIdCardConstants.CARD_TYPE_GENERATED,
            uploadedCardUrl = existingCard?.uploadedCardUrl.orEmpty(),
            uploadedCardStoragePath = existingCard?.uploadedCardStoragePath.orEmpty(),
            uploadedCardFileName = existingCard?.uploadedCardFileName.orEmpty(),
            uploadedCardMimeType = existingCard?.uploadedCardMimeType.orEmpty(),
            uploadedCardSizeBytes = existingCard?.uploadedCardSizeBytes ?: 0L,
            createdAt = existingCard?.createdAt,
        )
    }
}

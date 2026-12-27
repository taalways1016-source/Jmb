package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class ChatMessageType {
    TEXT,
    IMAGE,
    PDF,
    VIDEO,
    DOCUMENT;

    companion object {
        fun fromMimeType(mimeType: String?, fileName: String? = null): ChatMessageType {
            val mime = mimeType?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val ext = fileName?.substringAfterLast('.', "")?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return when {
                mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp") -> IMAGE
                mime == "application/pdf" || ext == "pdf" -> PDF
                mime.startsWith("video/") || ext in setOf("mp4", "3gp", "webm", "mkv", "mov") -> VIDEO
                else -> DOCUMENT
            }
        }

        fun fromStorage(raw: String?): ChatMessageType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TEXT
    }
}

@IgnoreExtraProperties
data class ChatDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = "student",
    val subtitle: String = "",
    @field:PropertyName("isActive") @get:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val title: String = "",
    val threadType: String = "DIRECT", // DIRECT | GROUP
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantRoles: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastMessageType: ChatMessageType = ChatMessageType.TEXT,
    val lastSenderUid: String = "",
    val lastSenderName: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "student",
    val recipientUid: String = "",
    val participantUids: List<String> = emptyList(),
    val messageType: ChatMessageType = ChatMessageType.TEXT,
    val text: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L,
    val storagePath: String = "",
    val downloadUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val hasMediaAttachment: Boolean
        get() = messageType != ChatMessageType.TEXT && (storagePath.isNotBlank() || downloadUrl.isNotBlank())
}

data class MediaDownloadSettings(
    val autoDownloadEnabled: Boolean = true,
    val autoDownloadImages: Boolean = true,
    val autoDownloadDocuments: Boolean = true,
    val autoDownloadVideos: Boolean = true,
)

data class LocalMediaRecord(
    val messageId: String,
    val threadId: String,
    val fileName: String,
    val mimeType: String,
    val messageType: ChatMessageType = ChatMessageType.DOCUMENT,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAtMillis: Long,
    val senderName: String = "",
    val userDeletedLocalOnly: Boolean = false,
)

data class MediaTransferProgress(
    val key: String, // messageId or upload temp id
    val fileName: String,
    val progressPercent: Int = 0, // 0..100
    val isUploading: Boolean = false,
    val errorMessage: String? = null,
)

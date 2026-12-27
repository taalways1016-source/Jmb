package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.LocalMediaRecord
import com.example.data.model.MediaDownloadSettings
import com.example.data.model.StudentDocumentDefaults
import com.example.util.PreparedDocumentUpload
import com.example.util.StudentDocumentFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

private val Context.chatMediaDataStore: DataStore<Preferences> by preferencesDataStore(name = "chat_media_prefs")

/**
 * Manages WhatsApp-style automatic & manual media downloads in app-private storage:
 * `filesDir/jmb_received_media/`.
 *
 * Guarantees:
 * - Zero Android storage permissions needed (Google Play Policy compliant).
 * - Automatic duplicate download prevention (checks both DataStore index & non-empty file).
 * - Tracks `userDeletedLocalOnly` flags so deleting a local file does NOT affect Firebase Cloud
 *   Storage, Firestore chat messages, or other recipients, and stops unwanted auto re-download
 *   until the user explicitly taps Re-download.
 */
class LocalMediaStoreManager(context: Context) {

    private val appContext = context.applicationContext
    private val mediaRootDir: File = File(appContext.filesDir, MEDIA_DIR_NAME).apply { mkdirs() }

    private val autoDownloadKey = booleanPreferencesKey("auto_download_enabled")
    private val autoImagesKey = booleanPreferencesKey("auto_download_images")
    private val autoDocsKey = booleanPreferencesKey("auto_download_docs")
    private val autoVideosKey = booleanPreferencesKey("auto_download_videos")
    private val localIndexKey = stringPreferencesKey("local_media_index_json")
    private val deletedLocalIdsKey = stringPreferencesKey("user_deleted_local_ids_json")

    val settingsFlow: Flow<MediaDownloadSettings> = appContext.chatMediaDataStore.data.map { prefs ->
        MediaDownloadSettings(
            autoDownloadEnabled = prefs[autoDownloadKey] ?: true,
            autoDownloadImages = prefs[autoImagesKey] ?: true,
            autoDownloadDocuments = prefs[autoDocsKey] ?: true,
            autoDownloadVideos = prefs[autoVideosKey] ?: true,
        )
    }

    val localRecordsFlow: Flow<Map<String, LocalMediaRecord>> = appContext.chatMediaDataStore.data.map { prefs ->
        parseRecordsJson(prefs[localIndexKey].orEmpty())
            .filterValues { rec ->
                val f = File(rec.localFilePath)
                f.exists() && f.length() > 0L
            }
    }

    val deletedLocalMessageIdsFlow: Flow<Set<String>> = appContext.chatMediaDataStore.data.map { prefs ->
        parseStringSetJson(prefs[deletedLocalIdsKey].orEmpty())
    }

    suspend fun getSettings(): MediaDownloadSettings = settingsFlow.first()

    suspend fun updateSettings(settings: MediaDownloadSettings) {
        appContext.chatMediaDataStore.edit { prefs ->
            prefs[autoDownloadKey] = settings.autoDownloadEnabled
            prefs[autoImagesKey] = settings.autoDownloadImages
            prefs[autoDocsKey] = settings.autoDownloadDocuments
            prefs[autoVideosKey] = settings.autoDownloadVideos
        }
    }

    suspend fun isDownloaded(messageId: String): Boolean {
        if (messageId.isBlank()) return false
        val rec = localRecordsFlow.first()[messageId] ?: return false
        val file = File(rec.localFilePath)
        return file.exists() && file.length() > 0L
    }

    suspend fun isMarkedLocalDeleted(messageId: String): Boolean {
        if (messageId.isBlank()) return false
        return messageId in deletedLocalMessageIdsFlow.first()
    }

    suspend fun shouldAutoDownload(message: ChatMessage, currentUid: String): Boolean {
        if (message.id.isBlank() || !message.hasMediaAttachment) return false
        if (message.senderUid == currentUid) {
            // Keep sender's own local copy skipped if already cached; only auto-download if not locally deleted and missing
            // Wait: normally receivers auto-download incoming media; if already downloaded, skip!
        }
        val settings = getSettings()
        val typeAllowed = when (message.messageType) {
            ChatMessageType.IMAGE -> settings.autoDownloadEnabled && settings.autoDownloadImages
            ChatMessageType.PDF, ChatMessageType.DOCUMENT -> settings.autoDownloadEnabled && settings.autoDownloadDocuments
            ChatMessageType.VIDEO -> settings.autoDownloadEnabled && settings.autoDownloadVideos
            ChatMessageType.TEXT -> false
        }
        if (!typeAllowed) return false
        if (isMarkedLocalDeleted(message.id)) return false
        if (isDownloaded(message.id)) return false
        return true
    }

    fun buildTargetTempFile(messageId: String, fileName: String): File {
        mediaRootDir.mkdirs()
        val safeId = StudentDocumentFileHelper.sanitizeFileName(messageId).take(48)
        val safeName = StudentDocumentFileHelper.sanitizeFileName(fileName).take(90)
        return File(mediaRootDir, "${safeId}_${safeName}.part")
    }

    fun buildTargetFinalFile(message: ChatMessage): File {
        val threadDir = File(mediaRootDir, StudentDocumentFileHelper.sanitizeFileName(message.threadId).ifBlank { "general" })
        threadDir.mkdirs()
        val safeId = StudentDocumentFileHelper.sanitizeFileName(message.id).take(32)
        val safeName = StudentDocumentFileHelper.sanitizeFileName(message.fileName.ifBlank { "attachment" }).take(96)
        return File(threadDir, "${safeId}_${safeName}")
    }

    suspend fun commitDownloadedFile(
        message: ChatMessage,
        tempFile: File,
    ): LocalMediaRecord = withContext(Dispatchers.IO) {
        val finalFile = buildTargetFinalFile(message)
        if (tempFile.absolutePath != finalFile.absolutePath) {
            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
        }
        val record = LocalMediaRecord(
            messageId = message.id,
            threadId = message.threadId,
            fileName = message.fileName.ifBlank { finalFile.name },
            mimeType = message.mimeType,
            messageType = message.messageType,
            localFilePath = finalFile.absolutePath,
            fileSizeBytes = finalFile.length().coerceAtLeast(message.fileSizeBytes),
            downloadedAtMillis = System.currentTimeMillis(),
            senderName = message.senderName,
        )
        appContext.chatMediaDataStore.edit { prefs ->
            val currentMap = parseRecordsJson(prefs[localIndexKey].orEmpty()).toMutableMap()
            currentMap[message.id] = record
            prefs[localIndexKey] = serializeRecordsJson(currentMap)

            val deleted = parseStringSetJson(prefs[deletedLocalIdsKey].orEmpty()).toMutableSet()
            deleted.remove(message.id)
            prefs[deletedLocalIdsKey] = serializeStringSetJson(deleted)
        }
        record
    }

    suspend fun saveLocalCopyFromBytes(
        message: ChatMessage,
        bytes: ByteArray,
    ): LocalMediaRecord = withContext(Dispatchers.IO) {
        val finalFile = buildTargetFinalFile(message)
        FileOutputStream(finalFile).use { it.write(bytes) }
        commitDownloadedFile(message, finalFile)
    }

    /**
     * Deletes ONLY the local file copy on this user's device.
     * Cloud Storage file, Firestore message, and other users' copies remain completely untouched.
     */
    suspend fun deleteLocalCopyOnly(messageId: String): Boolean = withContext(Dispatchers.IO) {
        if (messageId.isBlank()) return@withContext false
        var removed = false
        appContext.chatMediaDataStore.edit { prefs ->
            val currentMap = parseRecordsJson(prefs[localIndexKey].orEmpty()).toMutableMap()
            val existing = currentMap.remove(messageId)
            if (existing != null) {
                val f = File(existing.localFilePath)
                if (f.exists()) {
                    f.delete()
                }
                removed = true
            }
            prefs[localIndexKey] = serializeRecordsJson(currentMap)

            val deleted = parseStringSetJson(prefs[deletedLocalIdsKey].orEmpty()).toMutableSet()
            deleted.add(messageId)
            prefs[deletedLocalIdsKey] = serializeStringSetJson(deleted)
        }
        removed
    }

    suspend fun clearAllLocalMedia(): Int = withContext(Dispatchers.IO) {
        val current = parseRecordsJson(appContext.chatMediaDataStore.data.first()[localIndexKey].orEmpty())
        var count = 0
        current.values.forEach { rec ->
            val f = File(rec.localFilePath)
            if (f.exists() && f.delete()) count++
        }
        mediaRootDir.listFiles()?.forEach { child ->
            if (child.isDirectory) child.deleteRecursively() else child.delete()
        }
        appContext.chatMediaDataStore.edit { prefs ->
            val deleted = parseStringSetJson(prefs[deletedLocalIdsKey].orEmpty()).toMutableSet()
            deleted.addAll(current.keys)
            prefs[localIndexKey] = "{}"
            prefs[deletedLocalIdsKey] = serializeStringSetJson(deleted)
        }
        count
    }

    suspend fun readLocalBytes(record: LocalMediaRecord): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val f = File(record.localFilePath)
            require(f.exists() && f.length() > 0L) { "Local media file is no longer on this device." }
            f.readBytes()
        }
    }

    fun getContentUri(localFilePath: String): Uri {
        val file = File(localFilePath)
        return FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
    }

    fun openLocalFileExternally(record: LocalMediaRecord): Result<Unit> = runCatching {
        val file = File(record.localFilePath)
        require(file.exists() && file.length() > 0L) { "File not downloaded locally yet." }
        val uri = getContentUri(record.localFilePath)
        val mime = record.mimeType.ifBlank {
            StudentDocumentDefaults.normalizeMimeType(record.fileName, "")
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(
            Intent.createChooser(intent, "Open ${record.fileName}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun shareLocalFile(record: LocalMediaRecord): Result<Unit> = runCatching {
        val file = File(record.localFilePath)
        require(file.exists() && file.length() > 0L) { "File not downloaded locally yet." }
        val uri = getContentUri(record.localFilePath)
        val mime = record.mimeType.ifBlank {
            StudentDocumentDefaults.normalizeMimeType(record.fileName, "")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, record.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        appContext.startActivity(
            Intent.createChooser(shareIntent, "Share ${record.fileName}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    suspend fun prepareChatAttachmentFromUri(uri: Uri): Result<PreparedDocumentUpload> = withContext(Dispatchers.IO) {
        runCatching {
            val rawName = StudentDocumentFileHelper.queryDisplayName(appContext, uri).ifBlank { "attachment" }
            val reportedSize = try {
                appContext.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else null
                    } else null
                }
            } catch (_: Exception) {
                null
            }
            if (reportedSize != null && reportedSize > MAX_CHAT_FILE_BYTES) {
                throw IllegalArgumentException(
                    "File too large (${StudentDocumentDefaults.formatFileSize(reportedSize)}). Max limit is 25 MB."
                )
            }

            val resolvedMime = appContext.contentResolver.getType(uri).orEmpty().trim()
            val bytes = appContext.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_CHAT_FILE_BYTES) {
                        throw IllegalArgumentException("File exceeds 25 MB chat media limit.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: throw IllegalStateException("Unable to read selected file.")

            require(bytes.isNotEmpty()) { "Selected file is empty." }

            val magicMime = StudentDocumentDefaults.detectMimeTypeFromMagicBytes(bytes)
            val effectiveMime = when {
                resolvedMime.isNotBlank() && resolvedMime != "application/octet-stream" && resolvedMime != "*/*" -> resolvedMime
                !magicMime.isNullOrBlank() -> magicMime
                else -> inferChatMimeFromExtension(rawName)
            }
            require(isAllowedChatMime(effectiveMime, rawName)) {
                "Unsupported file format ('$rawName'). Supported: Images, Videos, PDF, Word, Excel, PowerPoint, Text."
            }

            val safeName = ensureExtensionForChat(rawName, effectiveMime)
            PreparedDocumentUpload(
                fileName = safeName,
                mimeType = effectiveMime,
                fileSizeBytes = bytes.size.toLong(),
                rawBytes = bytes,
            )
        }
    }

    private fun inferChatMimeFromExtension(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "pdf" -> "application/pdf"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4", "m4v" -> "video/mp4"
            "3gp" -> "video/3gpp"
            "webm" -> "video/webm"
            "mov", "mkv" -> "video/mp4"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "txt" -> "text/plain"
            else -> "application/octet-stream"
        }
    }

    private fun isAllowedChatMime(mime: String, name: String): Boolean {
        val lower = mime.lowercase()
        if (lower.startsWith("image/") || lower.startsWith("video/") || lower == "application/pdf" || lower == "text/plain") {
            return true
        }
        if (lower.startsWith("application/msword") ||
            lower.startsWith("application/vnd.openxmlformats-officedocument") ||
            lower.startsWith("application/vnd.ms-")
        ) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("pdf", "jpg", "jpeg", "png", "webp", "gif", "mp4", "3gp", "webm", "mov", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt")
    }

    private fun ensureExtensionForChat(name: String, mime: String): String {
        if (name.contains('.')) return name
        val ext = when {
            mime == "application/pdf" -> "pdf"
            mime.startsWith("image/png") -> "png"
            mime.startsWith("image/webp") -> "webp"
            mime.startsWith("image/") -> "jpg"
            mime.startsWith("video/") -> "mp4"
            mime == "text/plain" -> "txt"
            else -> "dat"
        }
        return "$name.$ext"
    }

    private fun parseRecordsJson(raw: String): Map<String, LocalMediaRecord> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = linkedMapOf<String, LocalMediaRecord>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val obj = root.optJSONObject(id) ?: continue
                val typeStr = obj.optString("messageType", ChatMessageType.DOCUMENT.name)
                result[id] = LocalMediaRecord(
                    messageId = id,
                    threadId = obj.optString("threadId"),
                    fileName = obj.optString("fileName"),
                    mimeType = obj.optString("mimeType"),
                    messageType = ChatMessageType.fromStorage(typeStr),
                    localFilePath = obj.optString("localFilePath"),
                    fileSizeBytes = obj.optLong("fileSizeBytes"),
                    downloadedAtMillis = obj.optLong("downloadedAtMillis"),
                    senderName = obj.optString("senderName"),
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeRecordsJson(map: Map<String, LocalMediaRecord>): String {
        val root = JSONObject()
        map.forEach { (id, rec) ->
            root.put(
                id,
                JSONObject().apply {
                    put("threadId", rec.threadId)
                    put("fileName", rec.fileName)
                    put("mimeType", rec.mimeType)
                    put("messageType", rec.messageType.name)
                    put("localFilePath", rec.localFilePath)
                    put("fileSizeBytes", rec.fileSizeBytes)
                    put("downloadedAtMillis", rec.downloadedAtMillis)
                    put("senderName", rec.senderName)
                }
            )
        }
        return root.toString()
    }

    private fun parseStringSetJson(raw: String): Set<String> {
        if (raw.isBlank()) return emptySet()
        return try {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun serializeStringSetJson(set: Set<String>): String {
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        return arr.toString()
    }

    companion object {
        const val MEDIA_DIR_NAME = "jmb_received_media"
        const val MAX_CHAT_FILE_BYTES = 25L * 1024L * 1024L
    }
}

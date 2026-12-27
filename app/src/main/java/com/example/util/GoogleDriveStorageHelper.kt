package com.example.util

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object GoogleDriveStorageHelper {
    private const val TAG = "GoogleDriveStorage"
    private const val DRIVE_API_BASE = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"

    data class DriveUploadResult(
        val fileId: String,
        val webContentLink: String,
        val webViewLink: String,
    )

    @Volatile
    private var sessionAccessToken: String = ""

    fun setSessionAccessToken(token: String) {
        sessionAccessToken = token.trim()
    }

    fun clearSessionAccessToken() {
        sessionAccessToken = ""
    }

    fun getActiveAccessToken(): String =
        sessionAccessToken.ifBlank { getDriveTokenFromSecrets().trim() }

    fun isConfigured(): Boolean {
        val token = getActiveAccessToken()
        return token.isNotBlank() && token != "simulated_drive_token"
    }

    suspend fun uploadFileToDrive(
        studentId: String,
        categoryName: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
        authToken: String = getActiveAccessToken(),
    ): Result<DriveUploadResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(studentId.isNotBlank()) { "Student ID is required for Google Drive folder organization." }
            require(fileBytes.isNotEmpty()) { "File content cannot be empty." }

            val token = authToken.trim()
            require(token.isNotBlank() && token != "simulated_drive_token") {
                "Google Drive OAuth access is not configured yet. Connect Google Drive OAuth (drive.file scope) before uploading student documents."
            }

            // Real Google Drive API v3 Multipart Upload
            val studentFolderId = getOrCreateStudentFolder(studentId, token)
            val boundary = "JMB_DRIVE_BOUNDARY_${System.currentTimeMillis()}"
            val url = URL(DRIVE_UPLOAD_BASE)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }

            val metadataJson = """
                {
                  "name": "${escapeJsonString(fileName)}",
                  "mimeType": "${escapeJsonString(mimeType)}",
                  "parents": ["${escapeJsonString(studentFolderId)}"],
                  "description": "Jamiah Muhammadia Badaria Student Document - Student ID: ${escapeJsonString(studentId)}, Category: ${escapeJsonString(categoryName)}"
                }
            """.trimIndent()

            val bodyStream = ByteArrayOutputStream().apply {
                writer(Charsets.UTF_8).use { w ->
                    w.write("--$boundary\r\n")
                    w.write("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                    w.write(metadataJson)
                    w.write("\r\n--$boundary\r\n")
                    w.write("Content-Type: $mimeType\r\n")
                    w.write("Content-Transfer-Encoding: binary\r\n\r\n")
                    w.flush()
                }
                write(fileBytes)
                writer(Charsets.UTF_8).use { w ->
                    w.write("\r\n--$boundary--\r\n")
                    w.flush()
                }
            }

            conn.outputStream.use { os ->
                os.write(bodyStream.toByteArray())
            }

            val responseCode = conn.responseCode
            val responseText = if (responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                val errText = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Unknown Drive error"
                throw IllegalStateException("Google Drive upload failed (HTTP $responseCode): $errText")
            }
            conn.disconnect()

            val fileId = parseJsonField(responseText, "id") ?: throw IllegalStateException("Google Drive response missing file ID.")
            val webContentLink = parseJsonField(responseText, "webContentLink") ?: "https://drive.google.com/uc?id=$fileId&export=download"
            val webViewLink = parseJsonField(responseText, "webViewLink") ?: "https://drive.google.com/file/d/$fileId/view"

            DriveUploadResult(fileId = fileId, webContentLink = webContentLink, webViewLink = webViewLink)
        }
    }

    suspend fun downloadFileFromDrive(
        fileId: String,
        authToken: String = getActiveAccessToken(),
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            require(fileId.isNotBlank()) { "Google Drive file ID is required." }
            if (fileId.startsWith("gdrive_file_")) {
                throw IllegalStateException(
                    "This older record was saved without real file data (legacy Drive simulation). Please ask Administration to re-upload this document."
                )
            }
            val token = authToken.trim()
            require(token.isNotBlank() && token != "simulated_drive_token") {
                "Google Drive access token is not configured to download this legacy Drive file."
            }

            val url = URL("$DRIVE_API_BASE/$fileId?alt=media")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $token")
            }

            val responseCode = conn.responseCode
            if (responseCode in 200..299) {
                val bytes = conn.inputStream.use { it.readBytes() }
                conn.disconnect()
                require(bytes.isNotEmpty()) { "Downloaded Google Drive file is empty." }
                bytes
            } else {
                val errText = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Unknown download error"
                conn.disconnect()
                throw IllegalStateException("Google Drive download failed (HTTP $responseCode): $errText")
            }
        }
    }

    suspend fun deleteFileFromDrive(
        fileId: String,
        authToken: String = getActiveAccessToken(),
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val token = authToken.trim()
            if (fileId.isBlank() || fileId.startsWith("gdrive_file_") || token.isBlank() || token == "simulated_drive_token") {
                return@runCatching
            }
            val url = URL("$DRIVE_API_BASE/$fileId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                setRequestProperty("Authorization", "Bearer $token")
            }
            val responseCode = conn.responseCode
            conn.disconnect()
            if (responseCode !in 200..299) {
                Log.w(TAG, "Google Drive delete file $fileId returned HTTP $responseCode")
            }
        }
    }

    private suspend fun getOrCreateStudentFolder(studentId: String, token: String): String {
        val rootFolderId = findOrCreateFolder("JMB STUDENT DOCUMENTS", "root", token)
        return findOrCreateFolder("Student ID $studentId", rootFolderId, token)
    }

    private suspend fun findOrCreateFolder(folderName: String, parentId: String, token: String): String {
        val query = "name = '$folderName' and mimeType = 'application/vnd.google-apps.folder' and '$parentId' in parents and trashed = false"
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchUrl = URL("$DRIVE_API_BASE?q=$encodedQuery&fields=files(id,name)")
        val conn = (searchUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $token")
        }
        val responseText = if (conn.responseCode in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else "{}"
        conn.disconnect()

        val existingId = parseJsonField(responseText, "id")
        if (!existingId.isNullOrBlank()) return existingId

        val createUrl = URL(DRIVE_API_BASE)
        val createConn = (createUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        val json = """
            {
              "name": "$folderName",
              "mimeType": "application/vnd.google-apps.folder",
              "parents": ["$parentId"]
            }
        """.trimIndent()
        createConn.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        val createResp = if (createConn.responseCode in 200..299) {
            createConn.inputStream.bufferedReader().use { it.readText() }
        } else "{}"
        createConn.disconnect()

        return parseJsonField(createResp, "id") ?: "root"
    }

    private fun getDriveTokenFromSecrets(): String {
        return runCatching {
            val field = BuildConfig::class.java.getField("GOOGLE_DRIVE_ACCESS_TOKEN")
            field.get(null) as? String ?: ""
        }.getOrDefault("")
    }

    private fun escapeJsonString(raw: String): String =
        raw.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ")

    private fun parseJsonField(json: String, fieldName: String): String? {
        val pattern = "\"$fieldName\"\\s*:\\s*\"([^\"]+)\"".toRegex()
        val match = pattern.find(json)
        return match?.groups?.get(1)?.value
    }
}

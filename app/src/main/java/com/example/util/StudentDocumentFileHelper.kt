package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.StudentIdCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class PreparedDocumentUpload(
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val rawBytes: ByteArray,
    val storageMode: String = StudentDocument.STORAGE_INLINE,
    val inlineDataBase64: String = "",
    val chunks: List<String> = emptyList(),
)

data class RenderedPdfPage(
    val bitmap: Bitmap,
    val pageCount: Int,
    val pageWidthPt: Int,
    val pageHeightPt: Int,
)

data class PdfPageSize(
    val index: Int,
    val widthPt: Int,
    val heightPt: Int,
) {
    val aspectRatio: Float
        get() = (widthPt.coerceAtLeast(1).toFloat() / heightPt.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4f)
}

/**
 * Thread-safe session wrapping a single [PdfRenderer] instance for smooth continuous vertical
 * scrolling across all pages without re-parsing the PDF file on every page.
 */
class PdfDocumentSession private constructor(
    private val tempFile: File,
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    val pageSizes: List<PdfPageSize>,
) : Closeable {
    private val mutex = Mutex()

    @Volatile
    private var isClosed = false

    val pageCount: Int get() = pageSizes.size

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (isClosed || pageIndex !in pageSizes.indices) return@withLock null
            try {
                renderer.openPage(pageIndex).use { page ->
                    val pageW = page.width.coerceAtLeast(1)
                    val pageH = page.height.coerceAtLeast(1)
                    val ratio = pageH.toFloat() / pageW.toFloat()
                    val width = targetWidthPx.coerceIn(600, 1800)
                    val height = (width * ratio).toInt().coerceIn(300, 2800)
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    override fun close() {
        if (isClosed) return
        isClosed = true
        runCatching { renderer.close() }
        runCatching { pfd.close() }
        runCatching { tempFile.delete() }
    }

    companion object {
        fun open(context: Context, pdfBytes: ByteArray): Result<PdfDocumentSession> = runCatching {
            require(pdfBytes.isNotEmpty()) { "PDF file is empty." }
            val tempFile = File(context.cacheDir, "pdf_session_${System.nanoTime()}.pdf")
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                FileOutputStream(tempFile).use { it.write(pdfBytes) }
                pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                val count = renderer.pageCount
                require(count > 0) { "This PDF contains no readable pages." }
                val sizes = (0 until count).map { idx ->
                    renderer.openPage(idx).use { page ->
                        PdfPageSize(
                            index = idx,
                            widthPt = page.width.coerceAtLeast(1),
                            heightPt = page.height.coerceAtLeast(1),
                        )
                    }
                }
                PdfDocumentSession(
                    tempFile = tempFile,
                    pfd = pfd,
                    renderer = renderer,
                    pageSizes = sizes,
                )
            } catch (e: Exception) {
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
                runCatching { tempFile.delete() }
                throw IllegalStateException("Unable to open PDF document: ${e.localizedMessage ?: "Invalid or corrupted PDF."}", e)
            }
        }
    }
}

object StudentDocumentFileHelper {

    private const val SOFT_IMAGE_OPTIMIZE_THRESHOLD_BYTES = 1_536 * 1024 // Compress raster images > 1.5 MB for fast JMB Storage writes

    fun queryDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "document"
        } catch (_: Exception) {
            uri.lastPathSegment?.substringAfterLast('/') ?: "document"
        }
    }

    private fun queryFileSize(context: Context, uri: Uri): Long? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }

    fun encodeForJmbVault(rawBytes: ByteArray): Triple<String, String, List<String>> {
        require(rawBytes.isNotEmpty()) { "Document content is empty." }
        require(rawBytes.size.toLong() <= StudentDocument.MAX_FILE_BYTES) {
            "File is too large (${StudentDocumentDefaults.formatFileSize(rawBytes.size.toLong())}). Maximum JMB Document Vault size is ${StudentDocumentDefaults.formatFileSize(StudentDocument.MAX_FILE_BYTES)}."
        }
        val encoded = android.util.Base64.encodeToString(rawBytes, android.util.Base64.NO_WRAP)
        require(encoded.isNotBlank()) { "Failed to encode document bytes for JMB Storage." }
        return if (encoded.length <= StudentDocument.INLINE_BASE64_MAX_CHARS) {
            Triple(StudentDocument.STORAGE_INLINE, encoded, emptyList())
        } else {
            val chunks = encoded.chunked(StudentDocument.CHUNK_BASE64_SIZE)
            require(chunks.size <= StudentDocument.MAX_CHUNKS) {
                "Encoded document requires ${chunks.size} chunks (maximum ${StudentDocument.MAX_CHUNKS} supported by JMB Storage)."
            }
            Triple(StudentDocument.STORAGE_CHUNKED, "", chunks)
        }
    }

    fun prepareUploadFromBytes(
        fileName: String,
        mimeType: String,
        rawBytes: ByteArray,
    ): Result<PreparedDocumentUpload> = runCatching {
        val rawName = fileName.trim().ifBlank { "document" }
        require(rawBytes.isNotEmpty()) { "Selected file is empty (0 bytes)." }

        val magicMime = StudentDocumentDefaults.detectMimeTypeFromMagicBytes(rawBytes)
        val trimmedMime = mimeType.trim()
        val effectiveMimeCandidate = when {
            trimmedMime.isNotBlank() &&
                trimmedMime != "application/octet-stream" &&
                trimmedMime != "*/*" -> trimmedMime
            !magicMime.isNullOrBlank() -> magicMime
            else -> ""
        }

        val candidateName = if (!rawName.contains('.') && !magicMime.isNullOrBlank()) {
            StudentDocumentDefaults.ensureFileExtension(rawName, magicMime)
        } else rawName

        val mimeAllowed = StudentDocumentDefaults.isAllowedFile(candidateName, effectiveMimeCandidate) ||
            (!magicMime.isNullOrBlank() && magicMime in StudentDocumentDefaults.ALLOWED_MIME_TYPES)
        require(mimeAllowed) {
            "Unsupported file format ('$rawName'). Please choose PDF, JPG, JPEG, PNG, WEBP, DOC, DOCX, XLS, XLSX, or TXT."
        }

        val normalizedMime = when {
            effectiveMimeCandidate in StudentDocumentDefaults.ALLOWED_MIME_TYPES ->
                StudentDocumentDefaults.normalizeMimeType(candidateName, effectiveMimeCandidate)
            !magicMime.isNullOrBlank() -> magicMime
            else -> StudentDocumentDefaults.normalizeMimeType(candidateName, effectiveMimeCandidate)
        }

        val (processedBytes, finalMime) = if (
            normalizedMime.startsWith("image/") &&
            rawBytes.size > SOFT_IMAGE_OPTIMIZE_THRESHOLD_BYTES
        ) {
            val optimized = optimizeLargeImageBytes(rawBytes)
            if (optimized.size < rawBytes.size) optimized to "image/jpeg" else rawBytes to normalizedMime
        } else {
            rawBytes to normalizedMime
        }

        require(processedBytes.size.toLong() <= StudentDocument.MAX_FILE_BYTES) {
            "File is too large (${StudentDocumentDefaults.formatFileSize(processedBytes.size.toLong())}). Maximum allowed size in JMB Document Vault is ${StudentDocumentDefaults.formatFileSize(StudentDocument.MAX_FILE_BYTES)}."
        }

        val ensuredName = StudentDocumentDefaults.ensureFileExtension(
            fileName = if (finalMime == "image/jpeg" && processedBytes !== rawBytes && candidateName.endsWith(".png", true)) {
                candidateName.dropLast(4) + ".jpg"
            } else candidateName,
            mimeType = finalMime,
        )

        val (storageMode, inlineBase64, chunks) = encodeForJmbVault(processedBytes)
        PreparedDocumentUpload(
            fileName = ensuredName,
            mimeType = finalMime,
            fileSizeBytes = processedBytes.size.toLong(),
            rawBytes = processedBytes,
            storageMode = storageMode,
            inlineDataBase64 = inlineBase64,
            chunks = chunks,
        )
    }

    fun prepareUploadFromUri(
        context: Context,
        uri: Uri,
        fallbackExtension: String = "jpg",
    ): Result<PreparedDocumentUpload> = runCatching {
        val rawName = queryDisplayName(context, uri).ifBlank { "document.$fallbackExtension" }
        val reportedSize = queryFileSize(context, uri)
        if (reportedSize != null && reportedSize > 25L * 1024L * 1024L) {
            throw IllegalArgumentException(
                "Selected file is too large (${StudentDocumentDefaults.formatFileSize(reportedSize)}). Please choose a file under ${StudentDocumentDefaults.formatFileSize(StudentDocument.MAX_FILE_BYTES)}."
            )
        }

        val resolvedMimeRaw = context.contentResolver.getType(uri).orEmpty().trim()
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(chunk)
                if (read <= 0) break
                total += read
                if (total > 25L * 1024L * 1024L) {
                    throw IllegalArgumentException("File exceeds 25 MB read limit and cannot be processed.")
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: throw IllegalStateException("Unable to read the selected file. Please check file permissions or pick a local copy.")

        prepareUploadFromBytes(
            fileName = rawName,
            mimeType = resolvedMimeRaw,
            rawBytes = rawBytes,
        ).getOrThrow()
    }

    private fun optimizeLargeImageBytes(rawBytes: ByteArray): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxDim = 2000
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return rawBytes
        val upright = applyExifOrientation(rawBytes, decoded)
        return try {
            var quality = 86
            var out = ByteArrayOutputStream()
            upright.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val targetMax = StudentDocument.MAX_FILE_BYTES.toInt().coerceAtMost(2_400_000)
            while (out.size() > targetMax && quality > 46) {
                quality -= 8
                out = ByteArrayOutputStream()
                upright.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            out.toByteArray()
        } finally {
            if (!upright.isRecycled) upright.recycle()
        }
    }

    fun renderPdfPage(
        context: Context,
        pdfBytes: ByteArray,
        pageIndex: Int = 0,
        targetWidthPx: Int = 1240,
    ): RenderedPdfPage? {
        var tempFile: File? = null
        return try {
            tempFile = File(context.cacheDir, "doc_preview_${System.nanoTime()}.pdf")
            FileOutputStream(tempFile).use { it.write(pdfBytes) }
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount
                    if (count <= 0) return null
                    val safeIdx = pageIndex.coerceIn(0, count - 1)
                    renderer.openPage(safeIdx).use { page ->
                        val pageW = page.width.coerceAtLeast(1)
                        val pageH = page.height.coerceAtLeast(1)
                        // Preserve exact natural PDF page proportions (portrait, landscape, A4, letter, receipt, etc.)
                        val ratio = pageH.toFloat() / pageW.toFloat()
                        val width = targetWidthPx.coerceIn(520, 1600)
                        val height = (width * ratio).toInt().coerceIn(320, 2600)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        RenderedPdfPage(
                            bitmap = bmp,
                            pageCount = count,
                            pageWidthPt = pageW,
                            pageHeightPt = pageH,
                        )
                    }
                }
            }
        } catch (_: Exception) {
            null
        } finally {
            tempFile?.delete()
        }
    }

    fun renderPdfPageBitmap(
        context: Context,
        pdfBytes: ByteArray,
        pageIndex: Int = 0,
        targetWidthPx: Int = 1080,
    ): Pair<Bitmap?, Int> {
        val rendered = renderPdfPage(context, pdfBytes, pageIndex, targetWidthPx)
        return rendered?.bitmap to (rendered?.pageCount ?: 0)
    }

    fun decodeImageBitmap(bytes: ByteArray, maxDim: Int = 2048): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return null
        applyExifOrientation(bytes, decoded)
    } catch (_: Exception) {
        null
    }

    private fun applyExifOrientation(bytes: ByteArray, bitmap: Bitmap): Bitmap {
        return try {
            val exif = ExifInterface(ByteArrayInputStream(bytes))
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                else -> return bitmap
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap && !bitmap.isRecycled) {
                bitmap.recycle()
            }
            rotated
        } catch (_: Exception) {
            bitmap
        }
    }

    fun exportDocumentToDownloads(
        context: Context,
        doc: StudentDocument,
        bytes: ByteArray,
    ): Result<Uri> = runCatching {
        val safeFile = sanitizeFileName("${doc.rollNumber}_${doc.categoryName}_${doc.fileName}")
        val mime = StudentDocumentDefaults.normalizeMimeType(safeFile, doc.mimeType)
        saveBytesToDownloads(
            context = context,
            fileName = safeFile,
            mimeType = mime,
            bytes = bytes,
            subDir = "JamiahBadaria/Documents",
        )
    }

    fun exportStudentIdCardFileToDownloads(
        context: Context,
        card: StudentIdCard,
        bytes: ByteArray,
    ): Result<Uri> = runCatching {
        val fallbackExt = if (card.isUploadedPdf) "pdf" else "jpg"
        val baseName = card.uploadedCardFileName.ifBlank {
            "IDCard_${card.rollNumber.ifBlank { card.studentId }}.$fallbackExt"
        }
        val safeFile = sanitizeFileName("${card.rollNumber}_${baseName}")
        val mime = StudentDocumentDefaults.normalizeMimeType(safeFile, card.uploadedCardMimeType)
        saveBytesToDownloads(
            context = context,
            fileName = safeFile,
            mimeType = mime,
            bytes = bytes,
            subDir = "JamiahBadaria/IDCards",
        )
    }

    fun exportBulkDocumentsZip(
        context: Context,
        items: List<Pair<StudentDocument, ByteArray>>,
    ): Result<Uri> = runCatching {
        require(items.isNotEmpty()) { "Select at least one document to export." }
        val baos = ByteArrayOutputStream()
        val usedPaths = mutableSetOf<String>()
        ZipOutputStream(baos).use { zos ->
            items.forEachIndexed { idx, (doc, bytes) ->
                val folder = sanitizeFileName("${doc.rollNumber}_${doc.studentName}").take(48)
                val baseName = sanitizeFileName("${doc.categoryName}_${doc.fileName}")
                var entryName = "$folder/$baseName"
                if (!usedPaths.add(entryName)) {
                    entryName = "$folder/${idx + 1}_$baseName"
                    usedPaths.add(entryName)
                }
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        val zipName = "Jamiah_Student_Documents_${System.currentTimeMillis()}.zip"
        saveBytesToDownloads(
            context = context,
            fileName = zipName,
            mimeType = "application/zip",
            bytes = baos.toByteArray(),
            subDir = "JamiahBadaria/Documents",
        )
    }

    fun openDocumentWithExternalApp(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): Result<Unit> = runCatching {
        val cacheDir = File(context.cacheDir, "documents").apply { mkdirs() }
        val outFile = File(cacheDir, sanitizeFileName(fileName))
        FileOutputStream(outFile).use { it.write(bytes) }
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, StudentDocumentDefaults.normalizeMimeType(fileName, mimeType))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open $fileName").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareDocument(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): Result<Unit> = runCatching {
        val cacheDir = File(context.cacheDir, "documents").apply { mkdirs() }
        val outFile = File(cacheDir, sanitizeFileName(fileName))
        FileOutputStream(outFile).use { it.write(bytes) }
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val normalizedMime = StudentDocumentDefaults.normalizeMimeType(fileName, mimeType)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = normalizedMime
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share $fileName").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun saveBytesToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        subDir: String,
    ): Uri {
        val cacheDir = File(context.cacheDir, "documents").apply { mkdirs() }
        val localFile = File(cacheDir, fileName)
        FileOutputStream(localFile).use { it.write(bytes) }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$subDir")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create download entry.")
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", localFile)
        }
    }

    fun sanitizeFileName(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9._-]+"), "_").trim('_').ifBlank { "document" }
}

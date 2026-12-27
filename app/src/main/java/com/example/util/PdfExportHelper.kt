package com.example.util

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.EasyPaisaSettings
import com.example.data.model.FeeRecord
import com.example.data.model.FeeVoucherHelper
import com.example.data.model.SubjectMark
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class MarksheetPdfData(
    val instituteName: String,
    val examName: String,
    val academicYear: String,
    val studentName: String,
    val fatherName: String,
    val rollNumber: String,
    val className: String,
    val subjectMarks: List<SubjectMark>,
    val totalMarks: Double,
    val obtainedMarks: Double,
    val percentage: Double,
    val grade: String,
    val passFailStatus: String,
    val urduDivision: String = "",
    val district: String = "",
    val sessionName: String = "",
)

object PdfExportHelper {

    private val isExportInProgress = AtomicBoolean(false)

    private inline fun <T> withSingleExportLock(block: () -> T): Result<T> {
        if (!isExportInProgress.compareAndSet(false, true)) {
            return Result.failure(IllegalStateException("PDF export is already in progress."))
        }
        return try {
            Result.success(block())
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            isExportInProgress.set(false)
        }
    }

    fun generateAndShareMarksheet(context: Context, data: MarksheetPdfData): Result<Uri> = withSingleExportLock {
        val doc = buildSingleMarksheetPdf(context, data)
        val uri = try {
            val safeRoll = data.rollNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val fileName = "ResultCard_${safeRoll}_${System.currentTimeMillis()}.pdf"
            saveAndGetShareUri(context, doc, fileName, mimeType = "application/pdf")
        } finally {
            doc.close()
        }
        openOrShareFile(context, uri, "application/pdf", "Result Card - ${data.studentName}")
        uri
    }

    /**
     * Generates print-ready individual Official Urdu Result Card PDFs for every student in [cards],
     * bundles them into a single ZIP file, saves it cleanly, and returns/shares the ZIP Uri.
     */
    fun generateAndShareClassResultCardsZip(
        context: Context,
        examName: String,
        className: String,
        cards: List<MarksheetPdfData>,
    ): Result<Uri> = withSingleExportLock {
        val zipFile = createClassResultCardsZipFile(context, examName, className, cards).getOrThrow()
        copyToPublicDownloads(context, zipFile, zipFile.name, "application/zip")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
        openOrShareFile(context, uri, "application/zip", "Result Cards ZIP - $className ($examName)")
        uri
    }

    fun createClassResultCardsZipFile(
        context: Context,
        examName: String,
        className: String,
        cards: List<MarksheetPdfData>,
    ): Result<File> = runCatching {
        require(cards.isNotEmpty()) { "No finalized result cards available to export." }
        val safeExam = examName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Exam" }
        val safeClass = className.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Class" }
        val zipFileName = "Jamiah_${safeClass}_${safeExam}_${System.currentTimeMillis()}.zip"

        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val zipFile = File(dir, zipFileName)
        val usedNames = mutableSetOf<String>()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            cards.forEachIndexed { idx, card ->
                val doc = buildSingleMarksheetPdf(context, card)
                val baseRoll = card.rollNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val baseName = card.studentName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
                var entryName = "ResultCard_${baseRoll}_${baseName}.pdf"
                if (!usedNames.add(entryName)) {
                    entryName = "ResultCard_${baseRoll}_${idx + 1}.pdf"
                    usedNames.add(entryName)
                }
                zos.putNextEntry(ZipEntry(entryName))
                doc.writeTo(zos)
                zos.closeEntry()
                doc.close()
            }
        }
        zipFile
    }

    fun createSingleMarksheetPdfFile(context: Context, data: MarksheetPdfData): Result<File> = runCatching {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeRoll = data.rollNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "ResultCard_${safeRoll}.pdf")
        val doc = buildSingleMarksheetPdf(context, data)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        file
    }

    fun generateAndShareFeeReceipt(
        context: Context,
        instituteName: String,
        fee: FeeRecord,
        easyPaisaSettings: EasyPaisaSettings? = null,
    ): Result<Uri> = generateAndShareFeeVoucher(context, instituteName, fee, easyPaisaSettings)

    fun generateAndShareFeeVoucher(
        context: Context,
        instituteName: String,
        fee: FeeRecord,
        easyPaisaSettings: EasyPaisaSettings? = null,
    ): Result<Uri> = withSingleExportLock {
        val doc = PdfDocument()
        val uri = try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            drawFeeVoucherPage(context, page.canvas, instituteName, fee, easyPaisaSettings)
            doc.finishPage(page)

            val safeTag = fee.voucherNumber.ifBlank { fee.rollNumber }
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .ifBlank { "Voucher" }
            val fileName = "FeeVoucher_${safeTag}_${System.currentTimeMillis()}.pdf"
            saveAndGetShareUri(context, doc, fileName, mimeType = "application/pdf")
        } finally {
            doc.close()
        }
        openOrShareFile(context, uri, "application/pdf", "Fee Voucher - ${fee.studentName}")
        uri
    }

    fun printFeeVoucher(
        context: Context,
        instituteName: String,
        fee: FeeRecord,
        easyPaisaSettings: EasyPaisaSettings? = null,
    ): Result<Unit> = runCatching {
        val activity = findActivityContext(context)
            ?: throw IllegalStateException("Printing requires an active screen context.")
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: throw IllegalStateException("Print service is not available on this device.")
        val jobName = "FeeVoucher_${fee.voucherNumber.ifBlank { fee.rollNumber }}"

        val adapter = object : PrintDocumentAdapter() {
            private var pdfDoc: PrintedPdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                pdfDoc = PrintedPdfDocument(activity, newAttributes)
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                val doc = pdfDoc ?: run {
                    callback.onWriteFailed("Print document was not initialized.")
                    return
                }
                try {
                    val page = doc.startPage(0)
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        doc.close()
                        pdfDoc = null
                        return
                    }
                    val scaleX = page.canvas.width.toFloat() / 595f
                    val scaleY = page.canvas.height.toFloat() / 842f
                    val scale = minOf(scaleX, scaleY)
                    page.canvas.save()
                    page.canvas.scale(scale, scale)
                    drawFeeVoucherPage(activity, page.canvas, instituteName, fee, easyPaisaSettings)
                    page.canvas.restore()
                    doc.finishPage(page)

                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage ?: "Print write error")
                } finally {
                    doc.close()
                    pdfDoc = null
                }
            }
        }

        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun generateAndShareBulkVouchersPdf(
        context: Context,
        instituteName: String,
        vouchers: List<FeeRecord>,
        easyPaisaSettings: EasyPaisaSettings? = null,
        reportLabel: String = "BulkFeeVouchers",
    ): Result<Uri> = withSingleExportLock {
        require(vouchers.isNotEmpty()) { "No fee vouchers available to export." }
        val doc = PdfDocument()
        val uri = try {
            vouchers.forEachIndexed { idx, fee ->
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                val page = doc.startPage(pageInfo)
                drawFeeVoucherPage(context, page.canvas, instituteName, fee, easyPaisaSettings)
                doc.finishPage(page)
            }
            val safeLabel = reportLabel.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "FeeVouchers" }
            val fileName = "${safeLabel}_${vouchers.size}_${System.currentTimeMillis()}.pdf"
            saveAndGetShareUri(context, doc, fileName, mimeType = "application/pdf")
        } finally {
            doc.close()
        }
        openOrShareFile(context, uri, "application/pdf", "$reportLabel (${vouchers.size} Vouchers)")
        uri
    }

    fun generateAndShareBulkVouchersZip(
        context: Context,
        instituteName: String,
        vouchers: List<FeeRecord>,
        easyPaisaSettings: EasyPaisaSettings? = null,
        archiveLabel: String = "FeeVouchers",
    ): Result<Uri> = withSingleExportLock {
        require(vouchers.isNotEmpty()) { "No fee vouchers available to export." }
        val safeLabel = archiveLabel.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "FeeVouchers" }
        val zipFileName = "Jamiah_${safeLabel}_${vouchers.size}_${System.currentTimeMillis()}.zip"
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val zipFile = File(dir, zipFileName)
        val usedNames = mutableSetOf<String>()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            vouchers.forEachIndexed { idx, fee ->
                val doc = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = doc.startPage(pageInfo)
                drawFeeVoucherPage(context, page.canvas, instituteName, fee, easyPaisaSettings)
                doc.finishPage(page)

                val vchTag = fee.voucherNumber.ifBlank { fee.rollNumber }
                    .replace(Regex("[^A-Za-z0-9_-]"), "_")
                    .ifBlank { "VCH" }
                val nameTag = fee.studentName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(20)
                var entryName = "Voucher_${vchTag}_${nameTag}.pdf"
                if (!usedNames.add(entryName)) {
                    entryName = "Voucher_${vchTag}_${idx + 1}.pdf"
                    usedNames.add(entryName)
                }
                zos.putNextEntry(ZipEntry(entryName))
                doc.writeTo(zos)
                zos.closeEntry()
                doc.close()
            }
        }

        copyToPublicDownloads(context, zipFile, zipFile.name, "application/zip")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
        openOrShareFile(context, uri, "application/zip", "$archiveLabel ZIP (${vouchers.size} Vouchers)")
        uri
    }

    private tailrec fun findActivityContext(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivityContext(context.baseContext)
        else -> null
    }

    private fun buildSingleMarksheetPdf(context: Context, data: MarksheetPdfData): PdfDocument {
        val doc = PdfDocument()
        // A4 at crisp 144 DPI (~2x PDF points) scaled onto 595x842 points -> high-resolution vector+bitmap render
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        drawOfficialUrduResultCard(context, page.canvas, data)
        doc.finishPage(page)
        return doc
    }

    private fun saveAndGetShareUri(
        context: Context,
        doc: PdfDocument,
        fileName: String,
        mimeType: String,
    ): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/JamiahBadaria")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val downloadUri = runCatching {
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            }.getOrNull()
            if (downloadUri != null) {
                val wrote = runCatching {
                    val out = resolver.openOutputStream(downloadUri)
                        ?: throw IllegalStateException("Unable to open MediaStore output stream.")
                    out.use { doc.writeTo(it) }
                    val publish = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                    resolver.update(downloadUri, publish, null, null)
                }
                if (wrote.isSuccess) {
                    return downloadUri
                } else {
                    runCatching { resolver.delete(downloadUri, null, null) }
                }
            }
        }

        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val cacheFile = File(dir, fileName)
        FileOutputStream(cacheFile).use { out ->
            doc.writeTo(out)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )
    }

    private fun copyToPublicDownloads(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/JamiahBadaria")
                }
                val resolver = context.contentResolver
                val downloadUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (downloadUri != null) {
                    resolver.openOutputStream(downloadUri)?.use { out ->
                        sourceFile.inputStream().use { it.copyTo(out) }
                    }
                }
            }
        }
    }

    private fun openOrShareFile(context: Context, uri: Uri, mimeType: String, title: String) {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            title
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (mimeType == "application/pdf" && viewIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(viewIntent)
            } else {
                context.startActivity(chooser)
            }
        } catch (_: Exception) {
            context.startActivity(chooser)
        }
    }

    private fun loadUrduTypeface(context: Context): Typeface =
        UrduDateSheetFontProvider.getUrduTypeface(context)

    private fun loadUrduBoldTypeface(context: Context): Typeface =
        UrduDateSheetFontProvider.getUrduBoldTypeface(context)

    private fun drawUrduCenteredText(
        canvas: Canvas,
        text: String,
        rect: RectF,
        paint: TextPaint,
    ) {
        val widthInt = rect.width().toInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, widthInt)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()
        canvas.save()
        val dy = rect.top + ((rect.height() - layout.height) / 2f).coerceAtLeast(0f)
        canvas.translate(rect.left, dy)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        rect: RectF,
        paint: TextPaint,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_OPPOSITE,
    ) {
        val widthInt = rect.width().toInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, widthInt)
            .setAlignment(alignment)
            .setIncludePad(false)
            .setMaxLines(2)
            .build()
        canvas.save()
        val dy = rect.top + ((rect.height() - layout.height) / 2f).coerceAtLeast(0f)
        canvas.translate(rect.left, dy)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawOfficialUrduResultCard(context: Context, canvas: Canvas, data: MarksheetPdfData) {
        val emerald = Color.rgb(7, 74, 34)
        val darkEmerald = Color.rgb(3, 48, 21)
        val gold = Color.rgb(212, 175, 55)
        val borderGold = Color.rgb(196, 151, 43)
        val creamLight = Color.rgb(253, 248, 225)
        val creamAlt = Color.rgb(246, 236, 197)
        val darkInk = Color.rgb(20, 24, 18)
        val goldText = Color.rgb(247, 220, 114)
        val failRed = Color.rgb(179, 38, 30)

        val urduType = loadUrduTypeface(context)
        val urduBoldType = loadUrduBoldTypeface(context)
        val latinBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val latinReg = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        // Cream parchment background
        canvas.drawColor(creamLight)

        val pageW = 595f
        val pageH = 842f
        val margin = 12f
        val contentLeft = margin + 10f
        val contentRight = pageW - margin - 10f
        val contentW = contentRight - contentLeft

        // Outer ornamental border
        canvas.drawRoundRect(
            RectF(margin, margin, pageW - margin, pageH - margin),
            12f, 12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )
        canvas.drawRoundRect(
            RectF(margin + 3.5f, margin + 3.5f, pageW - margin - 3.5f, pageH - margin - 3.5f),
            10f, 10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = emerald
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }
        )

        // Exact Official Top Header Artwork (1199 x 308 aspect ratio)
        val headerBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.result_card_header_bg)
        val headerH = if (headerBitmap != null) {
            val aspect = headerBitmap.height.toFloat() / headerBitmap.width.toFloat()
            val h = (pageW - margin * 2f) * aspect
            val dst = RectF(margin + 2f, margin + 2f, pageW - margin - 2f, margin + 2f + h)
            canvas.drawBitmap(headerBitmap, Rect(0, 0, headerBitmap.width, headerBitmap.height), dst, Paint(Paint.FILTER_BITMAP_FLAG))
            h
        } else {
            145f
        }

        // Exact Official Footer Artwork + Principal Signature at bottom
        val footerBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.result_card_footer_bg)
        val footerH = if (footerBitmap != null) {
            val aspect = footerBitmap.height.toFloat() / footerBitmap.width.toFloat()
            val w = pageW - margin * 2f - 4f
            val h = w * aspect
            val dst = RectF(margin + 2f, pageH - margin - 2f - h, pageW - margin - 2f, pageH - margin - 2f)
            canvas.drawBitmap(footerBitmap, Rect(0, 0, footerBitmap.width, footerBitmap.height), dst, Paint(Paint.FILTER_BITMAP_FLAG))
            h
        } else {
            76f
        }

        // Draw exact untouched Principal Signature image above Principal badge on the bottom-right
        val sigBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_principal_signature)
        if (sigBitmap != null) {
            val sigW = 104f
            val sigH = sigW * (sigBitmap.height.toFloat() / sigBitmap.width.toFloat())
            val sigRight = pageW - margin - 24f
            val sigBottom = pageH - margin - footerH * 0.56f
            val sigDst = RectF(sigRight - sigW, sigBottom - sigH, sigRight, sigBottom)
            canvas.drawBitmap(sigBitmap, Rect(0, 0, sigBitmap.width, sigBitmap.height), sigDst, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        // Student Info Box
        var cursorY = margin + headerH + 8f
        val infoBoxH = 74f
        val infoRect = RectF(contentLeft, cursorY, contentRight, cursorY + infoBoxH)
        canvas.drawRoundRect(infoRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 246, 217) })
        canvas.drawRoundRect(infoRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderGold
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        })

        // Center divider inside info box
        val midX = (contentLeft + contentRight) / 2f
        canvas.drawLine(
            midX, cursorY + 10f, midX, cursorY + infoBoxH - 10f,
            Paint().apply { color = darkInk; strokeWidth = 1.4f }
        )

        val infoLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 11.5f
            typeface = urduBoldType
        }
        val infoValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 11.5f
            typeface = urduType
        }
        val infoLatinPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 11.5f
            typeface = latinBold
        }

        val rowStep = 22f
        val rightColLabelLeft = contentRight - 58f
        val rightColValRight = rightColLabelLeft - 4f
        val rightColValLeft = midX + 8f

        val leftColLabelLeft = midX - 68f
        val leftColValRight = leftColLabelLeft - 4f
        val leftColValLeft = contentLeft + 8f

        // Info Row 1: نام (Right) | والد کا نام (Left)
        drawRtlText(canvas, "نام:", RectF(rightColLabelLeft, cursorY + 5f, contentRight - 8f, cursorY + 25f), infoLabelPaint, Layout.Alignment.ALIGN_NORMAL)
        drawRtlText(canvas, data.studentName, RectF(rightColValLeft, cursorY + 5f, rightColValRight, cursorY + 25f), infoValPaint, Layout.Alignment.ALIGN_OPPOSITE)

        drawRtlText(canvas, "والد کا نام:", RectF(leftColLabelLeft, cursorY + 5f, midX - 8f, cursorY + 25f), infoLabelPaint, Layout.Alignment.ALIGN_NORMAL)
        drawRtlText(canvas, data.fatherName, RectF(leftColValLeft, cursorY + 5f, leftColValRight, cursorY + 25f), infoValPaint, Layout.Alignment.ALIGN_OPPOSITE)

        // Info Row 2: امتحان (Right) | رول نمبر (Left)
        val r2Y = cursorY + 5f + rowStep
        drawRtlText(canvas, "امتحان:", RectF(rightColLabelLeft, r2Y, contentRight - 8f, r2Y + 20f), infoLabelPaint, Layout.Alignment.ALIGN_NORMAL)
        drawRtlText(canvas, data.sessionName.ifBlank { data.examName }, RectF(rightColValLeft, r2Y, rightColValRight, r2Y + 20f), infoValPaint, Layout.Alignment.ALIGN_OPPOSITE)

        drawRtlText(canvas, "رول نمبر:", RectF(leftColLabelLeft, r2Y, midX - 8f, r2Y + 20f), infoLabelPaint, Layout.Alignment.ALIGN_NORMAL)
        drawRtlText(canvas, data.rollNumber, RectF(leftColValLeft, r2Y, leftColValRight, r2Y + 20f), infoLatinPaint, Layout.Alignment.ALIGN_OPPOSITE)

        // Info Row 3: ضلع (Right) | جماعت (Left)
        val r3Y = cursorY + 5f + rowStep * 2f
        drawRtlText(canvas, "ضلع:", RectF(rightColLabelLeft, r3Y, contentRight - 8f, r3Y + 20f), infoLabelPaint, Layout.Alignment.ALIGN_NORMAL)
        drawRtlText(canvas, data.district.ifBlank { data.academicYear }, RectF(rightColValLeft, r3Y, rightColValRight, r3Y + 20f), infoValPaint, Layout.Alignment.ALIGN_OPPOSITE)

        drawRtlText(canvas, "جماعت:", RectF(leftColLabelLeft, r3Y, midX - 8f, r3Y + 20f), infoLabelPaint, Layout.Alignment.ALIGN_NORMAL)
        drawRtlText(canvas, data.className, RectF(leftColValLeft, r3Y, leftColValRight, r3Y + 20f), infoValPaint, Layout.Alignment.ALIGN_OPPOSITE)

        // Dynamic Marks Table + Totals + Badges sized cleanly above footer
        cursorY += infoBoxH + 10f
        val availableFooterTop = pageH - margin - footerH - 36f
        val summaryAndBadgesHeight = 148f
        val maxTableH = (availableFooterTop - cursorY - summaryAndBadgesHeight).coerceAtLeast(160f)

        val subjects = data.subjectMarks
        val tableHeaderH = 26f
        val rowCount = subjects.size.coerceAtLeast(1)
        val idealRowH = ((maxTableH - tableHeaderH) / rowCount).coerceIn(18f, 28f)
        val tableH = tableHeaderH + idealRowH * rowCount

        // Column X boundaries (L -> R: فیصد | حاصل کردہ نمبر | کل نمبر | مضمون)
        val colPctLeft = contentLeft
        val colPctRight = contentLeft + contentW * 0.21f
        val colObtRight = colPctRight + contentW * 0.25f
        val colMaxRight = colObtRight + contentW * 0.19f
        val colSubRight = contentRight

        // Emerald Header Gradient
        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(contentLeft, cursorY, contentLeft, cursorY + tableHeaderH, emerald, darkEmerald, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(contentLeft, cursorY, contentRight, cursorY + tableHeaderH), 6f, 6f, emeraldPaint)

        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f
            typeface = urduBoldType
        }
        drawUrduCenteredText(canvas, "فیصد", RectF(colPctLeft, cursorY, colPctRight, cursorY + tableHeaderH), thPaint)
        drawUrduCenteredText(canvas, "حاصل کردہ نمبر", RectF(colPctRight, cursorY, colObtRight, cursorY + tableHeaderH), thPaint)
        drawUrduCenteredText(canvas, "کل نمبر", RectF(colObtRight, cursorY, colMaxRight, cursorY + tableHeaderH), thPaint)
        drawUrduCenteredText(canvas, "مضمون", RectF(colMaxRight, cursorY, colSubRight, cursorY + tableHeaderH), thPaint)

        var rowY = cursorY + tableHeaderH
        val rowTextFontSize = if (rowCount > 9) 9.5f else 11f
        val cellUrduPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = rowTextFontSize
            typeface = urduBoldType
        }
        val cellNumPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = if (rowCount > 9) 10f else 11.5f
            typeface = latinReg
        }
        val cellFailNumPaint = TextPaint(cellNumPaint).apply {
            color = failRed
            typeface = latinBold
        }
        val gridLinePaint = Paint().apply {
            color = borderGold
            strokeWidth = 0.9f
        }

        subjects.forEachIndexed { idx, sub ->
            val rowBg = if (idx % 2 == 0) creamLight else creamAlt
            canvas.drawRect(contentLeft, rowY, contentRight, rowY + idealRowH, Paint().apply { color = rowBg })

            val pct = if (sub.totalMarks > 0.0) (sub.obtainedMarks / sub.totalMarks) * 100.0 else 0.0
            val passedSub = sub.isEntered && sub.obtainedMarks >= sub.passingMarks

            drawUrduCenteredText(
                canvas,
                if (sub.isEntered) String.format(Locale.US, "%.2f%%", pct) else "—",
                RectF(colPctLeft, rowY, colPctRight, rowY + idealRowH),
                cellNumPaint
            )
            drawUrduCenteredText(
                canvas,
                if (sub.isEntered) formatNumber(sub.obtainedMarks) else "—",
                RectF(colPctRight, rowY, colObtRight, rowY + idealRowH),
                if (!sub.isEntered || passedSub) cellNumPaint else cellFailNumPaint
            )
            drawUrduCenteredText(
                canvas,
                formatNumber(sub.totalMarks),
                RectF(colObtRight, rowY, colMaxRight, rowY + idealRowH),
                cellNumPaint
            )
            drawUrduCenteredText(
                canvas,
                sub.urduName.ifBlank { sub.subjectName },
                RectF(colMaxRight + 2f, rowY, colSubRight - 2f, rowY + idealRowH),
                cellUrduPaint
            )
            rowY += idealRowH
            canvas.drawLine(contentLeft, rowY, contentRight, rowY, gridLinePaint)
        }

        // Vertical column lines + outer table border
        listOf(colPctRight, colObtRight, colMaxRight).forEach { vx ->
            canvas.drawLine(vx, cursorY, vx, cursorY + tableH, gridLinePaint)
        }
        canvas.drawRoundRect(
            RectF(contentLeft, cursorY, contentRight, cursorY + tableH),
            6f, 6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderGold
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
        )

        // Totals Summary Bar (Emerald)
        val totY = cursorY + tableH + 8f
        val totH = 52f
        val totRect = RectF(contentLeft, totY, contentRight, totY + totH)
        canvas.drawRoundRect(
            totRect, 8f, 8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(contentLeft, totY, contentLeft, totY + totH, emerald, darkEmerald, Shader.TileMode.CLAMP)
            }
        )
        canvas.drawRoundRect(
            totRect, 8f, 8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }
        )
        val tCol1 = contentLeft + contentW / 3f
        val tCol2 = contentLeft + (contentW * 2f) / 3f
        canvas.drawLine(contentLeft, totY + 24f, contentRight, totY + 24f, Paint().apply { color = gold; strokeWidth = 1f })
        canvas.drawLine(tCol1, totY, tCol1, totY + totH, Paint().apply { color = gold; strokeWidth = 1f })
        canvas.drawLine(tCol2, totY, tCol2, totY + totH, Paint().apply { color = gold; strokeWidth = 1f })

        val totLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f
            typeface = urduBoldType
        }
        val totValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
            typeface = latinBold
        }

        drawUrduCenteredText(canvas, "فیصد", RectF(contentLeft, totY, tCol1, totY + 24f), totLabelPaint)
        drawUrduCenteredText(canvas, "حاصل کردہ نمبر", RectF(tCol1, totY, tCol2, totY + 24f), totLabelPaint)
        drawUrduCenteredText(canvas, "کل نمبر", RectF(tCol2, totY, contentRight, totY + 24f), totLabelPaint)

        drawUrduCenteredText(canvas, String.format(Locale.US, "%.2f%%", data.percentage), RectF(contentLeft, totY + 24f, tCol1, totY + totH), totValPaint)
        drawUrduCenteredText(canvas, formatNumber(data.obtainedMarks), RectF(tCol1, totY + 24f, tCol2, totY + totH), totValPaint)
        drawUrduCenteredText(canvas, formatNumber(data.totalMarks), RectF(tCol2, totY + 24f, contentRight, totY + totH), totValPaint)

        // Result Status & Division Pills
        val pillY = totY + totH + 12f
        val pillH = 38f
        val isPass = data.passFailStatus.equals("Pass", ignoreCase = true)
        val statusUrdu = when {
            data.passFailStatus.equals("Incomplete", ignoreCase = true) -> "نامکمل"
            isPass -> "پاس"
            else -> "فیل"
        }
        val divUrdu = data.urduDivision.ifBlank {
            when {
                !isPass -> "فیل"
                data.percentage >= 85.0 -> "ممتاز"
                data.percentage >= 70.0 -> "اول"
                data.percentage >= 55.0 -> "دوم"
                else -> "سوم"
            }
        }

        // Left pill: درجہ : اول
        val gradeRect = RectF(contentLeft + 24f, pillY, midX - 8f, pillY + pillH)
        canvas.drawRoundRect(
            gradeRect, 19f, 19f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (isPass) emerald else failRed }
        )
        canvas.drawRoundRect(
            gradeRect, 19f, 19f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; style = Paint.Style.STROKE; strokeWidth = 2f }
        )
        drawUrduCenteredText(
            canvas,
            "درجہ : $divUrdu",
            gradeRect,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = goldText; textSize = 15f; typeface = urduBoldType }
        )

        // Right pill: نتیجہ : پاس
        val statusRect = RectF(midX + 8f, pillY, contentRight - 24f, pillY + pillH)
        canvas.drawRoundRect(
            statusRect, 19f, 19f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (isPass) creamAlt else Color.rgb(253, 236, 235) }
        )
        canvas.drawRoundRect(
            statusRect, 19f, 19f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; style = Paint.Style.STROKE; strokeWidth = 2f }
        )
        drawUrduCenteredText(
            canvas,
            "نتیجہ : $statusUrdu",
            statusRect,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (isPass) darkInk else failRed; textSize = 15f; typeface = urduBoldType }
        )

        // Congratulatory Urdu Dua
        val duaY = pillY + pillH + 10f
        val duaText = if (isPass) {
            "اللہ تعالیٰ آپ کی مزید کامیابیوں میں اضافہ فرمائے ۔ آمین"
        } else {
            "اللہ تعالیٰ آئندہ امتحانات میں محنت اور کامیابی عطا فرمائے ۔ آمین"
        }
        drawUrduCenteredText(
            canvas,
            duaText,
            RectF(contentLeft, duaY, contentRight, duaY + 28f),
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = darkInk; textSize = 13f; typeface = urduBoldType }
        )
    }

    private fun drawLogoInHeader(context: Context, canvas: Canvas, left: Float, top: Float, size: Float) {
        val whiteBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), 12f, 12f, whiteBg)
        val bitmap = ImageUtils.loadOfficialLogoBitmap(context) ?: return
        val pad = 4f
        val box = RectF(left + pad, top + pad, left + size - pad, top + size - pad)
        EidSkinPdfReportGenerator.drawBitmapProportionallyFitted(
            canvas = canvas,
            bitmap = bitmap,
            box = box,
            cornerRadius = 10f,
            borderColor = Color.rgb(191, 219, 254),
            borderWidth = 0.8f
        )
    }

    private fun drawFeeVoucherPage(
        context: Context,
        canvas: Canvas,
        instituteName: String,
        fee: FeeRecord,
        easyPaisaSettings: EasyPaisaSettings? = null,
    ) {
        val navy = Color.rgb(18, 49, 102)
        val royalBlue = Color.rgb(29, 78, 216)
        val gold = Color.rgb(189, 141, 45)
        val darkInk = Color.rgb(15, 23, 42)
        val mutedInk = Color.rgb(71, 85, 105)
        val softBg = Color.rgb(245, 248, 255)
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val effectiveStatus = FeeVoucherHelper.effectiveStatus(fee, todayIso)
        val statusColor = when (effectiveStatus) {
            "Paid" -> Color.rgb(22, 128, 61)
            "Partial" -> Color.rgb(217, 119, 6)
            else -> Color.rgb(185, 28, 28)
        }

        canvas.drawColor(Color.WHITE)

        val outerRect = RectF(24f, 24f, 571f, 818f)
        canvas.drawRoundRect(
            outerRect, 12f, 12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = royalBlue
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
        )

        val headerRect = RectF(24f, 24f, 571f, 126f)
        canvas.drawRoundRect(
            headerRect, 12f, 12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(24f, 24f, 571f, 126f, navy, royalBlue, Shader.TileMode.CLAMP)
            }
        )
        canvas.drawRect(24f, 106f, 571f, 126f, Paint().apply { color = royalBlue })
        drawLogoInHeader(context, canvas, 40f, 38f, 72f)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            instituteName.ifBlank { "Jamiah Muhammadia Badaria" }.uppercase(Locale.getDefault()),
            336f,
            69f,
            titlePaint
        )

        val subTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(219, 234, 254)
            textSize = 13.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("OFFICIAL STUDENT FEE VOUCHER", 336f, 96f, subTitlePaint)
        canvas.drawLine(24f, 126f, 571f, 126f, Paint().apply { color = gold; strokeWidth = 3f })

        // Voucher Number & Status Badge Strip
        val stripRect = RectF(42f, 144f, 553f, 190f)
        canvas.drawRoundRect(stripRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg })
        canvas.drawRoundRect(
            stripRect, 8f, 8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 213, 225)
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
        )

        val boldInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 13.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 11.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val displayVoucherNo = fee.voucherNumber.ifBlank {
            "VCH-${fee.id.take(8).uppercase(Locale.US)}"
        }
        canvas.drawText("VOUCHER #: $displayVoucherNo", 56f, 172f, boldInk)

        val badgeRect = RectF(424f, 154f, 538f, 180f)
        canvas.drawRoundRect(badgeRect, 13f, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = statusColor })
        canvas.drawText(
            effectiveStatus.uppercase(Locale.US),
            badgeRect.centerX(),
            171f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )

        // Details Box
        val detailRect = RectF(42f, 206f, 553f, 540f)
        canvas.drawRoundRect(detailRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg })
        val linePaint = Paint().apply { color = Color.rgb(226, 232, 240); strokeWidth = 1f }

        val classLabel = if (fee.section.isNotBlank()) "${fee.className} (${fee.section})" else fee.className
        val rows = listOf(
            "Student Name" to fee.studentName,
            "Roll Number" to fee.rollNumber,
            "Class & Section" to classLabel.ifBlank { "—" },
            "Fee Description" to "${fee.title} (${fee.feeType})",
            "Billing Period" to "${fee.month} / ${fee.year}",
            "Issue Date" to fee.issueDate.ifBlank { todayIso },
            "Due Date" to fee.dueDate.ifBlank { "—" },
            "Total Payable" to "PKR ${formatNumber(fee.totalAmount)}",
            "Paid Amount" to "PKR ${formatNumber(fee.paidAmount)}",
            "Pending Balance" to "PKR ${formatNumber(fee.pendingAmount)}",
            "Receipt / TID #" to fee.receiptNumber.ifBlank { fee.latestTransactionId.ifBlank { "Pending Payment" } },
            "Payment Method" to fee.paymentMethod.ifBlank { "—" },
            "Payment Date" to fee.paymentDate.ifBlank { "Not Paid Yet" },
        )

        val urduBoldInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 13f
            typeface = loadUrduBoldTypeface(context)
        }
        var y = 230f
        rows.forEachIndexed { idx, (k, v) ->
            canvas.drawText(k.uppercase(Locale.getDefault()), 58f, y, labelPaint)
            val valuePaint = if (UrduDateSheetFontProvider.containsUrdu(v)) urduBoldInk else boldInk
            canvas.drawText(v, 252f, y, valuePaint)
            if (idx < rows.lastIndex) {
                canvas.drawLine(56f, y + 7f, 539f, y + 7f, linePaint)
            }
            y += 24f
        }

        // EasyPaisa Instructions Section (strictly rendered only if admin configured it)
        var boxTop = 556f
        if (easyPaisaSettings != null && easyPaisaSettings.isConfiguredAndActive() && fee.pendingAmount > 0.0) {
            val epRect = RectF(42f, boxTop, 553f, boxTop + 128f)
            canvas.drawRoundRect(
                epRect, 10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(236, 253, 245) }
            )
            canvas.drawRoundRect(
                epRect, 10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(22, 163, 74)
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f
                }
            )
            canvas.drawText(
                "PAY WITH EASYPAISA (MANUAL VERIFICATION)",
                58f,
                boxTop + 24f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(21, 128, 61)
                    textSize = 11.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            )
            canvas.drawText(
                "Account Number: ${easyPaisaSettings.accountNumber}" +
                    if (easyPaisaSettings.accountTitle.isNotBlank()) "  •  Title: ${easyPaisaSettings.accountTitle}" else "",
                58f,
                boxTop + 46f,
                boldInk
            )
            if (easyPaisaSettings.instructions.isNotBlank()) {
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedInk
                    textSize = 10.5f
                }
                val layout = StaticLayout.Builder.obtain(
                    easyPaisaSettings.instructions,
                    0,
                    easyPaisaSettings.instructions.length,
                    tp,
                    476
                ).setMaxLines(3).build()
                canvas.save()
                canvas.translate(58f, boxTop + 56f)
                layout.draw(canvas)
                canvas.restore()
            }
            canvas.drawText(
                "After transfer, enter your Transaction ID in the Student Portal for admin approval.",
                58f,
                boxTop + 114f,
                labelPaint
            )
        } else if (fee.remarks.isNotBlank()) {
            val remRect = RectF(42f, boxTop, 553f, boxTop + 68f)
            canvas.drawRoundRect(remRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg })
            canvas.drawText("REMARKS: ${fee.remarks}", 58f, boxTop + 30f, labelPaint)
        }

        // Signature & Timestamp Footer
        canvas.drawLine(400f, 754f, 540f, 754f, Paint().apply { color = mutedInk; strokeWidth = 1f })
        canvas.drawText("Accounts Officer / Admin", 408f, 769f, labelPaint)

        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        canvas.drawText(
            "Generated by $instituteName • $dateStr",
            42f,
            794f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 9.5f }
        )
    }

    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(Locale.US, "%.2f", value)
}

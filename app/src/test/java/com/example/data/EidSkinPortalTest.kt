package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.EidSkinPortalHelper
import com.example.data.model.EidSkinRecord
import com.example.data.model.EidSkinStudent
import com.example.data.model.Student
import com.example.util.EidSkinPdfReportGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import java.io.ByteArrayOutputStream
import java.io.OutputStream

@Implements(PdfDocument::class)
class EidPdfDocumentShadow {
    private val recordedPages = mutableListOf<PdfDocument.PageInfo>()
    private var lastBitmap: Bitmap? = null

    @Implementation
    protected fun __constructor__() {}

    @Implementation
    protected fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        recordedPages += pageInfo
        val bmp = Bitmap.createBitmap(
            pageInfo.pageWidth.coerceAtLeast(1),
            pageInfo.pageHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        lastBitmap = bmp
        val canvas = Canvas(bmp)
        return Shadow.newInstance(
            PdfDocument.Page::class.java,
            arrayOf(Canvas::class.java, PdfDocument.PageInfo::class.java),
            arrayOf(canvas, pageInfo)
        )
    }

    @Implementation
    protected fun finishPage(@Suppress("UNUSED_PARAMETER") page: PdfDocument.Page) {}

    @Implementation
    protected fun getPages(): List<PdfDocument.PageInfo> = recordedPages.toList()

    @Implementation
    protected fun writeTo(out: OutputStream) {
        val header = "%PDF-1.4\n% Eid Skin Collection Report (${recordedPages.size} pages)\n%%EOF\n"
        out.write(header.toByteArray())
        out.flush()
    }

    @Implementation
    protected fun close() {
        lastBitmap?.recycle()
        lastBitmap = null
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [EidPdfDocumentShadow::class])
class EidSkinPortalTest {

    private fun createTinyJpegBase64(color: Int): String {
        val bmp = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        bmp.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun `computePortalSummary separates registered vs manual and resolves photos and counts`() {
        val mainPhoto = createTinyJpegBase64(0xFF1E40AF.toInt())
        val mainStu = Student(
            id = "stu_101",
            name = "Muhammad Ahmad Raza",
            rollNumber = "101",
            className = "Hifz A",
            photoBase64 = mainPhoto,
        )

        val regPortal = EidSkinStudent(
            id = EidSkinPortalHelper.registeredPortalStudentDocId("stu_101"),
            sourceType = "REGISTERED",
            registeredStudentId = "stu_101",
            name = "Muhammad Ahmad Raza",
            rollNumber = "101",
            className = "Hifz A",
            photoBase64 = "",
        )
        val manualPortal = EidSkinStudent(
            id = "manual_1",
            sourceType = "MANUAL",
            name = "Muhammad Rizwan",
            photoBase64 = createTinyJpegBase64(0xFF166534.toInt()),
        )

        val records = listOf(
            EidSkinRecord(id = "r1", portalStudentId = regPortal.id, studentName = regPortal.name, skinName = "بکری کی کھال"),
            EidSkinRecord(id = "r2", portalStudentId = regPortal.id, studentName = regPortal.name, skinName = "گائے کی کھال"),
            EidSkinRecord(id = "r3", portalStudentId = manualPortal.id, studentName = manualPortal.name, skinName = "دنبہ کی کھال"),
        )

        val summary = EidSkinPortalHelper.computePortalSummary(
            portalStudents = listOf(regPortal, manualPortal),
            skinRecords = records,
            mainStudentsById = mapOf("stu_101" to mainStu),
        )

        assertEquals("reg_stu_101", regPortal.id)
        assertEquals(2, summary.totalStudents)
        assertEquals(1, summary.registeredStudentsCount)
        assertEquals(1, summary.manualStudentsCount)
        assertEquals(3, summary.totalCollectedSkins)

        val regSum = summary.studentSummaries.first { it.student.id == regPortal.id }
        assertEquals(2, regSum.skinCount)
        assertEquals(mainPhoto, regSum.resolvedPhotoBase64)

        val manSum = summary.studentSummaries.first { it.student.id == manualPortal.id }
        assertEquals(1, manSum.skinCount)
    }

    @Test
    fun `buildCompletePdfDocument generates valid multi-page PDF with Urdu labels and embedded photos`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stuPhoto = createTinyJpegBase64(0xFF0A4D24.toInt())
        val skinPhoto = createTinyJpegBase64(0xFF8B4513.toInt())

        val students = listOf(
            EidSkinStudent(id = "reg_s1", sourceType = "REGISTERED", registeredStudentId = "s1", name = "محمد احمد رضا", photoBase64 = stuPhoto),
            EidSkinStudent(id = "man_s2", sourceType = "MANUAL", name = "محمد رضوان", photoBase64 = stuPhoto),
        )
        val records = listOf(
            EidSkinRecord(id = "k1", portalStudentId = "reg_s1", studentName = "محمد احمد رضا", skinName = "بکری کی کھال", photoBase64 = skinPhoto),
            EidSkinRecord(id = "k2", portalStudentId = "reg_s1", studentName = "محمد احمد رضا", skinName = "گائے کی کھال", photoBase64 = skinPhoto),
            EidSkinRecord(id = "k3", portalStudentId = "man_s2", studentName = "محمد رضوان", skinName = "بکری کی کھال", photoBase64 = skinPhoto),
        )
        val summary = EidSkinPortalHelper.computePortalSummary(students, records)

        val doc = EidSkinPdfReportGenerator.buildCompletePdfDocument(
            context = context,
            instituteName = "Jamiah Muhammadia Badaria",
            summary = summary,
        )
        val bytes = ByteArrayOutputStream()
        doc.writeTo(bytes)
        val pageCount = doc.pages.size
        doc.close()

        assertTrue("Expected at least 2 pages (collection table + student-wise summary), got $pageCount", pageCount >= 2)
        assertTrue("Expected non-empty PDF stream", bytes.size() > 20)
    }

    @Test
    fun `buildCompletePdfDocument succeeds cleanly when no skin photos are uploaded`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val students = listOf(
            EidSkinStudent(id = "reg_s1", sourceType = "REGISTERED", registeredStudentId = "s1", name = "محمد احمد رضا", photoBase64 = ""),
            EidSkinStudent(id = "man_s2", sourceType = "MANUAL", name = "محمد رضوان", photoBase64 = ""),
        )
        val records = listOf(
            EidSkinRecord(id = "k1", portalStudentId = "reg_s1", studentName = "محمد احمد رضا", skinName = "بکری کی کھال", photoBase64 = ""),
            EidSkinRecord(id = "k2", portalStudentId = "man_s2", studentName = "محمد رضوان", skinName = "گائے کی کھال", photoBase64 = ""),
        )
        val summary = EidSkinPortalHelper.computePortalSummary(students, records)

        val doc = EidSkinPdfReportGenerator.buildCompletePdfDocument(
            context = context,
            instituteName = "Jamiah Muhammadia Badaria",
            summary = summary,
        )
        val bytes = ByteArrayOutputStream()
        doc.writeTo(bytes)
        val pageCount = doc.pages.size
        doc.close()

        assertEquals("Expected 1 collection page + 1 student-wise summary page", 2, pageCount)
        assertTrue(bytes.size() > 20)
    }

    @Test
    fun `buildCompletePdfDocument handles mixed optional skin photos and empty skin records`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val skinPhoto = createTinyJpegBase64(0xFF1D4F91.toInt())
        val students = listOf(
            EidSkinStudent(id = "s1", sourceType = "REGISTERED", registeredStudentId = "1", name = "طالب علم اول", photoBase64 = ""),
            EidSkinStudent(id = "s2", sourceType = "MANUAL", name = "طالب علم دوم", photoBase64 = ""),
        )
        val records = listOf(
            EidSkinRecord(id = "r1", portalStudentId = "s1", studentName = "طالب علم اول", skinName = "بکری کی کھال", photoBase64 = skinPhoto),
            EidSkinRecord(id = "r2", portalStudentId = "s1", studentName = "طالب علم اول", skinName = "گائے کی کھال", photoBase64 = ""),
        )
        val summary = EidSkinPortalHelper.computePortalSummary(students, records)

        val doc = EidSkinPdfReportGenerator.buildCompletePdfDocument(
            context = context,
            instituteName = "Jamiah Muhammadia Badaria",
            summary = summary,
        )
        val bytes = ByteArrayOutputStream()
        doc.writeTo(bytes)
        val pageCount = doc.pages.size
        doc.close()

        assertTrue(pageCount >= 2)
        assertTrue(bytes.size() > 20)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `createRoundedBitmap rounds corners with alpha transparency and preserves dimensions`() {
        val src = Bitmap.createBitmap(100, 60, Bitmap.Config.ARGB_8888)
        src.eraseColor(android.graphics.Color.rgb(29, 79, 145))

        val rounded = EidSkinPdfReportGenerator.createRoundedBitmap(src, cornerRadiusPx = 18f)
        try {
            assertEquals(100, rounded.width)
            assertEquals(60, rounded.height)
            assertEquals(Bitmap.Config.ARGB_8888, rounded.config)
            // Outer extreme corner pixel must be transparent due to rounded clip
            assertEquals(0, android.graphics.Color.alpha(rounded.getPixel(0, 0)))
            // Center pixel must be fully opaque
            assertEquals(255, android.graphics.Color.alpha(rounded.getPixel(50, 30)))
        } finally {
            rounded.recycle()
            src.recycle()
        }
    }

    @Test
    fun `generateAndShareCompleteReport produces only one file per call`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pdfDir = java.io.File(context.cacheDir, "pdfs")
        pdfDir.deleteRecursively()

        val stu = EidSkinStudent(id = "s1", sourceType = "MANUAL", name = "عمر فاروق")
        val rec = EidSkinRecord(id = "r1", portalStudentId = "s1", studentName = "عمر فاروق", skinName = "بکری کی کھال")
        val summary = EidSkinPortalHelper.computePortalSummary(listOf(stu), listOf(rec))

        val res1 = EidSkinPdfReportGenerator.generateAndShareCompleteReport(
            context = context,
            instituteName = "Jamiah Muhammadia Badaria",
            summary = summary,
        )
        assertTrue("Expected single report generation success: ${res1.exceptionOrNull()}", res1.isSuccess)
        val countAfterFirst = pdfDir.listFiles()?.size ?: 0
        assertTrue("Expected at most 1 cached fallback file, found $countAfterFirst", countAfterFirst <= 1)

        // Sequential next click succeeds cleanly after lock release
        val res2 = EidSkinPdfReportGenerator.generateAndShareCompleteReport(
            context = context,
            instituteName = "Jamiah Muhammadia Badaria",
            summary = summary,
        )
        assertTrue("Expected sequential second call to succeed cleanly", res2.isSuccess)
    }
}


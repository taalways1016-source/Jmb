package com.example.ui.screens.admin

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AttendanceRecord
import com.example.data.model.CombinedMonthlyReportData
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.ExamResult
import com.example.data.model.GradingConfig
import com.example.data.model.InstituteClass
import com.example.data.model.ReportDataHelpers
import com.example.data.model.Student
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.Subject
import com.example.data.model.UrduAwardList
import com.example.data.model.UrduAwardListEntry
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.People
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SubtleSyncProgressBar
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.UrduNastaliqFamily
import com.example.util.MissingUrduNamesDialog
import com.example.util.MonthlyPerformancePdfGenerator
import com.example.util.UrduAwardListPdfGenerator
import com.example.util.UrduNameHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ALL_CLASSES_KEY = "__ALL_CLASSES__"

@Composable
fun AdminPerformanceAndAwardHubScreen(
    classes: List<InstituteClass>,
    students: List<Student>,
    subjects: List<Subject> = emptyList(),
    results: List<ExamResult> = emptyList(),
    attendance: List<AttendanceRecord> = emptyList(),
    homeworkRecords: List<DailyHomeworkRecord> = emptyList(),
    behaviourRecords: List<StudentBehaviourRecord> = emptyList(),
    cleanlinessRecords: List<StudentCleanlinessRecord> = emptyList(),
    gradingConfig: GradingConfig = GradingConfig(),
    defaultSession: String,
    onBack: () -> Unit,
    onSaveStudentUrduNames: ((Map<String, String>) -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Award List, 1: Combined Monthly Report

    var previewBitmaps by remember { mutableStateOf<List<Bitmap>?>(null) }
    var previewPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewTitle by remember { mutableStateOf("") }
    var previewIsAwardList by remember { mutableStateOf(true) }
    var isGeneratingPdf by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JmbPortalPalette.canvasBackground())
            .testTag("performance_award_hub_screen")
    ) {
        Surface(
            color = JmbPortalPalette.TopBarNavy,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "امتحانی ایوارڈ لسٹ اور ماہانہ رپورٹ",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = UrduNastaliqFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = JmbPortalPalette.SoftGoldText
                        )
                        Text(
                            text = "Jamiah Muhammadia Badaria • Award Lists & Monthly Reports",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.88f)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onRefresh != null) {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("performance_portal_refresh_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Refresh portal",
                                    tint = JmbPortalPalette.SoftGoldText
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onBack,
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("واپس", color = PureWhite, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tab0Selected = selectedTab == 0
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (tab0Selected) JmbPortalPalette.WarmGold else PureWhite.copy(alpha = 0.10f),
                        border = if (tab0Selected) null else BorderStroke(1.dp, PureWhite.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTab = 0 }
                            .testTag("tab_award_list")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (tab0Selected) JmbPortalPalette.SidebarNavy else PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "امتحانی ایوارڈ لسٹ (Award Lists)",
                                color = if (tab0Selected) JmbPortalPalette.SidebarNavy else PureWhite,
                                fontWeight = if (tab0Selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }

                    val tab1Selected = selectedTab == 1
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (tab1Selected) JmbPortalPalette.WarmGold else PureWhite.copy(alpha = 0.10f),
                        border = if (tab1Selected) null else BorderStroke(1.dp, PureWhite.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTab = 1 }
                            .testTag("tab_monthly_report")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Assessment,
                                contentDescription = null,
                                tint = if (tab1Selected) JmbPortalPalette.SidebarNavy else PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "ماہانہ رپورٹ (Monthly Report)",
                                color = if (tab1Selected) JmbPortalPalette.SidebarNavy else PureWhite,
                                fontWeight = if (tab1Selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.5.dp, color = JmbPortalPalette.RichGold)
        SubtleSyncProgressBar(
            visible = isGeneratingPdf,
            testTag = "pdf_generation_progress_bar"
        )

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (selectedTab == 0) {
                AwardListSection(
                    classes = classes,
                    students = students,
                    results = results,
                    gradingConfig = gradingConfig,
                    defaultSession = defaultSession,
                    isGenerating = isGeneratingPdf,
                    onSaveStudentUrduNames = onSaveStudentUrduNames,
                    onGeneratePdf = { awardList, printImmediately ->
                        if (isGeneratingPdf) return@AwardListSection
                        scope.launch {
                            isGeneratingPdf = true
                            try {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val bytes = UrduAwardListPdfGenerator.generatePdfBytes(context, awardList)
                                        val bmps = if (printImmediately) emptyList()
                                        else UrduAwardListPdfGenerator.renderPreviewBitmaps(context, bytes)
                                        bytes to bmps
                                    }
                                }
                                result.onSuccess { (bytes, bmps) ->
                                    if (printImmediately) {
                                        UrduAwardListPdfGenerator.printPdf(
                                            context,
                                            "Jamiah_AwardList_${defaultSession}",
                                            bytes
                                        ).onFailure {
                                            Toast.makeText(context, it.message ?: "پرنٹ کرنے میں خرابی", Toast.LENGTH_LONG).show()
                                        }
                                    } else {
                                        previewIsAwardList = true
                                        previewPdfBytes = bytes
                                        previewBitmaps = bmps
                                        previewTitle = "امتحانی ایوارڈ لسٹ — ${awardList.className.ifBlank { "تمام درجات" }}"
                                    }
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "ایوارڈ لسٹ بنانے میں خرابی", Toast.LENGTH_LONG).show()
                                }
                            } finally {
                                isGeneratingPdf = false
                            }
                        }
                    }
                )
            } else {
                MonthlyReportSection(
                    classes = classes,
                    students = students,
                    subjects = subjects,
                    results = results,
                    attendance = attendance,
                    homeworkRecords = homeworkRecords,
                    behaviourRecords = behaviourRecords,
                    cleanlinessRecords = cleanlinessRecords,
                    gradingConfig = gradingConfig,
                    defaultSession = defaultSession,
                    isGenerating = isGeneratingPdf,
                    onGenerateCombinedReport = { report, printImmediately ->
                        if (isGeneratingPdf) return@MonthlyReportSection
                        scope.launch {
                            isGeneratingPdf = true
                            try {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val bytes = MonthlyPerformancePdfGenerator.generateCombinedPdfBytes(context, report)
                                        val bmps = if (printImmediately) emptyList()
                                        else MonthlyPerformancePdfGenerator.renderPreviewBitmaps(context, bytes)
                                        bytes to bmps
                                    }
                                }
                                result.onSuccess { (bytes, bmps) ->
                                    if (printImmediately) {
                                        MonthlyPerformancePdfGenerator.printPdf(
                                            context,
                                            "Jamiah_MonthlyReport_${report.monthYear}",
                                            bytes
                                        ).onFailure {
                                            Toast.makeText(context, it.message ?: "پرنٹ کرنے میں خرابی", Toast.LENGTH_LONG).show()
                                        }
                                    } else {
                                        previewIsAwardList = false
                                        previewPdfBytes = bytes
                                        previewBitmaps = bmps
                                        previewTitle = "مکمل ماہانہ رپورٹ (${report.cards.size} طلباء) — ${report.monthYear}"
                                    }
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "ماہانہ رپورٹ بنانے میں خرابی", Toast.LENGTH_LONG).show()
                                }
                            } finally {
                                isGeneratingPdf = false
                            }
                        }
                    }
                )
            }
        }
    }

    if (previewBitmaps != null && previewPdfBytes != null) {
        Dialog(
            onDismissRequest = { previewBitmaps = null; previewPdfBytes = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxSize(0.95f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(previewTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "صفحات: ${previewBitmaps.orEmpty().size} (A4 Printable PDF)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                val bytes = previewPdfBytes ?: return@IconButton
                                val jobName = if (previewIsAwardList) "Jamiah_AwardList" else "Jamiah_MonthlyReport"
                                val printRes = if (previewIsAwardList) {
                                    UrduAwardListPdfGenerator.printPdf(context, jobName, bytes)
                                } else {
                                    MonthlyPerformancePdfGenerator.printPdf(context, jobName, bytes)
                                }
                                printRes.onFailure {
                                    Toast.makeText(context, it.message ?: "پرنٹ کرنے میں خرابی", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.testTag("preview_print_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = "Print PDF")
                        }
                        IconButton(
                            onClick = {
                                val bytesToSave = previewPdfBytes ?: return@IconButton
                                val fileName = if (previewIsAwardList) "Jamiah_AwardList.pdf" else "Jamiah_Combined_MonthlyReport.pdf"
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        if (previewIsAwardList) {
                                            UrduAwardListPdfGenerator.savePdfToDownloads(context, fileName, bytesToSave)
                                        } else {
                                            MonthlyPerformancePdfGenerator.savePdfToDownloads(context, fileName, bytesToSave)
                                        }
                                    }
                                    res.onSuccess {
                                        Toast.makeText(context, "پی ڈی ایف ڈاؤن لوڈز میں محفوظ ہو گئی!", Toast.LENGTH_LONG).show()
                                    }.onFailure {
                                        Toast.makeText(context, "محفوظ کرنے میں خرابی: ${it.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            modifier = Modifier.testTag("download_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = "Download PDF")
                        }
                        IconButton(onClick = { previewBitmaps = null; previewPdfBytes = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close Preview")
                        }
                    }
                    HorizontalDivider(color = BlueSemantic.divider)
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFF334155))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(previewBitmaps.orEmpty()) { bmp ->
                            Card(elevation = CardDefaults.cardElevation(4.dp)) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "PDF Preview Page",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AwardListSection(
    classes: List<InstituteClass>,
    students: List<Student>,
    results: List<ExamResult>,
    gradingConfig: GradingConfig = GradingConfig(),
    defaultSession: String,
    isGenerating: Boolean,
    onGeneratePdf: (UrduAwardList, printImmediately: Boolean) -> Unit,
    onSaveStudentUrduNames: ((Map<String, String>) -> Unit)? = null,
) {
    var localUrduOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var pendingPrintAfterUrdu by remember { mutableStateOf<Boolean?>(null) }
    var reportDateIso by remember { mutableStateOf(com.example.ui.components.JmbDateHelpers.todayIso()) }

    val validResults = remember(results) {
        com.example.data.model.ResultValidationEngine.filterEligibleResults(results)
    }
    val eligibleClassIds = remember(classes, students, validResults) {
        com.example.data.model.ResultValidationEngine
            .filterEligibleClassesForAwards(classes, students, validResults)
            .map { it.id }
            .toSet()
    }
    val resultsByStudentId = remember(validResults) {
        validResults.groupBy { it.studentId }.mapValues { (_, list) ->
            list.maxByOrNull { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
        }
    }

    val sortedStudents = remember(students, eligibleClassIds, resultsByStudentId) {
        students.filter { st ->
            (st.classId in eligibleClassIds || resultsByStudentId.containsKey(st.id)) &&
                resultsByStudentId.containsKey(st.id)
        }.sortedWith { a, b -> ReportDataHelpers.compareRollNumbers(a.rollNumber, b.rollNumber) }
    }

    val awardEntries = remember(sortedStudents, resultsByStudentId, gradingConfig, localUrduOverrides) {
        val raw = sortedStudents.mapNotNull { st ->
            val latestResult = resultsByStudentId[st.id] ?: return@mapNotNull null
            val maxMarks = latestResult.totalMarks
            if (maxMarks <= 0.0) return@mapNotNull null
            val obtMarks = latestResult.obtainedMarks
            val grade = if (latestResult.grade.isNotBlank()) latestResult.grade
            else ReportDataHelpers.resolveGrade((obtMarks / maxMarks) * 100.0, gradingConfig)
            val effectiveUrdu = localUrduOverrides[st.id]?.takeIf { it.isNotBlank() } ?: st.urduName
            val resolvedName = UrduNameHelper.resolveUrduStudentName(effectiveUrdu, st.name)
            UrduAwardListEntry(
                studentId = st.id,
                studentNameUrdu = resolvedName,
                fatherNameUrdu = st.fatherName,
                rollNumber = st.rollNumber.ifBlank { "—" },
                classId = st.classId,
                className = st.className,
                maxMarks = maxMarks,
                obtainedMarks = obtMarks,
                grade = grade,
                hasResult = true,
                remarksUrdu = latestResult.urduDivision.ifBlank { latestResult.remarks }
            )
        }
        ReportDataHelpers.assignTiedPositions(raw)
            .sortedWith { a, b -> ReportDataHelpers.compareRollNumbers(a.rollNumber, b.rollNumber) }
    }

    fun buildAwardListWith(entries: List<UrduAwardListEntry>): UrduAwardList {
        return UrduAwardList(
            jamiahNameUrdu = "جامعہ محمدیہ بدریہ",
            examTitleUrdu = "امتحانی ایوارڈ لسٹ $defaultSession",
            className = "",
            subjectNameUrdu = "مجموعی نتائج",
            academicSession = defaultSession,
            examinerName = "",
            entries = entries
        )
    }

    fun requestPdf(printImmediately: Boolean) {
        val missing = UrduNameHelper.studentsMissingUrduName(
            sortedStudents.map { st ->
                val ov = localUrduOverrides[st.id]
                if (!ov.isNullOrBlank()) st.copy(urduName = ov) else st
            }
        )
        if (missing.isNotEmpty()) {
            pendingPrintAfterUrdu = printImmediately
        } else {
            onGeneratePdf(buildAwardListWith(awardEntries), printImmediately)
        }
    }

    val missingStudentsForDialog = remember(sortedStudents, localUrduOverrides, pendingPrintAfterUrdu) {
        if (pendingPrintAfterUrdu == null) emptyList()
        else UrduNameHelper.studentsMissingUrduName(
            sortedStudents.map { st ->
                val ov = localUrduOverrides[st.id]
                if (!ov.isNullOrBlank()) st.copy(urduName = ov) else st
            }
        )
    }

    if (pendingPrintAfterUrdu != null && missingStudentsForDialog.isNotEmpty()) {
        MissingUrduNamesDialog(
            students = missingStudentsForDialog,
            onDismiss = { pendingPrintAfterUrdu = null },
            onSaveAndContinue = { enteredMap ->
                val printNow = pendingPrintAfterUrdu ?: false
                pendingPrintAfterUrdu = null
                val merged = localUrduOverrides + enteredMap
                localUrduOverrides = merged
                onSaveStudentUrduNames?.invoke(enteredMap)
                val updatedEntries = awardEntries.map { entry ->
                    val newUrdu = merged[entry.studentId]
                    if (!newUrdu.isNullOrBlank()) entry.copy(studentNameUrdu = newUrdu) else entry
                }
                onGeneratePdf(buildAwardListWith(updatedEntries), printNow)
            }
        )
    }

    val headingColor = JmbPortalPalette.headingColor()
    val mutedColor = JmbPortalPalette.mutedTextColor()
    val readyCount = remember(awardEntries) { awardEntries.count { it.hasResult } }
    val pendingCount = remember(awardEntries, readyCount) { (awardEntries.size - readyCount).coerceAtLeast(0) }
    var showDateSelector by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(JmbPortalPalette.canvasBackground())
            .testTag("award_list_lazy_column"),
        contentPadding = PaddingValues(14.dp, 10.dp, 14.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("Students", "${awardEntries.size}", PrimaryBlue),
                    Triple("Ready", "$readyCount", StatusPresent),
                    Triple("Pending", "$pendingCount", StatusWarning)
                ).forEach { (label, value, tint) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = JmbPortalPalette.cardSurface(),
                        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedColor,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = value,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = tint
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "امتحانی ایوارڈ لسٹ (Award List)",
                                fontFamily = UrduNastaliqFamily,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = headingColor
                            )
                            Text(
                                "Session $defaultSession • Date: $reportDateIso",
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedColor
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showDateSelector = !showDateSelector },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = if (showDateSelector) "Hide Date" else "Date",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(JmbPortalPalette.WarmGold.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = JmbPortalPalette.RichGold,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    if (showDateSelector) {
                        com.example.ui.components.JmbDateSectionCard(
                            selectedDateIso = reportDateIso,
                            onDateSelected = { reportDateIso = it },
                            titleEn = "Award List Date",
                            titleUrdu = "ایوارڈ لسٹ کی تاریخ",
                            subtitle = "Reference date for this award list",
                            testTagPrefix = "award_list_date_section",
                            showQuickChips = true,
                            showDaySteppers = true
                        )
                    }

                    val ctaEnabled = awardEntries.isNotEmpty() && !isGenerating
                    val ctaGradient = if (ctaEnabled) {
                        Brush.horizontalGradient(listOf(JmbPortalPalette.DeepNavyTop, JmbPortalPalette.RoyalNavyMid, PrimaryBlue))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFF94A3B8)))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = if (ctaEnabled) 4.dp else 0.dp,
                            border = BorderStroke(1.dp, if (ctaEnabled) JmbPortalPalette.WarmGold.copy(alpha = 0.85f) else Color.Transparent),
                            color = Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ctaGradient)
                                .clickable(enabled = ctaEnabled) { requestPdf(false) }
                                .testTag("generate_award_pdf_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = JmbPortalPalette.WarmGold,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureAsPdf,
                                            contentDescription = "Generate Award List PDF",
                                            tint = JmbPortalPalette.SidebarNavy,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isGenerating) "تیار ہو رہی ہے..." else "ایوارڈ لسٹ پی ڈی ایف",
                                        fontFamily = UrduNastaliqFamily,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Preview & Download PDF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JmbPortalPalette.SoftGoldText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        JmbGoldButton(
                            text = "پرنٹ",
                            icon = Icons.Rounded.Print,
                            enabled = ctaEnabled,
                            onClick = { requestPdf(true) },
                            modifier = Modifier.testTag("print_award_pdf_button")
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "طلباء کی فہرست (${awardEntries.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    color = headingColor
                )
                Text(
                    "$readyCount / ${awardEntries.size} marked",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor
                )
            }
        }

        if (awardEntries.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Students Found",
                    subtitle = "No real student records exist in this selection yet."
                )
            }
        } else {
            items(awardEntries, key = { it.studentId }) { entry ->
                Card(
                    elevation = CardDefaults.cardElevation(1.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                    border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = JmbPortalPalette.subCardSurface(),
                            border = BorderStroke(1.dp, JmbPortalPalette.cardBorder())
                        ) {
                            Text(
                                text = entry.rollNumber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = headingColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                entry.studentNameUrdu,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = headingColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "رول: ${entry.rollNumber} • پوزیشن: ${entry.positionLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedColor
                            )
                        }
                        JmbStatusBadge(
                            text = if (entry.hasResult) {
                                "${entry.obtainedMarks.toInt()}/${entry.maxMarks.toInt()} (${entry.grade})"
                            } else {
                                "زیر التواء"
                            },
                            backgroundColor = if (entry.hasResult) StatusPresentBg else StatusWarningBg,
                            foregroundColor = if (entry.hasResult) StatusPresent else StatusWarning
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyReportSection(
    classes: List<InstituteClass> = emptyList(),
    students: List<Student>,
    subjects: List<Subject> = emptyList(),
    results: List<ExamResult>,
    attendance: List<AttendanceRecord>,
    homeworkRecords: List<DailyHomeworkRecord> = emptyList(),
    behaviourRecords: List<StudentBehaviourRecord> = emptyList(),
    cleanlinessRecords: List<StudentCleanlinessRecord> = emptyList(),
    gradingConfig: GradingConfig = GradingConfig(),
    defaultSession: String = "2026-2027",
    isGenerating: Boolean,
    onGenerateCombinedReport: (CombinedMonthlyReportData, printImmediately: Boolean) -> Unit,
) {
    val currentMonthPrefix = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    val currentMonthLabel = remember { SimpleDateFormat("MMMM yyyy", Locale.US).format(Date()) }
    var useAllRecordsFallback by remember { mutableStateOf(false) }

    val cards = remember(
        students, classes, subjects, results, attendance,
        homeworkRecords, behaviourRecords, cleanlinessRecords,
        useAllRecordsFallback, currentMonthPrefix, gradingConfig
    ) {
        ReportDataHelpers.computeCombinedMonthlyCards(
            students = students,
            classes = classes,
            subjects = subjects,
            results = results,
            attendance = attendance,
            homeworkRecords = homeworkRecords,
            behaviourRecords = behaviourRecords,
            cleanlinessRecords = cleanlinessRecords,
            monthPrefixIso = if (useAllRecordsFallback) "" else currentMonthPrefix,
            gradingConfig = gradingConfig
        )
    }

    val totalPages = remember(cards.size) { MonthlyPerformancePdfGenerator.computePageCount(cards.size) }

    fun buildReportData(): CombinedMonthlyReportData = CombinedMonthlyReportData(
        jamiahNameUrdu = "جامعہ محمدیہ بدریہ",
        jamiahNameEnglish = "Jamiah Muhammadia Badaria",
        monthYear = if (useAllRecordsFallback) "تمام ریکارڈ ($currentMonthLabel)" else currentMonthLabel,
        academicYear = defaultSession,
        cards = cards
    )

    val headingColor = JmbPortalPalette.headingColor()
    val mutedColor = JmbPortalPalette.mutedTextColor()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(JmbPortalPalette.canvasBackground()),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "مکمل ماہانہ رپورٹ — تمام درجات یکجا (Monthly Report)",
                        fontWeight = FontWeight.Bold,
                        color = headingColor
                    )
                    Text(
                        "ایک ہی پرنٹ ایبل A4 پی ڈی ایف جس میں تمام درجات کے ${cards.size} طلباء شامل ہیں۔ ہر صفحے پر 8 کارڈ (2×4 گرڈ)، اصل تصویر، حاضری، صفائی، اخلاق، ہوم ورک اور مضمون وار نمبرز۔",
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedColor
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !useAllRecordsFallback,
                            onClick = { useAllRecordsFallback = false },
                            label = { Text(currentMonthLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = useAllRecordsFallback,
                            onClick = { useAllRecordsFallback = true },
                            label = { Text("تمام ریکارڈ (All)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }

                    Text(
                        "کل صفحات: $totalPages  |  طلباء: ${cards.size}  |  درجات: ${classes.size}  |  ہوم ورک ریکارڈ: ${homeworkRecords.size}  |  اخلاق: ${behaviourRecords.size}  |  صفائی: ${cleanlinessRecords.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JmbNavyButton(
                            text = "مکمل ماہانہ رپورٹ پی ڈی ایف",
                            icon = Icons.Rounded.PictureAsPdf,
                            enabled = cards.isNotEmpty() && !isGenerating,
                            onClick = { onGenerateCombinedReport(buildReportData(), false) },
                            modifier = Modifier.weight(1f).testTag("generate_monthly_pdf_button")
                        )
                        JmbGoldButton(
                            text = "پرنٹ",
                            icon = Icons.Rounded.Print,
                            enabled = cards.isNotEmpty() && !isGenerating,
                            onClick = { onGenerateCombinedReport(buildReportData(), true) },
                            modifier = Modifier.testTag("print_monthly_pdf_button")
                        )
                    }
                }
            }
        }

        if (cards.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Students Found",
                    subtitle = "Add students and record attendance, homework, conduct, or exams to generate the combined monthly report."
                )
            }
        } else {
            items(cards, key = { it.studentId }) { c ->
                Card(
                    elevation = CardDefaults.cardElevation(1.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                    border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.studentName, fontWeight = FontWeight.Bold, color = headingColor)
                                Text(
                                    "رول: ${c.rollNumber} • درجہ: ${c.className}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mutedColor
                                )
                            }
                            JmbStatusBadge(
                                text = c.overallPercent?.let {
                                    "${String.format(Locale.US, "%.0f%%", it)} (${c.overallGrade})"
                                } ?: "—",
                                backgroundColor = JmbPortalPalette.subCardSurface(),
                                foregroundColor = headingColor
                            )
                        }
                        val fmt = { v: Double? -> v?.let { "${String.format(Locale.US, "%.0f%%", it)}" } ?: "—" }
                        Text(
                            "حاضری: ${fmt(c.attendancePercent)}  |  صفائی: ${fmt(c.cleanlinessPercent)}  |  اخلاق: ${fmt(c.behaviourPercent)}  |  ہوم ورک: ${fmt(c.homeworkPercent)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor
                        )
                    }
                }
            }
        }
    }
}

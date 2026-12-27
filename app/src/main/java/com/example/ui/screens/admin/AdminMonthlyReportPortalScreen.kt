package com.example.ui.screens.admin

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.data.model.MonthlyStudentCardData
import com.example.data.model.ReportDataHelpers
import com.example.data.model.RewardScoringConfig
import com.example.data.model.Student
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.Subject
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import com.example.util.MonthlyPerformancePdfGenerator
import com.example.util.UrduDateSheetFontProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

private const val MONTHLY_ALL_CLASSES = "__ALL_CLASSES__"
private const val MONTHLY_NAV_DASHBOARD = "dashboard"
private const val MONTHLY_NAV_GENERATE = "generate"
private const val MONTHLY_NAV_REPORTS = "view_reports"
private const val MONTHLY_NAV_ANALYTICS = "analytics"

private val MONTH_NAMES_SHORT = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

private val MONTH_NAMES_FULL = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

/**
 * Independent Monthly Report Portal aligned to the JMB reference design:
 * - Royal navy + metallic gold shell with official JMB logo & Nastaliq branding
 * - Month + Class (All Classes or Individual Class) filter bar + Generate Report CTA
 * - Real-data 4 KPI cards, Attendance/Homework Performance Overview line chart, Top Performers
 * - Interactive Monthly Report Preview with gold star progress seal, Print & Download PDF
 * - Complete 7-Core Student Metric Cards (Photo, Roll #, Name, HW%, Cln%, Beh%, Att%)
 */
@Composable
fun AdminMonthlyReportPortalScreen(
    classes: List<InstituteClass>,
    students: List<Student>,
    subjects: List<Subject>,
    results: List<ExamResult>,
    attendance: List<AttendanceRecord>,
    homeworkRecords: List<DailyHomeworkRecord>,
    behaviourRecords: List<StudentBehaviourRecord>,
    cleanlinessRecords: List<StudentCleanlinessRecord>,
    gradingConfig: GradingConfig,
    scoringConfig: RewardScoringConfig,
    defaultSession: String,
    onBack: () -> Unit,
    instituteName: String = "Jamiah Muhammadia Badaria (JMB)",
    onOpenSettings: (() -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val urduFontFamily = remember(context) { UrduDateSheetFontProvider.getUrduComposeFontFamily(context) }

    val now = remember { Calendar.getInstance() }
    val baseYear = now.get(Calendar.YEAR)
    var selectedYear by remember { mutableIntStateOf(baseYear) }
    var selectedMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH) + 1) } // 1..12
    var useAllRecords by remember { mutableStateOf(false) }
    var selectedClassId by remember { mutableStateOf(MONTHLY_ALL_CLASSES) }
    var studentQuery by remember { mutableStateOf("") }
    var activeNavId by remember { mutableStateOf(MONTHLY_NAV_DASHBOARD) }
    var selectedPreviewStudentId by remember { mutableStateOf("") }

    var previewBitmaps by remember { mutableStateOf<List<Bitmap>?>(null) }
    var previewPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewTitle by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }

    val monthPrefix = if (useAllRecords) "" else String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth)
    val monthLabel = if (useAllRecords) "All Recorded Data" else "${MONTH_NAMES_FULL[selectedMonth - 1]} $selectedYear"

    val selectedClassLabel = remember(classes, selectedClassId) {
        if (selectedClassId == MONTHLY_ALL_CLASSES) "All Classes"
        else classes.firstOrNull { it.id == selectedClassId }?.let { it.urduName.ifBlank { it.name } } ?: "Selected Class"
    }

    val classFilteredStudents = remember(students, selectedClassId) {
        students.filter { selectedClassId == MONTHLY_ALL_CLASSES || it.classId == selectedClassId }
    }

    val filteredStudents = remember(classFilteredStudents, studentQuery) {
        val q = studentQuery.trim().lowercase(Locale.ROOT)
        classFilteredStudents.filter {
            q.isBlank() ||
                it.name.lowercase(Locale.ROOT).contains(q) ||
                it.rollNumber.lowercase(Locale.ROOT).contains(q)
        }
    }

    val cards = remember(
        filteredStudents, classes, subjects, results, attendance,
        homeworkRecords, behaviourRecords, cleanlinessRecords,
        monthPrefix, gradingConfig, scoringConfig
    ) {
        ReportDataHelpers.computeCombinedMonthlyCards(
            students = filteredStudents,
            classes = classes,
            subjects = subjects,
            results = results,
            attendance = attendance,
            homeworkRecords = homeworkRecords,
            behaviourRecords = behaviourRecords,
            cleanlinessRecords = cleanlinessRecords,
            monthPrefixIso = monthPrefix,
            gradingConfig = gradingConfig,
            scoringConfig = scoringConfig
        )
    }

    // Ranked summary across recorded monthly categories (null if student has no recorded data)
    val rankedPerformance = remember(cards) {
        cards.mapNotNull { card ->
            val score = computeStudentSummaryScore(card)
            if (score != null) card to score else null
        }.sortedByDescending { it.second }
    }

    // KPI computations from real filtered cards (never fabricate percentages)
    val avgAttendancePct = remember(cards) {
        val vals = cards.mapNotNull { it.attendancePercent }
        if (vals.isEmpty()) null else vals.average()
    }
    val avgHomeworkPct = remember(cards) {
        val vals = cards.mapNotNull { it.homeworkPercent }
        if (vals.isEmpty()) null else vals.average()
    }
    val overallPerformancePct = remember(rankedPerformance) {
        if (rankedPerformance.isEmpty()) null else rankedPerformance.map { it.second }.average()
    }
    val presentQualifiedCount = remember(cards) {
        cards.count { (it.attendancePercent ?: 0.0) >= 75.0 }
    }
    val hwQualifiedCount = remember(cards) {
        cards.count { (it.homeworkPercent ?: 0.0) >= 60.0 }
    }

    // 4-month trend series ending at selectedMonth/selectedYear using real Attendance + Homework records
    val trendPoints = remember(
        classFilteredStudents, attendance, homeworkRecords,
        selectedYear, selectedMonth, scoringConfig
    ) {
        val classIds = classFilteredStudents.map { it.id }.toSet()
        val points = mutableListOf<MonthlyTrendPoint>()
        var y = selectedYear
        var m = selectedMonth
        val ymPairs = mutableListOf<Pair<Int, Int>>()
        repeat(4) {
            ymPairs.add(0, y to m)
            if (m == 1) {
                y -= 1
                m = 12
            } else {
                m -= 1
            }
        }
        ymPairs.forEach { (yr, mo) ->
            val prefix = String.format(Locale.US, "%04d-%02d", yr, mo)
            val attMonth = attendance.filter {
                it.studentId in classIds && it.date.startsWith(prefix)
            }
            val attPct = if (attMonth.isEmpty()) {
                null
            } else {
                val presentCnt = attMonth.count {
                    it.status.equals("Present", ignoreCase = true) || it.status.equals("Late", ignoreCase = true)
                }
                (presentCnt * 100.0) / attMonth.size
            }
            val hwMonth = homeworkRecords.filter {
                it.studentId in classIds && it.dateIso.startsWith(prefix)
            }
            val hwPct = ReportDataHelpers.computeHomeworkPercent(hwMonth, scoringConfig)
            points.add(
                MonthlyTrendPoint(
                    label = MONTH_NAMES_SHORT[mo - 1],
                    attendancePercent = attPct,
                    homeworkPercent = hwPct
                )
            )
        }
        points
    }

    val previewCard = remember(cards, rankedPerformance, selectedPreviewStudentId) {
        cards.firstOrNull { it.studentId == selectedPreviewStudentId }
            ?: rankedPerformance.firstOrNull()?.first
            ?: cards.firstOrNull()
    }

    fun exportPdf(targetCards: List<MonthlyStudentCardData>, title: String, printNow: Boolean) {
        if (isGenerating || targetCards.isEmpty()) return
        scope.launch {
            isGenerating = true
            try {
                val report = CombinedMonthlyReportData(
                    monthYear = monthLabel,
                    academicYear = defaultSession,
                    cards = targetCards
                )
                val bytes = withContext(Dispatchers.IO) {
                    MonthlyPerformancePdfGenerator.generateCombinedPdfBytes(context, report)
                }
                if (printNow) {
                    MonthlyPerformancePdfGenerator.printPdf(context, "Jamiah_Monthly_$monthLabel", bytes)
                        .onFailure { Toast.makeText(context, it.message ?: "Print failed", Toast.LENGTH_LONG).show() }
                } else {
                    val bmps = withContext(Dispatchers.IO) {
                        MonthlyPerformancePdfGenerator.renderPreviewBitmaps(context, bytes)
                    }
                    previewTitle = title
                    previewPdfBytes = bytes
                    previewBitmaps = bmps
                }
            } finally {
                isGenerating = false
            }
        }
    }

    val navItems = remember(cards, monthLabel, onOpenSettings) {
        buildList {
            add(JmbNavEntry(MONTHLY_NAV_DASHBOARD, "Dashboard", Icons.Rounded.Dashboard, "monthly_nav_dashboard") {
                activeNavId = MONTHLY_NAV_DASHBOARD
            })
            add(JmbNavEntry(MONTHLY_NAV_GENERATE, "Generate Report", Icons.Rounded.Description, "monthly_nav_generate") {
                activeNavId = MONTHLY_NAV_GENERATE
            })
            add(JmbNavEntry(MONTHLY_NAV_REPORTS, "View Reports", Icons.Rounded.BarChart, "monthly_nav_reports") {
                activeNavId = MONTHLY_NAV_REPORTS
            })
            add(JmbNavEntry(MONTHLY_NAV_ANALYTICS, "Analytics", Icons.Rounded.PieChart, "monthly_nav_analytics") {
                activeNavId = MONTHLY_NAV_ANALYTICS
            })
            if (onOpenSettings != null) {
                add(JmbNavEntry("settings", "Settings", Icons.Rounded.Settings, "monthly_nav_settings", onOpenSettings))
            }
        }
    }

    JmbPortalShell(
        portalTitle = "Monthly Report Portal",
        instituteName = instituteName,
        navItems = navItems,
        selectedNavId = activeNavId,
        isBusy = isGenerating,
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "monthly_report_portal_screen"
    ) { isWide ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("monthly_portal_lazy_column"),
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Reference Top Control Bar: Month dropdown + Class dropdown + Generate Report button
            item {
                MonthlyFilterControlCard(
                    isWide = isWide,
                    baseYear = baseYear,
                    selectedYear = selectedYear,
                    selectedMonth = selectedMonth,
                    useAllRecords = useAllRecords,
                    monthLabel = monthLabel,
                    classes = classes,
                    selectedClassId = selectedClassId,
                    selectedClassLabel = selectedClassLabel,
                    studentQuery = studentQuery,
                    canGenerate = cards.isNotEmpty() && !isGenerating,
                    urduFontFamily = urduFontFamily,
                    onSelectAllRecords = { useAllRecords = true },
                    onSelectYearMonth = { yr, mo ->
                        useAllRecords = false
                        selectedYear = yr
                        selectedMonth = mo
                    },
                    onSelectClass = { selectedClassId = it },
                    onSearchChange = { studentQuery = it },
                    onGenerateReport = {
                        exportPdf(cards, "Monthly Report ($monthLabel) — ${cards.size} Students", false)
                    }
                )
            }

            // 2. 4 KPI Cards (Dashboard & Analytics)
            if (activeNavId == MONTHLY_NAV_DASHBOARD || activeNavId == MONTHLY_NAV_ANALYTICS) {
                item {
                    val totalValue = "${cards.size}"
                    val presentValue = if (avgAttendancePct != null) "$presentQualifiedCount" else "—"
                    val presentSub = avgAttendancePct?.let { String.format(Locale.US, "(%.1f%%)", it) } ?: "No Data"
                    val hwValue = if (avgHomeworkPct != null) "$hwQualifiedCount" else "—"
                    val hwSub = avgHomeworkPct?.let { String.format(Locale.US, "(%.1f%%)", it) } ?: "No Data"
                    val perfValue = overallPerformancePct?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—"

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            JmbReferenceKpiCard(
                                value = totalValue,
                                label = "Total Students",
                                icon = Icons.Rounded.Groups,
                                iconTint = JmbPortalPalette.ChartBlue,
                                modifier = Modifier.weight(1f)
                            )
                            JmbReferenceKpiCard(
                                value = presentValue,
                                subtitle = presentSub,
                                label = "Present",
                                icon = Icons.Rounded.CheckCircle,
                                iconTint = StatusPresent,
                                modifier = Modifier.weight(1f)
                            )
                            JmbReferenceKpiCard(
                                value = hwValue,
                                subtitle = hwSub,
                                label = "Homework Done",
                                icon = Icons.Rounded.MenuBook,
                                iconTint = JmbPortalPalette.TopBarNavy,
                                modifier = Modifier.weight(1f)
                            )
                            JmbReferenceKpiCard(
                                value = perfValue,
                                label = "Overall Performance",
                                icon = Icons.Rounded.Star,
                                iconTint = Color(0xFFD97706),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                JmbReferenceKpiCard(
                                    value = totalValue,
                                    label = "Total Students",
                                    icon = Icons.Rounded.Groups,
                                    iconTint = JmbPortalPalette.ChartBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                JmbReferenceKpiCard(
                                    value = presentValue,
                                    subtitle = presentSub,
                                    label = "Present",
                                    icon = Icons.Rounded.CheckCircle,
                                    iconTint = StatusPresent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                JmbReferenceKpiCard(
                                    value = hwValue,
                                    subtitle = hwSub,
                                    label = "Homework Done",
                                    icon = Icons.Rounded.MenuBook,
                                    iconTint = JmbPortalPalette.TopBarNavy,
                                    modifier = Modifier.weight(1f)
                                )
                                JmbReferenceKpiCard(
                                    value = perfValue,
                                    label = "Overall Performance",
                                    icon = Icons.Rounded.Star,
                                    iconTint = Color(0xFFD97706),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Performance Overview Dual-Line Chart + Top Performers Ranked Card
            if (activeNavId == MONTHLY_NAV_DASHBOARD || activeNavId == MONTHLY_NAV_ANALYTICS) {
                item {
                    val chartCard: @Composable (Modifier) -> Unit = { mod ->
                        JmbPerformanceOverviewChart(
                            points = trendPoints,
                            modifier = mod
                        )
                    }
                    val performersCard: @Composable (Modifier) -> Unit = { mod ->
                        TopPerformersCard(
                            rankedPerformance = rankedPerformance.take(4),
                            urduFontFamily = urduFontFamily,
                            onSelectStudent = { stuId -> selectedPreviewStudentId = stuId },
                            modifier = mod
                        )
                    }
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            chartCard(Modifier.weight(1.35f))
                            performersCard(Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            chartCard(Modifier.fillMaxWidth())
                            performersCard(Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // 4. Bottom Monthly Report Preview Card (Dashboard & Generate Report)
            if (activeNavId == MONTHLY_NAV_DASHBOARD || activeNavId == MONTHLY_NAV_GENERATE) {
                item {
                    MonthlyReportPreviewCard(
                        isWide = isWide,
                        instituteName = instituteName,
                        monthLabel = monthLabel,
                        selectedClassLabel = selectedClassLabel,
                        previewCard = previewCard,
                        allCards = cards,
                        overallPerfPct = previewCard?.let(::computeStudentSummaryScore) ?: overallPerformancePct,
                        canExport = cards.isNotEmpty() && !isGenerating,
                        urduFontFamily = urduFontFamily,
                        onSelectPreviewStudent = { selectedPreviewStudentId = it },
                        onPrint = { exportPdf(cards, "Monthly Report ($monthLabel)", true) },
                        onDownloadPdf = {
                            exportPdf(cards, "Monthly Report ($monthLabel) — ${cards.size} Students", false)
                        }
                    )
                }
            }

            // 5. Complete 7-Core-Metrics Student Summary Cards (All Classes & Individual Class)
            if (activeNavId != MONTHLY_NAV_ANALYTICS) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Student Monthly Cards ($selectedClassLabel • ${cards.size})",
                            fontFamily = urduFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = JmbPortalPalette.headingColor()
                        )
                        Text(
                            text = "7 Core Metrics",
                            fontSize = 11.5.sp,
                            color = JmbPortalPalette.mutedTextColor()
                        )
                    }
                }

                if (cards.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Students Found",
                            subtitle = "Adjust class filter or search query, or add student records."
                        )
                    }
                } else {
                    items(cards, key = { it.studentId }) { c ->
                        MonthlyCoreStudentCard(
                            card = c,
                            urduFontFamily = urduFontFamily,
                            onPreviewInBanner = { selectedPreviewStudentId = c.studentId },
                            onDownloadIndividual = {
                                exportPdf(listOf(c), "${c.studentName} — $monthLabel", false)
                            }
                        )
                    }
                }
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            previewTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = {
                            previewPdfBytes?.let { MonthlyPerformancePdfGenerator.printPdf(context, "Jamiah_MonthlyReport", it) }
                        }) { Icon(Icons.Rounded.Print, contentDescription = "Print") }
                        IconButton(onClick = {
                            val bytes = previewPdfBytes ?: return@IconButton
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    MonthlyPerformancePdfGenerator.savePdfToDownloads(context, "Jamiah_MonthlyReport.pdf", bytes)
                                }
                                res.onSuccess {
                                    Toast.makeText(context, "Saved to Downloads/JamiahBadaria", Toast.LENGTH_LONG).show()
                                }.onFailure {
                                    Toast.makeText(context, it.message ?: "Save failed", Toast.LENGTH_LONG).show()
                                }
                            }
                        }) { Icon(Icons.Rounded.Download, contentDescription = "Download") }
                        IconButton(onClick = { previewBitmaps = null; previewPdfBytes = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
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
                                    contentDescription = "Monthly PDF Page",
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

private fun computeStudentSummaryScore(card: MonthlyStudentCardData): Double? {
    val parts = listOfNotNull(
        card.attendancePercent,
        card.homeworkPercent,
        card.behaviourPercent,
        card.cleanlinessPercent
    )
    return if (parts.isEmpty()) null else parts.average()
}

@Composable
private fun MonthlyFilterControlCard(
    isWide: Boolean,
    baseYear: Int,
    selectedYear: Int,
    selectedMonth: Int,
    useAllRecords: Boolean,
    monthLabel: String,
    classes: List<InstituteClass>,
    selectedClassId: String,
    selectedClassLabel: String,
    studentQuery: String,
    canGenerate: Boolean,
    urduFontFamily: FontFamily,
    onSelectAllRecords: () -> Unit,
    onSelectYearMonth: (Int, Int) -> Unit,
    onSelectClass: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onGenerateReport: () -> Unit,
) {
    var monthMenuOpen by remember { mutableStateOf(false) }
    var classMenuOpen by remember { mutableStateOf(false) }

    val yearOptions = remember(baseYear) { listOf(baseYear - 1, baseYear, baseYear + 1).distinct() }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val monthDropdown: @Composable (Modifier) -> Unit = { mod ->
                Box(modifier = mod) {
                    OutlinedButton(
                        onClick = { monthMenuOpen = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("monthly_month_dropdown")
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Month: $monthLabel",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                    DropdownMenu(
                        expanded = monthMenuOpen,
                        onDismissRequest = { monthMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Recorded Data", fontWeight = if (useAllRecords) FontWeight.Bold else FontWeight.Normal) },
                            onClick = {
                                onSelectAllRecords()
                                monthMenuOpen = false
                            }
                        )
                        HorizontalDivider()
                        yearOptions.forEach { yr ->
                            MONTH_NAMES_FULL.forEachIndexed { idx, name ->
                                val mo = idx + 1
                                val isSel = !useAllRecords && selectedYear == yr && selectedMonth == mo
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "$name $yr",
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        onSelectYearMonth(yr, mo)
                                        monthMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            val classDropdown: @Composable (Modifier) -> Unit = { mod ->
                Box(modifier = mod) {
                    OutlinedButton(
                        onClick = { classMenuOpen = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("monthly_class_dropdown")
                    ) {
                        Icon(Icons.Rounded.Class, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Class: $selectedClassLabel",
                            fontFamily = urduFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                    DropdownMenu(
                        expanded = classMenuOpen,
                        onDismissRequest = { classMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "All Classes",
                                    fontWeight = if (selectedClassId == MONTHLY_ALL_CLASSES) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                onSelectClass(MONTHLY_ALL_CLASSES)
                                classMenuOpen = false
                            }
                        )
                        classes.forEach { cls ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        cls.urduName.ifBlank { cls.name },
                                        fontFamily = urduFontFamily,
                                        fontWeight = if (selectedClassId == cls.id) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onSelectClass(cls.id)
                                    classMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            val generateBtn: @Composable (Modifier) -> Unit = { mod ->
                JmbNavyButton(
                    text = "Generate Report",
                    icon = Icons.Rounded.Assessment,
                    enabled = canGenerate,
                    onClick = onGenerateReport,
                    modifier = mod.testTag("monthly_generate_class_pdf_btn")
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    monthDropdown(Modifier.weight(1f))
                    classDropdown(Modifier.weight(1f))
                    generateBtn(Modifier)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    monthDropdown(Modifier.weight(1f))
                    classDropdown(Modifier.weight(1f))
                }
                generateBtn(Modifier.fillMaxWidth())
            }

            OutlinedTextField(
                value = studentQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Filter student name or roll #...", fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monthly_student_search")
            )
        }
    }
}

@Composable
private fun TopPerformersCard(
    rankedPerformance: List<Pair<MonthlyStudentCardData, Double>>,
    urduFontFamily: FontFamily,
    onSelectStudent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = "Top Performers",
                    color = JmbPortalPalette.headingColor(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
            }

            if (rankedPerformance.isEmpty()) {
                Surface(
                    color = JmbPortalPalette.subCardSurface(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No recorded performance scores for this period yet.",
                        color = JmbPortalPalette.mutedTextColor(),
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                rankedPerformance.forEachIndexed { idx, (card, score) ->
                    val rankBg = when (idx) {
                        0 -> JmbPortalPalette.WarmGold
                        1 -> Color(0xFFE2E8F0)
                        2 -> Color(0xFFFED7AA)
                        else -> JmbPortalPalette.tableHeaderSurface()
                    }
                    val rankFg = when (idx) {
                        0 -> JmbPortalPalette.SidebarNavy
                        1 -> Color(0xFF334155)
                        2 -> Color(0xFF9A3412)
                        else -> JmbPortalPalette.headingColor()
                    }

                    Surface(
                        onClick = { onSelectStudent(card.studentId) },
                        color = JmbPortalPalette.subCardSurface(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(rankBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    color = rankFg,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = card.studentName,
                                    color = JmbPortalPalette.headingColor(),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${card.className} • Roll #${card.rollNumber}",
                                    fontFamily = urduFontFamily,
                                    color = JmbPortalPalette.mutedTextColor(),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.0f%%", score),
                                color = JmbPortalPalette.headingColor(),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyReportPreviewCard(
    isWide: Boolean,
    instituteName: String,
    monthLabel: String,
    selectedClassLabel: String,
    previewCard: MonthlyStudentCardData?,
    allCards: List<MonthlyStudentCardData>,
    overallPerfPct: Double?,
    canExport: Boolean,
    urduFontFamily: FontFamily,
    onSelectPreviewStudent: (String) -> Unit,
    onPrint: () -> Unit,
    onDownloadPdf: () -> Unit,
) {
    var studentPickerOpen by remember { mutableStateOf(false) }

    val fmtPct: (Double?) -> String = { v ->
        v?.let { String.format(Locale.US, "%.1f%%", it) } ?: "— / No Data"
    }
    val ratingLabel = when {
        overallPerfPct == null -> "No Data"
        overallPerfPct >= 80.0 -> "Excellent\nProgress"
        overallPerfPct >= 60.0 -> "Good\nProgress"
        else -> "Needs\nAttention"
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_report_preview_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = JmbPortalPalette.TopBarNavy,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "Monthly Report Preview",
                        color = JmbPortalPalette.headingColor(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                }

                if (allCards.size > 1) {
                    Box {
                        OutlinedButton(
                            onClick = { studentPickerOpen = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = previewCard?.studentName ?: "Select Student",
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(
                            expanded = studentPickerOpen,
                            onDismissRequest = { studentPickerOpen = false }
                        ) {
                            allCards.take(40).forEach { item ->
                                DropdownMenuItem(
                                    text = { Text("${item.studentName} (#${item.rollNumber})") },
                                    onClick = {
                                        onSelectPreviewStudent(item.studentId)
                                        studentPickerOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = JmbPortalPalette.subCardSurface(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OfficialInstituteLogo(size = 84.dp, cornerRadius = 16.dp, showBorder = true)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = instituteName.ifBlank { "Jamiah Muhammadia Badaria (JMB)" },
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = JmbPortalPalette.headingColor()
                                )
                                Text(
                                    text = "Monthly Academic Progress Report • $monthLabel",
                                    fontSize = 12.sp,
                                    color = JmbPortalPalette.mutedTextColor()
                                )
                                Spacer(Modifier.height(4.dp))
                                PreviewStatRow("Student Name", previewCard?.studentName ?: "—")
                                PreviewStatRow("Class", previewCard?.className ?: selectedClassLabel, fontFamily = urduFontFamily)
                                PreviewStatRow("Attendance", fmtPct(previewCard?.attendancePercent))
                                PreviewStatRow("Homework Completion", fmtPct(previewCard?.homeworkPercent))
                                PreviewStatRow("Overall Performance", fmtPct(overallPerfPct))
                            }
                            ProgressSealBadge(ratingLabel = ratingLabel)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OfficialInstituteLogo(size = 64.dp, cornerRadius = 14.dp, showBorder = true)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = instituteName.ifBlank { "Jamiah Muhammadia Badaria (JMB)" },
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = JmbPortalPalette.headingColor()
                                )
                                Text(
                                    text = "Monthly Academic Progress Report",
                                    fontSize = 11.5.sp,
                                    color = JmbPortalPalette.mutedTextColor()
                                )
                                Text(
                                    text = monthLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = JmbPortalPalette.TopBarNavy
                                )
                            }
                            ProgressSealBadge(ratingLabel = ratingLabel)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            PreviewStatRow("Student Name", previewCard?.studentName ?: "—")
                            PreviewStatRow("Class", previewCard?.className ?: selectedClassLabel, fontFamily = urduFontFamily)
                            PreviewStatRow("Attendance", fmtPct(previewCard?.attendancePercent))
                            PreviewStatRow("Homework Completion", fmtPct(previewCard?.homeworkPercent))
                            PreviewStatRow("Overall Performance", fmtPct(overallPerfPct))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                    ) {
                        JmbNavyButton(
                            text = "Print",
                            icon = Icons.Rounded.Print,
                            enabled = canExport,
                            onClick = onPrint,
                            modifier = Modifier.testTag("monthly_print_class_pdf_btn")
                        )
                        JmbGoldButton(
                            text = "Download PDF",
                            icon = Icons.Rounded.Download,
                            enabled = canExport,
                            onClick = onDownloadPdf,
                            modifier = Modifier.testTag("monthly_preview_download_pdf_btn")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewStatRow(
    label: String,
    value: String,
    fontFamily: FontFamily? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label:",
            fontSize = 12.sp,
            color = JmbPortalPalette.mutedTextColor(),
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            fontFamily = fontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = JmbPortalPalette.headingColor(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProgressSealBadge(ratingLabel: String) {
    Surface(
        color = JmbPortalPalette.SidebarNavy,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, JmbPortalPalette.RichGold)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(JmbPortalPalette.WarmGold.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = JmbPortalPalette.WarmGold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = ratingLabel,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Clean card displaying STRICTLY the 7 core Monthly Report items + Individual PDF action. */
@Composable
private fun MonthlyCoreStudentCard(
    card: MonthlyStudentCardData,
    urduFontFamily: FontFamily,
    onPreviewInBanner: () -> Unit,
    onDownloadIndividual: () -> Unit,
) {
    Card(
        onClick = onPreviewInBanner,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        elevation = CardDefaults.cardElevation(1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_card_${card.studentId}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                StudentAvatar(
                    name = card.studentName,
                    photoBase64 = card.photoBase64,
                    photoUrl = "",
                    size = 48.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        card.studentName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = JmbPortalPalette.headingColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Roll #${card.rollNumber}  •  ${card.className}",
                        fontFamily = urduFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = JmbPortalPalette.mutedTextColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDownloadIndividual,
                    modifier = Modifier.testTag("monthly_individual_pdf_${card.studentId}")
                ) {
                    Icon(
                        Icons.Rounded.PictureAsPdf,
                        contentDescription = "Individual Student Report PDF",
                        tint = JmbPortalPalette.TopBarNavy
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricProgressRow("Homework (ہوم ورک)", card.homeworkPercent, urduFontFamily)
                MetricProgressRow("Cleanliness (صفائی)", card.cleanlinessPercent, urduFontFamily)
                MetricProgressRow("Behaviour (اخلاق)", card.behaviourPercent, urduFontFamily)
                MetricProgressRow("Attendance (حاضری)", card.attendancePercent, urduFontFamily)
            }
        }
    }
}

@Composable
private fun MetricProgressRow(
    label: String,
    percent: Double?,
    urduFontFamily: FontFamily,
) {
    val barColor = when {
        percent == null -> MaterialTheme.colorScheme.outlineVariant
        percent >= 80.0 -> StatusPresent
        percent >= 60.0 -> StatusWarning
        else -> StatusAbsent
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                label,
                fontFamily = urduFontFamily,
                style = MaterialTheme.typography.labelMedium,
                color = JmbPortalPalette.headingColor()
            )
            Text(
                text = percent?.let { String.format(Locale.US, "%.0f%%", it) } ?: "— / No Data",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (percent == null) JmbPortalPalette.mutedTextColor() else barColor
            )
        }
        LinearProgressIndicator(
            progress = { ((percent ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f) },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

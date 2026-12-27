package com.example.ui.screens.admin

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.ExamResult
import com.example.data.model.GradingConfig
import com.example.data.model.HomeworkAssignment
import com.example.data.model.InstituteClass
import com.example.data.model.ReportDataHelpers
import com.example.data.model.RewardScoringConfig
import com.example.data.model.SavedRewardListRecord
import com.example.data.model.Student
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.Subject
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.util.MissingUrduNamesDialog
import com.example.util.RewardListPdfGenerator
import com.example.util.UrduAwardListPdfGenerator
import com.example.util.UrduNameHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val REWARD_ALL_CLASSES = "__ALL__"

@Composable
fun AdminRewardListPortalScreen(
    classes: List<InstituteClass>,
    students: List<Student>,
    subjects: List<Subject>,
    results: List<ExamResult>,
    homeworkRecords: List<DailyHomeworkRecord>,
    homeworkAssignments: List<HomeworkAssignment>,
    behaviourRecords: List<StudentBehaviourRecord>,
    cleanlinessRecords: List<StudentCleanlinessRecord>,
    gradingConfig: GradingConfig,
    scoringConfig: RewardScoringConfig,
    savedRewardLists: List<SavedRewardListRecord>,
    defaultSession: String,
    isBusy: Boolean,
    initialSubTab: Int = 0,
    onSaveHomeworkBatch: (List<DailyHomeworkRecord>) -> Unit,
    onSaveBehaviourBatch: (List<StudentBehaviourRecord>) -> Unit,
    onSaveCleanlinessBatch: (List<StudentCleanlinessRecord>) -> Unit,
    onSaveHomeworkAssignment: (HomeworkAssignment) -> Unit,
    onDeleteHomeworkAssignment: (HomeworkAssignment) -> Unit,
    onSaveScoringConfig: (RewardScoringConfig) -> Unit,
    onSaveRewardList: (SavedRewardListRecord) -> Unit,
    onDeleteRewardList: (SavedRewardListRecord) -> Unit,
    onSaveStudentUrduNames: ((Map<String, String>) -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
    onBack: () -> Unit,
    instituteName: String = "Jamiah Muhammadia Badaria (JMB)",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // 0: Reward Rankings, 1: Exam Award List, 2: Homework/Conduct (3-Status), 3: Weights & Criteria, 4: History
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }

    var previewBitmaps by remember { mutableStateOf<List<Bitmap>?>(null) }
    var previewPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewTitle by remember { mutableStateOf("") }
    var isGeneratingPdf by remember { mutableStateOf(false) }

    fun openPdfPreview(title: String, pdfBytes: ByteArray, printNow: Boolean) {
        if (printNow) {
            UrduAwardListPdfGenerator.printPdf(context, "Jamiah_RewardList", pdfBytes)
                .onFailure { Toast.makeText(context, it.message ?: "Print failed", Toast.LENGTH_LONG).show() }
        } else {
            scope.launch {
                val bmps = withContext(Dispatchers.IO) {
                    UrduAwardListPdfGenerator.renderPreviewBitmaps(context, pdfBytes)
                }
                previewTitle = title
                previewPdfBytes = pdfBytes
                previewBitmaps = bmps
            }
        }
    }

    val navEntries = remember(savedRewardLists.size) {
        listOf(
            JmbNavEntry("rankings", "Reward Ranking", Icons.Rounded.EmojiEvents, "reward_tab_rankings") { selectedTab = 0 },
            JmbNavEntry("exam_award", "Exam Award List", Icons.Rounded.PictureAsPdf, "reward_tab_exam_award") { selectedTab = 1 },
            JmbNavEntry("hw_conduct", "Homework & Conduct", Icons.Rounded.MenuBook, "reward_tab_homework_conduct") { selectedTab = 2 },
            JmbNavEntry("weights", "Scoring Weights", Icons.Rounded.Tune, "reward_tab_weights") { selectedTab = 3 },
            JmbNavEntry("history", "History (${savedRewardLists.size})", Icons.Rounded.History, "reward_tab_history") { selectedTab = 4 },
        )
    }
    val activeNavId = when (selectedTab) {
        0 -> "rankings"
        1 -> "exam_award"
        2 -> "hw_conduct"
        3 -> "weights"
        else -> "history"
    }

    JmbPortalShell(
        portalTitle = "Reward List Portal • انعامات پورٹل",
        instituteName = instituteName,
        tagline = "Merit • Discipline • Transparency",
        navItems = navEntries,
        selectedNavId = activeNavId,
        isBusy = isBusy || isGeneratingPdf,
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "reward_list_portal_screen"
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(JmbPortalPalette.canvasBackground())
        ) {
            when (selectedTab) {
                0 -> RewardRankingSection(
                    classes = classes,
                    students = students,
                    results = results,
                    homeworkRecords = homeworkRecords,
                    behaviourRecords = behaviourRecords,
                    cleanlinessRecords = cleanlinessRecords,
                    scoringConfig = scoringConfig,
                    defaultSession = defaultSession,
                    isGenerating = isGeneratingPdf,
                    onSaveToHistory = onSaveRewardList,
                    onSaveStudentUrduNames = onSaveStudentUrduNames,
                    onExportPdf = { rec, printNow ->
                        scope.launch {
                            isGeneratingPdf = true
                            try {
                                val bytes = withContext(Dispatchers.IO) {
                                    RewardListPdfGenerator.generatePdfBytes(context, rec)
                                }
                                openPdfPreview(rec.title, bytes, printNow)
                            } finally {
                                isGeneratingPdf = false
                            }
                        }
                    }
                )
                1 -> AwardListSection(
                    classes = classes,
                    students = students,
                    results = results,
                    gradingConfig = gradingConfig,
                    defaultSession = defaultSession,
                    isGenerating = isGeneratingPdf,
                    onSaveStudentUrduNames = onSaveStudentUrduNames,
                    onGeneratePdf = { awardList, printImmediately ->
                        scope.launch {
                            isGeneratingPdf = true
                            try {
                                val bytes = withContext(Dispatchers.IO) {
                                    UrduAwardListPdfGenerator.generatePdfBytes(context, awardList)
                                }
                                openPdfPreview("امتحانی ایوارڈ لسٹ — ${awardList.className}", bytes, printImmediately)
                            } finally {
                                isGeneratingPdf = false
                            }
                        }
                    }
                )
                2 -> AdminHomeworkAndConductScreen(
                    classes = classes,
                    students = students,
                    subjects = subjects,
                    homeworkRecords = homeworkRecords,
                    behaviourRecords = behaviourRecords,
                    cleanlinessRecords = cleanlinessRecords,
                    homeworkAssignments = homeworkAssignments,
                    scoringConfig = scoringConfig,
                    embeddedMode = true,
                    isBusy = isBusy,
                    onSaveHomeworkBatch = onSaveHomeworkBatch,
                    onSaveBehaviourBatch = onSaveBehaviourBatch,
                    onSaveCleanlinessBatch = onSaveCleanlinessBatch,
                    onSaveHomeworkAssignment = onSaveHomeworkAssignment,
                    onDeleteHomeworkAssignment = onDeleteHomeworkAssignment,
                    onBack = { selectedTab = 0 }
                )
                3 -> RewardScoringConfigSection(
                    current = scoringConfig,
                    isBusy = isBusy,
                    onSave = onSaveScoringConfig
                )
                else -> SavedRewardListsHistorySection(
                    records = savedRewardLists,
                    onDelete = onDeleteRewardList,
                    onPreviewPdf = { rec, printNow ->
                        scope.launch {
                            isGeneratingPdf = true
                            try {
                                val bytes = withContext(Dispatchers.IO) {
                                    RewardListPdfGenerator.generatePdfBytes(context, rec)
                                }
                                openPdfPreview(rec.title, bytes, printNow)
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
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize(0.95f)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(previewTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            previewPdfBytes?.let { UrduAwardListPdfGenerator.printPdf(context, "Jamiah_RewardList", it) }
                        }) { Icon(Icons.Rounded.Print, contentDescription = "Print") }
                        IconButton(onClick = {
                            val bytes = previewPdfBytes ?: return@IconButton
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    UrduAwardListPdfGenerator.savePdfToDownloads(context, "Jamiah_RewardList.pdf", bytes)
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
                        modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF334155)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(previewBitmaps.orEmpty()) { bmp ->
                            Card(elevation = CardDefaults.cardElevation(4.dp)) {
                                Image(bitmap = bmp.asImageBitmap(), contentDescription = "Reward PDF Page", contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardRankingSection(
    classes: List<InstituteClass>,
    students: List<Student>,
    results: List<ExamResult>,
    homeworkRecords: List<DailyHomeworkRecord>,
    behaviourRecords: List<StudentBehaviourRecord>,
    cleanlinessRecords: List<StudentCleanlinessRecord>,
    scoringConfig: RewardScoringConfig,
    defaultSession: String,
    isGenerating: Boolean,
    onSaveToHistory: (SavedRewardListRecord) -> Unit,
    onExportPdf: (SavedRewardListRecord, printNow: Boolean) -> Unit,
    onSaveStudentUrduNames: ((Map<String, String>) -> Unit)? = null,
) {
    var reportDateIso by remember { mutableStateOf(com.example.ui.components.JmbDateHelpers.todayIso()) }
    val currentMonthPrefix = remember(reportDateIso) { reportDateIso.take(7) }
    val currentMonthLabel = remember(reportDateIso) {
        val cal = com.example.ui.components.JmbDateHelpers.parseIsoToCalendar(reportDateIso)
        SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    }
    var selectedClassId by remember { mutableStateOf(REWARD_ALL_CLASSES) }
    var filterThisMonthOnly by remember { mutableStateOf(false) }
    var localUrduOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var pendingPrintAfterUrdu by remember { mutableStateOf<Boolean?>(null) }

    val validResults = remember(results) {
        com.example.data.model.ResultValidationEngine.filterEligibleResults(results)
    }
    val eligibleClasses = remember(classes, students, validResults) {
        com.example.data.model.ResultValidationEngine.filterEligibleClassesForAwards(classes, students, validResults)
    }
    val eligibleClassIds = remember(eligibleClasses) { eligibleClasses.map { it.id }.toSet() }
    val excludedClassCount = (classes.size - eligibleClasses.size).coerceAtLeast(0)

    val filteredStudents = remember(students, selectedClassId, eligibleClassIds) {
        val base = if (eligibleClasses.isEmpty()) emptyList()
        else students.filter { it.classId in eligibleClassIds }
        if (selectedClassId == REWARD_ALL_CLASSES) base else base.filter { it.classId == selectedClassId }
    }
    val classLabel = remember(eligibleClasses, selectedClassId) {
        if (selectedClassId == REWARD_ALL_CLASSES) "All Eligible Classes"
        else eligibleClasses.firstOrNull { it.id == selectedClassId }?.let { it.urduName.ifBlank { it.name } }.orEmpty()
    }

    val rankings = remember(
        filteredStudents, eligibleClasses, validResults, homeworkRecords,
        behaviourRecords, cleanlinessRecords, scoringConfig, filterThisMonthOnly, currentMonthPrefix, localUrduOverrides
    ) {
        val patched = filteredStudents.map { st ->
            val ov = localUrduOverrides[st.id]
            if (!ov.isNullOrBlank()) st.copy(urduName = ov) else st
        }
        ReportDataHelpers.computeRewardRankings(
            students = patched,
            classes = eligibleClasses,
            results = validResults,
            homeworkRecords = homeworkRecords,
            behaviourRecords = behaviourRecords,
            cleanlinessRecords = cleanlinessRecords,
            scoringConfig = scoringConfig,
            monthPrefixIso = if (filterThisMonthOnly) currentMonthPrefix else ""
        )
    }

    fun buildRecord(overrideEntries: List<com.example.data.model.RewardListEntrySnapshot> = rankings) = SavedRewardListRecord(
        title = "Reward List — ${if (filterThisMonthOnly) currentMonthLabel else "All Recorded"}",
        periodLabel = if (filterThisMonthOnly) currentMonthLabel else "All Records",
        classId = if (selectedClassId == REWARD_ALL_CLASSES) "" else selectedClassId,
        className = classLabel,
        academicSession = defaultSession,
        examWeight = scoringConfig.examWeight,
        homeworkWeight = scoringConfig.homeworkWeight,
        behaviourWeight = scoringConfig.behaviourWeight,
        cleanlinessWeight = scoringConfig.cleanlinessWeight,
        partialHomeworkScorePercent = scoringConfig.partialHomeworkScorePercent,
        entries = overrideEntries,
    )

    fun requestRewardPdf(printNow: Boolean) {
        val patched = filteredStudents.map { st ->
            val ov = localUrduOverrides[st.id]
            if (!ov.isNullOrBlank()) st.copy(urduName = ov) else st
        }
        val missing = UrduNameHelper.studentsMissingUrduName(patched)
        if (missing.isNotEmpty()) {
            pendingPrintAfterUrdu = printNow
        } else {
            onExportPdf(buildRecord(), printNow)
        }
    }

    if (pendingPrintAfterUrdu != null) {
        val missing = UrduNameHelper.studentsMissingUrduName(
            filteredStudents.map { st ->
                val ov = localUrduOverrides[st.id]
                if (!ov.isNullOrBlank()) st.copy(urduName = ov) else st
            }
        )
        if (missing.isNotEmpty()) {
            MissingUrduNamesDialog(
                students = missing,
                onDismiss = { pendingPrintAfterUrdu = null },
                onSaveAndContinue = { entered ->
                    val printNow = pendingPrintAfterUrdu ?: false
                    pendingPrintAfterUrdu = null
                    val merged = localUrduOverrides + entered
                    localUrduOverrides = merged
                    onSaveStudentUrduNames?.invoke(entered)
                    val updatedEntries = rankings.map { e ->
                        val newU = merged[e.studentId]
                        if (!newU.isNullOrBlank()) e.copy(studentName = newU) else e
                    }
                    onExportPdf(buildRecord(updatedEntries), printNow)
                }
            )
        } else {
            pendingPrintAfterUrdu = null
        }
    }

    val headingColor = JmbPortalPalette.headingColor()
    val mutedColor = JmbPortalPalette.mutedTextColor()
    val qualifiedCount = remember(rankings) { rankings.count { it.weightedScore != null } }
    val topPercent = remember(rankings) { rankings.mapNotNull { it.weightedScore }.maxOrNull() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(JmbPortalPalette.canvasBackground()),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                JmbReferenceKpiCard(
                    value = "${rankings.size}",
                    label = "Students",
                    icon = Icons.Rounded.EmojiEvents,
                    iconTint = PrimaryBlue,
                    modifier = Modifier.weight(1f)
                )
                JmbReferenceKpiCard(
                    value = "$qualifiedCount",
                    label = "Ranked",
                    icon = Icons.Rounded.BookmarkAdd,
                    iconTint = StatusPresent,
                    modifier = Modifier.weight(1f)
                )
                JmbReferenceKpiCard(
                    value = topPercent?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—",
                    label = "Top Score",
                    icon = Icons.Rounded.Tune,
                    iconTint = JmbPortalPalette.RichGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            com.example.ui.components.JmbDateSectionCard(
                selectedDateIso = reportDateIso,
                onDateSelected = { reportDateIso = it },
                titleEn = "Reward List Date",
                titleUrdu = "انعامات لسٹ کی تاریخ",
                subtitle = "Sets the active month filter & reference date",
                testTagPrefix = "reward_list_date_section",
                showQuickChips = true,
                showDaySteppers = true
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Transparent Weighted Reward List",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = headingColor,
                            modifier = Modifier.weight(1f)
                        )
                        JmbStatusBadge(
                            text = "Merit System",
                            backgroundColor = JmbPortalPalette.WarmGold.copy(alpha = 0.24f),
                            foregroundColor = headingColor
                        )
                    }
                    Text(
                        "Weights: Exam ${scoringConfig.examWeight.toInt()}% • HW ${scoringConfig.homeworkWeight.toInt()}% (Partial=${scoringConfig.partialHomeworkScorePercent.toInt()}%) • Behaviour ${scoringConfig.behaviourWeight.toInt()}% • Cleanliness ${scoringConfig.cleanlinessWeight.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor
                    )
                    Text(
                        "Only recorded categories contribute (no fake percentages). This ranking is separate from Official Exam Results.",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor
                    )
                    if (excludedClassCount > 0) {
                        Text(
                            "$excludedClassCount class(es) hidden because they have no entered or finalized exam results yet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusWarning
                        )
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !filterThisMonthOnly,
                            onClick = { filterThisMonthOnly = false },
                            label = { Text("All Records") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = filterThisMonthOnly,
                            onClick = { filterThisMonthOnly = true },
                            label = { Text(currentMonthLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = selectedClassId == REWARD_ALL_CLASSES,
                            onClick = { selectedClassId = REWARD_ALL_CLASSES },
                            label = { Text("Eligible Classes (${eligibleClasses.size})") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        eligibleClasses.forEach { cls ->
                            FilterChip(
                                selected = selectedClassId == cls.id,
                                onClick = { selectedClassId = cls.id },
                                label = { Text(cls.urduName.ifBlank { cls.name }) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JmbNavyButton(
                            text = "PDF",
                            icon = Icons.Rounded.PictureAsPdf,
                            enabled = rankings.isNotEmpty() && !isGenerating,
                            onClick = { requestRewardPdf(false) },
                            modifier = Modifier.weight(1f).testTag("reward_generate_pdf_btn")
                        )
                        JmbGoldButton(
                            text = "Print",
                            icon = Icons.Rounded.Print,
                            enabled = rankings.isNotEmpty() && !isGenerating,
                            onClick = { requestRewardPdf(true) }
                        )
                        OutlinedButton(
                            enabled = rankings.isNotEmpty(),
                            onClick = { onSaveToHistory(buildRecord()) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("reward_save_history_btn")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save", modifier = Modifier.size(16.dp), tint = headingColor)
                            Spacer(Modifier.width(4.dp))
                            Text("Save", fontSize = 12.sp, color = headingColor, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (rankings.isEmpty()) {
            item { EmptyStateCard("No Students Found", "Add students and record exam/homework/conduct entries.") }
        } else {
            val fmt: (Double?) -> String = { v -> v?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—" }
            items(rankings, key = { it.studentId }) { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                    border = BorderStroke(
                        1.dp,
                        if (item.rank in 1..3) JmbPortalPalette.RichGold.copy(alpha = 0.65f) else JmbPortalPalette.cardBorder()
                    ),
                    elevation = CardDefaults.cardElevation(1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "${if (item.rank > 0) "#${item.rank} " else ""}${item.studentName}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = headingColor
                            )
                            Text(
                                "Roll: ${item.rollNumber} • ${item.className} • ${item.positionLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedColor
                            )
                            Text(
                                "Exam: ${fmt(item.examPercent)}  |  HW: ${fmt(item.homeworkPercent)}  |  Beh: ${fmt(item.behaviourPercent)}  |  Cln: ${fmt(item.cleanlinessPercent)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedColor
                            )
                        }
                        JmbStatusBadge(
                            text = item.weightedScore?.let { String.format(Locale.US, "%.1f%%", it) } ?: "No Data",
                            backgroundColor = if (item.weightedScore != null) {
                                if (item.rank in 1..3) JmbPortalPalette.WarmGold.copy(alpha = 0.25f) else StatusPresentBg
                            } else JmbPortalPalette.subCardSurface(),
                            foregroundColor = if (item.weightedScore != null) {
                                if (item.rank in 1..3) headingColor else StatusPresent
                            } else mutedColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardScoringConfigSection(
    current: RewardScoringConfig,
    isBusy: Boolean,
    onSave: (RewardScoringConfig) -> Unit,
) {
    var examW by remember(current) { mutableDoubleStateOf(current.examWeight) }
    var hwW by remember(current) { mutableDoubleStateOf(current.homeworkWeight) }
    var behW by remember(current) { mutableDoubleStateOf(current.behaviourWeight) }
    var clnW by remember(current) { mutableDoubleStateOf(current.cleanlinessWeight) }
    var partialHw by remember(current) { mutableDoubleStateOf(current.partialHomeworkScorePercent) }
    var goodPct by remember(current) { mutableDoubleStateOf(current.goodRatingPercent) }
    var normalPct by remember(current) { mutableDoubleStateOf(current.normalRatingPercent) }
    var badPct by remember(current) { mutableDoubleStateOf(current.badRatingPercent) }
    var criteriaText by remember(current) { mutableStateOf(current.behaviourCriteria.joinToString(", ")) }

    val headingColor = JmbPortalPalette.headingColor()
    val mutedColor = JmbPortalPalette.mutedTextColor()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(JmbPortalPalette.canvasBackground()),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Configurable Category Weights", fontWeight = FontWeight.Bold, color = headingColor)
                    Text("Total weight: ${(examW + hwW + behW + clnW).toInt()}% (automatically normalized over categories with real records)", style = MaterialTheme.typography.bodySmall, color = mutedColor)

                    WeightSlider("Exam Weight", examW) { examW = it }
                    WeightSlider("Homework Weight", hwW) { hwW = it }
                    WeightSlider("Behaviour Weight", behW) { behW = it }
                    WeightSlider("Cleanliness Weight", clnW) { clnW = it }

                    HorizontalDivider(color = JmbPortalPalette.cardBorder())
                    Text("3-Status Homework Scoring", fontWeight = FontWeight.Bold, color = headingColor)
                    Text("Complete (کر لیا ہے) = 100%  •  Not Done (نہیں کیا ہے) = 0%", style = MaterialTheme.typography.bodySmall, color = mutedColor)
                    WeightSlider("Partial (تھوڑا کیا ہے) Score", partialHw) { partialHw = it }

                    HorizontalDivider(color = JmbPortalPalette.cardBorder())
                    Text("Conduct Rating Scores (Behaviour & Cleanliness)", fontWeight = FontWeight.Bold, color = headingColor)
                    WeightSlider("Good (بہترین)", goodPct) { goodPct = it }
                    WeightSlider("Normal (مناسب)", normalPct) { normalPct = it }
                    WeightSlider("Needs Improvement (توجہ طلب)", badPct) { badPct = it }

                    OutlinedTextField(
                        value = criteriaText,
                        onValueChange = { criteriaText = it },
                        label = { Text("Behaviour Criteria (comma separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    JmbNavyButton(
                        text = "Save Scoring Settings",
                        icon = Icons.Rounded.Save,
                        enabled = !isBusy,
                        onClick = {
                            val criteria = criteriaText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            onSave(
                                current.copy(
                                    examWeight = examW,
                                    homeworkWeight = hwW,
                                    behaviourWeight = behW,
                                    cleanlinessWeight = clnW,
                                    partialHomeworkScorePercent = partialHw,
                                    goodRatingPercent = goodPct,
                                    normalRatingPercent = normalPct,
                                    badRatingPercent = badPct,
                                    behaviourCriteria = criteria.ifEmpty { RewardScoringConfig().behaviourCriteria },
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_reward_scoring_btn")
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightSlider(label: String, value: Double, onChange: (Double) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = JmbPortalPalette.headingColor())
            Text("${value.toInt()}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = StatusPresent)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange((it / 5f).toInt() * 5.0) },
            valueRange = 0f..100f
        )
    }
}

@Composable
private fun SavedRewardListsHistorySection(
    records: List<SavedRewardListRecord>,
    onDelete: (SavedRewardListRecord) -> Unit,
    onPreviewPdf: (SavedRewardListRecord, printNow: Boolean) -> Unit,
) {
    val headingColor = JmbPortalPalette.headingColor()
    val mutedColor = JmbPortalPalette.mutedTextColor()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(JmbPortalPalette.canvasBackground()),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (records.isEmpty()) {
            item { EmptyStateCard("No Saved Reward Lists", "Generate a reward list and tap Save to keep historical snapshots.") }
        } else {
            items(records, key = { it.id }) { rec ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                    border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                    elevation = CardDefaults.cardElevation(1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(rec.title, fontWeight = FontWeight.Bold, color = headingColor)
                        Text(
                            "${rec.className.ifBlank { "All Classes" }} • ${rec.periodLabel} • ${rec.entries.size} students",
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedColor
                        )
                        Text(
                            "Weights: Exam ${rec.examWeight.toInt()}% • HW ${rec.homeworkWeight.toInt()}% • Beh ${rec.behaviourWeight.toInt()}% • Cln ${rec.cleanlinessWeight.toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            JmbNavyButton(
                                text = "PDF",
                                icon = Icons.Rounded.PictureAsPdf,
                                onClick = { onPreviewPdf(rec, false) }
                            )
                            JmbGoldButton(
                                text = "Print",
                                icon = Icons.Rounded.Print,
                                onClick = { onPreviewPdf(rec, true) }
                            )
                            IconButton(onClick = { onDelete(rec) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

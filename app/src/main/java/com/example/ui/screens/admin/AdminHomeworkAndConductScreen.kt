package com.example.ui.screens.admin

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.PublishedWithChanges
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.HomeworkAssignment
import com.example.data.model.HomeworkStatus
import com.example.data.model.InstituteClass
import com.example.data.model.RatingStatus
import com.example.data.model.ReportDataHelpers
import com.example.data.model.RewardScoringConfig
import com.example.data.model.Student
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.Subject
import com.example.ui.components.CleanlinessBrushIcon
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SubtleSyncProgressBar
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import com.example.ui.components.JmbDateGroupHeader
import com.example.ui.components.JmbDateSectionCard
import com.example.util.UrduDateSheetFontProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val HW_OPTION_HOMEWORK = 0
private const val HW_OPTION_BEHAVIOR = 1
private const val HW_OPTION_CLEANLINESS = 2

private val HOMEWORK_STATUS_DISPLAY_ORDER = listOf(
    HomeworkStatus.COMPLETE,
    HomeworkStatus.NOT_DONE,
    HomeworkStatus.PARTIAL,
)

@Composable
fun AdminHomeworkAndConductScreen(
    classes: List<InstituteClass>,
    students: List<Student>,
    subjects: List<Subject>,
    homeworkRecords: List<DailyHomeworkRecord>,
    behaviourRecords: List<StudentBehaviourRecord>,
    cleanlinessRecords: List<StudentCleanlinessRecord>,
    isBusy: Boolean,
    onSaveHomeworkBatch: (List<DailyHomeworkRecord>) -> Unit,
    onSaveBehaviourBatch: (List<StudentBehaviourRecord>) -> Unit,
    onSaveCleanlinessBatch: (List<StudentCleanlinessRecord>) -> Unit,
    onRefresh: (() -> Unit)? = null,
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") homeworkAssignments: List<HomeworkAssignment> = emptyList(),
    scoringConfig: RewardScoringConfig = RewardScoringConfig(),
    initialTab: Int = 0,
    embeddedMode: Boolean = false,
    @Suppress("UNUSED_PARAMETER") onSaveHomeworkAssignment: (HomeworkAssignment) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onDeleteHomeworkAssignment: (HomeworkAssignment) -> Unit = {},
    instituteName: String = "Jamiah Muhammadia Badaria (JMB)",
    onOpenClasses: (() -> Unit)? = null,
    onOpenStudents: (() -> Unit)? = null,
    onOpenReports: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val urduFontFamily = remember(context) { UrduDateSheetFontProvider.getUrduComposeFontFamily(context) }

    // Only 3 options: 1. Homework (0), 2. Cleanliness (2), 3. Behavior (1)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var selectedDateIso by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }
    var selectedClassId by remember { mutableStateOf("") }
    var showHistoryMode by remember { mutableStateOf(false) }
    var studentSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(classes) {
        if (selectedClassId.isBlank() && classes.isNotEmpty()) {
            selectedClassId = classes.first().id
        }
    }

    val classObj = remember(classes, selectedClassId) {
        classes.firstOrNull { it.id == selectedClassId }
    }
    val classNameDisplay = classObj?.urduName?.ifBlank { classObj.name } ?: classObj?.name.orEmpty()

    val classStudents = remember(students, selectedClassId, studentSearchQuery) {
        val q = studentSearchQuery.trim().lowercase(Locale.ROOT)
        students
            .filter { selectedClassId.isBlank() || it.classId == selectedClassId }
            .filter {
                q.isBlank() ||
                    it.name.lowercase(Locale.ROOT).contains(q) ||
                    it.rollNumber.lowercase(Locale.ROOT).contains(q)
            }
            .sortedWith { a, b -> ReportDataHelpers.compareRollNumbers(a.rollNumber, b.rollNumber) }
    }

    val classSubjects = remember(subjects, selectedClassId) {
        subjects.filter { it.classId == selectedClassId || selectedClassId.isBlank() }
            .map { it.name.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    var selectedSubject by remember { mutableStateOf("") }
    LaunchedEffect(classSubjects) {
        if (selectedSubject.isBlank() || (classSubjects.isNotEmpty() && selectedSubject !in classSubjects)) {
            selectedSubject = classSubjects.firstOrNull().orEmpty().ifBlank { "قرآن و اسلامیات" }
        }
    }

    val homeworkDraft = remember { mutableStateMapOf<String, HomeworkStatus>() }
    val behaviourDraft = remember { mutableStateMapOf<String, RatingStatus>() }
    val cleanlinessDraft = remember { mutableStateMapOf<String, RatingStatus>() }

    val existingHwByStudent = remember(homeworkRecords, selectedDateIso, selectedSubject) {
        homeworkRecords
            .filter {
                it.dateIso == selectedDateIso && it.subjectName.equals(selectedSubject, ignoreCase = true)
            }
            .associateBy { it.studentId }
    }
    val existingBehByStudent = remember(behaviourRecords, selectedDateIso) {
        behaviourRecords.filter { it.dateIso == selectedDateIso }.associateBy { it.studentId }
    }
    val existingClnByStudent = remember(cleanlinessRecords, selectedDateIso) {
        cleanlinessRecords.filter { it.dateIso == selectedDateIso }.associateBy { it.studentId }
    }

    LaunchedEffect(classStudents, existingHwByStudent, selectedDateIso, selectedSubject) {
        homeworkDraft.clear()
        classStudents.forEach { st ->
            homeworkDraft[st.id] = existingHwByStudent[st.id]?.effectiveStatus ?: HomeworkStatus.NOT_DONE
        }
    }
    LaunchedEffect(classStudents, existingBehByStudent, selectedDateIso) {
        behaviourDraft.clear()
        classStudents.forEach { st ->
            behaviourDraft[st.id] = existingBehByStudent[st.id]?.rating ?: RatingStatus.GOOD
        }
    }
    LaunchedEffect(classStudents, existingClnByStudent, selectedDateIso) {
        cleanlinessDraft.clear()
        classStudents.forEach { st ->
            cleanlinessDraft[st.id] = existingClnByStudent[st.id]?.rating ?: RatingStatus.GOOD
        }
    }

    fun pickDate(initial: String, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        runCatching {
            val parts = initial.split("-")
            cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onPicked(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    fun saveBatchForCurrentTab() {
        when (selectedTab) {
            HW_OPTION_HOMEWORK -> {
                val recs = classStudents.map { st ->
                    val prev = existingHwByStudent[st.id]
                    val stStatus = homeworkDraft[st.id] ?: HomeworkStatus.NOT_DONE
                    DailyHomeworkRecord(
                        id = prev?.id ?: ReportDataHelpers.deterministicRecordId("hw", st.id, selectedDateIso, selectedSubject),
                        studentId = st.id,
                        studentName = st.name,
                        rollNumber = st.rollNumber,
                        classId = st.classId,
                        className = classNameDisplay.ifBlank { st.className },
                        subjectName = selectedSubject,
                        dateIso = selectedDateIso,
                        status = stStatus,
                        isCompleted = stStatus == HomeworkStatus.COMPLETE,
                        teacherNotes = prev?.teacherNotes.orEmpty(),
                        createdAt = prev?.createdAt,
                    )
                }
                onSaveHomeworkBatch(recs)
            }
            HW_OPTION_BEHAVIOR -> {
                val recs = classStudents.map { st ->
                    val prev = existingBehByStudent[st.id]
                    StudentBehaviourRecord(
                        id = prev?.id ?: ReportDataHelpers.deterministicRecordId("beh", st.id, selectedDateIso),
                        studentId = st.id,
                        studentName = st.name,
                        rollNumber = st.rollNumber,
                        classId = st.classId,
                        className = classNameDisplay.ifBlank { st.className },
                        dateIso = selectedDateIso,
                        rating = behaviourDraft[st.id] ?: RatingStatus.GOOD,
                        note = prev?.note.orEmpty(),
                        teacherName = prev?.teacherName.orEmpty(),
                        createdAt = prev?.createdAt,
                    )
                }
                onSaveBehaviourBatch(recs)
            }
            else -> {
                val recs = classStudents.map { st ->
                    val prev = existingClnByStudent[st.id]
                    StudentCleanlinessRecord(
                        id = prev?.id ?: ReportDataHelpers.deterministicRecordId("cln", st.id, selectedDateIso),
                        studentId = st.id,
                        studentName = st.name,
                        rollNumber = st.rollNumber,
                        classId = st.classId,
                        className = classNameDisplay.ifBlank { st.className },
                        dateIso = selectedDateIso,
                        rating = cleanlinessDraft[st.id] ?: RatingStatus.GOOD,
                        note = prev?.note.orEmpty(),
                        teacherName = prev?.teacherName.orEmpty(),
                        createdAt = prev?.createdAt,
                    )
                }
                onSaveCleanlinessBatch(recs)
            }
        }
    }

    fun markAllForCurrentTab() {
        when (selectedTab) {
            HW_OPTION_HOMEWORK -> classStudents.forEach { homeworkDraft[it.id] = HomeworkStatus.COMPLETE }
            HW_OPTION_BEHAVIOR -> classStudents.forEach { behaviourDraft[it.id] = RatingStatus.GOOD }
            else -> classStudents.forEach { cleanlinessDraft[it.id] = RatingStatus.GOOD }
        }
    }

    val doneCount = remember(classStudents, homeworkDraft.toMap()) {
        classStudents.count { (homeworkDraft[it.id] ?: HomeworkStatus.NOT_DONE) == HomeworkStatus.COMPLETE }
    }
    val notDoneCount = remember(classStudents, homeworkDraft.toMap()) {
        classStudents.count { (homeworkDraft[it.id] ?: HomeworkStatus.NOT_DONE) == HomeworkStatus.NOT_DONE }
    }
    val partialCount = remember(classStudents, homeworkDraft.toMap()) {
        classStudents.count { (homeworkDraft[it.id] ?: HomeworkStatus.NOT_DONE) == HomeworkStatus.PARTIAL }
    }

    if (embeddedMode) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(JmbPortalPalette.canvasBackground())
                .testTag("homework_conduct_screen")
        ) {
            HomeworkModeStrip(
                selectedTab = selectedTab,
                showHistoryMode = showHistoryMode,
                selectedDateIso = selectedDateIso,
                urduFontFamily = urduFontFamily,
                onSelectTab = { tab ->
                    selectedTab = tab
                    showHistoryMode = false
                },
                onToggleHistory = { showHistoryMode = !showHistoryMode },
                onPickDate = { pickDate(selectedDateIso) { selectedDateIso = it } }
            )
            SubtleSyncProgressBar(visible = isBusy)
            HomeworkWorkspaceContent(
                isWide = false,
                selectedTab = selectedTab,
                showHistoryMode = showHistoryMode,
                selectedClassId = selectedClassId,
                classNameDisplay = classNameDisplay,
                classes = classes,
                classSubjects = classSubjects,
                selectedSubject = selectedSubject,
                studentSearchQuery = studentSearchQuery,
                classStudents = classStudents,
                homeworkRecords = homeworkRecords,
                behaviourRecords = behaviourRecords,
                cleanlinessRecords = cleanlinessRecords,
                homeworkDraft = homeworkDraft,
                behaviourDraft = behaviourDraft,
                cleanlinessDraft = cleanlinessDraft,
                scoringConfig = scoringConfig,
                urduFontFamily = urduFontFamily,
                doneCount = doneCount,
                notDoneCount = notDoneCount,
                partialCount = partialCount,
                isBusy = isBusy,
                onSelectClass = { clsId -> selectedClassId = clsId },
                onSelectSubject = { sub -> selectedSubject = sub },
                onSearchChange = { studentSearchQuery = it },
                onMarkAll = ::markAllForCurrentTab,
                onSaveBatch = ::saveBatchForCurrentTab,
                onOpenClasses = onOpenClasses,
                onOpenReports = onOpenReports,
                onOpenStudents = onOpenStudents,
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it },
                includeDashboardCards = false
            )
        }
    } else {
        // Strictly only the 3 portal options in nav alongside core institute links (NO Assign Homework)
        val navItems = remember(selectedTab, showHistoryMode, onOpenClasses, onOpenStudents, onOpenReports, onOpenSettings) {
            buildList {
                add(
                    JmbNavEntry(
                        id = "opt_homework",
                        label = "1. Homework",
                        icon = Icons.Rounded.MenuBook,
                        testTag = "hw_nav_homework"
                    ) {
                        selectedTab = HW_OPTION_HOMEWORK
                        showHistoryMode = false
                    }
                )
                add(
                    JmbNavEntry(
                        id = "opt_cleanliness",
                        label = "2. Cleanliness",
                        icon = Icons.Rounded.CheckCircle,
                        testTag = "hw_nav_cleanliness",
                        onClick = {
                            selectedTab = HW_OPTION_CLEANLINESS
                            showHistoryMode = false
                        }
                    )
                )
                add(
                    JmbNavEntry(
                        id = "opt_behavior",
                        label = "3. Behavior",
                        icon = Icons.Rounded.Mood,
                        testTag = "hw_nav_behavior"
                    ) {
                        selectedTab = HW_OPTION_BEHAVIOR
                        showHistoryMode = false
                    }
                )
                if (onOpenClasses != null) {
                    add(JmbNavEntry("classes", "Manage Classes", Icons.Rounded.Class, "hw_nav_classes", onClick = onOpenClasses))
                }
                if (onOpenStudents != null) {
                    add(JmbNavEntry("students", "Manage Students", Icons.Rounded.Groups, "hw_nav_students", onClick = onOpenStudents))
                }
                if (onOpenReports != null) {
                    add(JmbNavEntry("reports", "Reports", Icons.Rounded.Assessment, "hw_nav_reports", onClick = onOpenReports))
                }
                if (onOpenSettings != null) {
                    add(JmbNavEntry("settings", "Settings", Icons.Rounded.Settings, "hw_nav_settings", onClick = onOpenSettings))
                }
            }
        }

        val activeNavId = when {
            selectedTab == HW_OPTION_CLEANLINESS -> "opt_cleanliness"
            selectedTab == HW_OPTION_BEHAVIOR -> "opt_behavior"
            else -> "opt_homework"
        }

        JmbPortalShell(
            portalTitle = "Homework Portal",
            instituteName = instituteName,
            navItems = navItems,
            selectedNavId = activeNavId,
            isBusy = isBusy,
            onBack = onBack,
            onRefresh = onRefresh,
            screenTestTag = "homework_conduct_screen",
            headerExtras = {
                HomeworkModeStrip(
                    selectedTab = selectedTab,
                    showHistoryMode = showHistoryMode,
                    selectedDateIso = selectedDateIso,
                    urduFontFamily = urduFontFamily,
                    onSelectTab = { tab ->
                        selectedTab = tab
                        showHistoryMode = false
                    },
                    onToggleHistory = { showHistoryMode = !showHistoryMode },
                    onPickDate = { pickDate(selectedDateIso) { selectedDateIso = it } }
                )
            }
        ) { isWide ->
            HomeworkWorkspaceContent(
                isWide = isWide,
                selectedTab = selectedTab,
                showHistoryMode = showHistoryMode,
                selectedClassId = selectedClassId,
                classNameDisplay = classNameDisplay,
                classes = classes,
                classSubjects = classSubjects,
                selectedSubject = selectedSubject,
                studentSearchQuery = studentSearchQuery,
                classStudents = classStudents,
                homeworkRecords = homeworkRecords,
                behaviourRecords = behaviourRecords,
                cleanlinessRecords = cleanlinessRecords,
                homeworkDraft = homeworkDraft,
                behaviourDraft = behaviourDraft,
                cleanlinessDraft = cleanlinessDraft,
                scoringConfig = scoringConfig,
                urduFontFamily = urduFontFamily,
                doneCount = doneCount,
                notDoneCount = notDoneCount,
                partialCount = partialCount,
                isBusy = isBusy,
                onSelectClass = { clsId -> selectedClassId = clsId },
                onSelectSubject = { sub -> selectedSubject = sub },
                onSearchChange = { studentSearchQuery = it },
                onMarkAll = ::markAllForCurrentTab,
                onSaveBatch = ::saveBatchForCurrentTab,
                onOpenClasses = onOpenClasses,
                onOpenReports = onOpenReports,
                onOpenStudents = onOpenStudents,
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it },
                includeDashboardCards = true
            )
        }
    }
}

@Composable
private fun HomeworkModeStrip(
    selectedTab: Int,
    showHistoryMode: Boolean,
    selectedDateIso: String,
    urduFontFamily: FontFamily,
    onSelectTab: (Int) -> Unit,
    onToggleHistory: () -> Unit,
    onPickDate: () -> Unit,
) {
    Surface(
        color = JmbPortalPalette.cardSurface(),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Option 1: Homework
            FilterChip(
                selected = !showHistoryMode && selectedTab == HW_OPTION_HOMEWORK,
                onClick = { onSelectTab(HW_OPTION_HOMEWORK) },
                label = {
                    Text(
                        "Homework • ہوم ورک",
                        fontFamily = urduFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (!showHistoryMode && selectedTab == HW_OPTION_HOMEWORK) FontWeight.Bold else FontWeight.Medium
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = "Homework", modifier = Modifier.size(18.dp)) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("tab_homework")
            )
            // Option 2: Cleanliness with bespoke modern Cleaning Brush icon
            FilterChip(
                selected = !showHistoryMode && selectedTab == HW_OPTION_CLEANLINESS,
                onClick = { onSelectTab(HW_OPTION_CLEANLINESS) },
                label = {
                    Text(
                        "Cleanliness • صفائی",
                        fontFamily = urduFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (!showHistoryMode && selectedTab == HW_OPTION_CLEANLINESS) FontWeight.Bold else FontWeight.Medium
                    )
                },
                leadingIcon = {
                    CleanlinessBrushIcon(
                        modifier = Modifier.size(20.dp),
                        contentDescription = "Cleanliness brush icon",
                        handleColor = JmbPortalPalette.TopBarNavy,
                        bristleColor = if (!showHistoryMode && selectedTab == HW_OPTION_CLEANLINESS) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("tab_cleanliness")
            )
            // Option 3: Behavior
            FilterChip(
                selected = !showHistoryMode && selectedTab == HW_OPTION_BEHAVIOR,
                onClick = { onSelectTab(HW_OPTION_BEHAVIOR) },
                label = {
                    Text(
                        "Behavior • اخلاق",
                        fontFamily = urduFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (!showHistoryMode && selectedTab == HW_OPTION_BEHAVIOR) FontWeight.Bold else FontWeight.Medium
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Mood, contentDescription = "Behavior", modifier = Modifier.size(18.dp)) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("tab_behaviour")
            )
            FilterChip(
                selected = showHistoryMode,
                onClick = onToggleHistory,
                label = { Text("History", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = "History", modifier = Modifier.size(16.dp)) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("conduct_history_toggle")
            )
            OutlinedButton(
                onClick = onPickDate,
                modifier = Modifier.heightIn(min = 48.dp).testTag("conduct_pick_date_btn")
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick date", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(selectedDateIso, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun HomeworkWorkspaceContent(
    isWide: Boolean,
    selectedTab: Int,
    showHistoryMode: Boolean,
    selectedClassId: String,
    classNameDisplay: String,
    classes: List<InstituteClass>,
    classSubjects: List<String>,
    selectedSubject: String,
    studentSearchQuery: String,
    classStudents: List<Student>,
    homeworkRecords: List<DailyHomeworkRecord>,
    behaviourRecords: List<StudentBehaviourRecord>,
    cleanlinessRecords: List<StudentCleanlinessRecord>,
    homeworkDraft: MutableMap<String, HomeworkStatus>,
    behaviourDraft: MutableMap<String, RatingStatus>,
    cleanlinessDraft: MutableMap<String, RatingStatus>,
    scoringConfig: RewardScoringConfig,
    urduFontFamily: FontFamily,
    doneCount: Int,
    notDoneCount: Int,
    partialCount: Int,
    isBusy: Boolean,
    onSelectClass: (String) -> Unit,
    onSelectSubject: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onMarkAll: () -> Unit,
    onSaveBatch: () -> Unit,
    onOpenClasses: (() -> Unit)?,
    onOpenReports: (() -> Unit)?,
    onOpenStudents: (() -> Unit)?,
    selectedDateIso: String,
    onDateSelected: (String) -> Unit,
    includeDashboardCards: Boolean,
) {
    if (showHistoryMode) {
        ConductHistoryList(
            selectedTab = selectedTab,
            selectedClassId = selectedClassId,
            selectedSubject = selectedSubject,
            studentSearchQuery = studentSearchQuery,
            homeworkRecords = homeworkRecords,
            behaviourRecords = behaviourRecords,
            cleanlinessRecords = cleanlinessRecords,
            scoringConfig = scoringConfig,
            urduFontFamily = urduFontFamily
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("homework_main_lazy_column"),
        contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "homework_date_section_card") {
            JmbDateSectionCard(
                selectedDateIso = selectedDateIso,
                onDateSelected = onDateSelected,
                titleEn = when (selectedTab) {
                    HW_OPTION_HOMEWORK -> "Homework Date"
                    HW_OPTION_CLEANLINESS -> "Cleanliness Date"
                    else -> "Behavior Date"
                },
                titleUrdu = when (selectedTab) {
                    HW_OPTION_HOMEWORK -> "ہوم ورک کی تاریخ"
                    HW_OPTION_CLEANLINESS -> "صفائی کی تاریخ"
                    else -> "اخلاق کی تاریخ"
                },
                subtitle = "Entries save under this exact date",
                testTagPrefix = "homework_date_section"
            )
        }
        if (includeDashboardCards) {
            item {
                val goodCount = remember(classStudents, selectedTab, behaviourDraft.toMap(), cleanlinessDraft.toMap()) {
                    classStudents.count { st ->
                        val r = if (selectedTab == HW_OPTION_BEHAVIOR) behaviourDraft[st.id] else cleanlinessDraft[st.id]
                        (r ?: RatingStatus.GOOD) == RatingStatus.GOOD
                    }
                }
                val normalCount = remember(classStudents, selectedTab, behaviourDraft.toMap(), cleanlinessDraft.toMap()) {
                    classStudents.count { st ->
                        val r = if (selectedTab == HW_OPTION_BEHAVIOR) behaviourDraft[st.id] else cleanlinessDraft[st.id]
                        r == RatingStatus.NORMAL
                    }
                }
                val attentionCount = remember(classStudents, selectedTab, behaviourDraft.toMap(), cleanlinessDraft.toMap()) {
                    classStudents.count { st ->
                        val r = if (selectedTab == HW_OPTION_BEHAVIOR) behaviourDraft[st.id] else cleanlinessDraft[st.id]
                        r == RatingStatus.BAD
                    }
                }

                if (selectedTab == HW_OPTION_HOMEWORK) {
                    if (isWide) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            JmbReferenceKpiCard(
                                value = "${classStudents.size}",
                                label = "Students",
                                icon = Icons.Rounded.Groups,
                                iconTint = JmbPortalPalette.ChartBlue,
                                modifier = Modifier.weight(1f)
                            )
                            JmbReferenceKpiCard(
                                value = "$doneCount",
                                label = "Done (کر لیا ہے)",
                                icon = Icons.Rounded.CheckCircle,
                                iconTint = StatusPresent,
                                modifier = Modifier.weight(1f)
                            )
                            JmbReferenceKpiCard(
                                value = "$partialCount",
                                label = "Partially Done",
                                icon = Icons.Rounded.PublishedWithChanges,
                                iconTint = Color(0xFFD97706),
                                modifier = Modifier.weight(1f)
                            )
                            JmbReferenceKpiCard(
                                value = "$notDoneCount",
                                label = "Not Done",
                                icon = Icons.Rounded.Schedule,
                                iconTint = StatusAbsent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                JmbReferenceKpiCard(
                                    value = "$doneCount",
                                    label = "Done",
                                    icon = Icons.Rounded.CheckCircle,
                                    iconTint = StatusPresent,
                                    modifier = Modifier.weight(1f)
                                )
                                JmbReferenceKpiCard(
                                    value = "$notDoneCount",
                                    label = "Not Done",
                                    icon = Icons.Rounded.Schedule,
                                    iconTint = StatusAbsent,
                                    modifier = Modifier.weight(1f)
                                )
                                JmbReferenceKpiCard(
                                    value = "$partialCount",
                                    label = "Partially Done",
                                    icon = Icons.Rounded.PublishedWithChanges,
                                    iconTint = Color(0xFFD97706),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JmbReferenceKpiCard(
                            value = "$goodCount",
                            label = "Good (بہترین)",
                            icon = Icons.Rounded.CheckCircle,
                            iconTint = StatusPresent,
                            modifier = Modifier.weight(1f)
                        )
                        JmbReferenceKpiCard(
                            value = "$normalCount",
                            label = "Normal (مناسب)",
                            icon = Icons.Rounded.PublishedWithChanges,
                            iconTint = Color(0xFFD97706),
                            modifier = Modifier.weight(1f)
                        )
                        JmbReferenceKpiCard(
                            value = "$attentionCount",
                            label = "Needs Attention",
                            icon = Icons.Rounded.Schedule,
                            iconTint = StatusAbsent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Filter & Batch Control Card (Clean 3-option mode without Assign Homework)
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selectedTab == HW_OPTION_CLEANLINESS) {
                                    CleanlinessBrushIcon(
                                        modifier = Modifier.size(20.dp),
                                        contentDescription = "Cleanliness brush",
                                        handleColor = JmbPortalPalette.TopBarNavy,
                                        bristleColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "طلباء (${classStudents.size}) • ${classNameDisplay.ifBlank { "All Classes" }}",
                                    fontFamily = urduFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = JmbPortalPalette.headingColor()
                                )
                            }
                            Text(
                                text = if (selectedTab == HW_OPTION_HOMEWORK) {
                                    "Done (کر لیا ہے): 100%  •  Partially Done (تھوڑا کیا ہے): ${scoringConfig.partialHomeworkScorePercent.toInt()}%  •  Not Done (نہیں کیا ہے): 0%"
                                } else {
                                    "Good: ${scoringConfig.goodRatingPercent.toInt()}%  •  Normal: ${scoringConfig.normalRatingPercent.toInt()}%  •  Attention: ${scoringConfig.badRatingPercent.toInt()}%"
                                },
                                fontFamily = urduFontFamily,
                                fontSize = 11.5.sp,
                                color = JmbPortalPalette.mutedTextColor()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onMarkAll,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("conduct_mark_all_btn")
                        ) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (selectedTab == HW_OPTION_HOMEWORK) "All Done" else "All Good", fontSize = 12.sp)
                        }
                        JmbNavyButton(
                            text = "Save",
                            icon = Icons.Rounded.Save,
                            enabled = !isBusy,
                            onClick = onSaveBatch,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("conduct_save_all_btn")
                        )
                    }

                    if (classes.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            classes.forEach { cls ->
                                FilterChip(
                                    selected = selectedClassId == cls.id,
                                    onClick = { onSelectClass(cls.id) },
                                    label = {
                                        Text(
                                            cls.urduName.ifBlank { cls.name },
                                            fontFamily = urduFontFamily
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    if (selectedTab == HW_OPTION_HOMEWORK && classSubjects.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            classSubjects.forEach { sub ->
                                FilterChip(
                                    selected = selectedSubject == sub,
                                    onClick = { onSelectSubject(sub) },
                                    label = { Text(sub, fontFamily = urduFontFamily) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = studentSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search student name or roll #...", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("conduct_student_search")
                    )
                }
            }
        }

        if (selectedTab == HW_OPTION_BEHAVIOR && scoringConfig.behaviourCriteria.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.subCardSurface()),
                    border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Criteria: ${scoringConfig.behaviourCriteria.joinToString(" • ")}",
                        fontFamily = urduFontFamily,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = JmbPortalPalette.headingColor()
                    )
                }
            }
        }

        // Student Evaluation Roster
        if (classStudents.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Students Found",
                    subtitle = "Select another class, clear search, or admit students first."
                )
            }
        } else {
            items(classStudents, key = { it.id }) { st ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                    border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    st.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = JmbPortalPalette.headingColor()
                                )
                                Text(
                                    "رول نمبر: ${st.rollNumber}  •  ${st.fatherName.ifBlank { "—" }}",
                                    fontFamily = urduFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JmbPortalPalette.mutedTextColor()
                                )
                            }
                            if (selectedTab == HW_OPTION_HOMEWORK) {
                                val currentHw = homeworkDraft[st.id] ?: HomeworkStatus.NOT_DONE
                                val badgeColor = when (currentHw) {
                                    HomeworkStatus.COMPLETE -> StatusPresent
                                    HomeworkStatus.PARTIAL -> StatusWarning
                                    HomeworkStatus.NOT_DONE -> StatusAbsent
                                }
                                Surface(
                                    color = badgeColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${scoringConfig.homeworkScoreFor(currentHw).toInt()}%",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor
                                    )
                                }
                            }
                        }

                        if (selectedTab == HW_OPTION_HOMEWORK) {
                            val currentHw = homeworkDraft[st.id] ?: HomeworkStatus.NOT_DONE
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HOMEWORK_STATUS_DISPLAY_ORDER.forEach { hwStatus ->
                                    val isSelected = currentHw == hwStatus
                                    val statusColor = when (hwStatus) {
                                        HomeworkStatus.COMPLETE -> StatusPresent
                                        HomeworkStatus.PARTIAL -> StatusWarning
                                        HomeworkStatus.NOT_DONE -> StatusAbsent
                                    }
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { homeworkDraft[st.id] = hwStatus },
                                        label = {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    hwStatus.labelEn,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (isSelected) statusColor else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    hwStatus.labelUrdu,
                                                    fontFamily = urduFontFamily,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = if (isSelected) statusColor else JmbPortalPalette.mutedTextColor()
                                                )
                                            }
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = statusColor.copy(alpha = 0.15f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                            .testTag("hw_status_${hwStatus.name.lowercase()}_${st.id}")
                                    )
                                }
                            }
                        } else {
                            val currentRating = if (selectedTab == HW_OPTION_BEHAVIOR) {
                                behaviourDraft[st.id] ?: RatingStatus.GOOD
                            } else {
                                cleanlinessDraft[st.id] ?: RatingStatus.GOOD
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RatingStatus.entries.forEach { status ->
                                    val isSelected = currentRating == status
                                    val badgeColor = when (status) {
                                        RatingStatus.GOOD -> StatusPresent
                                        RatingStatus.NORMAL -> StatusWarning
                                        RatingStatus.BAD -> StatusAbsent
                                    }
                                    val pct = scoringConfig.conductScoreFor(status).toInt()
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            if (selectedTab == HW_OPTION_BEHAVIOR) behaviourDraft[st.id] = status
                                            else cleanlinessDraft[st.id] = status
                                        },
                                        label = {
                                            Text(
                                                "${status.urduLabel} ($pct%)",
                                                fontFamily = urduFontFamily,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (isSelected) badgeColor else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (includeDashboardCards && (onOpenClasses != null || onOpenReports != null || onOpenStudents != null)) {
            item {
                HomeworkQuickActionsCard(
                    onViewAllClasses = onOpenClasses,
                    onViewReports = onOpenReports,
                    onManageStudents = onOpenStudents,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HomeworkQuickActionsCard(
    onViewAllClasses: (() -> Unit)?,
    onViewReports: (() -> Unit)?,
    onManageStudents: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.testTag("homework_quick_actions_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Quick Navigation",
                color = JmbPortalPalette.headingColor(),
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp
            )
            if (onViewAllClasses != null) {
                JmbNavyButton(
                    text = "View All Classes",
                    icon = Icons.Rounded.Class,
                    onClick = onViewAllClasses,
                    modifier = Modifier.fillMaxWidth().testTag("hw_quick_classes_btn")
                )
            }
            if (onViewReports != null) {
                JmbNavyButton(
                    text = "View Reports",
                    icon = Icons.Rounded.Assessment,
                    onClick = onViewReports,
                    modifier = Modifier.fillMaxWidth().testTag("hw_quick_reports_btn")
                )
            }
            if (onManageStudents != null) {
                JmbNavyButton(
                    text = "Manage Students",
                    icon = Icons.Rounded.Groups,
                    onClick = onManageStudents,
                    modifier = Modifier.fillMaxWidth().testTag("hw_quick_students_btn")
                )
            }
        }
    }
}

@Composable
private fun ConductHistoryList(
    selectedTab: Int,
    selectedClassId: String,
    @Suppress("UNUSED_PARAMETER") selectedSubject: String,
    studentSearchQuery: String,
    homeworkRecords: List<DailyHomeworkRecord>,
    behaviourRecords: List<StudentBehaviourRecord>,
    cleanlinessRecords: List<StudentCleanlinessRecord>,
    scoringConfig: RewardScoringConfig,
    urduFontFamily: FontFamily,
) {
    val q = studentSearchQuery.trim().lowercase(Locale.ROOT)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (selectedTab) {
            HW_OPTION_HOMEWORK -> {
                val filtered = homeworkRecords.filter {
                    (selectedClassId.isBlank() || it.classId == selectedClassId) &&
                        (q.isBlank() || it.studentName.lowercase(Locale.ROOT).contains(q) || it.rollNumber.lowercase(Locale.ROOT).contains(q) || it.subjectName.lowercase(Locale.ROOT).contains(q))
                }
                if (filtered.isEmpty()) {
                    item { EmptyStateCard("No Homework History", "Recorded 3-status homework entries will appear here.") }
                } else {
                    val grouped = filtered.take(160).groupBy { it.dateIso.ifBlank { "Unknown Date" } }
                        .toSortedMap(compareByDescending { it })
                    grouped.forEach { (dateKey, dayRecords) ->
                        item(key = "hw_date_hdr_$dateKey") {
                            JmbDateGroupHeader(dateIso = dateKey, count = dayRecords.size)
                        }
                        items(dayRecords, key = { it.id }) { rec ->
                            val status = rec.effectiveStatus
                            val color = when (status) {
                                HomeworkStatus.COMPLETE -> StatusPresent
                                HomeworkStatus.PARTIAL -> StatusWarning
                                HomeworkStatus.NOT_DONE -> StatusAbsent
                            }
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rec.studentName} (${rec.rollNumber})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                        Text("${rec.subjectName} • ${rec.dateIso}", fontFamily = urduFontFamily, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                                    }
                                    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            "${status.labelEn} • ${status.labelUrdu} (${scoringConfig.homeworkScoreFor(status).toInt()}%)",
                                            fontFamily = urduFontFamily,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = color
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HW_OPTION_BEHAVIOR -> {
                val filtered = behaviourRecords.filter {
                    (selectedClassId.isBlank() || it.classId == selectedClassId) &&
                        (q.isBlank() || it.studentName.lowercase(Locale.ROOT).contains(q) || it.rollNumber.lowercase(Locale.ROOT).contains(q))
                }
                if (filtered.isEmpty()) {
                    item { EmptyStateCard("No Behavior History", "Recorded behavior evaluations will appear here.") }
                } else {
                    val grouped = filtered.take(160).groupBy { it.dateIso.ifBlank { "Unknown Date" } }
                        .toSortedMap(compareByDescending { it })
                    grouped.forEach { (dateKey, dayRecords) ->
                        item(key = "beh_date_hdr_$dateKey") {
                            JmbDateGroupHeader(dateIso = dateKey, count = dayRecords.size)
                        }
                        items(dayRecords, key = { it.id }) { rec ->
                            val color = when (rec.rating) {
                                RatingStatus.GOOD -> StatusPresent
                                RatingStatus.NORMAL -> StatusWarning
                                RatingStatus.BAD -> StatusAbsent
                            }
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rec.studentName} (${rec.rollNumber})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                        Text(rec.dateIso, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                                    }
                                    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            "${rec.rating.urduLabel} (${scoringConfig.conductScoreFor(rec.rating).toInt()}%)",
                                            fontFamily = urduFontFamily,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = color
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val filtered = cleanlinessRecords.filter {
                    (selectedClassId.isBlank() || it.classId == selectedClassId) &&
                        (q.isBlank() || it.studentName.lowercase(Locale.ROOT).contains(q) || it.rollNumber.lowercase(Locale.ROOT).contains(q))
                }
                if (filtered.isEmpty()) {
                    item { EmptyStateCard("No Cleanliness History", "Recorded cleanliness evaluations will appear here.") }
                } else {
                    val grouped = filtered.take(160).groupBy { it.dateIso.ifBlank { "Unknown Date" } }
                        .toSortedMap(compareByDescending { it })
                    grouped.forEach { (dateKey, dayRecords) ->
                        item(key = "cln_date_hdr_$dateKey") {
                            JmbDateGroupHeader(dateIso = dateKey, count = dayRecords.size)
                        }
                        items(dayRecords, key = { it.id }) { rec ->
                            val color = when (rec.rating) {
                                RatingStatus.GOOD -> StatusPresent
                                RatingStatus.NORMAL -> StatusWarning
                                RatingStatus.BAD -> StatusAbsent
                            }
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rec.studentName} (${rec.rollNumber})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                        Text(rec.dateIso, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                                    }
                                    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            "${rec.rating.urduLabel} (${scoringConfig.conductScoreFor(rec.rating).toInt()}%)",
                                            fontFamily = urduFontFamily,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = color
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

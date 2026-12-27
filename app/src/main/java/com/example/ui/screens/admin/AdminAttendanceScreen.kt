package com.example.ui.screens.admin

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AttendanceAnalyticsEngine
import com.example.data.model.AttendanceFilter
import com.example.data.model.AttendanceRecord
import com.example.data.model.InstituteClass
import com.example.data.model.InstituteSettings
import com.example.data.model.Student
import com.example.ui.components.AttendanceFilterPanel
import com.example.ui.components.AttendanceKpiSummaryGrid
import com.example.ui.components.AttendanceOverviewChartCard
import com.example.ui.components.BlueSearchBar
import com.example.ui.components.ClassAttendanceComparisonCard
import com.example.ui.components.DailyAttendanceTrendCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.MonthlyAttendanceBarChartCard
import com.example.ui.components.MonthlyAttendanceCalendarCard
import com.example.ui.components.OutlineBlueButton
import com.example.ui.components.PrimaryBlueButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.components.YearlyAttendanceTrendCard
import com.example.ui.components.studentAttendanceAnalyticsItems
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.DangerRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusUnmarked
import com.example.ui.theme.StatusUnmarkedBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminAttendanceScreen(
    viewModel: AdminViewModel,
    onOpenStudentDocuments: ((Student) -> Unit)? = null,
) {
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val settingsState by viewModel.portalSettingsState.collectAsStateWithLifecycle()

    AdminAttendanceContent(
        studentsState = studentsState,
        classesState = classesState,
        attendanceState = attendanceState,
        settingsState = settingsState,
        onSaveAttendanceBatch = { batch -> viewModel.saveAttendanceBatch(batch) },
        onOpenStudentDocuments = onOpenStudentDocuments,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AdminAttendanceContent(
    studentsState: UiState<List<Student>>,
    classesState: UiState<List<InstituteClass>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    settingsState: UiState<InstituteSettings>,
    onSaveAttendanceBatch: (List<AttendanceRecord>) -> Unit,
    onOpenStudentDocuments: ((Student) -> Unit)? = null,
) {
    val context = LocalContext.current

    val classes = (classesState as? UiState.Success)?.data.orEmpty()
    val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()
    val allAttendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val academicYearSetting = (settingsState as? UiState.Success)?.data?.academicYear
        ?: InstituteSettings().academicYear
    val isLoading = studentsState is UiState.Loading
    val loadError = (studentsState as? UiState.Error)?.message

    var subTab by remember { mutableIntStateOf(0) }
    var dateInput by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }
    var selectedClassFilter by remember { mutableStateOf("All Classes") }
    var searchQuery by remember { mutableStateOf("") }
    var classDropdownExpanded by remember { mutableStateOf(false) }

    // Analytics Filters for Tab 1 (Class/Institute Overview) & Tab 2 (Individual Student Graphs)
    var classAnalyticsFilter by remember { mutableStateOf(AttendanceFilter()) }
    var breakdownVisibleCount by remember { mutableIntStateOf(30) }

    var selectedStudentForAnalytics by remember { mutableStateOf<Student?>(null) }
    var studentAnalyticsFilter by remember { mutableStateOf(AttendanceFilter()) }
    var studentHistoryLimit by remember { mutableIntStateOf(40) }
    var lowAttendanceOnly by remember { mutableStateOf(false) }

    val draftStatuses = remember { mutableStateMapOf<String, String>() }

    BackHandler(enabled = subTab == 2 && selectedStudentForAnalytics != null) {
        selectedStudentForAnalytics = null
    }

    val dedupedAttendance = remember(allAttendance) {
        AttendanceAnalyticsEngine.deduplicateRecords(allAttendance)
    }

    val availableClassOptions = remember(classes, allStudents) {
        val set = linkedSetOf(AttendanceFilter.ALL_CLASSES)
        classes.forEach { cls ->
            val label = "${cls.name} ${cls.section}".trim()
            if (label.isNotBlank()) set.add(label)
        }
        allStudents.forEach { stu ->
            if (stu.className.isNotBlank()) set.add(stu.className.trim())
        }
        set.toList()
    }

    val filteredStudents = remember(allStudents, selectedClassFilter, searchQuery) {
        allStudents.filter { s ->
            val matchesClass = selectedClassFilter == AttendanceFilter.ALL_CLASSES ||
                s.className.equals(selectedClassFilter, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                s.name.lowercase().contains(q) ||
                s.rollNumber.lowercase().contains(q) ||
                s.username.lowercase().contains(q) ||
                s.id.lowercase().contains(q)
            matchesClass && matchesQuery
        }
    }

    val instituteAnalytics = remember(allStudents, dedupedAttendance, classAnalyticsFilter, academicYearSetting) {
        AttendanceAnalyticsEngine.computeInstituteAnalytics(
            students = allStudents,
            rawRecords = dedupedAttendance,
            filter = classAnalyticsFilter,
            defaultAcademicYear = academicYearSetting
        )
    }

    val studentOverallAnalytics = remember(allStudents, dedupedAttendance, academicYearSetting) {
        AttendanceAnalyticsEngine.computeInstituteAnalytics(
            students = allStudents,
            rawRecords = dedupedAttendance,
            filter = AttendanceFilter(),
            defaultAcademicYear = academicYearSetting
        )
    }
    val studentSummaryById = remember(studentOverallAnalytics) {
        studentOverallAnalytics.studentSummaries.associateBy { it.student.id }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
                .testTag("admin_attendance_lazy_column"),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // 1. Tab Row
            item(key = "att_tab_row") {
                TabRow(
                    selectedTabIndex = subTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[subTab]),
                            color = PrimaryBlue
                        )
                    }
                ) {
                    Tab(
                        selected = subTab == 0,
                        onClick = { subTab = 0; selectedStudentForAnalytics = null },
                        text = { Text("Mark & Edit Daily", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("att_tab_mark")
                    )
                    Tab(
                        selected = subTab == 1,
                        onClick = { subTab = 1; selectedStudentForAnalytics = null },
                        text = { Text("Class Analytics", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("att_tab_analytics")
                    )
                    Tab(
                        selected = subTab == 2,
                        onClick = { subTab = 2 },
                        text = { Text("Student Graphs", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("att_tab_student_graphs")
                    )
                }
            }

            if (isLoading) {
                item { LoadingCard("Loading students...") }
            } else if (loadError != null) {
                item { Box(Modifier.padding(16.dp)) { ErrorNoticeCard(loadError) } }
            } else if (subTab == 0) {
                // =========================================================================
                // TAB 0: Mark & Edit Daily Attendance (Unmarked NEVER defaults to Present!)
                // =========================================================================
                item(key = "att_mark_controls") {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.example.ui.components.JmbDateSectionCard(
                            selectedDateIso = dateInput,
                            onDateSelected = {
                                dateInput = it
                                draftStatuses.clear()
                            },
                            titleEn = "Attendance Date",
                            titleUrdu = "حاضری کی تاریخ",
                            subtitle = "Pick date or step day-by-day",
                            testTagPrefix = "attendance_date_section"
                        )
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val stacked = maxWidth < 400.dp
                            if (stacked) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = dateInput,
                                        onValueChange = {
                                            dateInput = it
                                            draftStatuses.clear()
                                        },
                                        label = { Text("Date (YYYY-MM-DD)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("att_date_input")
                                    )
                                    ClassFilterDropdown(
                                        selectedClass = selectedClassFilter,
                                        options = availableClassOptions,
                                        expanded = classDropdownExpanded,
                                        onExpandedChange = { classDropdownExpanded = it },
                                        onSelect = {
                                            selectedClassFilter = it
                                            classDropdownExpanded = false
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = dateInput,
                                        onValueChange = {
                                            dateInput = it
                                            draftStatuses.clear()
                                        },
                                        label = { Text("Date (YYYY-MM-DD)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).testTag("att_date_input")
                                    )
                                    ClassFilterDropdown(
                                        selectedClass = selectedClassFilter,
                                        options = availableClassOptions,
                                        expanded = classDropdownExpanded,
                                        onExpandedChange = { classDropdownExpanded = it },
                                        onSelect = {
                                            selectedClassFilter = it
                                            classDropdownExpanded = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        BlueSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Search student name or roll number..."
                        )
                    }
                }

                if (filteredStudents.isEmpty()) {
                    item {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                title = "No Matching Students",
                                subtitle = "Adjust class or search filter, or add students first."
                            )
                        }
                    }
                } else {
                    val existingForDateByStudent = dedupedAttendance
                        .filter { it.date == dateInput.trim() }
                        .associateBy { it.studentId }

                    val presentCount = filteredStudents.count { stu ->
                        (draftStatuses[stu.id] ?: existingForDateByStudent[stu.id]?.status) == "Present"
                    }
                    val absentCount = filteredStudents.count { stu ->
                        (draftStatuses[stu.id] ?: existingForDateByStudent[stu.id]?.status) == "Absent"
                    }
                    val leaveCount = filteredStudents.count { stu ->
                        (draftStatuses[stu.id] ?: existingForDateByStudent[stu.id]?.status) == "Leave"
                    }
                    val unmarkedCount = (filteredStudents.size - (presentCount + absentCount + leaveCount)).coerceAtLeast(0)

                    item(key = "att_mark_summary_actions") {
                        val digest = remember(dateInput, classes, allStudents, dedupedAttendance) {
                            com.example.data.model.SmartAutomationEngine.computeDailyDigest(
                                dateIso = dateInput.trim(),
                                classes = classes,
                                students = allStudents,
                                attendance = dedupedAttendance,
                                inquiries = emptyList(),
                            )
                        }
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, BlueSemantic.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .testTag("att_daily_summary_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Daily Attendance Summary • ${digest.dateIso}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${digest.markedClasses} marked • ${digest.unmarkedClasses} unmarked class(es)  |  P: ${digest.totalPresent}  A: ${digest.totalAbsent}  L: ${digest.totalLeave}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill("P: $presentCount", StatusPresentBg, StatusPresent)
                                StatusPill("A: $absentCount", StatusAbsentBg, StatusAbsent)
                                StatusPill("L: $leaveCount", StatusLeaveBg, StatusLeave)
                                StatusPill("Unmarked: $unmarkedCount", StatusUnmarkedBg, StatusUnmarked)
                            }

                            Spacer(Modifier.height(10.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlineBlueButton(
                                    text = "All Present",
                                    icon = Icons.Default.DoneAll,
                                    onClick = {
                                        filteredStudents.forEach { draftStatuses[it.id] = "Present" }
                                    },
                                    modifier = Modifier.testTag("mark_all_present_button")
                                )
                                if (draftStatuses.isNotEmpty()) {
                                    OutlineBlueButton(
                                        text = "Reset Draft",
                                        icon = Icons.Default.Clear,
                                        onClick = { draftStatuses.clear() },
                                        modifier = Modifier.testTag("clear_draft_attendance_button")
                                    )
                                }
                                PrimaryBlueButton(
                                    text = "Save Attendance",
                                    icon = Icons.Default.Save,
                                    onClick = {
                                        val cleanDate = dateInput.trim()
                                        if (!AttendanceAnalyticsEngine.isValidIsoDate(cleanDate)) {
                                            Toast.makeText(
                                                context,
                                                "Enter a valid date in YYYY-MM-DD format.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            return@PrimaryBlueButton
                                        }
                                        val batch = filteredStudents.mapNotNull { student ->
                                            val existing = existingForDateByStudent[student.id]
                                            val status = draftStatuses[student.id] ?: existing?.status
                                                ?: return@mapNotNull null
                                            AttendanceRecord(
                                                id = existing?.id ?: "${cleanDate}_${student.id}",
                                                studentId = student.id,
                                                studentUid = student.studentUid,
                                                studentName = student.name,
                                                rollNumber = student.rollNumber,
                                                classId = student.classId,
                                                className = student.className,
                                                date = cleanDate,
                                                month = cleanDate.take(7),
                                                status = status,
                                                createdAt = existing?.createdAt
                                            )
                                        }
                                        if (batch.isEmpty()) {
                                            Toast.makeText(
                                                context,
                                                "Mark at least one student (Present, Absent, or Leave) before saving.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            onSaveAttendanceBatch(batch)
                                        }
                                    },
                                    modifier = Modifier.testTag("save_attendance_button")
                                )
                            }
                        }
                    }

                    items(filteredStudents, key = { it.id }) { student ->
                        val existing = existingForDateByStudent[student.id]
                        val currentStatus = draftStatuses[student.id] ?: existing?.status
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .then(
                                                if (onOpenStudentDocuments != null) {
                                                    Modifier.clickable { onOpenStudentDocuments(student) }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        StudentAvatar(
                                            name = student.name,
                                            photoBase64 = student.photoBase64,
                                            photoUrl = student.photoUrl,
                                            size = 64.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = student.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Roll: ${student.rollNumber} • ${student.className}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (existing != null) {
                                            val (bg, fg) = when (currentStatus) {
                                                "Absent" -> StatusAbsentBg to StatusAbsent
                                                "Leave" -> StatusLeaveBg to StatusLeave
                                                else -> StatusPresentBg to StatusPresent
                                            }
                                            StatusPill(
                                                text = "Saved",
                                                containerColor = bg,
                                                contentColor = fg
                                            )
                                        } else if (currentStatus == null) {
                                            StatusPill(
                                                text = "Unmarked",
                                                containerColor = StatusUnmarkedBg,
                                                contentColor = StatusUnmarked
                                            )
                                        } else {
                                            StatusPill(
                                                text = "Draft: $currentStatus",
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (onOpenStudentDocuments != null) {
                                            IconButton(
                                                onClick = { onOpenStudentDocuments(student) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("att_student_docs_${student.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.FolderShared,
                                                    contentDescription = "Open ${student.name} documents",
                                                    tint = PrimaryBlue,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AttendanceStatusButton(
                                        label = "Present",
                                        icon = Icons.Default.CheckCircle,
                                        selected = currentStatus == "Present",
                                        selectedColor = SuccessGreen,
                                        onClick = { draftStatuses[student.id] = "Present" },
                                        modifier = Modifier.weight(1f).testTag("att_present_${student.id}")
                                    )
                                    AttendanceStatusButton(
                                        label = "Absent",
                                        icon = Icons.Default.Cancel,
                                        selected = currentStatus == "Absent",
                                        selectedColor = DangerRed,
                                        onClick = { draftStatuses[student.id] = "Absent" },
                                        modifier = Modifier.weight(1f).testTag("att_absent_${student.id}")
                                    )
                                    AttendanceStatusButton(
                                        label = "Leave",
                                        icon = Icons.Default.EventBusy,
                                        selected = currentStatus == "Leave",
                                        selectedColor = StatusLeave,
                                        onClick = { draftStatuses[student.id] = "Leave" },
                                        modifier = Modifier.weight(1f).testTag("att_leave_${student.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (subTab == 1) {
                // =========================================================================
                // TAB 1: Class & Institute Attendance Analytics Overview
                // =========================================================================
                val syncedYm = classAnalyticsFilter.month.takeIf { it.matches(Regex("""^\d{4}-\d{2}$""")) }
                val syncedY = syncedYm?.substring(0, 4)?.toIntOrNull()
                val syncedM = syncedYm?.substring(5, 7)?.toIntOrNull()?.minus(1)

                item(key = "cls_filter_panel") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        AttendanceFilterPanel(
                            filter = classAnalyticsFilter,
                            onFilterChange = {
                                classAnalyticsFilter = it
                                breakdownVisibleCount = 30
                            },
                            availableYears = instituteAnalytics.availableYears,
                            availableMonths = instituteAnalytics.availableMonths,
                            availableClasses = availableClassOptions
                        )
                    }
                }

                if (instituteAnalytics.lowAttendanceStudents.isNotEmpty()) {
                    item(key = "cls_low_att_banner") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StatusAbsentBg,
                                border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = StatusAbsent)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "${instituteAnalytics.lowAttendanceStudents.size} student(s) below 75% attendance in selected filter. Tap any student below to view detailed graphs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusAbsent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "cls_kpi_grid") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        AttendanceKpiSummaryGrid(
                            stats = instituteAnalytics.filteredStats,
                            overallStats = instituteAnalytics.overallStats,
                            monthlyStats = if (classAnalyticsFilter.month != AttendanceFilter.ALL_MONTHS) instituteAnalytics.filteredStats else null,
                            yearlyStats = null
                        )
                    }
                }

                item(key = "cls_overview_donut") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        AttendanceOverviewChartCard(
                            records = instituteAnalytics.filteredRecords,
                            title = if (classAnalyticsFilter.className == AttendanceFilter.ALL_CLASSES) {
                                "Institute Attendance Distribution"
                            } else {
                                "${classAnalyticsFilter.className} — Distribution"
                            }
                        )
                    }
                }

                item(key = "cls_monthly_bars") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        MonthlyAttendanceBarChartCard(
                            monthlyPoints = instituteAnalytics.monthlyPoints,
                            title = "Monthly Attendance Breakdown"
                        )
                    }
                }

                item(key = "cls_daily_trend") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        DailyAttendanceTrendCard(
                            dailyPoints = instituteAnalytics.dailyPoints,
                            title = "Daily Attendance Pattern & Trend"
                        )
                    }
                }

                item(key = "cls_yearly_trend") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        YearlyAttendanceTrendCard(
                            yearlyPoints = instituteAnalytics.yearlyPoints,
                            title = "Yearly Attendance Comparison"
                        )
                    }
                }

                item(key = "cls_comparison") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        ClassAttendanceComparisonCard(
                            classComparisons = instituteAnalytics.classComparisons,
                            title = "Class-Wise Attendance Comparison"
                        )
                    }
                }

                item(key = "cls_calendar") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        MonthlyAttendanceCalendarCard(
                            records = instituteAnalytics.filteredRecords.ifEmpty { dedupedAttendance },
                            title = "Monthly Attendance Calendar Grid",
                            syncedYear = syncedY,
                            syncedMonthZeroBased = syncedM
                        )
                    }
                }

                val breakdownMatches = instituteAnalytics.studentSummaries.filter { row ->
                    val q = searchQuery.trim().lowercase()
                    q.isBlank() ||
                        row.student.name.lowercase().contains(q) ||
                        row.student.rollNumber.lowercase().contains(q) ||
                        row.student.className.lowercase().contains(q)
                }

                item(key = "cls_breakdown_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Student Attendance Breakdown (${breakdownMatches.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        BlueSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Filter student breakdown by name, roll, or class..."
                        )
                    }
                }

                if (breakdownMatches.isEmpty()) {
                    item(key = "cls_breakdown_empty") {
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            EmptyStateCard(
                                title = "No Matching Students",
                                subtitle = "Try clearing search text or changing class/date filters."
                            )
                        }
                    }
                } else {
                    val visibleRows = breakdownMatches.take(breakdownVisibleCount)
                    items(visibleRows, key = { "brk_${it.student.id}" }) { row ->
                        val stu = row.student
                        val st = row.stats
                        val pctText = if (st.markedDays > 0) String.format(Locale.US, "%.1f%%", st.attendancePercentage) else "—"
                        val pctColor = when {
                            st.markedDays == 0 -> StatusUnmarked
                            st.attendancePercentage >= 75.0 -> StatusPresent
                            else -> StatusAbsent
                        }
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
                            SectionCard(
                                modifier = Modifier.clickable {
                                    selectedStudentForAnalytics = stu
                                    studentAnalyticsFilter = classAnalyticsFilter.copy(className = AttendanceFilter.ALL_CLASSES)
                                    studentHistoryLimit = 40
                                    subTab = 2
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StudentAvatar(
                                            name = stu.name,
                                            photoBase64 = stu.photoBase64,
                                            photoUrl = stu.photoUrl,
                                            size = 80.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = stu.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Roll: ${stu.rollNumber} • ${stu.className} • Working: ${st.workingDays}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = pctText,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = pctColor
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill("P: ${st.presentCount}", StatusPresentBg, StatusPresent)
                                    StatusPill("A: ${st.absentCount}", StatusAbsentBg, StatusAbsent)
                                    StatusPill("L: ${st.leaveCount}", StatusLeaveBg, StatusLeave)
                                    StatusPill("Unmarked: ${st.unmarkedDays}", StatusUnmarkedBg, StatusUnmarked)
                                    if (row.isLowAttendance) {
                                        StatusPill("Low (<75%)", StatusAbsentBg, StatusAbsent)
                                    }
                                }
                            }
                        }
                    }

                    if (breakdownMatches.size > breakdownVisibleCount) {
                        item(key = "cls_breakdown_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlineBlueButton(
                                    text = "Show More (${breakdownMatches.size - breakdownVisibleCount} remaining)",
                                    onClick = { breakdownVisibleCount += 30 }
                                )
                            }
                        }
                    }
                }
            } else {
                // =========================================================================
                // TAB 2: Individual Student Attendance Analytics (Identical to Student Portal)
                // =========================================================================
                val student = selectedStudentForAnalytics
                if (student == null) {
                    item(key = "stu_picker_header") {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Individual Student Attendance Analytics",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Search by name, roll number, ID, or username, or filter low-attendance students (<75%).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            ClassFilterDropdown(
                                selectedClass = selectedClassFilter,
                                options = availableClassOptions,
                                expanded = classDropdownExpanded,
                                onExpandedChange = { classDropdownExpanded = it },
                                onSelect = {
                                    selectedClassFilter = it
                                    classDropdownExpanded = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            BlueSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "Search by name, roll number, username, or ID..."
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = !lowAttendanceOnly,
                                    onClick = { lowAttendanceOnly = false },
                                    label = { Text("All Students (${filteredStudents.size})") }
                                )
                                FilterChip(
                                    selected = lowAttendanceOnly,
                                    onClick = { lowAttendanceOnly = !lowAttendanceOnly },
                                    label = { Text("Low Attendance (<75%)") },
                                    modifier = Modifier.testTag("low_attendance_filter_chip")
                                )
                            }
                        }
                    }

                    val pickerStudents = filteredStudents.filter { stu ->
                        if (!lowAttendanceOnly) true
                        else studentSummaryById[stu.id]?.isLowAttendance == true
                    }

                    if (pickerStudents.isEmpty()) {
                        item(key = "stu_picker_empty") {
                            Box(Modifier.padding(16.dp)) {
                                EmptyStateCard(
                                    title = "No Students Found",
                                    subtitle = "Try adjusting your search query, class filter, or low-attendance toggle."
                                )
                            }
                        }
                    } else {
                        items(pickerStudents, key = { "pick_${it.id}" }) { stu ->
                            val stuStats = studentSummaryById[stu.id]?.stats
                            val pctText = if (stuStats != null && stuStats.markedDays > 0) {
                                String.format(Locale.US, "%.1f%%", stuStats.attendancePercentage)
                            } else {
                                "Unmarked"
                            }
                            val isLow = stuStats != null && stuStats.markedDays > 0 && stuStats.attendancePercentage < 75.0
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                SectionCard {
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        val compactRow = maxWidth < 400.dp
                                        if (compactRow) {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                StudentGraphPickerRow(stu, pctText, isLow, stuStats?.markedDays ?: 0)
                                                PrimaryBlueButton(
                                                    text = "View Graphs",
                                                    icon = Icons.Default.Visibility,
                                                    onClick = {
                                                        selectedStudentForAnalytics = stu
                                                        studentAnalyticsFilter = AttendanceFilter()
                                                        studentHistoryLimit = 40
                                                    },
                                                    modifier = Modifier.fillMaxWidth().testTag("view_student_graphs_${stu.id}")
                                                )
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    StudentGraphPickerRow(stu, pctText, isLow, stuStats?.markedDays ?: 0)
                                                }
                                                PrimaryBlueButton(
                                                    text = "View Graphs",
                                                    icon = Icons.Default.Visibility,
                                                    onClick = {
                                                        selectedStudentForAnalytics = stu
                                                        studentAnalyticsFilter = AttendanceFilter()
                                                        studentHistoryLimit = 40
                                                    },
                                                    modifier = Modifier.testTag("view_student_graphs_${stu.id}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val studentAnalytics = AttendanceAnalyticsEngine.computeStudentAnalytics(
                        student = student,
                        rawRecords = dedupedAttendance,
                        filter = studentAnalyticsFilter,
                        defaultAcademicYear = academicYearSetting
                    )
                    val pct = studentAnalytics.filteredStats.attendancePercentage

                    item(key = "selected_student_header_${student.id}") {
                        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlineBlueButton(
                                    text = "Back to List",
                                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                                    onClick = { selectedStudentForAnalytics = null },
                                    modifier = Modifier.testTag("back_to_student_list")
                                )
                                StatusPill(
                                    text = if (studentAnalytics.filteredStats.markedDays > 0) {
                                        String.format(Locale.US, "%.1f%% Attendance", pct)
                                    } else {
                                        "0.0% (Unmarked)"
                                    },
                                    containerColor = when {
                                        studentAnalytics.filteredStats.markedDays == 0 -> StatusUnmarkedBg
                                        pct >= 75.0 -> StatusPresentBg
                                        else -> StatusAbsentBg
                                    },
                                    contentColor = when {
                                        studentAnalytics.filteredStats.markedDays == 0 -> StatusUnmarked
                                        pct >= 75.0 -> StatusPresent
                                        else -> StatusAbsent
                                    }
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            SectionCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StudentAvatar(
                                        name = student.name,
                                        photoBase64 = student.photoBase64,
                                        photoUrl = student.photoUrl,
                                        size = 96.dp,
                                        borderWidth = 2.5.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(student.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Roll: ${student.rollNumber} • Class: ${student.className}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val metaLine = buildString {
                                            if (student.fatherName.isNotBlank()) append("Father: ${student.fatherName}")
                                            if (student.admissionDate.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append("Admitted: ${student.admissionDate}")
                                            }
                                        }
                                        if (metaLine.isNotBlank()) {
                                            Text(
                                                metaLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    studentAttendanceAnalyticsItems(
                        analytics = studentAnalytics,
                        filter = studentAnalyticsFilter,
                        onFilterChange = {
                            studentAnalyticsFilter = it
                            studentHistoryLimit = 40
                        },
                        historyLimit = studentHistoryLimit,
                        onShowMoreHistory = { studentHistoryLimit += 40 },
                        titlePrefix = student.name,
                        itemHorizontalPadding = 16.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentGraphPickerRow(
    stu: Student,
    pctText: String,
    isLow: Boolean,
    markedDays: Int,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StudentAvatar(
            name = stu.name,
            photoBase64 = stu.photoBase64,
            photoUrl = stu.photoUrl,
            size = 80.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stu.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Roll: ${stu.rollNumber} • ${stu.className}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            StatusPill(
                text = pctText,
                containerColor = when {
                    markedDays == 0 -> StatusUnmarkedBg
                    isLow -> StatusAbsentBg
                    else -> StatusPresentBg
                },
                contentColor = when {
                    markedDays == 0 -> StatusUnmarked
                    isLow -> StatusAbsent
                    else -> StatusPresent
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClassFilterDropdown(
    selectedClass: String,
    options: List<String>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedClass,
            onValueChange = {},
            readOnly = true,
            label = { Text("Class") },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            options.forEach { label ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = { onSelect(label) }
                )
            }
        }
    }
}

@Composable
fun AttendanceStatusButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) selectedColor else BlueSemantic.border
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) selectedColor else MaterialTheme.colorScheme.surface,
            contentColor = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

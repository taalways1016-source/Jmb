package com.example.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AccountClaim
import com.example.data.model.AttendanceRecord
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.DocumentCategory
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.data.model.HomeworkAssignment
import com.example.data.model.RewardScoringConfig
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.StudentDocumentChecklistSummary
import com.example.data.model.DocumentUploadProgress
import com.example.data.model.DocumentVerificationStatus
import com.example.data.model.ExamSession
import com.example.data.model.InstituteClass
import com.example.data.model.RollNumberGenerator
import com.example.data.model.RollNumberRecord
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.ui.components.BlueSearchBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.OutlineBlueButton
import com.example.ui.components.PrimaryBlueButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.ActionTokens
import com.example.ui.components.UniversalActionButton
import com.example.ui.components.UniversalCopyIconButton
import com.example.ui.components.UniversalDocumentProgressBar
import com.example.ui.components.UniversalStudentActionGroup
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.components.StudentPhotoCropDialog
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.urduAwareFontFamily
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.ImageUtils
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminStudentsScreen(
    viewModel: AdminViewModel,
    onOpenAccounts: () -> Unit,
    onOpenStudentIdCard: (String) -> Unit = {},
) {
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val claimsState by viewModel.accountClaimsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.examSessionsState.collectAsStateWithLifecycle()
    val rollNumbersState by viewModel.rollNumbersState.collectAsStateWithLifecycle()
    val docCategories by viewModel.documentCategoriesState.collectAsStateWithLifecycle()
    val docSettings by viewModel.documentSettingsState.collectAsStateWithLifecycle()
    val allDocumentsState by viewModel.studentDocumentsState.collectAsStateWithLifecycle()
    val portalSettingsState by viewModel.portalSettingsState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val feesState by viewModel.feesState.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val homeworkState by viewModel.homeworkRecordsState.collectAsStateWithLifecycle()
    val hwAssignmentsState by viewModel.homeworkAssignmentsState.collectAsStateWithLifecycle()
    val behaviourState by viewModel.behaviourRecordsState.collectAsStateWithLifecycle()
    val cleanlinessState by viewModel.cleanlinessRecordsState.collectAsStateWithLifecycle()
    val rewardScoringConfig by viewModel.rewardScoringConfigState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    val classes = (classesState as? UiState.Success)?.data.orEmpty()
    val claims = (claimsState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val rollNumbers = (rollNumbersState as? UiState.Success)?.data.orEmpty()
    val existingStudents = (studentsState as? UiState.Success)?.data.orEmpty()
    val allDocuments = (allDocumentsState as? UiState.Success)?.data.orEmpty()
    val attendanceList = (attendanceState as? UiState.Success)?.data.orEmpty()
    val feesList = (feesState as? UiState.Success)?.data.orEmpty()
    val resultsList = (resultsState as? UiState.Success)?.data.orEmpty()
    val hwList = (homeworkState as? UiState.Success)?.data.orEmpty()
    val hwAssignmentsList = (hwAssignmentsState as? UiState.Success)?.data.orEmpty()
    val behList = (behaviourState as? UiState.Success)?.data.orEmpty()
    val clnList = (cleanlinessState as? UiState.Success)?.data.orEmpty()
    val portalSettings = (portalSettingsState as? UiState.Success)?.data
    val instituteName = portalSettings?.instituteName.orEmpty().ifBlank { "Jamiah Muhammadia Badaria" }
    val academicSession = portalSettings?.academicYear.orEmpty().ifBlank { "2026-2027" }
    val uploadProgress by viewModel.documentUploadProgress.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var classFilter by remember { mutableStateOf("All Classes") }
    var statusFilter by remember { mutableStateOf("All") }
    var isGridView by remember { mutableStateOf(true) }

    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var viewingStudent by remember { mutableStateOf<Student?>(null) }
    var portalPreviewStudent by remember { mutableStateOf<Student?>(null) }
    var docsTargetStudent by remember { mutableStateOf<Student?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Student?>(null) }

    val totalStudents = existingStudents.size
    val activeStudents = existingStudents.count { it.isActive }
    val inactiveStudents = totalStudents - activeStudents

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingStudent = null
                    showFormDialog = true
                },
                modifier = Modifier.testTag("add_student_fab"),
                containerColor = RoyalBlue,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add student")
            }
        }
    ) { padding ->
        val filteredStudents = remember(studentsState, statusFilter, searchQuery) {
            val data = (studentsState as? UiState.Success)?.data.orEmpty()
            val q = searchQuery.trim().lowercase()
            data.filter { s ->
                val matchesStatus = when (statusFilter) {
                    "Active" -> s.isActive
                    "Inactive" -> !s.isActive
                    else -> true
                }
                val matchesQuery = q.isBlank() ||
                    s.name.lowercase().contains(q) ||
                    s.rollNumber.lowercase().contains(q) ||
                    s.username.lowercase().contains(q) ||
                    s.className.lowercase().contains(q)
                matchesStatus && matchesQuery
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            val gridColumns = if (maxWidth >= 560.dp) 2 else 1
            val chunkedStudents = remember(filteredStudents, gridColumns) {
                filteredStudents.chunked(gridColumns)
            }
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Premium Header Banner / Title Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Student Management",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Manage and monitor all enrolled student records and portal accounts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlineBlueButton(
                            text = "Portals",
                            icon = Icons.Default.ManageAccounts,
                            onClick = onOpenAccounts,
                            modifier = Modifier.testTag("open_student_accounts_button")
                        )
                    }
                }

                // 2. Statistics Cards Grid (responsive 2+1 on compact phones)
                item {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth < 420.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatMetricCard(
                                        title = "Total Students",
                                        value = "$totalStudents",
                                        subtitle = "Enrolled",
                                        icon = Icons.Default.Person,
                                        accentColor = PrimaryBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatMetricCard(
                                        title = "Active",
                                        value = "$activeStudents",
                                        subtitle = "Portal enabled",
                                        icon = Icons.Default.Add,
                                        accentColor = StatusPresent,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                StatMetricCard(
                                    title = "Inactive",
                                    value = "$inactiveStudents",
                                    subtitle = "Deactivated records",
                                    icon = Icons.Default.Delete,
                                    accentColor = StatusAbsent,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatMetricCard(
                                    title = "Total Students",
                                    value = "$totalStudents",
                                    subtitle = "Enrolled in institute",
                                    icon = Icons.Default.Person,
                                    accentColor = PrimaryBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMetricCard(
                                    title = "Active Accounts",
                                    value = "$activeStudents",
                                    subtitle = "Portal access enabled",
                                    icon = Icons.Default.Add,
                                    accentColor = StatusPresent,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMetricCard(
                                    title = "Inactive",
                                    value = "$inactiveStudents",
                                    subtitle = "Deactivated records",
                                    icon = Icons.Default.Delete,
                                    accentColor = StatusAbsent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 3. Search, Filter & View Toggle Toolbar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BlueSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Search name, roll #, username...",
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, BlueSemantic.border)
                        ) {
                            Row(modifier = Modifier.padding(4.dp)) {
                                IconButton(onClick = { isGridView = true }) {
                                    Icon(
                                        imageVector = Icons.Default.GridView,
                                        contentDescription = "Grid View",
                                        tint = if (isGridView) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { isGridView = false }) {
                                    Icon(
                                        imageVector = Icons.Default.TableView,
                                        contentDescription = "Table View",
                                        tint = if (!isGridView) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Status Filter Pills
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("All", "Active", "Inactive").forEach { st ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (statusFilter == st) PrimaryBlue else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, if (statusFilter == st) PrimaryBlue else BlueSemantic.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { statusFilter = st }
                            ) {
                                Text(
                                    text = st,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (statusFilter == st) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // 5. Student List Content
                when (val state = studentsState) {
                    is UiState.Loading -> item { LoadingCard("Loading students...") }
                    is UiState.Error -> item { ErrorNoticeCard(state.message) }
                    is UiState.Success -> {
                        val filtered = filteredStudents
                        val chunked = chunkedStudents

                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Students Found",
                                    subtitle = "Tap + to admit a new student and provision their portal account."
                                )
                            }
                        } else if (isGridView) {
                            items(chunked, key = { row -> row.first().id }) { rowStudents ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowStudents.forEach { student ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            StudentGridCard(
                                                student = student,
                                                onView = { viewingStudent = student },
                                                onEdit = {
                                                    editingStudent = student
                                                    showFormDialog = true
                                                },
                                                onDelete = { deleteTarget = student }
                                            )
                                        }
                                    }
                                    if (gridColumns == 2 && rowStudents.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { student ->
                                StudentTableRow(
                                    student = student,
                                    onView = { viewingStudent = student },
                                    onEdit = {
                                        editingStudent = student
                                        showFormDialog = true
                                    },
                                    onDelete = { deleteTarget = student }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        val existingClaim = claims.find { it.studentId == editingStudent?.id }
        val activeSession = sessions.firstOrNull { it.isActive } ?: sessions.firstOrNull()
        StudentFormDialog(
            initial = editingStudent,
            initialAccessCode = existingClaim?.accessCode ?: "123456",
            classes = classes,
            existingStudents = existingStudents,
            rollNumbers = rollNumbers,
            activeSession = activeSession,
            docCategories = docCategories,
            mandatoryDocIds = docSettings.mandatoryCategoryIds,
            studentDocs = editingStudent?.let { stu -> allDocuments.filter { it.studentId == stu.id } }.orEmpty(),
            onDismiss = { showFormDialog = false },
            onSave = { updated, accessCode, prevUsername ->
                viewModel.saveStudent(updated, accessCode, prevUsername, activeSession?.id ?: "default_session")
                showFormDialog = false
            }
        )
    }

    viewingStudent?.let { student ->
        val stuDocs = allDocuments.filter { it.studentId == student.id }
        val docSummary = StudentDocumentDefaults.computeChecklistSummary(
            studentId = student.id,
            allCategories = docCategories,
            mandatoryCategoryIds = docSettings.mandatoryCategoryIds,
            studentDocs = stuDocs,
        )
        StudentDetailDialog(
            student = student,
            claim = claims.find { it.studentId == student.id },
            docCompletionPercent = docSummary.completionPercent,
            docCount = stuDocs.size,
            onDismiss = { viewingStudent = null },
            onOpenDocuments = {
                viewingStudent = null
                docsTargetStudent = student
            },
            onOpenIdCard = {
                viewingStudent = null
                onOpenStudentIdCard(student.id)
            },
            onPreviewPortal = {
                viewingStudent = null
                portalPreviewStudent = student
            },
            onEdit = {
                viewingStudent = null
                editingStudent = student
                showFormDialog = true
            },
            onDelete = {
                viewingStudent = null
                deleteTarget = student
            }
        )
    }

    portalPreviewStudent?.let { student ->
        val stuDocs = allDocuments.filter { it.studentId == student.id }
        val docSummary = StudentDocumentDefaults.computeChecklistSummary(
            studentId = student.id,
            allCategories = docCategories,
            mandatoryCategoryIds = docSettings.mandatoryCategoryIds,
            studentDocs = stuDocs,
        )
        val stuClaim = claims.find { it.studentId == student.id }
        AdminStudentPortalPreviewDialog(
            student = student,
            accessCode = stuClaim?.accessCode ?: "123456",
            instituteName = instituteName,
            docCompletionPercent = docSummary.completionPercent,
            docCount = stuDocs.size,
            attendance = attendanceList,
            fees = feesList,
            results = resultsList,
            homeworkRecords = hwList,
            homeworkAssignments = hwAssignmentsList,
            behaviourRecords = behList,
            cleanlinessRecords = clnList,
            scoringConfig = rewardScoringConfig,
            onDismiss = { portalPreviewStudent = null },
            onOpenDocuments = {
                portalPreviewStudent = null
                docsTargetStudent = student
            },
            onOpenIdCard = {
                portalPreviewStudent = null
                onOpenStudentIdCard(student.id)
            },
            onEditCredentials = {
                portalPreviewStudent = null
                editingStudent = student
                showFormDialog = true
            }
        )
    }

    docsTargetStudent?.let { student ->
        StudentDocumentsProfileDialog(
            student = student,
            academicSession = academicSession,
            categories = docCategories,
            mandatoryCategoryIds = docSettings.mandatoryCategoryIds,
            studentDocuments = allDocuments.filter { it.studentId == student.id },
            isReadOnly = false,
            isBusy = feedback.isBusy,
            uploadProgress = uploadProgress,
            onClearUploadProgress = { viewModel.clearDocumentUploadProgress() },
            onDismiss = { docsTargetStudent = null },
            onUploadOrReplace = { cat, prepared, notes, allowStu, replacing ->
                viewModel.uploadOrReplaceStudentDocument(student, cat, academicSession, prepared, notes, allowStu, replacing)
            },
            onReviewDocument = { doc, st, notes, reason, allowStu ->
                viewModel.reviewStudentDocument(doc, st, notes, reason, allowStu)
            },
            onDeleteDocument = { doc -> viewModel.deleteStudentDocument(doc) },
            onLoadDocumentBytes = { doc -> viewModel.loadStudentDocumentBytes(doc) },
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteStudentDialog(
            student = target,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deleteStudent(target)
                deleteTarget = null
            }
        )
    }
}

@Composable
internal fun StudentGridCard(
    student: Student,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_grid_card_${student.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onView)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudentAvatar(
                        name = student.name,
                        photoBase64 = student.photoBase64,
                        photoUrl = student.photoUrl,
                        size = 72.dp,
                        borderWidth = 2.5.dp
                    )
                    StatusPill(
                        text = if (student.isActive) "Active" else "Inactive",
                        containerColor = if (student.isActive) StatusPresentBg else StatusAbsentBg,
                        contentColor = if (student.isActive) StatusPresent else StatusAbsent
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    student.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "S/O ${student.fatherName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Roll: ${student.rollNumber} • ${student.className}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@${student.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = BlueSemantic.divider)
            Spacer(Modifier.height(6.dp))
            UniversalStudentActionGroup(
                onView = onView,
                onEdit = onEdit,
                onDelete = onDelete,
                studentId = student.id,
                distributeEvenly = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun StudentTableRow(
    student: Student,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    SectionCard(modifier = Modifier.testTag("student_table_row_${student.id}")) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 460.dp
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onView),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudentAvatar(
                            name = student.name,
                            photoBase64 = student.photoBase64,
                            photoUrl = student.photoUrl,
                            size = 72.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "Roll: ${student.rollNumber} • ${student.className} • @${student.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = if (student.isActive) "Active" else "Inactive",
                            containerColor = if (student.isActive) StatusPresentBg else StatusAbsentBg,
                            contentColor = if (student.isActive) StatusPresent else StatusAbsent
                        )
                        UniversalStudentActionGroup(
                            onView = onView,
                            onEdit = onEdit,
                            onDelete = onDelete,
                            studentId = student.id
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onView),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudentAvatar(
                            name = student.name,
                            photoBase64 = student.photoBase64,
                            photoUrl = student.photoUrl,
                            size = 72.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Roll: ${student.rollNumber} • ${student.className} • @${student.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        text = if (student.isActive) "Active" else "Inactive",
                        containerColor = if (student.isActive) StatusPresentBg else StatusAbsentBg,
                        contentColor = if (student.isActive) StatusPresent else StatusAbsent
                    )
                    Spacer(Modifier.width(8.dp))
                    UniversalStudentActionGroup(
                        onView = onView,
                        onEdit = onEdit,
                        onDelete = onDelete,
                        studentId = student.id
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmDeleteStudentDialog(
    student: Student,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                tint = StatusAbsent
            )
        },
        title = {
            Text(
                text = "Delete Student Record?",
                fontWeight = FontWeight.Bold,
                color = StatusAbsent
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "You are about to permanently delete this student:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusAbsentBg.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Roll #: ${student.rollNumber.ifBlank { "N/A" }}  •  Class: ${student.className.ifBlank { "N/A" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (student.username.isNotBlank()) {
                            Text(
                                text = "Portal Account: @${student.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = "All linked records (attendance, fees, results, ID/QR card, documents, homework, conduct reports, and portal login) will be permanently removed. This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusAbsent
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusAbsent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_student_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Delete Permanently")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_delete_student_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun StudentDetailDialog(
    student: Student,
    claim: AccountClaim?,
    docCompletionPercent: Int,
    docCount: Int,
    onDismiss: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenIdCard: () -> Unit,
    onPreviewPortal: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Student Profile") },
        text = {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val profilePhotoSize = if (maxWidth >= 420.dp) 148.dp else 128.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudentAvatar(
                            name = student.name,
                            photoBase64 = student.photoBase64,
                            photoUrl = student.photoUrl,
                            size = profilePhotoSize,
                            borderWidth = 3.dp,
                            modifier = Modifier.testTag("student_detail_profile_photo")
                        )
                        Text(student.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("S/O ${student.fatherName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                text = if (student.isActive) "Active Account" else "Deactivated",
                                containerColor = if (student.isActive) StatusPresentBg else StatusAbsentBg,
                                contentColor = if (student.isActive) StatusPresent else StatusAbsent
                            )
                            StatusPill(
                                text = "Docs: $docCompletionPercent% ($docCount)",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = PrimaryBlue
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenDocuments,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("student_detail_open_docs_btn")
                            ) {
                                Text("Documents", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onOpenIdCard,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("student_detail_open_id_card_btn")
                            ) {
                                Text("ID / QR", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        OutlinedButton(
                            onClick = onPreviewPortal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("student_detail_preview_portal_btn")
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Preview Student Portal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsent),
                            border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("student_detail_delete_btn")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete student", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete Student", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    HorizontalDivider(color = BlueSemantic.divider)

                    DetailRow("Roll Number", student.rollNumber)
                    DetailRow("Username", "@${student.username}")
                    DetailRow("Access Code", claim?.accessCode ?: "123456")
                    DetailRow("Class & Level", "${student.className} • ${student.level.ifBlank { "General" }}")
                    DetailRow("District (ضلع)", student.district.ifBlank { "Not specified" })
                    DetailRow("Date of Birth", student.dateOfBirth.ifBlank { "Not specified" })
                    DetailRow("Admission Date", student.admissionDate.ifBlank { "Not specified" })
                    DetailRow("Contact Number", student.contactNumber.ifBlank { "Not specified" })
                    DetailRow("Address", student.address.ifBlank { "Not specified" })
                    DetailRow("Google Email", student.linkedEmail.ifBlank { "Not linked" })
                    DetailRow("Device Status", if (student.studentUid.isNotBlank()) "Linked to Device" else "Not Linked")
                }
            }
        },
        confirmButton = {
            PrimaryBlueButton(
                text = "Edit",
                onClick = onEdit,
                modifier = Modifier.testTag("student_detail_edit_btn")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("student_detail_close_btn")
            ) { Text("Close") }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = urduAwareFontFamily(label, MaterialTheme.typography.bodyMedium.fontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = urduAwareFontFamily(value, MaterialTheme.typography.bodyMedium.fontFamily),
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentFormDialog(
    initial: Student?,
    initialAccessCode: String,
    classes: List<InstituteClass>,
    existingStudents: List<Student>,
    rollNumbers: List<RollNumberRecord>,
    activeSession: ExamSession?,
    docCategories: List<DocumentCategory> = StudentDocumentDefaults.BUILT_IN_CATEGORIES,
    mandatoryDocIds: List<String> = StudentDocumentDefaults.DEFAULT_MANDATORY_CATEGORY_IDS,
    studentDocs: List<StudentDocument> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Student, String, String) -> Unit,
) {
    val context = LocalContext.current
    val existingRolls = remember(existingStudents, rollNumbers) {
        (existingStudents.map { it.rollNumber } + rollNumbers.map { it.rollNumber }).filter { it.isNotBlank() }
    }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var urduName by remember { mutableStateOf(initial?.urduName ?: "") }
    var fatherName by remember { mutableStateOf(initial?.fatherName ?: "") }
    var rollNumber by remember {
        mutableStateOf(
            initial?.rollNumber?.takeIf { it.isNotBlank() }
                ?: RollNumberGenerator.generateNextRollNumber(
                    existingRolls = existingRolls,
                    prefix = activeSession?.rollPrefix ?: "",
                    startingNumber = activeSession?.startingRollNumber ?: 1001
                )
        )
    }
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var accessCode by remember { mutableStateOf(initialAccessCode) }
    var linkedEmail by remember { mutableStateOf(initial?.linkedEmail ?: "") }
    var classId by remember { mutableStateOf(initial?.classId ?: classes.firstOrNull()?.id ?: "general") }
    var className by remember { mutableStateOf(initial?.className ?: classes.firstOrNull()?.name ?: "") }
    var level by remember { mutableStateOf(initial?.level ?: classes.firstOrNull()?.level ?: "") }
    var district by remember { mutableStateOf(initial?.district ?: "") }
    var dob by remember { mutableStateOf(initial?.dateOfBirth ?: "") }
    var admissionDate by remember { mutableStateOf(initial?.admissionDate ?: "") }
    var contact by remember { mutableStateOf(initial?.contactNumber ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var photoBase64 by remember { mutableStateOf(initial?.photoBase64 ?: "") }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var classDropdownExpanded by remember { mutableStateOf(false) }

    val excludeId = initial?.id ?: ""
    val isDuplicateRoll = remember(rollNumber, existingStudents, rollNumbers, excludeId) {
        RollNumberGenerator.isDuplicateAcrossStudents(rollNumber, existingStudents, excludeId) ||
            RollNumberGenerator.isDuplicateRollNumber(rollNumber, rollNumbers, excludeId)
    }

    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var showCropDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
            showCropDialog = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Admit New Student" else "Edit Student Record") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StudentAvatar(name = name.ifBlank { "S" }, photoBase64 = photoBase64, size = 100.dp, borderWidth = 2.5.dp)
                    Spacer(Modifier.width(12.dp))
                    OutlineBlueButton(
                        text = if (photoBase64.isBlank()) "Pick & Crop Photo" else "Change Photo",
                        icon = Icons.Default.PhotoCamera,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    if (photoBase64.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                pendingCropUri = null
                                showCropDialog = true
                            }
                        ) {
                            Icon(Icons.Default.Crop, contentDescription = "Crop Student Photo", tint = PrimaryBlue)
                        }
                    }
                }

                // Admission Document Checklist (shows mandatory required documents & live status)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().testTag("admission_document_checklist_card")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Admission Document Checklist (${mandatoryDocIds.size} Required)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                        val requiredCats = docCategories.filter { it.id in mandatoryDocIds }
                        requiredCats.forEach { cat ->
                            val st = studentDocs.firstOrNull { it.categoryId == cat.id }?.status
                                ?: DocumentVerificationStatus.MISSING
                            val stColor = when (st) {
                                DocumentVerificationStatus.VERIFIED -> StatusPresent
                                DocumentVerificationStatus.UPLOADED -> PrimaryBlue
                                DocumentVerificationStatus.REJECTED -> StatusAbsent
                                DocumentVerificationStatus.MISSING -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• ${cat.name}", style = MaterialTheme.typography.bodySmall)
                                Text(st.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = stColor)
                            }
                        }
                        Text(
                            if (initial == null) "Save student first, then open Profile → Documents to upload files."
                            else "Open Profile → Documents to upload, replace, or verify files.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (urduName.isBlank()) {
                            com.example.util.UrduNameHelper.autoConvertToUrdu(it)?.let { auto ->
                                urduName = auto
                            }
                        }
                    },
                    label = { Text("Student Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = urduName,
                    onValueChange = { urduName = it },
                    label = { Text("Urdu Name (اردو نام) *") },
                    placeholder = { Text("مثال: محمد احمد") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = com.example.ui.theme.UrduNastaliqFamily
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val converted = com.example.util.UrduNameHelper.autoConvertToUrdu(name)
                                if (converted != null) {
                                    urduName = converted
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Cannot auto-convert this name. Please enter the Urdu name manually.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.testTag("student_urdu_auto_convert_btn")
                        ) {
                            Icon(Icons.Default.Translate, contentDescription = "Auto-convert to Urdu", tint = PrimaryBlue)
                        }
                    },
                    supportingText = {
                        if (urduName.isBlank() && name.isNotBlank() && com.example.util.UrduNameHelper.autoConvertToUrdu(name) == null) {
                            Text("Required for Urdu lists (auto-convert unavailable)", color = MaterialTheme.colorScheme.error)
                        } else {
                            Text("Used in Award Lists, Reward Lists & Monthly Urdu Reports")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("student_urdu_name_input")
                )
                OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("Father's Name *") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = rollNumber,
                        onValueChange = { rollNumber = it },
                        label = { Text("Unique Roll Number *") },
                        isError = isDuplicateRoll,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        rollNumber = RollNumberGenerator.generateNextRollNumber(
                            existingRolls = existingRolls,
                            prefix = activeSession?.rollPrefix ?: "",
                            startingNumber = activeSession?.startingRollNumber ?: 1001
                        )
                    }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Auto-generate roll number", tint = PrimaryBlue)
                    }
                }
                if (isDuplicateRoll) {
                    Text(
                        text = "Duplicate roll number! Choose a globally unique roll number.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Portal Username *") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = accessCode, onValueChange = { accessCode = it }, label = { Text("Initial Password / Access Code *") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = linkedEmail, onValueChange = { linkedEmail = it }, label = { Text("Student Google Email (Optional auto-link)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

                if (classes.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = classDropdownExpanded,
                        onExpandedChange = { classDropdownExpanded = !classDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = className,
                            onValueChange = { className = it },
                            label = { Text("Class *") },
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = classDropdownExpanded,
                            onDismissRequest = { classDropdownExpanded = false }
                        ) {
                            classes.forEach { cls ->
                                val label = cls.urduName.ifBlank { "${cls.name} ${cls.section}".trim() }
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        classId = cls.id
                                        className = label
                                        if (cls.level.isNotBlank()) level = cls.level
                                        classDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class Name *") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                }

                OutlinedTextField(value = level, onValueChange = { level = it }, label = { Text("Academic Level (Optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text("District / ضلع (Result Card)", fontFamily = urduAwareFontFamily("ضلع")) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = urduAwareFontFamily(district)),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = admissionDate, onValueChange = { admissionDate = it }, label = { Text("Admission Date (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Number") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Account Active", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            PrimaryBlueButton(
                text = "Save Student",
                onClick = {
                    val resolvedUrdu = urduName.trim().ifBlank {
                        com.example.util.UrduNameHelper.autoConvertToUrdu(name).orEmpty()
                    }
                    if (name.isBlank() || fatherName.isBlank() || rollNumber.isBlank() || username.isBlank() || className.isBlank()) {
                        Toast.makeText(context, "Please fill all required (*) fields.", Toast.LENGTH_SHORT).show()
                    } else if (resolvedUrdu.isBlank() && !com.example.util.UrduNameHelper.containsArabicScript(name)) {
                        Toast.makeText(context, "Please enter the Urdu Name (اردو نام) for Urdu lists.", Toast.LENGTH_LONG).show()
                    } else if (isDuplicateRoll) {
                        Toast.makeText(context, "Roll number must be unique.", Toast.LENGTH_SHORT).show()
                    } else {
                        val updated = (initial ?: Student()).copy(
                            name = name,
                            urduName = resolvedUrdu.ifBlank { name.trim() },
                            fatherName = fatherName,
                            rollNumber = rollNumber,
                            username = username,
                            linkedEmail = linkedEmail,
                            classId = classId,
                            className = className,
                            level = level,
                            district = district,
                            dateOfBirth = dob,
                            admissionDate = admissionDate,
                            contactNumber = contact,
                            address = address,
                            photoBase64 = photoBase64,
                            isActive = isActive
                        )
                        onSave(updated, accessCode, initial?.username ?: "")
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showCropDialog) {
        StudentPhotoCropDialog(
            imageUri = pendingCropUri,
            imageBase64 = if (pendingCropUri == null) photoBase64 else null,
            onDismiss = {
                showCropDialog = false
                pendingCropUri = null
            },
            onPhotoCropped = { cropped ->
                photoBase64 = cropped
                showCropDialog = false
                pendingCropUri = null
                Toast.makeText(context, "Student photo updated and cropped!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun AdminStudentAccountsScreen(
    viewModel: AdminViewModel,
    instituteName: String = "Jamiah Muhammadia Badaria",
    onOpenStudentIdCard: (String) -> Unit = {},
) {
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val claimsState by viewModel.accountClaimsState.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val docCategories by viewModel.documentCategoriesState.collectAsStateWithLifecycle()
    val docSettings by viewModel.documentSettingsState.collectAsStateWithLifecycle()
    val allDocumentsState by viewModel.studentDocumentsState.collectAsStateWithLifecycle()
    val portalSettingsState by viewModel.portalSettingsState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val feesState by viewModel.feesState.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val homeworkState by viewModel.homeworkRecordsState.collectAsStateWithLifecycle()
    val hwAssignmentsState by viewModel.homeworkAssignmentsState.collectAsStateWithLifecycle()
    val behaviourState by viewModel.behaviourRecordsState.collectAsStateWithLifecycle()
    val cleanlinessState by viewModel.cleanlinessRecordsState.collectAsStateWithLifecycle()
    val rewardScoringConfig by viewModel.rewardScoringConfigState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.documentUploadProgress.collectAsStateWithLifecycle()

    val claims = (claimsState as? UiState.Success)?.data.orEmpty()
    val classes = (classesState as? UiState.Success)?.data.orEmpty()
    val allDocuments = (allDocumentsState as? UiState.Success)?.data.orEmpty()
    val attendanceList = (attendanceState as? UiState.Success)?.data.orEmpty()
    val feesList = (feesState as? UiState.Success)?.data.orEmpty()
    val resultsList = (resultsState as? UiState.Success)?.data.orEmpty()
    val hwList = (homeworkState as? UiState.Success)?.data.orEmpty()
    val hwAssignmentsList = (hwAssignmentsState as? UiState.Success)?.data.orEmpty()
    val behList = (behaviourState as? UiState.Success)?.data.orEmpty()
    val clnList = (cleanlinessState as? UiState.Success)?.data.orEmpty()
    val portalSettings = (portalSettingsState as? UiState.Success)?.data
    val resolvedInstituteName = portalSettings?.instituteName.orEmpty().ifBlank { instituteName }
    val academicSession = portalSettings?.academicYear.orEmpty().ifBlank { "2026-2027" }

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var classFilter by remember { mutableStateOf("All Classes") }
    var credentialEditTarget by remember { mutableStateOf<Pair<Student, AccountClaim?>?>(null) }
    var docsTargetStudent by remember { mutableStateOf<Student?>(null) }
    var portalPreviewTarget by remember { mutableStateOf<Student?>(null) }
    var deleteTarget by remember { mutableStateOf<Student?>(null) }

    val availableClasses = remember(studentsState, classes) {
        val fromStudents = (studentsState as? UiState.Success)?.data.orEmpty()
            .map { it.className.trim() }
            .filter { it.isNotBlank() }
        val fromDefs = classes.map { it.name.trim() }.filter { it.isNotBlank() }
        listOf("All Classes") + (fromStudents + fromDefs).distinct().sorted()
    }

    StudentAccountsDashboardContent(
        studentsState = studentsState,
        claims = claims,
        docCategories = docCategories,
        mandatoryCategoryIds = docSettings.mandatoryCategoryIds,
        allDocuments = allDocuments,
        availableClasses = availableClasses,
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        statusFilter = statusFilter,
        onStatusFilterChange = { statusFilter = it },
        classFilter = classFilter,
        onClassFilterChange = { classFilter = it },
        onToggleActive = { student, active -> viewModel.toggleStudentActive(student, active) },
        onUnlinkDevice = { student -> viewModel.unlinkStudentDevice(student) },
        onOpenCredentials = { student, claim -> credentialEditTarget = student to claim },
        onOpenDocuments = { student -> docsTargetStudent = student },
        attendance = attendanceList,
        fees = feesList,
        results = resultsList,
        homeworkRecords = hwList,
        behaviourRecords = behList,
        cleanlinessRecords = clnList,
        scoringConfig = rewardScoringConfig,
        instituteName = resolvedInstituteName,
        onPreviewPortal = { student -> portalPreviewTarget = student },
        onDeleteStudent = { student -> deleteTarget = student },
    )

    portalPreviewTarget?.let { student ->
        val stuDocs = allDocuments.filter { it.studentId == student.id }
        val docSummary = StudentDocumentDefaults.computeChecklistSummary(
            studentId = student.id,
            allCategories = docCategories,
            mandatoryCategoryIds = docSettings.mandatoryCategoryIds,
            studentDocs = stuDocs,
        )
        val claim = claims.find { it.studentId == student.id }
        AdminStudentPortalPreviewDialog(
            student = student,
            accessCode = claim?.accessCode ?: "123456",
            instituteName = resolvedInstituteName,
            docCompletionPercent = docSummary.completionPercent,
            docCount = stuDocs.size,
            attendance = attendanceList,
            fees = feesList,
            results = resultsList,
            homeworkRecords = hwList,
            homeworkAssignments = hwAssignmentsList,
            behaviourRecords = behList,
            cleanlinessRecords = clnList,
            scoringConfig = rewardScoringConfig,
            onDismiss = { portalPreviewTarget = null },
            onOpenDocuments = {
                portalPreviewTarget = null
                docsTargetStudent = student
            },
            onOpenIdCard = {
                portalPreviewTarget = null
                onOpenStudentIdCard(student.id)
            },
            onEditCredentials = {
                portalPreviewTarget = null
                credentialEditTarget = student to claim
            }
        )
    }

    docsTargetStudent?.let { student ->
        StudentDocumentsProfileDialog(
            student = student,
            academicSession = academicSession,
            categories = docCategories,
            mandatoryCategoryIds = docSettings.mandatoryCategoryIds,
            studentDocuments = allDocuments.filter { it.studentId == student.id },
            isReadOnly = false,
            isBusy = feedback.isBusy,
            uploadProgress = uploadProgress,
            onClearUploadProgress = { viewModel.clearDocumentUploadProgress() },
            onDismiss = { docsTargetStudent = null },
            onUploadOrReplace = { cat, prepared, notes, allowStu, replacing ->
                viewModel.uploadOrReplaceStudentDocument(student, cat, academicSession, prepared, notes, allowStu, replacing)
            },
            onReviewDocument = { doc, st, notes, reason, allowStu ->
                viewModel.reviewStudentDocument(doc, st, notes, reason, allowStu)
            },
            onDeleteDocument = { doc -> viewModel.deleteStudentDocument(doc) },
            onLoadDocumentBytes = { doc -> viewModel.loadStudentDocumentBytes(doc) },
        )
    }

    credentialEditTarget?.let { (student, claim) ->
        StudentAccountCredentialDialog(
            student = student,
            initialAccessCode = claim?.accessCode ?: "123456",
            onDismiss = { credentialEditTarget = null },
            onSave = { updatedUsername, updatedCode, updatedEmail ->
                viewModel.saveStudent(
                    student = student.copy(
                        username = updatedUsername.trim(),
                        linkedEmail = updatedEmail.trim(),
                    ),
                    accessCode = updatedCode.trim(),
                    previousUsername = student.username,
                )
                credentialEditTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteStudentDialog(
            student = target,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deleteStudent(target)
                deleteTarget = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentAccountsDashboardContent(
    studentsState: UiState<List<Student>>,
    claims: List<AccountClaim>,
    docCategories: List<DocumentCategory>,
    mandatoryCategoryIds: List<String>,
    allDocuments: List<StudentDocument>,
    availableClasses: List<String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    statusFilter: String,
    onStatusFilterChange: (String) -> Unit,
    classFilter: String,
    onClassFilterChange: (String) -> Unit,
    onToggleActive: (Student, Boolean) -> Unit,
    onUnlinkDevice: (Student) -> Unit,
    onOpenCredentials: (Student, AccountClaim?) -> Unit,
    onOpenDocuments: (Student) -> Unit,
    attendance: List<AttendanceRecord> = emptyList(),
    fees: List<FeeRecord> = emptyList(),
    results: List<ExamResult> = emptyList(),
    homeworkRecords: List<DailyHomeworkRecord> = emptyList(),
    behaviourRecords: List<StudentBehaviourRecord> = emptyList(),
    cleanlinessRecords: List<StudentCleanlinessRecord> = emptyList(),
    scoringConfig: RewardScoringConfig = RewardScoringConfig(),
    instituteName: String = "Jamiah Muhammadia Badaria",
    onPreviewPortal: (Student) -> Unit = {},
    onDeleteStudent: (Student) -> Unit = {},
) {
    val context = LocalContext.current
    val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()
    var showBulkCopyConfirm by remember { mutableStateOf(false) }

    val summariesByStudentId = remember(allStudents, docCategories, mandatoryCategoryIds, allDocuments) {
        allStudents.associate { stu ->
            val stuDocs = allDocuments.filter { it.studentId == stu.id }
            stu.id to StudentDocumentDefaults.computeChecklistSummary(
                studentId = stu.id,
                allCategories = docCategories,
                mandatoryCategoryIds = mandatoryCategoryIds,
                studentDocs = stuDocs,
            )
        }
    }

    val portalSnapshotsByStudentId = remember(
        allStudents, attendance, fees, results, homeworkRecords, behaviourRecords, cleanlinessRecords, scoringConfig
    ) {
        allStudents.associate { stu ->
            stu.id to computeStudentPortalSnapshot(
                student = stu,
                attendance = attendance,
                fees = fees,
                results = results,
                homeworkRecords = homeworkRecords,
                behaviourRecords = behaviourRecords,
                cleanlinessRecords = cleanlinessRecords,
                scoringConfig = scoringConfig,
            )
        }
    }

    val totalCount = allStudents.size
    val activeCount = allStudents.count { it.isActive }
    val disabledCount = totalCount - activeCount
    val linkedCount = allStudents.count { it.studentUid.isNotBlank() }
    val emailLinkedCount = allStudents.count { it.linkedEmail.isNotBlank() }
    val incompleteDocsCount = allStudents.count { (summariesByStudentId[it.id]?.missingCount ?: 0) > 0 }

    val filteredStudents = remember(
        allStudents, searchQuery, statusFilter, classFilter, summariesByStudentId
    ) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        allStudents.filter { s ->
            val summary = summariesByStudentId[s.id]
            val matchesQuery = q.isBlank() ||
                s.name.lowercase(Locale.ROOT).contains(q) ||
                s.fatherName.lowercase(Locale.ROOT).contains(q) ||
                s.username.lowercase(Locale.ROOT).contains(q) ||
                s.rollNumber.lowercase(Locale.ROOT).contains(q) ||
                s.id.lowercase(Locale.ROOT).contains(q) ||
                s.className.lowercase(Locale.ROOT).contains(q) ||
                s.linkedEmail.lowercase(Locale.ROOT).contains(q)
            val matchesStatus = when (statusFilter) {
                "Active" -> s.isActive
                "Inactive" -> !s.isActive
                "Linked" -> s.studentUid.isNotBlank()
                "Unlinked" -> s.studentUid.isBlank()
                "Email Linked" -> s.linkedEmail.isNotBlank()
                "Incomplete Docs" -> (summary?.missingCount ?: 0) > 0 || (summary?.rejectedCount ?: 0) > 0
                else -> true
            }
            val matchesClass = classFilter == "All Classes" ||
                s.className.equals(classFilter, ignoreCase = true)
            matchesQuery && matchesStatus && matchesClass
        }
    }

    if (showBulkCopyConfirm) {
        val activeList = filteredStudents.filter { it.isActive }
        AlertDialog(
            onDismissRequest = { showBulkCopyConfirm = false },
            title = { Text("Copy Active Portal Logins") },
            text = {
                Text("Copy login credentials for ${activeList.size} active student portal(s) matching the current filter to your clipboard? Handle access codes carefully.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bulkText = buildString {
                            appendLine("$instituteName — Student Portal Logins")
                            appendLine("---------------------------------------")
                            activeList.forEach { stu ->
                                val code = claims.find { it.studentId == stu.id }?.accessCode?.takeIf { it.isNotBlank() } ?: "123456"
                                appendLine("Roll ${stu.rollNumber} | ${stu.name} | @${stu.username} | Code: $code")
                            }
                        }.trimEnd()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Active Student Portal Logins", bulkText))
                        Toast.makeText(context, "Copied ${activeList.size} active login(s)", Toast.LENGTH_SHORT).show()
                        showBulkCopyConfirm = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Copy List") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkCopyConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("student_accounts_dashboard"),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val maxW = maxWidth
            val columns = if (maxW >= 720.dp) 2 else 1

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 1100.dp)
                    .fillMaxSize()
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Banner Header
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = BlueSemantic.cyanTint),
                        border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_accounts_hero_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = BlueSemantic.cyanAccent,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ManageAccounts,
                                            contentDescription = "Student Accounts",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Student Portals & Accounts",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Preview portals, manage logins, share invites, device links, and document readiness.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (allStudents.any { it.isActive }) {
                                    IconButton(
                                        onClick = { showBulkCopyConfirm = true },
                                        modifier = Modifier.testTag("bulk_copy_active_logins_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy active student portal logins",
                                            tint = BlueSemantic.cyanAccent
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AccountKpiPill("Total", "$totalCount", BlueSemantic.cyanAccent)
                                AccountKpiPill("Active", "$activeCount", StatusPresent)
                                if (disabledCount > 0) {
                                    AccountKpiPill("Disabled", "$disabledCount", StatusAbsent)
                                }
                                AccountKpiPill("Device Linked", "$linkedCount", PrimaryBlue)
                                AccountKpiPill("Email Linked", "$emailLinkedCount", RoyalBlue)
                                AccountKpiPill(
                                    label = "Docs Pending",
                                    value = "$incompleteDocsCount",
                                    accent = if (incompleteDocsCount > 0) StatusWarning else StatusPresent
                                )
                            }
                        }
                    }
                }

                // Search & Filters
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BlueSearchBar(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholder = "Search name, roll #, permanent ID, @username or email...",
                            modifier = Modifier.testTag("student_accounts_search_bar")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "Active", "Inactive", "Linked", "Unlinked", "Email Linked", "Incomplete Docs").forEach { option ->
                                val selected = statusFilter == option
                                FilterChip(
                                    selected = selected,
                                    onClick = { onStatusFilterChange(option) },
                                    label = { Text(option, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("accounts_status_filter_${option.lowercase(Locale.ROOT).replace(" ", "_")}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BlueSemantic.cyanAccent,
                                        selectedLabelColor = Color.White,
                                    )
                                )
                            }
                        }

                        if (availableClasses.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableClasses.forEach { cls ->
                                    val selected = classFilter == cls
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onClassFilterChange(cls) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.School,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(cls) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Content Body
                when (studentsState) {
                    is UiState.Loading -> {
                        items(3) { idx ->
                            StudentAccountSkeletonCard(index = idx)
                        }
                    }
                    is UiState.Error -> {
                        item { ErrorNoticeCard(studentsState.message) }
                    }
                    is UiState.Success -> {
                        if (filteredStudents.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, BlueSemantic.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_accounts_empty_state")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = BlueSemantic.cyanTint,
                                            modifier = Modifier.size(56.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.ManageAccounts,
                                                    contentDescription = null,
                                                    tint = BlueSemantic.cyanAccent,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (allStudents.isEmpty()) "No Student Accounts Yet" else "No Matching Student Accounts",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (allStudents.isEmpty()) {
                                                "Add students in Student Management to automatically create portal accounts."
                                            } else {
                                                "Try clearing your search or status filter to view other accounts."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (searchQuery.isNotBlank() || statusFilter != "All" || classFilter != "All Classes") {
                                            OutlinedButton(
                                                onClick = {
                                                    onSearchQueryChange("")
                                                    onStatusFilterChange("All")
                                                    onClassFilterChange("All Classes")
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("student_accounts_clear_filters_btn")
                                            ) {
                                                Text("Clear Filters")
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val chunkedRows = filteredStudents.chunked(columns)
                            items(chunkedRows, key = { row -> row.first().id }) { rowStudents ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowStudents.forEach { student ->
                                        val claim = claims.find { it.studentId == student.id }
                                        val stuDocs = allDocuments.filter { it.studentId == student.id }
                                        val summary = summariesByStudentId[student.id]
                                            ?: StudentDocumentDefaults.computeChecklistSummary(
                                                studentId = student.id,
                                                allCategories = docCategories,
                                                mandatoryCategoryIds = mandatoryCategoryIds,
                                                studentDocs = stuDocs,
                                            )
                                        Box(modifier = Modifier.weight(1f)) {
                                            StudentAccountCard(
                                                student = student,
                                                claim = claim,
                                                docCategories = docCategories,
                                                mandatoryCategoryIds = mandatoryCategoryIds,
                                                studentDocs = stuDocs,
                                                docSummary = summary,
                                                portalSnapshot = portalSnapshotsByStudentId[student.id],
                                                instituteName = instituteName,
                                                onToggleActive = { active -> onToggleActive(student, active) },
                                                onUnlinkDevice = { onUnlinkDevice(student) },
                                                onEditCredentials = { onOpenCredentials(student, claim) },
                                                onOpenDocuments = { onOpenDocuments(student) },
                                                onPreviewPortal = { onPreviewPortal(student) },
                                                onDeleteStudent = { onDeleteStudent(student) },
                                            )
                                        }
                                    }
                                    if (rowStudents.size < columns) {
                                        repeat(columns - rowStudents.size) {
                                            Spacer(modifier = Modifier.weight(1f))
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
}

@Composable
private fun AccountKpiPill(
    label: String,
    value: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentAccountCard(
    student: Student,
    claim: AccountClaim?,
    docCategories: List<DocumentCategory>,
    mandatoryCategoryIds: List<String>,
    studentDocs: List<StudentDocument>,
    docSummary: StudentDocumentChecklistSummary,
    portalSnapshot: StudentPortalMetricsSummary? = null,
    instituteName: String = "Jamiah Muhammadia Badaria",
    onToggleActive: (Boolean) -> Unit,
    onUnlinkDevice: () -> Unit,
    onEditCredentials: () -> Unit,
    onOpenDocuments: () -> Unit,
    onPreviewPortal: () -> Unit = {},
    onDeleteStudent: () -> Unit = {},
) {
    val context = LocalContext.current
    var showAccessCode by remember(student.id) { mutableStateOf(false) }
    val rawAccessCode = claim?.accessCode?.takeIf { it.isNotBlank() } ?: "123456"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (student.isActive) BlueSemantic.cyanBorder else BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_account_card_${student.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Identity Header + Active Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    StudentAvatar(
                        name = student.name,
                        photoBase64 = student.photoBase64,
                        photoUrl = student.photoUrl,
                        size = 68.dp,
                        borderWidth = 2.dp,
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (student.isActive) StatusPresent else StatusAbsent,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                        modifier = Modifier.size(16.dp)
                    ) {}
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (student.fatherName.isNotBlank()) {
                        Text(
                            text = "S/O ${student.fatherName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusPill(
                            text = "Roll: ${student.rollNumber}",
                            containerColor = BlueSemantic.cyanTint,
                            contentColor = BlueSemantic.cyanAccent
                        )
                        if (student.className.isNotBlank()) {
                            StatusPill(
                                text = student.className,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Switch(
                        checked = student.isActive,
                        onCheckedChange = onToggleActive,
                        modifier = Modifier.testTag("account_active_switch_${student.id}")
                    )
                    Text(
                        text = if (student.isActive) "Active" else "Off",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (student.isActive) StatusPresent else StatusAbsent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 2. Credentials & Device Link Panel
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, BlueSemantic.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                tint = BlueSemantic.cyanAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "@${student.username}  •  ID: ${student.id.take(10)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill(
                            text = if (student.studentUid.isNotBlank()) "Device Linked" else "Not Linked",
                            containerColor = if (student.studentUid.isNotBlank()) StatusPresentBg else StatusLeaveBg,
                            contentColor = if (student.studentUid.isNotBlank()) StatusPresent else StatusLeave
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Code: ${if (showAccessCode) rawAccessCode else "••••••"}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("account_access_code_text_${student.id}")
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showAccessCode = !showAccessCode },
                                modifier = Modifier.testTag("account_toggle_code_btn_${student.id}")
                            ) {
                                Icon(
                                    imageVector = if (showAccessCode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showAccessCode) "Hide access code" else "Reveal access code",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            UniversalCopyIconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText(
                                            "Student Credentials",
                                            "Username: @${student.username}\nAccess Code: $rawAccessCode"
                                        )
                                    )
                                    Toast.makeText(context, "Copied credentials for ${student.name}", Toast.LENGTH_SHORT).show()
                                },
                                testTag = "account_copy_code_btn_${student.id}",
                                contentDescription = "Copy username and access code"
                            )
                        }
                    }

                    if (student.linkedEmail.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = student.linkedEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3. Document Readiness & Category Status Breakdown
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BlueSemantic.cyanTint.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UniversalDocumentProgressBar(
                        completionPercent = docSummary.completionPercent,
                        uploadedCount = studentDocs.size,
                        missingCount = docSummary.missingCount,
                    )

                    val highlightCats = remember(docCategories, mandatoryCategoryIds) {
                        val mandatory = docCategories.filter { it.id in mandatoryCategoryIds }
                        val source = if (mandatory.isNotEmpty()) mandatory else docCategories
                        source.take(6)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        highlightCats.forEach { cat ->
                            val docsInCat = studentDocs.filter { it.categoryId == cat.id }
                            val catStatus = when {
                                docsInCat.any { it.status == DocumentVerificationStatus.VERIFIED } -> DocumentVerificationStatus.VERIFIED
                                docsInCat.any { it.status == DocumentVerificationStatus.UPLOADED } -> DocumentVerificationStatus.UPLOADED
                                docsInCat.any { it.status == DocumentVerificationStatus.REJECTED } -> DocumentVerificationStatus.REJECTED
                                else -> DocumentVerificationStatus.MISSING
                            }
                            val (bg, fg) = when (catStatus) {
                                DocumentVerificationStatus.VERIFIED -> StatusPresentBg to StatusPresent
                                DocumentVerificationStatus.UPLOADED -> BlueSemantic.cyanTint to BlueSemantic.cyanAccent
                                DocumentVerificationStatus.REJECTED -> StatusAbsentBg to StatusAbsent
                                DocumentVerificationStatus.MISSING -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = bg,
                                border = BorderStroke(0.75.dp, fg.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = accountCategoryIcon(cat.id),
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = shortDocCategoryLabel(cat.name) +
                                            if (docsInCat.size > 1) " (${docsInCat.size})" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3b. Live Portal Health Strip (real records only)
            if (portalSnapshot != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, BlueSemantic.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PortalHealthMiniStat(
                            label = "Att.",
                            value = portalSnapshot.attendancePercent?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—",
                            accent = PrimaryBlue,
                            modifier = Modifier.weight(1f)
                        )
                        PortalHealthMiniStat(
                            label = "HW",
                            value = portalSnapshot.homeworkPercent?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—",
                            accent = Color(0xFF0D9488),
                            modifier = Modifier.weight(1f)
                        )
                        PortalHealthMiniStat(
                            label = "Results",
                            value = "${portalSnapshot.publishedResultsCount}",
                            accent = RoyalBlue,
                            modifier = Modifier.weight(1f)
                        )
                        PortalHealthMiniStat(
                            label = "Pending",
                            value = if (portalSnapshot.pendingFeeAmount > 0) "Rs ${portalSnapshot.pendingFeeAmount.toInt()}" else "Clear",
                            accent = if (portalSnapshot.pendingFeeAmount > 0) StatusWarning else StatusPresent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. Action Buttons Row (all >= 48.dp touch target)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UniversalActionButton(
                    text = "Preview Portal",
                    onClick = onPreviewPortal,
                    icon = Icons.Default.VerifiedUser,
                    isPrimary = true,
                    testTag = "account_preview_portal_btn_${student.id}"
                )

                UniversalActionButton(
                    text = "Credentials",
                    onClick = onEditCredentials,
                    icon = Icons.Default.Key,
                    isPrimary = false,
                    testTag = "account_credentials_btn_${student.id}"
                )

                UniversalActionButton(
                    text = "Documents",
                    onClick = onOpenDocuments,
                    icon = Icons.Default.FolderOpen,
                    isPrimary = false,
                    testTag = "account_documents_btn_${student.id}"
                )

                UniversalActionButton(
                    text = "Share Login",
                    onClick = { shareStudentPortalInvite(context, student, rawAccessCode, instituteName) },
                    icon = Icons.Default.Share,
                    isPrimary = false,
                    testTag = "account_share_login_btn_${student.id}"
                )

                if (student.studentUid.isNotBlank()) {
                    UniversalActionButton(
                        text = "Unlink",
                        onClick = onUnlinkDevice,
                        icon = Icons.Default.LinkOff,
                        isPrimary = false,
                        testTag = "account_unlink_btn_${student.id}"
                    )
                }

                OutlinedButton(
                    onClick = onDeleteStudent,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsent),
                    border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("account_delete_student_btn_${student.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete student ${student.name}",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Delete", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PortalHealthMiniStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

private fun accountCategoryIcon(categoryId: String): ImageVector = when (categoryId) {
    "student_photograph" -> Icons.Default.Face
    "student_b_form",
    "father_cnic",
    "mother_cnic" -> Icons.Default.Badge
    "prev_school_certificate",
    "prev_school_result",
    "character_certificate" -> Icons.Default.School
    else -> Icons.Default.Description
}

private fun shortDocCategoryLabel(name: String): String = when (name) {
    "Admission Form" -> "Admission"
    "Student B-Form" -> "B-Form"
    "Birth Certificate" -> "Birth Cert"
    "Father's CNIC" -> "Father CNIC"
    "Mother's CNIC" -> "Mother CNIC"
    "Student Photograph" -> "Photo"
    "Previous School Certificate" -> "School Cert"
    "Previous School Result Card" -> "Result Card"
    "Character Certificate" -> "Character"
    else -> name.take(14)
}

@Composable
private fun StudentAccountSkeletonCard(index: Int) {
    val transition = rememberInfiniteTransition(label = "account_skeleton_$index")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.border),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alpha)
            .testTag("student_account_skeleton_$index")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        }
    }
}

@Composable
private fun StudentAccountCredentialDialog(
    student: Student,
    initialAccessCode: String,
    onDismiss: () -> Unit,
    onSave: (username: String, accessCode: String, email: String) -> Unit,
) {
    val context = LocalContext.current
    var newUsername by remember(student.id) { mutableStateOf(student.username) }
    var newCode by remember(student.id) { mutableStateOf(initialAccessCode) }
    var newEmail by remember(student.id) { mutableStateOf(student.linkedEmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Credentials • ${student.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = newUsername,
                    onValueChange = { newUsername = it },
                    label = { Text("Username *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newCode,
                    onValueChange = { newCode = it },
                    label = { Text("Reset Password / Access Code *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newEmail,
                    onValueChange = { newEmail = it },
                    label = { Text("Authorized Google Email") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newUsername.isBlank() || newCode.isBlank()) {
                        Toast.makeText(context, "Username and access code are required.", Toast.LENGTH_SHORT).show()
                    } else {
                        onSave(newUsername, newCode, newEmail)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BlueSemantic.cyanAccent, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}


package com.example.ui.screens.admin

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AccountClaim
import com.example.data.model.ExamSession
import com.example.data.model.InstituteClass
import com.example.data.model.RollNumberGenerator
import com.example.data.model.RollNumberRecord
import com.example.data.model.Student
import com.example.ui.components.BlueSearchBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.OutlineBlueButton
import com.example.ui.components.PrimaryBlueButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.components.StudentPhotoCropDialog
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.ImageUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminStudentsScreen(
    viewModel: AdminViewModel,
    onOpenAccounts: () -> Unit,
) {
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val claimsState by viewModel.accountClaimsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.examSessionsState.collectAsStateWithLifecycle()
    val rollNumbersState by viewModel.rollNumbersState.collectAsStateWithLifecycle()

    val classes = (classesState as? UiState.Success)?.data.orEmpty()
    val claims = (claimsState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val rollNumbers = (rollNumbersState as? UiState.Success)?.data.orEmpty()
    val existingStudents = (studentsState as? UiState.Success)?.data.orEmpty()

    var searchQuery by remember { mutableStateOf("") }
    var classFilter by remember { mutableStateOf("All Classes") }
    var statusFilter by remember { mutableStateOf("All") }
    var isGridView by remember { mutableStateOf(true) }

    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var viewingStudent by remember { mutableStateOf<Student?>(null) }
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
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
                            text = "Accounts",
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
                        val filtered = state.data.filter { s ->
                            val matchesStatus = when (statusFilter) {
                                "Active" -> s.isActive
                                "Inactive" -> !s.isActive
                                else -> true
                            }
                            val q = searchQuery.trim().lowercase()
                            val matchesQuery = q.isBlank() ||
                                s.name.lowercase().contains(q) ||
                                s.rollNumber.lowercase().contains(q) ||
                                s.username.lowercase().contains(q) ||
                                s.className.lowercase().contains(q)
                            matchesStatus && matchesQuery
                        }

                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Students Found",
                                    subtitle = "Tap + to admit a new student and provision their portal account."
                                )
                            }
                        } else if (isGridView) {
                            val chunked = filtered.chunked(2)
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
                                    if (rowStudents.size == 1) {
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
            onDismiss = { showFormDialog = false },
            onSave = { updated, accessCode, prevUsername ->
                viewModel.saveStudent(updated, accessCode, prevUsername, activeSession?.id ?: "default_session")
                showFormDialog = false
            }
        )
    }

    viewingStudent?.let { student ->
        StudentDetailDialog(
            student = student,
            claim = claims.find { it.studentId == student.id },
            onDismiss = { viewingStudent = null },
            onEdit = {
                viewingStudent = null
                editingStudent = student
                showFormDialog = true
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Student Record") },
            text = { Text("Delete ${target.name} (Roll: ${target.rollNumber}) and revoke portal account @${target.username}?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteStudent(target)
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StudentGridCard(
    student: Student,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onView),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudentAvatar(
                    name = student.name,
                    photoBase64 = student.photoBase64,
                    photoUrl = student.photoUrl,
                    size = 50.dp
                )
                StatusPill(
                    text = if (student.isActive) "Active" else "Inactive",
                    containerColor = if (student.isActive) StatusPresentBg else StatusAbsentBg,
                    contentColor = if (student.isActive) StatusPresent else StatusAbsent
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("S/O ${student.fatherName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(
                "Roll: ${student.rollNumber} • ${student.className}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = BlueSemantic.divider)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "@${student.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    IconButton(onClick = onView, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Visibility, contentDescription = "View profile", tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit student", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete student", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentTableRow(
    student: Student,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    SectionCard {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().clickable(onClick = onView)) {
            val stacked = maxWidth < 460.dp
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudentAvatar(
                            name = student.name,
                            photoBase64 = student.photoBase64,
                            photoUrl = student.photoUrl,
                            size = 44.dp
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
                        Row {
                            IconButton(onClick = onView) {
                                Icon(Icons.Default.Visibility, contentDescription = "View", tint = PrimaryBlue)
                            }
                            IconButton(onClick = onEdit) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudentAvatar(
                        name = student.name,
                        photoBase64 = student.photoBase64,
                        photoUrl = student.photoUrl,
                        size = 46.dp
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
                    StatusPill(
                        text = if (student.isActive) "Active" else "Inactive",
                        containerColor = if (student.isActive) StatusPresentBg else StatusAbsentBg,
                        contentColor = if (student.isActive) StatusPresent else StatusAbsent
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onView) {
                        Icon(Icons.Default.Visibility, contentDescription = "View", tint = PrimaryBlue)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentDetailDialog(
    student: Student,
    claim: AccountClaim?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Student Profile • ${student.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StudentAvatar(name = student.name, photoBase64 = student.photoBase64, photoUrl = student.photoUrl, size = 64.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(student.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("S/O ${student.fatherName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        StatusPill(
                            text = if (student.isActive) "Active Portal Account" else "Deactivated",
                            containerColor = if (student.isActive) StatusPresentBg else StatusAbsentBg,
                            contentColor = if (student.isActive) StatusPresent else StatusAbsent
                        )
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
        },
        confirmButton = {
            PrimaryBlueButton(text = "Edit Student", onClick = onEdit)
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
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
    onDismiss: () -> Unit,
    onSave: (Student, String, String) -> Unit,
) {
    val context = LocalContext.current
    val existingRolls = remember(existingStudents, rollNumbers) {
        (existingStudents.map { it.rollNumber } + rollNumbers.map { it.rollNumber }).filter { it.isNotBlank() }
    }
    var name by remember { mutableStateOf(initial?.name ?: "") }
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
                    StudentAvatar(name = name.ifBlank { "S" }, photoBase64 = photoBase64, size = 56.dp)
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

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name *") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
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
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District / ضلع (Result Card)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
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
                    if (name.isBlank() || fatherName.isBlank() || rollNumber.isBlank() || username.isBlank() || className.isBlank()) {
                        Toast.makeText(context, "Please fill all required (*) fields.", Toast.LENGTH_SHORT).show()
                    } else if (isDuplicateRoll) {
                        Toast.makeText(context, "Roll number must be unique.", Toast.LENGTH_SHORT).show()
                    } else {
                        val updated = (initial ?: Student()).copy(
                            name = name,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminStudentAccountsScreen(viewModel: AdminViewModel) {
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val claimsState by viewModel.accountClaimsState.collectAsStateWithLifecycle()

    val claims = (claimsState as? UiState.Success)?.data.orEmpty()
    var query by remember { mutableStateOf("") }
    var credentialEditTarget by remember { mutableStateOf<Pair<Student, AccountClaim?>?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                BlueSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search account by name, username or roll #..."
                )
            }

            when (val state = studentsState) {
                is UiState.Loading -> item { LoadingCard("Loading accounts...") }
                is UiState.Error -> item { ErrorNoticeCard(state.message) }
                is UiState.Success -> {
                    val filtered = state.data.filter { s ->
                        val q = query.trim().lowercase()
                        q.isBlank() ||
                            s.name.lowercase().contains(q) ||
                            s.username.lowercase().contains(q) ||
                            s.rollNumber.lowercase().contains(q)
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Student Accounts",
                                subtitle = "Add students in Student Management to automatically generate their portal accounts."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { student ->
                            val claim = claims.find { it.studentId == student.id }
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Username: @${student.username}  •  Roll: ${student.rollNumber}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            "Access Code: ${claim?.accessCode ?: "••••••"}" +
                                                if (student.linkedEmail.isNotBlank()) " • ${student.linkedEmail}" else "",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = student.isActive,
                                        onCheckedChange = { active ->
                                            viewModel.toggleStudentActive(student, active)
                                        }
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusPill(
                                        text = if (student.studentUid.isNotBlank()) "Device Linked" else "Unlinked",
                                        containerColor = if (student.studentUid.isNotBlank()) StatusPresentBg else StatusLeaveBg,
                                        contentColor = if (student.studentUid.isNotBlank()) StatusPresent else StatusLeave
                                    )
                                    Spacer(Modifier.weight(1f))
                                    if (student.studentUid.isNotBlank()) {
                                        OutlineBlueButton(
                                            text = "Unlink",
                                            icon = Icons.Default.LinkOff,
                                            onClick = { viewModel.unlinkStudentDevice(student) }
                                        )
                                    }
                                    PrimaryBlueButton(
                                        text = "Credentials",
                                        onClick = { credentialEditTarget = student to claim }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    credentialEditTarget?.let { (student, claim) ->
        var newUsername by remember { mutableStateOf(student.username) }
        var newCode by remember { mutableStateOf(claim?.accessCode ?: "123456") }
        var newEmail by remember { mutableStateOf(student.linkedEmail) }

        AlertDialog(
            onDismissRequest = { credentialEditTarget = null },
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
                        label = { Text("Username") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newCode,
                        onValueChange = { newCode = it },
                        label = { Text("Reset Password / Access Code") },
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
                PrimaryBlueButton(
                    text = "Save Changes",
                    onClick = {
                        viewModel.saveStudent(
                            student = student.copy(username = newUsername, linkedEmail = newEmail),
                            accessCode = newCode,
                            previousUsername = student.username
                        )
                        credentialEditTarget = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { credentialEditTarget = null }) { Text("Cancel") }
            }
        )
    }
}

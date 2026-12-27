package com.example.ui.screens.admin

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.Announcement
import com.example.data.model.InstituteClass
import com.example.data.model.InstituteSettings
import com.example.data.model.Subject
import com.example.data.model.Teacher
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentPhotoCropDialog
import com.example.ui.components.UniversalDeleteIconButton
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.theme.urduAwareFontFamily
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.ImageUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTeachersClassesScreen(viewModel: AdminViewModel) {
    val teachers = (viewModel.teachersState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val classes = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val subjects = (viewModel.subjectsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()

    var subTab by remember { mutableIntStateOf(0) }
    var showTeacherEditor by remember { mutableStateOf(false) }
    var editingTeacher by remember { mutableStateOf<Teacher?>(null) }
    var showClassEditor by remember { mutableStateOf(false) }
    var editingClass by remember { mutableStateOf<InstituteClass?>(null) }
    var showSubjectEditor by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<Subject?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (subTab) {
                        0 -> {
                            editingTeacher = null
                            showTeacherEditor = true
                        }
                        1 -> {
                            editingClass = null
                            showClassEditor = true
                        }
                        else -> {
                            editingSubject = null
                            showSubjectEditor = true
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add item")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
                    .testTag("admin_teachers_classes_lazy_column"),
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "tc_tab_row") {
                    TabRow(selectedTabIndex = subTab) {
                        Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Teachers (${teachers.size})") })
                        Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Classes (${classes.size})") })
                        Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Subjects (${subjects.size})") })
                    }
                }

                when (subTab) {
                    0 -> {
                        if (teachers.isEmpty()) {
                            item {
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                    EmptyStateCard("No Teachers Added", "Tap + to add faculty members.")
                                }
                            }
                        } else {
                            items(teachers, key = { it.id }) { t ->
                                val thumb = remember(t.photoBase64) {
                                    if (t.photoBase64.isBlank()) null else ImageUtils.decodeBase64Scaled(t.photoBase64, 180)
                                }
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    SectionCard {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Strict Photo Rule: display photo ONLY when present
                                            if (thumb != null) {
                                                Image(
                                                    bitmap = thumb.asImageBitmap(),
                                                    contentDescription = "Teacher photo of ${t.name}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(CircleShape)
                                                )
                                                Spacer(Modifier.width(12.dp))
                                            } else if (t.photoUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = t.photoUrl,
                                                    contentDescription = "Teacher photo of ${t.name}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(CircleShape)
                                                )
                                                Spacer(Modifier.width(12.dp))
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(t.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, fill = false))
                                                    StatusPill(
                                                        text = if (t.isActive) "Active" else "Inactive",
                                                        containerColor = if (t.isActive) StatusPresentBg else StatusAbsentBg,
                                                        contentColor = if (t.isActive) StatusPresent else StatusAbsent
                                                    )
                                                }
                                                Text(
                                                    listOfNotNull(
                                                        t.qualification.takeIf { it.isNotBlank() },
                                                        t.subjectSpecialty.takeIf { it.isNotBlank() },
                                                        t.departmentName.takeIf { it.isNotBlank() }
                                                    ).joinToString(" • ").ifBlank { "Faculty Member" },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                val meta = listOfNotNull(
                                                    t.teacherCode.takeIf { it.isNotBlank() }?.let { "ID: $it" },
                                                    t.email.takeIf { it.isNotBlank() },
                                                    t.phone.takeIf { it.isNotBlank() },
                                                    "Classes: ${t.assignedClasses.size}"
                                                ).joinToString(" • ")
                                                if (meta.isNotBlank()) {
                                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingTeacher = t
                                                    showTeacherEditor = true
                                                },
                                                modifier = Modifier.testTag("edit_teacher_btn_${t.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit teacher")
                                            }
                                            UniversalDeleteIconButton(
                                                onClick = { viewModel.deleteTeacher(t) },
                                                testTag = "delete_teacher_btn_${t.id}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (classes.isEmpty()) {
                            item {
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                    EmptyStateCard("No Classes Created", "Tap + to add academic classes.")
                                }
                            }
                        } else {
                            items(classes, key = { it.id }) { c ->
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    SectionCard {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                val displayTitle = listOfNotNull(
                                                    c.urduName.takeIf { it.isNotBlank() },
                                                    "${c.name} ${c.section}".trim()
                                                ).distinct().joinToString(" • ")
                                                Text(displayTitle, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    listOfNotNull(
                                                        c.level.takeIf { it.isNotBlank() }?.let { "Level: $it" },
                                                        "Year: ${c.academicYear}",
                                                        "Teacher: ${c.teacherName.ifBlank { "Unassigned" }}"
                                                    ).joinToString(" • "),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingClass = c
                                                    showClassEditor = true
                                                },
                                                modifier = Modifier.testTag("edit_class_btn_${c.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit class")
                                            }
                                            UniversalDeleteIconButton(
                                                onClick = { viewModel.deleteClass(c) },
                                                testTag = "delete_class_btn_${c.id}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (subjects.isEmpty()) {
                            item {
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                    EmptyStateCard("No Subjects Added", "Tap + to add subjects for classes.")
                                }
                            }
                        } else {
                            items(subjects, key = { it.id }) { s ->
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    SectionCard {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                val title = if (s.urduName.isNotBlank() && s.urduName != s.name) {
                                                    "${s.urduName} • ${s.name}"
                                                } else s.name
                                                Text(title, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "Class: ${s.className} • Max: ${s.totalMarks.toInt()} • Pass: ${s.passingMarks.toInt()}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingSubject = s
                                                    showSubjectEditor = true
                                                },
                                                modifier = Modifier.testTag("edit_subject_btn_${s.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit subject")
                                            }
                                            UniversalDeleteIconButton(
                                                onClick = { viewModel.deleteSubject(s) },
                                                testTag = "delete_subject_btn_${s.id}"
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

    if (showTeacherEditor) {
        TeacherEditorDialog(
            initial = editingTeacher,
            classes = classes,
            onDismiss = {
                showTeacherEditor = false
                editingTeacher = null
            },
            onSave = { saved ->
                viewModel.saveTeacher(saved)
                showTeacherEditor = false
                editingTeacher = null
            }
        )
    }

    if (showClassEditor) {
        val initialCls = editingClass
        var name by remember(initialCls) { mutableStateOf(initialCls?.name.orEmpty()) }
        var urduName by remember(initialCls) { mutableStateOf(initialCls?.urduName.orEmpty()) }
        var level by remember(initialCls) { mutableStateOf(initialCls?.level.orEmpty()) }
        var section by remember(initialCls) { mutableStateOf(initialCls?.section.orEmpty()) }
        var teacherName by remember(initialCls) { mutableStateOf(initialCls?.teacherName.orEmpty()) }
        var year by remember(initialCls) { mutableStateOf(initialCls?.academicYear ?: "2026-2027") }
        AlertDialog(
            onDismissRequest = {
                showClassEditor = false
                editingClass = null
            },
            title = { Text(if (initialCls == null) "Add Class / Academic Level" else "Edit Class / Academic Level") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Class Name * (e.g. Dars-e-Nizami)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = urduName,
                        onValueChange = { urduName = it },
                        label = { Text("Urdu Name (e.g. درس نظامی)", fontFamily = UrduNastaliqFamily) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = urduAwareFontFamily(urduName, UrduNastaliqFamily)),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = level,
                        onValueChange = { level = it },
                        label = { Text("Academic Level (e.g. عامہ / خاصہ)", fontFamily = UrduNastaliqFamily) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = urduAwareFontFamily(level)),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section (e.g. A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = teacherName, onValueChange = { teacherName = it }, label = { Text("Class Teacher Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Academic Year *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveClass(
                            (initialCls ?: InstituteClass()).copy(
                                name = name.trim(),
                                urduName = urduName.ifBlank { name }.trim(),
                                level = level.trim(),
                                section = section.trim(),
                                teacherName = teacherName.trim(),
                                academicYear = year.trim().ifBlank { "2026-2027" }
                            )
                        )
                        showClassEditor = false
                        editingClass = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showClassEditor = false
                    editingClass = null
                }) { Text("Cancel") }
            }
        )
    }

    if (showSubjectEditor) {
        val initialSub = editingSubject
        var name by remember(initialSub) { mutableStateOf(initialSub?.name.orEmpty()) }
        var urduName by remember(initialSub) { mutableStateOf(initialSub?.urduName.orEmpty()) }
        var className by remember(initialSub) { mutableStateOf(initialSub?.className ?: classes.firstOrNull()?.name.orEmpty()) }
        var totalStr by remember(initialSub) { mutableStateOf(initialSub?.totalMarks?.toInt()?.toString() ?: "100") }
        var passStr by remember(initialSub) { mutableStateOf(initialSub?.passingMarks?.toInt()?.toString() ?: "40") }
        var orderStr by remember(initialSub) { mutableStateOf(initialSub?.displayOrder?.toString() ?: (subjects.size + 1).toString()) }
        AlertDialog(
            onDismissRequest = {
                showSubjectEditor = false
                editingSubject = null
            },
            title = { Text(if (initialSub == null) "Add Subject" else "Edit Subject") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = urduName, onValueChange = { urduName = it }, label = { Text("Urdu Subject Title (for Result Card)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = totalStr, onValueChange = { totalStr = it }, label = { Text("Total Marks") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = passStr, onValueChange = { passStr = it }, label = { Text("Passing Marks") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = orderStr, onValueChange = { orderStr = it }, label = { Text("Display Order") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && className.isNotBlank()) {
                        val clsId = classes.find {
                            it.name.equals(className, ignoreCase = true) ||
                                it.urduName.equals(className, ignoreCase = true)
                        }?.id ?: initialSub?.classId ?: "general"
                        viewModel.saveSubject(
                            (initialSub ?: Subject()).copy(
                                name = name.trim(),
                                urduName = urduName.ifBlank { name }.trim(),
                                classId = clsId,
                                className = className.trim(),
                                totalMarks = totalStr.toDoubleOrNull() ?: 100.0,
                                passingMarks = passStr.toDoubleOrNull() ?: 40.0,
                                displayOrder = orderStr.toIntOrNull() ?: (subjects.size + 1)
                            )
                        )
                        showSubjectEditor = false
                        editingSubject = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSubjectEditor = false
                    editingSubject = null
                }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherEditorDialog(
    initial: Teacher?,
    classes: List<InstituteClass>,
    onDismiss: () -> Unit,
    onSave: (Teacher) -> Unit,
) {
    val context = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var qual by remember(initial) { mutableStateOf(initial?.qualification.orEmpty()) }
    var spec by remember(initial) { mutableStateOf(initial?.subjectSpecialty.orEmpty()) }
    var phone by remember(initial) { mutableStateOf(initial?.phone.orEmpty()) }
    var email by remember(initial) { mutableStateOf(initial?.email.orEmpty()) }
    var teacherCode by remember(initial) { mutableStateOf(initial?.teacherCode.orEmpty()) }
    var deptName by remember(initial) { mutableStateOf(initial?.departmentName.orEmpty()) }
    var joiningDate by remember(initial) { mutableStateOf(initial?.joiningDate.orEmpty()) }
    var status by remember(initial) { mutableStateOf(initial?.employmentStatus?.ifBlank { "Active" } ?: "Active") }
    var responsibilities by remember(initial) { mutableStateOf(initial?.responsibilities.orEmpty()) }
    var isActive by remember(initial) { mutableStateOf(initial?.isActive ?: true) }
    var selectedClassIds by remember(initial) { mutableStateOf(initial?.assignedClasses?.toSet() ?: emptySet()) }
    var hifzEnabled by remember(initial) {
        mutableStateOf(initial?.allowedPermissions?.any { it.equals("HIFZ", true) } == true)
    }
    var photoBase64 by remember(initial) { mutableStateOf(initial?.photoBase64.orEmpty()) }
    var photoUrl by remember(initial) { mutableStateOf(initial?.photoUrl.orEmpty()) }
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

    val decodedPreview = remember(photoBase64) {
        if (photoBase64.isBlank()) null else ImageUtils.decodeBase64Scaled(photoBase64, 220)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Teacher" else "Edit Teacher") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Optional Teacher Photo (strictly only displayed when present)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (decodedPreview != null) {
                        Image(
                            bitmap = decodedPreview.asImageBitmap(),
                            contentDescription = "Teacher photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(CircleShape)
                        )
                    } else if (photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Teacher photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(CircleShape)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("teacher_pick_photo_btn")
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (photoBase64.isBlank() && photoUrl.isBlank()) "Pick Photo" else "Change Photo")
                    }
                    if (photoBase64.isNotBlank()) {
                        IconButton(onClick = {
                            pendingCropUri = null
                            showCropDialog = true
                        }) {
                            Icon(Icons.Default.Crop, contentDescription = "Crop teacher photo")
                        }
                    }
                    if (photoBase64.isNotBlank() || photoUrl.isNotBlank()) {
                        TextButton(onClick = {
                            photoBase64 = ""
                            photoUrl = ""
                        }) {
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("teacher_name_input"))
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Google Sign-In Email (for Teacher Portal)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("teacher_email_input"))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = qual, onValueChange = { qual = it }, label = { Text("Qualification") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("Subject Specialty") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = teacherCode, onValueChange = { teacherCode = it }, label = { Text("Teacher ID") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = joiningDate, onValueChange = { joiningDate = it }, label = { Text("Joining Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = deptName, onValueChange = { deptName = it }, label = { Text("Department (e.g. Academic / Hifz)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Employment Status") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = responsibilities, onValueChange = { responsibilities = it }, label = { Text("Responsibilities") }, modifier = Modifier.fillMaxWidth())

                if (classes.isNotEmpty()) {
                    Text("Assigned Classes (${selectedClassIds.size})", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        classes.forEach { cls ->
                            val clsKey = cls.id.ifBlank { cls.name }
                            val selected = selectedClassIds.any { it.equals(clsKey, true) || it.equals(cls.name, true) }
                            val label = "${cls.name} ${cls.section}".trim()
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedClassIds = if (selected) {
                                        selectedClassIds.filterNot { it.equals(clsKey, true) || it.equals(cls.name, true) }.toSet()
                                    } else {
                                        selectedClassIds + clsKey
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Hifz Lesson Module")
                    Switch(checked = hifzEnabled, onCheckedChange = { hifzEnabled = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Account Active")
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        Toast.makeText(context, "Teacher name is required.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val perms = initial?.allowedPermissions?.filterNot { it.equals("HIFZ", true) }.orEmpty().let { base ->
                        if (hifzEnabled) base + "HIFZ" else base
                    }
                    onSave(
                        (initial ?: Teacher()).copy(
                            name = name.trim(),
                            qualification = qual.trim(),
                            subjectSpecialty = spec.trim(),
                            phone = phone.trim(),
                            email = email.trim().lowercase(),
                            teacherCode = teacherCode.trim(),
                            departmentName = deptName.trim(),
                            joiningDate = joiningDate.trim(),
                            employmentStatus = status.trim().ifBlank { if (isActive) "Active" else "Inactive" },
                            responsibilities = responsibilities.trim(),
                            photoBase64 = photoBase64,
                            photoUrl = photoUrl,
                            assignedClasses = selectedClassIds.toList(),
                            allowedPermissions = perms,
                            isActive = isActive
                        )
                    )
                },
                modifier = Modifier.testTag("save_teacher_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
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
                Toast.makeText(context, "Teacher photo updated!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun AdminAnnouncementsScreen(viewModel: AdminViewModel) {
    val announcements = (viewModel.announcementsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Post announcement")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (announcements.isEmpty()) {
                    item {
                        EmptyStateCard("No Announcements Posted", "Tap + to broadcast an announcement to all student portals.")
                    }
                } else {
                    items(announcements, key = { it.id }) { ann ->
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ann.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                StatusPill(
                                    text = ann.priority,
                                    containerColor = if (ann.priority == "Important") StatusAbsentBg else StatusPresentBg,
                                    contentColor = if (ann.priority == "Important") StatusAbsent else StatusPresent
                                )
                                IconButton(onClick = { viewModel.deleteAnnouncement(ann) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(ann.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf("") }
        var important by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Announcement") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Message *") }, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mark as Important")
                        Switch(checked = important, onCheckedChange = { important = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && msg.isNotBlank()) {
                        viewModel.saveAnnouncement(
                            Announcement(
                                title = title,
                                message = msg,
                                priority = if (important) "Important" else "Normal"
                            )
                        )
                        showCreate = false
                    }
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminInstituteSettingsScreen(
    viewModel: AdminViewModel,
    muhtamimControls: List<com.example.data.model.MuhtamimAccessConfig> = emptyList(),
    onSaveMuhtamimConfig: ((com.example.data.model.MuhtamimAccessConfig, com.example.data.model.MuhtamimAccessConfig?) -> Unit)? = null,
    onOpenPortalBuilder: (() -> Unit)? = null,
    onOpenBackups: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val settingsState by viewModel.portalSettingsState.collectAsStateWithLifecycle()
    val remote = (settingsState as? UiState.Success)?.data ?: InstituteSettings()

    var instituteName by remember { mutableStateOf(remote.instituteName) }
    var tagline by remember { mutableStateOf(remote.tagline) }
    var address by remember { mutableStateOf(remote.address) }
    var phone by remember { mutableStateOf(remote.phone) }
    var email by remember { mutableStateOf(remote.email) }
    var academicYear by remember { mutableStateOf(remote.academicYear) }
    var isPortalOpen by remember { mutableStateOf(remote.isResultPortalOpen) }
    var closedMsg by remember { mutableStateOf(remote.portalClosedMessage) }

    LaunchedEffect(remote) {
        instituteName = remote.instituteName
        tagline = remote.tagline
        address = remote.address
        phone = remote.phone
        email = remote.email
        academicYear = remote.academicYear
        isPortalOpen = remote.isResultPortalOpen
        closedMsg = remote.portalClosedMessage
    }

    val themeController = LocalThemeController.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp)
                .testTag("admin_settings_scroll_column"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionCard(title = "App Appearance (Light / Dark Mode)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (themeController.isDarkTheme) "Dark Mode Active" else "Light Mode Active",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Saved automatically across app restarts",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = themeController.isDarkTheme,
                        onCheckedChange = { themeController.onToggleTheme() },
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = themeController.themeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { themeController.onSelectThemeMode(mode) },
                            label = { Text(mode.displayName) },
                            leadingIcon = if (mode == AppThemeMode.DARK) {
                                { Icon(Icons.Default.DarkMode, contentDescription = null) }
                            } else if (mode == AppThemeMode.LIGHT) {
                                { Icon(Icons.Default.LightMode, contentDescription = null) }
                            } else null,
                            modifier = Modifier.testTag("settings_theme_${mode.storageValue}")
                        )
                    }
                }
            }

            SectionCard(title = "Public Online Result Portal Control") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Online Result Portal", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (isPortalOpen) "Public Roll Number search is OPEN" else "Public Roll Number search is CLOSED",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isPortalOpen) StatusPresent else StatusAbsent
                        )
                    }
                    Switch(
                        checked = isPortalOpen,
                        onCheckedChange = { isPortalOpen = it },
                        modifier = Modifier.testTag("settings_portal_switch")
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = closedMsg,
                    onValueChange = { closedMsg = it },
                    label = { Text("Message shown when portal is closed") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SectionCard(title = "Institute Profile") {
                OutlinedTextField(value = instituteName, onValueChange = { instituteName = it }, label = { Text("Institute Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = academicYear, onValueChange = { academicYear = it }, label = { Text("Academic Year") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
            }

            Button(
                onClick = {
                    if (instituteName.isBlank()) {
                        Toast.makeText(context, "Institute name cannot be empty.", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.saveInstituteSettings(
                            InstituteSettings(
                                id = "portal",
                                instituteName = instituteName,
                                tagline = tagline,
                                address = address,
                                phone = phone,
                                email = email,
                                academicYear = academicYear,
                                isResultPortalOpen = isPortalOpen,
                                portalClosedMessage = closedMsg
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_settings_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Institute Settings")
            }

            if (onOpenPortalBuilder != null || onOpenBackups != null) {
                SectionCard(title = "V26 Institutional Controls") {
                    if (onOpenPortalBuilder != null) {
                        Button(
                            onClick = onOpenPortalBuilder,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_portal_builder_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Open Dynamic Management Portal Builder")
                        }
                    }
                    if (onOpenBackups != null) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onOpenBackups,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_backups_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Open Backups, Recovery & Delivery Logs")
                        }
                    }
                }
            }

            if (onSaveMuhtamimConfig != null) {
                var muhEmail by remember { mutableStateOf(muhtamimControls.firstOrNull()?.email.orEmpty()) }
                var muhName by remember { mutableStateOf(muhtamimControls.firstOrNull()?.displayName ?: "Muhtamim") }
                var muhResp by remember { mutableStateOf(muhtamimControls.firstOrNull()?.responsibilities ?: "Executive institutional leadership.") }
                var muhEnabled by remember { mutableStateOf(muhtamimControls.firstOrNull()?.isEnabled ?: true) }
                var muhSuspended by remember { mutableStateOf(muhtamimControls.firstOrNull()?.isSuspended ?: false) }

                SectionCard(title = "Muhtamim Portal Access Control (Admin Only)") {
                    Text(
                        text = "Configure, suspend, restore, or assign responsibilities for the Head of Madrasah / Muhtamim Portal. These controls are visible exclusively inside Admin Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = muhName, onValueChange = { muhName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = muhEmail, onValueChange = { muhEmail = it }, label = { Text("Muhtamim Google Email") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("settings_muhtamim_email"))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = muhResp, onValueChange = { muhResp = it }, label = { Text("Assigned Responsibilities") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Portal Enabled")
                        Switch(checked = muhEnabled, onCheckedChange = { muhEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Suspend Access Immediately")
                        Switch(checked = muhSuspended, onCheckedChange = { muhSuspended = it })
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (muhEmail.isBlank()) {
                                Toast.makeText(context, "Enter Muhtamim email first.", Toast.LENGTH_SHORT).show()
                            } else {
                                val existing = muhtamimControls.firstOrNull { it.email.equals(muhEmail.trim(), true) }
                                onSaveMuhtamimConfig(
                                    com.example.data.model.MuhtamimAccessConfig(
                                        id = existing?.id.orEmpty(),
                                        email = muhEmail.trim().lowercase(),
                                        displayName = muhName.trim().ifBlank { "Muhtamim" },
                                        isEnabled = muhEnabled,
                                        isSuspended = muhSuspended,
                                        responsibilities = muhResp.trim(),
                                        enabledModules = existing?.enabledModules ?: com.example.data.model.MuhtamimAccessConfig.defaultModules()
                                    ),
                                    existing
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_muhtamim_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Muhtamim Access Control")
                    }
                }
            }
        }
    }
}

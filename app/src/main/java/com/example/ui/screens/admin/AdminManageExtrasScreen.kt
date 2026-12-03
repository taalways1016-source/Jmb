package com.example.ui.screens.admin

import android.widget.Toast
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Announcement
import com.example.data.model.InstituteClass
import com.example.data.model.InstituteSettings
import com.example.data.model.Subject
import com.example.data.model.Teacher
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun AdminTeachersClassesScreen(viewModel: AdminViewModel) {
    val teachers = (viewModel.teachersState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val classes = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val subjects = (viewModel.subjectsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()

    var subTab by remember { mutableIntStateOf(0) }
    var showAddTeacher by remember { mutableStateOf(false) }
    var showAddClass by remember { mutableStateOf(false) }
    var showAddSubject by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (subTab) {
                        0 -> showAddTeacher = true
                        1 -> showAddClass = true
                        else -> showAddSubject = true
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
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    SectionCard {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(t.name, style = MaterialTheme.typography.titleMedium)
                                                Text("${t.qualification} • ${t.subjectSpecialty}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                if (t.phone.isNotBlank()) Text(t.phone, style = MaterialTheme.typography.labelSmall)
                                            }
                                            IconButton(onClick = { viewModel.deleteTeacher(t) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete teacher", tint = MaterialTheme.colorScheme.error)
                                            }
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
                                            IconButton(onClick = { viewModel.deleteClass(c) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete class", tint = MaterialTheme.colorScheme.error)
                                            }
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
                                            IconButton(onClick = { viewModel.deleteSubject(s) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete subject", tint = MaterialTheme.colorScheme.error)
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

    if (showAddTeacher) {
        var name by remember { mutableStateOf("") }
        var qual by remember { mutableStateOf("") }
        var spec by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTeacher = false },
            title = { Text("Add Teacher") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = qual, onValueChange = { qual = it }, label = { Text("Qualification") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("Subject Specialty") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveTeacher(Teacher(name = name, qualification = qual, subjectSpecialty = spec, phone = phone, email = email))
                        showAddTeacher = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddTeacher = false }) { Text("Cancel") } }
        )
    }

    if (showAddClass) {
        var name by remember { mutableStateOf("") }
        var urduName by remember { mutableStateOf("") }
        var level by remember { mutableStateOf("") }
        var section by remember { mutableStateOf("") }
        var teacherName by remember { mutableStateOf("") }
        var year by remember { mutableStateOf("2026-2027") }
        AlertDialog(
            onDismissRequest = { showAddClass = false },
            title = { Text("Add Class / Academic Level") },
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
                    OutlinedTextField(value = urduName, onValueChange = { urduName = it }, label = { Text("Urdu Name (e.g. درس نظامی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = level, onValueChange = { level = it }, label = { Text("Academic Level (e.g. عامہ / خاصہ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section (e.g. A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = teacherName, onValueChange = { teacherName = it }, label = { Text("Class Teacher Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Academic Year *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveClass(
                            InstituteClass(
                                name = name,
                                urduName = urduName.ifBlank { name },
                                level = level,
                                section = section,
                                teacherName = teacherName,
                                academicYear = year
                            )
                        )
                        showAddClass = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddClass = false }) { Text("Cancel") } }
        )
    }

    if (showAddSubject) {
        var name by remember { mutableStateOf("") }
        var urduName by remember { mutableStateOf("") }
        var className by remember { mutableStateOf(classes.firstOrNull()?.name ?: "") }
        var totalStr by remember { mutableStateOf("100") }
        var passStr by remember { mutableStateOf("40") }
        var orderStr by remember { mutableStateOf((subjects.size + 1).toString()) }
        AlertDialog(
            onDismissRequest = { showAddSubject = false },
            title = { Text("Add Subject") },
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
                        }?.id ?: "general"
                        viewModel.saveSubject(
                            Subject(
                                name = name,
                                urduName = urduName.ifBlank { name },
                                classId = clsId,
                                className = className,
                                totalMarks = totalStr.toDoubleOrNull() ?: 100.0,
                                passingMarks = passStr.toDoubleOrNull() ?: 40.0,
                                displayOrder = orderStr.toIntOrNull() ?: (subjects.size + 1)
                            )
                        )
                        showAddSubject = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddSubject = false }) { Text("Cancel") } }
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
fun AdminInstituteSettingsScreen(viewModel: AdminViewModel) {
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
        }
    }
}

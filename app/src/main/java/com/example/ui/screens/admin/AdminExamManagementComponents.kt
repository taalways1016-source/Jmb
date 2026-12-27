package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ExamSession
import com.example.data.model.ExamSubjectConfig
import com.example.data.model.Examination
import com.example.data.model.GradingBand
import com.example.data.model.GradingConfig
import com.example.data.model.InstituteClass
import com.example.data.model.RollNumberGenerator
import com.example.data.model.RollNumberRecord
import com.example.data.model.Student
import com.example.data.model.Subject
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UniversalDeleteIconButton
import com.example.ui.components.UniversalEditIconButton
import com.example.ui.components.formatAmount
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.theme.urduAwareFontFamily
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminExamSessionsTab(
    sessionsState: UiState<List<ExamSession>>,
    rollNumbers: List<RollNumberRecord>,
    students: List<Student>,
    gradingConfig: GradingConfig,
    onCreateSession: () -> Unit,
    onEditSession: (ExamSession) -> Unit,
    onDeleteSession: (ExamSession) -> Unit,
    onOpenGradingRules: () -> Unit,
    onQuickAddStudent: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_exam_sessions_lazy_column"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "session_actions") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenGradingRules,
                    modifier = Modifier.testTag("open_grading_rules_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Grading Rules", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onQuickAddStudent,
                    modifier = Modifier.testTag("quick_add_exam_student_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Student", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item(key = "grading_policy_summary") {
            SectionCard {
                Text("Active Grading Policy", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = gradingConfig.bands.joinToString("  •  ") {
                        "${it.grade} ≥ ${it.minPercentage.toInt()}% (${it.urduDivision})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (gradingConfig.requireAllSubjectsPassed) {
                        "Pass rule: Must pass all subjects + overall pass %"
                    } else {
                        "Pass rule: Overall % only"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        when (sessionsState) {
            is UiState.Loading -> item(key = "sessions_loading") {
                LoadingCard("Loading examination sessions...")
            }
            is UiState.Error -> item(key = "sessions_error") {
                ErrorNoticeCard(sessionsState.message)
            }
            is UiState.Success -> {
                val sessions = sessionsState.data
                if (sessions.isEmpty()) {
                    item(key = "sessions_empty") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EmptyStateCard(
                                title = "No Examination Sessions",
                                subtitle = "Create a session (e.g. سالانہ امتحان 2026) to manage globally unique roll numbers and exams."
                            )
                            Button(onClick = onCreateSession, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Create Exam Session")
                            }
                        }
                    }
                } else {
                    items(sessions, key = { it.id }) { session ->
                        val sessionRollCount = rollNumbers.count { it.sessionId == session.id }
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.urduTitle.ifBlank { session.name },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${session.name} • Year ${session.academicYear}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Prefix: ${session.rollPrefix.ifBlank { "Numeric" }} • Start: ${session.startingRollNumber} • Tracked Rolls: ${maxOf(sessionRollCount, students.size)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                StatusPill(
                                    text = if (session.isActive) "Active" else "Closed",
                                    containerColor = if (session.isActive) StatusPresentBg else StatusLeaveBg,
                                    contentColor = if (session.isActive) StatusPresent else StatusLeave
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                UniversalEditIconButton(
                                    onClick = { onEditSession(session) },
                                    testTag = "edit_session_btn_${session.id}"
                                )
                                UniversalDeleteIconButton(
                                    onClick = { onDeleteSession(session) },
                                    testTag = "delete_session_btn_${session.id}"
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
internal fun CreateEditSessionDialog(
    initial: ExamSession?,
    onDismiss: () -> Unit,
    onSave: (ExamSession) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var urduTitle by remember { mutableStateOf(initial?.urduTitle ?: "") }
    var academicYear by remember { mutableStateOf(initial?.academicYear ?: "2026-2027") }
    var rollPrefix by remember { mutableStateOf(initial?.rollPrefix ?: "JMB") }
    var startingRoll by remember { mutableStateOf((initial?.startingRollNumber ?: 1001).toString()) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Examination Session" else "Edit Session") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Session Name * (e.g. Annual Exam 2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = urduTitle,
                    onValueChange = { urduTitle = it },
                    label = { Text("Urdu Title (e.g. سالانہ امتحان 2026)", fontFamily = UrduNastaliqFamily) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = urduAwareFontFamily(urduTitle, UrduNastaliqFamily)),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("Academic Year *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rollPrefix,
                        onValueChange = { rollPrefix = it },
                        label = { Text("Roll Prefix") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startingRoll,
                        onValueChange = { startingRoll = it },
                        label = { Text("Start #") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Session Active")
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank() || academicYear.isBlank()) {
                    Toast.makeText(context, "Enter session name and academic year.", Toast.LENGTH_SHORT).show()
                } else {
                    onSave(
                        (initial ?: ExamSession()).copy(
                            name = name.trim(),
                            urduTitle = urduTitle.trim().ifBlank { name.trim() },
                            academicYear = academicYear.trim(),
                            rollPrefix = rollPrefix.trim(),
                            startingRollNumber = startingRoll.toIntOrNull()?.coerceAtLeast(1) ?: 1001,
                            isActive = isActive
                        )
                    )
                }
            }) { Text("Save Session") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun GradingRulesDialog(
    initial: GradingConfig,
    onDismiss: () -> Unit,
    onSave: (GradingConfig) -> Unit,
) {
    val context = LocalContext.current
    var requireAllPassed by remember { mutableStateOf(initial.requireAllSubjectsPassed) }
    val bands = remember {
        mutableStateListOf<GradingBand>().apply {
            addAll(initial.bands.ifEmpty { GradingConfig.defaultBands() })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurable Grading Rules") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Require passing every subject",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = requireAllPassed, onCheckedChange = { requireAllPassed = it })
                }

                bands.forEachIndexed { idx, band ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = band.grade,
                            onValueChange = { bands[idx] = band.copy(grade = it) },
                            label = { Text("Grade") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                        OutlinedTextField(
                            value = band.minPercentage.toInt().toString(),
                            onValueChange = { v ->
                                bands[idx] = band.copy(minPercentage = v.toDoubleOrNull() ?: 0.0)
                            },
                            label = { Text("Min %") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = band.urduDivision,
                            onValueChange = { bands[idx] = band.copy(urduDivision = it) },
                            label = { Text("درجہ", fontFamily = UrduNastaliqFamily) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = urduAwareFontFamily(band.urduDivision, UrduNastaliqFamily)),
                            singleLine = true,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (bands.isEmpty()) {
                    Toast.makeText(context, "Keep at least one grading band.", Toast.LENGTH_SHORT).show()
                } else {
                    onSave(
                        initial.copy(
                            requireAllSubjectsPassed = requireAllPassed,
                            bands = bands.sortedByDescending { it.minPercentage }
                        )
                    )
                }
            }) { Text("Save Rules") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateEditExamDialog(
    initial: Examination?,
    sessions: List<ExamSession>,
    classes: List<InstituteClass>,
    subjectsLibrary: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (Examination) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var term by remember { mutableStateOf(initial?.term ?: "Annual") }
    var selectedSession by remember {
        mutableStateOf(sessions.find { it.id == initial?.sessionId } ?: sessions.firstOrNull { it.isActive } ?: sessions.firstOrNull())
    }
    var sessionExpanded by remember { mutableStateOf(false) }

    var academicYear by remember { mutableStateOf(initial?.academicYear ?: selectedSession?.academicYear ?: "2026-2027") }
    var classId by remember { mutableStateOf(initial?.classId ?: classes.firstOrNull()?.id ?: "all") }
    var className by remember {
        mutableStateOf(
            initial?.className ?: classes.firstOrNull()?.let { cls ->
                cls.urduName.ifBlank { "${cls.name} ${cls.section}".trim() }
            } ?: ""
        )
    }
    var examDate by remember { mutableStateOf(initial?.examDate ?: "") }
    var isPublished by remember { mutableStateOf(initial?.isPublished ?: false) }
    var classExpanded by remember { mutableStateOf(false) }

    val subjectList = remember {
        mutableStateListOf<ExamSubjectConfig>().apply {
            if (initial != null && initial.subjects.isNotEmpty()) {
                addAll(initial.subjects.sortedBy { it.displayOrder })
            } else {
                val matchedLib = subjectsLibrary.filter {
                    it.classId == classId || it.className.equals(className, ignoreCase = true)
                }.sortedBy { it.displayOrder }
                if (matchedLib.isNotEmpty()) {
                    addAll(
                        matchedLib.mapIndexed { idx, s ->
                            ExamSubjectConfig(
                                subjectId = s.id,
                                name = s.name,
                                urduName = s.urduName.ifBlank { s.name },
                                totalMarks = s.totalMarks,
                                passingMarks = s.passingMarks,
                                displayOrder = if (s.displayOrder > 0) s.displayOrder else idx + 1
                            )
                        }
                    )
                } else {
                    add(ExamSubjectConfig(name = "قرآن مجید", urduName = "قرآن مجید", totalMarks = 100.0, passingMarks = 40.0, displayOrder = 1))
                    add(ExamSubjectConfig(name = "تفسیر", urduName = "تفسیر", totalMarks = 100.0, passingMarks = 40.0, displayOrder = 2))
                    add(ExamSubjectConfig(name = "حدیث شریف", urduName = "حدیث شریف", totalMarks = 100.0, passingMarks = 40.0, displayOrder = 3))
                    add(ExamSubjectConfig(name = "فقہ", urduName = "فقہ", totalMarks = 100.0, passingMarks = 40.0, displayOrder = 4))
                }
            }
        }
    }
    var newSubName by remember { mutableStateOf("") }
    var newSubUrduName by remember { mutableStateOf("") }
    var newSubTotal by remember { mutableStateOf("100") }
    var newSubPass by remember { mutableStateOf("40") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Examination" else "Edit Examination") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (sessions.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = sessionExpanded, onExpandedChange = { sessionExpanded = !sessionExpanded }) {
                        OutlinedTextField(
                            value = selectedSession?.let { it.urduTitle.ifBlank { it.name } } ?: "Default Session",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Examination Session") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sessionExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = sessionExpanded, onDismissRequest = { sessionExpanded = false }) {
                            sessions.forEach { sess ->
                                DropdownMenuItem(
                                    text = { Text("${sess.urduTitle.ifBlank { sess.name }} (${sess.academicYear})") },
                                    onClick = {
                                        selectedSession = sess
                                        academicYear = sess.academicYear
                                        sessionExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Examination Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = term, onValueChange = { term = it }, label = { Text("Term") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = academicYear, onValueChange = { academicYear = it }, label = { Text("Year *") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                if (classes.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = classExpanded, onExpandedChange = { classExpanded = !classExpanded }) {
                        OutlinedTextField(
                            value = className,
                            onValueChange = { className = it },
                            label = { Text("Class / Level *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
                            classes.forEach { cls ->
                                val label = cls.urduName.ifBlank { "${cls.name} ${cls.section}".trim() }
                                DropdownMenuItem(
                                    text = { Text(if (cls.level.isNotBlank()) "$label (${cls.level})" else label) },
                                    onClick = {
                                        classId = cls.id
                                        className = label
                                        classExpanded = false
                                        val classSubjects = subjectsLibrary.filter {
                                            it.classId == cls.id || it.className.equals(cls.name, ignoreCase = true)
                                        }.sortedBy { it.displayOrder }
                                        if (classSubjects.isNotEmpty()) {
                                            subjectList.clear()
                                            subjectList.addAll(
                                                classSubjects.mapIndexed { idx, s ->
                                                    ExamSubjectConfig(
                                                        subjectId = s.id,
                                                        name = s.name,
                                                        urduName = s.urduName.ifBlank { s.name },
                                                        totalMarks = s.totalMarks,
                                                        passingMarks = s.passingMarks,
                                                        displayOrder = if (s.displayOrder > 0) s.displayOrder else idx + 1
                                                    )
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Class Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it },
                    label = { Text("Exam Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Subjects (${subjectList.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                subjectList.forEachIndexed { idx, sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${sub.urduName.ifBlank { sub.name }} • ${sub.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Max ${formatAmount(sub.totalMarks)} / Pass ${formatAmount(sub.passingMarks)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { subjectList.removeAt(idx) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove subject")
                        }
                    }
                }

                OutlinedTextField(
                    value = newSubName,
                    onValueChange = { newSubName = it },
                    label = { Text("Subject Name (e.g. Quran / قرآن مجید)", fontFamily = urduAwareFontFamily("قرآن مجید")) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = urduAwareFontFamily(newSubName)),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newSubUrduName,
                    onValueChange = { newSubUrduName = it },
                    label = { Text("Urdu Subject Title (for Result Card)") },
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = urduAwareFontFamily(newSubUrduName, UrduNastaliqFamily)),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newSubTotal, onValueChange = { newSubTotal = it }, label = { Text("Max") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newSubPass, onValueChange = { newSubPass = it }, label = { Text("Pass") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedButton(
                    onClick = {
                        val primaryName = newSubName.trim().ifBlank { newSubUrduName.trim() }
                        if (primaryName.isNotBlank()) {
                            subjectList.add(
                                ExamSubjectConfig(
                                    name = primaryName,
                                    urduName = newSubUrduName.trim().ifBlank { primaryName },
                                    totalMarks = newSubTotal.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 100.0,
                                    passingMarks = newSubPass.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 40.0,
                                    displayOrder = subjectList.size + 1
                                )
                            )
                            newSubName = ""
                            newSubUrduName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Subject")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Public, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Publish Finalized Results")
                    }
                    Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank() || className.isBlank() || subjectList.isEmpty()) {
                    Toast.makeText(context, "Enter exam name, class, and at least one subject.", Toast.LENGTH_SHORT).show()
                } else {
                    onSave(
                        (initial ?: Examination()).copy(
                            name = name.trim(),
                            sessionId = selectedSession?.id ?: initial?.sessionId ?: "default_session",
                            sessionName = selectedSession?.let { it.urduTitle.ifBlank { it.name } } ?: name.trim(),
                            term = term.trim(),
                            academicYear = academicYear.trim(),
                            classId = classId,
                            className = className.trim(),
                            examDate = examDate.trim(),
                            isPublished = isPublished,
                            subjects = subjectList.toList()
                        )
                    )
                }
            }) { Text("Save Exam") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickExamStudentDialog(
    classes: List<InstituteClass>,
    sessions: List<ExamSession>,
    students: List<Student>,
    rollNumbers: List<RollNumberRecord>,
    onDismiss: () -> Unit,
    onSave: (Student, String, String) -> Unit,
) {
    val context = LocalContext.current
    val activeSession = sessions.firstOrNull { it.isActive } ?: sessions.firstOrNull()
    val existingRolls = remember(students, rollNumbers) {
        (students.map { it.rollNumber } + rollNumbers.map { it.rollNumber }).filter { it.isNotBlank() }
    }

    var name by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var classId by remember { mutableStateOf(classes.firstOrNull()?.id ?: "general") }
    var className by remember { mutableStateOf(classes.firstOrNull()?.let { it.urduName.ifBlank { it.name } } ?: "") }
    var classExpanded by remember { mutableStateOf(false) }

    var rollNumber by remember {
        mutableStateOf(
            RollNumberGenerator.generateNextRollNumber(
                existingRolls = existingRolls,
                prefix = activeSession?.rollPrefix ?: "",
                startingNumber = activeSession?.startingRollNumber ?: 1001
            )
        )
    }
    var username by remember { mutableStateOf("") }
    var accessCode by remember { mutableStateOf("123456") }

    val isDuplicate = remember(rollNumber, students, rollNumbers) {
        RollNumberGenerator.isDuplicateAcrossStudents(rollNumber, students) ||
            RollNumberGenerator.isDuplicateRollNumber(rollNumber, rollNumbers)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Exam Student & Roll #") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fatherName,
                    onValueChange = { fatherName = it },
                    label = { Text("Father's Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text("District / ضلع", fontFamily = urduAwareFontFamily("ضلع")) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = urduAwareFontFamily(district)),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (classes.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = classExpanded, onExpandedChange = { classExpanded = !classExpanded }) {
                        OutlinedTextField(
                            value = className,
                            onValueChange = { className = it },
                            label = { Text("Class *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
                            classes.forEach { cls ->
                                val label = cls.urduName.ifBlank { "${cls.name} ${cls.section}".trim() }
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        classId = cls.id
                                        className = label
                                        classExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Class Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = rollNumber,
                        onValueChange = { rollNumber = it },
                        label = { Text("Unique Roll Number *") },
                        isError = isDuplicate,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        rollNumber = RollNumberGenerator.generateNextRollNumber(
                            existingRolls = existingRolls,
                            prefix = activeSession?.rollPrefix ?: "",
                            startingNumber = activeSession?.startingRollNumber ?: 1001
                        )
                    }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Auto-generate roll number")
                    }
                }
                if (isDuplicate) {
                    Text(
                        text = "Duplicate roll number! Every roll number must be unique across all classes.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Portal Username (Optional auto)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accessCode,
                    onValueChange = { accessCode = it },
                    label = { Text("Initial Access Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isDuplicate,
                onClick = {
                    if (name.isBlank() || fatherName.isBlank() || rollNumber.isBlank() || className.isBlank()) {
                        Toast.makeText(context, "Fill name, father's name, class, and roll number.", Toast.LENGTH_SHORT).show()
                    } else {
                        val cleanUser = username.trim().ifBlank {
                            rollNumber.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
                        }
                        onSave(
                            Student(
                                name = name.trim(),
                                fatherName = fatherName.trim(),
                                district = district.trim(),
                                rollNumber = rollNumber.trim(),
                                username = cleanUser,
                                classId = classId,
                                className = className.trim(),
                            ),
                            accessCode.trim().ifBlank { "123456" },
                            activeSession?.id ?: "default_session"
                        )
                    }
                }
            ) { Text("Save Student") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

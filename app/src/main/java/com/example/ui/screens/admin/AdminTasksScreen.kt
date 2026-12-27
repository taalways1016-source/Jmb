package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Department
import com.example.data.model.InstitutionalTask
import com.example.data.model.SmartAutomationEngine
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTasksScreen(
    tasks: List<InstitutionalTask>,
    departments: List<Department>,
    isBusy: Boolean,
    instituteName: String = "Jamiah Muhammadia Badaria",
    onSaveTask: (InstitutionalTask, InstitutionalTask?) -> Unit,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    val todayIso = remember { SmartAutomationEngine.nowIsoDate() }
    var statusFilter by remember { mutableStateOf<TaskStatus?>(null) }
    var editingTask by remember { mutableStateOf<InstitutionalTask?>(null) }
    var isNew by remember { mutableStateOf(false) }

    val filtered = remember(tasks, statusFilter, todayIso) {
        if (statusFilter == null) tasks
        else tasks.filter { it.effectiveStatus(todayIso) == statusFilter }
    }

    JmbPortalShell(
        portalTitle = "Duties & Task Management",
        instituteName = instituteName,
        tagline = "Assignments, Deadlines & Completion Tracking",
        navItems = listOf(
            JmbNavEntry("all", "Tasks (${tasks.size})", Icons.Rounded.Assignment, "tsk_tab_all") {},
        ),
        selectedNavId = "all",
        isBusy = isBusy,
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "admin_tasks_screen"
    ) {
        Box(modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All (${tasks.size})") })
                    TaskStatus.entries.forEach { st ->
                        val c = tasks.count { it.effectiveStatus(todayIso) == st }
                        FilterChip(selected = statusFilter == st, onClick = { statusFilter = if (statusFilter == st) null else st }, label = { Text("${st.label} ($c)") })
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard("No Tasks Found", "Tap + to assign institutional duties and track deadlines by department.")
                        }
                    } else {
                        items(filtered, key = { it.id }) { task ->
                            val eff = task.effectiveStatus(todayIso)
                            val (bg, fg) = when (eff) {
                                TaskStatus.COMPLETED -> JmbPortalPalette.SubmittedBg to JmbPortalPalette.SubmittedFg
                                TaskStatus.OVERDUE -> JmbPortalPalette.DangerBg to JmbPortalPalette.DangerFg
                                TaskStatus.IN_PROGRESS -> JmbPortalPalette.CheckedBg to JmbPortalPalette.CheckedFg
                                TaskStatus.PENDING -> JmbPortalPalette.PendingBg to JmbPortalPalette.PendingFg
                                TaskStatus.CANCELLED -> JmbPortalPalette.subCardSurface() to JmbPortalPalette.mutedTextColor()
                            }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                                            Text(
                                                "${task.departmentName.ifBlank { "General" }} • Assignee: ${task.assignedToName.ifBlank { task.assignedToEmail.ifBlank { "Unassigned" } }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = JmbPortalPalette.mutedTextColor()
                                            )
                                        }
                                        StatusPill(eff.label, bg, fg)
                                    }
                                    if (task.description.isNotBlank()) Text(task.description, style = MaterialTheme.typography.bodySmall)
                                    LinearProgressIndicator(progress = { (task.progressPercent / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Priority: ${task.priorityEnum.label} • Due: ${task.deadlineIso.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                        Text("${task.progressPercent}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { isNew = false; editingTask = task }, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Text("Update")
                                        }
                                        if (eff != TaskStatus.COMPLETED && eff != TaskStatus.CANCELLED) {
                                            Button(
                                                onClick = { onSaveTask(task.copy(status = TaskStatus.COMPLETED.storageValue, progressPercent = 100), task) },
                                                colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.SubmittedFg),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                                Text(" Mark Done")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    isNew = true
                    editingTask = InstitutionalTask(deadlineIso = SmartAutomationEngine.shiftDateIso(todayIso, 3))
                },
                containerColor = JmbPortalPalette.TopBarNavy,
                contentColor = JmbPortalPalette.WarmGold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("tsk_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Assign task")
            }
        }
    }

    editingTask?.let { draft ->
        var title by remember { mutableStateOf(draft.title) }
        var desc by remember { mutableStateOf(draft.description) }
        var assigneeEmail by remember { mutableStateOf(draft.assignedToEmail) }
        var assigneeName by remember { mutableStateOf(draft.assignedToName) }
        var deadline by remember { mutableStateOf(draft.deadlineIso) }
        var priority by remember { mutableStateOf(draft.priorityEnum) }
        var status by remember { mutableStateOf(draft.statusEnum) }
        var progress by remember { mutableFloatStateOf(draft.progressPercent.toFloat()) }
        var deptName by remember { mutableStateOf(draft.departmentName) }
        var deptId by remember { mutableStateOf(draft.departmentId) }

        AlertDialog(
            onDismissRequest = { editingTask = null },
            title = { Text(if (isNew) "Assign New Task" else "Update Task") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = assigneeName, onValueChange = { assigneeName = it }, label = { Text("Assignee Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = assigneeEmail, onValueChange = { assigneeEmail = it }, label = { Text("Assignee Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (departments.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            departments.take(6).forEach { d ->
                                FilterChip(selected = deptId == d.id, onClick = { deptId = d.id; deptName = d.name }, label = { Text(d.name) })
                            }
                        }
                    }
                    Text("Priority", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                        }
                    }
                    Text("Status", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TaskStatus.entries.forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
                        }
                    }
                    Text("Progress: ${progress.toInt()}%")
                    Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank()) return@Button
                        onSaveTask(
                            draft.copy(
                                title = title.trim(),
                                description = desc.trim(),
                                assignedToName = assigneeName.trim(),
                                assignedToEmail = assigneeEmail.trim().lowercase(),
                                deadlineIso = deadline.trim(),
                                departmentId = deptId,
                                departmentName = deptName,
                                priority = priority.storageValue,
                                status = status.storageValue,
                                progressPercent = progress.toInt()
                            ),
                            if (isNew) null else draft
                        )
                        editingTask = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy)
                ) { Text("Save Task") }
            },
            dismissButton = { TextButton(onClick = { editingTask = null }) { Text("Cancel") } }
        )
    }
}

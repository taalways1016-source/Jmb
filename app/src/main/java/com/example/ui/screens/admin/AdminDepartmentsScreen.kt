package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Department
import com.example.data.model.InstitutionalAuditLog
import com.example.data.model.ManagementPortal
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDepartmentsScreen(
    departments: List<Department>,
    portals: List<ManagementPortal>,
    auditLogs: List<InstitutionalAuditLog>,
    isBusy: Boolean,
    instituteName: String = "Jamiah Muhammadia Badaria",
    onSaveDepartment: (Department, Department?) -> Unit,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    var editingDept by remember { mutableStateOf<Department?>(null) }
    var isNew by remember { mutableStateOf(false) }

    JmbPortalShell(
        portalTitle = "Departments Management",
        instituteName = instituteName,
        tagline = "Heads, Staff, Portals & Performance",
        navItems = listOf(
            JmbNavEntry("all", "Departments (${departments.size})", Icons.Rounded.Apartment, "dept_tab_all") {},
        ),
        selectedNavId = "all",
        isBusy = isBusy,
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "admin_departments_screen"
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (departments.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Departments Created",
                            subtitle = "Tap + to create departments like Finance, Examination, Hifz, Admission, or Academic Affairs."
                        )
                    }
                } else {
                    items(departments, key = { it.id }) { dept ->
                        val linkedPortals = portals.filter { it.departmentId == dept.id || it.departmentName.equals(dept.name, true) }
                        val deptEvents = auditLogs.count { it.departmentId == dept.id || it.departmentName.equals(dept.name, true) }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                            border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("dept_card_${dept.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dept.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                                        if (dept.headName.isNotBlank() || dept.headEmail.isNotBlank()) {
                                            Text("Head: ${dept.headName.ifBlank { dept.headEmail }}", style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                                        }
                                    }
                                    StatusPill(
                                        if (dept.isActive) "Active" else "Inactive",
                                        if (dept.isActive) JmbPortalPalette.SubmittedBg else JmbPortalPalette.PendingBg,
                                        if (dept.isActive) JmbPortalPalette.SubmittedFg else JmbPortalPalette.PendingFg
                                    )
                                }
                                if (dept.responsibilities.isNotBlank()) {
                                    Text(dept.responsibilities, style = MaterialTheme.typography.bodySmall)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(color = JmbPortalPalette.subCardSurface(), shape = RoundedCornerShape(8.dp)) {
                                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(14.dp), tint = JmbPortalPalette.TopBarNavy)
                                            Text("${dept.memberEmails.size} staff", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Surface(color = JmbPortalPalette.CheckedBg, shape = RoundedCornerShape(8.dp)) {
                                        Text("${linkedPortals.size} portal(s)", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.CheckedFg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                    Surface(color = JmbPortalPalette.subCardSurface(), shape = RoundedCornerShape(8.dp)) {
                                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(14.dp), tint = JmbPortalPalette.mutedTextColor())
                                            Text("$deptEvents logged events", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        isNew = false
                                        editingDept = dept
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit Department")
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    isNew = true
                    editingDept = Department()
                },
                containerColor = JmbPortalPalette.TopBarNavy,
                contentColor = JmbPortalPalette.WarmGold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("dept_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add department")
            }
        }
    }

    editingDept?.let { draft ->
        var name by remember { mutableStateOf(draft.name) }
        var nameUrdu by remember { mutableStateOf(draft.nameUrdu) }
        var headName by remember { mutableStateOf(draft.headName) }
        var headEmail by remember { mutableStateOf(draft.headEmail) }
        var membersText by remember { mutableStateOf(draft.memberEmails.joinToString(", ")) }
        var responsibilities by remember { mutableStateOf(draft.responsibilities) }
        var isActive by remember { mutableStateOf(draft.isActive) }

        AlertDialog(
            onDismissRequest = { editingDept = null },
            title = { Text(if (isNew) "New Department" else "Edit Department") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Department Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nameUrdu, onValueChange = { nameUrdu = it }, label = { Text("Urdu Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = headName, onValueChange = { headName = it }, label = { Text("Department Head Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = headEmail, onValueChange = { headEmail = it }, label = { Text("Head Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = membersText, onValueChange = { membersText = it }, label = { Text("Assigned Staff Emails (comma separated)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = responsibilities, onValueChange = { responsibilities = it }, label = { Text("Responsibilities") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active")
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) return@Button
                        val members = membersText.split(",", ";", "\n").map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
                        onSaveDepartment(
                            draft.copy(
                                name = name.trim(),
                                nameUrdu = nameUrdu.trim(),
                                headName = headName.trim(),
                                headEmail = headEmail.trim().lowercase(),
                                memberEmails = members,
                                responsibilities = responsibilities.trim(),
                                isActive = isActive
                            ),
                            if (isNew) null else draft
                        )
                        editingDept = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingDept = null }) { Text("Cancel") } }
        )
    }
}

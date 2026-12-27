package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Department
import com.example.data.model.FeaturePermission
import com.example.data.model.InstitutionalAuditLog
import com.example.data.model.ManagementPortal
import com.example.data.model.PortalAction
import com.example.data.model.PortalFeatureKey
import com.example.data.model.PortalTemplate
import com.example.data.model.PredefinedPortalTemplates
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminManagementPortalBuilderScreen(
    portals: List<ManagementPortal>,
    departments: List<Department>,
    auditLogs: List<InstitutionalAuditLog>,
    isBusy: Boolean,
    instituteName: String = "Jamiah Muhammadia Badaria",
    onSavePortal: (ManagementPortal, ManagementPortal?) -> Unit,
    onArchivePortal: (ManagementPortal) -> Unit,
    onRevokeMember: (ManagementPortal, String) -> Unit,
    onOpenPortalPreview: (ManagementPortal) -> Unit,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Active Portals, 1: Templates, 2: Activity
    var editingPortal by remember { mutableStateOf<ManagementPortal?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var archiveConfirmPortal by remember { mutableStateOf<ManagementPortal?>(null) }
    var showArchived by remember { mutableStateOf(false) }

    val navItems = listOf(
        JmbNavEntry("portals", "Portals (${portals.count { !it.isArchived }})", Icons.Rounded.DashboardCustomize, "pb_tab_portals") { selectedTab = 0 },
        JmbNavEntry("templates", "10 Templates", Icons.Rounded.Add, "pb_tab_templates") { selectedTab = 1 },
        JmbNavEntry("activity", "Portal Activity", Icons.Rounded.History, "pb_tab_activity") { selectedTab = 2 },
    )
    val activeNavId = when (selectedTab) {
        0 -> "portals"
        1 -> "templates"
        else -> "activity"
    }

    JmbPortalShell(
        portalTitle = "Management Portal Builder",
        instituteName = instituteName,
        tagline = "Dynamic Portals & Feature Permissions",
        navItems = navItems,
        selectedNavId = activeNavId,
        isBusy = isBusy,
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "portal_builder_screen"
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(JmbPortalPalette.canvasBackground())
        ) {
            when (selectedTab) {
                0 -> {
                    val displayed = portals.filter { showArchived || !it.isArchived }
                        .sortedWith(compareBy<ManagementPortal> { it.isArchived }.thenByDescending { it.isActive }.thenBy { it.name })
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Configured Portals (${displayed.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = JmbPortalPalette.headingColor()
                                )
                                FilterChip(
                                    selected = showArchived,
                                    onClick = { showArchived = !showArchived },
                                    label = { Text(if (showArchived) "Showing Archived" else "Hide Archived") },
                                    modifier = Modifier.testTag("pb_toggle_archived")
                                )
                            }
                        }

                        if (displayed.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Management Portals Yet",
                                    subtitle = "Tap + or pick from the 10 predefined templates (Finance, Examination, Admission, Hifz, HR, etc.) to launch a dynamic portal."
                                )
                            }
                        } else {
                            items(displayed, key = { it.id }) { portal ->
                                PortalBuilderCard(
                                    portal = portal,
                                    onEdit = {
                                        isCreatingNew = false
                                        editingPortal = portal
                                    },
                                    onPreview = { onOpenPortalPreview(portal) },
                                    onToggleActive = {
                                        onSavePortal(portal.copy(isActive = !portal.isActive), portal)
                                    },
                                    onArchive = { archiveConfirmPortal = portal },
                                    onRevokeMember = { email -> onRevokeMember(portal, email) },
                                )
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = {
                            isCreatingNew = true
                            editingPortal = ManagementPortal(
                                name = "",
                                departmentName = departments.firstOrNull()?.name.orEmpty(),
                                templateKey = "CUSTOM",
                                featurePermissions = listOf(
                                    FeaturePermission(PortalFeatureKey.STUDENTS.storageValue, true, listOf(PortalAction.VIEW.storageValue))
                                )
                            )
                        },
                        containerColor = JmbPortalPalette.TopBarNavy,
                        contentColor = JmbPortalPalette.WarmGold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(20.dp)
                            .testTag("pb_create_portal_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create new management portal")
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = "Predefined Institutional Portal Templates",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = JmbPortalPalette.headingColor()
                            )
                            Text(
                                text = "Create any department portal in one tap and customize feature permissions independently.",
                                style = MaterialTheme.typography.bodySmall,
                                color = JmbPortalPalette.mutedTextColor()
                            )
                        }
                        items(PredefinedPortalTemplates.all, key = { it.key }) { tpl ->
                            TemplateCard(
                                template = tpl,
                                onUseTemplate = {
                                    isCreatingNew = true
                                    editingPortal = ManagementPortal(
                                        name = tpl.name,
                                        nameUrdu = tpl.nameUrdu,
                                        departmentName = tpl.departmentName,
                                        templateKey = tpl.key,
                                        description = tpl.description,
                                        featurePermissions = tpl.defaultFeatures,
                                        isActive = true,
                                    )
                                }
                            )
                        }
                    }
                }

                else -> {
                    val portalLogs = auditLogs.filter { it.entityType == "PORTAL" || it.entityType == "PERMISSION" }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (portalLogs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Portal Activity Yet",
                                    subtitle = "Creating, updating, revoking, or archiving portals is recorded in the immutable audit log."
                                )
                            }
                        } else {
                            items(portalLogs, key = { it.id }) { log ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                    border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(log.action, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                                            StatusPill(log.entityType, JmbPortalPalette.CheckedBg, JmbPortalPalette.CheckedFg)
                                        }
                                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                        if (log.previousValue.isNotBlank() || log.newValue.isNotBlank()) {
                                            Text(
                                                "Before: ${log.previousValue.ifBlank { "—" }}  →  After: ${log.newValue.ifBlank { "—" }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = JmbPortalPalette.mutedTextColor()
                                            )
                                        }
                                        Text("By: ${log.actorEmail}", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPortal?.let { draft ->
        PortalEditorDialog(
            initial = draft,
            isNew = isCreatingNew,
            departments = departments,
            onDismiss = { editingPortal = null },
            onSave = { updated ->
                onSavePortal(updated, if (isCreatingNew) null else draft)
                editingPortal = null
            }
        )
    }

    archiveConfirmPortal?.let { portal ->
        AlertDialog(
            onDismissRequest = { archiveConfirmPortal = null },
            title = { Text("Archive Portal?") },
            text = { Text("Archive '${portal.name}'? All assigned staff will lose access immediately, and historical records will remain preserved.") },
            confirmButton = {
                Button(
                    onClick = {
                        onArchivePortal(portal)
                        archiveConfirmPortal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.DangerFg)
                ) { Text("Archive") }
            },
            dismissButton = { TextButton(onClick = { archiveConfirmPortal = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortalBuilderCard(
    portal: ManagementPortal,
    onEdit: () -> Unit,
    onPreview: () -> Unit,
    onToggleActive: () -> Unit,
    onArchive: () -> Unit,
    onRevokeMember: (String) -> Unit,
) {
    val enabledCount = portal.featurePermissions.count { it.enabled && it.actions.isNotEmpty() }
    Card(
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("portal_card_${portal.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        portal.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = JmbPortalPalette.headingColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${portal.departmentName.ifBlank { "Custom Department" }} • $enabledCount active feature(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = JmbPortalPalette.mutedTextColor()
                    )
                }
                when {
                    portal.isArchived -> StatusPill("Archived", JmbPortalPalette.DangerBg, JmbPortalPalette.DangerFg)
                    portal.isActive -> StatusPill("Active", JmbPortalPalette.SubmittedBg, JmbPortalPalette.SubmittedFg)
                    else -> StatusPill("Disabled", JmbPortalPalette.PendingBg, JmbPortalPalette.PendingFg)
                }
            }

            if (portal.description.isNotBlank()) {
                Text(portal.description, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
            }

            val enabledFeatures = portal.enabledFeatures()
            if (enabledFeatures.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    enabledFeatures.take(6).forEach { feat ->
                        Surface(
                            color = JmbPortalPalette.CheckedBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                feat.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = JmbPortalPalette.CheckedFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (portal.headEmails.isNotEmpty() || portal.memberEmails.isNotEmpty()) {
                HorizontalDivider(color = JmbPortalPalette.cardBorder())
                Text("Assigned Staff (tap × to revoke immediately):", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (portal.headEmails.map { it to true } + portal.memberEmails.map { it to false }).distinctBy { it.first }.forEach { (email, isHead) ->
                        Surface(
                            color = JmbPortalPalette.subCardSurface(),
                            border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 40.dp).clickable { onRevokeMember(email) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    if (isHead) "Head: $email" else email,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Icon(Icons.Rounded.PersonRemove, contentDescription = "Revoke $email", modifier = Modifier.size(14.dp), tint = JmbPortalPalette.DangerFg)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = JmbPortalPalette.cardBorder())
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp).testTag("pb_edit_${portal.id}")) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Configure")
                }
                OutlinedButton(onClick = onPreview, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open")
                }
                if (!portal.isArchived) {
                    OutlinedButton(onClick = onToggleActive, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(
                            if (portal.isActive) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (portal.isActive) "Disable" else "Activate")
                    }
                    OutlinedButton(onClick = onArchive, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp), tint = JmbPortalPalette.DangerFg)
                        Spacer(Modifier.width(4.dp))
                        Text("Archive", color = JmbPortalPalette.DangerFg)
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: PortalTemplate,
    onUseTemplate: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(JmbPortalPalette.TopBarNavy.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = JmbPortalPalette.TopBarNavy)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(template.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                Text(template.description, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor(), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onUseTemplate,
                colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy, contentColor = PureWhite),
                modifier = Modifier.heightIn(min = 48.dp).testTag("pb_tpl_${template.key}")
            ) {
                Text("Use")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortalEditorDialog(
    initial: ManagementPortal,
    isNew: Boolean,
    departments: List<Department>,
    onDismiss: () -> Unit,
    onSave: (ManagementPortal) -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var nameUrdu by remember { mutableStateOf(initial.nameUrdu) }
    var departmentName by remember { mutableStateOf(initial.departmentName) }
    var description by remember { mutableStateOf(initial.description) }
    var headEmailsText by remember { mutableStateOf(initial.headEmails.joinToString(", ")) }
    var memberEmailsText by remember { mutableStateOf(initial.memberEmails.joinToString(", ")) }
    var isActive by remember { mutableStateOf(initial.isActive) }
    var selectedDeptId by remember { mutableStateOf(initial.departmentId) }

    val permissions = remember {
        mutableStateListOf<FeaturePermission>().apply {
            val existingByKey = initial.featurePermissions.associateBy { it.featureKey.uppercase() }
            PortalFeatureKey.entries.forEach { fk ->
                val existing = existingByKey[fk.storageValue]
                add(
                    existing ?: FeaturePermission(
                        featureKey = fk.storageValue,
                        enabled = false,
                        actions = listOf(PortalAction.VIEW.storageValue)
                    )
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Create Management Portal" else "Edit Portal & Permissions") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Portal Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("pb_input_name"))
                OutlinedTextField(value = nameUrdu, onValueChange = { nameUrdu = it }, label = { Text("Urdu Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = departmentName, onValueChange = { departmentName = it }, label = { Text("Department Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (departments.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        departments.take(6).forEach { dept ->
                            FilterChip(
                                selected = selectedDeptId == dept.id,
                                onClick = {
                                    selectedDeptId = dept.id
                                    departmentName = dept.name
                                },
                                label = { Text(dept.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = headEmailsText,
                    onValueChange = { headEmailsText = it },
                    label = { Text("Department Head Emails (comma separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memberEmailsText,
                    onValueChange = { memberEmailsText = it },
                    label = { Text("Assigned Employee Emails (comma separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Portal Active", fontWeight = FontWeight.SemiBold)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }

                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = JmbPortalPalette.TopBarNavy, modifier = Modifier.size(18.dp))
                    Text("Independent Feature Permissions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                permissions.forEachIndexed { idx, perm ->
                    val fk = PortalFeatureKey.fromStorage(perm.featureKey) ?: return@forEachIndexed
                    Surface(
                        color = if (perm.enabled) JmbPortalPalette.subCardSurface() else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${fk.label} (${fk.group})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                Switch(
                                    checked = perm.enabled,
                                    onCheckedChange = { enabled ->
                                        val nextActions = if (enabled && perm.actions.isEmpty()) listOf(PortalAction.VIEW.storageValue) else perm.actions
                                        permissions[idx] = perm.copy(enabled = enabled, actions = nextActions)
                                    },
                                    modifier = Modifier.testTag("pb_feat_switch_${fk.storageValue}")
                                )
                            }
                            if (perm.enabled) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PortalAction.entries.forEach { action ->
                                        val checked = perm.actions.any { it.equals(action.storageValue, true) }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { isChk ->
                                                    val updated = perm.actions.toMutableList()
                                                    if (isChk && !checked) updated.add(action.storageValue)
                                                    else if (!isChk) updated.removeAll { it.equals(action.storageValue, true) }
                                                    permissions[idx] = perm.copy(actions = updated)
                                                }
                                            )
                                            Text(action.label, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val heads = headEmailsText.split(",", ";", "\n").map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
                    val members = memberEmailsText.split(",", ";", "\n").map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            nameUrdu = nameUrdu.trim(),
                            departmentId = selectedDeptId,
                            departmentName = departmentName.trim(),
                            description = description.trim(),
                            headEmails = heads,
                            memberEmails = members,
                            isActive = isActive,
                            featurePermissions = permissions.filter { it.enabled || initial.featurePermissions.any { old -> old.featureKey == it.featureKey } }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy),
                modifier = Modifier.testTag("pb_save_portal_btn")
            ) {
                Text("Save Portal")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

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
import androidx.compose.material.icons.rounded.Approval
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.ApprovalCategory
import com.example.data.model.ApprovalRequest
import com.example.data.model.ApprovalStatus
import com.example.data.model.Department
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminApprovalsScreen(
    approvals: List<ApprovalRequest>,
    departments: List<Department>,
    isBusy: Boolean,
    canDecide: Boolean = true,
    actorRole: String = "admin",
    instituteName: String = "Jamiah Muhammadia Badaria",
    onSubmitApproval: ((ApprovalRequest) -> Unit)? = null,
    onDecideApproval: (ApprovalRequest, ApprovalStatus, String) -> Unit,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    var statusFilter by remember { mutableStateOf<ApprovalStatus?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var decidingItem by remember { mutableStateOf<Pair<ApprovalRequest, ApprovalStatus>?>(null) }

    val filtered = remember(approvals, statusFilter) {
        if (statusFilter == null) approvals else approvals.filter { it.statusEnum == statusFilter }
    }

    JmbPortalShell(
        portalTitle = "Approvals & Workflows",
        instituteName = instituteName,
        tagline = "Leaves, Discounts, Expenses & Official Reviews",
        navItems = listOf(
            JmbNavEntry("all", "Pending (${approvals.count { it.statusEnum == ApprovalStatus.PENDING }})", Icons.Rounded.Approval, "apr_tab_all") {},
        ),
        selectedNavId = "all",
        isBusy = isBusy,
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "admin_approvals_screen"
    ) {
        Box(modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All (${approvals.size})") })
                    ApprovalStatus.entries.forEach { st ->
                        val count = approvals.count { it.statusEnum == st }
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text("${st.label} ($count)") }
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Approval Requests",
                                subtitle = "Leave applications, fee discounts, expenses, record corrections, and result finalization requests appear here."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { req ->
                            val (bg, fg) = when (req.statusEnum) {
                                ApprovalStatus.PENDING -> JmbPortalPalette.PendingBg to JmbPortalPalette.PendingFg
                                ApprovalStatus.APPROVED -> JmbPortalPalette.SubmittedBg to JmbPortalPalette.SubmittedFg
                                ApprovalStatus.REJECTED -> JmbPortalPalette.DangerBg to JmbPortalPalette.DangerFg
                                ApprovalStatus.RETURNED -> JmbPortalPalette.CheckedBg to JmbPortalPalette.CheckedFg
                            }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("apr_card_${req.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(req.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                                            Text("${req.categoryEnum.label} • ${req.requestedByName.ifBlank { req.requestedByEmail }}", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                        }
                                        StatusPill(req.statusEnum.label, bg, fg)
                                    }
                                    if (req.description.isNotBlank()) {
                                        Text(req.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (req.amount > 0.0) {
                                        Text(String.format(Locale.US, "Amount: Rs. %,.0f", req.amount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (req.decisionNote.isNotBlank()) {
                                        Text("Decision Note: ${req.decisionNote}", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                    }
                                    if (req.history.isNotEmpty()) {
                                        val last = req.history.last()
                                        Text("Latest: ${last.status} by ${last.actorName.ifBlank { last.actorEmail }} (${last.timestampIso})", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                    }
                                    if (canDecide && (req.statusEnum == ApprovalStatus.PENDING || req.statusEnum == ApprovalStatus.RETURNED)) {
                                        HorizontalDivider(color = JmbPortalPalette.cardBorder())
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(
                                                onClick = { decidingItem = req to ApprovalStatus.APPROVED },
                                                colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.SubmittedFg),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Approve")
                                            }
                                            OutlinedButton(
                                                onClick = { decidingItem = req to ApprovalStatus.RETURNED },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Return")
                                            }
                                            OutlinedButton(
                                                onClick = { decidingItem = req to ApprovalStatus.REJECTED },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = JmbPortalPalette.DangerFg)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Reject", color = JmbPortalPalette.DangerFg)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (onSubmitApproval != null) {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = JmbPortalPalette.TopBarNavy,
                    contentColor = JmbPortalPalette.WarmGold,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("apr_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Submit approval request")
                }
            }
        }
    }

    if (showCreate && onSubmitApproval != null) {
        var category by remember { mutableStateOf(ApprovalCategory.LEAVE) }
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var selectedDept by remember { mutableStateOf(departments.firstOrNull()) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Submit Approval Request") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Category", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ApprovalCategory.entries.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Details") }, modifier = Modifier.fillMaxWidth())
                    if (category == ApprovalCategory.FEE_DISCOUNT || category == ApprovalCategory.EXPENSE) {
                        OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount (Rs.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank()) return@Button
                        onSubmitApproval(
                            ApprovalRequest(
                                category = category.storageValue,
                                title = title.trim(),
                                description = description.trim(),
                                departmentId = selectedDept?.id.orEmpty(),
                                departmentName = selectedDept?.name.orEmpty(),
                                requestedByRole = actorRole,
                                amount = amountText.toDoubleOrNull() ?: 0.0,
                            )
                        )
                        showCreate = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy)
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    decidingItem?.let { (req, targetStatus) ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { decidingItem = null },
            title = { Text("${targetStatus.label}: ${req.title}") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Decision note / instructions") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDecideApproval(req, targetStatus, note)
                        decidingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy)
                ) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { decidingItem = null }) { Text("Cancel") } }
        )
    }
}

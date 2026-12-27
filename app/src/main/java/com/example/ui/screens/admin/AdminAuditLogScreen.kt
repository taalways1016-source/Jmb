package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.InstitutionalAuditLog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminAuditLogScreen(
    auditLogs: List<InstitutionalAuditLog>,
    instituteName: String = "Jamiah Muhammadia Badaria",
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("ALL") }
    val entityTypes = remember(auditLogs) {
        listOf("ALL") + auditLogs.map { it.entityType }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    val filtered = remember(auditLogs, query, selectedType) {
        val q = query.trim().lowercase(Locale.ROOT)
        auditLogs.filter { log ->
            val typeMatch = selectedType == "ALL" || log.entityType.equals(selectedType, true)
            val queryMatch = q.isBlank() ||
                log.action.lowercase(Locale.ROOT).contains(q) ||
                log.summary.lowercase(Locale.ROOT).contains(q) ||
                log.actorEmail.lowercase(Locale.ROOT).contains(q) ||
                log.departmentName.lowercase(Locale.ROOT).contains(q)
            typeMatch && queryMatch
        }
    }

    JmbPortalShell(
        portalTitle = "Immutable Activity & Audit Log",
        instituteName = instituteName,
        tagline = "Permanent Tamper-Proof Record Trail",
        navItems = listOf(
            JmbNavEntry("audit", "Audit Log (${auditLogs.size})", Icons.Rounded.History, "audit_tab_log") {},
        ),
        selectedNavId = "audit",
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "admin_audit_log_screen"
    ) {
        Column(modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = JmbPortalPalette.CheckedBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = JmbPortalPalette.CheckedFg)
                        Text(
                            "Audit entries are permanently locked. Ordinary users cannot edit or delete records.",
                            style = MaterialTheme.typography.labelSmall,
                            color = JmbPortalPalette.CheckedFg
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search action, user, department...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("audit_search_input")
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    entityTypes.forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard("No Matching Audit Logs", "All permission, portal, approval, department, task, and backup actions appear here permanently.")
                    }
                } else {
                    items(filtered, key = { it.id }) { log ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                            border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(log.action, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor(), modifier = Modifier.weight(1f))
                                    StatusPill(log.entityType, JmbPortalPalette.subCardSurface(), JmbPortalPalette.headingColor())
                                }
                                if (log.summary.isNotBlank()) {
                                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                }
                                if (log.previousValue.isNotBlank() || log.newValue.isNotBlank()) {
                                    Text(
                                        "Previous: ${log.previousValue.ifBlank { "—" }}\nNew: ${log.newValue.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JmbPortalPalette.mutedTextColor()
                                    )
                                }
                                val timeText = log.createdAt?.toDate()?.let { fmt.format(it) } ?: "Syncing..."
                                Text(
                                    "By ${log.actorName.ifBlank { log.actorEmail }} • ${log.departmentName.ifBlank { "Institutional" }} • $timeText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JmbPortalPalette.mutedTextColor()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

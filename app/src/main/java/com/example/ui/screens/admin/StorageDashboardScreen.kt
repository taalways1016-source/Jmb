package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DocumentAuditLog
import com.example.data.model.SmartAutomationEngine
import com.example.data.model.StorageQuotaConfig
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.VaultFolder
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun StorageDashboardScreen(
    documents: List<StudentDocument>,
    folders: List<VaultFolder>,
    auditLogs: List<DocumentAuditLog>,
    quotaConfig: StorageQuotaConfig,
    onCreateFolder: (VaultFolder) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onSaveQuotaConfig: (StorageQuotaConfig) -> Unit,
    onMigrateLegacyDoc: (StudentDocument) -> Unit,
) {
    val analytics = remember(documents, folders, quotaConfig) {
        SmartAutomationEngine.computeStorageAnalytics(documents, folders, quotaConfig)
    }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showQuotaDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var quotaGbInput by remember(quotaConfig) { mutableStateOf(((quotaConfig.quotaBytes / (1024L * 1024L * 1024L)).coerceAtLeast(1L)).toString()) }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create Vault Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newFolderName.isNotBlank(),
                    onClick = {
                        onCreateFolder(VaultFolder(name = newFolderName.trim()))
                        newFolderName = ""
                        showNewFolderDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
        )
    }

    if (showQuotaDialog) {
        AlertDialog(
            onDismissRequest = { showQuotaDialog = false },
            title = { Text("Configure Storage Quota") },
            text = {
                OutlinedTextField(
                    value = quotaGbInput,
                    onValueChange = { quotaGbInput = it.filter(Char::isDigit) },
                    label = { Text("Quota (GB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val gb = (quotaGbInput.toLongOrNull() ?: 5L).coerceIn(1L, 1024L)
                    onSaveQuotaConfig(quotaConfig.copy(quotaBytes = gb * 1024L * 1024L * 1024L))
                    showQuotaDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showQuotaDialog = false }) { Text("Cancel") } }
        )
    }

    val barColor = when (analytics.warningLevel) {
        "WARN_90" -> StatusAbsent
        "WARN_80" -> StatusWarning
        else -> PrimaryBlue
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("storage_dashboard_screen"),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (analytics.warningLevel != "OK") {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (analytics.warningLevel == "WARN_90") StatusAbsentBg else StatusWarningBg),
                    border = BorderStroke(1.dp, barColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = barColor)
                        Text(
                            if (analytics.warningLevel == "WARN_90") "Critical: JMB Document Vault is over 90% of configured quota!"
                            else "Warning: JMB Document Vault has exceeded 80% of configured quota.",
                            color = barColor,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, BlueSemantic.border), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("JMB Document Vault Storage", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DeepNavyBlue)
                            Text("Native JMB Document Storage • Configured Quota", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { showQuotaDialog = true }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Edit quota")
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (analytics.usagePercent / 100f).coerceIn(0f, 1f) },
                        color = barColor,
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp))
                    )
                    Text(
                        "${StudentDocumentDefaults.formatFileSize(analytics.totalUsedBytes)} used of ${StudentDocumentDefaults.formatFileSize(analytics.quotaBytes)} (${String.format(Locale.US, "%.1f", analytics.usagePercent)}%)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = barColor
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill("Docs: ${analytics.totalDocuments}", BlueSemantic.cyanTint, DeepNavyBlue)
                        StatusPill("Folders: ${analytics.totalFolders}", BlueSemantic.cyanTint, DeepNavyBlue)
                        StatusPill("Free: ${StudentDocumentDefaults.formatFileSize(analytics.remainingBytes)}", BlueSemantic.cyanTint, StatusPresent)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showNewFolderDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Folder")
                        }
                    }
                }
            }
        }

        if (analytics.legacyDriveCount > 0) {
            item {
                val legacyDocs = documents.filter { it.isGoogleDriveBacked }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusWarningBg),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Legacy Migration (${legacyDocs.size} file(s))", fontWeight = FontWeight.Bold, color = StatusWarning)
                        Text("Migrate older Google Drive records safely into Native JMB Document Vault. Originals are never deleted automatically.", style = MaterialTheme.typography.bodySmall)
                        legacyDocs.take(5).forEach { ld ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(ld.fileName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = { onMigrateLegacyDoc(ld) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Migrate", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (folders.isNotEmpty()) {
            item { Text("Vault Folders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = DeepNavyBlue) }
            items(folders, key = { it.id }) { folder ->
                Card(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, BlueSemantic.border), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = PrimaryBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(folder.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { onDeleteFolder(folder.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete folder", tint = StatusAbsent)
                        }
                    }
                }
            }
        }

        item { Text("Usage by Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = DeepNavyBlue) }
        if (analytics.usageByCategory.isEmpty()) {
            item { EmptyStateCard("No Documents Yet", "Upload or scan student documents into JMB Document Vault.") }
        } else {
            items(analytics.usageByCategory, key = { "cat_${it.first}" }) { (cat, bytes) ->
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(cat, style = MaterialTheme.typography.bodySmall)
                    Text(StudentDocumentDefaults.formatFileSize(bytes), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = PrimaryBlue)
                }
            }
        }

        if (analytics.usageByClass.isNotEmpty()) {
            item { Text("Usage by Class", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = DeepNavyBlue) }
            items(analytics.usageByClass, key = { "cls_${it.first}" }) { (cls, bytes) ->
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(cls, style = MaterialTheme.typography.bodySmall)
                    Text(StudentDocumentDefaults.formatFileSize(bytes), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = DeepNavyBlue)
                }
            }
        }

        if (auditLogs.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                    Text("Recent Document Audit Logs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = DeepNavyBlue)
                }
            }
            items(auditLogs.take(25), key = { it.id }) { log ->
                val dateStr = log.createdAt?.toDate()?.let { SimpleDateFormat("dd MMM hh:mm a", Locale.US).format(it) }.orEmpty()
                Card(shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BlueSemantic.border), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${log.action} • ${log.fileName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("${log.studentName} • ${log.actorEmail} • $dateStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

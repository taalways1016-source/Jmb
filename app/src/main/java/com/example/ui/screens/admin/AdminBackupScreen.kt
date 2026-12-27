package com.example.ui.screens.admin

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.BackupLog
import com.example.data.model.NotificationDeliveryLog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminBackupScreen(
    backupLogs: List<BackupLog>,
    deliveryLogs: List<NotificationDeliveryLog>,
    lastExportedFile: File?,
    isBusy: Boolean,
    instituteName: String = "Jamiah Muhammadia Badaria",
    onExportBackupJson: () -> Unit,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    var tab by remember { mutableIntStateOf(0) }

    JmbPortalShell(
        portalTitle = "Backup, Recovery & Delivery Logs",
        instituteName = instituteName,
        tagline = "Safe JSON Exports & Notification Health",
        navItems = listOf(
            JmbNavEntry("backups", "Backups (${backupLogs.size})", Icons.Rounded.Backup, "bkp_tab_backups") { tab = 0 },
            JmbNavEntry("delivery", "FCM Logs (${deliveryLogs.size})", Icons.Rounded.NotificationsActive, "bkp_tab_delivery") { tab = 1 },
        ),
        selectedNavId = if (tab == 0) "backups" else "delivery",
        isBusy = isBusy,
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "admin_backup_screen"
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())
        ) {
            if (tab == 0) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = JmbPortalPalette.SubmittedFg)
                                Text("Institutional Data Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                            }
                            Text(
                                "Exports students, teachers, classes, fees, attendance, exams, results, portals, departments, approvals, tasks, and settings into a portable JSON file.",
                                style = MaterialTheme.typography.bodySmall,
                                color = JmbPortalPalette.mutedTextColor()
                            )
                            Button(
                                onClick = onExportBackupJson,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("bkp_export_json_btn")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBusy) "Exporting Backup..." else "Export Full JSON Backup Now")
                            }
                            if (lastExportedFile != null && lastExportedFile.exists()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                lastExportedFile
                                            )
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(send, "Share JMB Backup JSON"))
                                        }.onFailure { err ->
                                            Toast.makeText(context, "Unable to share backup: ${err.message}", Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share ${lastExportedFile.name}")
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(color = JmbPortalPalette.subCardSurface(), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Backward-Compatible Migration Status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Schema V27 preserves all existing V24/V26 records, student documents (JMB Native Storage), results, and user accounts. New fields safely default without resetting data.", style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                        }
                    }
                }

                if (backupLogs.isEmpty()) {
                    item { EmptyStateCard("No Backup Logs Yet", "Run a manual JSON backup above to create your first verified backup log.") }
                } else {
                    items(backupLogs, key = { it.id }) { log ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                            border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.fileName.ifBlank { log.backupType }, fontWeight = FontWeight.SemiBold)
                                    val ts = log.createdAt?.toDate()?.let { fmt.format(it) } ?: "Just now"
                                    Text("${log.recordCount} records • ${log.sizeBytes / 1024} KB • $ts", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                }
                                StatusPill(log.status, JmbPortalPalette.SubmittedBg, JmbPortalPalette.SubmittedFg)
                            }
                        }
                    }
                }
            } else {
                if (deliveryLogs.isEmpty()) {
                    item { EmptyStateCard("No Server Delivery Logs Yet", "Deploy Cloud Functions to automatically deliver scheduled attendance alerts when the app is closed and log delivery results here.") }
                } else {
                    items(deliveryLogs, key = { it.id }) { log ->
                        val (bg, fg) = when (log.status) {
                            "DELIVERED" -> JmbPortalPalette.SubmittedBg to JmbPortalPalette.SubmittedFg
                            "FAILED" -> JmbPortalPalette.DangerBg to JmbPortalPalette.DangerFg
                            else -> JmbPortalPalette.CheckedBg to JmbPortalPalette.CheckedFg
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                            border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.dedupeKey.ifBlank { log.notificationId }, fontWeight = FontWeight.SemiBold)
                                    Text("Sent: ${log.sentCount} • Failed: ${log.failedCount} • Roles: ${log.targetRoles.joinToString(",")}", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                    if (log.errorMessage.isNotBlank()) Text(log.errorMessage, style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.DangerFg)
                                }
                                StatusPill(log.status, bg, fg)
                            }
                        }
                    }
                }
            }
        }
    }
}

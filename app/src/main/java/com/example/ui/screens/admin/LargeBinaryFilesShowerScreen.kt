package com.example.ui.screens.admin

import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.ui.components.SectionCard
import com.example.ui.theme.BlueSemantic
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun LargeBinaryFilesShowerScreen(
    documents: List<StudentDocument>,
    isBusy: Boolean,
    onImportBinaryFile: (String, ByteArray) -> Unit,
    onPreviewDoc: (StudentDocument) -> Unit,
    onDownloadDoc: (StudentDocument) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, PDF, IMAGE, VAULT
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val resolver = context.contentResolver
            var displayName = "imported_file_${System.currentTimeMillis()}"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                }
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            require(bytes.isNotEmpty()) { "Selected file is empty or could not be read." }
            onImportBinaryFile(displayName, bytes)
            Toast.makeText(context, "Imported $displayName (${StudentDocumentDefaults.formatFileSize(bytes.size.toLong())}).", Toast.LENGTH_SHORT).show()
        }.onFailure { err ->
            Toast.makeText(context, err.message ?: "Failed to import selected file.", Toast.LENGTH_LONG).show()
        }
    }

    val filteredDocs = remember(documents, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        documents.filter { doc ->
            val matchQuery = q.isBlank() ||
                doc.fileName.lowercase(Locale.ROOT).contains(q) ||
                doc.studentName.lowercase(Locale.ROOT).contains(q) ||
                doc.rollNumber.lowercase(Locale.ROOT).contains(q) ||
                doc.categoryName.lowercase(Locale.ROOT).contains(q)
            val matchFilter = when (selectedFilter) {
                "PDF" -> doc.isPdf
                "IMAGE" -> doc.isImage
                "VAULT" -> doc.isJmbVaultBacked
                else -> true
            }
            matchQuery && matchFilter
        }.sortedByDescending { it.fileSizeBytes }
    }

    val totalBytes = documents.sumOf { it.fileSizeBytes }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("large_binary_files_shower_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Header
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BlueSemantic.cyanTint),
                border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BlueSemantic.cyanAccent,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Large Binary Files Shower",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = BlueSemantic.cyanOnTint
                            )
                            Text(
                                text = "Inspect & Manage Document Blobs • JMB Document Vault • Total: ${StudentDocumentDefaults.formatFileSize(totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                documentPickerLauncher.launch(arrayOf("application/pdf", "image/*", "*/*"))
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("import_binary_files_btn")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = BlueSemantic.cyanAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Binary File", color = BlueSemantic.cyanOnTint)
                        }
                    }
                }
            }
        }

        // Filter & Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search binary files by name, student, or roll #...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("binary_files_search_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ALL" to "All Files", "PDF" to "PDFs", "IMAGE" to "Images", "VAULT" to "JMB Vault").forEach { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        // Files List
        if (filteredDocs.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Inbox, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        Text("No Binary Files Found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Import binary files or upload documents to view them here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(filteredDocs, key = { it.id }) { doc ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BlueSemantic.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("binary_file_card_${doc.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (doc.isGoogleDriveBacked) BlueSemantic.cyanTint else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = doc.fileTypeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (doc.isGoogleDriveBacked) BlueSemantic.cyanOnTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.fileName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${StudentDocumentDefaults.formatFileSize(doc.fileSizeBytes)} • Student: ${doc.studentName} (${doc.rollNumber}) • ${if (doc.isJmbVaultBacked) "JMB Vault" else if (doc.isGoogleDriveBacked) "Legacy (Migrate)" else doc.storageMode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { onPreviewDoc(doc) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Preview")
                            }
                            TextButton(
                                onClick = { onDownloadDoc(doc) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Download")
                            }
                        }
                    }
                }
            }
        }
    }
}

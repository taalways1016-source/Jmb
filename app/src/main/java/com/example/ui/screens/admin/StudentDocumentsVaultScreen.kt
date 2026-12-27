package com.example.ui.screens.admin

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentSettings
import com.example.data.model.DocumentUploadProgress
import com.example.data.model.DocumentVerificationStatus
import com.example.ui.components.UniversalDeleteIconButton
import com.example.ui.components.UniversalDownloadIconButton
import com.example.data.model.InstituteClass
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.VaultCategoryGroup
import com.example.ui.components.BlueSearchBar
import com.example.ui.components.DocumentPreviewModal
import com.example.ui.components.DocumentUploadProgressBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.util.PreparedDocumentUpload
import com.example.util.StudentDocumentFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PICKER_MIME_FILTERS = arrayOf(
    "application/pdf",
    "image/*",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "text/plain",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CentralDocumentVaultScreen(
    students: List<Student>,
    classes: List<InstituteClass>,
    categories: List<DocumentCategory>,
    docSettings: DocumentSettings,
    allDocuments: List<StudentDocument>,
    academicSession: String,
    isBusy: Boolean,
    uploadProgress: DocumentUploadProgress? = null,
    onClearUploadProgress: () -> Unit = {},
    onUploadOrReplace: (Student, DocumentCategory, String, PreparedDocumentUpload, String, Boolean, StudentDocument?) -> Unit,
    onReviewDocument: (StudentDocument, DocumentVerificationStatus, String, String, Boolean) -> Unit,
    onDeleteDocument: (StudentDocument) -> Unit,
    onLoadDocumentBytes: suspend (StudentDocument) -> Result<ByteArray>,
    onSaveCustomCategory: (String, String) -> Unit,
    onDeleteCustomCategory: (String) -> Unit,
    onSaveMandatoryCategories: (List<String>) -> Unit,
    initialFocusStudentId: String? = null,
    onOpenScannerForStudent: ((Student) -> Unit)? = null,
    onOpenStorageDashboard: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedClassFilter by remember { mutableStateOf("ALL") }
    var selectedSessionFilter by remember { mutableStateOf("ALL") }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var activeVaultTab by remember { mutableIntStateOf(0) } // 0 = Categories, 1 = All Files, 2 = Missing Report

    val selectedDocIds = remember { mutableStateListOf<String>() }
    var isExportingBulk by remember { mutableStateOf(false) }

    var activeStudentForDocs by remember(initialFocusStudentId, students) {
        mutableStateOf(
            if (!initialFocusStudentId.isNullOrBlank()) students.firstOrNull { it.id == initialFocusStudentId }
            else null
        )
    }
    var showPickStudentToUploadDialog by remember { mutableStateOf(false) }
    var previewDoc by remember { mutableStateOf<StudentDocument?>(null) }
    var reviewDoc by remember { mutableStateOf<StudentDocument?>(null) }
    var deleteConfirmDoc by remember { mutableStateOf<StudentDocument?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val availableSessions = remember(allDocuments, academicSession) {
        (allDocuments.map { it.academicSession }.filter { it.isNotBlank() } + academicSession)
            .distinct()
            .sortedDescending()
    }

    val missingReport = remember(students, categories, docSettings, allDocuments) {
        StudentDocumentDefaults.computeMissingDocumentsReport(
            students = students,
            allCategories = categories,
            mandatoryCategoryIds = docSettings.mandatoryCategoryIds,
            allDocs = allDocuments,
        )
    }

    val filteredDocs = remember(
        allDocuments, searchQuery, selectedClassFilter, selectedSessionFilter,
        selectedCategoryFilter, selectedStatusFilter
    ) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        allDocuments.filter { doc ->
            val matchQuery = q.isBlank() ||
                doc.studentName.lowercase(Locale.ROOT).contains(q) ||
                doc.studentId.lowercase(Locale.ROOT).contains(q) ||
                doc.rollNumber.lowercase(Locale.ROOT).contains(q) ||
                doc.fileName.lowercase(Locale.ROOT).contains(q) ||
                doc.categoryName.lowercase(Locale.ROOT).contains(q)
            val matchClass = selectedClassFilter == "ALL" || doc.className == selectedClassFilter
            val matchSession = selectedSessionFilter == "ALL" || doc.academicSession == selectedSessionFilter
            val matchCat = selectedCategoryFilter == "ALL" || doc.categoryId == selectedCategoryFilter
            val matchStatus = selectedStatusFilter == "ALL" || doc.status.storageValue == selectedStatusFilter
            matchQuery && matchClass && matchSession && matchCat && matchStatus
        }
    }

    val verifiedCount = allDocuments.count { it.status == DocumentVerificationStatus.VERIFIED }
    val pendingCount = allDocuments.count { it.status == DocumentVerificationStatus.UPLOADED }
    val rejectedCount = allDocuments.count { it.status == DocumentVerificationStatus.REJECTED }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize()
                .testTag("central_document_vault_screen"),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Hero Cyan Vault Header
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = BlueSemantic.cyanTint),
                    border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = BlueSemantic.cyanAccent,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "JMB Document Vault",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = BlueSemantic.cyanOnTint
                                )
                                Text(
                                    text = "JMB Native Storage • Permanent Student ID folders • Smart Scanner",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VaultKpiBox("Files", "${allDocuments.size}", BlueSemantic.cyanAccent, Modifier.weight(1f))
                            VaultKpiBox("Verified", "$verifiedCount", StatusPresent, Modifier.weight(1f))
                            VaultKpiBox("Uploaded", "$pendingCount", PrimaryBlue, Modifier.weight(1f))
                            VaultKpiBox("Rejected", "$rejectedCount", StatusAbsent, Modifier.weight(1f))
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val firstStu = activeStudentForDocs ?: students.firstOrNull()
                                    if (firstStu != null && onOpenScannerForStudent != null) {
                                        onOpenScannerForStudent(firstStu)
                                    } else {
                                        showPickStudentToUploadDialog = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("doc_vault_scan_document_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("SCAN DOCUMENT", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { showPickStudentToUploadDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BlueSemantic.cyanAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("doc_vault_quick_upload_btn")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Upload Document", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { showSettingsDialog = true },
                                border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("doc_vault_settings_btn")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp), tint = BlueSemantic.cyanAccent)
                                Spacer(Modifier.width(6.dp))
                                Text("Categories & Rules", color = BlueSemantic.cyanOnTint)
                            }
                        }
                    }
                }
            }

            // JMB Document Vault — Native Private Storage banner (Google Drive & Firebase Storage removed)
            item {
                val legacyDriveCount = remember(allDocuments) { allDocuments.count { it.isGoogleDriveBacked } }
                val totalVaultBytes = remember(allDocuments) { allDocuments.sumOf { it.fileSizeBytes.coerceAtLeast(0L) } }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusPresentBg),
                    border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().testTag("doc_vault_private_storage_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = StatusPresent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "JMB Document Vault • Private Storage",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = StatusPresent
                            )
                            Text(
                                text = "${allDocuments.size} file(s) • ${StudentDocumentDefaults.formatFileSize(totalVaultBytes)} stored privately inside JMB (PDF, Images, DOC/DOCX, XLS/XLSX)." +
                                    (if (legacyDriveCount > 0) " • $legacyDriveCount legacy file(s) ready to migrate." else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (onOpenStorageDashboard != null) {
                            OutlinedButton(
                                onClick = onOpenStorageDashboard,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("open_storage_dashboard_from_vault_btn")
                            ) {
                                Text("Storage", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Live Upload Progress Banner
            if (uploadProgress != null) {
                item {
                    DocumentUploadProgressBanner(
                        progress = uploadProgress,
                        onDismiss = onClearUploadProgress
                    )
                }
            }

            // 2. Clean Tab Strip: Categories | All Files | Missing Report
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VaultFilterChip(
                        selected = activeVaultTab == 0,
                        label = "Categories (${categories.size})",
                        onClick = { activeVaultTab = 0 },
                        testTag = "doc_vault_tab_categories"
                    )
                    VaultFilterChip(
                        selected = activeVaultTab == 1,
                        label = "All Files (${allDocuments.size})",
                        onClick = { activeVaultTab = 1 },
                        testTag = "doc_vault_tab_all"
                    )
                    VaultFilterChip(
                        selected = activeVaultTab == 2,
                        label = "Missing Report (${missingReport.size})",
                        onClick = { activeVaultTab = 2 },
                        testTag = "doc_vault_tab_missing"
                    )
                }
            }

            when (activeVaultTab) {
                0 -> {
                    // Organized Category Grid (1 col phones, 2 col tablets, 3 col wide/desktop)
                    item {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val columns = when {
                                maxWidth >= 900.dp -> 3
                                maxWidth >= 560.dp -> 2
                                else -> 1
                            }
                            val rows = categories.chunked(columns)
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                rows.forEach { rowCats ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowCats.forEach { cat ->
                                            val docsInCat = allDocuments.filter { it.categoryId == cat.id }
                                            Box(modifier = Modifier.weight(1f)) {
                                                VaultCategoryOverviewCard(
                                                    category = cat,
                                                    isRequired = cat.id in docSettings.mandatoryCategoryIds,
                                                    docs = docsInCat,
                                                    onOpenCategory = {
                                                        selectedCategoryFilter = cat.id
                                                        activeVaultTab = 1
                                                    },
                                                    onUploadHere = {
                                                        showPickStudentToUploadDialog = true
                                                    }
                                                )
                                            }
                                        }
                                        repeat(columns - rowCats.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BlueSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "Search student name, roll #, permanent ID, category, or file..."
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("ALL", "UPLOADED", "VERIFIED", "REJECTED").forEach { st ->
                                    VaultFilterChip(
                                        selected = selectedStatusFilter == st,
                                        label = if (st == "ALL") "All Status" else st.lowercase().replaceFirstChar { it.uppercase() },
                                        onClick = { selectedStatusFilter = st }
                                    )
                                }
                                classes.map { it.name }.distinct().forEach { cls ->
                                    VaultFilterChip(
                                        selected = selectedClassFilter == cls,
                                        label = cls,
                                        onClick = { selectedClassFilter = if (selectedClassFilter == cls) "ALL" else cls }
                                    )
                                }
                                availableSessions.forEach { sess ->
                                    VaultFilterChip(
                                        selected = selectedSessionFilter == sess,
                                        label = sess,
                                        onClick = { selectedSessionFilter = if (selectedSessionFilter == sess) "ALL" else sess }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VaultFilterChip(
                                    selected = selectedCategoryFilter == "ALL",
                                    label = "All Categories",
                                    onClick = { selectedCategoryFilter = "ALL" }
                                )
                                categories.forEach { cat ->
                                    VaultFilterChip(
                                        selected = selectedCategoryFilter == cat.id,
                                        label = cat.name,
                                        onClick = { selectedCategoryFilter = if (selectedCategoryFilter == cat.id) "ALL" else cat.id }
                                    )
                                }
                            }
                        }
                    }

                    if (selectedDocIds.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = BlueSemantic.cyanTint),
                                border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${selectedDocIds.size} selected", fontWeight = FontWeight.Bold, color = BlueSemantic.cyanOnTint)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = { selectedDocIds.clear() },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Clear") }
                                        Button(
                                            enabled = !isExportingBulk,
                                            colors = ButtonDefaults.buttonColors(containerColor = BlueSemantic.cyanAccent),
                                            onClick = {
                                                val picked = allDocuments.filter { it.id in selectedDocIds }
                                                isExportingBulk = true
                                                scope.launch {
                                                    val loaded = mutableListOf<Pair<StudentDocument, ByteArray>>()
                                                    picked.forEach { d ->
                                                        onLoadDocumentBytes(d).onSuccess { loaded.add(d to it) }
                                                    }
                                                    val res = withContext(Dispatchers.IO) {
                                                        StudentDocumentFileHelper.exportBulkDocumentsZip(context, loaded)
                                                    }
                                                    isExportingBulk = false
                                                    res.onSuccess {
                                                        Toast.makeText(
                                                            context,
                                                            "Exported ${loaded.size} document(s) ZIP to Downloads/JamiahBadaria/Documents.",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                        selectedDocIds.clear()
                                                    }.onFailure { e ->
                                                        Toast.makeText(context, e.message ?: "ZIP export failed.", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("doc_vault_bulk_zip_btn")
                                        ) {
                                            if (isExportingBulk) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                            } else {
                                                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Text("Bulk ZIP")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredDocs.isEmpty()) {
                        item {
                            VaultEmptyActionCard(
                                title = "No Documents Found",
                                subtitle = if (allDocuments.isEmpty()) {
                                    "This vault has no uploaded documents yet. Upload a student's photograph, B-Form, CNIC, or academic record to get started."
                                } else {
                                    "No documents match your active search or category filter."
                                },
                                actionLabel = "Upload Document",
                                onAction = { showPickStudentToUploadDialog = true },
                                onResetFilters = if (selectedCategoryFilter != "ALL" || selectedStatusFilter != "ALL" || searchQuery.isNotBlank()) {
                                    {
                                        searchQuery = ""
                                        selectedCategoryFilter = "ALL"
                                        selectedStatusFilter = "ALL"
                                        selectedClassFilter = "ALL"
                                        selectedSessionFilter = "ALL"
                                    }
                                } else null
                            )
                        }
                    } else {
                        item {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val columns = if (maxWidth >= 720.dp) 2 else 1
                                val chunked = filteredDocs.chunked(columns)
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    chunked.forEach { rowDocs ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            rowDocs.forEach { doc ->
                                                val checked = doc.id in selectedDocIds
                                                Box(modifier = Modifier.weight(1f)) {
                                                    VaultDocumentItemCard(
                                                        doc = doc,
                                                        selected = checked,
                                                        onToggleSelect = {
                                                            if (checked) selectedDocIds.remove(doc.id) else selectedDocIds.add(doc.id)
                                                        },
                                                        onPreview = { previewDoc = doc },
                                                        onDownload = {
                                                            scope.launch {
                                                                onLoadDocumentBytes(doc).onSuccess { bytes ->
                                                                    withContext(Dispatchers.IO) {
                                                                        StudentDocumentFileHelper.exportDocumentToDownloads(context, doc, bytes)
                                                                    }.onSuccess {
                                                                        Toast.makeText(context, "Saved ${doc.fileName} to Downloads/JamiahBadaria/Documents.", Toast.LENGTH_SHORT).show()
                                                                    }.onFailure { e ->
                                                                        Toast.makeText(context, e.message ?: "Download failed.", Toast.LENGTH_SHORT).show()
                                                                    }
                                                                }.onFailure { e ->
                                                                    Toast.makeText(context, e.message ?: "Could not download file.", Toast.LENGTH_LONG).show()
                                                                }
                                                            }
                                                        },
                                                        onReview = { reviewDoc = doc },
                                                        onOpenStudentDocs = {
                                                            activeStudentForDocs = students.firstOrNull { it.id == doc.studentId }
                                                        },
                                                        onDelete = { deleteConfirmDoc = doc },
                                                    )
                                                }
                                            }
                                            if (columns == 2 && rowDocs.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (missingReport.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "All Required Documents Complete",
                                subtitle = "Every registered student has uploaded all mandatory documents with no pending rejections.",
                                icon = Icons.Rounded.CheckCircle
                            )
                        }
                    } else {
                        items(missingReport, key = { it.student.id }) { row ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, BlueSemantic.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StudentAvatar(
                                        name = row.student.name,
                                        photoBase64 = row.student.photoBase64,
                                        photoUrl = row.student.photoUrl,
                                        size = 76.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(row.student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Roll: ${row.student.rollNumber} • ${row.student.className}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Missing: ${row.summary.missingCategories.joinToString(", ") { it.name }.ifBlank { "None" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (row.summary.missingCount > 0) StatusAbsent else StatusWarning
                                        )
                                        if (row.summary.rejectedCount > 0) {
                                            Text(
                                                "${row.summary.rejectedCount} rejected document(s) require replacement",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusAbsent
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { activeStudentForDocs = row.student },
                                        colors = ButtonDefaults.buttonColors(containerColor = BlueSemantic.cyanAccent),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("missing_report_manage_${row.student.id}")
                                    ) {
                                        Text("Upload")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPickStudentToUploadDialog) {
        PickStudentForDocumentDialog(
            students = students,
            onDismiss = { showPickStudentToUploadDialog = false },
            onSelectStudent = { stu ->
                showPickStudentToUploadDialog = false
                activeStudentForDocs = stu
            }
        )
    }

    activeStudentForDocs?.let { stu ->
        StudentDocumentsProfileDialog(
            student = stu,
            academicSession = academicSession,
            categories = categories,
            mandatoryCategoryIds = docSettings.mandatoryCategoryIds,
            studentDocuments = allDocuments.filter { it.studentId == stu.id },
            isReadOnly = false,
            isBusy = isBusy,
            uploadProgress = uploadProgress,
            onClearUploadProgress = onClearUploadProgress,
            onDismiss = { activeStudentForDocs = null },
            onUploadOrReplace = { cat, prepared, notes, allowStudent, replacing ->
                onUploadOrReplace(stu, cat, academicSession, prepared, notes, allowStudent, replacing)
            },
            onReviewDocument = onReviewDocument,
            onDeleteDocument = onDeleteDocument,
            onLoadDocumentBytes = onLoadDocumentBytes,
        )
    }

    previewDoc?.let { doc ->
        DocumentPreviewModal(
            doc = doc,
            onLoadBytes = onLoadDocumentBytes,
            onDismiss = { previewDoc = null },
        )
    }

    reviewDoc?.let { doc ->
        DocumentReviewDialog(
            doc = doc,
            onDismiss = { reviewDoc = null },
            onConfirm = { st, notes, reason, allowStudent ->
                onReviewDocument(doc, st, notes, reason, allowStudent)
                reviewDoc = null
            }
        )
    }

    deleteConfirmDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { deleteConfirmDoc = null },
            title = { Text("Delete Student Document?") },
            text = { Text("Permanently remove '${doc.fileName}' (${doc.categoryName}) for ${doc.studentName} from JMB Document Vault? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDocument(doc)
                        deleteConfirmDoc = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmDoc = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            }
        )
    }

    if (showSettingsDialog) {
        DocumentSettingsAndCategoriesDialog(
            categories = categories,
            mandatoryIds = docSettings.mandatoryCategoryIds,
            onDismiss = { showSettingsDialog = false },
            onSaveMandatory = { ids -> onSaveMandatoryCategories(ids) },
            onAddCategory = { name, urdu -> onSaveCustomCategory(name, urdu) },
            onDeleteCategory = { id -> onDeleteCustomCategory(id) },
        )
    }
}

@Composable
private fun VaultFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = BlueSemantic.cyanAccent,
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White,
        ),
        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    )
}

@Composable
private fun VaultCategoryOverviewCard(
    category: DocumentCategory,
    isRequired: Boolean,
    docs: List<StudentDocument>,
    onOpenCategory: () -> Unit,
    onUploadHere: () -> Unit,
) {
    val verified = docs.count { it.status == DocumentVerificationStatus.VERIFIED }
    val group = remember(category) { StudentDocumentDefaults.groupForCategory(category) }
    val icon = remember(group) { categoryGroupIcon(group) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (docs.isNotEmpty()) BlueSemantic.cyanBorder else BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenCategory)
            .testTag("vault_category_card_${category.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BlueSemantic.cyanTint,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = BlueSemantic.cyanAccent, modifier = Modifier.size(22.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (category.urduLabel.isNotBlank()) {
                        Text(
                            text = category.urduLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isRequired) {
                    StatusPill("Required", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (docs.isEmpty()) "0 files" else "${docs.size} file(s) • $verified verified",
                    containerColor = if (docs.isEmpty()) MaterialTheme.colorScheme.surfaceVariant else BlueSemantic.cyanTint,
                    contentColor = if (docs.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else BlueSemantic.cyanOnTint
                )
                TextButton(
                    onClick = if (docs.isEmpty()) onUploadHere else onOpenCategory,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (docs.isEmpty()) "Upload" else "Browse",
                        color = BlueSemantic.cyanAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultEmptyActionCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    onResetFilters: (() -> Unit)? = null,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_empty_state_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = BlueSemantic.cyanTint,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = BlueSemantic.cyanAccent, modifier = Modifier.size(32.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onResetFilters != null) {
                    OutlinedButton(onClick = onResetFilters, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Reset Filters")
                    }
                }
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = BlueSemantic.cyanAccent),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun PickStudentForDocumentDialog(
    students: List<Student>,
    onDismiss: () -> Unit,
    onSelectStudent: (Student) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(students, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        students.filter {
            q.isBlank() ||
                it.name.lowercase(Locale.ROOT).contains(q) ||
                it.rollNumber.lowercase(Locale.ROOT).contains(q) ||
                it.className.lowercase(Locale.ROOT).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Student to Upload Document") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BlueSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search student name or roll #..."
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = "No registered students match your search.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { stu ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, BlueSemantic.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectStudent(stu) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StudentAvatar(name = stu.name, photoBase64 = stu.photoBase64, photoUrl = stu.photoUrl, size = 48.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stu.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Roll ${stu.rollNumber} • ${stu.className}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = BlueSemantic.cyanAccent)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
        }
    )
}

@Composable
fun StudentDocumentsProfileDialog(
    student: Student,
    academicSession: String,
    categories: List<DocumentCategory>,
    mandatoryCategoryIds: List<String>,
    studentDocuments: List<StudentDocument>,
    isReadOnly: Boolean,
    isBusy: Boolean,
    isLoadingDocuments: Boolean = false,
    documentsError: String? = null,
    onRetryLoadDocuments: () -> Unit = {},
    uploadProgress: DocumentUploadProgress? = null,
    onClearUploadProgress: () -> Unit = {},
    onDismiss: () -> Unit,
    onUploadOrReplace: (DocumentCategory, PreparedDocumentUpload, String, Boolean, StudentDocument?) -> Unit = { _, _, _, _, _ -> },
    onReviewDocument: (StudentDocument, DocumentVerificationStatus, String, String, Boolean) -> Unit = { _, _, _, _, _ -> },
    onDeleteDocument: (StudentDocument) -> Unit = {},
    onLoadDocumentBytes: suspend (StudentDocument) -> Result<ByteArray>,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingCategory by remember { mutableStateOf<DocumentCategory?>(null) }
    var pendingReplacingDoc by remember { mutableStateOf<StudentDocument?>(null) }
    var pendingPrepared by remember { mutableStateOf<PreparedDocumentUpload?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var prepareErrorMsg by remember { mutableStateOf<String?>(null) }

    var previewDoc by remember { mutableStateOf<StudentDocument?>(null) }
    var reviewDoc by remember { mutableStateOf<StudentDocument?>(null) }
    var deleteDoc by remember { mutableStateOf<StudentDocument?>(null) }
    var historyDoc by remember { mutableStateOf<StudentDocument?>(null) }

    val summary = remember(student.id, categories, mandatoryCategoryIds, studentDocuments) {
        StudentDocumentDefaults.computeChecklistSummary(
            studentId = student.id,
            allCategories = categories,
            mandatoryCategoryIds = mandatoryCategoryIds,
            studentDocs = studentDocuments,
        )
    }

    fun handlePickedUri(uri: Uri?, fallbackExt: String) {
        if (pendingCategory == null) return
        if (uri == null) return
        prepareErrorMsg = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                StudentDocumentFileHelper.prepareUploadFromUri(context, uri, fallbackExt)
            }
            result.onSuccess { prep ->
                pendingPrepared = prep
            }.onFailure { e ->
                val msg = e.message ?: "Selected file could not be read or has an unsupported format."
                prepareErrorMsg = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                pendingCategory = null
                pendingReplacingDoc = null
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedUri(uri, "pdf") }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri, "jpg") }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok) handlePickedUri(pendingCameraUri, "jpg")
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "doc_cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Camera permission is required to capture documents.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchFilePickerFor(cat: DocumentCategory, replacing: StudentDocument?) {
        pendingCategory = cat
        pendingReplacingDoc = replacing
        filePickerLauncher.launch(PICKER_MIME_FILTERS)
    }

    fun launchGalleryFor(cat: DocumentCategory, replacing: StudentDocument?) {
        pendingCategory = cat
        pendingReplacingDoc = replacing
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun launchCameraFor(cat: DocumentCategory, replacing: StudentDocument?) {
        pendingCategory = cat
        pendingReplacingDoc = replacing
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "doc_cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize(0.96f)
                .widthIn(max = 820.dp)
                .testTag("student_docs_profile_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header with student photo & completion progress
                Surface(
                    color = BlueSemantic.cyanTint,
                    border = BorderStroke(1.dp, BlueSemantic.cyanBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudentAvatar(
                            name = student.name,
                            photoBase64 = student.photoBase64,
                            photoUrl = student.photoUrl,
                            size = 80.dp,
                            borderWidth = 2.5.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isReadOnly) "My Permitted Documents" else student.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BlueSemantic.cyanOnTint
                            )
                            Text(
                                text = "Roll ${student.rollNumber} • ${student.className} • ID ${student.id.take(10)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!isReadOnly) {
                                LinearProgressIndicator(
                                    progress = { summary.completionPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (summary.missingCount == 0 && summary.rejectedCount == 0) StatusPresent else BlueSemantic.cyanAccent,
                                    trackColor = BlueSemantic.cyanAccent.copy(alpha = 0.2f)
                                )
                                Text(
                                    text = "${summary.completionPercent}% Complete • ${studentDocuments.size} total file(s) • ${summary.verifiedCount} Verified • ${summary.missingCount} Missing",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("student_docs_close_btn")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close documents")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uploadProgress != null) {
                        item {
                            DocumentUploadProgressBanner(
                                progress = uploadProgress,
                                onDismiss = onClearUploadProgress
                            )
                        }
                    }

                    if (!prepareErrorMsg.isNullOrBlank()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = prepareErrorMsg!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { prepareErrorMsg = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss error")
                                    }
                                }
                            }
                        }
                    }

                    if (isReadOnly) {
                        when {
                            isLoadingDocuments -> {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(20.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(24.dp),
                                                color = BlueSemantic.cyanAccent,
                                                strokeWidth = 2.5.dp
                                            )
                                            Text(
                                                text = "Loading your published documents...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            !documentsError.isNullOrBlank() -> {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                                Text(
                                                    text = documentsError,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = onRetryLoadDocuments,
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Retry Sync")
                                            }
                                        }
                                    }
                                }
                            }

                            studentDocuments.isEmpty() -> {
                                item {
                                    EmptyStateCard(
                                        title = "No Published Documents Yet",
                                        subtitle = "Documents uploaded and shared by the administration will appear here automatically.",
                                        icon = Icons.Rounded.Lock
                                    )
                                }
                            }

                            else -> {
                                items(studentDocuments, key = { it.id }) { doc ->
                                    ReadOnlyStudentDocCard(
                                        doc = doc,
                                        onPreview = { previewDoc = doc },
                                        onDownload = {
                                            scope.launch {
                                                onLoadDocumentBytes(doc).onSuccess { bytes ->
                                                    withContext(Dispatchers.IO) {
                                                        StudentDocumentFileHelper.exportDocumentToDownloads(context, doc, bytes)
                                                    }.onSuccess {
                                                        Toast.makeText(context, "Saved to Downloads/JamiahBadaria/Documents", Toast.LENGTH_SHORT).show()
                                                    }.onFailure { e ->
                                                        Toast.makeText(context, e.message ?: "Download failed.", Toast.LENGTH_SHORT).show()
                                                    }
                                                }.onFailure { e ->
                                                    Toast.makeText(context, e.message ?: "Could not download file.", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        },
                                        onShare = {
                                            scope.launch {
                                                onLoadDocumentBytes(doc).onSuccess { bytes ->
                                                    withContext(Dispatchers.IO) {
                                                        StudentDocumentFileHelper.shareDocument(context, doc.fileName, doc.mimeType, bytes)
                                                    }.onFailure { e ->
                                                        Toast.makeText(context, e.message ?: "Share failed.", Toast.LENGTH_SHORT).show()
                                                    }
                                                }.onFailure { e ->
                                                    Toast.makeText(context, e.message ?: "Could not load file to share.", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        items(categories, key = { it.id }) { cat ->
                            val isRequired = cat.id in mandatoryCategoryIds
                            val docsForCat = studentDocuments.filter { it.categoryId == cat.id }
                            CategoryDocumentRowCard(
                                category = cat,
                                isRequired = isRequired,
                                docs = docsForCat,
                                isBusy = isBusy,
                                onAddFile = { launchFilePickerFor(cat, null) },
                                onAddGallery = { launchGalleryFor(cat, null) },
                                onAddCamera = { launchCameraFor(cat, null) },
                                onReplaceDoc = { existing -> launchFilePickerFor(cat, existing) },
                                onPreviewDoc = { previewDoc = it },
                                onDownloadDoc = { d ->
                                    scope.launch {
                                        onLoadDocumentBytes(d).onSuccess { bytes ->
                                            withContext(Dispatchers.IO) {
                                                StudentDocumentFileHelper.exportDocumentToDownloads(context, d, bytes)
                                            }.onSuccess {
                                                Toast.makeText(context, "Saved to Downloads/JamiahBadaria/Documents.", Toast.LENGTH_SHORT).show()
                                            }.onFailure { e ->
                                                Toast.makeText(context, e.message ?: "Download failed.", Toast.LENGTH_SHORT).show()
                                            }
                                        }.onFailure { e ->
                                            Toast.makeText(context, e.message ?: "Could not load document.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                onReviewDoc = { reviewDoc = it },
                                onHistoryDoc = { historyDoc = it },
                                onDeleteDoc = { deleteDoc = it },
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingPrepared != null && pendingCategory != null) {
        UploadDocumentConfirmDialog(
            category = pendingCategory!!,
            prepared = pendingPrepared!!,
            replacingDoc = pendingReplacingDoc,
            onDismiss = {
                pendingPrepared = null
                pendingCategory = null
                pendingReplacingDoc = null
            },
            onConfirm = { notes, allowStudent ->
                onUploadOrReplace(pendingCategory!!, pendingPrepared!!, notes, allowStudent, pendingReplacingDoc)
                pendingPrepared = null
                pendingCategory = null
                pendingReplacingDoc = null
            }
        )
    }

    previewDoc?.let { DocumentPreviewModal(it, onLoadDocumentBytes) { previewDoc = null } }

    reviewDoc?.let { doc ->
        DocumentReviewDialog(doc, onDismiss = { reviewDoc = null }) { st, notes, reason, allow ->
            onReviewDocument(doc, st, notes, reason, allow)
            reviewDoc = null
        }
    }

    deleteDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { deleteDoc = null },
            title = { Text("Delete Document?") },
            text = { Text("Delete '${doc.fileName}' (${doc.categoryName}) permanently from JMB Document Vault?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDocument(doc)
                        deleteDoc = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteDoc = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
        )
    }

    historyDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { historyDoc = null },
            title = { Text("Version History • ${doc.categoryName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (doc.versionHistory.isEmpty()) {
                        Text("No previous versions recorded yet.")
                    } else {
                        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
                        doc.versionHistory.forEachIndexed { idx, v ->
                            Text(
                                "${idx + 1}. ${v.fileName} (${StudentDocumentDefaults.formatFileSize(v.fileSizeBytes)}) • ${v.status}\n${sdf.format(Date(v.uploadedAtMillis))} by ${v.uploadedBy.ifBlank { "Admin" }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            HorizontalDivider(color = BlueSemantic.divider)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { historyDoc = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun VaultKpiBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun DocumentStatusBadge(status: DocumentVerificationStatus) {
    val (bg, fg) = when (status) {
        DocumentVerificationStatus.VERIFIED -> StatusPresentBg to StatusPresent
        DocumentVerificationStatus.UPLOADED -> BlueSemantic.cyanTint to BlueSemantic.cyanOnTint
        DocumentVerificationStatus.REJECTED -> StatusAbsentBg to StatusAbsent
        DocumentVerificationStatus.MISSING -> StatusWarningBg to StatusWarning
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultDocumentItemCard(
    doc: StudentDocument,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    onReview: () -> Unit,
    onOpenStudentDocs: () -> Unit,
    onDelete: () -> Unit,
) {
    val dateText = remember(doc.updatedAt) {
        doc.updatedAt?.toDate()?.let { SimpleDateFormat("dd MMM yyyy", Locale.US).format(it) } ?: "—"
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BlueSemantic.cyanAccent else BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_doc_card_${doc.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Checkbox(checked = selected, onCheckedChange = { onToggleSelect() })
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (doc.isPdf) StatusAbsentBg else BlueSemantic.cyanTint,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                doc.isPdf -> Icons.Rounded.PictureAsPdf
                                doc.isImage -> Icons.Rounded.Image
                                else -> Icons.Rounded.Description
                            },
                            contentDescription = null,
                            tint = if (doc.isPdf) StatusAbsent else BlueSemantic.cyanAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(doc.categoryName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${doc.studentName} • Roll ${doc.rollNumber} • ${doc.className}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${doc.fileName} (${doc.fileTypeBadge} • ${StudentDocumentDefaults.formatFileSize(doc.fileSizeBytes)}) • $dateText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DocumentStatusBadge(doc.status)
            }
            if (doc.rejectionReason.isNotBlank()) {
                Text("Rejection: ${doc.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = StatusAbsent)
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = if (doc.allowStudentAccess) "Shared" else "Private",
                    containerColor = if (doc.allowStudentAccess) StatusPresentBg else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (doc.allowStudentAccess) StatusPresent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    text = when {
                        doc.isJmbVaultBacked && doc.migratedFromLegacy -> "Migrated to JMB Vault"
                        doc.storageMode == StudentDocument.STORAGE_CHUNKED -> "JMB Vault (${doc.chunkCount.coerceAtLeast(1)} chunks)"
                        doc.storageMode == StudentDocument.STORAGE_INLINE -> "JMB Vault"
                        doc.isGoogleDriveBacked -> "Legacy (Migrate)"
                        else -> "Archival Record"
                    },
                    containerColor = if (doc.isGoogleDriveBacked) StatusWarningBg else BlueSemantic.cyanTint,
                    contentColor = if (doc.isGoogleDriveBacked) StatusWarning else BlueSemantic.cyanOnTint
                )
                TextButton(onClick = onPreview, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = BlueSemantic.cyanAccent)
                    Spacer(Modifier.width(4.dp))
                    Text("Preview", color = BlueSemantic.cyanAccent)
                }
                TextButton(onClick = onDownload, modifier = Modifier.heightIn(min = 48.dp)) { Text("Download") }
                TextButton(onClick = onReview, modifier = Modifier.heightIn(min = 48.dp)) { Text("Verify") }
                TextButton(onClick = onOpenStudentDocs, modifier = Modifier.heightIn(min = 48.dp)) { Text("Student") }
                UniversalDeleteIconButton(
                    onClick = onDelete,
                    testTag = "delete_vault_doc_${doc.id}"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryDocumentRowCard(
    category: DocumentCategory,
    isRequired: Boolean,
    docs: List<StudentDocument>,
    isBusy: Boolean,
    onAddFile: () -> Unit,
    onAddGallery: () -> Unit,
    onAddCamera: () -> Unit,
    onReplaceDoc: (StudentDocument) -> Unit,
    onPreviewDoc: (StudentDocument) -> Unit,
    onDownloadDoc: (StudentDocument) -> Unit,
    onReviewDoc: (StudentDocument) -> Unit,
    onHistoryDoc: (StudentDocument) -> Unit,
    onDeleteDoc: (StudentDocument) -> Unit,
) {
    val categoryStatus = when {
        docs.isEmpty() -> DocumentVerificationStatus.MISSING
        docs.any { it.status == DocumentVerificationStatus.VERIFIED } -> DocumentVerificationStatus.VERIFIED
        docs.any { it.status == DocumentVerificationStatus.UPLOADED } -> DocumentVerificationStatus.UPLOADED
        else -> DocumentVerificationStatus.REJECTED
    }
    val group = remember(category) { StudentDocumentDefaults.groupForCategory(category) }
    val groupIcon = remember(group) { categoryGroupIcon(group) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (docs.isNotEmpty()) BlueSemantic.cyanBorder else BlueSemantic.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_doc_category_card_${category.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BlueSemantic.cyanTint,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(groupIcon, contentDescription = null, tint = BlueSemantic.cyanAccent, modifier = Modifier.size(20.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(category.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (isRequired) {
                            StatusPill("Required", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (category.urduLabel.isNotBlank()) {
                            Text(category.urduLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (docs.isNotEmpty()) {
                            Text(
                                "• ${docs.size} file(s)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BlueSemantic.cyanOnTint
                            )
                        }
                    }
                }
                DocumentStatusBadge(categoryStatus)
            }

            // Add new document buttons (supports uploading MULTIPLE documents per category!)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onAddFile,
                    border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = BlueSemantic.cyanAccent)
                    Spacer(Modifier.width(6.dp))
                    Text(if (docs.isEmpty()) "Add File / PDF" else "+ Add Another", color = BlueSemantic.cyanOnTint)
                }
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onAddGallery,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onAddCamera,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
            }

            if (docs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No files uploaded in ${category.name} yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    docs.forEach { d ->
                        val updated = d.updatedAt?.toDate()?.let { SimpleDateFormat("dd MMM yyyy", Locale.US).format(it) } ?: "—"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, BlueSemantic.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (d.isPdf) StatusAbsentBg else BlueSemantic.cyanTint
                                    ) {
                                        Text(
                                            text = d.fileTypeBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (d.isPdf) StatusAbsent else BlueSemantic.cyanOnTint,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(d.fileName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${StudentDocumentDefaults.formatFileSize(d.fileSizeBytes)} • Updated $updated" +
                                                if (d.allowStudentAccess) " • Visible to Student" else " • Admin Only",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    DocumentStatusBadge(d.status)
                                }
                                if (d.notes.isNotBlank()) {
                                    Text("Notes: ${d.notes}", style = MaterialTheme.typography.labelSmall, color = BlueSemantic.cyanOnTint)
                                }
                                if (d.rejectionReason.isNotBlank()) {
                                    Text("Rejection: ${d.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = StatusAbsent)
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TextButton(onClick = { onPreviewDoc(d) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Preview", color = BlueSemantic.cyanAccent, fontWeight = FontWeight.SemiBold)
                                    }
                                    TextButton(onClick = { onDownloadDoc(d) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Download")
                                    }
                                    TextButton(enabled = !isBusy, onClick = { onReplaceDoc(d) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Replace")
                                    }
                                    TextButton(onClick = { onReviewDoc(d) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Verify")
                                    }
                                    if (d.versionHistory.isNotEmpty()) {
                                        TextButton(onClick = { onHistoryDoc(d) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("History (${d.versionHistory.size})")
                                        }
                                    }
                                    UniversalDeleteIconButton(
                                        onClick = { onDeleteDoc(d) },
                                        testTag = "delete_cat_doc_${d.id}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadOnlyStudentDocCard(
    doc: StudentDocument,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
) {
    val updatedText = remember(doc.updatedAt) {
        doc.updatedAt?.toDate()?.let { SimpleDateFormat("dd MMM yyyy", Locale.US).format(it) } ?: "—"
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview)
            .testTag("student_readonly_doc_card_${doc.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (doc.isPdf) StatusAbsentBg else BlueSemantic.cyanTint,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                doc.isPdf -> Icons.Rounded.PictureAsPdf
                                doc.isImage -> Icons.Rounded.Image
                                else -> Icons.Rounded.Description
                            },
                            contentDescription = null,
                            tint = if (doc.isPdf) StatusAbsent else BlueSemantic.cyanAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = doc.categoryName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = doc.fileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${doc.fileTypeBadge} • ${StudentDocumentDefaults.formatFileSize(doc.fileSizeBytes)} • $updatedText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DocumentStatusBadge(doc.status)
            }
            if (doc.notes.isNotBlank()) {
                Text(
                    text = doc.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = BlueSemantic.cyanOnTint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onPreview,
                    colors = ButtonDefaults.buttonColors(containerColor = BlueSemantic.cyanAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("preview_student_doc_${doc.id}")
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview")
                }
                OutlinedButton(
                    onClick = onDownload,
                    border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("download_student_doc_${doc.id}")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp), tint = BlueSemantic.cyanAccent)
                    Spacer(Modifier.width(6.dp))
                    Text("Download", color = BlueSemantic.cyanOnTint)
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("share_student_doc_${doc.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share document",
                        tint = BlueSemantic.cyanAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadDocumentConfirmDialog(
    category: DocumentCategory,
    prepared: PreparedDocumentUpload,
    replacingDoc: StudentDocument?,
    onDismiss: () -> Unit,
    onConfirm: (notes: String, allowStudentAccess: Boolean) -> Unit,
) {
    var notes by remember { mutableStateOf(replacingDoc?.notes.orEmpty()) }
    var allowStudent by remember { mutableStateOf(replacingDoc?.allowStudentAccess ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (replacingDoc == null) "Upload to ${category.name}" else "Replace '${replacingDoc.fileName}'") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (replacingDoc != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusWarningBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Replacing '${replacingDoc.fileName}'. The previous file version will be archived in version history without creating duplicate records.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BlueSemantic.cyanTint,
                    border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Ready for Cloud Upload", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = BlueSemantic.cyanOnTint)
                        Text(
                            text = "${prepared.fileName} • ${StudentDocumentDefaults.formatFileSize(prepared.fileSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Format: ${prepared.mimeType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Document Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Visible in Student Portal", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (allowStudent) "Published: student can preview & download this document"
                            else "Private: visible only to administrators & authorized staff",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = allowStudent, onCheckedChange = { allowStudent = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(notes, allowStudent) },
                colors = ButtonDefaults.buttonColors(containerColor = BlueSemantic.cyanAccent),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_upload_doc_btn")
            ) {
                Text(if (replacingDoc == null) "Upload Now" else "Confirm Replace")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@Composable
private fun DocumentReviewDialog(
    doc: StudentDocument,
    onDismiss: () -> Unit,
    onConfirm: (DocumentVerificationStatus, String, String, Boolean) -> Unit,
) {
    var selectedStatus by remember { mutableStateOf(doc.status) }
    var notes by remember { mutableStateOf(doc.notes) }
    var rejectionReason by remember { mutableStateOf(doc.rejectionReason) }
    var allowStudent by remember { mutableStateOf(doc.allowStudentAccess) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verify / Review Document") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${doc.categoryName} • ${doc.studentName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        DocumentVerificationStatus.UPLOADED,
                        DocumentVerificationStatus.VERIFIED,
                        DocumentVerificationStatus.REJECTED,
                    ).forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Admin Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (selectedStatus == DocumentVerificationStatus.REJECTED) {
                    OutlinedTextField(
                        value = rejectionReason,
                        onValueChange = { rejectionReason = it },
                        label = { Text("Rejection Reason *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Visible to Student", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(checked = allowStudent, onCheckedChange = { allowStudent = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedStatus != DocumentVerificationStatus.REJECTED || rejectionReason.isNotBlank(),
                onClick = { onConfirm(selectedStatus, notes, rejectionReason, allowStudent) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Save Status") }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
    )
}

@Composable
private fun DocumentSettingsAndCategoriesDialog(
    categories: List<DocumentCategory>,
    mandatoryIds: List<String>,
    onDismiss: () -> Unit,
    onSaveMandatory: (List<String>) -> Unit,
    onAddCategory: (String, String) -> Unit,
    onDeleteCategory: (String) -> Unit,
) {
    val selected = remember(mandatoryIds) { mutableStateListOf(*mandatoryIds.toTypedArray()) }
    var newCatName by remember { mutableStateOf("") }
    var newCatUrdu by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mandatory Checklist & Categories") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Select mandatory admission documents:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                categories.forEach { cat ->
                    val checked = cat.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selected.remove(cat.id) else selected.add(cat.id)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) { if (cat.id !in selected) selected.add(cat.id) } else selected.remove(cat.id)
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.bodyMedium)
                            if (cat.urduLabel.isNotBlank()) {
                                Text(cat.urduLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (!cat.isBuiltIn) {
                            UniversalDeleteIconButton(
                                onClick = { onDeleteCategory(cat.id) },
                                testTag = "delete_custom_category_${cat.id}"
                            )
                        }
                    }
                }
                HorizontalDivider(color = BlueSemantic.divider)
                Text("Add Custom Category:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    label = { Text("Category Name (English)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newCatUrdu,
                    onValueChange = { newCatUrdu = it },
                    label = { Text("Urdu Label (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    enabled = newCatName.isNotBlank(),
                    onClick = {
                        onAddCategory(newCatName, newCatUrdu)
                        newCatName = ""
                        newCatUrdu = ""
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Category")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveMandatory(selected.toList())
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Save Checklist") }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") } }
    )
}

private fun categoryGroupIcon(group: VaultCategoryGroup): ImageVector = when (group) {
    VaultCategoryGroup.STUDENT_PHOTO -> Icons.Rounded.Face
    VaultCategoryGroup.BIRTH_CERT -> Icons.Rounded.VerifiedUser
    VaultCategoryGroup.IDENTITY -> Icons.Rounded.Badge
    VaultCategoryGroup.ACADEMIC -> Icons.Rounded.School
    VaultCategoryGroup.ADMISSION -> Icons.Rounded.Description
    VaultCategoryGroup.CERTIFICATES -> Icons.Rounded.Verified
    VaultCategoryGroup.OTHER -> Icons.Rounded.Folder
}

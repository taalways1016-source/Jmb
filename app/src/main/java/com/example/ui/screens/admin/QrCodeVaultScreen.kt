package com.example.ui.screens.admin

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.DocumentUploadProgress
import com.example.data.model.InstituteClass
import com.example.data.model.Student
import com.example.data.model.StudentIdCard
import com.example.data.model.StudentIdCardConstants
import com.example.data.model.StudentIdCardHelper
import com.example.ui.components.DigitalIdCardPreviewDialog
import com.example.ui.components.DocumentUploadProgressBanner
import com.example.util.PreparedDocumentUpload
import com.example.util.StudentDocumentFileHelper
import com.example.util.StudentIdCardPdfAndQrHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val VaultNavy = Color(0xFF0A244D)
private val VaultCyan = Color(0xFF0097B2)
private val VaultCyanSoft = Color(0xFFE0F7FA)
private val VaultGreen = Color(0xFF0E7A4B)
private val VaultAmber = Color(0xFFB26A00)
private val VaultRed = Color(0xFFB3261E)
private val VaultGold = Color(0xFFC5962B)

@Composable
fun QrCodeVaultScreen(
    students: List<Student>,
    cards: List<StudentIdCard>,
    classes: List<InstituteClass>,
    academicSession: String,
    isBusy: Boolean,
    initialFocusStudentId: String? = null,
    idCardUploadProgress: DocumentUploadProgress? = null,
    onClearIdCardUploadProgress: () -> Unit = {},
    onUploadStudentIdCard: ((Student, String, PreparedDocumentUpload, String) -> Unit)? = null,
    onLoadCardBytes: (suspend (StudentIdCard) -> Result<ByteArray>)? = null,
    onGenerateMissingCards: (List<Student>, String, String) -> Unit,
    onRegenerateQrToken: (StudentIdCard, String) -> Unit,
    onUpdateCardStatus: (StudentIdCard, String) -> Unit,
    onOpenPublicVerification: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var baseUrl by remember { mutableStateOf(StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL) }
    var showBaseUrlEditor by remember { mutableStateOf(false) }

    var searchQuery by remember(initialFocusStudentId) {
        val focused = if (!initialFocusStudentId.isNullOrBlank()) {
            students.firstOrNull { it.id == initialFocusStudentId }?.rollNumber.orEmpty()
        } else {
            ""
        }
        mutableStateOf(focused)
    }
    var selectedClass by remember { mutableStateOf("ALL") }
    var selectedSession by remember { mutableStateOf("ALL") }
    var selectedStatus by remember { mutableStateOf("ALL") }
    var isExportingBulk by remember { mutableStateOf(false) }

    var previewCard by remember { mutableStateOf<StudentIdCard?>(null) }
    var inspectQrCard by remember { mutableStateOf<StudentIdCard?>(null) }
    var confirmRegenCard by remember { mutableStateOf<StudentIdCard?>(null) }
    var uploadTargetStudent by remember { mutableStateOf<Student?>(null) }
    var showStudentPickerForUpload by remember { mutableStateOf(false) }

    val idCardFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetStudent = uploadTargetStudent
        uploadTargetStudent = null
        if (uri == null || targetStudent == null) return@rememberLauncherForActivityResult
        scope.launch {
            val preparedRes = withContext(Dispatchers.IO) {
                StudentDocumentFileHelper.prepareUploadFromUri(context, uri, fallbackExtension = "jpg")
            }
            preparedRes.onSuccess { prepared ->
                val isImageOrPdf = prepared.mimeType.startsWith("image/") || prepared.mimeType == "application/pdf"
                if (!isImageOrPdf) {
                    Toast.makeText(
                        context,
                        "Please select an image (JPG, PNG, WEBP) or PDF file for the ID card.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@onSuccess
                }
                onUploadStudentIdCard?.invoke(targetStudent, academicSession, prepared, baseUrl)
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "Unable to read selected ID card file.", Toast.LENGTH_LONG).show()
            }
        }
    }

    val availableClasses = remember(classes, cards) {
        buildList {
            add("ALL")
            addAll((classes.map { it.name } + cards.map { it.className }).filter { it.isNotBlank() }.distinct().sorted())
        }
    }
    val availableSessions = remember(cards, academicSession) {
        buildList {
            add("ALL")
            addAll((cards.map { it.academicSession } + listOf(academicSession)).filter { it.isNotBlank() }.distinct().sortedDescending())
        }
    }

    val filteredCards = remember(cards, searchQuery, selectedClass, selectedSession, selectedStatus) {
        val q = searchQuery.trim().lowercase()
        cards.filter { card ->
            val matchQuery = q.isBlank() ||
                card.fullName.lowercase().contains(q) ||
                card.rollNumber.lowercase().contains(q) ||
                card.studentId.lowercase().contains(q) ||
                card.qrToken.lowercase().contains(q)
            val matchClass = selectedClass == "ALL" || card.className.equals(selectedClass, ignoreCase = true)
            val matchSession = selectedSession == "ALL" || card.academicSession.equals(selectedSession, ignoreCase = true)
            val matchStatus = selectedStatus == "ALL" || card.status.equals(selectedStatus, ignoreCase = true)
            matchQuery && matchClass && matchSession && matchStatus
        }
    }

    val activeCount = remember(cards) { cards.count { it.status == StudentIdCardConstants.STATUS_ACTIVE } }
    val inactiveCount = remember(cards) { cards.count { it.status == StudentIdCardConstants.STATUS_INACTIVE } }
    val revokedCount = remember(cards) { cards.count { it.status == StudentIdCardConstants.STATUS_REVOKED } }
    val missingCount = remember(students, cards, academicSession) {
        val existingIds = cards.map { it.id }.toSet()
        students.distinctBy { it.id }.count { stu ->
            stu.id.isNotBlank() && !existingIds.contains(StudentIdCardHelper.cardDocId(stu.id, academicSession))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F8FB))
            .testTag("qr_code_vault_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(VaultNavy, VaultCyan)))
                        .padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        com.example.ui.components.OfficialInstituteLogo(
                            size = 48.dp,
                            cornerRadius = 12.dp,
                            showBorder = false,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "QR CODE VAULT",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Central CR80 Digital ID & Secure Token Registry",
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = academicSession,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Production URL verification notice
        item {
            Surface(
                color = Color(0xFFFFF8E1),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = VaultAmber, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Verify Base URL Before Production Printing",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = VaultNavy,
                        )
                        Text(
                            text = "Active URL: $baseUrl/verify/{token}. Confirm this domain is your live published app address (preview URLs are temporary). QR codes contain only a random token with zero personal data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF475569),
                            fontSize = 11.5.sp,
                        )
                    }
                    TextButton(
                        onClick = { showBaseUrlEditor = true },
                        modifier = Modifier.testTag("edit_qr_base_url_button"),
                    ) {
                        Text("Edit", fontWeight = FontWeight.Bold, color = VaultNavy)
                    }
                }
            }
        }

        // KPI metrics row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VaultStatTile("Total", cards.size.toString(), VaultNavy, Modifier.weight(1f))
                VaultStatTile("Active", activeCount.toString(), VaultGreen, Modifier.weight(1f))
                VaultStatTile("Inactive", inactiveCount.toString(), VaultAmber, Modifier.weight(1f))
                VaultStatTile("Revoked", revokedCount.toString(), VaultRed, Modifier.weight(1f))
            }
        }

        // Upload progress banner
        if (idCardUploadProgress != null) {
            item(key = "id_card_upload_progress") {
                DocumentUploadProgressBanner(
                    progress = idCardUploadProgress,
                    onDismiss = onClearIdCardUploadProgress,
                )
            }
        }

        // Bulk generation & export toolbar
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onGenerateMissingCards(students, academicSession, baseUrl) },
                        enabled = !isBusy && students.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = VaultNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("generate_missing_id_cards_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (missingCount > 0) "Generate $missingCount Missing ID Card(s)"
                            else "Sync All Student ID Cards ($academicSession)"
                        )
                    }

                    if (onUploadStudentIdCard != null) {
                        Button(
                            onClick = { showStudentPickerForUpload = true },
                            enabled = !isBusy && students.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = VaultCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("upload_student_id_card_button"),
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload Student ID Card (Image / PDF)")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (filteredCards.isEmpty() || isExportingBulk) return@OutlinedButton
                                isExportingBulk = true
                                scope.launch {
                                    try {
                                        val res = kotlinx.coroutines.withTimeout(30_000L) {
                                            withContext(Dispatchers.IO) {
                                                StudentIdCardPdfAndQrHelper.exportBulkQrZip(context, filteredCards, share = true)
                                            }
                                        }
                                        res.onSuccess {
                                            Toast.makeText(context, "Exported ${filteredCards.size} QR PNG(s) ZIP to Downloads/JamiahBadaria.", Toast.LENGTH_SHORT).show()
                                        }.onFailure {
                                            Toast.makeText(context, it.message ?: "Bulk QR ZIP failed.", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (e: kotlinx.coroutines.CancellationException) {
                                        if (e is kotlinx.coroutines.TimeoutCancellationException) {
                                            Toast.makeText(context, "Bulk QR ZIP timed out. Please try fewer cards.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            throw e
                                        }
                                    } catch (e: Throwable) {
                                        Toast.makeText(context, e.message ?: "Bulk QR ZIP failed.", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isExportingBulk = false
                                    }
                                }
                            },
                            enabled = filteredCards.isNotEmpty() && !isExportingBulk,
                            modifier = Modifier.weight(1f).testTag("bulk_qr_zip_button"),
                        ) {
                            Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("QR ZIP (${filteredCards.size})", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (filteredCards.isEmpty() || isExportingBulk) return@OutlinedButton
                                isExportingBulk = true
                                scope.launch {
                                    try {
                                        val res = kotlinx.coroutines.withTimeout(30_000L) {
                                            withContext(Dispatchers.IO) {
                                                StudentIdCardPdfAndQrHelper.exportBulkCardsPdf(context, filteredCards, share = true)
                                            }
                                        }
                                        res.onSuccess {
                                            Toast.makeText(context, "Exported ${filteredCards.size} CR80 card(s) PDF to Downloads/JamiahBadaria.", Toast.LENGTH_SHORT).show()
                                        }.onFailure {
                                            Toast.makeText(context, it.message ?: "Bulk PDF export failed.", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (e: kotlinx.coroutines.CancellationException) {
                                        if (e is kotlinx.coroutines.TimeoutCancellationException) {
                                            Toast.makeText(context, "Bulk PDF export timed out. Please try fewer cards.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            throw e
                                        }
                                    } catch (e: Throwable) {
                                        Toast.makeText(context, e.message ?: "Bulk PDF export failed.", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isExportingBulk = false
                                    }
                                }
                            },
                            enabled = filteredCards.isNotEmpty() && !isExportingBulk,
                            modifier = Modifier.weight(1f).testTag("bulk_cards_pdf_button"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cards PDF", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Search & Filter controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search name, roll number, or student ID") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("qr_vault_search_input"),
                )

                // Status chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("ALL", StudentIdCardConstants.STATUS_ACTIVE, StudentIdCardConstants.STATUS_INACTIVE, StudentIdCardConstants.STATUS_REVOKED)
                        .forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(st) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VaultNavy,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier.testTag("qr_filter_status_${st.lowercase()}"),
                            )
                        }
                }

                // Class chips
                if (availableClasses.size > 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        availableClasses.forEach { cls ->
                            FilterChip(
                                selected = selectedClass == cls,
                                onClick = { selectedClass = cls },
                                label = { Text(if (cls == "ALL") "All Classes" else cls) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VaultCyan,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }

                // Session chips
                if (availableSessions.size > 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        availableSessions.forEach { ses ->
                            FilterChip(
                                selected = selectedSession == ses,
                                onClick = { selectedSession = ses },
                                label = { Text(if (ses == "ALL") "All Sessions" else ses) },
                            )
                        }
                    }
                }
            }
        }

        if (filteredCards.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = VaultCyan, modifier = Modifier.size(44.dp))
                        Text(
                            text = if (cards.isEmpty()) "No Digital ID Cards Generated Yet" else "No Matching ID Cards Found",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VaultNavy,
                        )
                        Text(
                            text = if (cards.isEmpty()) {
                                "Tap \"Generate Missing ID Card(s)\" above to issue unique CR80 cards and secure QR tokens for all students."
                            } else {
                                "Adjust your search or class/session/status filters."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B),
                        )
                    }
                }
            }
        } else {
            items(filteredCards, key = { it.id }) { card ->
                val linkedStudent = remember(students, card.studentId) {
                    students.firstOrNull { it.id == card.studentId }
                }
                VaultCardItem(
                    card = card,
                    canUpload = onUploadStudentIdCard != null && linkedStudent != null && !isBusy,
                    onViewCard = { previewCard = card },
                    onUploadCard = {
                        if (linkedStudent != null) {
                            uploadTargetStudent = linkedStudent
                            idCardFileLauncher.launch(arrayOf("image/*", "application/pdf"))
                        }
                    },
                    onOpenQr = { inspectQrCard = card },
                    onRegenerateQr = { confirmRegenCard = card },
                    onToggleRevoke = {
                        val nextStatus = if (card.isRevokedCard) {
                            StudentIdCardConstants.STATUS_ACTIVE
                        } else {
                            StudentIdCardConstants.STATUS_REVOKED
                        }
                        onUpdateCardStatus(card, nextStatus)
                    },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showStudentPickerForUpload) {
        StudentPickerForIdUploadDialog(
            students = students,
            cards = cards,
            academicSession = academicSession,
            onDismiss = { showStudentPickerForUpload = false },
            onSelectStudent = { picked ->
                showStudentPickerForUpload = false
                uploadTargetStudent = picked
                idCardFileLauncher.launch(arrayOf("image/*", "application/pdf"))
            },
        )
    }

    previewCard?.let { card ->
        DigitalIdCardPreviewDialog(
            card = cards.firstOrNull { it.id == card.id } ?: card,
            onDismiss = { previewCard = null },
            onOpenVerificationPreview = { token ->
                previewCard = null
                onOpenPublicVerification(token)
            },
            onLoadUploadedCardBytes = onLoadCardBytes,
        )
    }

    inspectQrCard?.let { card ->
        val latest = cards.firstOrNull { it.id == card.id } ?: card
        QrInspectModal(
            card = latest,
            onDismiss = { inspectQrCard = null },
            onOpenVerification = {
                inspectQrCard = null
                onOpenPublicVerification(latest.qrToken)
            },
        )
    }

    confirmRegenCard?.let { card ->
        AlertDialog(
            onDismissRequest = { confirmRegenCard = null },
            title = { Text("Regenerate QR Code?") },
            text = {
                Text("This will issue a brand-new random verification token for ${card.fullName} (Roll ${card.rollNumber}) and permanently invalidate the old printed QR code.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRegenerateQrToken(card, baseUrl)
                        confirmRegenCard = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VaultNavy),
                    modifier = Modifier.testTag("confirm_regenerate_qr_button"),
                ) {
                    Text("Regenerate")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRegenCard = null }) { Text("Cancel") }
            },
        )
    }

    if (showBaseUrlEditor) {
        var draftUrl by remember { mutableStateOf(baseUrl) }
        AlertDialog(
            onDismissRequest = { showBaseUrlEditor = false },
            title = { Text("Verification Base URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter the real published web address for QR code verification. Newly generated or regenerated QR codes will use this domain.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it },
                        singleLine = true,
                        label = { Text("Base URL") },
                        placeholder = { Text(StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL) },
                        modifier = Modifier.fillMaxWidth().testTag("qr_base_url_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        baseUrl = StudentIdCardHelper.normalizeBaseUrl(draftUrl)
                        showBaseUrlEditor = false
                    }
                ) { Text("Save URL") }
            },
            dismissButton = {
                TextButton(onClick = { showBaseUrlEditor = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun VaultStatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, color = accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(label, color = Color(0xFF64748B), style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun VaultCardItem(
    card: StudentIdCard,
    canUpload: Boolean,
    onViewCard: () -> Unit,
    onUploadCard: () -> Unit,
    onOpenQr: () -> Unit,
    onRegenerateQr: () -> Unit,
    onToggleRevoke: () -> Unit,
) {
    val qrPayload = card.verificationUrl.ifBlank { card.qrToken }
    val qrBitmap: Bitmap? by produceState<Bitmap?>(initialValue = null, key1 = qrPayload) {
        value = withContext(Dispatchers.Default) {
            runCatching { StudentIdCardPdfAndQrHelper.generateQrBitmap(qrPayload, 180) }.getOrNull()
        }
    }
    val statusColor = when (card.status.uppercase()) {
        StudentIdCardConstants.STATUS_ACTIVE -> VaultGreen
        StudentIdCardConstants.STATUS_REVOKED -> VaultRed
        else -> VaultAmber
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth().testTag("qr_vault_item_${card.rollNumber}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, VaultCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = qrBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "QR code for ${card.fullName}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = VaultNavy)
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = card.fullName.ifBlank { "Student" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VaultNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            color = statusColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = card.status,
                                color = statusColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = if (card.hasUploadedCardFile) VaultCyanSoft else VaultNavy.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(5.dp),
                        ) {
                            Text(
                                text = if (card.hasUploadedCardFile) "UPLOADED ID" else "CR80 DIGITAL",
                                color = if (card.hasUploadedCardFile) VaultCyan else VaultNavy,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        if (card.hasUploadedCardFile && card.uploadedCardFileName.isNotBlank()) {
                            Text(
                                text = card.uploadedCardFileName,
                                style = MaterialTheme.typography.labelSmall,
                                color = VaultCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                    Text(
                        text = "Roll: ${card.rollNumber}  •  Class: ${card.className.ifBlank { "—" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF475569),
                    )
                    Text(
                        text = "Session: ${card.academicSession}  •  ID: ${card.studentId.take(10)}…",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B),
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onViewCard,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vault_view_card_${card.rollNumber}"),
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Card", fontSize = 12.sp, maxLines = 1)
                }
                if (canUpload) {
                    OutlinedButton(
                        onClick = onUploadCard,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vault_upload_card_${card.rollNumber}"),
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = "Upload custom ID card", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (card.hasUploadedCardFile) "Replace" else "Upload", fontSize = 12.sp, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onOpenQr,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("vault_open_qr_${card.rollNumber}"),
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = "Inspect QR", modifier = Modifier.size(16.dp))
                }
                OutlinedButton(
                    onClick = onRegenerateQr,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("vault_regen_qr_${card.rollNumber}"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate QR", modifier = Modifier.size(16.dp))
                }
                OutlinedButton(
                    onClick = onToggleRevoke,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, if (card.isRevokedCard) VaultGreen else VaultRed),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("vault_toggle_revoke_${card.rollNumber}"),
                ) {
                    Icon(
                        imageVector = if (card.isRevokedCard) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                        contentDescription = if (card.isRevokedCard) "Restore card" else "Revoke card",
                        tint = if (card.isRevokedCard) VaultGreen else VaultRed,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentPickerForIdUploadDialog(
    students: List<Student>,
    cards: List<StudentIdCard>,
    academicSession: String,
    onDismiss: () -> Unit,
    onSelectStudent: (Student) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val cardsByStudentId = remember(cards, academicSession) {
        cards.filter { it.academicSession.equals(academicSession, ignoreCase = true) || it.academicSession.isBlank() }
            .associateBy { it.studentId }
    }
    val filtered = remember(students, query) {
        val q = query.trim().lowercase()
        students.filter { stu ->
            q.isBlank() ||
                stu.name.lowercase().contains(q) ||
                stu.rollNumber.lowercase().contains(q) ||
                stu.className.lowercase().contains(q) ||
                stu.id.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Student for ID Card Upload") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search name, roll #, or class") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("id_upload_student_search_input"),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = "No matching students found.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { stu ->
                            val existing = cardsByStudentId[stu.id]
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectStudent(stu) }
                                    .testTag("pick_student_id_upload_${stu.rollNumber}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stu.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = VaultNavy,
                                        )
                                        Text(
                                            text = "Roll ${stu.rollNumber} • ${stu.className}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF475569),
                                        )
                                    }
                                    Surface(
                                        color = if (existing?.hasUploadedCardFile == true) VaultCyanSoft else VaultNavy.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = when {
                                                existing?.hasUploadedCardFile == true -> "Replace"
                                                existing != null -> "Upload"
                                                else -> "Issue & Upload"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (existing?.hasUploadedCardFile == true) VaultCyan else VaultNavy,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = Color.Transparent)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun QrInspectModal(
    card: StudentIdCard,
    onDismiss: () -> Unit,
    onOpenVerification: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val qrPayload = card.verificationUrl.ifBlank { card.qrToken }
    val qrBitmap: Bitmap? by produceState<Bitmap?>(initialValue = null, key1 = qrPayload) {
        value = withContext(Dispatchers.Default) {
            runCatching { StudentIdCardPdfAndQrHelper.generateQrBitmap(qrPayload, 560) }.getOrNull()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = Color.White, tonalElevation = 6.dp) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(card.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VaultNavy)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close QR dialog")
                    }
                }
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(2.dp, VaultCyan, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = qrBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "QR code for ${card.fullName}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(Icons.Rounded.QrCode2, contentDescription = "QR code", tint = VaultNavy, modifier = Modifier.size(64.dp))
                    }
                }
                Text(
                    text = "Roll: ${card.rollNumber} • ${card.className} • ${card.status}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF475569),
                )
                Surface(color = VaultCyanSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = card.verificationUrl,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(card.verificationUrl))
                                Toast.makeText(context, "Verification URL copied.", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy verification URL", tint = VaultNavy, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenVerification,
                        modifier = Modifier.weight(1f).testTag("qr_modal_open_verify_button"),
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    StudentIdCardPdfAndQrHelper.exportSingleQrPng(context, card, share = true)
                                }
                                res.onSuccess {
                                    Toast.makeText(context, "QR PNG saved to Downloads/JamiahBadaria.", Toast.LENGTH_SHORT).show()
                                }.onFailure {
                                    Toast.makeText(context, it.message ?: "QR download failed.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VaultNavy),
                        modifier = Modifier.weight(1f).testTag("qr_modal_download_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download")
                    }
                }
            }
        }
    }
}

package com.example.ui.screens.admin.eidskin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EidSkinPortalSummary
import com.example.data.model.EidSkinRecord
import com.example.data.model.EidSkinStudent
import com.example.data.model.EidSkinStudentSummary
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightMainText
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBlue
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.viewmodel.AdminViewModel
import com.example.util.EidSkinPdfReportGenerator
import com.example.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun EidSkinStudentDetailScreen(
    viewModel: AdminViewModel,
    studentSummary: EidSkinStudentSummary,
    palette: EidSkinPalette,
    onBack: () -> Unit,
    onAddSkin: () -> Unit,
    onEditSkin: (EidSkinRecord) -> Unit,
    onEditManualStudent: () -> Unit,
) {
    val student = studentSummary.student
    val lastUndo by viewModel.lastEidSkinQtyUndo.collectAsStateWithLifecycle()
    var showRemoveStudentConfirm by remember { mutableStateOf(false) }
    var pendingDeleteRecord by remember { mutableStateOf<EidSkinRecord?>(null) }
    var previewPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var customQtyRecord by remember { mutableStateOf<EidSkinRecord?>(null) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .testTag("eid_student_detail_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EidSkinSubHeaderBar(
                title = student.name,
                urduSubtitle = "طالب علم کی کھالوں کا ریکارڈ",
                palette = palette,
                onBack = onBack,
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!student.isRegisteredSource) {
                            IconButton(
                                onClick = onEditManualStudent,
                                modifier = Modifier.testTag("eid_edit_manual_student_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit student", tint = palette.emeraldPrimary)
                            }
                        }
                        IconButton(
                            onClick = { showRemoveStudentConfirm = true },
                            modifier = Modifier.testTag("eid_remove_portal_student_btn")
                        ) {
                            Icon(Icons.Default.PersonRemove, contentDescription = "Remove from portal", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }

        // Student Profile & Total Skins Counter Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = palette.cardSurface),
                border = BorderStroke(1.2.dp, palette.goldAccent.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EidSkinStudentPhotoThumb(
                        name = student.name,
                        photoBase64 = studentSummary.resolvedPhotoBase64,
                        photoUrl = studentSummary.resolvedPhotoUrl,
                        palette = palette,
                        size = 76.dp,
                        modifier = Modifier.clickable {
                            if (studentSummary.resolvedPhotoBase64.isNotBlank()) {
                                previewPhotoBase64 = studentSummary.resolvedPhotoBase64
                            }
                        }
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.titleText,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill(
                                text = if (student.isRegisteredSource) "Registered" else "Manual Entry",
                                containerColor = palette.emeraldLightContainer,
                                contentColor = if (student.isRegisteredSource) palette.emeraldPrimary else palette.titleText
                            )
                            if (student.rollNumber.isNotBlank()) {
                                Text(
                                    text = "Roll #${student.rollNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = RoyalBlue,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "کل کھالیں (Total Skins): ${studentSummary.skinCount}",
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("eid_student_total_skins_badge"),
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Prominent "+ کھال شامل کریں (Add Skin)" Button
        item {
            Button(
                onClick = onAddSkin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("eid_add_skin_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.emeraldPrimary,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "+ کھال شامل کریں (Add Skin)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Undo banner for accidental quantity changes
        lastUndo?.takeIf { it.first.portalStudentId == student.id }?.let { (changedRec, prevQty) ->
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFF8E1),
                    border = BorderStroke(1.dp, Color(0xFFC5962B)),
                    modifier = Modifier.fillMaxWidth().testTag("eid_qty_undo_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${changedRec.skinName}: $prevQty → ${changedRec.effectiveQuantity}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavyBlue,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { viewModel.undoLastEidSkinQuantityChange() },
                            modifier = Modifier.testTag("eid_qty_undo_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Undo", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Individual Skin Collection Records (${studentSummary.records.size} entries • Total Qty: ${studentSummary.skinCount})",
                style = MaterialTheme.typography.titleMedium,
                color = palette.titleText,
                fontWeight = FontWeight.Bold
            )
        }

        if (studentSummary.records.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Skins Recorded Yet",
                    subtitle = "Tap \"+ کھال شامل کریں (Add Skin)\" above to add an individual skin record with name, quantity, date, notes, and photo.",
                    icon = Icons.Default.Image
                )
            }
        } else {
            itemsIndexed(studentSummary.records, key = { _, r -> r.id }) { idx, rec ->
                val currentQty = rec.effectiveQuantity
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("eid_skin_record_card_${rec.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardSurface),
                    border = BorderStroke(1.dp, palette.emeraldBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (rec.photoBase64.isNotBlank()) {
                                EidSkinThumbnail(
                                    photoBase64 = rec.photoBase64,
                                    palette = palette,
                                    size = 68.dp,
                                    onClick = { previewPhotoBase64 = rec.photoBase64 }
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Skin #${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.emeraldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (rec.entryDate.isNotBlank()) {
                                        Text(
                                            text = "• ${rec.entryDate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedText
                                        )
                                    }
                                }
                                Text(
                                    text = rec.skinName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.titleText,
                                    fontWeight = FontWeight.Bold
                                )
                                if (rec.notes.isNotBlank()) {
                                    Text(
                                        text = rec.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = palette.emeraldLightContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    Text(
                                        text = "Qty: $currentQty",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.emeraldPrimary,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onEditSkin(rec) },
                                modifier = Modifier.testTag("eid_edit_skin_${rec.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit skin", tint = palette.emeraldPrimary)
                            }
                            IconButton(
                                onClick = { pendingDeleteRecord = rec },
                                modifier = Modifier.testTag("eid_delete_skin_${rec.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete skin", tint = MaterialTheme.colorScheme.error)
                            }
                        }

                        // Fast +1/+2/+5/+10 and -1/-2/-5/-10 counter strip (never goes negative)
                        HorizontalDivider(color = palette.emeraldBorder.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf(-10, -5, -2, -1).forEach { delta ->
                                OutlinedButton(
                                    onClick = {
                                        viewModel.setEidSkinRecordQuantity(rec, (currentQty + delta).coerceAtLeast(0))
                                    },
                                    enabled = currentQty > 0,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = if (currentQty > 0) 0.55f else 0.2f)),
                                    modifier = Modifier.testTag("eid_qty_btn_${rec.id}_${delta}"),
                                ) {
                                    Text(
                                        "$delta",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                            listOf(1, 2, 5, 10).forEach { delta ->
                                Button(
                                    onClick = {
                                        viewModel.setEidSkinRecordQuantity(rec, currentQty + delta)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.emeraldPrimary),
                                    modifier = Modifier.testTag("eid_qty_btn_${rec.id}_+${delta}"),
                                ) {
                                    Text(
                                        "+$delta",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { customQtyRecord = rec },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("eid_qty_custom_btn_${rec.id}"),
                            ) {
                                Text("Set Qty", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    customQtyRecord?.let { rec ->
        var qtyInput by remember(rec.id) { mutableStateOf(rec.effectiveQuantity.toString()) }
        var qtyErr by remember(rec.id) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { customQtyRecord = null },
            title = { Text("Set Custom Quantity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${rec.skinName} (Current: ${rec.effectiveQuantity})", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = qtyInput,
                        onValueChange = {
                            qtyInput = it.filter { ch -> ch.isDigit() }
                            qtyErr = null
                        },
                        label = { Text("Quantity (>= 0)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("eid_custom_qty_input"),
                    )
                    qtyErr?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = qtyInput.toIntOrNull()
                        if (parsed == null || parsed < 0) {
                            qtyErr = "Enter a valid non-negative whole number."
                        } else {
                            viewModel.setEidSkinRecordQuantity(rec, parsed)
                            customQtyRecord = null
                        }
                    },
                    modifier = Modifier.testTag("eid_custom_qty_save_btn"),
                ) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { customQtyRecord = null }) { Text("Cancel") }
            }
        )
    }

    if (showRemoveStudentConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveStudentConfirm = false },
            title = { Text("Remove From Eid Skin Portal?") },
            text = {
                Text(
                    "Remove ${student.name} and their ${studentSummary.skinCount} skin record(s) from the Eid Skin Portal? Main Jamiah student accounts will NOT be affected."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveStudentConfirm = false
                        viewModel.removeStudentFromEidPortal(student) {
                            onBack()
                        }
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveStudentConfirm = false }) { Text("Cancel") }
            }
        )
    }

    pendingDeleteRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRecord = null },
            title = { Text("Delete Skin Record?") },
            text = { Text("Delete \"${rec.skinName}\" from ${student.name}'s collection?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteEidSkinRecord(rec)
                        pendingDeleteRecord = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRecord = null }) { Text("Cancel") }
            }
        )
    }

    previewPhotoBase64?.let { b64 ->
        EidSkinPhotoLightboxDialog(photoBase64 = b64, onDismiss = { previewPhotoBase64 = null })
    }
}

/**
 * Add / Edit Skin Form upgraded with:
 * Skin Name (+ suggestions), Quantity (+1/+2/+5/+10 & -1/-2/-5/-10), Date, Additional Notes,
 * Gallery PickVisualMedia, Camera TakePicture, Photo Refresh/Reload, Replace & Clear.
 */
@Composable
fun EidSkinAddOrEditSkinScreen(
    viewModel: AdminViewModel,
    portalStudent: EidSkinStudent,
    existingRecord: EidSkinRecord?,
    palette: EidSkinPalette,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val defaultDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var skinName by rememberSaveable(existingRecord?.id) {
        mutableStateOf(existingRecord?.skinName.orEmpty())
    }
    var quantityText by rememberSaveable(existingRecord?.id) {
        mutableStateOf((existingRecord?.effectiveQuantity ?: 1).toString())
    }
    var entryDate by rememberSaveable(existingRecord?.id) {
        mutableStateOf(existingRecord?.entryDate?.ifBlank { defaultDate } ?: defaultDate)
    }
    var notes by rememberSaveable(existingRecord?.id) {
        mutableStateOf(existingRecord?.notes.orEmpty())
    }
    var photoBase64 by remember(existingRecord?.id) {
        mutableStateOf(existingRecord?.photoBase64.orEmpty())
    }
    var lastSelectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var photoReloadNonce by remember { mutableStateOf(0) }
    var processingImage by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    fun decodeAndSaveUri(uri: Uri) {
        processingImage = true
        formError = null
        lastSelectedPhotoUri = uri
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                ImageUtils.uriToCompressedBase64(context, uri, maxDim = 420, quality = 75)
            }
            processingImage = false
            if (!encoded.isNullOrBlank()) {
                photoBase64 = encoded
                photoReloadNonce++
            } else {
                formError = "Could not load selected image."
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) decodeAndSaveUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = pendingCameraUri
        if (captured && uri != null) {
            decodeAndSaveUri(uri)
        }
    }

    fun launchCameraCapture() {
        runCatching {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "eid_skin_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            formError = it.message ?: "Unable to open camera on this device."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            formError = "Camera permission is required to capture a skin photo. You can still pick from gallery."
        }
    }

    val previewBitmap = remember(photoBase64, photoReloadNonce) {
        if (photoBase64.isNotBlank()) ImageUtils.decodeBase64Scaled(photoBase64, maxDim = 480) else null
    }
    val currentQty = (quantityText.toIntOrNull() ?: 0).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("eid_add_skin_form"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        EidSkinSubHeaderBar(
            title = if (existingRecord == null) "کھال شامل کریں • Add Skin" else "Edit Skin Record",
            urduSubtitle = "طالب علم: ${portalStudent.name}",
            palette = palette,
            onBack = onBack
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = palette.cardSurface),
            border = BorderStroke(1.2.dp, palette.emeraldBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Skin Name + quick suggestion chips
                OutlinedTextField(
                    value = skinName,
                    onValueChange = {
                        skinName = it
                        formError = null
                    },
                    label = { Text("Skin Name * (کھال کا نام)") },
                    placeholder = { Text("e.g., Bakra / Cow / Buffalo / بکری کی کھال") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.emeraldPrimary,
                        unfocusedBorderColor = palette.emeraldBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("eid_skin_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Goat (بکرا)", "Cow (گائے)", "Buffalo (بھینس)", "Sheep (دنبہ)", "Camel (اونٹ)")
                        .forEach { preset ->
                            FilterChip(
                                selected = skinName.equals(preset, ignoreCase = true),
                                onClick = {
                                    skinName = preset
                                    formError = null
                                },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                }

                // 2. Quantity with fast +/- counter
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = {
                            quantityText = it.filter { ch -> ch.isDigit() }
                            formError = null
                        },
                        label = { Text("Quantity (تعداد)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("eid_skin_quantity_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(-10, -5, -2, -1).forEach { delta ->
                            OutlinedButton(
                                onClick = { quantityText = (currentQty + delta).coerceAtLeast(0).toString() },
                                enabled = currentQty > 0,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            ) { Text("$delta", color = MaterialTheme.colorScheme.error) }
                        }
                        listOf(1, 2, 5, 10).forEach { delta ->
                            Button(
                                onClick = { quantityText = (currentQty + delta).coerceAtMost(100000).toString() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.emeraldPrimary),
                            ) { Text("+$delta") }
                        }
                    }
                }

                // 3. Date & Additional Notes
                OutlinedTextField(
                    value = entryDate,
                    onValueChange = { entryDate = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("eid_skin_date_input"),
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("Additional Notes (Optional)") },
                    placeholder = { Text("Area, donor ref, condition, etc.") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("eid_skin_notes_input"),
                )

                // 4. Photo Upload (Gallery + Camera + Refresh/Reload + Replace + Clear)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Skin Photograph (Optional • کھال کی تصویر)",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.titleText,
                        fontWeight = FontWeight.SemiBold
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.emeraldLightContainer)
                            .border(1.2.dp, palette.goldAccent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .clickable(enabled = !processingImage) {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("eid_skin_photo_upload_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            processingImage -> CircularProgressIndicator(color = palette.emeraldPrimary)
                            previewBitmap != null -> Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "Uploaded skin photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = palette.emeraldPrimary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Tap to Upload or Capture Skin Photo",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.emeraldPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !processingImage,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("eid_skin_gallery_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.emeraldPrimary)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (photoBase64.isBlank()) "Gallery" else "Replace")
                        }
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCameraCapture()
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            enabled = !processingImage,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("eid_skin_camera_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.emeraldPrimary)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Camera")
                        }
                    }

                    if (photoBase64.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                onClick = {
                                    val uri = lastSelectedPhotoUri
                                    if (uri != null) {
                                        decodeAndSaveUri(uri)
                                    } else {
                                        photoReloadNonce++
                                        Toast.makeText(context, "Photo refreshed.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.height(48.dp).testTag("eid_skin_photo_reload_btn"),
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh photo", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Refresh Photo")
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = {
                                    photoBase64 = ""
                                    lastSelectedPhotoUri = null
                                },
                                modifier = Modifier.height(48.dp).testTag("eid_skin_photo_clear_btn"),
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(4.dp))
                                Text("Clear", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                if (formError != null) {
                    Text(
                        text = formError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val cleanName = skinName.trim()
                            if (cleanName.isEmpty()) {
                                formError = "Please enter the skin Name."
                                return@Button
                            }
                            val parsedQty = quantityText.toIntOrNull()
                            if (parsedQty == null || parsedQty < 0) {
                                formError = "Quantity must be 0 or greater."
                                return@Button
                            }
                            viewModel.saveEidSkinRecord(
                                portalStudent = portalStudent,
                                existingRecord = existingRecord,
                                skinName = cleanName,
                                photoBase64 = photoBase64,
                                quantity = parsedQty,
                                entryDate = entryDate.trim().ifBlank { defaultDate },
                                notes = notes.trim(),
                                onSuccess = onBack
                            )
                        },
                        enabled = !processingImage,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("eid_skin_save_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.emeraldPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (existingRecord == null) "Save Skin" else "Update Skin",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EidSkinPdfReportPreviewScreen(
    instituteName: String,
    summary: EidSkinPortalSummary,
    palette: EidSkinPalette,
    onBack: () -> Unit,
    onGenerateReport: suspend (Context, String, EidSkinPortalSummary) -> Result<Uri> = { ctx, inst, sum ->
        EidSkinPdfReportGenerator.generateAndShareCompleteReport(
            context = ctx,
            instituteName = inst,
            summary = sum
        )
    },
    onRefreshData: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clickLock = remember { AtomicBoolean(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorMsg by remember { mutableStateOf(false) }

    var refreshNonce by remember { mutableIntStateOf(0) }
    var isRefreshingPreview by remember { mutableStateOf(false) }
    var renderedPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var lastRefreshedAt by remember { mutableStateOf("") }
    var previewFallbackNotice by remember { mutableStateOf<String?>(null) }

    val resolvedInstitute = instituteName.ifBlank { "Jamiah Muhammadia Badaria" }
    val dateStr = remember(refreshNonce) {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
    }
    val hasAnySkinPhoto = remember(summary) {
        summary.studentSummaries.any { stu -> stu.records.any { it.photoBase64.isNotBlank() } }
    }

    val triggerRefresh: () -> Unit = {
        if (!isRefreshingPreview) {
            onRefreshData?.invoke()
            statusMessage = null
            refreshNonce++
        }
    }

    // Re-render actual PDF pages whenever data or refreshNonce changes
    LaunchedEffect(resolvedInstitute, summary, refreshNonce) {
        isRefreshingPreview = true
        previewFallbackNotice = null
        val newPages = withContext(Dispatchers.IO) {
            val cacheDir = context.cacheDir
            val tempPdf = File(cacheDir, "eid_skin_live_preview_${System.currentTimeMillis()}.pdf")
            var pdfDoc: android.graphics.pdf.PdfDocument? = null
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                // Clean up stale preview cache files
                cacheDir.listFiles { f ->
                    f.name.startsWith("eid_skin_live_preview_") && f.name.endsWith(".pdf") && f != tempPdf
                }?.forEach { runCatching { it.delete() } }

                pdfDoc = EidSkinPdfReportGenerator.buildCompletePdfDocument(
                    context = context,
                    instituteName = resolvedInstitute,
                    summary = summary
                )
                FileOutputStream(tempPdf).use { out ->
                    pdfDoc.writeTo(out)
                }
                pdfDoc.close()
                pdfDoc = null

                pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                val pages = mutableListOf<Bitmap>()
                val targetWidthPx = 1080
                for (i in 0 until renderer.pageCount) {
                    val page = renderer.openPage(i)
                    try {
                        val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val bmpW = targetWidthPx
                        val bmpH = (bmpW * ratio).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        pages.add(bmp)
                    } finally {
                        page.close()
                    }
                }
                Result.success(pages)
            } catch (t: Throwable) {
                Result.failure(t)
            } finally {
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
                runCatching { pdfDoc?.close() }
                runCatching { tempPdf.delete() }
            }
        }
        newPages.onSuccess { pages ->
            renderedPages = pages
            lastRefreshedAt = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date())
        }.onFailure {
            renderedPages = emptyList()
            lastRefreshedAt = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date())
            previewFallbackNotice = "Showing summary layout preview (PDF bitmap renderer unavailable on this device)."
        }
        isRefreshingPreview = false
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .testTag("eid_pdf_preview_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EidSkinSubHeaderBar(
                title = "PDF Report Preview",
                urduSubtitle = "مکمل رپورٹ کا پیش نظارہ",
                palette = palette,
                onBack = onBack,
                trailingContent = {
                    IconButton(
                        onClick = triggerRefresh,
                        enabled = !isRefreshingPreview && !isGenerating,
                        modifier = Modifier.testTag("eid_pdf_preview_refresh_icon_btn")
                    ) {
                        if (isRefreshingPreview) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = palette.emeraldPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh PDF preview",
                                tint = palette.emeraldPrimary
                            )
                        }
                    }
                }
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (!clickLock.compareAndSet(false, true)) return@Button
                            isGenerating = true
                            statusMessage = null
                            scope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) {
                                        onGenerateReport(
                                            context,
                                            resolvedInstitute,
                                            summary
                                        )
                                    }
                                    result.onSuccess {
                                        isErrorMsg = false
                                        statusMessage = "Complete PDF Report generated and saved to Downloads/JamiahBadaria."
                                    }.onFailure { err ->
                                        isErrorMsg = true
                                        statusMessage = err.message ?: "Failed to generate PDF report."
                                    }
                                } finally {
                                    isGenerating = false
                                    clickLock.set(false)
                                }
                            }
                        },
                        enabled = !isGenerating,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("eid_generate_pdf_report_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalBlue,
                            contentColor = PureWhite
                        )
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.2.dp, color = PureWhite)
                            Spacer(Modifier.width(10.dp))
                            Text("Generating...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            triggerRefresh()
                            Toast.makeText(context, "Refreshing PDF preview...", Toast.LENGTH_SHORT).show()
                        },
                        enabled = !isRefreshingPreview && !isGenerating,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("eid_pdf_preview_refresh_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.3.dp, palette.emeraldPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.emeraldPrimary)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh preview", modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRefreshingPreview) "Refreshing..." else "Refresh", fontWeight = FontWeight.Bold)
                    }
                }

                if (isRefreshingPreview) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                        color = palette.emeraldPrimary,
                        trackColor = palette.emeraldLightContainer
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pageLabel = when {
                        isRefreshingPreview -> "Rendering latest PDF preview..."
                        renderedPages.isNotEmpty() -> "Live PDF • ${renderedPages.size} page${if (renderedPages.size == 1) "" else "s"}"
                        else -> "Summary Layout Preview"
                    }
                    Text(
                        text = pageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.emeraldPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (lastRefreshedAt.isNotBlank()) {
                        Text(
                            text = "Updated $lastRefreshedAt",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedText
                        )
                    }
                }
            }
        }

        if (statusMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isErrorMsg) MaterialTheme.colorScheme.errorContainer else palette.emeraldLightContainer,
                    border = BorderStroke(1.dp, if (isErrorMsg) MaterialTheme.colorScheme.error else palette.emeraldPrimary)
                ) {
                    Text(
                        text = statusMessage!!,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isErrorMsg) MaterialTheme.colorScheme.onErrorContainer else palette.titleText
                    )
                }
            }
        }

        if (previewFallbackNotice != null) {
            item {
                Text(
                    text = previewFallbackNotice!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
        }

        // Actual rendered PDF pages (exact match to exported PDF with updated heading & expanded uniform photos)
        if (renderedPages.isNotEmpty()) {
            itemsIndexed(renderedPages) { pageIdx, bitmap ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("eid_pdf_rendered_page_${pageIdx + 1}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.5.dp, DeepNavyBlue.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PaleBlue)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Page ${pageIdx + 1} of ${renderedPages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepNavyBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "A4 PDF Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryBlue
                            )
                        }
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Eid skin PDF report page ${pageIdx + 1}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        } else {
        // Fallback clean White & Blue/Cyan Certificate Preview while loading or if PdfRenderer is unavailable
        item {
            val whitePaper = PureWhite
            val navyAccent = DeepNavyBlue
            val cyanFrame = BrightBlue
            val ink = LightMainText

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = whitePaper),
                border = BorderStroke(2.dp, navyAccent)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, cyanFrame.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OfficialInstituteLogo(size = 54.dp, cornerRadius = 16.dp)

                    Text(
                        text = "جامعہ محمدیہ بدریہ",
                        fontFamily = UrduNastaliqFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = navyAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = instituteName.ifBlank { "JAMIAH MUHAMMADIA BADARIA" }.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.horizontalGradient(listOf(DeepNavyBlue, RoyalBlue, PrimaryBlue)))
                            .border(1.2.dp, cyanFrame, RoundedCornerShape(24.dp))
                            .padding(vertical = 10.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "عید کی کھالوں کا حساب",
                                fontFamily = UrduNastaliqFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "EID SKIN COLLECTION REPORT",
                                style = MaterialTheme.typography.labelSmall,
                                color = PaleBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // 4 Preview KPI Mini-Boxes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "کل طلباء" to "${summary.totalStudents}",
                            "کل کھالیں" to "${summary.totalCollectedSkins}",
                            "رجسٹرڈ" to "${summary.registeredStudentsCount}",
                            "دستی" to "${summary.manualStudentsCount}"
                        ).forEach { (lbl, v) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, LightBorder, RoundedCornerShape(8.dp))
                            ) {
                                Text(
                                    text = lbl,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(PaleBlue)
                                        .padding(vertical = 3.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = navyAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = v,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(RoyalBlue)
                                        .padding(vertical = 5.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = LightBorder)

                    // Table Header Preview
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(navyAccent)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (hasAnySkinPhoto) "Skin Photo & Name" else "Skin Name",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.weight(1.2f)
                        )
                        Text(
                            text = "Student Photo & Name",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1.3f)
                        )
                    }

                    if (summary.studentSummaries.isEmpty()) {
                        Text(
                            text = "No students or skins added yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ink,
                            modifier = Modifier.padding(12.dp)
                        )
                    } else {
                        summary.studentSummaries.forEach { stuSum ->
                            if (stuSum.records.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(PureWhite)
                                        .border(0.6.dp, LightBorder)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("No skins (0)", style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.weight(1.2f))
                                    Row(
                                        modifier = Modifier.weight(1.3f),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stuSum.student.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ink,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        EidSkinStudentPhotoThumb(
                                            name = stuSum.student.name,
                                            photoBase64 = stuSum.resolvedPhotoBase64,
                                            photoUrl = stuSum.resolvedPhotoUrl,
                                            palette = palette,
                                            size = 40.dp
                                        )
                                    }
                                }
                            } else {
                                stuSum.records.forEachIndexed { rIdx, rec ->
                                    val rowColor = if (rIdx % 2 == 0) PureWhite else SoftBlue
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(rowColor)
                                            .border(0.6.dp, LightBorder)
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1.2f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (rec.photoBase64.isNotBlank()) {
                                                EidSkinThumbnail(photoBase64 = rec.photoBase64, palette = palette, size = 36.dp)
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            Column {
                                                Text(
                                                    text = if (rec.effectiveQuantity > 1) "${rec.skinName} (x${rec.effectiveQuantity})" else rec.skinName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ink,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (rec.entryDate.isNotBlank()) {
                                                    Text(
                                                        text = rec.entryDate,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = PrimaryBlue,
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.weight(1.3f),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = stuSum.student.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ink,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "کل کھالیں: ${stuSum.skinCount}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PrimaryBlue
                                                )
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            EidSkinStudentPhotoThumb(
                                                name = stuSum.student.name,
                                                photoBase64 = stuSum.resolvedPhotoBase64,
                                                photoUrl = stuSum.resolvedPhotoUrl,
                                                palette = palette,
                                                size = 40.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("مدیر انتظامی • Principal Signature", style = MaterialTheme.typography.labelSmall, color = navyAccent)
                        Text("تاریخ: $dateStr", style = MaterialTheme.typography.labelSmall, color = ink)
                    }
                }
            }
        }
        }
    }
}

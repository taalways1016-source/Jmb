package com.example.ui.screens.admin

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.DocumentCategory
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.util.DocumentScannerProcessor
import com.example.util.PreparedDocumentUpload
import com.example.util.ScanFilterMode
import com.example.util.ScanQuad
import com.example.util.ScannedPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

/**
 * Full-screen CamScanner-style Multi-Page Document Scanner dialog saving crisp enhanced A4 PDFs
 * directly into the selected student's permanent ID digital folder in JMB Document Vault.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CamScannerModal(
    student: Student,
    categories: List<DocumentCategory>,
    onDismiss: () -> Unit,
    onSaveScannedPdf: (category: DocumentCategory, prepared: PreparedDocumentUpload, notes: String, allowStudentAccess: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pages = remember { mutableStateListOf<ScannedPage>() }
    var activePageIndex by remember { mutableIntStateOf(0) }
    var cropEditMode by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var showCameraRationale by remember { mutableStateOf(false) }
    var cameraDeniedMessage by remember { mutableStateOf<String?>(null) }

    var selectedCategory by remember(categories) { mutableStateOf(categories.firstOrNull() ?: DocumentCategory("other_documents", "Other Documents")) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var documentTitle by remember(student) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        mutableStateOf("Scan_${student.rollNumber.ifBlank { "Student" }}_$stamp")
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun ingestBitmap(rawBmp: Bitmap) {
        scope.launch {
            isProcessing = true
            val detected = withContext(Dispatchers.Default) {
                val maxDim = 2000
                val scaled = if (rawBmp.width > maxDim || rawBmp.height > maxDim) {
                    val ratio = maxDim.toFloat() / maxOf(rawBmp.width, rawBmp.height).toFloat()
                    Bitmap.createScaledBitmap(rawBmp, (rawBmp.width * ratio).toInt(), (rawBmp.height * ratio).toInt(), true)
                } else rawBmp
                val autoQuad = DocumentScannerProcessor.detectDocumentEdges(scaled)
                val page = ScannedPage(
                    originalBitmap = scaled,
                    quad = autoQuad,
                    filterMode = ScanFilterMode.COLOR_ENHANCE,
                )
                page.copy(processedBitmap = DocumentScannerProcessor.processPage(page))
            }
            pages.add(detected)
            activePageIndex = pages.lastIndex
            cropEditMode = false
            isProcessing = false
        }
    }

    fun ingestUri(uri: Uri) {
        scope.launch {
            isProcessing = true
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
            isProcessing = false
            if (bmp != null) {
                ingestBitmap(bmp)
            } else {
                Toast.makeText(context, "Unable to read captured image.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            ingestUri(uri)
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) ingestUri(uri)
    }

    fun launchCameraNow() {
        runCatching {
            val dir = File(context.cacheDir, "scanner").apply { mkdirs() }
            val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Camera unavailable: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            cameraDeniedMessage = null
            launchCameraNow()
        } else {
            cameraDeniedMessage = "Camera permission was denied. You can still scan & enhance documents using Gallery Import."
        }
    }

    fun requestOrLaunchCamera() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchCameraNow()
        } else {
            showCameraRationale = true
        }
    }

    fun reprocessActivePage(transform: (ScannedPage) -> ScannedPage) {
        if (activePageIndex !in pages.indices) return
        val updated = transform(pages[activePageIndex])
        pages[activePageIndex] = updated
        scope.launch {
            isProcessing = true
            val proc = withContext(Dispatchers.Default) {
                DocumentScannerProcessor.processPage(updated)
            }
            if (activePageIndex in pages.indices && pages[activePageIndex].id == updated.id) {
                pages[activePageIndex] = updated.copy(processedBitmap = proc)
            }
            isProcessing = false
        }
    }

    BackHandler(onBack = onDismiss)

    if (showCameraRationale) {
        AlertDialog(
            onDismissRequest = { showCameraRationale = false },
            title = { Text("Camera Permission Needed", fontWeight = FontWeight.Bold) },
            text = {
                Text("Jamiah Muhammadia Badaria needs Camera access to scan physical student documents, detect edges automatically, correct perspective, and create clear multi-page PDFs. You may deny permission and import images from Gallery instead.")
            },
            confirmButton = {
                Button(onClick = {
                    showCameraRationale = false
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }) { Text("Allow Camera") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCameraRationale = false
                    pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Use Gallery Instead") }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Surface(
            color = Color(0xFF0B1220),
            modifier = Modifier.fillMaxSize().testTag("cam_scanner_modal")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeepNavyBlue)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("cam_scanner_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = PureWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "JMB Smart Document Scanner",
                            color = PureWhite,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${student.name} • Roll ${student.rollNumber} • ${pages.size} page(s)",
                            color = Color(0xFFBFDBFE),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = ::requestOrLaunchCamera, modifier = Modifier.testTag("cam_scanner_capture_btn")) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = "Scan page with camera", tint = PureWhite)
                    }
                    IconButton(
                        onClick = { pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.testTag("cam_scanner_gallery_btn")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Import page from gallery", tint = PureWhite)
                    }
                }

                if (!cameraDeniedMessage.isNullOrBlank()) {
                    Surface(color = Color(0xFF7C2D12), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            cameraDeniedMessage.orEmpty(),
                            color = Color(0xFFFFEDD5),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                // Main Preview / Crop Stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (pages.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(64.dp))
                            Text(
                                "Scan Physical Documents",
                                color = PureWhite,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Auto edge detection • Perspective correction • B&W / Grayscale / Enhanced filters • Multi-page PDF",
                                color = Color(0xFFCBD5E1),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(
                                    onClick = ::requestOrLaunchCamera,
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("cam_scanner_start_camera_btn")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open Camera")
                                }
                                OutlinedButton(
                                    onClick = { pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    border = BorderStroke(1.dp, Color(0xFF60A5FA)),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("cam_scanner_import_gallery_btn")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color(0xFF93C5FD), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gallery Import", color = PureWhite)
                                }
                            }
                        }
                    } else {
                        val activePage = pages[activePageIndex.coerceIn(pages.indices)]
                        if (cropEditMode) {
                            InteractiveQuadCropStage(
                                bitmap = activePage.originalBitmap,
                                quad = activePage.quad,
                                onQuadChange = { newQuad ->
                                    pages[activePageIndex] = activePage.copy(quad = newQuad)
                                }
                            )
                        } else {
                            val displayBmp = activePage.processedBitmap ?: activePage.originalBitmap
                            Image(
                                bitmap = displayBmp.asImageBitmap(),
                                contentDescription = "Scanned page ${activePageIndex + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }

                    if (isProcessing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(color = Color(0xFF60A5FA))
                                Text("Enhancing page...", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Editing Toolbar & Multi-page strip
                if (pages.isNotEmpty()) {
                    val activePage = pages[activePageIndex.coerceIn(pages.indices)]
                    Surface(
                        color = Color(0xFF111827),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Action strip: Crop / Apply Crop / Auto-Edge / Rotate / Reorder / Delete
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = cropEditMode,
                                    onClick = {
                                        if (cropEditMode) {
                                            cropEditMode = false
                                            reprocessActivePage { it }
                                        } else {
                                            cropEditMode = true
                                        }
                                    },
                                    label = { Text(if (cropEditMode) "Apply Crop" else "Manual Crop") },
                                    leadingIcon = { Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlue, selectedLabelColor = PureWhite),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        scope.launch {
                                            val auto = withContext(Dispatchers.Default) { DocumentScannerProcessor.detectDocumentEdges(activePage.originalBitmap) }
                                            reprocessActivePage { it.copy(quad = auto) }
                                        }
                                    },
                                    label = { Text("Auto Edge") },
                                    leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                IconButton(
                                    onClick = { reprocessActivePage { it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) } },
                                    modifier = Modifier.testTag("cam_scanner_rotate_btn")
                                ) {
                                    Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate 90 degrees", tint = PureWhite)
                                }
                                IconButton(
                                    enabled = activePageIndex > 0,
                                    onClick = {
                                        val i = activePageIndex
                                        if (i > 0) {
                                            val tmp = pages[i]
                                            pages[i] = pages[i - 1]
                                            pages[i - 1] = tmp
                                            activePageIndex = i - 1
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move page left", tint = if (activePageIndex > 0) PureWhite else Color.Gray)
                                }
                                IconButton(
                                    enabled = activePageIndex < pages.lastIndex,
                                    onClick = {
                                        val i = activePageIndex
                                        if (i < pages.lastIndex) {
                                            val tmp = pages[i]
                                            pages[i] = pages[i + 1]
                                            pages[i + 1] = tmp
                                            activePageIndex = i + 1
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move page right", tint = if (activePageIndex < pages.lastIndex) PureWhite else Color.Gray)
                                }
                                IconButton(
                                    onClick = {
                                        pages.removeAt(activePageIndex)
                                        activePageIndex = activePageIndex.coerceAtMost((pages.size - 1).coerceAtLeast(0))
                                    }
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete page", tint = Color(0xFFF87171))
                                }
                            }

                            // Filter Chips
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ScanFilterMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = activePage.filterMode == mode,
                                        onClick = { reprocessActivePage { it.copy(filterMode = mode) } },
                                        label = { Text(mode.label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoyalBlue,
                                            selectedLabelColor = PureWhite
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            // Brightness & Contrast sliders (compact)
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Bright", color = Color(0xFFCBD5E1), fontSize = 11.sp, modifier = Modifier.width(46.dp))
                                Slider(
                                    value = activePage.brightness,
                                    onValueChange = { v -> pages[activePageIndex] = activePage.copy(brightness = v) },
                                    onValueChangeFinished = { reprocessActivePage { it } },
                                    valueRange = -50f..50f,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Contrast", color = Color(0xFFCBD5E1), fontSize = 11.sp, modifier = Modifier.width(56.dp))
                                Slider(
                                    value = activePage.contrast,
                                    onValueChange = { v -> pages[activePageIndex] = activePage.copy(contrast = v) },
                                    onValueChangeFinished = { reprocessActivePage { it } },
                                    valueRange = 0.6f..1.8f,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Thumbnail strip
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pages.forEachIndexed { idx, p ->
                                    val thumb = p.processedBitmap ?: p.originalBitmap
                                    Box(
                                        modifier = Modifier
                                            .size(width = 52.dp, height = 66.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                width = if (idx == activePageIndex) 2.5.dp else 1.dp,
                                                color = if (idx == activePageIndex) Color(0xFF60A5FA) else Color(0xFF334155),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                activePageIndex = idx
                                                cropEditMode = false
                                            }
                                    ) {
                                        Image(
                                            bitmap = thumb.asImageBitmap(),
                                            contentDescription = "Page ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            color = DeepNavyBlue.copy(alpha = 0.85f),
                                            modifier = Modifier.align(Alignment.BottomEnd)
                                        ) {
                                            Text("${idx + 1}", color = PureWhite, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 4.dp))
                                        }
                                    }
                                }
                            }

                            // Save Metadata & CTA
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExposedDropdownMenuBox(
                                    expanded = categoryExpanded,
                                    onExpandedChange = { categoryExpanded = it },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = selectedCategory.name,
                                        onValueChange = {},
                                        readOnly = true,
                                        singleLine = true,
                                        label = { Text("Category", color = Color(0xFF93C5FD)) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                                        categories.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat.name) },
                                                onClick = {
                                                    selectedCategory = cat
                                                    categoryExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                                Button(
                                    enabled = !isProcessing && pages.isNotEmpty(),
                                    onClick = {
                                        scope.launch {
                                            isProcessing = true
                                            val cleanName = documentTitle.trim().ifBlank { "Scan_${student.rollNumber}" }
                                                .let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
                                            val result = withContext(Dispatchers.Default) {
                                                val bitmaps = pages.map { p -> p.processedBitmap ?: DocumentScannerProcessor.processPage(p) }
                                                DocumentScannerProcessor.buildMultiPagePdf(bitmaps).mapCatching { pdfBytes ->
                                                    com.example.util.StudentDocumentFileHelper.prepareUploadFromBytes(
                                                        fileName = cleanName,
                                                        mimeType = "application/pdf",
                                                        rawBytes = pdfBytes,
                                                    ).getOrThrow()
                                                }
                                            }
                                            isProcessing = false
                                            result.onSuccess { prepared ->
                                                onSaveScannedPdf(
                                                    selectedCategory,
                                                    prepared,
                                                    "Scanned via JMB Smart Scanner (${pages.size} page(s))",
                                                    false
                                                )
                                                onDismiss()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.localizedMessage ?: "PDF creation failed", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                    modifier = Modifier.heightIn(min = 52.dp).testTag("cam_scanner_save_pdf_btn")
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save PDF (${pages.size})")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveQuadCropStage(
    bitmap: Bitmap,
    quad: ScanQuad,
    onQuadChange: (ScanQuad) -> Unit,
) {
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    var draggingCorner by remember { mutableIntStateOf(-1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
            .pointerInput(quad, boxSize) {
                detectDragGestures(
                    onDragStart = { start ->
                        val w = boxSize.width.coerceAtLeast(1).toFloat()
                        val h = boxSize.height.coerceAtLeast(1).toFloat()
                        val pts = quad.toPointsList().map { Offset(it.first * w, it.second * h) }
                        var bestIdx = -1
                        var bestDist = 110f
                        pts.forEachIndexed { idx, pt ->
                            val d = hypot(pt.x - start.x, pt.y - start.y)
                            if (d < bestDist) {
                                bestDist = d
                                bestIdx = idx
                            }
                        }
                        draggingCorner = bestIdx
                    },
                    onDragEnd = { draggingCorner = -1 },
                    onDragCancel = { draggingCorner = -1 },
                    onDrag = { change, _ ->
                        val i = draggingCorner
                        if (i !in 0..3) return@detectDragGestures
                        change.consume()
                        val nx = (change.position.x / boxSize.width.coerceAtLeast(1)).coerceIn(0.01f, 0.99f)
                        val ny = (change.position.y / boxSize.height.coerceAtLeast(1)).coerceIn(0.01f, 0.99f)
                        val next = when (i) {
                            0 -> quad.copy(topLeft = nx to ny)
                            1 -> quad.copy(topRight = nx to ny)
                            2 -> quad.copy(bottomRight = nx to ny)
                            else -> quad.copy(bottomLeft = nx to ny)
                        }
                        onQuadChange(next)
                    }
                )
            }
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Drag corners to crop document",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pts = quad.toPointsList().map { Offset(it.first * size.width, it.second * size.height) }
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                lineTo(pts[1].x, pts[1].y)
                lineTo(pts[2].x, pts[2].y)
                lineTo(pts[3].x, pts[3].y)
                close()
            }
            drawPath(path, color = Color(0xFF38BDF8).copy(alpha = 0.22f))
            drawPath(path, color = Color(0xFF38BDF8), style = Stroke(width = 4f))
            pts.forEach { pt ->
                drawCircle(color = PureWhite, radius = 16f, center = pt)
                drawCircle(color = PrimaryBlue, radius = 11f, center = pt)
            }
        }
    }
}

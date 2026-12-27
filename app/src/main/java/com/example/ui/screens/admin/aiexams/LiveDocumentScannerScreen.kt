package com.example.ui.screens.admin.aiexams

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.YuvImage
import android.media.Image
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.ParsedQrInfo
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.theme.WarningOrange
import com.example.util.AiExamPdfGenerator
import com.example.util.DocumentBoundary
import com.example.util.QrAndDocumentVisionHelper
import com.example.util.ScannedPageItem
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private const val SCANNER_TAG = "LiveDocumentScanner"

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun extractMediaImage(imageProxy: ImageProxy): Image? = imageProxy.image

@Composable
fun LiveDocumentScannerScreen(
    purposeTitle: String = "Document & QR Scanner",
    maxPages: Int = 8,
    onClose: () -> Unit,
    onConfirmScannedPages: (pages: List<Bitmap>, detectedQr: ParsedQrInfo?) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val capturedPages = remember { mutableStateListOf<ScannedPageItem>() }
    var latestQr by remember { mutableStateOf<ParsedQrInfo?>(null) }
    var currentBoundary by remember { mutableStateOf(DocumentBoundary.defaultGuide()) }
    var showReviewScreen by remember { mutableStateOf(false) }
    var showQrDetailsDialog by remember { mutableStateOf(false) }
    var autoCaptureEnabled by remember { mutableStateOf(true) }
    var flashEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    var cameraControlRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    val captureLock = remember { AtomicBoolean(false) }
    val stableFrameCount = remember { intArrayOf(0) }
    val lastAutoCaptureMs = remember { AtomicLong(0L) }

    BackHandler {
        if (showReviewScreen) {
            showReviewScreen = false
        } else {
            onClose()
        }
    }

    if (!hasCameraPermission) {
        ScannerPermissionDeniedScreen(
            purposeTitle = purposeTitle,
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onClose = onClose
        )
        return
    }

    fun performCapture(isAuto: Boolean = false) {
        val capture = imageCaptureRef ?: return
        if (capturedPages.size >= maxPages) {
            if (!isAuto) {
                Toast.makeText(context, "Maximum $maxPages pages reached. Review pages to continue.", Toast.LENGTH_SHORT).show()
                showReviewScreen = true
            }
            return
        }
        if (!captureLock.compareAndSet(false, true)) return
        isCapturing = true

        val mainExecutor = ContextCompat.getMainExecutor(context)
        capture.takePicture(
            mainExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val boundarySnapshot = currentBoundary
                    scope.launch {
                        try {
                            val item = withContext(Dispatchers.IO) {
                                val rawBitmap = imageProxyToUprightBitmap(image)
                                image.close()
                                if (rawBitmap == null) return@withContext null

                                val detectedBounds = if (boundarySnapshot.detected) {
                                    boundarySnapshot
                                } else {
                                    QrAndDocumentVisionHelper.detectDocumentBoundary(rawBitmap)
                                }
                                val processed = QrAndDocumentVisionHelper.processScannedDocumentPage(
                                    sourceBitmap = rawBitmap,
                                    boundary = detectedBounds,
                                    enhanceContrast = true
                                )
                                val qrOnPage = QrAndDocumentVisionHelper.decodeQrFromBitmap(rawBitmap)
                                    ?: QrAndDocumentVisionHelper.decodeQrFromBitmap(processed)
                                ScannedPageItem(
                                    id = UUID.randomUUID().toString(),
                                    rawBitmap = rawBitmap,
                                    processedBitmap = processed,
                                    boundary = detectedBounds,
                                    enhanced = true,
                                    qrInfo = qrOnPage
                                )
                            }
                            if (item != null) {
                                capturedPages.add(item)
                                if (item.qrInfo != null && (latestQr == null || !latestQr!!.isValid)) {
                                    latestQr = item.qrInfo
                                }
                                Toast.makeText(
                                    context,
                                    "Captured Page ${capturedPages.size}/$maxPages",
                                    Toast.LENGTH_SHORT
                                ).show()
                                if (capturedPages.size == 1 && isAuto) {
                                    // Keep ready for additional pages or review tap
                                    lastAutoCaptureMs.set(System.currentTimeMillis())
                                }
                            }
                        } catch (t: Throwable) {
                            Log.e(SCANNER_TAG, "Capture processing failed", t)
                        } finally {
                            isCapturing = false
                            captureLock.set(false)
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(SCANNER_TAG, "Image capture failed", exception)
                    isCapturing = false
                    captureLock.set(false)
                    Toast.makeText(context, "Capture failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showReviewScreen) {
        ScannedPagesReviewScreen(
            pages = capturedPages,
            bestQr = latestQr ?: capturedPages.firstOrNull { it.qrInfo != null }?.qrInfo,
            maxPages = maxPages,
            onBackToCamera = { showReviewScreen = false },
            onToggleEnhance = { index ->
                val item = capturedPages.getOrNull(index) ?: return@ScannedPagesReviewScreen
                scope.launch(Dispatchers.IO) {
                    val nextEnhanced = !item.enhanced
                    val rebuilt = QrAndDocumentVisionHelper.processScannedDocumentPage(
                        sourceBitmap = item.rawBitmap,
                        boundary = item.boundary,
                        enhanceContrast = nextEnhanced
                    )
                    withContext(Dispatchers.Main) {
                        if (index in capturedPages.indices) {
                            capturedPages[index] = item.copy(processedBitmap = rebuilt, enhanced = nextEnhanced)
                        }
                    }
                }
            },
            onRotatePage = { index ->
                val item = capturedPages.getOrNull(index) ?: return@ScannedPagesReviewScreen
                scope.launch(Dispatchers.IO) {
                    val rotRaw = QrAndDocumentVisionHelper.rotateBitmap90(item.rawBitmap)
                    val rotProc = QrAndDocumentVisionHelper.rotateBitmap90(item.processedBitmap)
                    withContext(Dispatchers.Main) {
                        if (index in capturedPages.indices) {
                            capturedPages[index] = item.copy(rawBitmap = rotRaw, processedBitmap = rotProc)
                        }
                    }
                }
            },
            onDeletePage = { index ->
                if (index in capturedPages.indices) {
                    capturedPages.removeAt(index)
                    if (capturedPages.isEmpty()) showReviewScreen = false
                }
            },
            onSavePdf = {
                val bitmaps = capturedPages.map { it.processedBitmap }
                val res = AiExamPdfGenerator.generateAndShareScannedPagesPdf(
                    context = context,
                    pages = bitmaps,
                    title = "JamiahScan_${purposeTitle.take(18)}"
                )
                res.onSuccess {
                    Toast.makeText(context, "Scanned PDF saved & ready to share", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Failed to export PDF", Toast.LENGTH_LONG).show()
                }
            },
            onConfirmUse = {
                val bitmaps = capturedPages.map { it.processedBitmap }
                val bestQr = latestQr ?: capturedPages.firstOrNull { it.qrInfo != null }?.qrInfo
                onConfirmScannedPages(bitmaps, bestQr)
            }
        )
        return
    }

    // Main Live Interactive Scanner Screen
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("live_scanner_root")
    ) {
        // 1. Live CameraX Preview + Analyzer
        val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
        val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

        DisposableEffect(lifecycleOwner) {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            val mainExecutor = ContextCompat.getMainExecutor(context)
            var lastAnalyzeMs = 0L
            var lastQrScanMs = 0L

            cameraProviderFuture.addListener(
                {
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val imageCapture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                        imageCaptureRef = imageCapture

                        val analyzer = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        analyzer.setAnalyzer(analyzerExecutor) { imageProxy ->
                            try {
                                val now = System.currentTimeMillis()
                                if (now - lastAnalyzeMs >= 130L) {
                                    lastAnalyzeMs = now
                                    val yPlane = imageProxy.planes.firstOrNull()
                                    if (yPlane != null) {
                                        val buf = yPlane.buffer
                                        val bytes = ByteArray(buf.remaining())
                                        buf.get(bytes)
                                        val detected = QrAndDocumentVisionHelper.detectDocumentBoundaryFromLuma(
                                            yBytes = bytes,
                                            width = imageProxy.width,
                                            height = imageProxy.height,
                                            rowStride = yPlane.rowStride,
                                            rotationDegrees = imageProxy.imageInfo.rotationDegrees
                                        )
                                        mainExecutor.execute {
                                            currentBoundary = detected
                                            if (detected.detected && autoCaptureEnabled && capturedPages.isEmpty()) {
                                                stableFrameCount[0] = stableFrameCount[0] + 1
                                                if (stableFrameCount[0] >= 10 &&
                                                    now - lastAutoCaptureMs.get() > 3500L &&
                                                    !captureLock.get()
                                                ) {
                                                    stableFrameCount[0] = 0
                                                    lastAutoCaptureMs.set(now)
                                                    performCapture(isAuto = true)
                                                }
                                            } else if (!detected.detected) {
                                                stableFrameCount[0] = 0
                                            }
                                        }
                                    }
                                }

                                // Throttled local QR detection directly from CameraX mediaImage
                                val mediaImage = extractMediaImage(imageProxy)
                                if (mediaImage != null && now - lastQrScanMs >= 280L) {
                                    lastQrScanMs = now
                                    val inputImg = InputImage.fromMediaImage(
                                        mediaImage,
                                        imageProxy.imageInfo.rotationDegrees
                                    )
                                    val qrRes = runBlocking {
                                        QrAndDocumentVisionHelper.decodeQrFromInputImage(inputImg)
                                    }
                                    if (qrRes != null) {
                                        mainExecutor.execute {
                                            // Avoid overwriting a valid decoded QR with stale duplicates unless changed
                                            if (latestQr == null || qrRes.rawValue != latestQr?.rawValue) {
                                                latestQr = qrRes
                                            }
                                        }
                                    }
                                }
                            } catch (t: Throwable) {
                                Log.w(SCANNER_TAG, "Frame analysis skip: ${t.message}")
                            } finally {
                                imageProxy.close()
                            }
                        }

                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageCapture,
                            analyzer
                        )
                        cameraControlRef = camera
                        camera.cameraControl.enableTorch(flashEnabled)
                        cameraError = null
                    } catch (e: Exception) {
                        Log.e(SCANNER_TAG, "Camera bind failed", e)
                        cameraError = e.localizedMessage ?: "Camera unavailable on this device."
                    }
                },
                mainExecutor
            )

            onDispose {
                runCatching { cameraControlRef?.cameraControl?.enableTorch(false) }
                runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
                runCatching { analyzerExecutor.shutdown() }
            }
        }

        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        if (cameraError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC0A1628)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = cameraError ?: "Camera unavailable",
                    color = PureWhite,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
        }

        // 2. Glowing Cyan/Blue 4-Corner Live Document Edge Overlay
        LiveDocumentEdgeOverlay(
            boundary = currentBoundary,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 92.dp, bottom = 140.dp)
        )

        // 3. Top Header Bar matching Reference ("Jamiah Muhammadia Badaria", Urdu motto, circular Back & Torch)
        Surface(
            color = PureWhite,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = PaleBlue,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .testTag("scanner_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = DeepNavyBlue
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    com.example.ui.components.OfficialInstituteLogo(
                        size = 42.dp,
                        cornerRadius = 10.dp,
                        showBorder = false,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Jamiah Muhammadia Badaria",
                            color = DeepNavyBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "علم • عمل • اصلاح",
                            fontFamily = UrduNastaliqFamily,
                            color = DeepNavyBlue,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (flashEnabled) PrimaryBlue else PaleBlue,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable {
                            val next = !flashEnabled
                            flashEnabled = next
                            cameraControlRef?.cameraControl?.enableTorch(next)
                        }
                        .testTag("scanner_flash_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = if (flashEnabled) "Turn off flashlight" else "Turn on flashlight",
                            tint = if (flashEnabled) PureWhite else DeepNavyBlue
                        )
                    }
                }
            }
        }

        // 4. Top Status Pill ("Auto Detecting Document...") - interactive toggle for auto-capture
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureWhite.copy(alpha = 0.94f),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 82.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable { autoCaptureEnabled = !autoCaptureEnabled }
                .testTag("scanner_auto_detect_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (autoCaptureEnabled) BrightBlue else WarningOrange)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (autoCaptureEnabled) "Auto Detecting Document..." else "Manual Capture Mode",
                    color = DeepNavyBlue,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }

        // 5. Right-Side Vertical Floating Indicator Cards ("QR Detected" & "Document Detected")
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            ScannerFloatingIndicatorCard(
                icon = Icons.Default.QrCode2,
                label = if (latestQr == null) "QR\nScanning" else if (latestQr!!.isValid) "QR\nDetected" else "QR\nUnreadable",
                isActive = latestQr?.isValid == true,
                isWarning = latestQr != null && !latestQr!!.isValid,
                onClick = { showQrDetailsDialog = true },
                testTag = "scanner_qr_indicator"
            )
            ScannerFloatingIndicatorCard(
                icon = Icons.Default.Description,
                label = "Document\nDetected",
                isActive = currentBoundary.detected,
                isWarning = false,
                onClick = { performCapture(isAuto = false) },
                testTag = "scanner_doc_indicator"
            )
        }

        // 6. Bottom Controls matching Reference Screenshot
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Bottom status pill ("Document Detected • Tap Capture")
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xCC0D1B2A),
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (currentBoundary.detected) Icons.Default.CheckCircle else Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = if (currentBoundary.detected) SuccessGreen else SkyBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isCapturing -> "Processing & Straightening..."
                            currentBoundary.detected -> "Document Detected • Tap Capture"
                            else -> "Align Paper Inside Frame • Tap Capture"
                        },
                        color = PureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Retake Pill
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xCC122846),
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable(enabled = capturedPages.isNotEmpty() && !isCapturing) {
                            if (capturedPages.isNotEmpty()) {
                                capturedPages.removeAt(capturedPages.lastIndex)
                                Toast.makeText(context, "Last scan removed. Ready to retake.", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .testTag("scanner_retake_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Retake",
                            tint = if (capturedPages.isNotEmpty()) PureWhite else PureWhite.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Retake",
                            color = if (capturedPages.isNotEmpty()) PureWhite else PureWhite.copy(alpha = 0.45f),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }

                // Glowing Blue Shutter Capture Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.25f))
                        .border(2.5.dp, SkyBlue, CircleShape)
                        .clickable(enabled = !isCapturing) { performCapture(isAuto = false) }
                        .testTag("scanner_capture_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(BrightBlue, RoyalBlue)))
                            .border(2.dp, PureWhite, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCapturing) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Capture Page",
                                tint = PureWhite,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                // Multi-Page Counter Pill (opens Review & Confirm)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = if (capturedPages.isNotEmpty()) RoyalBlue else Color(0xCC122846),
                    border = BorderStroke(
                        1.dp,
                        if (capturedPages.isNotEmpty()) SkyBlue else PureWhite.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable(enabled = capturedPages.isNotEmpty()) {
                            showReviewScreen = true
                        }
                        .testTag("scanner_multipage_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Collections,
                            contentDescription = "Review Multi-Page Scans",
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Multi-Page\n(${capturedPages.size}/$maxPages)",
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (showQrDetailsDialog) {
        val qr = latestQr
        AlertDialog(
            onDismissRequest = { showQrDetailsDialog = false },
            title = {
                Text(
                    text = when {
                        qr == null -> "No QR Code Detected Yet"
                        qr.isValid -> "Recognized Paper QR Data"
                        else -> "Unreadable / Damaged QR Code"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (qr == null) {
                        Text("Point the camera at a printed exam paper QR code to automatically extract Student ID, Roll No, Exam ID, and Paper Info.")
                    } else if (!qr.isValid) {
                        Text(qr.errorNote ?: "The detected QR code could not be parsed cleanly.")
                    } else {
                        qr.studentId?.let { Text("Student ID: $it", fontWeight = FontWeight.SemiBold) }
                        qr.rollNumber?.let { Text("Roll Number: $it", fontWeight = FontWeight.SemiBold) }
                        qr.examId?.let { Text("Exam ID: $it", fontWeight = FontWeight.SemiBold) }
                        qr.paperInfo?.let { Text("Paper Info: $it") }
                        qr.extraFields.forEach { (k, v) ->
                            Text("${k.replaceFirstChar { it.uppercase() }}: $v")
                        }
                        Text(
                            text = "Raw: ${qr.rawValue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrDetailsDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun LiveDocumentEdgeOverlay(
    boundary: DocumentBoundary,
    modifier: Modifier = Modifier,
) {
    val animOpts = tween<Float>(durationMillis = 140)
    val tlX by animateFloatAsState(boundary.topLeft.x, animOpts, label = "tlX")
    val tlY by animateFloatAsState(boundary.topLeft.y, animOpts, label = "tlY")
    val trX by animateFloatAsState(boundary.topRight.x, animOpts, label = "trX")
    val trY by animateFloatAsState(boundary.topRight.y, animOpts, label = "trY")
    val brX by animateFloatAsState(boundary.bottomRight.x, animOpts, label = "brX")
    val brY by animateFloatAsState(boundary.bottomRight.y, animOpts, label = "brY")
    val blX by animateFloatAsState(boundary.bottomLeft.x, animOpts, label = "blX")
    val blY by animateFloatAsState(boundary.bottomLeft.y, animOpts, label = "blY")

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pTL = Offset(tlX * w, tlY * h)
        val pTR = Offset(trX * w, trY * h)
        val pBR = Offset(brX * w, brY * h)
        val pBL = Offset(blX * w, blY * h)

        val quadPath = Path().apply {
            moveTo(pTL.x, pTL.y)
            lineTo(pTR.x, pTR.y)
            lineTo(pBR.x, pBR.y)
            lineTo(pBL.x, pBL.y)
            close()
        }

        val edgeAlpha = if (boundary.detected) 0.85f else 0.38f
        drawPath(
            path = quadPath,
            color = SkyBlue.copy(alpha = if (boundary.detected) 0.08f else 0.03f)
        )
        drawPath(
            path = quadPath,
            color = SkyBlue.copy(alpha = edgeAlpha * 0.65f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val cornerColor = if (boundary.detected) Color(0xFF38BDF8) else Color(0xFF93C5FD)
        val bracketLen = 30.dp.toPx()

        fun drawCornerBracket(corner: Offset, adjA: Offset, adjB: Offset) {
            val dA = adjA - corner
            val lenA = dA.getDistance().coerceAtLeast(1f)
            val dB = adjB - corner
            val lenB = dB.getDistance().coerceAtLeast(1f)
            val endA = corner + dA * (bracketLen / lenA)
            val endB = corner + dB * (bracketLen / lenB)

            val bracket = Path().apply {
                moveTo(endA.x, endA.y)
                lineTo(corner.x, corner.y)
                lineTo(endB.x, endB.y)
            }
            // Glow stroke
            drawPath(
                path = bracket,
                color = PrimaryBlue.copy(alpha = if (boundary.detected) 0.55f else 0.25f),
                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Bright foreground bracket
            drawPath(
                path = bracket,
                color = cornerColor,
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        drawCornerBracket(pTL, pTR, pBL)
        drawCornerBracket(pTR, pTL, pBR)
        drawCornerBracket(pBR, pTR, pBL)
        drawCornerBracket(pBL, pTL, pBR)
    }
}

@Composable
private fun ScannerFloatingIndicatorCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    isWarning: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xBD0E1C2F),
        border = BorderStroke(
            1.2.dp,
            when {
                isWarning -> WarningOrange
                isActive -> SuccessGreen.copy(alpha = 0.85f)
                else -> PureWhite.copy(alpha = 0.25f)
            }
        ),
        modifier = Modifier
            .width(82.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PureWhite,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                color = PureWhite,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isWarning -> WarningOrange
                            isActive -> SuccessGreen
                            else -> PureWhite.copy(alpha = 0.22f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isActive) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = PureWhite, modifier = Modifier.size(12.dp))
                } else if (isWarning) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = PureWhite, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ScannedPagesReviewScreen(
    pages: List<ScannedPageItem>,
    bestQr: ParsedQrInfo?,
    maxPages: Int,
    onBackToCamera: () -> Unit,
    onToggleEnhance: (Int) -> Unit,
    onRotatePage: (Int) -> Unit,
    onDeletePage: (Int) -> Unit,
    onSavePdf: () -> Unit,
    onConfirmUse: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("scanned_pages_review_screen")
    ) {
        Surface(color = PureWhite, shadowElevation = 3.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBackToCamera) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Camera", tint = DeepNavyBlue)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Review Scanned Pages (${pages.size}/$maxPages)",
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Auto-Cropped & Contrast Enhanced",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onBackToCamera,
                    enabled = pages.size < maxPages
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = "Scan Another Page", tint = PrimaryBlue)
                }
            }
        }

        if (bestQr != null) {
            Surface(
                color = if (bestQr.isValid) PaleBlue else Color(0xFFFEF3C7),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (bestQr.isValid) SkyBlue else WarningOrange)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (bestQr.isValid) Icons.Default.QrCode2 else Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = if (bestQr.isValid) RoyalBlue else WarningOrange
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (bestQr.isValid) "QR Verification Decoded" else "Damaged / Unreadable QR",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = DeepNavyBlue
                        )
                        val summary = if (bestQr.isValid) {
                            listOfNotNull(
                                bestQr.studentId?.let { "ID: $it" },
                                bestQr.rollNumber?.let { "Roll: $it" },
                                bestQr.examId?.let { "Exam: $it" },
                                bestQr.paperInfo
                            ).ifEmpty { listOf(bestQr.rawValue) }.joinToString(" • ")
                        } else {
                            bestQr.errorNote ?: "Could not verify QR content."
                        }
                        Text(text = summary, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(pages, key = { _, item -> item.id }) { idx, item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Page ${idx + 1}",
                                fontWeight = FontWeight.Bold,
                                color = DeepNavyBlue
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = item.enhanced,
                                    onClick = { onToggleEnhance(idx) },
                                    label = { Text("Enhance", fontSize = 11.sp) },
                                    leadingIcon = {
                                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                )
                                IconButton(onClick = { onRotatePage(idx) }) {
                                    Icon(Icons.Default.RotateRight, contentDescription = "Rotate Page", tint = RoyalBlue)
                                }
                                IconButton(onClick = { onDeletePage(idx) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Page", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Image(
                            bitmap = item.processedBitmap.asImageBitmap(),
                            contentDescription = "Scanned Page ${idx + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8FAFC))
                        )
                    }
                }
            }
        }

        Surface(color = PureWhite, shadowElevation = 6.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSavePdf,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save PDF", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onConfirmUse,
                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("confirm_scanned_pages_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use ${pages.size} Page${if (pages.size == 1) "" else "s"}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ScannerPermissionDeniedScreen(
    purposeTitle: String,
    onRequestPermission: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .testTag("scanner_permission_denied"),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "Camera Permission Required",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = DeepNavyBlue,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Jamiah Muhammadia Badaria needs Camera access for the $purposeTitle to detect document borders and scan exam QR codes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onClose, modifier = Modifier.height(48.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier.height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                    ) {
                        Text("Grant Camera Access")
                    }
                }
            }
        }
    }
}

/**
 * Converts a CameraX YUV_420_888 or JPEG [ImageProxy] cleanly into an upright [Bitmap].
 */
private fun imageProxyToUprightBitmap(image: ImageProxy): Bitmap? {
    val rawBitmap = if (image.format == ImageFormat.JPEG) {
        val buf = image.planes[0].buffer
        val bytes = ByteArray(buf.remaining())
        buf.get(bytes)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } else if (image.format == ImageFormat.YUV_420_888 && image.planes.size >= 3) {
        val yBuf = image.planes[0].buffer
        val uBuf = image.planes[1].buffer
        val vBuf = image.planes[2].buffer
        val ySize = yBuf.remaining()
        val uSize = uBuf.remaining()
        val vSize = vBuf.remaining()
        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuf.get(nv21, 0, ySize)
        vBuf.get(nv21, ySize, vSize)
        uBuf.get(nv21, ySize + vSize, uSize)
        val yuv = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuv.compressToJpeg(Rect(0, 0, image.width, image.height), 92, out)
        val jpegBytes = out.toByteArray()
        BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
    } else {
        null
    } ?: return null

    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) return rawBitmap
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
        if (it !== rawBitmap) rawBitmap.recycle()
    }
}

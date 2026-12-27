package com.example.ui.screens.publicportal

import android.Manifest
import android.content.pm.PackageManager
import android.media.Image
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.PublicCardVerification
import com.example.data.model.StudentIdCardConstants
import com.example.ui.viewmodel.PublicCardVerificationUiState
import com.example.util.ImageUtils
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private val VerifyNavy = Color(0xFF0A244D)
private val VerifyCyan = Color(0xFF0097B2)
private val VerifyCyanSoft = Color(0xFFE0F7FA)
private val VerifyGreen = Color(0xFF0E7A4B)
private val VerifyRed = Color(0xFFB3261E)
private val VerifyAmber = Color(0xFFB26A00)

/**
 * Public Student ID Card QR Verification Screen.
 * Requires NO login and exposes ONLY public non-sensitive student card verification fields
 * (logo, stamp, photo, name, roll number, student ID, class, academic session, card status).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicCardVerificationScreen(
    state: PublicCardVerificationUiState,
    initialToken: String?,
    onInputChanged: (String) -> Unit,
    onVerify: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showQrScanner by remember { mutableStateOf(false) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = null
            showQrScanner = true
        } else {
            permissionMessage = "Camera permission is required to scan a student QR code. You can also paste the token manually."
        }
    }

    LaunchedEffect(initialToken) {
        if (!initialToken.isNullOrBlank()) {
            onVerify(initialToken)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Student ID Verification",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("verify_screen_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val tok = state.tokenInput.trim()
                            if (tok.isNotBlank()) onVerify(tok)
                            else android.widget.Toast.makeText(context, "Verification portal refreshed.", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("verify_portal_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh verification portal",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = VerifyNavy),
            )
        },
        containerColor = Color(0xFFF3F8FB),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Official Jamiah branding banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, VerifyCyan.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    com.example.ui.components.OfficialInstituteLogo(
                        size = 52.dp,
                        cornerRadius = 12.dp,
                        showBorder = true,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "JAMIAH MUHAMMADIA BADARIA",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Serif,
                            color = VerifyNavy,
                        )
                        Text(
                            text = "Public Student ID Card Verification Portal",
                            style = MaterialTheme.typography.bodySmall,
                            color = VerifyCyan,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "No login required • Zero private data disclosed",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B),
                        )
                    }
                }
            }

            // Scan / Token Input Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.tokenInput,
                        onValueChange = onInputChanged,
                        label = { Text("Verification URL or QR Token") },
                        placeholder = { Text("Paste scanned link or token") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("verify_token_input"),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onVerify(state.tokenInput) },
                            enabled = !state.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = VerifyNavy),
                            modifier = Modifier.weight(1f).testTag("verify_submit_button"),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verify ID")
                        }
                        OutlinedButton(
                            onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    permissionMessage = null
                                    showQrScanner = true
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("verify_scan_qr_button"),
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan QR")
                        }
                    }
                    permissionMessage?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = VerifyAmber)
                    }
                }
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(color = VerifyCyan)
                        Text("Checking official Jamiah registry…", style = MaterialTheme.typography.bodySmall, color = VerifyNavy)
                    }
                }
            }

            AnimatedVisibility(
                visible = !state.isLoading && state.verification != null,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
            ) {
                state.verification?.let { record ->
                    VerifiedStudentCardPanel(record = record)
                }
            }

            if (!state.isLoading && state.hasSearched && state.verification == null && !state.errorMessage.isNullOrBlank()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F5)),
                    border = BorderStroke(1.dp, VerifyRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().testTag("verify_not_found_card"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = VerifyRed, modifier = Modifier.size(44.dp))
                        Text(
                            text = "NOT VERIFIED",
                            color = VerifyRed,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = state.errorMessage,
                            color = Color(0xFF475569),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Security footer notice
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = VerifyCyan, modifier = Modifier.size(16.dp))
                Text(
                    text = "Only public enrollment status is shown. Contact, fee & admin records remain protected.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    if (showQrScanner) {
        QrCameraScannerDialog(
            onDismiss = { showQrScanner = false },
            onQrDetected = { rawValue ->
                showQrScanner = false
                onVerify(rawValue)
            },
        )
    }
}

@Composable
private fun VerifiedStudentCardPanel(record: PublicCardVerification) {
    val statusUpper = record.status.uppercase()
    val isVerified = statusUpper == StudentIdCardConstants.STATUS_ACTIVE
    val isRevoked = statusUpper == StudentIdCardConstants.STATUS_REVOKED
    val stampColor = when {
        isVerified -> VerifyGreen
        isRevoked -> VerifyRed
        else -> VerifyAmber
    }
    val stampLabel = when {
        isVerified -> "VERIFIED"
        isRevoked -> "REVOKED"
        else -> "INACTIVE"
    }
    val stampIcon = when {
        isVerified -> Icons.Rounded.Verified
        isRevoked -> Icons.Rounded.Block
        else -> Icons.Rounded.PauseCircle
    }
    val photoBitmap = remember(record.photoBase64) {
        if (record.photoBase64.isNotBlank()) ImageUtils.decodeBase64Scaled(record.photoBase64, 420) else null
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp),
        border = BorderStroke(2.dp, stampColor.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth().testTag("verified_student_card_panel"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(VerifyNavy, stampColor)))
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(stampIcon, contentDescription = stampLabel, tint = stampColor, modifier = Modifier.size(26.dp))
                        Text(
                            text = stampLabel,
                            color = stampColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .clip(CircleShape)
                        .background(VerifyCyanSoft)
                        .border(3.dp, stampColor.copy(alpha = 0.85f), CircleShape)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .testTag("verified_student_photo"),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        photoBitmap != null -> Image(
                            bitmap = photoBitmap.asImageBitmap(),
                            contentDescription = "Photo of ${record.fullName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                        record.photoUrl.isNotBlank() -> AsyncImage(
                            model = record.photoUrl,
                            contentDescription = "Photo of ${record.fullName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                        else -> Box(
                            modifier = Modifier.fillMaxSize().clip(CircleShape).background(VerifyNavy.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = record.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                                style = MaterialTheme.typography.displaySmall,
                                color = VerifyNavy,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = stampColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, stampColor.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(stampIcon, contentDescription = null, tint = stampColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = stampLabel,
                            color = stampColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                        )
                    }
                }

                Text(
                    text = record.fullName.ifBlank { "Student" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = VerifyNavy,
                    textAlign = TextAlign.Center,
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VerifyDetailRow("Roll Number", record.rollNumber.ifBlank { "—" })
                        VerifyDetailRow("Student ID", record.studentId.take(20).ifBlank { "—" })
                        VerifyDetailRow("Class / Darajah", record.className.ifBlank { "—" })
                        VerifyDetailRow("Academic Session", record.academicSession.ifBlank { "—" })
                        VerifyDetailRow(
                            "Card Status",
                            when {
                                isVerified -> "Active & Valid"
                                isRevoked -> "Revoked by Administration"
                                else -> "Inactive"
                            },
                            valueColor = stampColor,
                        )
                    }
                }
            }
        }
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun extractScannerMediaImage(imageProxy: ImageProxy): Image? = imageProxy.image

@Composable
private fun VerifyDetailRow(label: String, value: String, valueColor: Color = VerifyNavy) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun QrCameraScannerDialog(
    onDismiss: () -> Unit,
    onQrDetected: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val handled = remember { AtomicBoolean(false) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { barcodeScanner.close() }
            cameraExecutor.shutdown()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val provider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                val mediaImage = extractScannerMediaImage(imageProxy)
                                if (mediaImage != null && !handled.get()) {
                                    val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                    barcodeScanner.process(input)
                                        .addOnSuccessListener { barcodes ->
                                            val hit = barcodes.firstOrNull {
                                                it.format == Barcode.FORMAT_QR_CODE && !it.rawValue.isNullOrBlank()
                                            }
                                            val raw = hit?.rawValue
                                            if (!raw.isNullOrBlank() && handled.compareAndSet(false, true)) {
                                                previewView.post { onQrDetected(raw) }
                                            }
                                        }
                                        .addOnCompleteListener { imageProxy.close() }
                                } else {
                                    imageProxy.close()
                                }
                            }
                            try {
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis,
                                )
                            } catch (e: Exception) {
                                Log.w("PublicQrScanner", "Failed to bind camera", e)
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                // Framing box
                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .align(Alignment.Center)
                        .border(3.dp, VerifyCyan, RoundedCornerShape(18.dp)),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Scan Student ID QR Code", color = Color.White, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = Color.White)
                    }
                }

                Text(
                    text = "Point camera at the QR code on the student's digital or printed ID card.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(18.dp),
                )
            }
        }
    }
}

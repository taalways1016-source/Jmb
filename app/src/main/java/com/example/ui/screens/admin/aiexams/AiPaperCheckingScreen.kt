package com.example.ui.screens.admin.aiexams

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiGradedQuestionResult
import com.example.data.model.AnswerVerdict
import com.example.data.model.ExamLanguage
import com.example.data.model.HandwritingRecognitionReport
import com.example.data.model.RecognitionConfidenceLevel
import com.example.data.model.RecognizedAnswerRegion
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.theme.urduAwareFontFamily
import com.example.ui.viewmodel.AiExamsViewModel
import com.example.ui.viewmodel.AiTaskState
import com.example.util.AiExamPdfGenerator
import java.util.Locale

private enum class CheckingInputMode {
    LIVE_SCANNER,
    UPLOAD_PAPER,
    ENTER_ANSWERS,
}

@Composable
fun AiPaperCheckingScreen(
    viewModel: AiExamsViewModel,
    focusResultsSignal: Int = 0,
    onOpenLiveScanner: (() -> Unit)? = null,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.checkingState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var showLocalScanner by remember { mutableStateOf(false) }
    var activeInputMode by remember { mutableStateOf(CheckingInputMode.LIVE_SCANNER) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            activeInputMode = CheckingInputMode.UPLOAD_PAPER
            viewModel.importAnswerSheetPdf(context, uri)
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            activeInputMode = CheckingInputMode.UPLOAD_PAPER
            viewModel.importAnswerSheetImage(context, uri)
        }
    }

    LaunchedEffect(focusResultsSignal) {
        if (focusResultsSignal > 0 && state.evaluationState is AiTaskState.Success) {
            val approxResultIdx = 5 + (state.recognitionReport?.regions?.size ?: 0)
            listState.animateScrollToItem(approxResultIdx.coerceAtLeast(1))
        }
    }

    if (showLocalScanner) {
        LiveDocumentScannerScreen(
            purposeTitle = "Scan Student Answer Sheets",
            maxPages = 8,
            onClose = { showLocalScanner = false },
            onConfirmScannedPages = { pages, qr ->
                showLocalScanner = false
                viewModel.importScannedAnswerSheets(pages, qr)
            }
        )
        return
    }

    val report = state.recognitionReport
    val regions = report?.regions.orEmpty()
    val evaluation = (state.evaluationState as? AiTaskState.Success)?.data

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamPortalColors.CanvasWhite)
            .testTag("ai_paper_checking_screen")
    ) {
        PortalInstitutionTopHeader(
            selectedLanguage = state.language,
            onSelectLanguage = { viewModel.setCheckingLanguage(it) },
            onBackClick = onBack,
            backTestTag = "paper_check_back_btn",
            title = "Paper Checking",
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("paper_check_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Banner matching reference Right Panel
            item {
                PortalCurvedHeroBanner(
                    title = "Computerized Paper Checking",
                    subtitle = "Scan, Recognize & Calculate Automatically",
                    leadingIcon = Icons.Default.VerifiedUser
                )
            }

            // 1. 3-Tab Input Selector + Upload Actions
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CheckingModeTabButton(
                            icon = Icons.Default.CameraAlt,
                            label = "Live Scanner",
                            selected = activeInputMode == CheckingInputMode.LIVE_SCANNER,
                            onClick = {
                                activeInputMode = CheckingInputMode.LIVE_SCANNER
                                if (onOpenLiveScanner != null) onOpenLiveScanner() else showLocalScanner = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("paper_check_scan_btn")
                        )
                        CheckingModeTabButton(
                            icon = Icons.Default.CloudUpload,
                            label = "Upload Paper",
                            selected = activeInputMode == CheckingInputMode.UPLOAD_PAPER,
                            onClick = { activeInputMode = CheckingInputMode.UPLOAD_PAPER },
                            modifier = Modifier.weight(1f)
                        )
                        CheckingModeTabButton(
                            icon = Icons.Default.Description,
                            label = "Enter Answers",
                            selected = activeInputMode == CheckingInputMode.ENTER_ANSWERS,
                            onClick = { activeInputMode = CheckingInputMode.ENTER_ANSWERS },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Always-accessible Upload Image & Multi-Page PDF controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("paper_check_upload_img_btn")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = ExamPortalColors.RoyalBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Upload Image", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = ExamPortalColors.DeepNavy)
                        }

                        OutlinedButton(
                            onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("paper_check_upload_pdf_btn")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = ExamPortalColors.RoyalBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Upload PDF", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = ExamPortalColors.DeepNavy)
                        }
                    }

                    if (state.ocrState is AiTaskState.Loading) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ExamPortalColors.PaleBlue,
                            border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = ExamPortalColors.RoyalBlue,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Deskewing page, removing shadows, segmenting handwriting & running HTR...",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ExamPortalColors.DeepNavy
                                )
                            }
                        }
                    }
                }
            }

            // 2. Scanned Paper Preview Frame matching reference screenshot
            if (state.sheetPages.isNotEmpty()) {
                item {
                    val activePageIdx = state.selectedPageIndex.coerceIn(0, state.sheetPages.lastIndex)
                    val activeBitmap = state.sheetPages[activePageIdx]
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                        border = BorderStroke(1.2.dp, ExamPortalColors.SoftBlueBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1F2937))
                            ) {
                                Image(
                                    bitmap = activeBitmap.asImageBitmap(),
                                    contentDescription = "Scanned Student Answer Sheet Page ${activePageIdx + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                )

                                // Blue scanner corner brackets
                                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val bLen = 22.dp.toPx()
                                    val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    val bracketColor = Color(0xFF38BDF8)

                                    fun corner(cx: Float, cy: Float, dx: Float, dy: Float) {
                                        val p = Path().apply {
                                            moveTo(cx + dx * bLen, cy)
                                            lineTo(cx, cy)
                                            lineTo(cx, cy + dy * bLen)
                                        }
                                        drawPath(p, color = bracketColor, style = stroke)
                                    }
                                    corner(0f, 0f, 1f, 1f)
                                    corner(w, 0f, -1f, 1f)
                                    corner(w, h, -1f, -1f)
                                    corner(0f, h, 1f, -1f)
                                }

                                // Circular floating Rotate 90° button
                                Surface(
                                    shape = CircleShape,
                                    color = ExamPortalColors.RoyalBlue,
                                    border = BorderStroke(1.5.dp, ExamPortalColors.PureWhite),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 8.dp)
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { viewModel.rotateSelectedScannedPage90() }
                                        .testTag("paper_check_rotate_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.RotateRight,
                                            contentDescription = "Rotate Page 90 Degrees",
                                            tint = ExamPortalColors.PureWhite,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            // Green scanned badge + Reprocess button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = ExamPortalColors.SuccessSoft
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = ExamPortalColors.SuccessGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Paper Scanned (${state.sheetPages.size} page${if (state.sheetPages.size > 1) "s" else ""})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = ExamPortalColors.SuccessGreen
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { viewModel.reprocessScannedSheets() },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reprocess HTR", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            if (state.sheetPages.size > 1) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    itemsIndexed(state.sheetPages) { idx, bmp ->
                                        val isSel = idx == activePageIdx
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                if (isSel) 2.dp else 1.dp,
                                                if (isSel) ExamPortalColors.RoyalBlue else ExamPortalColors.SoftBlueBorder
                                            ),
                                            modifier = Modifier
                                                .size(width = 64.dp, height = 84.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { viewModel.selectScannedPage(idx) }
                                        ) {
                                            Box {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "Page ${idx + 1}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    color = ExamPortalColors.DeepNavy.copy(alpha = 0.85f),
                                                    shape = RoundedCornerShape(bottomEnd = 8.dp)
                                                ) {
                                                    Text(
                                                        text = "P${idx + 1}",
                                                        color = ExamPortalColors.PureWhite,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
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
            }

            // 3. QR Verification Banner
            val qr = state.detectedQr
            if (qr != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (qr.isValid) ExamPortalColors.PaleBlue else ExamPortalColors.WarningSoft,
                        border = BorderStroke(1.dp, if (qr.isValid) ExamPortalColors.SoftBlueBorder else ExamPortalColors.WarningAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .testTag("paper_check_qr_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (qr.isValid) Icons.Default.QrCode2 else Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = if (qr.isValid) ExamPortalColors.RoyalBlue else ExamPortalColors.WarningAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (qr.isValid) "Student Paper QR Verified" else "QR Unreadable",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = ExamPortalColors.DeepNavy
                                )
                                val summary = if (qr.isValid) {
                                    listOfNotNull(
                                        qr.studentId?.let { "ID: $it" },
                                        qr.rollNumber?.let { "Roll: $it" },
                                        qr.examId?.let { "Exam: $it" },
                                        qr.paperInfo
                                    ).ifEmpty { listOf(qr.rawValue) }.joinToString(" • ")
                                } else {
                                    qr.errorNote ?: "Could not verify QR code."
                                }
                                Text(text = summary, fontSize = 11.sp, color = ExamPortalColors.TextMuted)
                            }
                        }
                    }
                }
            }

            // 4. HTR Engine Confidence Ring & Recognition Card (Zero AI branding)
            if (report != null) {
                item {
                    HtrRecognitionStatusCard(
                        report = report,
                        hasEvaluation = evaluation != null,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }

                // Side-by-side Teacher Verification Cards per recognized region
                itemsIndexed(regions, key = { _, r -> r.id }) { _, region ->
                    RecognizedRegionVerificationCard(
                        region = region,
                        onUpdateRegion = { qNum, text, approve ->
                            viewModel.updateRecognizedRegion(
                                regionId = region.id,
                                newQuestionNumber = qNum,
                                newEditedText = text,
                                approveRegion = approve
                            )
                        },
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }

            // 5. Full Recognized Transcript & Student Metadata
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Recognized / Student Answers & Metadata",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = ExamPortalColors.DeepNavy
                        )

                        OutlinedTextField(
                            value = state.reviewedOcrText,
                            onValueChange = { viewModel.updateCheckingMetadata(reviewedOcrText = it) },
                            placeholder = {
                                Text(
                                    "Recognized handwritten answers appear here.\nTeachers can review, confirm question numbers, or enter typed answers:\n\nQ1: A\nQ2: 4\nQ3: Prime number has exactly two factors",
                                    fontSize = 11.5.sp,
                                    color = ExamPortalColors.TextMuted.copy(alpha = 0.65f)
                                )
                            },
                            minLines = 4,
                            maxLines = 10,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paper_check_ocr_review_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.studentName,
                                onValueChange = { viewModel.updateCheckingMetadata(studentName = it) },
                                label = { Text("Student Name", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = state.rollNumber,
                                onValueChange = { viewModel.updateCheckingMetadata(rollNumber = it) },
                                label = { Text("Roll No", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.className,
                                onValueChange = { viewModel.updateCheckingMetadata(className = it) },
                                label = { Text("Class", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                            OutlinedTextField(
                                value = state.subjectName,
                                onValueChange = { viewModel.updateCheckingMetadata(subjectName = it) },
                                label = { Text("Subject", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = state.passingPercentageText,
                                onValueChange = { viewModel.updateCheckingMetadata(passingPercentageText = it.filter { c -> c.isDigit() }) },
                                label = { Text("Pass %", fontSize = 10.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.6f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.studentId,
                                onValueChange = { viewModel.updateCheckingMetadata(studentId = it) },
                                label = { Text("Student ID", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.examId,
                                onValueChange = { viewModel.updateCheckingMetadata(examId = it) },
                                label = { Text("Exam ID", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 6. Teacher Answer Key & Deterministic Checking Button
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Teacher Answer Key & Marking Rules",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = ExamPortalColors.DeepNavy
                            )
                            TextButton(
                                onClick = {
                                    val sampleKey = if (state.language == ExamLanguage.URDU) {
                                        "Q1 [1m]: الف | غزوہ احزاب\nQ2 [2m]: 114 | tol=0\nQ3 [5m]: حدیث میں علم کی فرضیت بیان ہوئی ہے; keywords: علم, فرض, مسلمان"
                                    } else {
                                        "Q1 [1m]: A | Option A\nQ2 [2m]: 4 | tol=0.01\nQ3 [5m]: A prime number has two factors; keywords: prime, two, factors, 1, itself"
                                    }
                                    viewModel.updateCheckingMetadata(teacherAnswerKey = sampleKey)
                                    Toast.makeText(context, "Loaded sample marking rules", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text("Sample Key", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = ExamPortalColors.RoyalBlue)
                            }
                        }

                        Text(
                            text = "Supports exact, normalized case/punctuation, alternatives (|), numeric tolerance (tol=0.5), and subjective keyword rules.",
                            fontSize = 10.5.sp,
                            color = ExamPortalColors.TextMuted
                        )

                        OutlinedTextField(
                            value = state.teacherAnswerKey,
                            onValueChange = { viewModel.updateCheckingMetadata(teacherAnswerKey = it) },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = urduAwareFontFamily(state.teacherAnswerKey)
                                    ?: if (state.language == ExamLanguage.URDU) UrduNastaliqFamily else null,
                                fontSize = 13.5.sp
                            ),
                            placeholder = {
                                Text(
                                    "Q1 [1m]: A\nQ2 [2m]: 180 | tol=0.1\nQ3 [5m]: keywords: triangle, parallel, 180, sum",
                                    fontSize = 11.5.sp,
                                    color = ExamPortalColors.TextMuted.copy(alpha = 0.65f)
                                )
                            },
                            minLines = 4,
                            maxLines = 9,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paper_check_answer_key_input")
                        )

                        val isChecking = state.evaluationState is AiTaskState.Loading
                        Button(
                            onClick = { viewModel.runComputerizedEvaluation() },
                            enabled = !isChecking,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExamPortalColors.RoyalBlue,
                                contentColor = ExamPortalColors.PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("paper_check_evaluate_btn")
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(color = ExamPortalColors.PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Applying Deterministic Rules...", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Start Computerized Checking", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                        }

                        if (state.evaluationState is AiTaskState.Error) {
                            val err = (state.evaluationState as AiTaskState.Error).message
                            Surface(color = ExamPortalColors.DangerSoft, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = err,
                                    color = ExamPortalColors.DangerRed,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 7. Score & Pass/Fail Result Card (matches Bottom Right Panel of Reference Design)
            if (evaluation != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                        border = BorderStroke(1.3.dp, ExamPortalColors.RoyalBlue),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .testTag("paper_check_result_summary")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ExamPortalColors.GoldSoft,
                                        border = BorderStroke(1.dp, ExamPortalColors.GoldAccent.copy(alpha = 0.5f)),
                                        modifier = Modifier.size(50.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.EmojiEvents,
                                                contentDescription = "Total Score",
                                                tint = ExamPortalColors.GoldAccent,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Total Marks",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = ExamPortalColors.TextMuted
                                        )
                                        Text(
                                            text = "${fmtScore(evaluation.totalApprovedMarks)} / ${fmtScore(evaluation.totalMaxMarks)}",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 24.sp,
                                            color = ExamPortalColors.DeepNavy
                                        )
                                        Text(
                                            text = "Obtained: ${fmtScore(evaluation.totalApprovedMarks)} / ${fmtScore(evaluation.totalMaxMarks)} (${String.format(Locale.US, "%.1f", evaluation.percentage)}%)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ExamPortalColors.RoyalBlue
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (evaluation.isPassed) ExamPortalColors.SuccessGreen else ExamPortalColors.DangerRed
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (evaluation.isPassed) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = ExamPortalColors.PureWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (evaluation.isPassed) "Pass" else "Fail",
                                            color = ExamPortalColors.PureWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }

                            // Check Again & View Result PDF pair matching reference screenshot
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.resetCheckingSession() },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("paper_check_reset_btn")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = ExamPortalColors.RoyalBlue, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Check Again", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ExamPortalColors.DeepNavy)
                                }

                                Button(
                                    onClick = {
                                        AiExamPdfGenerator.generateAndShareCheckedResultPdf(context, evaluation)
                                            .onSuccess {
                                                Toast.makeText(context, "Printable Result Sheet PDF exported!", Toast.LENGTH_SHORT).show()
                                            }
                                            .onFailure { err ->
                                                Toast.makeText(context, err.localizedMessage ?: "PDF failed", Toast.LENGTH_LONG).show()
                                            }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ExamPortalColors.RoyalBlue,
                                        contentColor = ExamPortalColors.PureWhite
                                    ),
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .height(44.dp)
                                        .testTag("paper_check_export_pdf_btn")
                                ) {
                                    Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("View Result PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Verdict & Teacher Approval Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ResultStatPill("Correct", evaluation.correctCount, ExamPortalColors.SuccessSoft, ExamPortalColors.SuccessGreen)
                                ResultStatPill("Partial", evaluation.partialCount, ExamPortalColors.WarningSoft, ExamPortalColors.WarningAmber)
                                ResultStatPill("Wrong", evaluation.incorrectCount, ExamPortalColors.DangerSoft, ExamPortalColors.DangerRed)
                                if (evaluation.uncertainCount > 0) {
                                    ResultStatPill("Review", evaluation.uncertainCount, Color(0xFFFEF3C7), Color(0xFFB45309))
                                }
                            }

                            Text(
                                text = evaluation.overallFeedback,
                                fontSize = 11.5.sp,
                                color = ExamPortalColors.TextMuted
                            )
                        }
                    }
                }

                // Per-Question Marks Breakdown + Live Override Inputs
                itemsIndexed(evaluation.questionResults, key = { _, item -> item.questionNumber }) { _, qRes ->
                    Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                        ComputerizedQuestionResultCard(
                            item = qRes,
                            onMarksChanged = { newMarks ->
                                viewModel.updateQuestionApprovedMarks(qRes.questionNumber, newMarks)
                            }
                        )
                    }
                }

                // Teacher Approve & Cloud Save
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.approveEvaluationResult()
                                Toast.makeText(context, "Result verified & approved by teacher", Toast.LENGTH_SHORT).show()
                            },
                            enabled = !evaluation.approvedByTeacher,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("paper_check_approve_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExamPortalColors.SuccessGreen,
                                contentColor = ExamPortalColors.PureWhite
                            )
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (evaluation.approvedByTeacher) "Marks Approved" else "Approve Marks",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.saveEvaluationResultToFirestore(context)
                                Toast.makeText(context, "Saving checked result to Firestore...", Toast.LENGTH_SHORT).show()
                            },
                            enabled = !state.isSavingResult,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExamPortalColors.DeepNavy,
                                contentColor = ExamPortalColors.PureWhite
                            )
                        ) {
                            if (state.isSavingResult) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), color = ExamPortalColors.PureWhite, strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (state.resultSavedSuccess) Icons.Default.CheckCircle else Icons.Default.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(if (state.resultSavedSuccess) "Saved to Cloud" else "Save Result", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckingModeTabButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ExamPortalColors.RoyalBlue else ExamPortalColors.PureWhite,
        border = BorderStroke(1.dp, if (selected) ExamPortalColors.RoyalBlue else ExamPortalColors.SoftBlueBorder),
        shadowElevation = if (selected) 3.dp else 1.dp,
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) ExamPortalColors.PureWhite else ExamPortalColors.RoyalBlue,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) ExamPortalColors.PureWhite else ExamPortalColors.DeepNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HtrRecognitionStatusCard(
    report: HandwritingRecognitionReport,
    hasEvaluation: Boolean,
    modifier: Modifier = Modifier,
) {
    val ringColor = when (report.overallConfidenceLevel) {
        RecognitionConfidenceLevel.HIGH -> ExamPortalColors.SuccessGreen
        RecognitionConfidenceLevel.MEDIUM -> ExamPortalColors.WarningAmber
        RecognitionConfidenceLevel.LOW -> ExamPortalColors.DangerRed
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
        border = BorderStroke(1.2.dp, ExamPortalColors.SoftBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("paper_check_htr_status_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ExamPortalColors.PaleBlue,
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Spellcheck,
                            contentDescription = "Handwriting Recognition Engine",
                            tint = ExamPortalColors.RoyalBlue,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    StatusCheckRow(
                        label = "${report.regions.size} Regions Segmented",
                        passed = report.regions.isNotEmpty()
                    )
                    StatusCheckRow(
                        label = "High: ${report.highConfidenceCount} • Med: ${report.mediumConfidenceCount} • Low: ${report.lowConfidenceCount}",
                        passed = report.highConfidenceCount > 0
                    )
                    StatusCheckRow(
                        label = if (hasEvaluation) "Result Ready" else "Rule Engine Ready",
                        passed = true
                    )
                }

                CircularConfidenceGauge(
                    percent = report.overallConfidencePercent,
                    label = "HTR Conf",
                    ringColor = ringColor
                )
            }

            if (report.engineCapabilityNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (report.language == ExamLanguage.URDU) ExamPortalColors.WarningSoft else ExamPortalColors.PaleBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = report.engineCapabilityNote,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        color = ExamPortalColors.DeepNavy,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (report.questionNumberWarnings.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ExamPortalColors.WarningSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        report.questionNumberWarnings.forEach { warn ->
                            Text("• $warn", fontSize = 10.5.sp, color = ExamPortalColors.TextDark)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCheckRow(label: String, passed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(if (passed) ExamPortalColors.SuccessGreen else ExamPortalColors.WarningAmber),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = ExamPortalColors.PureWhite,
                modifier = Modifier.size(10.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = ExamPortalColors.DeepNavy,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecognizedRegionVerificationCard(
    region: RecognizedAnswerRegion,
    onUpdateRegion: (newQNum: Int?, newText: String?, approve: Boolean?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var qNumInput by remember(region.id, region.detectedQuestionNumber) {
        mutableStateOf(region.detectedQuestionNumber?.toString().orEmpty())
    }
    var editedAnswer by remember(region.id, region.editedText) {
        mutableStateOf(region.editedText)
    }

    val (badgeBg, badgeFg, badgeLabel) = when {
        region.isBlankRegion -> Triple(Color(0xFFF1F5F9), ExamPortalColors.TextMuted, "Blank Region")
        region.isUrduUnsupportedFallback -> Triple(ExamPortalColors.WarningSoft, ExamPortalColors.WarningAmber, "Teacher Transcription Needed")
        region.isTeacherApproved -> Triple(ExamPortalColors.SuccessSoft, ExamPortalColors.SuccessGreen, "Teacher Verified")
        region.confidenceLevel == RecognitionConfidenceLevel.HIGH -> Triple(ExamPortalColors.SuccessSoft, ExamPortalColors.SuccessGreen, "High (${(region.confidenceScore * 100).toInt()}%)")
        region.confidenceLevel == RecognitionConfidenceLevel.MEDIUM -> Triple(ExamPortalColors.WarningSoft, ExamPortalColors.WarningAmber, "Medium (${(region.confidenceScore * 100).toInt()}%)")
        else -> Triple(ExamPortalColors.DangerSoft, ExamPortalColors.DangerRed, "Low (${(region.confidenceScore * 100).toInt()}%)")
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
        border = BorderStroke(
            1.dp,
            when {
                region.isTeacherApproved -> ExamPortalColors.SuccessGreen.copy(alpha = 0.5f)
                region.confidenceLevel == RecognitionConfidenceLevel.LOW -> ExamPortalColors.DangerRed.copy(alpha = 0.5f)
                region.confidenceLevel == RecognitionConfidenceLevel.MEDIUM -> ExamPortalColors.WarningAmber.copy(alpha = 0.6f)
                else -> ExamPortalColors.SoftBlueBorder
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Page ${region.pageIndex + 1} • Region #${region.regionIndex + 1}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = ExamPortalColors.DeepNavy
                )
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = badgeLabel,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Side-by-side cropped handwriting image + Q# & Recognized text correction
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                val crop = region.cropPreviewBitmap
                if (crop != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                        modifier = Modifier.size(width = 112.dp, height = 84.dp)
                    ) {
                        Image(
                            bitmap = crop.asImageBitmap(),
                            contentDescription = "Cropped handwriting region ${region.regionIndex + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().background(Color.White)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = qNumInput,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }
                                qNumInput = digits
                                digits.toIntOrNull()?.let { q -> onUpdateRegion(q, null, null) }
                            },
                            label = { Text("Q#", fontSize = 10.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(70.dp)
                        )

                        Button(
                            onClick = {
                                onUpdateRegion(qNumInput.toIntOrNull(), editedAnswer, true)
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (region.isTeacherApproved) ExamPortalColors.SuccessGreen else ExamPortalColors.RoyalBlue,
                                contentColor = ExamPortalColors.PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (region.isTeacherApproved) "Approved" else "Approve", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedTextField(
                        value = editedAnswer,
                        onValueChange = { txt ->
                            editedAnswer = txt
                            onUpdateRegion(null, txt, false)
                        },
                        label = { Text("Recognized / Corrected Answer", fontSize = 10.sp) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (region.uncertainWords.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Uncertain:", fontSize = 10.sp, color = ExamPortalColors.DangerRed, fontWeight = FontWeight.Bold)
                    region.uncertainWords.take(6).forEach { w ->
                        Surface(shape = RoundedCornerShape(6.dp), color = ExamPortalColors.DangerSoft) {
                            Text(
                                text = w,
                                fontSize = 10.sp,
                                color = ExamPortalColors.DangerRed,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatPill(label: String, count: Int, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = Modifier.height(26.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$label: $count", color = fg, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun ComputerizedQuestionResultCard(
    item: AiGradedQuestionResult,
    onMarksChanged: (Double) -> Unit,
) {
    var marksInput by remember(item.questionNumber, item.approvedMarks) {
        mutableStateOf(fmtScore(item.approvedMarks))
    }

    val (badgeBg, badgeFg) = when {
        item.isUncertain || item.verdict == AnswerVerdict.UNCERTAIN -> ExamPortalColors.WarningSoft to Color(0xFFB45309)
        item.verdict == AnswerVerdict.CORRECT -> ExamPortalColors.SuccessSoft to ExamPortalColors.SuccessGreen
        item.verdict == AnswerVerdict.INCOMPLETE -> ExamPortalColors.WarningSoft to ExamPortalColors.WarningAmber
        else -> ExamPortalColors.DangerSoft to ExamPortalColors.DangerRed
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
        border = BorderStroke(1.dp, if (item.isUncertain) ExamPortalColors.WarningAmber else ExamPortalColors.SoftBlueBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.questionTitle} [${item.questionType.label}] (Max: ${fmtScore(item.maxMarks)})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = ExamPortalColors.DeepNavy,
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = if (item.isUncertain) "Review Needed" else item.verdict.label,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            if (item.studentAnswerSummary.isNotBlank()) {
                Text(
                    text = "Student Answer: ${item.studentAnswerSummary}",
                    fontSize = 11.5.sp,
                    color = ExamPortalColors.TextDark
                )
            }
            Text(
                text = "HTR Confidence: ${item.recognitionConfidenceLevel.label} (${(item.recognitionConfidenceScore * 100).toInt()}%) • Rule Note: ${item.feedback}",
                fontSize = 10.5.sp,
                color = ExamPortalColors.TextMuted
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rule Suggested: ${fmtScore(item.suggestedMarks)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ExamPortalColors.RoyalBlue
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Final Marks: ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = marksInput,
                        onValueChange = { raw ->
                            marksInput = raw
                            raw.toDoubleOrNull()?.let { onMarksChanged(it) }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .width(78.dp)
                            .testTag("graded_q_${item.questionNumber}_marks_input")
                    )
                }
            }
        }
    }
}

private fun fmtScore(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

package com.example.ui.screens.admin.aiexams

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiGradedQuestionResult
import com.example.data.model.AnswerVerdict
import com.example.data.model.ExamLanguage
import com.example.data.model.ParsedQrInfo
import com.example.ui.components.SectionCard
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBgLight
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBgLight
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.WarningOrangeBgLight
import com.example.ui.viewmodel.AiExamsViewModel
import com.example.ui.viewmodel.AiTaskState
import com.example.util.AiExamPdfGenerator
import java.util.Locale

@Composable
fun AiPaperCheckingScreen(
    viewModel: AiExamsViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.checkingState.collectAsStateWithLifecycle()
    var showScanner by remember { mutableStateOf(false) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importAnswerSheetPdf(context, uri)
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importAnswerSheetImage(context, uri)
        }
    }

    if (showScanner) {
        LiveDocumentScannerScreen(
            purposeTitle = "Scan Student Answer Sheets",
            maxPages = 8,
            onClose = { showScanner = false },
            onConfirmScannedPages = { pages, qr ->
                showScanner = false
                viewModel.importScannedAnswerSheets(pages, qr)
            }
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .testTag("ai_paper_checking_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Compact Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp).testTag("paper_check_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepNavyBlue)
                }
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Computerized Paper Checking",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    Text(
                        text = "Rule-Based Marking • OCR Extraction • Teacher Verification",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ExamLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = state.language == lang,
                        onClick = { viewModel.setCheckingLanguage(lang) },
                        label = { Text(lang.displayLabel, fontSize = 11.sp) },
                        modifier = Modifier.height(32.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlue,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }
        }

        // 2. Scan & Upload Section
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSemantic.border)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1. Input Student Answer Sheet",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = DeepNavyBlue
                    )

                    Button(
                        onClick = { showScanner = true },
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("paper_check_scan_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Live Camera Document Scanner", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.weight(1f).height(40.dp).testTag("paper_check_upload_pdf_btn"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Upload PDF", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f).height(40.dp).testTag("paper_check_upload_img_btn"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Upload Image", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (state.sheetPages.isNotEmpty()) {
                        Text(
                            text = "Scanned Pages (${state.sheetPages.size}):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(state.sheetPages) { idx, bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Page ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 72.dp, height = 94.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. QR Code Identification Banner (if decoded)
        val qr = state.detectedQr
        if (qr != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (qr.isValid) PaleBlue else WarningOrangeBgLight,
                    border = BorderStroke(1.dp, if (qr.isValid) SkyBlue else WarningOrange),
                    modifier = Modifier.fillMaxWidth().testTag("paper_check_qr_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (qr.isValid) Icons.Default.QrCode2 else Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (qr.isValid) RoyalBlue else WarningOrange,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (qr.isValid) "QR Code Verified" else "QR Damaged / Unreadable",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = DeepNavyBlue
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
                            Text(text = summary, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 4. Extracted Answers (OCR Review) & Student Metadata
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSemantic.border)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "2. Extracted Answers (Review & Edit OCR Text)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = DeepNavyBlue
                    )

                    OutlinedTextField(
                        value = state.reviewedOcrText,
                        onValueChange = { viewModel.updateCheckingMetadata(reviewedOcrText = it) },
                        placeholder = {
                            Text(
                                "Student answers extracted from scan/image...\nTeachers can correct any OCR typos here before computerized checking.\n\nExample:\nQ1: A\nQ2: x = 4\nQ3: Prime number has two factors",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("paper_check_ocr_review_input")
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

        // 5. Teacher Answer Key / Marking Scheme
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSemantic.border)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "3. Teacher Marking Scheme / Answer Key",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = DeepNavyBlue
                    )

                    OutlinedTextField(
                        value = state.teacherAnswerKey,
                        onValueChange = { viewModel.updateCheckingMetadata(teacherAnswerKey = it) },
                        placeholder = {
                            Text(
                                "Enter marking rules for each question:\n\nQ1 [1m]: A\nQ2 [5m]: x = 4; keywords: 2x = 8, x = 4\nQ3 [10m]: Sum of angles 180; keywords: triangle, parallel, 180, sum",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("paper_check_answer_key_input")
                    )

                    val isChecking = state.evaluationState is AiTaskState.Loading
                    Button(
                        onClick = { viewModel.runComputerizedEvaluation() },
                        enabled = !isChecking,
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("paper_check_evaluate_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Calculating marks...", fontSize = 12.sp)
                        } else {
                            Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Computerized Checking", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    if (state.evaluationState is AiTaskState.Error) {
                        val err = (state.evaluationState as AiTaskState.Error).message
                        Surface(color = DangerRedBgLight, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = err,
                                color = DangerRed,
                                fontSize = 11.sp,
                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6. Detailed Results & Teacher Mark Finalization
        val evaluation = (state.evaluationState as? AiTaskState.Success)?.data
        if (evaluation != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("paper_check_result_summary"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, RoyalBlue)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Computerized Checking Summary",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = DeepNavyBlue
                                )
                                Text(
                                    text = "Obtained: ${fmtScore(evaluation.totalApprovedMarks)} / ${fmtScore(evaluation.totalMaxMarks)} (${String.format(Locale.US, "%.1f", evaluation.percentage)}%)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = RoyalBlue
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (evaluation.approvedByTeacher) SuccessGreenBgLight else PaleBlue
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = if (evaluation.approvedByTeacher) SuccessGreen else RoyalBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = if (evaluation.approvedByTeacher) "Approved" else "Pending Review",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (evaluation.approvedByTeacher) SuccessGreen else RoyalBlue
                                    )
                                }
                            }
                        }

                        // Statistics pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ResultStatPill("Correct", evaluation.correctCount, SuccessGreenBgLight, SuccessGreen)
                            ResultStatPill("Partial", evaluation.partialCount, WarningOrangeBgLight, WarningOrange)
                            ResultStatPill("Incorrect", evaluation.incorrectCount, DangerRedBgLight, DangerRed)
                            if (evaluation.uncertainCount > 0) {
                                ResultStatPill("Review", evaluation.uncertainCount, Color(0xFFFEF3C7), Color(0xFFB45309))
                            }
                        }

                        Text(
                            text = evaluation.overallFeedback,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Question-by-question breakdown with edit marks input
            itemsIndexed(evaluation.questionResults, key = { _, item -> item.questionNumber }) { _, qRes ->
                ComputerizedQuestionResultCard(
                    item = qRes,
                    onMarksChanged = { newMarks ->
                        viewModel.updateQuestionApprovedMarks(qRes.questionNumber, newMarks)
                    }
                )
            }

            // Final Action Buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.approveEvaluationResult()
                                Toast.makeText(context, "All marks approved by teacher", Toast.LENGTH_SHORT).show()
                            },
                            enabled = !evaluation.approvedByTeacher,
                            modifier = Modifier.weight(1f).height(42.dp).testTag("paper_check_approve_btn"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = PureWhite)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (evaluation.approvedByTeacher) "Marks Approved" else "Approve Marks", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                viewModel.saveEvaluationResultToFirestore(context)
                                Toast.makeText(context, "Saving results to Firestore...", Toast.LENGTH_SHORT).show()
                            },
                            enabled = !state.isSavingResult,
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                        ) {
                            if (state.isSavingResult) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = PureWhite, strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (state.resultSavedSuccess) Icons.Default.CheckCircle else Icons.Default.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.resultSavedSuccess) "Saved to Cloud" else "Save Result", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            AiExamPdfGenerator.generateAndShareCheckedResultPdf(context, evaluation)
                                .onSuccess {
                                    Toast.makeText(context, "Result PDF certificate generated & saved!", Toast.LENGTH_SHORT).show()
                                }
                                .onFailure { err ->
                                    Toast.makeText(context, err.localizedMessage ?: "Failed to generate PDF", Toast.LENGTH_LONG).show()
                                }
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("paper_check_export_pdf_btn"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavyBlue, contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Result PDF Certificate", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatPill(label: String, count: Int, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        modifier = Modifier.height(24.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$label: $count", color = fg, fontWeight = FontWeight.Bold, fontSize = 10.sp)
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
        item.isUncertain || item.verdict == AnswerVerdict.UNCERTAIN -> Color(0xFFFEF3C7) to Color(0xFFB45309)
        item.verdict == AnswerVerdict.CORRECT -> SuccessGreenBgLight to SuccessGreen
        item.verdict == AnswerVerdict.INCOMPLETE -> WarningOrangeBgLight to Color(0xFFB45309)
        else -> DangerRedBgLight to DangerRed
    }

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (item.isUncertain) Color(0xFFFBBF24) else BlueSemantic.border)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.questionTitle} (Max: ${fmtScore(item.maxMarks)})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = DeepNavyBlue,
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = if (item.isUncertain) "Review Needed" else item.verdict.label,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (item.studentAnswerSummary.isNotBlank()) {
                Text(
                    text = "Student: ${item.studentAnswerSummary}",
                    fontSize = 11.sp,
                    color = DeepNavyBlue
                )
            }
            if (item.feedback.isNotBlank()) {
                Text(
                    text = "Match Note: ${item.feedback}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Auto Awarded: ${fmtScore(item.suggestedMarks)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryBlue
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
                            .width(76.dp)
                            .testTag("graded_q_${item.questionNumber}_marks_input")
                    )
                }
            }
        }
    }
}

private fun fmtScore(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

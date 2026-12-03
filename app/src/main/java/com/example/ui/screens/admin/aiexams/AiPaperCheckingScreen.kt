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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("paper_check_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepNavyBlue)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Paper Checking",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    Text(
                        text = "Scan or Upload Answer Sheets • OCR Review • Teacher Mark Approval",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Step 1: Capture or Upload Answer Sheet
        item {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Student Answer Sheet Input",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExamLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.language == lang,
                                onClick = { viewModel.setCheckingLanguage(lang) },
                                label = {
                                    Text(
                                        text = if (lang == ExamLanguage.URDU) "${lang.displayLabel} (${lang.urduLabel})" else lang.displayLabel,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryBlue,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }

                    Button(
                        onClick = { showScanner = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("paper_check_scan_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Live Document & QR Scanner", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("paper_check_upload_pdf_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("paper_check_upload_img_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload Photo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (state.sheetPages.isNotEmpty()) {
                        Text(
                            text = "Loaded Pages: ${state.sheetPages.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(state.sheetPages) { idx, bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Answer Sheet Page ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 88.dp, height = 114.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // QR Verification Card (only appears if QR encountered)
        val qr = state.detectedQr
        if (qr != null) {
            item {
                QrVerificationBanner(qr = qr)
            }
        }

        // Step 2: Teacher OCR Review Before Evaluation
        item {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "2. Extracted Answer Sheet Text (Teacher Review)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    when (val ocr = state.ocrState) {
                        is AiTaskState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Running bilingual OCR on answer sheets...", fontSize = 12.sp)
                            }
                        }
                        is AiTaskState.Error -> {
                            Surface(color = DangerRedBgLight, shape = RoundedCornerShape(10.dp)) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(ocr.message, color = DangerRed, fontSize = 12.sp)
                                }
                            }
                        }
                        else -> Unit
                    }

                    OutlinedTextField(
                        value = state.reviewedOcrText,
                        onValueChange = { viewModel.updateCheckingMetadata(reviewedOcrText = it) },
                        label = { Text("Student Answers (Review / Correct OCR text before AI evaluation)") },
                        minLines = 4,
                        maxLines = 9,
                        modifier = Modifier.fillMaxWidth().testTag("paper_check_ocr_review_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.studentName,
                            onValueChange = { viewModel.updateCheckingMetadata(studentName = it) },
                            label = { Text("Student Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.rollNumber,
                            onValueChange = { viewModel.updateCheckingMetadata(rollNumber = it) },
                            label = { Text("Roll No") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.studentId,
                            onValueChange = { viewModel.updateCheckingMetadata(studentId = it) },
                            label = { Text("Student ID") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.examId,
                            onValueChange = { viewModel.updateCheckingMetadata(examId = it) },
                            label = { Text("Exam ID") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.className,
                            onValueChange = { viewModel.updateCheckingMetadata(className = it) },
                            label = { Text("Class") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.subjectName,
                            onValueChange = { viewModel.updateCheckingMetadata(subjectName = it) },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Step 3: Teacher Answer Key & Evaluate Button
        item {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "3. Teacher's Answer Key & AI Evaluation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    OutlinedTextField(
                        value = state.teacherAnswerKey,
                        onValueChange = { viewModel.updateCheckingMetadata(teacherAnswerKey = it) },
                        label = { Text("Enter Questions, Max Marks & Model Answers (e.g. Q1 [2m]: ...)") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("paper_check_answer_key_input")
                    )

                    val isEvaluating = state.evaluationState is AiTaskState.Loading
                    Button(
                        onClick = { viewModel.runAiEvaluation() },
                        enabled = !isEvaluating,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("paper_check_evaluate_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                    ) {
                        if (isEvaluating) {
                            CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Evaluating Answers & Suggesting Marks...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.FactCheck, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Evaluate with AI", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (state.evaluationState is AiTaskState.Error) {
                        val err = (state.evaluationState as AiTaskState.Error).message
                        Surface(color = DangerRedBgLight, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = err,
                                color = DangerRed,
                                fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Step 4: Per-Question Results, Editable Marks, Teacher Approval & Result PDF Export
        val evaluation = (state.evaluationState as? AiTaskState.Success)?.data
        if (evaluation != null) {
            item {
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("paper_check_result_summary")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "AI Evaluation Report",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepNavyBlue
                                )
                                Text(
                                    text = "Total Score: ${fmtScore(evaluation.totalApprovedMarks)} / ${fmtScore(evaluation.totalMaxMarks)} (${String.format(Locale.US, "%.1f", evaluation.percentage)}%)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RoyalBlue
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (evaluation.approvedByTeacher) SuccessGreenBgLight else PaleBlue
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = if (evaluation.approvedByTeacher) SuccessGreen else PrimaryBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (evaluation.approvedByTeacher) "Approved" else "Review Pending",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (evaluation.approvedByTeacher) SuccessGreen else RoyalBlue
                                    )
                                }
                            }
                        }

                        if (evaluation.overallFeedback.isNotBlank()) {
                            Text(
                                text = evaluation.overallFeedback,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            itemsIndexed(evaluation.questionResults, key = { _, item -> item.questionNumber }) { _, qRes ->
                GradedQuestionCard(
                    item = qRes,
                    onMarksChanged = { newMarks ->
                        viewModel.updateQuestionApprovedMarks(qRes.questionNumber, newMarks)
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.approveEvaluationResult() },
                        enabled = !evaluation.approvedByTeacher,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("paper_check_approve_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = PureWhite
                        )
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (evaluation.approvedByTeacher) "Marks Approved" else "Approve Marks",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Button(
                        onClick = {
                            AiExamPdfGenerator.generateAndShareCheckedResultPdf(context, evaluation)
                                .onSuccess {
                                    Toast.makeText(context, "Result PDF exported & ready to share!", Toast.LENGTH_SHORT).show()
                                }
                                .onFailure { err ->
                                    Toast.makeText(context, err.localizedMessage ?: "Failed to export Result PDF", Toast.LENGTH_LONG).show()
                                }
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("paper_check_export_pdf_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavyBlue, contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Result PDF", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun QrVerificationBanner(qr: ParsedQrInfo) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (qr.isValid) PaleBlue else WarningOrangeBgLight,
        border = BorderStroke(1.dp, if (qr.isValid) SkyBlue else WarningOrange),
        modifier = Modifier.fillMaxWidth().testTag("paper_check_qr_banner")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (qr.isValid) Icons.Default.QrCode2 else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (qr.isValid) RoyalBlue else WarningOrange
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (qr.isValid) "QR Verification Active" else "Damaged or Unreadable QR Code",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = DeepNavyBlue
                )
                val details = if (qr.isValid) {
                    listOfNotNull(
                        qr.studentId?.let { "Student ID: $it" },
                        qr.rollNumber?.let { "Roll No: $it" },
                        qr.examId?.let { "Exam ID: $it" },
                        qr.paperInfo
                    ).ifEmpty { listOf(qr.rawValue) }.joinToString(" • ")
                } else {
                    qr.errorNote ?: "QR could not be decoded cleanly."
                }
                Text(text = details, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GradedQuestionCard(
    item: AiGradedQuestionResult,
    onMarksChanged: (Double) -> Unit,
) {
    var marksInput by remember(item.questionNumber, item.approvedMarks) {
        mutableStateOf(fmtScore(item.approvedMarks))
    }

    val (badgeBg, badgeFg) = when (item.verdict) {
        AnswerVerdict.CORRECT -> SuccessGreenBgLight to SuccessGreen
        AnswerVerdict.INCOMPLETE -> WarningOrangeBgLight to Color(0xFFB45309)
        AnswerVerdict.INCORRECT -> DangerRedBgLight to DangerRed
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.border)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Q.${item.questionNumber}: ${item.questionTitle}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = DeepNavyBlue,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(12.dp), color = badgeBg) {
                    Text(
                        text = item.verdict.label,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (item.studentAnswerSummary.isNotBlank()) {
                Text(
                    text = "Student Answer: ${item.studentAnswerSummary}",
                    fontSize = 12.sp,
                    color = DeepNavyBlue
                )
            }
            if (item.feedback.isNotBlank()) {
                Text(
                    text = "AI Feedback: ${item.feedback}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = BlueSemantic.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "AI Suggested: ${fmtScore(item.suggestedMarks)} / ${fmtScore(item.maxMarks)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryBlue
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Teacher Marks: ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = marksInput,
                        onValueChange = { raw ->
                            marksInput = raw
                            raw.toDoubleOrNull()?.let { parsed ->
                                onMarksChanged(parsed)
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .width(86.dp)
                            .testTag("graded_q_${item.questionNumber}_marks_input")
                    )
                }
            }
        }
    }
}

private fun fmtScore(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

package com.example.ui.screens.admin.aiexams

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.ExamLanguage
import com.example.data.model.QuestionType
import com.example.ui.components.SectionCard
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.viewmodel.AiExamsViewModel
import com.example.ui.viewmodel.AiTaskState
import com.example.util.AiExamPdfGenerator

@Composable
fun AiPaperGeneratorScreen(
    viewModel: AiExamsViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.generatorState.collectAsStateWithLifecycle()

    var showScanner by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<AiExamQuestion?>(null) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }
    var newQuestionDefaultType by remember { mutableStateOf(QuestionType.MCQ) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayFileName(context, uri) ?: "Template.pdf"
            viewModel.importTemplatePdf(context, uri, fileName)
        }
    }

    if (showScanner) {
        LiveDocumentScannerScreen(
            purposeTitle = "Scan Template Paper",
            maxPages = 3,
            onClose = { showScanner = false },
            onConfirmScannedPages = { pages, qr ->
                showScanner = false
                viewModel.importTemplateScannedPages(pages, qr)
            }
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .testTag("ai_paper_generator_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("paper_gen_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepNavyBlue)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Paper Generator",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    Text(
                        text = "جامعہ محمدیہ بدریہ • Template & AI Marks Arrangement",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Step 1: Language & Template Upload/Scan
        item {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Language & Reference Formatting Template",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExamLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.language == lang,
                                onClick = { viewModel.setGeneratorLanguage(lang) },
                                label = {
                                    Text(
                                        text = if (lang == ExamLanguage.URDU) "${lang.displayLabel} (${lang.urduLabel})" else lang.displayLabel,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryBlue,
                                    selectedLabelColor = PureWhite
                                ),
                                modifier = Modifier.testTag("paper_gen_lang_${lang.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("paper_gen_upload_pdf_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { showScanner = true },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("paper_gen_scan_template_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                        ) {
                            Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan Template", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    when (val tmpl = state.templateAnalysisState) {
                        is AiTaskState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Analyzing uploaded paper template with AI...", fontSize = 12.sp)
                            }
                        }

                        is AiTaskState.Success -> {
                            Surface(
                                color = PaleBlue,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SkyBlue)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Template Loaded: ${tmpl.data.sourceFileName} (${tmpl.data.pageCount} pg)",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = DeepNavyBlue
                                        )
                                    }
                                    if (tmpl.data.sectionStyleSummary.isNotBlank()) {
                                        Text(
                                            text = tmpl.data.sectionStyleSummary,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        is AiTaskState.Error -> {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tmpl.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }

                        AiTaskState.Idle -> Unit
                    }
                }
            }
        }

        // Step 2: Paper Metadata
        item {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "2. Examination Header Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    OutlinedTextField(
                        value = state.examTitle,
                        onValueChange = { viewModel.updateGeneratorMetadata(examTitle = it) },
                        label = { Text("Exam Title (e.g. Annual Examination – 2026 / سالانہ امتحان)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("paper_gen_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.className,
                            onValueChange = { viewModel.updateGeneratorMetadata(className = it) },
                            label = { Text("Class / درجہ") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("paper_gen_class_input")
                        )
                        OutlinedTextField(
                            value = state.subjectName,
                            onValueChange = { viewModel.updateGeneratorMetadata(subjectName = it) },
                            label = { Text("Subject / مضمون") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("paper_gen_subject_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.timeAllowed,
                            onValueChange = { viewModel.updateGeneratorMetadata(timeAllowed = it) },
                            label = { Text("Time / وقت") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.totalMarksText,
                            onValueChange = { viewModel.updateGeneratorMetadata(totalMarksText = it) },
                            label = { Text("Total Marks / کل نمبر") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = state.instructionsText,
                        onValueChange = { viewModel.updateGeneratorMetadata(instructionsText = it) },
                        label = { Text("Instructions (one per line)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Embed Paper Verification QR Code in PDF", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = state.includeQrCode,
                            onCheckedChange = { viewModel.updateGeneratorMetadata(includeQrCode = it) }
                        )
                    }
                }
            }
        }

        // Step 3: Manual Question Entry
        item {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "3. Enter Questions (${state.questions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DeepNavyBlue
                            )
                            Text(
                                text = "Sum of question marks: ${state.questions.sumOf { it.marks }}",
                                fontSize = 12.sp,
                                color = PrimaryBlue
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuestionType.entries.forEach { qType ->
                            OutlinedButton(
                                onClick = {
                                    newQuestionDefaultType = qType
                                    editingQuestion = null
                                    showAddQuestionDialog = true
                                },
                                modifier = Modifier.weight(1f).testTag("paper_gen_add_${qType.name.lowercase()}_btn"),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = when (qType) {
                                        QuestionType.MCQ -> "MCQ"
                                        QuestionType.SHORT -> "Short"
                                        QuestionType.LONG -> "Long"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(state.questions, key = { _, q -> q.id }) { idx, q ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSemantic.border)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${idx + 1}. [${q.type.label}] • ${q.marks} Marks",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = q.prompt,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DeepNavyBlue
                        )
                        if (q.type == QuestionType.MCQ && q.options.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = q.options.mapIndexed { oIdx, opt -> "(${'A' + oIdx}) $opt" }.joinToString("   "),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = {
                        editingQuestion = q
                        newQuestionDefaultType = q.type
                        showAddQuestionDialog = true
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Question", tint = RoyalBlue, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { viewModel.removeQuestion(q.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove Question", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Step 4: Generate AI Paper Button
        item {
            val isGenerating = state.generatedPaperState is AiTaskState.Loading
            Button(
                onClick = { viewModel.generateAiPaper() },
                enabled = !isGenerating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("paper_gen_generate_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Arranging & Formatting Paper with AI...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Arrange & Generate AI Paper", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            if (state.generatedPaperState is AiTaskState.Error) {
                val err = (state.generatedPaperState as AiTaskState.Error).message
                Spacer(Modifier.height(8.dp))
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                }
            }
        }

        // Step 5: Formatted Paper Preview & Single-Click PDF Export
        val generatedPaper = (state.generatedPaperState as? AiTaskState.Success)?.data
        if (generatedPaper != null) {
            item {
                JamiahFormattedPaperPreviewCard(
                    paper = generatedPaper,
                    onUpdatePaper = { viewModel.updateGeneratedPaperDirect(it) },
                    onExportPdf = {
                        AiExamPdfGenerator.generateAndShareExamPaperPdf(context, generatedPaper)
                            .onSuccess {
                                Toast.makeText(context, "Exam Paper PDF exported successfully!", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { e ->
                                Toast.makeText(context, e.localizedMessage ?: "PDF export failed", Toast.LENGTH_LONG).show()
                            }
                    }
                )
            }
        }
    }

    if (showAddQuestionDialog) {
        QuestionEditorDialog(
            initialQuestion = editingQuestion,
            defaultType = newQuestionDefaultType,
            onDismiss = {
                showAddQuestionDialog = false
                editingQuestion = null
            },
            onSave = { saved ->
                viewModel.addOrUpdateQuestion(saved)
                showAddQuestionDialog = false
                editingQuestion = null
            }
        )
    }
}

@Composable
private fun JamiahFormattedPaperPreviewCard(
    paper: AiGeneratedPaper,
    onUpdatePaper: (AiGeneratedPaper) -> Unit,
    onExportPdf: () -> Unit,
) {
    val isUrdu = paper.language == ExamLanguage.URDU
    var editQuestion by remember { mutableStateOf<AiExamQuestion?>(null) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(2.dp, PrimaryBlue),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth().testTag("paper_gen_preview_card")
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .border(1.5.dp, RoyalBlue, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                // Header matching User Paper Reference
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_jamiah_official),
                        contentDescription = "Jamiah Official Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isUrdu) paper.urduInstituteName else paper.instituteName,
                            fontFamily = if (isUrdu) UrduNastaliqFamily else MaterialTheme.typography.titleLarge.fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isUrdu) 21.sp else 17.sp,
                            color = DeepNavyBlue,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isUrdu) paper.motto else paper.englishSubtitle,
                            fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                            fontSize = if (isUrdu) 14.sp else 12.sp,
                            color = RoyalBlue,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = DeepNavyBlue
                        ) {
                            Text(
                                text = paper.examTitle,
                                fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Pale Blue 3-column Metadata Strip
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PaleBlue,
                    border = BorderStroke(1.dp, SkyBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isUrdu) "کلاس: ${paper.className}" else "Class: ${paper.className}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepNavyBlue
                            )
                            Text(
                                text = if (isUrdu) "مضمون: ${paper.subjectName}" else "Subject: ${paper.subjectName}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepNavyBlue
                            )
                        }
                        Text(
                            text = if (isUrdu) "وقت: ${paper.timeAllowed}" else "Time: ${paper.timeAllowed}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavyBlue,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (isUrdu) "کل نمبر: ${paper.totalMarks}" else "Total Marks: ${paper.totalMarks}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavyBlue,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = RoyalBlue, thickness = 1.dp)
                Spacer(Modifier.height(8.dp))

                // Instructions Pill
                if (paper.instructions.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = DeepNavyBlue) {
                        Text(
                            text = if (isUrdu) "ہدایات:" else "Instructions:",
                            fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                            color = PureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    paper.instructions.forEachIndexed { i, line ->
                        Text(
                            text = "${i + 1}. $line",
                            fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                            fontSize = 12.sp,
                            color = DeepNavyBlue
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Render Sections A (MCQs), B (Short), C (Long) with inline edit icon
                val mcqs = paper.questions.filter { it.type == QuestionType.MCQ }
                val shorts = paper.questions.filter { it.type == QuestionType.SHORT }
                val longs = paper.questions.filter { it.type == QuestionType.LONG }
                var runningQNum = 1

                if (mcqs.isNotEmpty()) {
                    PreviewSectionBanner(
                        title = if (isUrdu) {
                            "${QuestionType.MCQ.urduSectionTitle} (${mcqs.sumOf { it.marks }} نمبر)"
                        } else {
                            "${QuestionType.MCQ.englishSectionTitle} (${mcqs.sumOf { it.marks }} Marks)"
                        },
                        isUrdu = isUrdu
                    )
                    mcqs.forEachIndexed { idx, q ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${q.prompt}  (${q.marks})",
                                    fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                                    fontSize = 13.sp,
                                    color = DeepNavyBlue,
                                    fontWeight = FontWeight.Medium
                                )
                                if (q.options.isNotEmpty()) {
                                    Text(
                                        text = q.options.mapIndexed { oIdx, o ->
                                            val lbl = if (isUrdu) listOf("الف", "ب", "ج", "د").getOrElse(oIdx) { "${oIdx + 1}" } else "${'A' + oIdx}"
                                            "($lbl) $o"
                                        }.joinToString("   "),
                                        fontSize = 12.sp,
                                        color = RoyalBlue
                                    )
                                }
                            }
                            IconButton(onClick = { editQuestion = q }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Generated Question", tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    runningQNum += 1
                }

                if (shorts.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    PreviewSectionBanner(
                        title = if (isUrdu) {
                            "${QuestionType.SHORT.urduSectionTitle} (${shorts.sumOf { it.marks }} نمبر)"
                        } else {
                            "${QuestionType.SHORT.englishSectionTitle} (${shorts.sumOf { it.marks }} Marks)"
                        },
                        isUrdu = isUrdu
                    )
                    shorts.forEach { q ->
                        val qNum = runningQNum++
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = if (isUrdu) "سوال $qNum: ${q.prompt}" else "Q.$qNum. ${q.prompt}",
                                fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                                fontSize = 13.sp,
                                color = DeepNavyBlue,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "(${q.marks})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepNavyBlue,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(onClick = { editQuestion = q }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Generated Question", tint = PrimaryBlue, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                if (longs.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    PreviewSectionBanner(
                        title = if (isUrdu) {
                            "${QuestionType.LONG.urduSectionTitle} (${longs.sumOf { it.marks }} نمبر)"
                        } else {
                            "${QuestionType.LONG.englishSectionTitle} (${longs.sumOf { it.marks }} Marks)"
                        },
                        isUrdu = isUrdu
                    )
                    longs.forEach { q ->
                        val qNum = runningQNum++
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = if (isUrdu) "سوال $qNum: ${q.prompt}" else "Q.$qNum. ${q.prompt}",
                                fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                                fontSize = 13.sp,
                                color = DeepNavyBlue,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "(${q.marks})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepNavyBlue,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(onClick = { editQuestion = q }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Generated Question", tint = PrimaryBlue, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isUrdu) "اللہ آپ کا حامی و ناصر ہو" else "Best of Luck",
                    fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = DeepNavyBlue,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Button(
            onClick = onExportPdf,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .height(48.dp)
                .testTag("paper_gen_export_pdf_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DeepNavyBlue, contentColor = PureWhite)
        ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Export / Share Official Paper PDF", fontWeight = FontWeight.Bold)
        }
    }

    if (editQuestion != null) {
        QuestionEditorDialog(
            initialQuestion = editQuestion,
            defaultType = editQuestion!!.type,
            onDismiss = { editQuestion = null },
            onSave = { updated ->
                val nextQuestions = paper.questions.map { if (it.id == updated.id) updated else it }
                onUpdatePaper(
                    paper.copy(
                        questions = nextQuestions,
                        totalMarks = nextQuestions.sumOf { it.marks }
                    )
                )
                editQuestion = null
            }
        )
    }
}

@Composable
private fun PreviewSectionBanner(title: String, isUrdu: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.horizontalGradient(listOf(PaleBlue, SoftBlue, PaleBlue)))
            .border(0.75.dp, SkyBlue, RoundedCornerShape(8.dp))
            .padding(vertical = 5.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontFamily = if (isUrdu) UrduNastaliqFamily else null,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = DeepNavyBlue,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QuestionEditorDialog(
    initialQuestion: AiExamQuestion?,
    defaultType: QuestionType,
    onDismiss: () -> Unit,
    onSave: (AiExamQuestion) -> Unit,
) {
    var selectedType by remember { mutableStateOf(initialQuestion?.type ?: defaultType) }
    var prompt by remember { mutableStateOf(initialQuestion?.prompt.orEmpty()) }
    var optA by remember { mutableStateOf(initialQuestion?.options?.getOrNull(0).orEmpty()) }
    var optB by remember { mutableStateOf(initialQuestion?.options?.getOrNull(1).orEmpty()) }
    var optC by remember { mutableStateOf(initialQuestion?.options?.getOrNull(2).orEmpty()) }
    var optD by remember { mutableStateOf(initialQuestion?.options?.getOrNull(3).orEmpty()) }
    var marksText by remember {
        mutableStateOf(
            (initialQuestion?.marks ?: when (defaultType) {
                QuestionType.MCQ -> 1
                QuestionType.SHORT -> 5
                QuestionType.LONG -> 10
            }).toString()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialQuestion == null) "Add Question" else "Edit Question",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuestionType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = {
                                selectedType = t
                                if (initialQuestion == null) {
                                    marksText = when (t) {
                                        QuestionType.MCQ -> "1"
                                        QuestionType.SHORT -> "5"
                                        QuestionType.LONG -> "10"
                                    }
                                }
                            },
                            label = {
                                Text(
                                    when (t) {
                                        QuestionType.MCQ -> "MCQ"
                                        QuestionType.SHORT -> "Short"
                                        QuestionType.LONG -> "Long"
                                    },
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Question Statement (English or Urdu)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("q_editor_prompt")
                )
                if (selectedType == QuestionType.MCQ) {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A / الف") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_a"))
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B / ب") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_b"))
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C / ج") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_c"))
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D / د") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_d"))
                }
                OutlinedTextField(
                    value = marksText,
                    onValueChange = { marksText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Marks") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("q_editor_marks")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (prompt.isBlank()) return@Button
                    val marks = marksText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val opts = if (selectedType == QuestionType.MCQ) {
                        listOf(optA, optB, optC, optD).map { it.trim() }.filter { it.isNotEmpty() }
                    } else emptyList()
                    onSave(
                        (initialQuestion ?: AiExamQuestion(type = selectedType, prompt = prompt)).copy(
                            type = selectedType,
                            prompt = prompt.trim(),
                            options = opts,
                            marks = marks
                        )
                    )
                },
                enabled = prompt.isNotBlank(),
                modifier = Modifier.testTag("q_editor_save_btn")
            ) {
                Text("Save Question")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

internal fun resolveDisplayFileName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}

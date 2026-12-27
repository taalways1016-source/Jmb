package com.example.ui.screens.admin.aiexams

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.ExamLanguage
import com.example.data.model.PaperMarksValidation
import com.example.data.model.QuestionBankItem
import com.example.data.model.QuestionType
import com.example.ui.components.UniversalDeleteIconButton
import com.example.ui.components.UniversalEditIconButton
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.viewmodel.AiExamsViewModel
import com.example.ui.viewmodel.AiTaskState
import com.example.util.AiExamPdfGenerator
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiPaperGeneratorScreen(
    viewModel: AiExamsViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.generatorState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var showQuestionBankDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<AiExamQuestion?>(null) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }
    var newQuestionDefaultType by remember { mutableStateOf(QuestionType.MCQ) }
    var pendingPdfExportValidationPaper by remember { mutableStateOf<AiGeneratedPaper?>(null) }

    val bulkFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importBulkQuestionsFromFile(context, uri)
        }
    }

    val previewPaper = (state.generatedPaperState as? AiTaskState.Success)?.data
    val questionsStartIndex = 5 // header, hero, paste card, marks validation, meta card
    val previewItemIndex = questionsStartIndex + state.questions.size + 1

    fun triggerPdfExport(paper: AiGeneratedPaper) {
        if (!paper.marksValidation.isClean) {
            pendingPdfExportValidationPaper = paper
            return
        }
        AiExamPdfGenerator.generateAndShareExamPaperPdf(context, paper)
            .onSuccess {
                Toast.makeText(context, "Official A4 Examination PDF exported!", Toast.LENGTH_SHORT).show()
            }
            .onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: "Failed to generate PDF", Toast.LENGTH_LONG).show()
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamPortalColors.CanvasWhite)
            .testTag("ai_paper_generator_screen")
    ) {
        PortalInstitutionTopHeader(
            selectedLanguage = state.language,
            onSelectLanguage = { viewModel.setGeneratorLanguage(it) },
            onBackClick = onBack,
            backTestTag = "paper_gen_back_btn",
            title = "Paper Generator",
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("paper_gen_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Banner
            item {
                PortalCurvedHeroBanner(
                    title = "Examination Portal",
                    subtitle = "Manual Question Paper Generator • Zero AI",
                    leadingIcon = Icons.Default.Description
                )
            }

            // 1. Primary Card matching Reference Design Left Panel
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                    border = BorderStroke(1.2.dp, ExamPortalColors.SoftBlueBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(ExamPortalColors.BrightSky, ExamPortalColors.RoyalBlue, ExamPortalColors.DeepNavy)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = "Manual Paper Generator",
                                    tint = ExamPortalColors.PureWhite,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Manual Question Paper Generator",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = ExamPortalColors.DeepNavy
                                )
                                Text(
                                    text = "Generate professional question papers with multiple formats",
                                    fontSize = 11.5.sp,
                                    color = ExamPortalColors.TextMuted
                                )
                            }
                        }

                        // Soft blue instructional pill bar
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ExamPortalColors.PaleBlue,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Just Paste Your Question Paper Content",
                                color = ExamPortalColors.DeepNavy,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                            )
                        }

                        // Large Paste Text Editor + Clipboard Paste button
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = state.rawPastedText,
                                onValueChange = { viewModel.updateRawPastedText(it) },
                                placeholder = {
                                    Text(
                                        text = "Paste your complete question paper material\n(MCQs, Fill-in-the-blanks, True/False, Short, Long or Mixed)...",
                                        fontSize = 12.sp,
                                        color = ExamPortalColors.TextMuted.copy(alpha = 0.7f)
                                    )
                                },
                                minLines = 5,
                                maxLines = 15,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("paper_gen_raw_editor")
                            )

                            Surface(
                                shape = CircleShape,
                                color = ExamPortalColors.PaleBlue,
                                border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                        if (!clipText.isNullOrBlank()) {
                                            viewModel.updateRawPastedText(clipText)
                                            Toast.makeText(context, "Pasted from clipboard", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("paper_gen_clipboard_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Paste from Clipboard",
                                        tint = ExamPortalColors.RoyalBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Bulk File Import row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    bulkFileLauncher.launch(arrayOf("text/plain", "text/csv", "text/*", "*/*"))
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("paper_gen_import_file_btn")
                            ) {
                                Icon(Icons.Default.FileOpen, contentDescription = null, tint = ExamPortalColors.RoyalBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = state.importedFileName?.let { "Imported: ${it.take(18)}" } ?: "Import File (.txt / .csv)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ExamPortalColors.DeepNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Outlined Action Pair: Sample Format + Preview Paper
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.loadSampleFormatIntoEditor()
                                    Toast.makeText(context, "Sample examination format loaded", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("paper_gen_sample_btn")
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null, tint = ExamPortalColors.RoyalBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sample Format", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ExamPortalColors.DeepNavy)
                            }

                            OutlinedButton(
                                onClick = {
                                    if (state.rawPastedText.isNotBlank() && previewPaper == null) {
                                        viewModel.parseRawMaterialAndAssemblePaper()
                                    } else if (previewPaper == null) {
                                        viewModel.assemblePaperFromQuestions()
                                    }
                                    scope.launch {
                                        val targetIdx = (questionsStartIndex + state.questions.size + 1).coerceAtLeast(0)
                                        listState.animateScrollToItem(targetIdx)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("paper_gen_preview_jump_btn")
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, tint = ExamPortalColors.RoyalBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Preview Paper", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ExamPortalColors.DeepNavy)
                            }
                        }

                        // Full-Width Primary CTA: Generate Question Paper
                        Button(
                            onClick = {
                                if (state.rawPastedText.isNotBlank()) {
                                    viewModel.parseRawMaterialAndAssemblePaper()
                                } else {
                                    viewModel.assemblePaperFromQuestions()
                                }
                                if (state.questions.isNotEmpty() || state.rawPastedText.isNotBlank()) {
                                    Toast.makeText(context, "Question paper generated & structured", Toast.LENGTH_SHORT).show()
                                    scope.launch {
                                        val targetIdx = (questionsStartIndex + state.questions.size + 1).coerceAtLeast(0)
                                        listState.animateScrollToItem(targetIdx)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExamPortalColors.RoyalBlue,
                                contentColor = ExamPortalColors.PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("paper_gen_format_btn")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Question Paper", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }

                        if (state.generatedPaperState is AiTaskState.Error) {
                            val err = (state.generatedPaperState as AiTaskState.Error).message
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

                        // Bottom Feature Strip
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ExamPortalColors.PaleBlue.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FeatureTickItem("Auto Detection")
                                FeatureTickItem("Marks Validation")
                                FeatureTickItem("PDF Export")
                            }
                        }
                    }
                }
            }

            // 2. Marks Validation & Section Totals Card
            item {
                MarksValidationCard(
                    validation = state.marksValidation,
                    questionCount = state.questions.size,
                    onSyncTotal = {
                        viewModel.syncDeclaredMarksToCalculatedTotal()
                        Toast.makeText(context, "Declared Total synced to calculated sum", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }

            // 3. Examination Metadata & Bank / Pattern Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Examination Header & Settings",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = ExamPortalColors.DeepNavy
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.examTitle,
                                onValueChange = { viewModel.updateGeneratorMetadata(examTitle = it) },
                                label = { Text("Exam Title", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("paper_gen_title_input")
                            )
                            OutlinedTextField(
                                value = state.className,
                                onValueChange = { viewModel.updateGeneratorMetadata(className = it) },
                                label = { Text("Class", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(0.7f)
                                    .testTag("paper_gen_class_input")
                            )
                            OutlinedTextField(
                                value = state.subjectName,
                                onValueChange = { viewModel.updateGeneratorMetadata(subjectName = it) },
                                label = { Text("Subject", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("paper_gen_subject_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.examDate,
                                onValueChange = { viewModel.updateGeneratorMetadata(examDate = it) },
                                label = { Text("Exam Date", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.timeAllowed,
                                onValueChange = { viewModel.updateGeneratorMetadata(timeAllowed = it) },
                                label = { Text("Duration", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(0.9f)
                            )
                            OutlinedTextField(
                                value = state.totalMarksText,
                                onValueChange = { viewModel.updateGeneratorMetadata(totalMarksText = it.filter { ch -> ch.isDigit() }) },
                                label = { Text("Total Marks", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showQuestionBankDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.LibraryBooks, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Question Bank", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.autoAssembleFromPattern(state.className, state.subjectName)
                                    Toast.makeText(context, "Assembled questions according to pattern", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Assemble Pattern", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = state.includeAnswerSpaces,
                                    onCheckedChange = { viewModel.updateGeneratorMetadata(includeAnswerSpaces = it) }
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Answer Spaces", fontSize = 11.5.sp, color = ExamPortalColors.TextDark)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = state.includeQrCode,
                                    onCheckedChange = { viewModel.updateGeneratorMetadata(includeQrCode = it) }
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Paper QR Tag", fontSize = 11.5.sp, color = ExamPortalColors.TextDark)
                            }
                        }
                    }
                }
            }

            // 4. Add Question Toolbar (Supports all 5 formats)
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Questions (${state.questions.size}) • Sum: ${state.questions.sumOf { it.marks }} Marks",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = ExamPortalColors.DeepNavy
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuestionType.entries.forEach { qType ->
                                OutlinedButton(
                                    onClick = {
                                        newQuestionDefaultType = qType
                                        editingQuestion = null
                                        showAddQuestionDialog = true
                                    },
                                    modifier = Modifier.height(34.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = when (qType) {
                                            QuestionType.MCQ -> "MCQ"
                                            QuestionType.FILL_BLANK -> "Fill Blank"
                                            QuestionType.TRUE_FALSE -> "True/False"
                                            QuestionType.SHORT -> "Short"
                                            QuestionType.LONG -> "Long"
                                        },
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Editable Questions List
            itemsIndexed(state.questions, key = { _, q -> q.id }) { idx, q ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                    border = BorderStroke(
                        1.dp,
                        if (!q.marksSpecifiedExplicitly) ExamPortalColors.WarningAmber else ExamPortalColors.SoftBlueBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(6.dp), color = ExamPortalColors.PaleBlue) {
                                    Text(
                                        text = "Q${idx + 1} • ${q.type.label}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ExamPortalColors.RoyalBlue,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${q.marks} Marks",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ExamPortalColors.DeepNavy
                                )
                                if (!q.marksSpecifiedExplicitly) {
                                    Text(
                                        text = "Default marks",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ExamPortalColors.WarningAmber
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = q.prompt,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = ExamPortalColors.TextDark,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (q.type == QuestionType.MCQ && q.options.isNotEmpty()) {
                                Text(
                                    text = q.options.joinToString(" | "),
                                    fontSize = 11.sp,
                                    color = ExamPortalColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { viewModel.moveQuestionUp(idx) },
                                enabled = idx > 0,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { viewModel.moveQuestionDown(idx) },
                                enabled = idx < state.questions.lastIndex,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(20.dp))
                            }
                            UniversalEditIconButton(
                                onClick = {
                                    editingQuestion = q
                                    newQuestionDefaultType = q.type
                                    showAddQuestionDialog = true
                                },
                                testTag = "edit_question_btn_${q.id}"
                            )
                            UniversalDeleteIconButton(
                                onClick = { viewModel.removeQuestion(q.id) },
                                testTag = "delete_question_btn_${q.id}"
                            )
                        }
                    }
                }
            }

            // 6. Paper Preview & Actions
            if (previewPaper != null) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                        ManualPaperPreviewSection(
                            paper = previewPaper,
                            onExportPdf = { triggerPdfExport(previewPaper) },
                            onSaveToFirestore = {
                                viewModel.savePaperToFirestore(context)
                                Toast.makeText(context, "Saving examination paper to Firestore...", Toast.LENGTH_SHORT).show()
                            },
                            isSaving = state.isSavingPaper,
                            isSaved = state.paperSavedSuccess
                        )
                    }
                }
            } else {
                item {
                    Button(
                        onClick = { viewModel.assemblePaperFromQuestions() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .height(46.dp)
                            .testTag("paper_gen_assemble_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExamPortalColors.RoyalBlue,
                            contentColor = ExamPortalColors.PureWhite
                        )
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Assemble & Preview Paper", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // Marks Mismatch Confirmation before PDF Export
    val warnPaper = pendingPdfExportValidationPaper
    if (warnPaper != null) {
        AlertDialog(
            onDismissRequest = { pendingPdfExportValidationPaper = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = ExamPortalColors.WarningAmber)
                    Spacer(Modifier.width(8.dp))
                    Text("Marks Validation Warning", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Please verify marks before generating the official PDF:",
                        fontSize = 13.sp
                    )
                    warnPaper.marksValidation.warnings.forEach { warning ->
                        Text("• $warning", fontSize = 12.sp, color = ExamPortalColors.DangerRed)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.syncDeclaredMarksToCalculatedTotal()
                        pendingPdfExportValidationPaper = null
                        val updated = (viewModel.generatorState.value.generatedPaperState as? AiTaskState.Success)?.data
                        if (updated != null) {
                            AiExamPdfGenerator.generateAndShareExamPaperPdf(context, updated)
                                .onSuccess { Toast.makeText(context, "Synced & Exported Official A4 PDF!", Toast.LENGTH_SHORT).show() }
                                .onFailure { err -> Toast.makeText(context, err.localizedMessage ?: "PDF failed", Toast.LENGTH_LONG).show() }
                        }
                    }
                ) {
                    Text("Sync Total (${warnPaper.marksValidation.calculatedTotalMarks}) & Export")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val p = warnPaper
                        pendingPdfExportValidationPaper = null
                        AiExamPdfGenerator.generateAndShareExamPaperPdf(context, p)
                            .onSuccess { Toast.makeText(context, "Exported PDF", Toast.LENGTH_SHORT).show() }
                            .onFailure { err -> Toast.makeText(context, err.localizedMessage ?: "PDF failed", Toast.LENGTH_LONG).show() }
                    }
                ) {
                    Text("Export As-Is")
                }
            }
        )
    }

    if (showQuestionBankDialog) {
        QuestionBankPickerDialog(
            items = state.questionBank,
            onDismiss = { showQuestionBankDialog = false },
            onSelect = { item ->
                viewModel.addQuestionFromBank(item)
                Toast.makeText(context, "Added '${item.prompt.take(24)}...' to paper", Toast.LENGTH_SHORT).show()
            }
        )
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
private fun FeatureTickItem(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = ExamPortalColors.SuccessGreen,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = ExamPortalColors.DeepNavy
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarksValidationCard(
    validation: PaperMarksValidation,
    questionCount: Int,
    onSyncTotal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clean = validation.isClean
    val bgColor = if (clean) ExamPortalColors.SuccessSoft.copy(alpha = 0.55f) else ExamPortalColors.WarningSoft
    val borderColor = if (clean) ExamPortalColors.SuccessGreen.copy(alpha = 0.5f) else ExamPortalColors.WarningAmber

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("paper_gen_marks_validation_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (clean) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = if (clean) ExamPortalColors.SuccessGreen else ExamPortalColors.WarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (clean) "Marks Verified ($questionCount Qs • ${validation.calculatedTotalMarks} Marks)"
                        else "Marks Check: Calculated ${validation.calculatedTotalMarks} vs Declared ${validation.declaredTotalMarks ?: "--"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = ExamPortalColors.DeepNavy
                    )
                }
                if (validation.hasMismatch) {
                    TextButton(
                        onClick = onSyncTotal,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Sync Total", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ExamPortalColors.RoyalBlue)
                    }
                }
            }

            if (validation.sectionTotals.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    validation.sectionTotals.forEach { (type, sum) ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ExamPortalColors.PureWhite.copy(alpha = 0.85f),
                            border = BorderStroke(0.6.dp, ExamPortalColors.SoftBlueBorder)
                        ) {
                            Text(
                                text = "${type.label}: $sum",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ExamPortalColors.DeepNavy,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            validation.warnings.forEach { w ->
                Text(
                    text = "• $w",
                    fontSize = 11.sp,
                    color = ExamPortalColors.TextDark
                )
            }
        }
    }
}

@Composable
private fun ManualPaperPreviewSection(
    paper: AiGeneratedPaper,
    onExportPdf: () -> Unit,
    onSaveToFirestore: () -> Unit,
    isSaving: Boolean,
    isSaved: Boolean,
) {
    val isUrdu = paper.language == ExamLanguage.URDU

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
        border = BorderStroke(1.5.dp, ExamPortalColors.RoyalBlue),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("paper_gen_preview_card")
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
                    .border(1.2.dp, ExamPortalColors.GoldAccent, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.components.OfficialInstituteLogo(
                        size = 50.dp,
                        cornerRadius = 10.dp,
                        showBorder = false,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isUrdu) paper.urduInstituteName else paper.instituteName,
                            fontFamily = if (isUrdu) UrduNastaliqFamily else MaterialTheme.typography.titleMedium.fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isUrdu) 19.sp else 16.sp,
                            color = ExamPortalColors.DeepNavy,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isUrdu) paper.motto else paper.englishSubtitle,
                            fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                            fontSize = if (isUrdu) 13.sp else 11.sp,
                            color = ExamPortalColors.RoyalBlue,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ExamPortalColors.DeepNavy,
                            border = BorderStroke(0.8.dp, ExamPortalColors.GoldAccent)
                        ) {
                            Text(
                                text = paper.examTitle,
                                fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                                color = ExamPortalColors.PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Student Info Strip
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFDFBF4),
                    border = BorderStroke(0.75.dp, ExamPortalColors.GoldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isUrdu) "نام طالب علم: ______________" else "Student Name: ______________",
                            fontSize = 10.sp,
                            color = ExamPortalColors.DeepNavy,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isUrdu) "رول نمبر: ________" else "Roll No: ________",
                            fontSize = 10.sp,
                            color = ExamPortalColors.DeepNavy,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isUrdu) "تاریخ: ${paper.examDate}" else "Date: ${paper.examDate}",
                            fontSize = 10.sp,
                            color = ExamPortalColors.DeepNavy,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Metadata Strip
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ExamPortalColors.PaleBlue,
                    border = BorderStroke(0.8.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUrdu) "مضمون: ${paper.subjectName} • کلاس: ${paper.className}" else "Subject: ${paper.subjectName} • Class: ${paper.className}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ExamPortalColors.DeepNavy,
                            modifier = Modifier.weight(1.3f)
                        )
                        Text(
                            text = if (isUrdu) "وقت: ${paper.timeAllowed}" else "Time: ${paper.timeAllowed}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ExamPortalColors.DeepNavy,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.7f)
                        )
                        Text(
                            text = if (isUrdu) "کل نمبر: ${paper.totalMarks}" else "Total: ${paper.totalMarks}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ExamPortalColors.DeepNavy,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Sections & Questions Preview
                var runningNum = 1
                QuestionType.entries.forEach { secType ->
                    val secQuestions = paper.questions.filter { it.type == secType }
                    if (secQuestions.isNotEmpty()) {
                        val secTotal = secQuestions.sumOf { it.marks }
                        Surface(
                            color = ExamPortalColors.PaleBlue,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isUrdu) secType.urduSectionTitle else secType.englishSectionTitle,
                                    fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isUrdu) 13.sp else 11.sp,
                                    color = ExamPortalColors.DeepNavy
                                )
                                Text(
                                    text = if (isUrdu) "($secTotal نمبر)" else "($secTotal Marks)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    color = ExamPortalColors.RoyalBlue
                                )
                            }
                        }

                        secQuestions.forEach { q ->
                            val qNum = runningNum++
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "$qNum. ${q.prompt}",
                                    fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                                    fontSize = if (isUrdu) 13.sp else 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ExamPortalColors.TextDark,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "[${q.marks}]",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ExamPortalColors.DeepNavy,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }

                            if (q.type == QuestionType.MCQ && q.options.isNotEmpty()) {
                                Text(
                                    text = q.options.mapIndexed { oIdx, opt ->
                                        val lbl = if (isUrdu) listOf("الف", "ب", "ج", "د").getOrElse(oIdx) { "${oIdx + 1}" } else "${'A' + oIdx}"
                                        "($lbl) $opt"
                                    }.joinToString("   "),
                                    fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                                    fontSize = 10.5.sp,
                                    color = ExamPortalColors.RoyalBlue,
                                    modifier = Modifier.padding(start = 12.dp, bottom = 3.dp)
                                )
                            } else if (q.type == QuestionType.TRUE_FALSE) {
                                Text(
                                    text = if (isUrdu) "[ ] صحیح     [ ] غلط" else "[ ] True     [ ] False",
                                    fontSize = 10.sp,
                                    color = ExamPortalColors.RoyalBlue,
                                    modifier = Modifier.padding(start = 12.dp, bottom = 3.dp)
                                )
                            } else if (paper.includeAnswerSpaces && (q.type == QuestionType.SHORT || q.type == QuestionType.LONG)) {
                                val lineCount = if (q.type == QuestionType.LONG) 2 else 1
                                repeat(lineCount) {
                                    HorizontalDivider(
                                        color = ExamPortalColors.SoftBlueBorder,
                                        modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSaveToFirestore,
                enabled = !isSaving,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.CheckCircle else Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = if (isSaved) ExamPortalColors.SuccessGreen else ExamPortalColors.RoyalBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(if (isSaved) "Saved" else "Save to Cloud", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onExportPdf,
                modifier = Modifier
                    .weight(1.35f)
                    .height(44.dp)
                    .testTag("paper_gen_export_pdf_btn"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExamPortalColors.DeepNavy,
                    contentColor = ExamPortalColors.PureWhite
                )
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export Printable PDF", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun QuestionBankPickerDialog(
    items: List<QuestionBankItem>,
    onDismiss: () -> Unit,
    onSelect: (QuestionBankItem) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LibraryBooks, contentDescription = null, tint = ExamPortalColors.RoyalBlue)
                Spacer(Modifier.width(8.dp))
                Text("Question Bank", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(items.size) { idx ->
                    val q = items[idx]
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                        border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${q.subjectName} • ${q.className} • [${q.type.label}] • ${q.marks}m",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ExamPortalColors.RoyalBlue
                                )
                                Text(
                                    text = q.prompt,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onSelect(q) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("+ Add", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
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
        mutableStateOf((initialQuestion?.marks ?: defaultType.defaultMarks()).toString())
    }
    var answerLinesText by remember {
        mutableStateOf((initialQuestion?.expectedAnswerLines ?: defaultType.defaultAnswerLines()).toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialQuestion == null) "Add Question" else "Edit Question",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QuestionType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = {
                                selectedType = t
                                if (initialQuestion == null) {
                                    marksText = t.defaultMarks().toString()
                                    answerLinesText = t.defaultAnswerLines().toString()
                                }
                            },
                            label = { Text(t.label, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ExamPortalColors.RoyalBlue,
                                selectedLabelColor = ExamPortalColors.PureWhite
                            ),
                            modifier = Modifier.height(32.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Question Statement", fontSize = 11.sp) },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("q_editor_prompt")
                )
                if (selectedType == QuestionType.MCQ) {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_a"))
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_b"))
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_c"))
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_d"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marksText,
                        onValueChange = { marksText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Marks", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("q_editor_marks")
                    )
                    if (selectedType == QuestionType.SHORT || selectedType == QuestionType.LONG) {
                        OutlinedTextField(
                            value = answerLinesText,
                            onValueChange = { answerLinesText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Blank Lines", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (prompt.isBlank()) return@Button
                    val marks = marksText.toIntOrNull()?.coerceAtLeast(1) ?: selectedType.defaultMarks()
                    val lines = answerLinesText.toIntOrNull()?.coerceIn(0, 14) ?: selectedType.defaultAnswerLines()
                    val opts = if (selectedType == QuestionType.MCQ) {
                        listOf(optA, optB, optC, optD).map { it.trim() }.filter { it.isNotEmpty() }
                    } else emptyList()
                    onSave(
                        (initialQuestion ?: AiExamQuestion(type = selectedType, prompt = prompt)).copy(
                            type = selectedType,
                            prompt = prompt.trim(),
                            options = opts,
                            marks = marks,
                            marksSpecifiedExplicitly = true,
                            expectedAnswerLines = lines
                        )
                    )
                },
                enabled = prompt.isNotBlank(),
                modifier = Modifier.testTag("q_editor_save_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

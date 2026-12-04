package com.example.ui.screens.admin.aiexams

import android.widget.Toast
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AiExamQuestion
import com.example.data.model.AiGeneratedPaper
import com.example.data.model.ExamLanguage
import com.example.data.model.QuestionBankItem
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

    var showQuestionBankDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<AiExamQuestion?>(null) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }
    var newQuestionDefaultType by remember { mutableStateOf(QuestionType.MCQ) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .testTag("ai_paper_generator_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Compact Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp).testTag("paper_gen_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepNavyBlue)
                }
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manual Paper Generator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    Text(
                        text = "Direct Paste • Question Bank Assembly • No AI Required",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExamLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = state.language == lang,
                            onClick = { viewModel.setGeneratorLanguage(lang) },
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
        }

        // 2. Compact Examination Details
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSemantic.border)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.examTitle,
                            onValueChange = { viewModel.updateGeneratorMetadata(examTitle = it) },
                            label = { Text("Exam Name", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f).testTag("paper_gen_title_input")
                        )
                        OutlinedTextField(
                            value = state.className,
                            onValueChange = { viewModel.updateGeneratorMetadata(className = it) },
                            label = { Text("Class", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f).testTag("paper_gen_class_input")
                        )
                        OutlinedTextField(
                            value = state.subjectName,
                            onValueChange = { viewModel.updateGeneratorMetadata(subjectName = it) },
                            label = { Text("Subject", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("paper_gen_subject_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.chapterName,
                            onValueChange = { viewModel.updateGeneratorMetadata(chapterName = it) },
                            label = { Text("Chapter / Unit", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.timeAllowed,
                            onValueChange = { viewModel.updateGeneratorMetadata(timeAllowed = it) },
                            label = { Text("Duration", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                        OutlinedTextField(
                            value = state.totalMarksText,
                            onValueChange = { viewModel.updateGeneratorMetadata(totalMarksText = it) },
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
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.LibraryBooks, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Select Question Bank", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.autoAssembleFromPattern(state.className, state.subjectName)
                                Toast.makeText(context, "Assembled questions according to exam pattern", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Assemble Pattern", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 3. Large Raw Question Material Editor (Main Focus)
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, SkyBlue)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Paste Raw Question Paper Material",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = DeepNavyBlue
                        )
                        Button(
                            onClick = {
                                viewModel.parseRawMaterialAndAssemblePaper()
                                Toast.makeText(context, "Formatted into structured examination paper", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(34.dp).testTag("paper_gen_format_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Format Paper", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedTextField(
                        value = state.rawPastedText,
                        onValueChange = { viewModel.updateRawPastedText(it) },
                        placeholder = {
                            Text(
                                "Paste complete raw paper here...\n\nExample:\nSubject: Mathematics\nClass: 10\nTime: 2 Hours\nTotal Marks: 50\n\nQ1. Define quadratic equation. [5 marks]\nQ2. Solve 2x + 3 = 11. (A) 4 (B) 6 (C) 8 (D) 10",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        minLines = 6,
                        maxLines = 14,
                        modifier = Modifier.fillMaxWidth().testTag("paper_gen_raw_editor")
                    )
                }
            }
        }

        // 4. Small Question Toolbar & Question Cards
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSemantic.border)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Questions (${state.questions.size}) • Marks: ${state.questions.sumOf { it.marks }}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = DeepNavyBlue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        QuestionType.entries.forEach { qType ->
                            OutlinedButton(
                                onClick = {
                                    newQuestionDefaultType = qType
                                    editingQuestion = null
                                    showAddQuestionDialog = true
                                },
                                modifier = Modifier.height(32.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    when (qType) {
                                        QuestionType.MCQ -> "MCQ"
                                        QuestionType.SHORT -> "Short"
                                        QuestionType.LONG -> "Long"
                                    },
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Question List with Rearrange (Move Up/Down), Edit, Delete
        itemsIndexed(state.questions, key = { _, q -> q.id }) { idx, q ->
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSemantic.border)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${idx + 1}. [${q.type.label}] • ${q.marks} Marks",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                        Text(
                            text = q.prompt,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = DeepNavyBlue,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (q.type == QuestionType.MCQ && q.options.isNotEmpty()) {
                            Text(
                                text = q.options.joinToString(" | "),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { viewModel.moveQuestionUp(idx) },
                            enabled = idx > 0,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(15.dp))
                        }
                        IconButton(
                            onClick = { viewModel.moveQuestionDown(idx) },
                            enabled = idx < state.questions.lastIndex,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(15.dp))
                        }
                        IconButton(
                            onClick = {
                                editingQuestion = q
                                newQuestionDefaultType = q.type
                                showAddQuestionDialog = true
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Question", tint = RoyalBlue, modifier = Modifier.size(15.dp))
                        }
                        IconButton(
                            onClick = { viewModel.removeQuestion(q.id) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Question", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        // 5. Paper Preview & Actions
        val paper = (state.generatedPaperState as? AiTaskState.Success)?.data
        if (paper != null) {
            item {
                ManualPaperPreviewSection(
                    paper = paper,
                    onUpdatePaper = { viewModel.updateGeneratedPaperDirect(it) },
                    onExportPdf = {
                        AiExamPdfGenerator.generateAndShareExamPaperPdf(context, paper)
                            .onSuccess {
                                Toast.makeText(context, "Official PDF generated & saved!", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { err ->
                                Toast.makeText(context, err.localizedMessage ?: "Failed to generate PDF", Toast.LENGTH_LONG).show()
                            }
                    },
                    onSaveToFirestore = {
                        viewModel.savePaperToFirestore(context)
                        Toast.makeText(context, "Saving paper to Firestore database...", Toast.LENGTH_SHORT).show()
                    },
                    isSaving = state.isSavingPaper,
                    isSaved = state.paperSavedSuccess
                )
            }
        } else {
            item {
                Button(
                    onClick = { viewModel.assemblePaperFromQuestions() },
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("paper_gen_assemble_btn"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Assemble & Preview Paper", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }

    // Question Bank Picker Dialog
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

    // Question Editor Dialog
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
private fun ManualPaperPreviewSection(
    paper: AiGeneratedPaper,
    onUpdatePaper: (AiGeneratedPaper) -> Unit,
    onExportPdf: () -> Unit,
    onSaveToFirestore: () -> Unit,
    isSaving: Boolean,
    isSaved: Boolean,
) {
    val isUrdu = paper.language == ExamLanguage.URDU

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.5.dp, PrimaryBlue),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().testTag("paper_gen_preview_card")
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
                    .border(1.dp, RoyalBlue, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_jamiah_official),
                        contentDescription = "Jamiah Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(50.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isUrdu) paper.urduInstituteName else paper.instituteName,
                            fontFamily = if (isUrdu) UrduNastaliqFamily else MaterialTheme.typography.titleMedium.fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isUrdu) 18.sp else 15.sp,
                            color = DeepNavyBlue,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isUrdu) paper.motto else paper.englishSubtitle,
                            fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                            fontSize = if (isUrdu) 13.sp else 11.sp,
                            color = RoyalBlue,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(shape = RoundedCornerShape(12.dp), color = DeepNavyBlue) {
                            Text(
                                text = paper.examTitle,
                                fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Metadata Strip
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PaleBlue,
                    border = BorderStroke(0.8.dp, SkyBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUrdu) "مضمون: ${paper.subjectName} • کلاس: ${paper.className}" else "Subject: ${paper.subjectName} • Class: ${paper.className}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavyBlue,
                            modifier = Modifier.weight(1.2f)
                        )
                        Text(
                            text = if (isUrdu) "وقت: ${paper.timeAllowed}" else "Time: ${paper.timeAllowed}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavyBlue,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.8f)
                        )
                        Text(
                            text = if (isUrdu) "کل نمبر: ${paper.totalMarks}" else "Total: ${paper.totalMarks}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavyBlue,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Questions Preview
                paper.questions.forEachIndexed { qIdx, q ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${qIdx + 1}. ${q.prompt}",
                            fontFamily = if (isUrdu) UrduNastaliqFamily else null,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = DeepNavyBlue,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "(${q.marks})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavyBlue,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    if (q.type == QuestionType.MCQ && q.options.isNotEmpty()) {
                        Text(
                            text = q.options.mapIndexed { oIdx, opt ->
                                val lbl = if (isUrdu) listOf("الف", "ب", "ج", "د").getOrElse(oIdx) { "${oIdx + 1}" } else "${'A' + oIdx}"
                                "($lbl) $opt"
                            }.joinToString("   "),
                            fontSize = 10.sp,
                            color = RoyalBlue,
                            modifier = Modifier.padding(start = 12.dp, bottom = 3.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSaveToFirestore,
                enabled = !isSaving,
                modifier = Modifier.weight(1f).height(40.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.CheckCircle else Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = if (isSaved) SuccessGreen else RoyalBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(if (isSaved) "Saved" else "Save to Cloud", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onExportPdf,
                modifier = Modifier.weight(1.3f).height(40.dp).testTag("paper_gen_export_pdf_btn"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavyBlue, contentColor = PureWhite)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export Printable PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                Icon(Icons.Default.LibraryBooks, contentDescription = null, tint = RoyalBlue)
                Spacer(Modifier.width(8.dp))
                Text("Question Bank", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(items.size) { idx ->
                    val q = items[idx]
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, BlueSemantic.border)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${q.subjectName} • ${q.className} • [${q.type.label}]",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryBlue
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
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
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
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            label = { Text(t.label, fontSize = 10.sp) },
                            modifier = Modifier.height(32.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Question Statement", fontSize = 11.sp) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("q_editor_prompt")
                )
                if (selectedType == QuestionType.MCQ) {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_a"))
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_b"))
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_c"))
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("q_editor_opt_d"))
                }
                OutlinedTextField(
                    value = marksText,
                    onValueChange = { marksText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Marks", fontSize = 11.sp) },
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
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

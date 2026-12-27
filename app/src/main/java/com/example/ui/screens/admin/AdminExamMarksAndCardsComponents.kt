package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ExamResult
import com.example.data.model.ExamSubjectConfig
import com.example.data.model.Examination
import com.example.data.model.GradingConfig
import com.example.data.model.ResultAuditEntry
import com.example.data.model.ResultCalculationEngine
import com.example.data.model.Student
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.OfficialUrduResultCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UrduResultCardData
import com.example.ui.components.formatAmount
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.viewmodel.UiState
import com.example.util.MarksheetPdfData
import com.example.util.PdfExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AdminResultsAndCardsTab(
    instituteName: String,
    exams: List<Examination>,
    resultsState: UiState<List<ExamResult>>,
    gradingConfig: GradingConfig,
    onEditMarks: (ExamResult) -> Unit,
    onPreviewCard: (ExamResult) -> Unit,
    onPublishToggle: (ExamResult, Boolean) -> Unit,
    onDeleteResult: (ExamResult) -> Unit,
    onBulkGenerateCards: (Examination, List<ExamResult>) -> Unit,
    onOpenClassPreview: (List<ExamResult>) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportLock = remember { AtomicBoolean(false) }
    var isExporting by remember { mutableStateOf(false) }
    var filterExamId by remember { mutableStateOf("") }
    var filterExpanded by remember { mutableStateOf(false) }

    when (resultsState) {
        is UiState.Loading -> LoadingCard("Loading results & generated cards...")
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorNoticeCard(resultsState.message) }
        is UiState.Success -> {
            val allResults = resultsState.data
            val selectedExam = exams.find { it.id == filterExamId }
            val displayed = remember(allResults, filterExamId) {
                if (filterExamId.isBlank()) allResults else allResults.filter { it.examId == filterExamId }
            }
            val finalizedDisplayed = displayed.filter { it.resultState != "Incomplete" }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_results_lazy_column"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "results_filter_controls") {
                    SectionCard {
                        if (exams.isNotEmpty()) {
                            ExposedDropdownMenuBox(
                                expanded = filterExpanded,
                                onExpandedChange = { filterExpanded = !filterExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedExam?.let { "${it.name} • ${it.className}" } ?: "All Examinations (${allResults.size})",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Filter by Examination / Class") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = filterExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("results_exam_filter")
                                )
                                ExposedDropdownMenu(
                                    expanded = filterExpanded,
                                    onDismissRequest = { filterExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Examinations (${allResults.size})") },
                                        onClick = {
                                            filterExamId = ""
                                            filterExpanded = false
                                        }
                                    )
                                    exams.forEach { exam ->
                                        val count = allResults.count { it.examId == exam.id }
                                        DropdownMenuItem(
                                            text = { Text("${exam.name} • ${exam.className} ($count)") },
                                            onClick = {
                                                filterExamId = exam.id
                                                filterExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val bulkTargetExam = selectedExam ?: exams.firstOrNull()
                            OutlinedButton(
                                enabled = bulkTargetExam != null && allResults.any { it.examId == bulkTargetExam.id },
                                onClick = {
                                    bulkTargetExam?.let { ex ->
                                        onBulkGenerateCards(ex, allResults.filter { it.examId == ex.id })
                                    }
                                },
                                modifier = Modifier.testTag("bulk_generate_cards_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Generate Class", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                enabled = finalizedDisplayed.isNotEmpty(),
                                onClick = { onOpenClassPreview(finalizedDisplayed) },
                                modifier = Modifier.testTag("bulk_preview_cards_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Preview, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Preview Class", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Button(
                            enabled = finalizedDisplayed.isNotEmpty() && !isExporting,
                            onClick = {
                                if (!exportLock.compareAndSet(false, true)) return@Button
                                isExporting = true
                                val pdfCards = finalizedDisplayed.map { it.toMarksheetPdfData(instituteName) }
                                val examLabel = selectedExam?.name ?: "All_Exams"
                                val classLabel = selectedExam?.className ?: "All_Classes"
                                scope.launch {
                                    try {
                                        val res = withContext(Dispatchers.IO) {
                                            PdfExportHelper.generateAndShareClassResultCardsZip(
                                                context = context,
                                                examName = examLabel,
                                                className = classLabel,
                                                cards = pdfCards
                                            )
                                        }
                                        res.onSuccess {
                                            Toast.makeText(
                                                context,
                                                "Class ZIP with ${pdfCards.size} PDF card(s) saved & ready.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                "ZIP export error: ${it.localizedMessage}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    } finally {
                                        isExporting = false
                                        exportLock.set(false)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("download_class_zip_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.FolderZip, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Download All Class Result Cards (ZIP • ${finalizedDisplayed.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (displayed.isEmpty()) {
                    item(key = "results_empty") {
                        EmptyStateCard(
                            title = "No Student Results Yet",
                            subtitle = "Open an examination and tap 'Enter Marks' to record marks and auto-generate Urdu cards."
                        )
                    }
                } else {
                    items(displayed, key = { it.id }) { res ->
                        val summary = ResultCalculationEngine.calculateFromSubjectMarks(res.subjectMarks, gradingConfig)
                        val isIncomplete = res.resultState == "Incomplete" || !summary.isComplete
                        val isPass = !isIncomplete && res.passFailStatus.equals("Pass", ignoreCase = true)

                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${res.studentName} • S/O ${res.fatherName}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Roll: ${res.rollNumber} • ${res.className} • ${res.examName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusPill(
                                    text = when {
                                        isIncomplete -> "Incomplete"
                                        else -> "${res.passFailStatus} (${res.grade})"
                                    },
                                    containerColor = when {
                                        isIncomplete -> StatusLeaveBg
                                        isPass -> StatusPresentBg
                                        else -> StatusAbsentBg
                                    },
                                    contentColor = when {
                                        isIncomplete -> StatusLeave
                                        isPass -> StatusPresent
                                        else -> StatusAbsent
                                    }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (isIncomplete) {
                                    "Missing ${res.missingSubjectsCount.coerceAtLeast(summary.missingSubjectsCount)} subject(s) • Publishing blocked until completed"
                                } else {
                                    "Marks: ${formatAmount(res.obtainedMarks)}/${formatAmount(res.totalMarks)}  •  " +
                                        String.format(Locale.US, "%.2f%%", res.percentage) +
                                        "  •  درجہ: ${res.urduDivision}" +
                                        if (res.isPublished) "  •  Published" else "  •  Draft"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = if (!isIncomplete) UrduNastaliqFamily else MaterialTheme.typography.labelMedium.fontFamily,
                                color = if (isIncomplete) StatusLeave else MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onPreviewCard(res) },
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Preview, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Preview", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { onEditMarks(res) },
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Marks", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    enabled = !isIncomplete && !isExporting,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                    onClick = {
                                        if (!exportLock.compareAndSet(false, true)) return@IconButton
                                        isExporting = true
                                        val pdfData = res.toMarksheetPdfData(instituteName)
                                        scope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    PdfExportHelper.generateAndShareMarksheet(context, pdfData)
                                                }
                                                result.onFailure {
                                                    Toast.makeText(context, "PDF error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                                }
                                            } finally {
                                                isExporting = false
                                                exportLock.set(false)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = "Download PDF")
                                }
                                Switch(
                                    checked = res.isPublished,
                                    enabled = !isIncomplete,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                    onCheckedChange = { pub -> onPublishToggle(res, pub) }
                                )
                                IconButton(
                                    onClick = { onDeleteResult(res) },
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete result",
                                        tint = MaterialTheme.colorScheme.error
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EnterOrEditMarksDialog(
    exam: Examination,
    subjects: List<ExamSubjectConfig>,
    students: List<Student>,
    existingResults: List<ExamResult>,
    initialResult: ExamResult?,
    gradingConfig: GradingConfig,
    onDismiss: () -> Unit,
    onSave: (ExamResult?, Student, Map<String, Double?>) -> Unit,
) {
    val context = LocalContext.current
    val matchingStudents = remember(students, exam, initialResult) {
        if (initialResult != null) {
            listOfNotNull(students.find { it.id == initialResult.studentId })
                .ifEmpty {
                    listOf(
                        Student(
                            id = initialResult.studentId,
                            studentUid = initialResult.studentUid,
                            name = initialResult.studentName,
                            fatherName = initialResult.fatherName,
                            rollNumber = initialResult.rollNumber,
                            classId = initialResult.classId,
                            className = initialResult.className,
                            district = initialResult.district,
                        )
                    )
                }
        } else {
            val byClass = students.filter { it.className.equals(exam.className, ignoreCase = true) || it.classId == exam.classId }
            byClass.ifEmpty { students }
        }
    }

    var selectedStudent by remember { mutableStateOf(matchingStudents.firstOrNull()) }
    var stuExpanded by remember { mutableStateOf(false) }

    val orderedSubjects = remember(subjects) { subjects.sortedBy { it.displayOrder } }

    val marksMap = remember(selectedStudent, initialResult) {
        mutableStateMapOf<String, String>().apply {
            val existing = initialResult ?: existingResults.find { it.studentId == selectedStudent?.id }
            orderedSubjects.forEach { sub ->
                val prev = existing?.subjectMarks?.find { it.subjectName == sub.name }
                put(
                    sub.name,
                    if (prev != null && prev.isEntered) formatAmount(prev.obtainedMarks) else ""
                )
            }
        }
    }

    val liveSummary by remember(gradingConfig, orderedSubjects) {
        derivedStateOf {
            val numericEntries = orderedSubjects.associate { sub ->
                sub.name to marksMap[sub.name]?.trim()?.takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            }
            ResultCalculationEngine.calculate(orderedSubjects, numericEntries, gradingConfig)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialResult == null) "Enter Marks • ${exam.name}"
                else "Edit Marks • ${initialResult.studentName}"
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (initialResult == null) {
                    ExposedDropdownMenuBox(expanded = stuExpanded, onExpandedChange = { stuExpanded = !stuExpanded }) {
                        OutlinedTextField(
                            value = selectedStudent?.let { "${it.name} (${it.rollNumber})" } ?: "No students found",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Student") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = stuExpanded, onDismissRequest = { stuExpanded = false }) {
                            matchingStudents.forEach { stu ->
                                DropdownMenuItem(
                                    text = { Text("${stu.name} • Roll ${stu.rollNumber} • ${stu.className}") },
                                    onClick = {
                                        selectedStudent = stu
                                        stuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "Roll #${initialResult.rollNumber} • ${initialResult.className}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Live Calculated Preview Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (liveSummary.isComplete) MaterialTheme.colorScheme.primaryContainer
                            else StatusLeaveBg
                        )
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (liveSummary.isComplete) {
                            "Calculated: ${formatAmount(liveSummary.obtainedMarks)} / ${formatAmount(liveSummary.totalMarks)} " +
                                "(${String.format(Locale.US, "%.2f%%", liveSummary.percentage)}) • " +
                                "${liveSummary.passFailStatus} • Grade ${liveSummary.grade} (${liveSummary.urduDivision})"
                        } else {
                            "Incomplete Result: ${liveSummary.missingSubjectsCount} subject(s) missing — cannot be published until all marks are entered."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (liveSummary.isComplete) MaterialTheme.colorScheme.onPrimaryContainer else StatusLeave
                    )
                }

                orderedSubjects.forEach { sub ->
                    val raw = marksMap[sub.name] ?: ""
                    OutlinedTextField(
                        value = raw,
                        onValueChange = { marksMap[sub.name] = it },
                        label = {
                            val u = sub.urduName.takeIf { it.isNotBlank() && it != sub.name }?.let { " ($it)" } ?: ""
                            Text("${sub.name}$u • Max ${formatAmount(sub.totalMarks)}, Pass ${formatAmount(sub.passingMarks)}")
                        },
                        placeholder = { Text("Leave blank if missing") },
                        trailingIcon = if (raw.isNotEmpty()) {
                            {
                                IconButton(onClick = { marksMap[sub.name] = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear mark")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val stu = selectedStudent
                if (stu == null) {
                    Toast.makeText(context, "Select a student first.", Toast.LENGTH_SHORT).show()
                } else {
                    val entries = orderedSubjects.associate { sub ->
                        sub.name to marksMap[sub.name]?.trim()?.takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    }
                    val existing = initialResult ?: existingResults.find { it.studentId == stu.id }
                    onSave(existing, stu, entries)
                }
            }) { Text("Save & Generate Card") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun ResultCardPreviewDialog(
    instituteName: String,
    result: ExamResult,
    onDismiss: () -> Unit,
    onTogglePublish: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val isIncomplete = result.resultState == "Incomplete"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Urdu Result Card Preview • Roll ${result.rollNumber}",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OfficialUrduResultCard(
                    data = result.toUrduCardData(instituteName)
                )
                if (isIncomplete) {
                    Text(
                        text = "Missing subject marks detected. Publishing is disabled until all subjects are entered.",
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusAbsent
                    )
                }
            }
        },
        confirmButton = {
            val previewScope = rememberCoroutineScope()
            val previewLock = remember { AtomicBoolean(false) }
            var exporting by remember { mutableStateOf(false) }
            Button(
                enabled = !exporting,
                onClick = {
                    if (!previewLock.compareAndSet(false, true)) return@Button
                    exporting = true
                    val pdfData = result.toMarksheetPdfData(instituteName)
                    previewScope.launch {
                        try {
                            val r = withContext(Dispatchers.IO) {
                                PdfExportHelper.generateAndShareMarksheet(context, pdfData)
                            }
                            r.onFailure {
                                Toast.makeText(context, "PDF error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                        } finally {
                            exporting = false
                            previewLock.set(false)
                        }
                    }
                }
            ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (exporting) "Exporting..." else "Download PDF")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    enabled = !isIncomplete,
                    onClick = { onTogglePublish(!result.isPublished) }
                ) {
                    Text(if (result.isPublished) "Unpublish" else "Publish")
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
internal fun BulkClassPreviewDialog(
    instituteName: String,
    results: List<ExamResult>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Class Result Cards Preview (${results.size})") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(results, key = { it.id }) { res ->
                    OfficialUrduResultCard(data = res.toUrduCardData(instituteName))
                }
            }
        },
        confirmButton = {
            val bulkScope = rememberCoroutineScope()
            val bulkLock = remember { AtomicBoolean(false) }
            var exporting by remember { mutableStateOf(false) }
            Button(
                enabled = results.isNotEmpty() && !exporting,
                onClick = {
                    if (!bulkLock.compareAndSet(false, true)) return@Button
                    exporting = true
                    val first = results.firstOrNull()
                    val cards = results.map { it.toMarksheetPdfData(instituteName) }
                    bulkScope.launch {
                        try {
                            val r = withContext(Dispatchers.IO) {
                                PdfExportHelper.generateAndShareClassResultCardsZip(
                                    context = context,
                                    examName = first?.examName ?: "Exam",
                                    className = first?.className ?: "Class",
                                    cards = cards
                                )
                            }
                            r.onFailure {
                                Toast.makeText(context, "ZIP error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                        } finally {
                            exporting = false
                            bulkLock.set(false)
                        }
                    }
                }
            ) {
                Icon(Icons.Default.FolderZip, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (exporting) "Exporting..." else "Download ZIP")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
internal fun AdminPublishAndAuditTab(
    exams: List<Examination>,
    results: List<ExamResult>,
    auditLogsState: UiState<List<ResultAuditEntry>>,
    onToggleExamPublish: (Examination, Boolean) -> Unit,
) {
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_publish_audit_lazy_column"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Class & Examination Publication Control",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (exams.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Examinations Available",
                    subtitle = "Create an examination to manage result publication status."
                )
            }
        } else {
            items(exams, key = { it.id }) { exam ->
                val examResults = results.filter { it.examId == exam.id }
                val finalizedCount = examResults.count { it.resultState != "Incomplete" }
                val incompleteCount = examResults.count { it.resultState == "Incomplete" }
                val publishedCount = examResults.count { it.isPublished }
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exam.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${exam.className} • Finalized: $finalizedCount • Incomplete: $incompleteCount • Live: $publishedCount",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = exam.isPublished,
                            onCheckedChange = { pub -> onToggleExamPublish(exam, pub) }
                        )
                    }
                    if (incompleteCount > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "$incompleteCount incomplete result(s) will remain hidden until all subject marks are entered.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusLeave
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Immutable Result Audit Trail (${auditLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (auditLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Audit Entries Yet",
                    subtitle = "All marks edits, card generations, and publish/unpublish actions are logged here automatically."
                )
            }
        } else {
            items(auditLogs.take(40), key = { it.id }) { log ->
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(log.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        if (log.rollNumber.isNotBlank()) {
                            StatusPill(
                                text = "Roll ${log.rollNumber}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                    if (log.previousState.isNotBlank() || log.newState.isNotBlank()) {
                        Text(
                            "Transition: ${log.previousState} -> ${log.newState}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun ExamResult.toUrduCardData(instituteName: String): UrduResultCardData =
    UrduResultCardData(
        instituteName = instituteName.ifBlank { "جامعہ محمدیہ بدریہ" },
        examName = examName,
        sessionName = sessionName,
        academicYear = academicYear,
        studentName = studentName,
        fatherName = fatherName,
        rollNumber = rollNumber,
        className = className,
        district = district,
        subjectMarks = subjectMarks,
        totalMarks = totalMarks,
        obtainedMarks = obtainedMarks,
        percentage = percentage,
        grade = grade,
        urduDivision = urduDivision,
        passFailStatus = passFailStatus,
    )

private fun ExamResult.toMarksheetPdfData(instituteName: String): MarksheetPdfData =
    MarksheetPdfData(
        instituteName = instituteName.ifBlank { "جامعہ محمدیہ بدریہ" },
        examName = examName,
        academicYear = academicYear,
        studentName = studentName,
        fatherName = fatherName,
        rollNumber = rollNumber,
        className = className,
        subjectMarks = subjectMarks,
        totalMarks = totalMarks,
        obtainedMarks = obtainedMarks,
        percentage = percentage,
        grade = grade,
        passFailStatus = passFailStatus,
        urduDivision = urduDivision,
        district = district,
        sessionName = sessionName,
    )

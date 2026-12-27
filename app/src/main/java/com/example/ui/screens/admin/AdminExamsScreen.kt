package com.example.ui.screens.admin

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ExamResult
import com.example.data.model.ExamSession
import com.example.data.model.ExamSubjectConfig
import com.example.data.model.Examination
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UniversalDeleteIconButton
import com.example.ui.components.UniversalEditIconButton
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun AdminExamsScreen(
    viewModel: AdminViewModel,
    instituteName: String,
) {
    val sessionsState by viewModel.examSessionsState.collectAsStateWithLifecycle()
    val rollNumbersState by viewModel.rollNumbersState.collectAsStateWithLifecycle()
    val examsState by viewModel.examinationsState.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.resultAuditLogsState.collectAsStateWithLifecycle()
    val gradingConfig by viewModel.gradingConfigState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val subjectsState by viewModel.subjectsState.collectAsStateWithLifecycle()

    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val rollNumbers = (rollNumbersState as? UiState.Success)?.data.orEmpty()
    val exams = (examsState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val classes = (classesState as? UiState.Success)?.data.orEmpty()
    val subjectsLib = (subjectsState as? UiState.Success)?.data.orEmpty()

    var subTab by remember { mutableIntStateOf(0) }
    var showCreateExamDialog by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<Examination?>(null) }
    var showCreateSessionDialog by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<ExamSession?>(null) }
    var showGradingRulesDialog by remember { mutableStateOf(false) }
    var showQuickAddStudentDialog by remember { mutableStateOf(false) }
    var marksEntryExam by remember { mutableStateOf<Examination?>(null) }
    var editingResult by remember { mutableStateOf<ExamResult?>(null) }
    var previewingResult by remember { mutableStateOf<ExamResult?>(null) }
    var bulkPreviewResults by remember { mutableStateOf<List<ExamResult>?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            when (subTab) {
                0 -> FloatingActionButton(
                    onClick = {
                        editingExam = null
                        showCreateExamDialog = true
                    },
                    modifier = Modifier.testTag("add_exam_fab"),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create examination")
                }
                2 -> FloatingActionButton(
                    onClick = {
                        editingSession = null
                        showCreateSessionDialog = true
                    },
                    modifier = Modifier.testTag("add_session_fab"),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create exam session")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 880.dp)
                    .fillMaxSize()
            ) {
                androidx.compose.material3.Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Result Portal • Official Exam Results (Separate from Reward Lists & Monthly Reports)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                ScrollableTabRow(selectedTabIndex = subTab, edgePadding = 12.dp) {
                    Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Examinations (${exams.size})") })
                    Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Results & Cards (${results.size})") })
                    Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Sessions & Grading") })
                    Tab(selected = subTab == 3, onClick = { subTab = 3 }, text = { Text("Publish & Audit") })
                }

                when (subTab) {
                    0 -> {
                        when (examsState) {
                            is UiState.Loading -> LoadingCard("Loading examinations...")
                            is UiState.Error -> Box(Modifier.padding(16.dp)) {
                                ErrorNoticeCard((examsState as UiState.Error).message)
                            }
                            is UiState.Success -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("admin_exams_lazy_column"),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (exams.isEmpty()) {
                                        item(key = "exams_empty") {
                                            EmptyStateCard(
                                                title = "No Examinations Created",
                                                subtitle = "Tap + to create an examination with subjects, enter marks, and auto-generate Urdu result cards."
                                            )
                                        }
                                    } else {
                                        items(exams, key = { it.id }) { exam ->
                                            val examResults = results.filter { it.examId == exam.id }
                                            val finalizedCount = examResults.count { it.resultState != "Incomplete" }
                                            SectionCard {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(exam.name, style = MaterialTheme.typography.titleLarge)
                                                        Text(
                                                            "${exam.className} • ${exam.sessionName.ifBlank { exam.academicYear }} • ${exam.subjects.size} subjects",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Spacer(Modifier.height(0.dp))
                                                    StatusPill(
                                                        text = if (exam.isPublished) "Published" else "Draft",
                                                        containerColor = if (exam.isPublished) StatusPresentBg else StatusLeaveBg,
                                                        contentColor = if (exam.isPublished) StatusPresent else StatusLeave
                                                    )
                                                }
                                                Spacer(Modifier.height(10.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "Publish Finalized Results ($finalizedCount ready)",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Switch(
                                                        checked = exam.isPublished,
                                                        onCheckedChange = { pub -> viewModel.toggleExamPublished(exam, pub) }
                                                    )
                                                }
                                                Spacer(Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Button(
                                                        onClick = { marksEntryExam = exam },
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    ) {
                                                        Text(
                                                            "Enter Marks (${examResults.size})",
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    UniversalEditIconButton(
                                                        onClick = {
                                                            editingExam = exam
                                                            showCreateExamDialog = true
                                                        },
                                                        testTag = "edit_exam_btn_${exam.id}"
                                                    )
                                                    UniversalDeleteIconButton(
                                                        onClick = { viewModel.deleteExamination(exam) },
                                                        testTag = "delete_exam_btn_${exam.id}"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> AdminResultsAndCardsTab(
                        instituteName = instituteName,
                        exams = exams,
                        resultsState = resultsState,
                        gradingConfig = gradingConfig,
                        onEditMarks = { res -> editingResult = res },
                        onPreviewCard = { res -> previewingResult = res },
                        onPublishToggle = { res, pub -> viewModel.publishOrUnpublishResult(res, pub) },
                        onDeleteResult = { res -> viewModel.deleteResult(res) },
                        onBulkGenerateCards = { exam, examResults ->
                            viewModel.bulkGenerateClassCards(exam, examResults, gradingConfig)
                        },
                        onOpenClassPreview = { classResults -> bulkPreviewResults = classResults }
                    )

                    2 -> AdminExamSessionsTab(
                        sessionsState = sessionsState,
                        rollNumbers = rollNumbers,
                        students = students,
                        gradingConfig = gradingConfig,
                        onCreateSession = {
                            editingSession = null
                            showCreateSessionDialog = true
                        },
                        onEditSession = { sess ->
                            editingSession = sess
                            showCreateSessionDialog = true
                        },
                        onDeleteSession = { sess -> viewModel.deleteExamSession(sess) },
                        onOpenGradingRules = { showGradingRulesDialog = true },
                        onQuickAddStudent = { showQuickAddStudentDialog = true }
                    )

                    3 -> AdminPublishAndAuditTab(
                        exams = exams,
                        results = results,
                        auditLogsState = auditLogsState,
                        onToggleExamPublish = { exam, pub -> viewModel.toggleExamPublished(exam, pub) }
                    )
                }
            }
        }
    }

    if (showCreateExamDialog) {
        CreateEditExamDialog(
            initial = editingExam,
            sessions = sessions,
            classes = classes,
            subjectsLibrary = subjectsLib,
            onDismiss = { showCreateExamDialog = false },
            onSave = { exam ->
                viewModel.saveExamination(exam)
                showCreateExamDialog = false
            }
        )
    }

    if (showCreateSessionDialog) {
        CreateEditSessionDialog(
            initial = editingSession,
            onDismiss = { showCreateSessionDialog = false },
            onSave = { sess ->
                viewModel.saveExamSession(sess)
                showCreateSessionDialog = false
            }
        )
    }

    if (showGradingRulesDialog) {
        GradingRulesDialog(
            initial = gradingConfig,
            onDismiss = { showGradingRulesDialog = false },
            onSave = { cfg ->
                viewModel.saveGradingConfig(cfg)
                showGradingRulesDialog = false
            }
        )
    }

    if (showQuickAddStudentDialog) {
        QuickExamStudentDialog(
            classes = classes,
            sessions = sessions,
            students = students,
            rollNumbers = rollNumbers,
            onDismiss = { showQuickAddStudentDialog = false },
            onSave = { stu, code, sessId ->
                viewModel.saveStudent(stu, code, "", sessId)
                showQuickAddStudentDialog = false
            }
        )
    }

    marksEntryExam?.let { exam ->
        EnterOrEditMarksDialog(
            exam = exam,
            subjects = exam.subjects,
            students = students,
            existingResults = results.filter { it.examId == exam.id },
            initialResult = null,
            gradingConfig = gradingConfig,
            onDismiss = { marksEntryExam = null },
            onSave = { existing, student, entries ->
                viewModel.saveMarksAndCalculateResult(
                    exam = exam,
                    student = student,
                    entriesBySubjectName = entries,
                    gradingConfig = gradingConfig,
                    existingResult = existing,
                )
                marksEntryExam = null
            }
        )
    }

    editingResult?.let { res ->
        val matchingExam = exams.find { it.id == res.examId }
            ?: Examination(
                id = res.examId,
                name = res.examName,
                sessionId = res.sessionId,
                sessionName = res.sessionName,
                academicYear = res.academicYear,
                classId = res.classId,
                className = res.className,
                isPublished = res.isPublished,
                subjects = res.subjectMarks.mapIndexed { idx, s ->
                    ExamSubjectConfig(
                        subjectId = s.subjectId,
                        name = s.subjectName,
                        urduName = s.urduName,
                        totalMarks = s.totalMarks,
                        passingMarks = s.passingMarks,
                        displayOrder = idx + 1
                    )
                }
            )
        val subjects = matchingExam.subjects.ifEmpty {
            res.subjectMarks.mapIndexed { idx, s ->
                ExamSubjectConfig(s.subjectId, s.subjectName, s.urduName, s.totalMarks, s.passingMarks, idx + 1)
            }
        }
        EnterOrEditMarksDialog(
            exam = matchingExam,
            subjects = subjects,
            students = students,
            existingResults = results.filter { it.examId == matchingExam.id },
            initialResult = res,
            gradingConfig = gradingConfig,
            onDismiss = { editingResult = null },
            onSave = { existing, student, entries ->
                viewModel.saveMarksAndCalculateResult(
                    exam = matchingExam,
                    student = student,
                    entriesBySubjectName = entries,
                    gradingConfig = gradingConfig,
                    existingResult = existing ?: res,
                )
                editingResult = null
            }
        )
    }

    previewingResult?.let { res ->
        ResultCardPreviewDialog(
            instituteName = instituteName,
            result = res,
            onDismiss = { previewingResult = null },
            onTogglePublish = { pub ->
                viewModel.publishOrUnpublishResult(res, pub)
                previewingResult = res.copy(isPublished = pub)
            }
        )
    }

    bulkPreviewResults?.let { classCards ->
        BulkClassPreviewDialog(
            instituteName = instituteName,
            results = classCards,
            onDismiss = { bulkPreviewResults = null }
        )
    }
}

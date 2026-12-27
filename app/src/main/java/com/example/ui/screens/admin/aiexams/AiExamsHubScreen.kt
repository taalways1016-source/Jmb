package com.example.ui.screens.admin.aiexams

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.DiagnosticItem
import com.example.data.model.DiagnosticStatus
import com.example.data.model.InstituteClass
import com.example.data.model.Subject
import com.example.data.model.UrduDateSheet
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.viewmodel.AiExamsViewModel
import com.example.ui.viewmodel.AiTaskState

enum class ExamPortalDestination {
    HUB,
    MANUAL_PAPER_GENERATOR,
    URDU_DATE_SHEET,
    LIVE_SCANNER,
    COMPUTERIZED_PAPER_CHECKING,
}

@Composable
fun AiExamsRootScreen(
    viewModel: AiExamsViewModel = viewModel(),
    classes: List<InstituteClass> = emptyList(),
    subjects: List<Subject> = emptyList(),
    savedDateSheets: List<UrduDateSheet> = emptyList(),
    defaultSession: String = "2026-2027",
    isBusy: Boolean = false,
    initialDestination: ExamPortalDestination = ExamPortalDestination.HUB,
    onSaveDateSheet: (UrduDateSheet) -> Unit = {},
    onDeleteDateSheet: (UrduDateSheet) -> Unit = {},
    onBackToDashboard: () -> Unit = {},
) {
    var destination by rememberSaveable(initialDestination) { mutableStateOf(initialDestination) }
    var focusResultsSignal by rememberSaveable { mutableIntStateOf(0) }
    var lastCheckingOpenedFromResults by rememberSaveable { mutableStateOf(false) }

    if (destination != ExamPortalDestination.HUB) {
        BackHandler {
            destination = if (destination == ExamPortalDestination.LIVE_SCANNER) {
                ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING
            } else {
                ExamPortalDestination.HUB
            }
        }
    } else {
        BackHandler { onBackToDashboard() }
    }

    if (destination == ExamPortalDestination.LIVE_SCANNER) {
        LiveDocumentScannerScreen(
            purposeTitle = "Scan Student Answer Sheets",
            maxPages = 8,
            onClose = { destination = ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING },
            onConfirmScannedPages = { pages, qr ->
                viewModel.importScannedAnswerSheets(pages, qr)
                lastCheckingOpenedFromResults = false
                destination = ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING
            }
        )
        return
    }

    val activeTab = when (destination) {
        ExamPortalDestination.HUB -> PortalBottomTab.HOME
        ExamPortalDestination.MANUAL_PAPER_GENERATOR -> PortalBottomTab.GENERATOR
        ExamPortalDestination.URDU_DATE_SHEET -> PortalBottomTab.DATE_SHEET
        ExamPortalDestination.LIVE_SCANNER -> PortalBottomTab.SCANNER
        ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING ->
            if (lastCheckingOpenedFromResults) PortalBottomTab.RESULTS else PortalBottomTab.CHECKING
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamPortalColors.CanvasWhite),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Single compact top segmented strip replaces the duplicate bottom navigation bar
        PortalSegmentedTabStrip(
            activeTab = activeTab,
            onSelectTab = { tab ->
                when (tab) {
                    PortalBottomTab.HOME -> {
                        lastCheckingOpenedFromResults = false
                        destination = ExamPortalDestination.HUB
                    }
                    PortalBottomTab.GENERATOR -> {
                        lastCheckingOpenedFromResults = false
                        destination = ExamPortalDestination.MANUAL_PAPER_GENERATOR
                    }
                    PortalBottomTab.DATE_SHEET -> {
                        lastCheckingOpenedFromResults = false
                        destination = ExamPortalDestination.URDU_DATE_SHEET
                    }
                    PortalBottomTab.SCANNER -> {
                        destination = ExamPortalDestination.LIVE_SCANNER
                    }
                    PortalBottomTab.CHECKING -> {
                        lastCheckingOpenedFromResults = false
                        destination = ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING
                    }
                    PortalBottomTab.RESULTS -> {
                        lastCheckingOpenedFromResults = true
                        focusResultsSignal += 1
                        destination = ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING
                    }
                }
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 900.dp)
                .fillMaxWidth()
        ) {
            when (destination) {
                ExamPortalDestination.HUB -> ExamPortalHubScreen(
                    viewModel = viewModel,
                    onOpenPaperGenerator = {
                        lastCheckingOpenedFromResults = false
                        destination = ExamPortalDestination.MANUAL_PAPER_GENERATOR
                    },
                    onOpenDateSheetGenerator = {
                        lastCheckingOpenedFromResults = false
                        destination = ExamPortalDestination.URDU_DATE_SHEET
                    },
                    onOpenPaperChecking = {
                        lastCheckingOpenedFromResults = false
                        destination = ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING
                    },
                    onOpenLiveScanner = {
                        destination = ExamPortalDestination.LIVE_SCANNER
                    },
                    onBackToDashboard = onBackToDashboard
                )

                ExamPortalDestination.MANUAL_PAPER_GENERATOR -> AiPaperGeneratorScreen(
                    viewModel = viewModel,
                    onBack = { destination = ExamPortalDestination.HUB }
                )

                ExamPortalDestination.URDU_DATE_SHEET -> UrduDateSheetScreen(
                    classes = classes,
                    subjects = subjects,
                    savedSheets = savedDateSheets,
                    defaultSession = defaultSession,
                    isBusy = isBusy,
                    onSaveDateSheet = onSaveDateSheet,
                    onDeleteDateSheet = onDeleteDateSheet,
                    onBack = { destination = ExamPortalDestination.HUB }
                )

                ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING -> AiPaperCheckingScreen(
                    viewModel = viewModel,
                    focusResultsSignal = focusResultsSignal,
                    onOpenLiveScanner = { destination = ExamPortalDestination.LIVE_SCANNER },
                    onBack = { destination = ExamPortalDestination.HUB }
                )

                ExamPortalDestination.LIVE_SCANNER -> Unit
            }
        }
    }
}

@Composable
fun ExamPortalHubScreen(
    viewModel: AiExamsViewModel,
    onOpenPaperGenerator: () -> Unit,
    onOpenDateSheetGenerator: () -> Unit = {},
    onOpenPaperChecking: () -> Unit,
    onOpenLiveScanner: () -> Unit = onOpenPaperChecking,
    onBackToDashboard: () -> Unit = {},
) {
    val context = LocalContext.current
    val diagState by viewModel.diagnosticsState.collectAsStateWithLifecycle()
    val genState by viewModel.generatorState.collectAsStateWithLifecycle()
    val checkState by viewModel.checkingState.collectAsStateWithLifecycle()
    var showDiagnosticsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamPortalColors.CanvasWhite)
            .testTag("ai_exams_hub_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                PortalCurvedHeroBanner(
                    title = "Examination Portal",
                    subtitle = "Smart Paper Generation & Checking for a Better Future"
                )
            }

            // Quick status overview strip
            item {
                val activeResult = (checkState.evaluationState as? AiTaskState.Success)?.data
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PortalMetricPill(
                        label = "Questions Ready",
                        value = "${genState.questions.size} (${genState.marksValidation.calculatedTotalMarks}m)",
                        modifier = Modifier.weight(1f)
                    )
                    PortalMetricPill(
                        label = "Scanned Sheets",
                        value = if (checkState.sheetPages.isEmpty()) "None" else "${checkState.sheetPages.size} page(s)",
                        modifier = Modifier.weight(1f)
                    )
                    PortalMetricPill(
                        label = "Last Score",
                        value = activeResult?.let {
                            "${it.totalApprovedMarks.toInt()}/${it.totalMaxMarks.toInt()}"
                        } ?: "Ready",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Card 1: Manual Paper Generator
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ExamPortalOptionCard(
                        title = "Manual Paper Generator",
                        subtitle = "Manual Question Paper Generator • No AI Required",
                        urduTitle = "پیپر جنریٹر (بغیر اے آئی)",
                        description = "Paste complete question banks or import text/CSV files. Automatically detect MCQs, fill-in-the-blanks, true/false, short and long questions, validate marks, and export official A4 PDFs.",
                        highlights = listOf("Bulk Paste & File Import", "Auto Detection", "Marks Validation", "A4 PDF"),
                        primaryIcon = Icons.Default.Description,
                        onClick = onOpenPaperGenerator,
                        testTag = "ai_exams_option_paper_generator"
                    )
                }
            }

            // Card 2: Urdu Date Sheet Generator
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ExamPortalOptionCard(
                        title = "Urdu Date Sheet Generator",
                        subtitle = "RTL A4 Date Sheets • Annual, Mid-Term & Monthly",
                        urduTitle = "اردو ڈیٹ شیٹ جنریٹر",
                        description = "Create official Urdu examination date sheets with automatic Urdu day names, scheduling conflict checks, Nastaleeq & Arabic shaping, session-wise saved records, bulk multi-class PDF export, and direct A4 printing.",
                        highlights = listOf("Urdu RTL", "Conflict Check", "Auto Day Name", "Bulk A4 PDF"),
                        primaryIcon = Icons.Default.CalendarMonth,
                        onClick = onOpenDateSheetGenerator,
                        testTag = "ai_exams_option_date_sheet"
                    )
                }
            }

            // Card 3: Computerized Paper Checking
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ExamPortalOptionCard(
                        title = "Computerized Paper Checking",
                        subtitle = "Handwriting Recognition & Rule-Based Marking",
                        urduTitle = "کمپیوٹرائزڈ پیپر چیکنگ انجن",
                        description = "Live perspective camera scanner, shadow removal & deskew, region-wise handwriting recognition with confidence review, teacher verification, OMR bubbles, and deterministic rule-based result cards.",
                        highlights = listOf("Live Scanner", "HTR + Confidence", "Rule Marking", "Result Sheet"),
                        primaryIcon = Icons.Default.VerifiedUser,
                        onClick = onOpenPaperChecking,
                        testTag = "ai_exams_option_paper_checking"
                    )
                }
            }

            // Quick launch scanner shortcut
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenLiveScanner)
                        .testTag("portal_quick_scanner_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ExamPortalColors.PaleBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = "Open Live Answer Sheet Scanner",
                                tint = ExamPortalColors.RoyalBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quick Launch Answer Sheet Scanner",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ExamPortalColors.DeepNavy
                            )
                            Text(
                                text = "Capture tilted photos, remove shadows & recognize answers immediately",
                                fontSize = 11.5.sp,
                                color = ExamPortalColors.TextMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = ExamPortalColors.RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Card 3: System & Firebase Health Diagnostics
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            viewModel.runDiagnostics(context)
                            showDiagnosticsDialog = true
                        }
                        .testTag("portal_run_diagnostics_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ExamPortalColors.GoldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = ExamPortalColors.GoldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "System & Firebase Diagnostics",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ExamPortalColors.DeepNavy
                            )
                            Text(
                                text = "Verify Firebase Auth, Firestore, HTR Vision & Rule Engine status",
                                fontSize = 11.5.sp,
                                color = ExamPortalColors.TextMuted
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.runDiagnostics(context)
                                showDiagnosticsDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Test", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ExamPortalColors.RoyalBlue)
                        }
                    }
                }
            }
        }
    }

    if (showDiagnosticsDialog) {
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = ExamPortalColors.RoyalBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("Firebase & Engine Diagnostics", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (diagState.isRunning) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Running system verification...", fontSize = 12.sp)
                        }
                    }
                    diagState.items.forEach { item ->
                        DiagnosticStatusRow(item)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.runDiagnostics(context) }) {
                    Text("Re-Run Tests")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiagnosticsDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun PortalMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ExamPortalColors.PureWhite,
        border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = ExamPortalColors.DeepNavy,
                maxLines = 1
            )
            Text(
                text = label,
                fontSize = 10.sp,
                color = ExamPortalColors.TextMuted,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamPortalOptionCard(
    title: String,
    subtitle: String,
    urduTitle: String,
    description: String,
    highlights: List<String>,
    primaryIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ExamPortalColors.PureWhite),
        border = BorderStroke(1.2.dp, ExamPortalColors.SoftBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                        imageVector = primaryIcon,
                        contentDescription = title,
                        tint = ExamPortalColors.PureWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ExamPortalColors.DeepNavy
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = ExamPortalColors.RoyalBlue,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = urduTitle,
                        fontFamily = UrduNastaliqFamily,
                        fontSize = 14.sp,
                        color = ExamPortalColors.GoldAccent
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = ExamPortalColors.PaleBlue,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open $title",
                            tint = ExamPortalColors.RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                color = ExamPortalColors.TextMuted,
                lineHeight = 17.sp
            )

            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                highlights.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ExamPortalColors.PaleBlue,
                        border = BorderStroke(0.8.dp, ExamPortalColors.SoftBlueBorder)
                    ) {
                        Text(
                            text = tag,
                            color = ExamPortalColors.RoyalBlue,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticStatusRow(item: DiagnosticItem) {
    val (statusColor, statusIcon, statusLabel) = when (item.status) {
        DiagnosticStatus.PASSED -> Triple(ExamPortalColors.SuccessGreen, Icons.Default.Check, "Passed")
        DiagnosticStatus.FAILED -> Triple(ExamPortalColors.DangerRed, Icons.Default.Close, "Failed")
        DiagnosticStatus.PENDING -> Triple(ExamPortalColors.WarningAmber, Icons.Default.HourglassEmpty, "Pending")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(13.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.id}. ${item.title}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = ExamPortalColors.DeepNavy
                )
                Text(
                    text = statusLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = statusColor
                )
            }
            if (item.detailMessage.isNotBlank()) {
                Text(
                    text = item.detailMessage,
                    fontSize = 10.5.sp,
                    color = ExamPortalColors.TextMuted
                )
            }
        }
    }
}

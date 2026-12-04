package com.example.ui.screens.admin.aiexams

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.theme.WarningOrange
import com.example.ui.viewmodel.AiExamsViewModel

enum class ExamPortalDestination {
    HUB,
    MANUAL_PAPER_GENERATOR,
    COMPUTERIZED_PAPER_CHECKING,
}

@Composable
fun AiExamsRootScreen(
    viewModel: AiExamsViewModel = viewModel(),
    onBackToDashboard: () -> Unit = {},
) {
    var destination by rememberSaveable { mutableStateOf(ExamPortalDestination.HUB) }

    if (destination != ExamPortalDestination.HUB) {
        BackHandler { destination = ExamPortalDestination.HUB }
    } else {
        BackHandler { onBackToDashboard() }
    }

    when (destination) {
        ExamPortalDestination.HUB -> ExamPortalHubScreen(
            viewModel = viewModel,
            onOpenPaperGenerator = { destination = ExamPortalDestination.MANUAL_PAPER_GENERATOR },
            onOpenPaperChecking = { destination = ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING }
        )

        ExamPortalDestination.MANUAL_PAPER_GENERATOR -> AiPaperGeneratorScreen(
            viewModel = viewModel,
            onBack = { destination = ExamPortalDestination.HUB }
        )

        ExamPortalDestination.COMPUTERIZED_PAPER_CHECKING -> AiPaperCheckingScreen(
            viewModel = viewModel,
            onBack = { destination = ExamPortalDestination.HUB }
        )
    }
}

@Composable
fun ExamPortalHubScreen(
    viewModel: AiExamsViewModel,
    onOpenPaperGenerator: () -> Unit,
    onOpenPaperChecking: () -> Unit,
) {
    val context = LocalContext.current
    val diagState by viewModel.diagnosticsState.collectAsStateWithLifecycle()
    var showDiagnosticsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 860.dp)
            .fillMaxSize()
            .testTag("ai_exams_hub_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Institutional Header
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSemantic.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(DeepNavyBlue, RoyalBlue, PrimaryBlue)))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OfficialInstituteLogo(
                            size = 54.dp,
                            cornerRadius = 12.dp,
                            showBorder = true
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Examination Portal",
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "جامعہ محمدیہ بدریہ • علم • عمل • اصلاح",
                                fontFamily = UrduNastaliqFamily,
                                color = PaleBlue,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Manual Question Paper Generation & Computerized Rule-Based Answer Checking",
                                color = PureWhite.copy(alpha = 0.90f),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }

        // Option 1: Manual Paper Generator
        item {
            ExamPortalOptionCard(
                title = "Manual Paper Generator",
                urduTitle = "پیپر جنریٹر (بغیر اے آئی)",
                description = "Directly paste complete question-paper raw material, select from question bank, assemble by exam pattern, configure marks, arrange questions, and export official PDFs.",
                highlights = listOf("Raw Material Paste", "Question Bank", "Pattern Assembly", "Printable PDF"),
                primaryIcon = Icons.Default.Description,
                onClick = onOpenPaperGenerator,
                testTag = "ai_exams_option_paper_generator"
            )
        }

        // Option 2: Computerized Paper Checking
        item {
            ExamPortalOptionCard(
                title = "Computerized Paper Checking",
                urduTitle = "خودکار امتحانی چیکنگ انجن",
                description = "Camera live document scanning, on-device OCR transcription, QR identification, exact MCQ matching, and keyword-based short/long question scoring with teacher verification.",
                highlights = listOf("Live Scanner & QR", "On-Device OCR", "Rule-Based Marking", "Result Cards"),
                primaryIcon = Icons.Default.FactCheck,
                onClick = onOpenPaperChecking,
                testTag = "ai_exams_option_paper_checking"
            )
        }

        // Option 3: System & Firebase Health Diagnostics
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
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
                            .clip(RoundedCornerShape(10.dp))
                            .background(PaleBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "System & Firebase Diagnostics",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = DeepNavyBlue
                        )
                        Text(
                            text = "Verify Firebase Auth, Token Refresh, Firestore, Storage & Rule Engine status",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.runDiagnostics(context)
                            showDiagnosticsDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Test", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                    Icon(Icons.Default.Security, contentDescription = null, tint = RoyalBlue)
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
                            Text("Running 9-point system verification...", fontSize = 12.sp)
                        }
                    }

                    if (diagState.items.isNotEmpty()) {
                        diagState.items.forEach { item ->
                            DiagnosticStatusRow(item)
                        }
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
private fun ExamPortalOptionCard(
    title: String,
    urduTitle: String,
    description: String,
    highlights: List<String>,
    primaryIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, SkyBlue.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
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
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(BrightBlue, RoyalBlue))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = primaryIcon,
                        contentDescription = title,
                        tint = PureWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    Text(
                        text = urduTitle,
                        fontFamily = UrduNastaliqFamily,
                        fontSize = 14.sp,
                        color = PrimaryBlue
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PaleBlue,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open $title",
                            tint = RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                highlights.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PaleBlue,
                        border = BorderStroke(0.75.dp, SkyBlue.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = tag,
                            color = RoyalBlue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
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
        DiagnosticStatus.PASSED -> Triple(SuccessGreen, Icons.Default.Check, "Passed")
        DiagnosticStatus.FAILED -> Triple(DangerRed, Icons.Default.Close, "Failed")
        DiagnosticStatus.PENDING -> Triple(WarningOrange, Icons.Default.HourglassEmpty, "Pending")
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
                    color = DeepNavyBlue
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
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

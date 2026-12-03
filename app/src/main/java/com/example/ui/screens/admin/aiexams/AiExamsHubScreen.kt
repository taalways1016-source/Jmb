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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.viewmodel.AiExamsViewModel

enum class AiExamsDestination {
    HUB,
    PAPER_GENERATOR,
    PAPER_CHECKING,
}

@Composable
fun AiExamsRootScreen(
    viewModel: AiExamsViewModel = viewModel(),
    onBackToDashboard: () -> Unit = {},
) {
    var destination by rememberSaveable { mutableStateOf(AiExamsDestination.HUB) }

    if (destination != AiExamsDestination.HUB) {
        BackHandler { destination = AiExamsDestination.HUB }
    } else {
        BackHandler { onBackToDashboard() }
    }

    when (destination) {
        AiExamsDestination.HUB -> AiExamsHubScreen(
            onOpenPaperGenerator = { destination = AiExamsDestination.PAPER_GENERATOR },
            onOpenPaperChecking = { destination = AiExamsDestination.PAPER_CHECKING }
        )

        AiExamsDestination.PAPER_GENERATOR -> AiPaperGeneratorScreen(
            viewModel = viewModel,
            onBack = { destination = AiExamsDestination.HUB }
        )

        AiExamsDestination.PAPER_CHECKING -> AiPaperCheckingScreen(
            viewModel = viewModel,
            onBack = { destination = AiExamsDestination.HUB }
        )
    }
}

/**
 * Dedicated AI Exams screen containing ONLY two options:
 * 1. AI Paper Generator
 * 2. AI Paper Checking
 */
@Composable
fun AiExamsHubScreen(
    onOpenPaperGenerator: () -> Unit,
    onOpenPaperChecking: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 860.dp)
            .fillMaxSize()
            .testTag("ai_exams_hub_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSemantic.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(DeepNavyBlue, RoyalBlue, PrimaryBlue)))
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OfficialInstituteLogo(
                            size = 58.dp,
                            cornerRadius = 14.dp,
                            showBorder = true
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "AI Exams Suite",
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "جامعہ محمدیہ بدریہ • علم • عمل • اصلاح",
                                fontFamily = UrduNastaliqFamily,
                                color = PaleBlue,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Bilingual English & Urdu Exam Generation, Paper Checking & Live Document/QR Scanner",
                                color = PureWhite.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            AiExamModuleOptionCard(
                title = "AI Paper Generator",
                urduTitle = "اے آئی پیپر جنریٹر",
                description = "Upload or scan an existing paper as formatting template, enter MCQs, short & long questions, arrange marks, preview, and export official Jamiah PDFs.",
                highlights = listOf("PDF & Camera Template", "English + Urdu Nastaliq", "Auto Marks & PDF Export"),
                primaryIcon = Icons.Default.EditNote,
                secondaryBadgeIcon = Icons.Default.DocumentScanner,
                onClick = onOpenPaperGenerator,
                testTag = "ai_exams_option_paper_generator"
            )
        }

        item {
            AiExamModuleOptionCard(
                title = "AI Paper Checking",
                urduTitle = "اے آئی پیپر چیکنگ",
                description = "Scan or upload student answer sheets with instant QR verification & OCR, review text, compare with teacher answer key, edit/approve marks, and generate Result PDFs.",
                highlights = listOf("Live Scanner & QR Read", "Teacher OCR Review", "Per-Question AI Grading"),
                primaryIcon = Icons.Default.FactCheck,
                secondaryBadgeIcon = Icons.Default.QrCodeScanner,
                onClick = onOpenPaperChecking,
                testTag = "ai_exams_option_paper_checking"
            )
        }
    }
}

@Composable
private fun AiExamModuleOptionCard(
    title: String,
    urduTitle: String,
    description: String,
    highlights: List<String>,
    primaryIcon: ImageVector,
    secondaryBadgeIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, SkyBlue.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(BrightBlue, RoyalBlue))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = primaryIcon,
                        contentDescription = title,
                        tint = PureWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavyBlue
                    )
                    Text(
                        text = urduTitle,
                        fontFamily = UrduNastaliqFamily,
                        fontSize = 15.sp,
                        color = PrimaryBlue
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PaleBlue,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open $title",
                            tint = RoyalBlue
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 19.sp
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = secondaryBadgeIcon,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(16.dp)
                )
                highlights.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PaleBlue,
                        border = BorderStroke(0.75.dp, SkyBlue.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = tag,
                            color = RoyalBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

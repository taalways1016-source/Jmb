package com.example.ui.screens.admin.eidskin

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.EidSkinPortalHelper
import com.example.data.model.EidSkinPortalSummary
import com.example.data.model.EidSkinRecord
import com.example.data.model.EidSkinStudent
import com.example.data.model.EidSkinStudentSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.DarkBlueCard
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkMainText
import com.example.ui.theme.DarkMutedText
import com.example.ui.theme.DarkNavyBackground
import com.example.ui.theme.DarkSecondaryText
import com.example.ui.theme.DarkSurfaceContainerHigh
import com.example.ui.theme.DarkSurfaceContainerHighest
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightMainText
import com.example.ui.theme.LightSecondaryText
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.ImageUtils

@Immutable
data class EidSkinPalette(
    val emeraldDark: Color,
    val emeraldPrimary: Color,
    val emeraldLightContainer: Color,
    val emeraldBorder: Color,
    val goldAccent: Color,
    val goldContainer: Color,
    val creamSurface: Color,
    val cardSurface: Color,
    val titleText: Color,
    val bodyText: Color,
    val mutedText: Color,
)

@Composable
fun rememberEidSkinPalette(): EidSkinPalette {
    val isDark = LocalThemeController.current.isDarkTheme
    return remember(isDark) {
        if (isDark) {
            EidSkinPalette(
                emeraldDark = RoyalBlue,
                emeraldPrimary = BrightBlue,
                emeraldLightContainer = DarkSurfaceContainerHigh,
                emeraldBorder = DarkBorder,
                goldAccent = SkyBlue,
                goldContainer = DarkSurfaceContainerHighest,
                creamSurface = DarkNavyBackground,
                cardSurface = DarkBlueCard,
                titleText = DarkMainText,
                bodyText = DarkSecondaryText,
                mutedText = DarkMutedText,
            )
        } else {
            EidSkinPalette(
                emeraldDark = DeepNavyBlue,
                emeraldPrimary = PrimaryBlue,
                emeraldLightContainer = PaleBlue,
                emeraldBorder = LightBorder,
                goldAccent = BrightBlue,
                goldContainer = PaleBlue,
                creamSurface = PureWhite,
                cardSurface = PureWhite,
                titleText = LightMainText,
                bodyText = LightMainText,
                mutedText = LightSecondaryText,
            )
        }
    }
}

sealed interface EidSkinSubRoute {
    data object Dashboard : EidSkinSubRoute
    data object RegisteredSelect : EidSkinSubRoute
    data class ManualStudentForm(val editingStudentId: String? = null) : EidSkinSubRoute
    data class StudentDetail(val portalStudentId: String) : EidSkinSubRoute
    data class AddOrEditSkin(
        val portalStudentId: String,
        val editingRecordId: String? = null,
    ) : EidSkinSubRoute
    data object CompleteRecords : EidSkinSubRoute
    data object PdfReportPreview : EidSkinSubRoute
}

@Composable
fun EidSkinPortalRootScreen(
    viewModel: AdminViewModel,
    instituteName: String,
    @Suppress("UNUSED_PARAMETER") onBackToAdmin: () -> Unit,
) {
    val palette = rememberEidSkinPalette()

    val mainStudentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val portalStudentsState by viewModel.eidSkinStudentsState.collectAsStateWithLifecycle()
    val skinRecordsState by viewModel.eidSkinRecordsState.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf<EidSkinSubRoute>(EidSkinSubRoute.Dashboard) }
    var previousDetailStudentId by rememberSaveable { mutableStateOf<String?>(null) }

    if (currentRoute !is EidSkinSubRoute.Dashboard) {
        BackHandler {
            currentRoute = when (val route = currentRoute) {
                is EidSkinSubRoute.AddOrEditSkin -> EidSkinSubRoute.StudentDetail(route.portalStudentId)
                is EidSkinSubRoute.ManualStudentForm -> {
                    val backId = route.editingStudentId
                    if (backId != null) EidSkinSubRoute.StudentDetail(backId) else EidSkinSubRoute.Dashboard
                }
                else -> EidSkinSubRoute.Dashboard
            }
        }
    }

    val mainStudents = (mainStudentsState as? UiState.Success)?.data.orEmpty()
    val portalStudents = (portalStudentsState as? UiState.Success)?.data.orEmpty()
    val skinRecords = (skinRecordsState as? UiState.Success)?.data.orEmpty()

    val mainStudentsById = remember(mainStudents) { mainStudents.associateBy { it.id } }
    val summary = remember(portalStudents, skinRecords, mainStudentsById) {
        EidSkinPortalHelper.computePortalSummary(
            portalStudents = portalStudents,
            skinRecords = skinRecords,
            mainStudentsById = mainStudentsById,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.creamSurface),
        contentAlignment = Alignment.TopCenter
    ) {
        when {
            portalStudentsState is UiState.Loading || skinRecordsState is UiState.Loading -> {
                LoadingCard("Loading عید کی کھالوں کا حساب...")
            }
            portalStudentsState is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ErrorNoticeCard((portalStudentsState as UiState.Error).message)
                }
            }
            skinRecordsState is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ErrorNoticeCard((skinRecordsState as UiState.Error).message)
                }
            }
            else -> {
                when (val route = currentRoute) {
                    is EidSkinSubRoute.Dashboard -> {
                        EidSkinDashboardScreen(
                            instituteName = instituteName,
                            summary = summary,
                            palette = palette,
                            onOpenRegisteredSelection = {
                                currentRoute = EidSkinSubRoute.RegisteredSelect
                            },
                            onOpenManualAdd = {
                                currentRoute = EidSkinSubRoute.ManualStudentForm(null)
                            },
                            onOpenCompleteRecords = {
                                currentRoute = EidSkinSubRoute.CompleteRecords
                            },
                            onOpenPdfPreview = {
                                currentRoute = EidSkinSubRoute.PdfReportPreview
                            },
                            onOpenStudentDetail = { studentId ->
                                previousDetailStudentId = studentId
                                currentRoute = EidSkinSubRoute.StudentDetail(studentId)
                            },
                            onQuickAddSkin = { studentId ->
                                previousDetailStudentId = studentId
                                currentRoute = EidSkinSubRoute.AddOrEditSkin(studentId, null)
                            },
                            onRefresh = { viewModel.refreshAllData() },
                        )
                    }
                    is EidSkinSubRoute.RegisteredSelect -> {
                        EidSkinRegisteredSelectScreen(
                            viewModel = viewModel,
                            mainStudents = mainStudents,
                            enrolledPortalStudents = portalStudents,
                            palette = palette,
                            onBack = { currentRoute = EidSkinSubRoute.Dashboard },
                        )
                    }
                    is EidSkinSubRoute.ManualStudentForm -> {
                        val editingStudent = route.editingStudentId?.let { id ->
                            portalStudents.find { it.id == id }
                        }
                        EidSkinManualStudentFormScreen(
                            viewModel = viewModel,
                            editingStudent = editingStudent,
                            existingPortalStudents = portalStudents,
                            palette = palette,
                            onSaved = { savedDocId ->
                                currentRoute = EidSkinSubRoute.StudentDetail(savedDocId)
                            },
                            onBack = {
                                currentRoute = if (editingStudent != null) {
                                    EidSkinSubRoute.StudentDetail(editingStudent.id)
                                } else {
                                    EidSkinSubRoute.Dashboard
                                }
                            },
                        )
                    }
                    is EidSkinSubRoute.StudentDetail -> {
                        val stuSummary = summary.studentSummaries.find {
                            it.student.id == route.portalStudentId
                        }
                        if (stuSummary == null) {
                            EidSkinDashboardScreen(
                                instituteName = instituteName,
                                summary = summary,
                                palette = palette,
                                onOpenRegisteredSelection = { currentRoute = EidSkinSubRoute.RegisteredSelect },
                                onOpenManualAdd = { currentRoute = EidSkinSubRoute.ManualStudentForm(null) },
                                onOpenCompleteRecords = { currentRoute = EidSkinSubRoute.CompleteRecords },
                                onOpenPdfPreview = { currentRoute = EidSkinSubRoute.PdfReportPreview },
                                onOpenStudentDetail = { currentRoute = EidSkinSubRoute.StudentDetail(it) },
                                onQuickAddSkin = { currentRoute = EidSkinSubRoute.AddOrEditSkin(it, null) },
                                onRefresh = { viewModel.refreshAllData() },
                            )
                        } else {
                            EidSkinStudentDetailScreen(
                                viewModel = viewModel,
                                studentSummary = stuSummary,
                                palette = palette,
                                onBack = { currentRoute = EidSkinSubRoute.Dashboard },
                                onAddSkin = {
                                    currentRoute = EidSkinSubRoute.AddOrEditSkin(stuSummary.student.id, null)
                                },
                                onEditSkin = { rec ->
                                    currentRoute = EidSkinSubRoute.AddOrEditSkin(stuSummary.student.id, rec.id)
                                },
                                onEditManualStudent = {
                                    currentRoute = EidSkinSubRoute.ManualStudentForm(stuSummary.student.id)
                                },
                            )
                        }
                    }
                    is EidSkinSubRoute.AddOrEditSkin -> {
                        val stuSummary = summary.studentSummaries.find {
                            it.student.id == route.portalStudentId
                        }
                        val editingRecord = route.editingRecordId?.let { recId ->
                            skinRecords.find { it.id == recId }
                        }
                        if (stuSummary == null) {
                            currentRoute = EidSkinSubRoute.Dashboard
                        } else {
                            EidSkinAddOrEditSkinScreen(
                                viewModel = viewModel,
                                portalStudent = stuSummary.student,
                                existingRecord = editingRecord,
                                palette = palette,
                                onBack = {
                                    currentRoute = EidSkinSubRoute.StudentDetail(stuSummary.student.id)
                                },
                            )
                        }
                    }
                    is EidSkinSubRoute.CompleteRecords -> {
                        EidSkinCompleteRecordsScreen(
                            viewModel = viewModel,
                            summary = summary,
                            palette = palette,
                            onBack = { currentRoute = EidSkinSubRoute.Dashboard },
                            onOpenStudentDetail = { currentRoute = EidSkinSubRoute.StudentDetail(it) },
                            onEditSkin = { stuId, recId ->
                                currentRoute = EidSkinSubRoute.AddOrEditSkin(stuId, recId)
                            },
                            onOpenPdfPreview = { currentRoute = EidSkinSubRoute.PdfReportPreview },
                        )
                    }
                    is EidSkinSubRoute.PdfReportPreview -> {
                        EidSkinPdfReportPreviewScreen(
                            instituteName = instituteName,
                            summary = summary,
                            palette = palette,
                            onBack = { currentRoute = EidSkinSubRoute.Dashboard },
                            onRefreshData = { viewModel.refreshAllData() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EidSkinDashboardScreen(
    instituteName: String,
    summary: EidSkinPortalSummary,
    palette: EidSkinPalette,
    onOpenRegisteredSelection: () -> Unit,
    onOpenManualAdd: () -> Unit,
    onOpenCompleteRecords: () -> Unit,
    onOpenPdfPreview: () -> Unit,
    onOpenStudentDetail: (String) -> Unit,
    onQuickAddSkin: (String) -> Unit,
    onRefresh: () -> Unit = {},
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterSource by remember { mutableStateOf("ALL") } // ALL | REGISTERED | MANUAL

    val filteredStudents = remember(summary.studentSummaries, searchQuery, filterSource) {
        val q = searchQuery.trim().lowercase()
        summary.studentSummaries.filter { s ->
            val matchesSource = when (filterSource) {
                "REGISTERED" -> s.student.isRegisteredSource
                "MANUAL" -> !s.student.isRegisteredSource
                else -> true
            }
            val matchesQuery = q.isBlank() ||
                s.student.name.lowercase().contains(q) ||
                s.student.rollNumber.lowercase().contains(q) ||
                s.student.className.lowercase().contains(q)
            matchesSource && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .testTag("eid_skin_dashboard_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.2.dp, SkyBlue.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(DeepNavyBlue, RoyalBlue, PrimaryBlue)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = PureWhite.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = PaleBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Admin Only • Isolated Portal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = onRefresh,
                                    modifier = Modifier.testTag("eid_dashboard_refresh_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh Eid Skin Portal",
                                        tint = PureWhite
                                    )
                                }
                                OfficialInstituteLogo(size = 48.dp, cornerRadius = 12.dp)
                            }
                        }

                        Text(
                            text = "عید کی کھالوں کا حساب",
                            fontFamily = UrduNastaliqFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Eid Skin Collection Portal • ${instituteName.ifBlank { "Jamiah Muhammadia Badaria" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaleBlue
                        )
                    }
                }
            }
        }

        // 4 KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EidSkinStatCard(
                        title = "Total Collected Skins",
                        urduTitle = "کل جمع شدہ کھالیں",
                        value = "${summary.totalCollectedSkins}",
                        icon = Icons.Default.Image,
                        palette = palette,
                        highlightGold = true,
                        modifier = Modifier.weight(1f).testTag("eid_kpi_total_skins")
                    )
                    EidSkinStatCard(
                        title = "Total Portal Students",
                        urduTitle = "کل شامل طلباء",
                        value = "${summary.totalStudents}",
                        icon = Icons.Default.Groups,
                        palette = palette,
                        modifier = Modifier.weight(1f).testTag("eid_kpi_total_students")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EidSkinStatCard(
                        title = "Registered Added",
                        urduTitle = "رجسٹرڈ طلباء",
                        value = "${summary.registeredStudentsCount}",
                        icon = Icons.Default.HowToReg,
                        palette = palette,
                        modifier = Modifier.weight(1f).testTag("eid_kpi_registered_count")
                    )
                    EidSkinStatCard(
                        title = "Manual Added",
                        urduTitle = "دستی شامل طلباء",
                        value = "${summary.manualStudentsCount}",
                        icon = Icons.Default.PersonAdd,
                        palette = palette,
                        modifier = Modifier.weight(1f).testTag("eid_kpi_manual_count")
                    )
                }
            }
        }

        // Class-wise & Skin-wise Breakdown Totals
        if (summary.classWiseTotals.isNotEmpty() || summary.skinWiseBreakdown.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("eid_breakdown_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardSurface),
                    border = BorderStroke(1.dp, palette.emeraldBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (summary.skinWiseBreakdown.isNotEmpty()) {
                            Text(
                                text = "Skin-Wise Breakdown • کھالوں کی اقسام",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.titleText,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                summary.skinWiseBreakdown.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.emeraldLightContainer,
                                        border = BorderStroke(1.dp, palette.emeraldBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.skinName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.titleText,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.emeraldPrimary
                                            ) {
                                                Text(
                                                    text = "${item.totalQuantity}",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (summary.classWiseTotals.isNotEmpty()) {
                            Text(
                                text = "Class-Wise Totals • کلاس وار حساب",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.titleText,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                summary.classWiseTotals.forEach { cls ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.creamSurface,
                                        border = BorderStroke(1.dp, palette.emeraldPrimary.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = cls.className,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.mutedText,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "${cls.totalSkins} Skins",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.emeraldPrimary,
                                                fontWeight = FontWeight.Bold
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

        // Quick Actions Panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = palette.cardSurface),
                border = BorderStroke(1.dp, palette.emeraldBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Portal Management & Reports",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.titleText,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenRegisteredSelection,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("eid_skin_open_registered_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.emeraldPrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Registered", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = onOpenManualAdd,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("eid_skin_open_manual_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.emeraldDark,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Manual", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenCompleteRecords,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("eid_skin_open_records_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, palette.emeraldPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.emeraldPrimary)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Complete Collection Records (${summary.totalCollectedSkins})")
                    }

                    Button(
                        onClick = onOpenPdfPreview,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("eid_skin_open_pdf_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalBlue,
                            contentColor = PureWhite
                        )
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Generate Complete PDF Report",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }

        // Student-wise Collection Stats Header + Search + Source Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Student-Wise Statistics",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.titleText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "طلباء وار حساب",
                        fontFamily = UrduNastaliqFamily,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.emeraldPrimary
                    )
                }

                EidSkinSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search enrolled students by name or roll...",
                    palette = palette,
                    testTag = "eid_dashboard_search_input"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All (${summary.totalStudents})",
                        "REGISTERED" to "Registered (${summary.registeredStudentsCount})",
                        "MANUAL" to "Manual (${summary.manualStudentsCount})"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filterSource == key,
                            onClick = { filterSource = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.emeraldPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        if (filteredStudents.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (summary.totalStudents == 0) {
                        "No Students in Eid Skin Portal Yet"
                    } else {
                        "No Matching Students"
                    },
                    subtitle = if (summary.totalStudents == 0) {
                        "Select registered students from Jamiah or add students manually above to start tracking Eid skin collections."
                    } else {
                        "Try clearing the search query or changing the source filter."
                    },
                    icon = Icons.Default.Groups
                )
            }
        } else {
            items(filteredStudents, key = { it.student.id }) { stuSum ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenStudentDetail(stuSum.student.id) }
                        .testTag("eid_student_card_${stuSum.student.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardSurface),
                    border = BorderStroke(1.dp, palette.emeraldBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EidSkinStudentPhotoThumb(
                            name = stuSum.student.name,
                            photoBase64 = stuSum.resolvedPhotoBase64,
                            photoUrl = stuSum.resolvedPhotoUrl,
                            palette = palette,
                            size = 54.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stuSum.student.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.titleText,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(
                                    text = if (stuSum.student.isRegisteredSource) "Registered" else "Manual",
                                    containerColor = palette.emeraldLightContainer,
                                    contentColor = if (stuSum.student.isRegisteredSource) {
                                        palette.emeraldPrimary
                                    } else {
                                        palette.titleText
                                    }
                                )
                                if (stuSum.student.rollNumber.isNotBlank()) {
                                    Text(
                                        text = "Roll ${stuSum.student.rollNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.mutedText
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                color = palette.emeraldPrimary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${stuSum.skinCount} Skins",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "+ Add Skin",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.emeraldPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onQuickAddSkin(stuSum.student.id) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("eid_quick_add_skin_${stuSum.student.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EidSkinCompleteRecordsScreen(
    viewModel: AdminViewModel,
    summary: EidSkinPortalSummary,
    palette: EidSkinPalette,
    onBack: () -> Unit,
    onOpenStudentDetail: (String) -> Unit,
    onEditSkin: (String, String) -> Unit,
    onOpenPdfPreview: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL | WITH_SKINS | ZERO_SKINS
    var pendingDeleteRecord by remember { mutableStateOf<EidSkinRecord?>(null) }
    var previewPhotoBase64 by remember { mutableStateOf<String?>(null) }

    val filteredSummaries = remember(summary.studentSummaries, searchQuery, filterMode) {
        val q = searchQuery.trim().lowercase()
        summary.studentSummaries.mapNotNull { stuSum ->
            val modeOk = when (filterMode) {
                "WITH_SKINS" -> stuSum.skinCount > 0
                "ZERO_SKINS" -> stuSum.skinCount == 0
                else -> true
            }
            if (!modeOk) return@mapNotNull null
            if (q.isBlank()) {
                stuSum
            } else {
                val studentMatches = stuSum.student.name.lowercase().contains(q)
                val matchingRecords = stuSum.records.filter {
                    it.skinName.lowercase().contains(q)
                }
                when {
                    studentMatches -> stuSum
                    matchingRecords.isNotEmpty() -> stuSum.copy(records = matchingRecords)
                    else -> null
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .testTag("eid_complete_records_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EidSkinSubHeaderBar(
                title = "Complete Collection Records",
                urduSubtitle = "مکمل کھالوں کا ریکارڈ • ${summary.totalCollectedSkins} Skins",
                palette = palette,
                onBack = onBack,
                trailingContent = {
                    IconButton(
                        onClick = onOpenPdfPreview,
                        modifier = Modifier.testTag("eid_records_pdf_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "PDF Report Preview",
                            tint = palette.emeraldPrimary
                        )
                    }
                }
            )
        }

        item {
            EidSkinSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search student name or skin name...",
                palette = palette,
                testTag = "eid_records_search_input"
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "All Students (${summary.totalStudents})",
                    "WITH_SKINS" to "With Skins",
                    "ZERO_SKINS" to "Zero Skins"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filterMode == key,
                        onClick = { filterMode = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.emeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (filteredSummaries.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Collection Records Found",
                    subtitle = "No students or skin entries match your current filter.",
                    icon = Icons.AutoMirrored.Filled.FormatListBulleted
                )
            }
        } else {
            items(filteredSummaries, key = { it.student.id }) { stuSum ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardSurface),
                    border = BorderStroke(1.dp, palette.emeraldBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenStudentDetail(stuSum.student.id) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EidSkinStudentPhotoThumb(
                                name = stuSum.student.name,
                                photoBase64 = stuSum.resolvedPhotoBase64,
                                photoUrl = stuSum.resolvedPhotoUrl,
                                palette = palette,
                                size = 44.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stuSum.student.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.titleText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (stuSum.student.isRegisteredSource) "Registered Student" else "Manual Student",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText
                                )
                            }
                            StatusPill(
                                text = "${stuSum.skinCount} Skins",
                                containerColor = palette.emeraldLightContainer,
                                contentColor = palette.emeraldPrimary
                            )
                        }

                        if (stuSum.records.isEmpty()) {
                            Text(
                                text = "No skins added under this student yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText
                            )
                        } else {
                            stuSum.records.forEachIndexed { idx, rec ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.creamSurface,
                                    border = BorderStroke(1.dp, palette.emeraldBorder.copy(alpha = 0.7f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (rec.photoBase64.isNotBlank()) {
                                            EidSkinThumbnail(
                                                photoBase64 = rec.photoBase64,
                                                palette = palette,
                                                size = 54.dp,
                                                onClick = { previewPhotoBase64 = rec.photoBase64 }
                                            )
                                            Spacer(Modifier.width(10.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "#${idx + 1} • ${rec.skinName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = palette.titleText,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (rec.photoBase64.isNotBlank()) {
                                                Text(
                                                    text = "Photo attached (tap to zoom)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.mutedText
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onEditSkin(stuSum.student.id, rec.id) },
                                            modifier = Modifier.testTag("eid_records_edit_${rec.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit skin", tint = palette.emeraldPrimary)
                                        }
                                        IconButton(
                                            onClick = { pendingDeleteRecord = rec },
                                            modifier = Modifier.testTag("eid_records_delete_${rec.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete skin", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRecord = null },
            title = { Text("Delete Skin Record?") },
            text = { Text("Remove \"${rec.skinName}\" from ${rec.studentName}'s collection?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteEidSkinRecord(rec)
                        pendingDeleteRecord = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRecord = null }) { Text("Cancel") }
            }
        )
    }

    previewPhotoBase64?.let { b64 ->
        EidSkinPhotoLightboxDialog(photoBase64 = b64, onDismiss = { previewPhotoBase64 = null })
    }
}

@Composable
fun EidSkinSubHeaderBar(
    title: String,
    urduSubtitle: String,
    palette: EidSkinPalette,
    onBack: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.emeraldBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("eid_subscreen_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.emeraldPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.titleText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = urduSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.emeraldPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailingContent?.invoke()
        }
    }
}

@Composable
fun EidSkinStatCard(
    title: String,
    urduTitle: String,
    value: String,
    icon: ImageVector,
    palette: EidSkinPalette,
    highlightGold: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlightGold) palette.goldContainer else palette.cardSurface
        ),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (highlightGold) palette.goldAccent else palette.emeraldBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.emeraldPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = palette.emeraldPrimary, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = urduTitle,
                    fontFamily = UrduNastaliqFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.emeraldPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = palette.titleText,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EidSkinSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    palette: EidSkinPalette,
    testTag: String,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder, color = palette.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = palette.emeraldPrimary) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = "Clear search", tint = palette.mutedText)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.cardSurface,
            unfocusedContainerColor = palette.cardSurface,
            focusedBorderColor = palette.emeraldPrimary,
            unfocusedBorderColor = palette.emeraldBorder,
            focusedTextColor = palette.titleText,
            unfocusedTextColor = palette.titleText
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun EidSkinStudentPhotoThumb(
    name: String,
    photoBase64: String,
    photoUrl: String,
    palette: EidSkinPalette,
    size: Dp = 58.dp,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(photoBase64) { ImageUtils.decodeBase64Scaled(photoBase64, maxDim = 220) }
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "J" }
    }

    Box(
        modifier = modifier
            .size(width = size, height = size * 1.15f)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.emeraldLightContainer)
            .border(1.5.dp, palette.goldAccent, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        when {
            bitmap != null -> {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "$name photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            photoUrl.isNotBlank() -> {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$name photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            else -> {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.emeraldDark,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EidSkinThumbnail(
    photoBase64: String,
    palette: EidSkinPalette,
    size: Dp = 64.dp,
    onClick: (() -> Unit)? = null,
) {
    val bitmap: Bitmap? = remember(photoBase64) {
        if (photoBase64.isNotBlank()) ImageUtils.decodeBase64Scaled(photoBase64, maxDim = 260) else null
    }
    if (bitmap == null) return
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.emeraldLightContainer)
            .border(1.dp, palette.goldAccent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Skin photo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun EidSkinPhotoLightboxDialog(
    photoBase64: String,
    onDismiss: () -> Unit,
) {
    val bitmap = remember(photoBase64) { ImageUtils.decodeBase64Scaled(photoBase64, maxDim = 900) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        text = {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Enlarged photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text("Image unavailable.")
            }
        }
    )
}

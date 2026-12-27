package com.example.ui.screens.publicportal

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.InstituteSettings
import com.example.data.model.PublicExam
import com.example.data.model.PublicResult
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.components.OfficialUrduResultCard
import com.example.ui.components.RotatingOfficialLogoLoader
import com.example.ui.components.SectionCard
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.UrduResultCardData
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.viewmodel.PublicPortalUiState
import com.example.util.MarksheetPdfData
import com.example.util.PdfExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicResultPortalScreen(
    settings: InstituteSettings,
    @Suppress("UNUSED_PARAMETER") exams: List<PublicExam>,
    uiState: PublicPortalUiState,
    @Suppress("UNUSED_PARAMETER") onSelectExam: (String) -> Unit,
    onRollQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pdfClickLock = remember { AtomicBoolean(false) }
    var isDownloadingPdf by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OfficialInstituteLogo(
                            size = 34.dp,
                            cornerRadius = 9.dp,
                            modifier = Modifier.testTag("public_portal_topbar_logo")
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "جامعہ محمدیہ بدریہ – آن لائن رزلٹ",
                                fontFamily = UrduNastaliqFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("public_portal_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (uiState.rollNumberQuery.isNotBlank()) onSearch()
                            else android.widget.Toast.makeText(context, "Portal refreshed.", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("public_portal_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh result portal"
                        )
                    }
                    ThemeToggleIconButton(testTag = "public_portal_theme_toggle_button")
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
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
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!settings.isResultPortalOpen) {
                    SectionCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockClock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "آن لائن رزلٹ پورٹل فی الحال بند ہے",
                                fontFamily = UrduNastaliqFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = settings.portalClosedMessage.ifBlank {
                                    "The Online Result Portal is currently closed by the administration."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    SectionCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            OfficialInstituteLogo(size = 64.dp, cornerRadius = 16.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "جامعہ محمدیہ بدریہ – آن لائن رزلٹ",
                                fontFamily = UrduNastaliqFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("public_portal_heading")
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "اپنا رول نمبر درج کر کے نتیجہ کارڈ دیکھیں",
                                fontFamily = UrduNastaliqFamily,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))

                            // Strictly ONE input field (Roll Number only) and ONE Submit button
                            OutlinedTextField(
                                value = uiState.rollNumberQuery,
                                onValueChange = onRollQueryChange,
                                label = {
                                    Text(
                                        text = "رول نمبر / Roll Number",
                                        fontFamily = UrduNastaliqFamily
                                    )
                                },
                                placeholder = { Text("12345 / JMB-1001") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("public_roll_number_input")
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = onSearch,
                                enabled = !uiState.isSearching,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("public_search_result_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (uiState.isSearching) {
                                    RotatingOfficialLogoLoader(size = 22.dp, testTag = "public_search_rotating_logo")
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = "نتیجہ دیکھیں",
                                    fontFamily = UrduNastaliqFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (uiState.errorMessage != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Box(modifier = Modifier.testTag("public_portal_error_card")) {
                                ErrorNoticeCard(message = uiState.errorMessage)
                            }
                        }
                    }

                    val result = uiState.result
                    if (result != null) {
                        PublicResultCardSection(
                            instituteName = settings.instituteName.ifBlank { "جامعہ محمدیہ بدریہ" },
                            result = result,
                            isDownloadingPdf = isDownloadingPdf,
                            onDownloadPdf = {
                                if (!pdfClickLock.compareAndSet(false, true)) return@PublicResultCardSection
                                isDownloadingPdf = true
                                scope.launch {
                                    try {
                                        val exportResult = withContext(Dispatchers.IO) {
                                            PdfExportHelper.generateAndShareMarksheet(
                                                context,
                                                MarksheetPdfData(
                                                    instituteName = settings.instituteName.ifBlank { "جامعہ محمدیہ بدریہ" },
                                                    examName = result.examName,
                                                    academicYear = result.academicYear,
                                                    studentName = result.studentName,
                                                    fatherName = result.fatherName,
                                                    rollNumber = result.rollNumber,
                                                    className = result.className,
                                                    subjectMarks = result.subjectMarks,
                                                    totalMarks = result.totalMarks,
                                                    obtainedMarks = result.obtainedMarks,
                                                    percentage = result.percentage,
                                                    grade = result.grade,
                                                    passFailStatus = result.passFailStatus,
                                                    urduDivision = result.urduDivision,
                                                    district = result.district,
                                                    sessionName = result.sessionName,
                                                )
                                            )
                                        }
                                        exportResult.onFailure {
                                            Toast.makeText(
                                                context,
                                                "PDF export failed: ${it.localizedMessage}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    } finally {
                                        isDownloadingPdf = false
                                        pdfClickLock.set(false)
                                    }
                                }
                            }
                        )
                    }
                }
            }
            if (uiState.isSearching) {
                com.example.ui.components.SubtleSyncProgressBar(
                    visible = true,
                    modifier = Modifier.align(Alignment.TopCenter),
                    testTag = "public_portal_loading_overlay"
                )
            }
        }
    }
}

@Composable
fun PublicResultCardSection(
    instituteName: String,
    result: PublicResult,
    isDownloadingPdf: Boolean = false,
    onDownloadPdf: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OfficialUrduResultCard(
            data = UrduResultCardData(
                instituteName = instituteName,
                examName = result.examName,
                sessionName = result.sessionName,
                academicYear = result.academicYear,
                studentName = result.studentName,
                fatherName = result.fatherName,
                rollNumber = result.rollNumber,
                className = result.className,
                district = result.district,
                subjectMarks = result.subjectMarks,
                totalMarks = result.totalMarks,
                obtainedMarks = result.obtainedMarks,
                percentage = result.percentage,
                grade = result.grade,
                urduDivision = result.urduDivision,
                passFailStatus = result.passFailStatus,
            )
        )

        Button(
            onClick = onDownloadPdf,
            enabled = !isDownloadingPdf,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("public_download_pdf_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isDownloadingPdf) "PDF تیار ہو رہا ہے..." else "نتیجہ کارڈ ڈاؤن لوڈ کریں (PDF)",
                fontFamily = UrduNastaliqFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

package com.example.ui.screens.student

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.AuthManager
import com.example.data.model.Announcement
import com.example.data.model.AttendanceAnalyticsEngine
import com.example.data.model.AttendanceFilter
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.data.model.InstituteSettings
import com.example.data.model.Student
import com.example.ui.components.AttendanceOverviewChartCard
import com.example.ui.components.DrawerBrandHeader
import com.example.ui.components.DrawerSectionLabel
import com.example.ui.components.DrawerThemeToggleRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.GlobalLogoLoadingOverlay
import com.example.ui.components.InstituteHeroBanner
import com.example.ui.components.LoadingCard
import com.example.ui.components.MonthlyAttendanceCalendarCard
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.components.OfficialUrduResultCard
import com.example.ui.components.OutlineBlueButton
import com.example.ui.components.PrimaryBlueButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.components.SubjectPerformanceCard
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.UrduResultCardData
import com.example.ui.components.formatAmount
import com.example.ui.components.studentAttendanceAnalyticsItems
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.WarningOrange
import com.example.ui.viewmodel.StudentPortalViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.MarksheetPdfData
import com.example.util.PdfExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPortalScreen(
    initialStudent: Student,
    viewModel: StudentPortalViewModel,
    onOpenPublicPortal: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val profileState by viewModel.studentProfile.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val feesState by viewModel.feesState.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val settingsState by viewModel.portalSettingsState.collectAsStateWithLifecycle()
    val easyPaisaSettingsState by viewModel.easyPaisaSettingsState.collectAsStateWithLifecycle()
    val paymentSubmissionsState by viewModel.paymentSubmissionsState.collectAsStateWithLifecycle()
    val actionFeedback by viewModel.actionFeedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionFeedback.message) {
        val msg = actionFeedback.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val student = (profileState as? UiState.Success)?.data ?: initialStudent
    val settings = (settingsState as? UiState.Success)?.data ?: InstituteSettings()
    val instituteName = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria" }
    val announcementCount = (announcementsState as? UiState.Success)?.data?.size ?: 0

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    val tabs = listOf(
        "Dashboard" to Icons.Outlined.Dashboard,
        "Attendance" to Icons.Outlined.EventAvailable,
        "Fees" to Icons.Outlined.AccountBalanceWallet,
        "Results" to Icons.Outlined.Assessment,
    )

    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurface
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.safeDrawing
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp)
                ) {
                    DrawerBrandHeader(
                        title = student.name,
                        subtitle = "${student.rollNumber} • ${student.className} • $instituteName",
                        roleBadge = "Student Portal",
                        trailingAvatar = {
                            StudentAvatar(
                                name = student.name,
                                photoBase64 = student.photoBase64,
                                photoUrl = student.photoUrl,
                                size = 50.dp
                            )
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    DrawerSectionLabel("Student Modules")
                    tabs.forEachIndexed { idx, (label, icon) ->
                        val isSelected = selectedTab == idx
                        NavigationDrawerItem(
                            label = { Text(label, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium) },
                            selected = isSelected,
                            onClick = {
                                selectedTab = idx
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp)) },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("student_drawer_tab_$idx")
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("Public Result Portal", fontWeight = FontWeight.Medium) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenPublicPortal()
                        },
                        icon = { Icon(Icons.Default.Public, contentDescription = null) },
                        colors = drawerItemColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("student_drawer_public_portal")
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = BlueSemantic.divider
                    )
                    DrawerSectionLabel("Appearance & Account")
                    DrawerThemeToggleRow()
                    Spacer(Modifier.height(4.dp))
                    NavigationDrawerItem(
                        label = {
                            Text(
                                "Sign Out",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            AuthManager.signOut(credentialManager, scope)
                        },
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("student_drawer_sign_out")
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StudentAvatar(
                                        name = student.name,
                                        photoBase64 = student.photoBase64,
                                        photoUrl = student.photoUrl,
                                        size = 36.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = student.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${student.rollNumber} • ${student.className}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("student_hamburger_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Open navigation menu"
                                    )
                                }
                            },
                            actions = {
                                BadgedBox(
                                    badge = {
                                        if (announcementCount > 0) {
                                            Badge(containerColor = MaterialTheme.colorScheme.error) {
                                                Text("$announcementCount")
                                            }
                                        }
                                    },
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = "Institute Notices",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                ThemeToggleIconButton(testTag = "student_theme_toggle_button")
                                OfficialInstituteLogo(
                                    size = 32.dp,
                                    cornerRadius = 8.dp,
                                    modifier = Modifier.testTag("student_topbar_logo")
                                )
                                IconButton(
                                    onClick = { AuthManager.signOut(credentialManager, scope) },
                                    modifier = Modifier.testTag("student_sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "Sign out"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                        HorizontalDivider(color = BlueSemantic.divider)
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            HorizontalDivider(color = BlueSemantic.divider)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.navigationBarsPadding()
                            ) {
                                tabs.forEachIndexed { idx, (label, icon) ->
                                    NavigationBarItem(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        icon = {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        },
                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("student_bottom_nav_$idx"),
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            ) { padding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = BlueSemantic.navySidebar,
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            tabs.forEachIndexed { idx, (label, icon) ->
                                NavigationRailItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("student_rail_nav_$idx"),
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = Color.White,
                                        indicatorColor = PrimaryBlue,
                                        unselectedIconColor = PaleBlue.copy(alpha = 0.72f),
                                        unselectedTextColor = PaleBlue.copy(alpha = 0.72f)
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        when (selectedTab) {
                            0 -> StudentOverviewTab(
                                instituteName = instituteName,
                                academicYearSetting = settings.academicYear,
                                student = student,
                                attendanceState = attendanceState,
                                feesState = feesState,
                                resultsState = resultsState,
                                announcementsState = announcementsState,
                                onNavigateTab = { selectedTab = it },
                                onOpenPublicPortal = onOpenPublicPortal
                            )
                            1 -> StudentAttendanceTab(
                                student = student,
                                academicYearSetting = settings.academicYear,
                                attendanceState = attendanceState
                            )
                            2 -> StudentFeesAndEasyPaisaTab(
                                instituteName = instituteName,
                                feesState = feesState,
                                easyPaisaSettingsState = easyPaisaSettingsState,
                                paymentSubmissionsState = paymentSubmissionsState,
                                onSubmitEasyPaisa = viewModel::submitEasyPaisaPayment
                            )
                            3 -> {
                                val pdfClickLock = remember { AtomicBoolean(false) }
                                var isDownloadingPdf by remember { mutableStateOf(false) }
                                StudentResultsTab(
                                    instituteName = instituteName,
                                    resultsState = resultsState,
                                    isDownloadingPdf = isDownloadingPdf,
                                    onDownloadMarksheet = { res ->
                                        if (!pdfClickLock.compareAndSet(false, true)) return@StudentResultsTab
                                        isDownloadingPdf = true
                                        scope.launch {
                                            try {
                                                val exportResult = withContext(Dispatchers.IO) {
                                                    PdfExportHelper.generateAndShareMarksheet(
                                                        context,
                                                        MarksheetPdfData(
                                                            instituteName = instituteName,
                                                            examName = res.examName,
                                                            academicYear = res.academicYear,
                                                            studentName = res.studentName,
                                                            fatherName = res.fatherName,
                                                            rollNumber = res.rollNumber,
                                                            className = res.className,
                                                            subjectMarks = res.subjectMarks,
                                                            totalMarks = res.totalMarks,
                                                            obtainedMarks = res.obtainedMarks,
                                                            percentage = res.percentage,
                                                            grade = res.grade,
                                                            passFailStatus = res.passFailStatus,
                                                            urduDivision = res.urduDivision,
                                                            district = res.district,
                                                            sessionName = res.sessionName,
                                                        )
                                                    )
                                                }
                                                exportResult.onFailure {
                                                    Toast.makeText(context, "PDF error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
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
                }
            }
            GlobalLogoLoadingOverlay(
                visible = actionFeedback.isBusy,
                message = "Submitting EasyPaisa payment...",
                testTag = "student_global_loading_overlay"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentOverviewTab(
    instituteName: String,
    academicYearSetting: String,
    student: Student,
    attendanceState: UiState<List<AttendanceRecord>>,
    feesState: UiState<List<FeeRecord>>,
    resultsState: UiState<List<ExamResult>>,
    announcementsState: UiState<List<Announcement>>,
    onNavigateTab: (Int) -> Unit,
    onOpenPublicPortal: () -> Unit,
) {
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val fees = (feesState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()

    val studentAnalytics = remember(student, attendance, academicYearSetting) {
        AttendanceAnalyticsEngine.computeStudentAnalytics(
            student = student,
            rawRecords = attendance,
            filter = AttendanceFilter(),
            defaultAcademicYear = academicYearSetting
        )
    }
    val overallAtt = studentAnalytics.overallStats
    val pendingFees = fees.sumOf { it.pendingAmount }
    val latestResult = results.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 820.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Blue Welcome Banner
        item {
            InstituteHeroBanner(
                title = "Welcome Back, ${student.name}!",
                subtitle = "$instituteName • ${student.className}",
                badgeText = "Roll #${student.rollNumber} • Live Sync"
            )
        }

        // 2. Quick KPI Cards Grid (Strictly real deduplicated numbers)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricCard(
                    title = "Attendance",
                    value = if (overallAtt.markedDays > 0) String.format(Locale.US, "%.1f%%", overallAtt.attendancePercentage) else "0.0%",
                    subtitle = "${overallAtt.presentCount} / ${overallAtt.markedDays} marked (${overallAtt.workingDays} working)",
                    icon = Icons.Default.EventAvailable,
                    accentColor = PrimaryBlue,
                    onClick = { onNavigateTab(1) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Overall Result",
                    value = latestResult?.let { String.format(Locale.US, "%.1f%%", it.percentage) } ?: "—",
                    subtitle = latestResult?.let { "${it.examName} (${it.grade})" } ?: "No published results",
                    icon = Icons.Default.EmojiEvents,
                    accentColor = WarningOrange,
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricCard(
                    title = "Pending Fee",
                    value = formatAmount(pendingFees),
                    subtitle = if (pendingFees > 0) "${fees.count { it.status != "Paid" }} unpaid/partial" else "All dues cleared",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = if (pendingFees > 0) BrightBlue else StatusPresent,
                    onClick = { onNavigateTab(2) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Published Exams",
                    value = "${results.size}",
                    subtitle = if (results.isNotEmpty()) "Tap to view Urdu card" else "Results sync automatically",
                    icon = Icons.Default.Assessment,
                    accentColor = RoyalBlue,
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Attendance Overview (Donut + Real Monthly Line Chart)
        item {
            AttendanceOverviewChartCard(
                records = studentAnalytics.allDeduplicatedRecords,
                title = "Attendance Overview",
                onViewDetails = { onNavigateTab(1) }
            )
        }

        // 4. Quick Actions Tile Grid (Responsive 2x2 on narrow phones, 4-across on wider screens)
        item {
            SectionCard(title = "Quick Actions") {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth < 380.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudentQuickActionTile("Attendance", Icons.Default.EventAvailable, { onNavigateTab(1) }, Modifier.weight(1f))
                                StudentQuickActionTile("Results", Icons.Default.Assessment, { onNavigateTab(3) }, Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudentQuickActionTile("Fee Vouchers", Icons.Default.AccountBalanceWallet, { onNavigateTab(2) }, Modifier.weight(1f))
                                StudentQuickActionTile("Public Portal", Icons.Default.Public, onOpenPublicPortal, Modifier.weight(1f))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudentQuickActionTile("Attendance", Icons.Default.EventAvailable, { onNavigateTab(1) }, Modifier.weight(1f))
                            StudentQuickActionTile("Results", Icons.Default.Assessment, { onNavigateTab(3) }, Modifier.weight(1f))
                            StudentQuickActionTile("Fee Vouchers", Icons.Default.AccountBalanceWallet, { onNavigateTab(2) }, Modifier.weight(1f))
                            StudentQuickActionTile("Public Portal", Icons.Default.Public, onOpenPublicPortal, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 5. Real Subject Performance Progress Cards
        item {
            SubjectPerformanceCard(
                latestResult = latestResult,
                onViewReport = { onNavigateTab(3) }
            )
        }

        // 6. Monthly Attendance Calendar (Monday-Sunday Grid)
        item {
            MonthlyAttendanceCalendarCard(
                records = studentAnalytics.allDeduplicatedRecords,
                title = "Monthly Calendar",
                admissionDate = student.admissionDate
            )
        }

        // 7. Quick Profile Card
        item {
            SectionCard(title = "Quick Profile") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StudentAvatar(
                        name = student.name,
                        photoBase64 = student.photoBase64,
                        photoUrl = student.photoUrl,
                        size = 62.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("S/O ${student.fatherName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        StatusPill(
                            text = if (student.isActive) "Active Account" else "Inactive",
                            containerColor = if (student.isActive) StatusPresentBg else StatusAbsentBg,
                            contentColor = if (student.isActive) StatusPresent else StatusAbsent
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ProfileLine("Roll Number", student.rollNumber)
                ProfileLine("Username", "@${student.username}")
                ProfileLine("Class", student.className)
                if (student.dateOfBirth.isNotBlank()) ProfileLine("Date of Birth", student.dateOfBirth)
                if (student.admissionDate.isNotBlank()) ProfileLine("Admission Date", student.admissionDate)
                if (student.contactNumber.isNotBlank()) ProfileLine("Contact", student.contactNumber)
                if (student.address.isNotBlank()) ProfileLine("Address", student.address)
            }
        }

        // 8. Recent Notices / Announcements
        item {
            Text(
                text = "Recent Notices",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (announcements.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Notices Posted",
                    subtitle = "Institute announcements and exam schedules will appear here live.",
                    icon = Icons.Default.Campaign
                )
            }
        } else {
            items(announcements.take(5), key = { it.id }) { ann ->
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ann.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = ann.priority,
                            containerColor = if (ann.priority == "Important") StatusAbsentBg else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (ann.priority == "Important") StatusAbsent else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(ann.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun StudentQuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, BlueSemantic.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun StudentAttendanceTab(
    student: Student,
    academicYearSetting: String = "",
    attendanceState: UiState<List<AttendanceRecord>>,
) {
    var filter by remember { mutableStateOf(AttendanceFilter()) }
    var historyLimit by remember { mutableIntStateOf(30) }

    when (attendanceState) {
        is UiState.Loading -> LoadingCard("Loading attendance...")
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorNoticeCard(attendanceState.message) }
        is UiState.Success -> {
            val analytics = remember(student, attendanceState.data, filter, academicYearSetting) {
                AttendanceAnalyticsEngine.computeStudentAnalytics(
                    student = student,
                    rawRecords = attendanceState.data,
                    filter = filter,
                    defaultAcademicYear = academicYearSetting
                )
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize()
                    .imePadding()
                    .testTag("student_attendance_lazy_column"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "student_att_banner") {
                    SectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StudentAvatar(
                                name = student.name,
                                photoBase64 = student.photoBase64,
                                photoUrl = student.photoUrl,
                                size = 48.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${student.name} — Attendance Analytics",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Roll: ${student.rollNumber} • ${student.className}" +
                                        if (student.admissionDate.isNotBlank()) " • Admitted: ${student.admissionDate}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                studentAttendanceAnalyticsItems(
                    analytics = analytics,
                    filter = filter,
                    onFilterChange = {
                        filter = it
                        historyLimit = 30
                    },
                    historyLimit = historyLimit,
                    onShowMoreHistory = { historyLimit += 30 }
                )
            }
        }
    }
}


@Composable
private fun StudentResultsTab(
    instituteName: String,
    resultsState: UiState<List<ExamResult>>,
    isDownloadingPdf: Boolean = false,
    onDownloadMarksheet: (ExamResult) -> Unit,
) {
    var previewTarget by remember { mutableStateOf<ExamResult?>(null) }

    when (resultsState) {
        is UiState.Loading -> LoadingCard("Loading published results...")
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorNoticeCard(resultsState.message) }
        is UiState.Success -> {
            val results = resultsState.data
            LazyColumn(
                modifier = Modifier.widthIn(max = 820.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (results.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Published Results Yet",
                            subtitle = "Published examination marksheets will automatically appear here."
                        )
                    }
                } else {
                    items(results, key = { it.id }) { res ->
                        val isPass = res.passFailStatus.equals("Pass", ignoreCase = true)
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.examName, style = MaterialTheme.typography.titleLarge)
                                    Text("${res.className} • ${res.academicYear}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    text = "${res.passFailStatus} (${res.grade})",
                                    containerColor = if (isPass) StatusPresentBg else StatusAbsentBg,
                                    contentColor = if (isPass) StatusPresent else StatusAbsent
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            res.subjectMarks.forEach { sub ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(sub.urduName.ifBlank { sub.subjectName }, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "${formatAmount(sub.obtainedMarks)} / ${formatAmount(sub.totalMarks)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                HorizontalDivider(color = BlueSemantic.divider)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Total: ${formatAmount(res.obtainedMarks)} / ${formatAmount(res.totalMarks)}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    String.format(Locale.US, "%.2f%% • Grade %s (%s)", res.percentage, res.grade, res.urduDivision),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlineBlueButton(
                                    text = "Urdu Card",
                                    icon = Icons.Default.Preview,
                                    onClick = { previewTarget = res },
                                    modifier = Modifier.weight(1f)
                                )
                                PrimaryBlueButton(
                                    text = "PDF",
                                    icon = Icons.Default.Download,
                                    enabled = !isDownloadingPdf,
                                    isLoading = isDownloadingPdf,
                                    onClick = { onDownloadMarksheet(res) },
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewTarget?.let { res ->
        AlertDialog(
            onDismissRequest = { previewTarget = null },
            title = { Text("${res.examName} • Official Result Card") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    OfficialUrduResultCard(
                        data = UrduResultCardData(
                            instituteName = instituteName,
                            examName = res.examName,
                            sessionName = res.sessionName,
                            academicYear = res.academicYear,
                            studentName = res.studentName,
                            fatherName = res.fatherName,
                            rollNumber = res.rollNumber,
                            className = res.className,
                            district = res.district,
                            subjectMarks = res.subjectMarks,
                            totalMarks = res.totalMarks,
                            obtainedMarks = res.obtainedMarks,
                            percentage = res.percentage,
                            grade = res.grade,
                            urduDivision = res.urduDivision,
                            passFailStatus = res.passFailStatus,
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDownloadingPdf,
                    onClick = { onDownloadMarksheet(res) }
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isDownloadingPdf) "Exporting..." else "Download PDF")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewTarget = null }) { Text("Close") }
            }
        )
    }
}

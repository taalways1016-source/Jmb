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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.data.model.HomeworkAssignment
import com.example.data.model.InstituteSettings
import com.example.data.model.ReportDataHelpers
import com.example.data.model.RewardScoringConfig
import com.example.data.model.Student
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.StudentDocument
import com.example.data.model.StudentIdCard
import com.example.data.model.StudentIdCardConstants
import com.example.data.model.StudentIdCardHelper
import com.example.ui.components.AttendanceOverviewChartCard
import com.example.ui.components.DigitalIdCardPreviewDialog
import com.example.ui.components.DigitalStudentIdCardView
import com.example.ui.components.DocumentPreviewModal
import com.example.ui.components.DrawerBrandHeader
import com.example.ui.components.DrawerSectionLabel
import com.example.ui.components.DrawerThemeToggleRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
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
import com.example.ui.components.SubtleSyncProgressBar
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.UploadedCardThumbnailPreview
import com.example.ui.components.UrduResultCardData
import com.example.ui.components.compactDrawerWidth
import com.example.ui.components.formatAmount
import com.example.ui.components.studentAttendanceAnalyticsItems
import com.example.ui.screens.admin.PortalMiniProgressTile
import com.example.ui.screens.admin.StudentDocumentsProfileDialog
import com.example.ui.screens.admin.homeworkStatusColors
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
import com.example.util.StudentDocumentFileHelper
import com.example.util.StudentIdCardPdfAndQrHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private data class StudentNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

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
    val myIdCardsState by viewModel.myIdCardsState.collectAsStateWithLifecycle()
    val myDocumentsState by viewModel.myDocumentsState.collectAsStateWithLifecycle()
    val myHomeworkState by viewModel.myHomeworkState.collectAsStateWithLifecycle()
    val myBehaviourState by viewModel.myBehaviourState.collectAsStateWithLifecycle()
    val myCleanlinessState by viewModel.myCleanlinessState.collectAsStateWithLifecycle()
    val myClassAssignmentsState by viewModel.myClassAssignmentsState.collectAsStateWithLifecycle()
    val rewardScoringConfig by viewModel.rewardScoringConfigState.collectAsStateWithLifecycle()
    val actionFeedback by viewModel.actionFeedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showMyIdCardDialog by remember { mutableStateOf(false) }
    var showMyDocumentsDialog by remember { mutableStateOf(false) }
    var directPreviewDoc by remember { mutableStateOf<StudentDocument?>(null) }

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
    val myCardsList = (myIdCardsState as? UiState.Success)?.data.orEmpty()
    val myCard: StudentIdCard? = myCardsList.firstOrNull { it.hasUploadedCardFile && it.isActiveCard }
        ?: myCardsList.firstOrNull { it.isActiveCard }
        ?: myCardsList.firstOrNull()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val saveableStateHolder = rememberSaveableStateHolder()
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    val tabs = remember {
        listOf(
            StudentNavItem("Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            StudentNavItem("Attendance", Icons.Rounded.EventAvailable, Icons.Outlined.EventAvailable),
            StudentNavItem("Fees", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            StudentNavItem("Results", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
        )
    }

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
                modifier = Modifier.compactDrawerWidth(),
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
                                size = 68.dp,
                                borderWidth = 2.5.dp
                            )
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    DrawerSectionLabel("Student Modules")
                    tabs.forEachIndexed { idx, item ->
                        val isSelected = selectedTab == idx
                        NavigationDrawerItem(
                            label = { Text(item.label, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium) },
                            selected = isSelected,
                            onClick = {
                                selectedTab = idx
                                scope.launch { drawerState.close() }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("student_drawer_tab_$idx")
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("My Digital ID Card", fontWeight = FontWeight.Medium) },
                        selected = false,
                        onClick = {
                            when {
                                myIdCardsState is UiState.Loading -> Toast.makeText(
                                    context,
                                    "Your digital ID card is syncing.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                myCard != null -> showMyIdCardDialog = true
                                else -> Toast.makeText(
                                    context,
                                    "Your digital ID card has not been issued yet. Please contact administration.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        colors = drawerItemColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("student_drawer_my_id_card")
                    )
                    NavigationDrawerItem(
                        label = { Text("My Documents", fontWeight = FontWeight.Medium) },
                        selected = false,
                        onClick = {
                            showMyDocumentsDialog = true
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.FolderShared, contentDescription = null) },
                        colors = drawerItemColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("student_drawer_my_documents")
                    )
                    NavigationDrawerItem(
                        label = { Text("Public Result Portal", fontWeight = FontWeight.Medium) },
                        selected = false,
                        onClick = {
                            onOpenPublicPortal()
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Public, contentDescription = null) },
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
                            AuthManager.signOut(credentialManager, scope)
                            scope.launch { drawerState.close() }
                        },
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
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
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = "Open navigation menu",
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.refreshPortal() },
                                    modifier = Modifier.testTag("student_portal_refresh_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh student portal"
                                    )
                                }
                                IconButton(
                                    onClick = { selectedTab = 0 },
                                    modifier = Modifier.testTag("student_notices_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (announcementCount > 0) {
                                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                                    Text("$announcementCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Notifications,
                                            contentDescription = "Institute Notices",
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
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
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Sign out"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                        HorizontalDivider(color = BlueSemantic.divider)
                        SubtleSyncProgressBar(
                            visible = actionFeedback.isBusy,
                            testTag = "student_global_loading_overlay"
                        )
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
                                tabs.forEachIndexed { idx, item ->
                                    val isSelected = selectedTab == idx
                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = { selectedTab = idx },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                item.label,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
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
                            tabs.forEachIndexed { idx, item ->
                                val isSelected = selectedTab == idx
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = idx },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            item.label,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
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
                        saveableStateHolder.SaveableStateProvider(key = "student_tab_$selectedTab") {
                            when (selectedTab) {
                                0 -> StudentOverviewTab(
                                    instituteName = instituteName,
                                    academicYearSetting = settings.academicYear,
                                    student = student,
                                    attendanceState = attendanceState,
                                    feesState = feesState,
                                    resultsState = resultsState,
                                    announcementsState = announcementsState,
                                    myIdCardsState = myIdCardsState,
                                    myDocumentsState = myDocumentsState,
                                    myHomeworkState = myHomeworkState,
                                    myBehaviourState = myBehaviourState,
                                    myCleanlinessState = myCleanlinessState,
                                    myClassAssignmentsState = myClassAssignmentsState,
                                    scoringConfig = rewardScoringConfig,
                                    onNavigateTab = { selectedTab = it },
                                    onOpenPublicPortal = onOpenPublicPortal,
                                    onViewFullIdCard = { showMyIdCardDialog = true },
                                    onOpenMyDocuments = { showMyDocumentsDialog = true },
                                    onPreviewDocument = { directPreviewDoc = it },
                                    onLoadDocumentBytes = { doc -> viewModel.loadDocumentBytes(doc) },
                                    onRetryPortalSync = { viewModel.refreshPortal() },
                                    onLoadCardBytes = { card -> viewModel.loadStudentIdCardBytes(card) },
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
            }
        }
    }

    if (showMyIdCardDialog && myCard != null) {
        DigitalIdCardPreviewDialog(
            card = myCard,
            onDismiss = { showMyIdCardDialog = false },
            onLoadUploadedCardBytes = { card -> viewModel.loadStudentIdCardBytes(card) },
        )
    }

    if (showMyDocumentsDialog) {
        val sharedDocs = (myDocumentsState as? UiState.Success)?.data.orEmpty()
        val displayCategories = remember(sharedDocs) {
            val customFromDocs = sharedDocs.map { doc ->
                com.example.data.model.DocumentCategory(
                    id = doc.categoryId,
                    name = doc.categoryName,
                    isBuiltIn = false,
                )
            }
            com.example.data.model.StudentDocumentDefaults.mergeCategories(customFromDocs)
        }
        StudentDocumentsProfileDialog(
            student = student,
            academicSession = settings.academicYear.ifBlank { "2026-2027" },
            categories = displayCategories,
            mandatoryCategoryIds = emptyList(),
            studentDocuments = sharedDocs,
            isReadOnly = true,
            isBusy = false,
            isLoadingDocuments = myDocumentsState is UiState.Loading,
            documentsError = (myDocumentsState as? UiState.Error)?.message,
            onRetryLoadDocuments = { viewModel.refreshPortal() },
            onDismiss = { showMyDocumentsDialog = false },
            onLoadDocumentBytes = { doc -> viewModel.loadDocumentBytes(doc) },
        )
    }

    directPreviewDoc?.let { doc ->
        DocumentPreviewModal(
            doc = doc,
            onLoadBytes = { viewModel.loadDocumentBytes(it) },
            onDismiss = { directPreviewDoc = null },
        )
    }

    com.example.ui.components.JmbPremiumLoadingOverlay(
        visible = actionFeedback.isBusy,
        message = if (com.example.auth.AuthErrorFormatter.isUrduLocale()) "براہِ کرم انتظار کریں..." else "Syncing student portal...",
        subtitle = instituteName.ifBlank { "Jamiah Muhammadia Badaria" },
        testTag = "student_3d_loading_overlay"
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudentOverviewTab(
    instituteName: String,
    academicYearSetting: String,
    student: Student,
    attendanceState: UiState<List<AttendanceRecord>>,
    feesState: UiState<List<FeeRecord>>,
    resultsState: UiState<List<ExamResult>>,
    announcementsState: UiState<List<Announcement>>,
    myIdCardsState: UiState<List<StudentIdCard>> = UiState.Success(emptyList()),
    myDocumentsState: UiState<List<StudentDocument>> = UiState.Success(emptyList()),
    myHomeworkState: UiState<List<DailyHomeworkRecord>> = UiState.Success(emptyList()),
    myBehaviourState: UiState<List<StudentBehaviourRecord>> = UiState.Success(emptyList()),
    myCleanlinessState: UiState<List<StudentCleanlinessRecord>> = UiState.Success(emptyList()),
    myClassAssignmentsState: UiState<List<HomeworkAssignment>> = UiState.Success(emptyList()),
    scoringConfig: RewardScoringConfig = RewardScoringConfig(),
    onNavigateTab: (Int) -> Unit,
    onOpenPublicPortal: () -> Unit,
    onViewFullIdCard: (StudentIdCard) -> Unit = {},
    onOpenMyDocuments: () -> Unit = {},
    onPreviewDocument: (StudentDocument) -> Unit = {},
    onLoadDocumentBytes: (suspend (StudentDocument) -> Result<ByteArray>)? = null,
    onRetryPortalSync: () -> Unit = {},
    onLoadCardBytes: (suspend (StudentIdCard) -> Result<ByteArray>)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val fees = (feesState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val sharedDocsCount = (myDocumentsState as? UiState.Success)?.data?.size ?: 0
    var isDownloadingCard by remember { mutableStateOf(false) }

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
            .fillMaxSize()
            .testTag("student_overview_lazy_column"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Blue Welcome Banner
        item(key = "student_hero_banner") {
            InstituteHeroBanner(
                title = "Welcome Back, ${student.name}!",
                subtitle = "$instituteName • ${student.className}",
                badgeText = "Roll #${student.rollNumber} • Live Sync"
            )
        }

        // 2. Quick KPI Cards Grid (Independent of whether any voucher exists)
        item(key = "student_kpi_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricCard(
                    title = "Attendance",
                    value = if (overallAtt.markedDays > 0) String.format(Locale.US, "%.1f%%", overallAtt.attendancePercentage) else "0.0%",
                    subtitle = "${overallAtt.presentCount} / ${overallAtt.markedDays} marked (${overallAtt.workingDays} working)",
                    icon = Icons.Rounded.EventAvailable,
                    accentColor = PrimaryBlue,
                    onClick = { onNavigateTab(1) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Overall Result",
                    value = latestResult?.let { String.format(Locale.US, "%.1f%%", it.percentage) } ?: "—",
                    subtitle = latestResult?.let { "${it.examName} (${it.grade})" } ?: "No published results",
                    icon = Icons.Rounded.EmojiEvents,
                    accentColor = WarningOrange,
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "student_kpi_row_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricCard(
                    title = "Pending Fee",
                    value = formatAmount(pendingFees),
                    subtitle = when {
                        feesState is UiState.Loading -> "Checking fee status..."
                        fees.isEmpty() -> "No fee vouchers issued yet."
                        pendingFees > 0 -> "${fees.count { it.status != "Paid" }} unpaid/partial"
                        else -> "All dues cleared"
                    },
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accentColor = if (pendingFees > 0) BrightBlue else StatusPresent,
                    onClick = { onNavigateTab(2) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Published Exams",
                    value = "${results.size}",
                    subtitle = if (results.isNotEmpty()) "Tap to view Urdu card" else "Results sync automatically",
                    icon = Icons.Rounded.Assessment,
                    accentColor = RoyalBlue,
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2b. Read-Only Homework (3-Status) & Monthly Performance Summary
        item(key = "student_homework_monthly_summary") {
            val myHw = (myHomeworkState as? UiState.Success)?.data.orEmpty()
                .sortedByDescending { it.dateIso }
            val myBeh = (myBehaviourState as? UiState.Success)?.data.orEmpty()
            val myCln = (myCleanlinessState as? UiState.Success)?.data.orEmpty()
            val myAssignments = (myClassAssignmentsState as? UiState.Success)?.data.orEmpty()
                .sortedByDescending { it.dueDateIso }

            val attPct = if (overallAtt.markedDays > 0) overallAtt.attendancePercentage else null
            val hwPct = remember(myHw, scoringConfig) { ReportDataHelpers.computeHomeworkPercent(myHw, scoringConfig) }
            val behPct = remember(myBeh, scoringConfig) { ReportDataHelpers.computeConductPercent(myBeh.map { it.rating }, scoringConfig) }
            val clnPct = remember(myCln, scoringConfig) { ReportDataHelpers.computeConductPercent(myCln.map { it.rating }, scoringConfig) }

            SectionCard(
                title = "My Homework & Monthly Summary",
                modifier = Modifier.testTag("student_homework_summary_section")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PortalMiniProgressTile(
                        label = "Homework",
                        percent = hwPct,
                        subtitle = if (myHw.isNotEmpty()) "${myHw.size} records" else "No Data",
                        accent = Color(0xFF0D9488),
                        modifier = Modifier.weight(1f)
                    )
                    PortalMiniProgressTile(
                        label = "Attendance",
                        percent = attPct,
                        subtitle = if (overallAtt.markedDays > 0) "${overallAtt.presentCount}/${overallAtt.markedDays} days" else "No Data",
                        accent = PrimaryBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PortalMiniProgressTile(
                        label = "Behaviour",
                        percent = behPct,
                        subtitle = if (myBeh.isNotEmpty()) "اخلاق و نظم" else "No Data",
                        accent = Color(0xFF7C3AED),
                        modifier = Modifier.weight(1f)
                    )
                    PortalMiniProgressTile(
                        label = "Cleanliness",
                        percent = clnPct,
                        subtitle = if (myCln.isNotEmpty()) "صفائی" else "No Data",
                        accent = WarningOrange,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (myAssignments.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = BlueSemantic.divider)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Class Homework Assignments",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    myAssignments.take(3).forEach { assign ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, BlueSemantic.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = assign.title.ifBlank { assign.subjectName },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${assign.subjectName} • Due: ${assign.dueDateIso}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (myHw.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Recent Homework Status (Read-Only)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    myHw.take(5).forEach { hw ->
                        val st = hw.effectiveStatus
                        val (bg, fg) = homeworkStatusColors(st)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hw.subjectName.ifBlank { "Homework" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = hw.dateIso,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = st.labelUrdu,
                                containerColor = bg,
                                contentColor = fg
                            )
                        }
                    }
                }
            }
        }

        // 3. Issued Student ID Card (Prominently shown on student dashboard)
        item(key = "student_portal_id_card") {
            SectionCard(
                title = "My Student ID Card",
                modifier = Modifier.testTag("student_portal_id_card_section")
            ) {
                when (myIdCardsState) {
                    is UiState.Loading -> LoadingCard("Loading your issued ID card...")
                    is UiState.Error -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ErrorNoticeCard(myIdCardsState.message)
                        OutlinedButton(
                            onClick = onRetryPortalSync,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("retry_student_id_card_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Retry Loading ID Card")
                        }
                    }
                    is UiState.Success -> {
                        val cards = myIdCardsState.data
                        val card = cards.firstOrNull { it.hasUploadedCardFile && it.isActiveCard }
                            ?: cards.firstOrNull { it.isActiveCard }
                            ?: cards.firstOrNull()
                        if (card == null) {
                            EmptyStateCard(
                                title = "No Student ID Card Issued Yet",
                                subtitle = "Once administration uploads or issues your student ID card, it will appear here immediately.",
                                icon = Icons.Rounded.Badge,
                                modifier = Modifier.testTag("student_id_card_not_issued_empty")
                            )
                        } else {
                            val (statusBg, statusFg) = when (card.status.uppercase()) {
                                StudentIdCardConstants.STATUS_ACTIVE -> StatusPresentBg to StatusPresent
                                StudentIdCardConstants.STATUS_REVOKED -> StatusAbsentBg to StatusAbsent
                                else -> StatusWarningBg to StatusWarning
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (card.hasUploadedCardFile) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.testTag(
                                        if (card.hasUploadedCardFile) "uploaded_id_card_badge" else "generated_id_card_badge"
                                    )
                                ) {
                                    Text(
                                        text = if (card.hasUploadedCardFile) "Official Issued ID Card" else "Digital CR80 ID Card • ${card.academicSession}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                StatusPill(
                                    text = StudentIdCardHelper.normalizeStatusLabel(card.status),
                                    containerColor = statusBg,
                                    contentColor = statusFg
                                )
                            }
                            Spacer(Modifier.height(10.dp))

                            if (card.hasUploadedCardFile) {
                                UploadedCardThumbnailPreview(
                                    card = card,
                                    onLoadUploadedCardBytes = onLoadCardBytes,
                                )
                            } else {
                                DigitalStudentIdCardView(card = card, showBack = false)
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlineBlueButton(
                                    text = "View Full Card",
                                    icon = Icons.Rounded.Preview,
                                    onClick = { onViewFullIdCard(card) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("student_portal_view_id_card_button")
                                )
                                PrimaryBlueButton(
                                    text = if (isDownloadingCard) "Saving..." else "Download",
                                    icon = Icons.Rounded.Download,
                                    enabled = !isDownloadingCard,
                                    isLoading = isDownloadingCard,
                                    onClick = {
                                        if (isDownloadingCard) return@PrimaryBlueButton
                                        isDownloadingCard = true
                                        scope.launch {
                                            val result = if (card.hasUploadedCardFile && onLoadCardBytes != null) {
                                                onLoadCardBytes(card).mapCatching { bytes ->
                                                    withContext(Dispatchers.IO) {
                                                        StudentDocumentFileHelper.exportStudentIdCardFileToDownloads(context, card, bytes).getOrThrow()
                                                    }
                                                }
                                            } else {
                                                withContext(Dispatchers.IO) {
                                                    StudentIdCardPdfAndQrHelper.exportCardPdf(context, card, share = true)
                                                }
                                            }
                                            isDownloadingCard = false
                                            result.onSuccess {
                                                Toast.makeText(
                                                    context,
                                                    if (card.hasUploadedCardFile) "ID Card saved to Downloads/JamiahBadaria/IDCards."
                                                    else "CR80 ID Card PDF saved to Downloads/JamiahBadaria.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Download failed.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("student_portal_download_id_card_button")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3b. My Published Documents (Strictly Read-Only, Live Synced from Administration)
        item(key = "student_portal_documents_card") {
            SectionCard(
                title = "My Documents",
                modifier = Modifier.testTag("student_portal_documents_section")
            ) {
                when (myDocumentsState) {
                    is UiState.Loading -> LoadingCard("Syncing your published documents...")
                    is UiState.Error -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ErrorNoticeCard(myDocumentsState.message)
                        OutlinedButton(
                            onClick = onRetryPortalSync,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("retry_student_documents_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Retry Loading Documents")
                        }
                    }
                    is UiState.Success -> {
                        val docs = myDocumentsState.data
                        if (docs.isEmpty()) {
                            EmptyStateCard(
                                title = "No Documents Published Yet",
                                subtitle = "Certificates, B-Form, admission records, and notices shared by administration will appear here automatically.",
                                icon = Icons.Rounded.FolderShared,
                                modifier = Modifier.testTag("student_documents_empty_state")
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = "${docs.size} ${if (docs.size == 1) "Document" else "Documents"} Available",
                                    containerColor = BlueSemantic.cyanTint,
                                    contentColor = BlueSemantic.cyanOnTint
                                )
                                TextButton(
                                    onClick = onOpenMyDocuments,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("student_view_all_documents_button")
                                ) {
                                    Text("View All", color = BlueSemantic.cyanAccent, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                docs.take(4).forEach { doc ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onPreviewDocument(doc) }
                                            .testTag("student_dashboard_doc_item_${doc.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (doc.isPdf) StatusAbsentBg else BlueSemantic.cyanTint,
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = when {
                                                            doc.isPdf -> Icons.Rounded.PictureAsPdf
                                                            doc.isImage -> Icons.Rounded.Image
                                                            else -> Icons.Rounded.Description
                                                        },
                                                        contentDescription = null,
                                                        tint = if (doc.isPdf) StatusAbsent else BlueSemantic.cyanAccent,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = doc.categoryName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${doc.fileTypeBadge} • ${doc.fileName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { onPreviewDocument(doc) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Visibility,
                                                    contentDescription = "Preview ${doc.categoryName}",
                                                    tint = BlueSemantic.cyanAccent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            if (onLoadDocumentBytes != null) {
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            onLoadDocumentBytes(doc).onSuccess { bytes ->
                                                                withContext(Dispatchers.IO) {
                                                                    StudentDocumentFileHelper.shareDocument(context, doc.fileName, doc.mimeType, bytes)
                                                                }.onFailure { e ->
                                                                    Toast.makeText(context, e.message ?: "Share failed.", Toast.LENGTH_SHORT).show()
                                                                }
                                                            }.onFailure { e ->
                                                                Toast.makeText(context, e.message ?: "Could not load document.", Toast.LENGTH_LONG).show()
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Share,
                                                        contentDescription = "Share ${doc.categoryName}",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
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
            }
        }

        // 4. Quick Profile Card (Immediately visible after login regardless of vouchers)
        item(key = "student_quick_profile") {
            SectionCard(
                title = "Quick Profile",
                modifier = Modifier.testTag("student_portal_quick_profile")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StudentAvatar(
                        name = student.name,
                        photoBase64 = student.photoBase64,
                        photoUrl = student.photoUrl,
                        size = 120.dp,
                        borderWidth = 3.dp,
                        modifier = Modifier.testTag("student_portal_profile_photo")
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
                ProfileLine("Student ID", student.id.ifBlank { "—" })
                ProfileLine("Roll Number", student.rollNumber)
                ProfileLine("Username", "@${student.username}")
                ProfileLine("Class", student.className)
                if (academicYearSetting.isNotBlank()) ProfileLine("Academic Session", academicYearSetting)
                if (student.dateOfBirth.isNotBlank()) ProfileLine("Date of Birth", student.dateOfBirth)
                if (student.admissionDate.isNotBlank()) ProfileLine("Admission Date", student.admissionDate)
                if (student.contactNumber.isNotBlank()) ProfileLine("Contact", student.contactNumber)
                if (student.address.isNotBlank()) ProfileLine("Address", student.address)
            }
        }

        // 5. Attendance Overview (Donut + Real Monthly Line Chart)
        item(key = "student_attendance_overview") {
            AttendanceOverviewChartCard(
                records = studentAnalytics.allDeduplicatedRecords,
                title = "Attendance Overview",
                onViewDetails = { onNavigateTab(1) }
            )
        }

        // 6. Quick Actions Tile Grid
        item(key = "student_quick_actions") {
            SectionCard(title = "Quick Actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth < 380.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StudentQuickActionTile("Attendance", Icons.Rounded.EventAvailable, { onNavigateTab(1) }, Modifier.weight(1f))
                                    StudentQuickActionTile("Results", Icons.Rounded.Assessment, { onNavigateTab(3) }, Modifier.weight(1f))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StudentQuickActionTile("Fee Vouchers", Icons.Rounded.AccountBalanceWallet, { onNavigateTab(2) }, Modifier.weight(1f))
                                    StudentQuickActionTile(
                                        if (sharedDocsCount > 0) "Docs ($sharedDocsCount)" else "My Documents",
                                        Icons.Rounded.FolderShared,
                                        onOpenMyDocuments,
                                        Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudentQuickActionTile("Attendance", Icons.Rounded.EventAvailable, { onNavigateTab(1) }, Modifier.weight(1f))
                                StudentQuickActionTile("Results", Icons.Rounded.Assessment, { onNavigateTab(3) }, Modifier.weight(1f))
                                StudentQuickActionTile("Fee Vouchers", Icons.Rounded.AccountBalanceWallet, { onNavigateTab(2) }, Modifier.weight(1f))
                                StudentQuickActionTile(
                                    if (sharedDocsCount > 0) "Docs ($sharedDocsCount)" else "Documents",
                                    Icons.Rounded.FolderShared,
                                    onOpenMyDocuments,
                                    Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    OutlineBlueButton(
                        text = "Open Public Result Portal",
                        icon = Icons.Rounded.Public,
                        onClick = onOpenPublicPortal,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 7. Real Subject Performance Progress Cards
        item(key = "student_subject_performance") {
            SubjectPerformanceCard(
                latestResult = latestResult,
                onViewReport = { onNavigateTab(3) }
            )
        }

        // 8. Monthly Attendance Calendar (Monday-Sunday Grid)
        item(key = "student_monthly_calendar") {
            MonthlyAttendanceCalendarCard(
                records = studentAnalytics.allDeduplicatedRecords,
                title = "Monthly Calendar",
                admissionDate = student.admissionDate
            )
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
                    icon = Icons.Rounded.Campaign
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
                                size = 84.dp,
                                borderWidth = 2.5.dp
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
                                    icon = Icons.Rounded.Preview,
                                    onClick = { previewTarget = res },
                                    modifier = Modifier.weight(1f)
                                )
                                PrimaryBlueButton(
                                    text = "PDF",
                                    icon = Icons.Rounded.Download,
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
                    Icon(Icons.Rounded.Download, contentDescription = null)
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

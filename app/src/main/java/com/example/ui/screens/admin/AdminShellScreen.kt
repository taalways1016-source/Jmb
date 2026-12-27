package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthManager
import com.example.data.model.InstituteSettings
import com.example.ui.components.AttendanceOverviewChartCard
import com.example.ui.components.BlueSearchBar
import com.example.ui.components.DrawerBrandHeader
import com.example.ui.components.DrawerSectionLabel
import com.example.ui.components.DrawerThemeToggleRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeeCollectionOverviewCard
import com.example.ui.components.InstituteHeroBanner
import com.example.ui.components.MonthlyAttendanceCalendarCard
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.components.SectionCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.SubtleSyncProgressBar
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.compactDrawerWidth
import com.example.ui.components.formatAmount
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.urduAwareFontFamily
import com.example.ui.screens.admin.aiexams.AiExamsRootScreen
import com.example.ui.screens.admin.aiexams.ExamPortalDestination
import com.example.ui.screens.admin.eidskin.EidSkinPortalRootScreen
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AiExamsViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class AdminNavItem(
    val tabIndex: Int,
    val label: String,
    val shortLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

enum class AdminSubRoute {
    NONE,
    ACCOUNTS,
    TEACHERS_CLASSES,
    ANNOUNCEMENTS,
    SETTINGS,
    EID_SKIN_COLLECTION,
    QR_VAULT,
    DOCUMENT_VAULT,
    REWARD_LIST_PORTAL,
    MONTHLY_REPORT_PORTAL,
    PERFORMANCE_AWARDS,
    HOMEWORK_CONDUCT,
    NOTIFICATIONS,
    ABSENCE_INQUIRIES,
    STORAGE_MANAGEMENT,
    PORTAL_BUILDER,
    DYNAMIC_PORTAL_PREVIEW,
    DEPARTMENTS,
    APPROVALS,
    AUDIT_LOGS,
    TASKS,
    INSTITUTIONAL_ANALYTICS,
    BACKUPS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShellScreen(
    adminEmail: String,
    adminName: String,
    viewModel: AdminViewModel,
    onOpenPublicPortal: () -> Unit = {},
    onOpenCardVerification: (String?) -> Unit = {},
    initialDeepLinkRoute: String? = null,
    onConsumeDeepLinkRoute: () -> Unit = {},
    onBackToTeacherPortal: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val settingsState by viewModel.portalSettingsState.collectAsStateWithLifecycle()
    val announcementsCount = (viewModel.announcementsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data?.size ?: 0
    val smartNotifsState by viewModel.smartNotificationsState.collectAsStateWithLifecycle()
    val unreadNotifsCount = ((smartNotifsState as? UiState.Success)?.data.orEmpty()).count { !it.isRead }
    val settings = (settingsState as? UiState.Success)?.data ?: InstituteSettings()

    LaunchedEffect(feedback.message) {
        val msg = feedback.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val aiExamsViewModel: AiExamsViewModel = viewModel()
    val appContext = context.applicationContext
    val v26ViewModel: com.example.ui.viewmodel.InstitutionalV26ViewModel = viewModel(
        key = "shell_v26_${adminEmail}_${viewModel.isTeacherMode}",
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return com.example.ui.viewmodel.InstitutionalV26ViewModel(
                    context = appContext,
                    isAdmin = !viewModel.isTeacherMode,
                    isExecutive = !viewModel.isTeacherMode,
                ) as T
            }
        }
    )
    val v26Toast by v26ViewModel.toastMessage.collectAsStateWithLifecycle()
    val v26Busy by v26ViewModel.isBusy.collectAsStateWithLifecycle()
    val v26Portals by v26ViewModel.portals.collectAsStateWithLifecycle()
    val v26Departments by v26ViewModel.departments.collectAsStateWithLifecycle()
    val v26Approvals by v26ViewModel.approvals.collectAsStateWithLifecycle()
    val v26AuditLogs by v26ViewModel.auditLogs.collectAsStateWithLifecycle()
    val v26Tasks by v26ViewModel.tasks.collectAsStateWithLifecycle()
    val v26BackupLogs by v26ViewModel.backupLogs.collectAsStateWithLifecycle()
    val v26DeliveryLogs by v26ViewModel.deliveryLogs.collectAsStateWithLifecycle()
    val v26LastBackupFile by v26ViewModel.lastExportedBackup.collectAsStateWithLifecycle()
    val v26MuhtamimControls by v26ViewModel.muhtamimControls.collectAsStateWithLifecycle()
    var previewPortalId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(v26Toast) {
        val m = v26Toast
        if (m != null) {
            snackbarHostState.showSnackbar(m)
            v26ViewModel.clearToast()
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var subRoute by rememberSaveable { mutableStateOf(AdminSubRoute.NONE) }
    var feesInitialSubTab by rememberSaveable { mutableIntStateOf(0) }
    var aiExamsInitialDest by rememberSaveable { mutableStateOf(ExamPortalDestination.HUB) }
    var qrVaultFocusStudentId by rememberSaveable { mutableStateOf<String?>(null) }
    var docVaultFocusStudentId by rememberSaveable { mutableStateOf<String?>(null) }
    var scannerStudent by remember { mutableStateOf<com.example.data.model.Student?>(null) }

    LaunchedEffect(initialDeepLinkRoute) {
        if (!initialDeepLinkRoute.isNullOrBlank()) {
            when (initialDeepLinkRoute) {
                "attendance" -> {
                    selectedTab = 2
                    subRoute = AdminSubRoute.NONE
                }
                "fees" -> {
                    selectedTab = 3
                    subRoute = AdminSubRoute.NONE
                }
                "absence_inquiries" -> subRoute = AdminSubRoute.ABSENCE_INQUIRIES
                "notifications" -> subRoute = AdminSubRoute.NOTIFICATIONS
                "storage" -> subRoute = AdminSubRoute.STORAGE_MANAGEMENT
                "document_vault" -> subRoute = AdminSubRoute.DOCUMENT_VAULT
                else -> subRoute = AdminSubRoute.NOTIFICATIONS
            }
            onConsumeDeepLinkRoute()
        }
    }

    if (subRoute != AdminSubRoute.NONE) {
        BackHandler {
            subRoute = AdminSubRoute.NONE
            qrVaultFocusStudentId = null
            docVaultFocusStudentId = null
        }
    } else if (onBackToTeacherPortal != null && !drawerState.isOpen) {
        BackHandler {
            onBackToTeacherPortal()
        }
    }
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val saveableStateHolder = rememberSaveableStateHolder()
    val isTeacherWorkspace = viewModel.isTeacherMode
    val navItems = remember(isTeacherWorkspace) {
        listOf(
            AdminNavItem(0, "Dashboard", "Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            AdminNavItem(1, "Students", "Students", Icons.Rounded.Groups, Icons.Outlined.Groups),
            AdminNavItem(2, "Attendance", "Attend.", Icons.Rounded.EventAvailable, Icons.Outlined.EventAvailable),
            AdminNavItem(3, "Fees", "Fees", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            AdminNavItem(4, "Exams", "Exams", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
            AdminNavItem(5, "AI Exams", "AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
        ).filter { !isTeacherWorkspace || it.tabIndex != 3 }
    }

    val teacherAllowedSubRoutes = remember {
        setOf(
            AdminSubRoute.NOTIFICATIONS,
            AdminSubRoute.ABSENCE_INQUIRIES,
            AdminSubRoute.DOCUMENT_VAULT,
            AdminSubRoute.QR_VAULT,
            AdminSubRoute.REWARD_LIST_PORTAL,
            AdminSubRoute.MONTHLY_REPORT_PORTAL,
            AdminSubRoute.HOMEWORK_CONDUCT,
            AdminSubRoute.ANNOUNCEMENTS,
            AdminSubRoute.APPROVALS,
            AdminSubRoute.TASKS,
        )
    }

    val subRouteNavItems = remember(isTeacherWorkspace) {
        listOf(
            Triple(AdminSubRoute.NOTIFICATIONS, "Smart Notifications", Icons.Rounded.NotificationsActive),
            Triple(AdminSubRoute.ABSENCE_INQUIRIES, "Absence Inquiries", Icons.Rounded.SupportAgent),
            Triple(AdminSubRoute.DOCUMENT_VAULT, "JMB Document Vault", Icons.Rounded.FolderShared),
            Triple(AdminSubRoute.STORAGE_MANAGEMENT, "Storage Dashboard", Icons.Rounded.Storage),
            Triple(AdminSubRoute.QR_VAULT, "QR CODE VAULT", Icons.Rounded.QrCode2),
            Triple(AdminSubRoute.REWARD_LIST_PORTAL, "Reward List Portal • انعامات پورٹل", Icons.Rounded.Verified),
            Triple(AdminSubRoute.MONTHLY_REPORT_PORTAL, "Monthly Report Portal • ماہانہ رپورٹ", Icons.Rounded.Assessment),
            Triple(AdminSubRoute.HOMEWORK_CONDUCT, "Homework Portal • ہوم ورک", Icons.Rounded.School),
            Triple(AdminSubRoute.ACCOUNTS, "Student Portals", Icons.Rounded.ManageAccounts),
            Triple(AdminSubRoute.TEACHERS_CLASSES, "Faculty & Classes", Icons.Rounded.School),
            Triple(AdminSubRoute.EID_SKIN_COLLECTION, "Eid Skin Portal • عید کی کھالیں", Icons.Rounded.VolunteerActivism),
            Triple(AdminSubRoute.ANNOUNCEMENTS, "Announcements", Icons.Rounded.Campaign),
            Triple(AdminSubRoute.PORTAL_BUILDER, "Management Portal Builder", Icons.Rounded.Settings),
            Triple(AdminSubRoute.DEPARTMENTS, "Departments", Icons.Rounded.Class),
            Triple(AdminSubRoute.APPROVALS, "Approvals & Workflows", Icons.Rounded.Verified),
            Triple(AdminSubRoute.TASKS, "Duties & Tasks", Icons.Rounded.EventAvailable),
            Triple(AdminSubRoute.INSTITUTIONAL_ANALYTICS, "Institutional Analytics", Icons.Rounded.BarChart),
            Triple(AdminSubRoute.AUDIT_LOGS, "Immutable Audit Log", Icons.Rounded.History),
            Triple(AdminSubRoute.BACKUPS, "Backups & FCM Logs", Icons.Rounded.Storage),
            Triple(AdminSubRoute.SETTINGS, "Institute Settings", Icons.Rounded.Settings),
        ).filter { !isTeacherWorkspace || it.first in teacherAllowedSubRoutes }
    }

    val topTitle = when (subRoute) {
        AdminSubRoute.NOTIFICATIONS -> "Smart Notifications"
        AdminSubRoute.ABSENCE_INQUIRIES -> "Absence Inquiries"
        AdminSubRoute.STORAGE_MANAGEMENT -> "Storage Management"
        AdminSubRoute.QR_VAULT -> "QR CODE VAULT"
        AdminSubRoute.DOCUMENT_VAULT -> "JMB Document Vault"
        AdminSubRoute.REWARD_LIST_PORTAL -> "Reward List Portal"
        AdminSubRoute.MONTHLY_REPORT_PORTAL -> "Monthly Report Portal"
        AdminSubRoute.HOMEWORK_CONDUCT -> "Homework & Conduct"
        AdminSubRoute.PERFORMANCE_AWARDS -> "Reward List Portal"
        AdminSubRoute.ACCOUNTS -> "Student Portals & Accounts"
        AdminSubRoute.TEACHERS_CLASSES -> "Faculty, Classes & Subjects"
        AdminSubRoute.EID_SKIN_COLLECTION -> "عید کی کھالوں کا حساب • Eid Skin Portal"
        AdminSubRoute.ANNOUNCEMENTS -> "Announcements"
        AdminSubRoute.PORTAL_BUILDER -> "Management Portal Builder"
        AdminSubRoute.DYNAMIC_PORTAL_PREVIEW -> "Management Portal"
        AdminSubRoute.DEPARTMENTS -> "Departments"
        AdminSubRoute.APPROVALS -> "Approvals"
        AdminSubRoute.AUDIT_LOGS -> "Audit Log"
        AdminSubRoute.TASKS -> "Duties & Tasks"
        AdminSubRoute.INSTITUTIONAL_ANALYTICS -> "Institutional Analytics"
        AdminSubRoute.BACKUPS -> "Backups & Delivery Logs"
        AdminSubRoute.SETTINGS -> "Institute Settings"
        AdminSubRoute.NONE -> when (selectedTab) {
            0 -> settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria" }
            1 -> "Student Management"
            2 -> "Attendance Management"
            3 -> "Fee Management"
            4 -> "Result Portal • Official Exams"
            else -> "AI Exams"
        }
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
                        title = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria" },
                        subtitle = if (adminEmail.isNotBlank()) "$adminName • $adminEmail" else adminName,
                        roleBadge = if (isTeacherWorkspace) "Teacher Class Workspace" else "Administrator Portal"
                    )
                    if (onBackToTeacherPortal != null) {
                        Spacer(Modifier.height(8.dp))
                        NavigationDrawerItem(
                            label = { Text("Return to Teacher Portal", fontWeight = FontWeight.SemiBold) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onBackToTeacherPortal()
                            },
                            icon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null) },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("teacher_drawer_return_portal")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    DrawerSectionLabel("Core Management")
                    navItems.forEach { item ->
                        val isSelected = subRoute == AdminSubRoute.NONE && selectedTab == item.tabIndex
                        NavigationDrawerItem(
                            label = { Text(item.label, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium) },
                            selected = isSelected,
                            onClick = {
                                if (item.tabIndex == 3) feesInitialSubTab = 0
                                selectedTab = item.tabIndex
                                subRoute = AdminSubRoute.NONE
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
                                .testTag("admin_drawer_tab_${item.tabIndex}")
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = BlueSemantic.divider
                    )
                    DrawerSectionLabel("Institute Operations")
                    subRouteNavItems.forEach { (route, label, icon) ->
                        val isSelected = subRoute == route
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    label,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontFamily = urduAwareFontFamily(label)
                                )
                            },
                            selected = isSelected,
                            onClick = {
                                subRoute = route
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(icon, contentDescription = null) },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("admin_drawer_sub_${route.name.lowercase()}")
                        )
                    }
                    if (!isTeacherWorkspace) {
                        NavigationDrawerItem(
                            label = { Text("Generate Bulk Vouchers", fontWeight = FontWeight.Medium) },
                            selected = false,
                            onClick = {
                                feesInitialSubTab = 1
                                selectedTab = 3
                                subRoute = AdminSubRoute.NONE
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("admin_drawer_bulk_vouchers")
                        )
                        NavigationDrawerItem(
                            label = { Text("EasyPaisa & Verification", fontWeight = FontWeight.Medium) },
                            selected = false,
                            onClick = {
                                feesInitialSubTab = 2
                                selectedTab = 3
                                subRoute = AdminSubRoute.NONE
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Rounded.ManageAccounts, contentDescription = null) },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("admin_drawer_easypaisa_verify")
                        )
                    }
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
                            .testTag("admin_drawer_public_portal")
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
                            .testTag("admin_drawer_sign_out")
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val compactTopBar = maxWidth < 460.dp
            var showTopOverflowMenu by remember { mutableStateOf(false) }
            val isDark = LocalThemeController.current.isDarkTheme

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    val usesDedicatedPortalHeader =
                        subRoute == AdminSubRoute.MONTHLY_REPORT_PORTAL ||
                            subRoute == AdminSubRoute.HOMEWORK_CONDUCT ||
                            subRoute == AdminSubRoute.NOTIFICATIONS ||
                            subRoute == AdminSubRoute.ABSENCE_INQUIRIES ||
                            subRoute == AdminSubRoute.REWARD_LIST_PORTAL ||
                            subRoute == AdminSubRoute.PERFORMANCE_AWARDS ||
                            subRoute == AdminSubRoute.PORTAL_BUILDER ||
                            subRoute == AdminSubRoute.DYNAMIC_PORTAL_PREVIEW ||
                            subRoute == AdminSubRoute.DEPARTMENTS ||
                            subRoute == AdminSubRoute.APPROVALS ||
                            subRoute == AdminSubRoute.AUDIT_LOGS ||
                            subRoute == AdminSubRoute.TASKS ||
                            subRoute == AdminSubRoute.INSTITUTIONAL_ANALYTICS ||
                            subRoute == AdminSubRoute.BACKUPS
                    if (!usesDedicatedPortalHeader) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                        shadowElevation = if (isDark) 2.dp else 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            TopAppBar(
                                title = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (subRoute == AdminSubRoute.NONE) {
                                            OfficialInstituteLogo(
                                                size = 36.dp,
                                                cornerRadius = 11.dp,
                                                showBorder = true,
                                                modifier = Modifier.testTag("admin_topbar_logo")
                                            )
                                            Spacer(Modifier.width(10.dp))
                                        }
                                        Column {
                                            val resolvedTopTitle = if (compactTopBar && subRoute == AdminSubRoute.NONE && selectedTab == 0) {
                                                if (isTeacherWorkspace) "JMB Teacher" else "JMB Admin"
                                            } else {
                                                topTitle
                                            }
                                            Text(
                                                text = resolvedTopTitle,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.5.sp
                                                ),
                                                fontFamily = urduAwareFontFamily(resolvedTopTitle, MaterialTheme.typography.titleMedium.fontFamily),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = adminName.ifBlank { if (isTeacherWorkspace) "Teacher" else "Administrator" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                },
                                navigationIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier.testTag("admin_hamburger_menu_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Menu,
                                                contentDescription = "Open navigation menu",
                                                modifier = Modifier.size(23.dp)
                                            )
                                        }
                                        if (subRoute != AdminSubRoute.NONE) {
                                            IconButton(
                                                onClick = { subRoute = AdminSubRoute.NONE },
                                                modifier = Modifier.testTag("admin_sub_back_button")
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                            }
                                        } else if (onBackToTeacherPortal != null) {
                                            IconButton(
                                                onClick = onBackToTeacherPortal,
                                                modifier = Modifier.testTag("teacher_workspace_back_button")
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Return to Teacher Portal")
                                            }
                                        }
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { viewModel.refreshAllData() },
                                        modifier = Modifier.testTag("admin_portal_refresh_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Refresh portal"
                                        )
                                    }
                                    IconButton(
                                        onClick = { subRoute = AdminSubRoute.NOTIFICATIONS },
                                        modifier = Modifier.testTag("admin_notices_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                val badgeCount = unreadNotifsCount.takeIf { it > 0 } ?: announcementsCount
                                                if (badgeCount > 0) {
                                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                                        Text(if (badgeCount > 99) "99+" else "$badgeCount")
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Notifications, contentDescription = "Smart notifications")
                                        }
                                    }
                                    ThemeToggleIconButton(testTag = "admin_theme_toggle_button")
                                    if (compactTopBar) {
                                        Box {
                                            IconButton(
                                                onClick = { showTopOverflowMenu = true },
                                                modifier = Modifier.testTag("admin_topbar_more_button")
                                            ) {
                                                Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                                            }
                                            DropdownMenu(
                                                expanded = showTopOverflowMenu,
                                                onDismissRequest = { showTopOverflowMenu = false }
                                            ) {
                                                if (!isTeacherWorkspace) {
                                                    DropdownMenuItem(
                                                        text = { Text("Institute Settings") },
                                                        leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                                        onClick = {
                                                            showTopOverflowMenu = false
                                                            subRoute = AdminSubRoute.SETTINGS
                                                        },
                                                        modifier = Modifier.testTag("admin_settings_button")
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text("Sign Out", color = MaterialTheme.colorScheme.error) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.AutoMirrored.Rounded.Logout,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    },
                                                    onClick = {
                                                        showTopOverflowMenu = false
                                                        AuthManager.signOut(credentialManager, scope)
                                                    },
                                                    modifier = Modifier.testTag("admin_sign_out_button")
                                                )
                                            }
                                        }
                                    } else {
                                        if (!isTeacherWorkspace) {
                                            IconButton(
                                                onClick = { subRoute = AdminSubRoute.SETTINGS },
                                                modifier = Modifier.testTag("admin_settings_button")
                                            ) {
                                                Icon(Icons.Rounded.Settings, contentDescription = "Institute settings")
                                            }
                                        }
                                        IconButton(
                                            onClick = { AuthManager.signOut(credentialManager, scope) },
                                            modifier = Modifier.testTag("admin_sign_out_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out")
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.Transparent
                                )
                            )
                            SubtleSyncProgressBar(
                                visible = feedback.isBusy,
                                testTag = "admin_global_loading_overlay"
                            )
                        }
                    }
                    }
                },
                bottomBar = {
                    if (!useRail && subRoute == AdminSubRoute.NONE) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            // Subtle sweeping soft-blue curved wave backdrop matching screenshot
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .align(Alignment.BottomCenter)
                            ) {
                                val w = size.width
                                val h = size.height
                                val wave = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(0f, h * 0.65f)
                                    cubicTo(w * 0.28f, h * 0.05f, w * 0.68f, h * 0.95f, w, h * 0.20f)
                                    lineTo(w, h)
                                    lineTo(0f, h)
                                    close()
                                }
                                drawPath(
                                    path = wave,
                                    color = if (isDark) PrimaryBlue.copy(alpha = 0.22f) else Color(0xFF60A5FA).copy(alpha = 0.35f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = if (isDark) 4.dp else 10.dp,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isDark) PrimaryBlue.copy(alpha = 0.22f) else Color(0xFFDCEAFE)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    navItems.forEach { item ->
                                        val isSelected = selectedTab == item.tabIndex
                                        val activeColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
                                        val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable { selectedTab = item.tabIndex }
                                                .padding(vertical = 2.dp)
                                                .testTag("admin_bottom_nav_${item.tabIndex}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        if (isSelected) {
                                                            if (isDark) PrimaryBlue.copy(alpha = 0.28f) else Color(0xFFDBEAFE)
                                                        } else {
                                                            Color.Transparent
                                                        }
                                                    )
                                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label,
                                                    tint = if (isSelected) activeColor else inactiveColor,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = item.shortLabel,
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) activeColor else inactiveColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Clip
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .width(if (isSelected) 20.dp else 0.dp)
                                                    .height(3.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(if (isSelected) activeColor else Color.Transparent)
                                            )
                                        }
                                    }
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
                    if (useRail && subRoute == AdminSubRoute.NONE) {
                        NavigationRail(
                            containerColor = BlueSemantic.navySidebar,
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            navItems.forEach { item ->
                                val isSelected = selectedTab == item.tabIndex
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = item.tabIndex },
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
                                    modifier = Modifier.testTag("admin_rail_nav_${item.tabIndex}"),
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
                        when (subRoute) {
                            AdminSubRoute.QR_VAULT -> {
                                val vaultStudents = (viewModel.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val vaultCards = (viewModel.studentIdCardsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val vaultClasses = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val cardUploadProgress by viewModel.idCardUploadProgress.collectAsStateWithLifecycle()
                                QrCodeVaultScreen(
                                    students = vaultStudents,
                                    cards = vaultCards,
                                    classes = vaultClasses,
                                    academicSession = settings.academicYear.ifBlank { "2026-2027" },
                                    isBusy = feedback.isBusy,
                                    initialFocusStudentId = qrVaultFocusStudentId,
                                    idCardUploadProgress = cardUploadProgress,
                                    onClearIdCardUploadProgress = { viewModel.clearIdCardUploadProgress() },
                                    onUploadStudentIdCard = { stu, session, prep, base ->
                                        viewModel.uploadStudentIdCardFile(stu, session, prep, base)
                                    },
                                    onLoadCardBytes = { card -> viewModel.loadStudentIdCardBytes(card) },
                                    onGenerateMissingCards = { list, session, base ->
                                        viewModel.generateMissingStudentIdCards(list, session, base)
                                    },
                                    onRegenerateQrToken = { card, base ->
                                        viewModel.regenerateCardQrToken(card, base)
                                    },
                                    onUpdateCardStatus = { card, status ->
                                        viewModel.updateCardStatus(card, status)
                                    },
                                    onOpenPublicVerification = { token ->
                                        onOpenCardVerification(token)
                                    },
                                )
                            }
                            AdminSubRoute.DOCUMENT_VAULT -> {
                                val docStudents = (viewModel.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val docClasses = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val docCategories by viewModel.documentCategoriesState.collectAsStateWithLifecycle()
                                val docSettings by viewModel.documentSettingsState.collectAsStateWithLifecycle()
                                val allDocs = (viewModel.studentDocumentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val uploadProgress by viewModel.documentUploadProgress.collectAsStateWithLifecycle()
                                CentralDocumentVaultScreen(
                                    students = docStudents,
                                    classes = docClasses,
                                    categories = docCategories,
                                    docSettings = docSettings,
                                    allDocuments = allDocs,
                                    academicSession = settings.academicYear.ifBlank { "2026-2027" },
                                    isBusy = feedback.isBusy,
                                    uploadProgress = uploadProgress,
                                    onClearUploadProgress = { viewModel.clearDocumentUploadProgress() },
                                    onUploadOrReplace = { stu, cat, sess, prep, notes, allowStu, replacing ->
                                        viewModel.uploadOrReplaceStudentDocument(stu, cat, sess, prep, notes, allowStu, replacing)
                                    },
                                    onReviewDocument = { doc, st, notes, reason, allowStu ->
                                        viewModel.reviewStudentDocument(doc, st, notes, reason, allowStu)
                                    },
                                    onDeleteDocument = { doc -> viewModel.deleteStudentDocument(doc) },
                                    onLoadDocumentBytes = { doc -> viewModel.loadStudentDocumentBytes(doc) },
                                    onSaveCustomCategory = { name, urdu -> viewModel.saveDocumentCategory(name, urdu) },
                                    onDeleteCustomCategory = { id -> viewModel.deleteDocumentCategory(id) },
                                    onSaveMandatoryCategories = { ids -> viewModel.saveDocumentSettings(ids) },
                                    initialFocusStudentId = docVaultFocusStudentId,
                                    onOpenScannerForStudent = { stu -> scannerStudent = stu },
                                    onOpenStorageDashboard = { subRoute = AdminSubRoute.STORAGE_MANAGEMENT },
                                )
                            }
                            AdminSubRoute.NOTIFICATIONS -> {
                                val notifs = (smartNotifsState as? UiState.Success)?.data.orEmpty()
                                val scheds = (viewModel.attendanceSchedulesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val settles = (viewModel.deadlineSettlementsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val feeCfg by viewModel.feeReminderConfigState.collectAsStateWithLifecycle()
                                val clsList = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                AdminNotificationsScreen(
                                    notifications = notifs,
                                    schedules = scheds,
                                    settlements = settles,
                                    feeConfig = feeCfg,
                                    classes = clsList,
                                    onMarkRead = { id, read -> viewModel.markNotificationRead(id, read) },
                                    onMarkAllRead = { ids -> viewModel.markAllNotificationsRead(ids) },
                                    onDeleteNotification = { id -> viewModel.deleteSmartNotification(id) },
                                    onSaveSchedule = { viewModel.saveAttendanceSchedule(it) },
                                    onDeleteSchedule = { viewModel.deleteAttendanceSchedule(it) },
                                    onSaveSettlement = { viewModel.saveDeadlineSettlement(it) },
                                    onSaveFeeConfig = { viewModel.saveFeeReminderConfig(it) },
                                    onRunSmartChecksNow = { viewModel.runSmartAutomationChecksNow(context) },
                                    onNavigateRoute = { route ->
                                        when (route) {
                                            "attendance" -> {
                                                selectedTab = 2
                                                subRoute = AdminSubRoute.NONE
                                            }
                                            "fees" -> {
                                                selectedTab = 3
                                                subRoute = AdminSubRoute.NONE
                                            }
                                            "absence_inquiries" -> subRoute = AdminSubRoute.ABSENCE_INQUIRIES
                                            "document_vault" -> subRoute = AdminSubRoute.DOCUMENT_VAULT
                                            "storage" -> subRoute = AdminSubRoute.STORAGE_MANAGEMENT
                                            else -> {}
                                        }
                                    },
                                    isBusy = feedback.isBusy,
                                    instituteName = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria (JMB)" },
                                    adminLabel = adminName.ifBlank { "Admin" },
                                    onRefresh = { viewModel.refreshAllData() },
                                    onBack = { subRoute = AdminSubRoute.NONE },
                                )
                            }
                            AdminSubRoute.ABSENCE_INQUIRIES -> {
                                val inqList = (viewModel.absenceInquiriesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val clsList = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val stuList = (viewModel.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val attList = (viewModel.attendanceState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                AdminAbsenceInquiriesScreen(
                                    inquiries = inqList,
                                    classes = clsList,
                                    students = stuList,
                                    attendance = attList,
                                    onSaveInquiry = { viewModel.saveAbsenceInquiry(it) },
                                    onDeleteInquiry = { viewModel.deleteAbsenceInquiry(it) },
                                    isBusy = feedback.isBusy,
                                    instituteName = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria (JMB)" },
                                    adminLabel = adminName.ifBlank { "Admin" },
                                    onRefresh = { viewModel.refreshAllData() },
                                    onBack = { subRoute = AdminSubRoute.NONE },
                                )
                            }
                            AdminSubRoute.STORAGE_MANAGEMENT -> {
                                val allDocs = (viewModel.studentDocumentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val foldersList = (viewModel.vaultFoldersState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val auditList = (viewModel.documentAuditLogsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val quotaCfg by viewModel.storageQuotaConfigState.collectAsStateWithLifecycle()
                                StorageDashboardScreen(
                                    documents = allDocs,
                                    folders = foldersList,
                                    auditLogs = auditList,
                                    quotaConfig = quotaCfg,
                                    onCreateFolder = { viewModel.saveVaultFolder(it) },
                                    onDeleteFolder = { viewModel.deleteVaultFolder(it) },
                                    onSaveQuotaConfig = { viewModel.saveStorageQuotaConfig(it) },
                                    onMigrateLegacyDoc = { viewModel.migrateLegacyDriveDocument(it) },
                                )
                            }
                            AdminSubRoute.REWARD_LIST_PORTAL, AdminSubRoute.PERFORMANCE_AWARDS -> {
                                val classesList = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val studentsList = (viewModel.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val subjectsList = (viewModel.subjectsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val resultsList = (viewModel.resultsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val hwList = (viewModel.homeworkRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val hwAssignList = (viewModel.homeworkAssignmentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val behList = (viewModel.behaviourRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val clnList = (viewModel.cleanlinessRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val gradingCfg by viewModel.gradingConfigState.collectAsStateWithLifecycle()
                                val rewardScoringCfg by viewModel.rewardScoringConfigState.collectAsStateWithLifecycle()
                                val savedRewards = (viewModel.savedRewardListsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                AdminRewardListPortalScreen(
                                    classes = classesList,
                                    students = studentsList,
                                    subjects = subjectsList,
                                    results = resultsList,
                                    homeworkRecords = hwList,
                                    homeworkAssignments = hwAssignList,
                                    behaviourRecords = behList,
                                    cleanlinessRecords = clnList,
                                    gradingConfig = gradingCfg,
                                    scoringConfig = rewardScoringCfg,
                                    savedRewardLists = savedRewards,
                                    defaultSession = settings.academicYear.ifBlank { "2026-2027" },
                                    isBusy = feedback.isBusy,
                                    onSaveHomeworkBatch = { viewModel.saveHomeworkBatch(it) },
                                    onSaveBehaviourBatch = { viewModel.saveBehaviourBatch(it) },
                                    onSaveCleanlinessBatch = { viewModel.saveCleanlinessBatch(it) },
                                    onSaveHomeworkAssignment = { viewModel.saveHomeworkAssignment(it) },
                                    onDeleteHomeworkAssignment = { viewModel.deleteHomeworkAssignment(it) },
                                    onSaveScoringConfig = { viewModel.saveRewardScoringConfig(it) },
                                    onSaveRewardList = { viewModel.saveRewardList(it) },
                                    onDeleteRewardList = { viewModel.deleteRewardList(it) },
                                    onSaveStudentUrduNames = { viewModel.saveStudentUrduNames(it) },
                                    onRefresh = { viewModel.refreshAllData() },
                                    onBack = { subRoute = AdminSubRoute.NONE },
                                    instituteName = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria (JMB)" },
                                )
                            }
                            AdminSubRoute.MONTHLY_REPORT_PORTAL -> {
                                val classesList = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val studentsList = (viewModel.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val subjectsList = (viewModel.subjectsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val resultsList = (viewModel.resultsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val attendanceList = (viewModel.attendanceState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val hwList = (viewModel.homeworkRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val behList = (viewModel.behaviourRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val clnList = (viewModel.cleanlinessRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val gradingCfg by viewModel.gradingConfigState.collectAsStateWithLifecycle()
                                val rewardScoringCfg by viewModel.rewardScoringConfigState.collectAsStateWithLifecycle()
                                AdminMonthlyReportPortalScreen(
                                    classes = classesList,
                                    students = studentsList,
                                    subjects = subjectsList,
                                    results = resultsList,
                                    attendance = attendanceList,
                                    homeworkRecords = hwList,
                                    behaviourRecords = behList,
                                    cleanlinessRecords = clnList,
                                    gradingConfig = gradingCfg,
                                    scoringConfig = rewardScoringCfg,
                                    defaultSession = settings.academicYear.ifBlank { "2026-2027" },
                                    instituteName = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria (JMB)" },
                                    onOpenSettings = { subRoute = AdminSubRoute.SETTINGS },
                                    onRefresh = { viewModel.refreshAllData() },
                                    onBack = { subRoute = AdminSubRoute.NONE }
                                )
                            }
                            AdminSubRoute.HOMEWORK_CONDUCT -> {
                                val classesList = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val studentsList = (viewModel.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val subjectsList = (viewModel.subjectsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val hwList = (viewModel.homeworkRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val hwAssignList = (viewModel.homeworkAssignmentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val behList = (viewModel.behaviourRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val clnList = (viewModel.cleanlinessRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                val rewardScoringCfg by viewModel.rewardScoringConfigState.collectAsStateWithLifecycle()
                                AdminHomeworkAndConductScreen(
                                    classes = classesList,
                                    students = studentsList,
                                    subjects = subjectsList,
                                    homeworkRecords = hwList,
                                    homeworkAssignments = hwAssignList,
                                    behaviourRecords = behList,
                                    cleanlinessRecords = clnList,
                                    scoringConfig = rewardScoringCfg,
                                    isBusy = feedback.isBusy,
                                    instituteName = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria (JMB)" },
                                    onSaveHomeworkBatch = { viewModel.saveHomeworkBatch(it) },
                                    onSaveBehaviourBatch = { viewModel.saveBehaviourBatch(it) },
                                    onSaveCleanlinessBatch = { viewModel.saveCleanlinessBatch(it) },
                                    onSaveHomeworkAssignment = { viewModel.saveHomeworkAssignment(it) },
                                    onDeleteHomeworkAssignment = { viewModel.deleteHomeworkAssignment(it) },
                                    onOpenClasses = { subRoute = AdminSubRoute.TEACHERS_CLASSES },
                                    onOpenStudents = {
                                        selectedTab = 1
                                        subRoute = AdminSubRoute.NONE
                                    },
                                    onOpenReports = { subRoute = AdminSubRoute.MONTHLY_REPORT_PORTAL },
                                    onOpenSettings = { subRoute = AdminSubRoute.SETTINGS },
                                    onRefresh = { viewModel.refreshAllData() },
                                    onBack = { subRoute = AdminSubRoute.NONE }
                                )
                            }
                            AdminSubRoute.ACCOUNTS -> AdminStudentAccountsScreen(
                                viewModel = viewModel,
                                instituteName = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria" },
                                onOpenStudentIdCard = { stuId ->
                                    qrVaultFocusStudentId = stuId
                                    subRoute = AdminSubRoute.QR_VAULT
                                }
                            )
                            AdminSubRoute.TEACHERS_CLASSES -> AdminTeachersClassesScreen(viewModel)
                            AdminSubRoute.EID_SKIN_COLLECTION -> EidSkinPortalRootScreen(
                                viewModel = viewModel,
                                instituteName = settings.instituteName,
                                onBackToAdmin = { subRoute = AdminSubRoute.NONE }
                            )
                            AdminSubRoute.ANNOUNCEMENTS -> AdminAnnouncementsScreen(viewModel)
                            AdminSubRoute.PORTAL_BUILDER -> AdminManagementPortalBuilderScreen(
                                portals = v26Portals,
                                departments = v26Departments,
                                auditLogs = v26AuditLogs,
                                isBusy = v26Busy,
                                instituteName = settings.instituteName,
                                onSavePortal = { p, prev -> v26ViewModel.savePortal(p, prev) },
                                onArchivePortal = { p -> v26ViewModel.archivePortal(p) },
                                onRevokeMember = { p, email -> v26ViewModel.revokeMember(p, email) },
                                onOpenPortalPreview = { p ->
                                    previewPortalId = p.id
                                    subRoute = AdminSubRoute.DYNAMIC_PORTAL_PREVIEW
                                },
                                onBack = { subRoute = AdminSubRoute.NONE }
                            )
                            AdminSubRoute.DYNAMIC_PORTAL_PREVIEW -> {
                                val hifzList by v26ViewModel.hifzLessons.collectAsStateWithLifecycle()
                                DynamicManagementPortalScreen(
                                    assignedPortals = v26Portals,
                                    initialPortalId = previewPortalId,
                                    students = (viewModel.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                    fees = (viewModel.feesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                    attendance = (viewModel.attendanceState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                    teachers = (viewModel.teachersState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                    classes = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                    homeworkRecords = (viewModel.homeworkRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                    hifzLessons = hifzList,
                                    examinations = (viewModel.examinationsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                    results = (viewModel.resultsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                    approvals = v26Approvals,
                                    tasks = v26Tasks,
                                    studentDocuments = (viewModel.studentDocumentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                    auditLogs = v26AuditLogs,
                                    instituteName = settings.instituteName,
                                    onBack = { subRoute = AdminSubRoute.PORTAL_BUILDER },
                                    onRefresh = { viewModel.refreshAllData() },
                                    onSaveHifzLesson = { v26ViewModel.saveHifzLesson(it) },
                                    onSaveTask = { t, prev -> v26ViewModel.saveTask(t, prev) },
                                    onSubmitApproval = { v26ViewModel.submitApproval(it) },
                                    onDecideApproval = { r, st, note -> v26ViewModel.decideApproval(r, st, note, "admin") },
                                    isBusy = v26Busy,
                                )
                            }
                            AdminSubRoute.DEPARTMENTS -> AdminDepartmentsScreen(
                                departments = v26Departments,
                                portals = v26Portals,
                                auditLogs = v26AuditLogs,
                                isBusy = v26Busy,
                                instituteName = settings.instituteName,
                                onSaveDepartment = { d, prev -> v26ViewModel.saveDepartment(d, prev) },
                                onBack = { subRoute = AdminSubRoute.NONE }
                            )
                            AdminSubRoute.APPROVALS -> AdminApprovalsScreen(
                                approvals = v26Approvals,
                                departments = v26Departments,
                                isBusy = v26Busy,
                                instituteName = settings.instituteName,
                                onSubmitApproval = { r -> v26ViewModel.submitApproval(r) },
                                onDecideApproval = { r, st, note -> v26ViewModel.decideApproval(r, st, note) },
                                onBack = { subRoute = AdminSubRoute.NONE }
                            )
                            AdminSubRoute.AUDIT_LOGS -> AdminAuditLogScreen(
                                auditLogs = v26AuditLogs,
                                instituteName = settings.instituteName,
                                onBack = { subRoute = AdminSubRoute.NONE }
                            )
                            AdminSubRoute.TASKS -> AdminTasksScreen(
                                tasks = v26Tasks,
                                departments = v26Departments,
                                isBusy = v26Busy,
                                instituteName = settings.instituteName,
                                onSaveTask = { t, prev -> v26ViewModel.saveTask(t, prev) },
                                onBack = { subRoute = AdminSubRoute.NONE }
                            )
                            AdminSubRoute.INSTITUTIONAL_ANALYTICS -> AdminInstitutionalAnalyticsScreen(
                                students = (viewModel.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                teachers = (viewModel.teachersState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                classes = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                attendance = (viewModel.attendanceState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                homework = (viewModel.homeworkRecordsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                results = (viewModel.resultsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                fees = (viewModel.feesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty(),
                                approvals = v26Approvals,
                                tasks = v26Tasks,
                                portals = v26Portals,
                                departments = v26Departments,
                                auditLogs = v26AuditLogs,
                                instituteName = settings.instituteName,
                                onBack = { subRoute = AdminSubRoute.NONE }
                            )
                            AdminSubRoute.BACKUPS -> AdminBackupScreen(
                                backupLogs = v26BackupLogs,
                                deliveryLogs = v26DeliveryLogs,
                                lastExportedFile = v26LastBackupFile,
                                isBusy = v26Busy,
                                instituteName = settings.instituteName,
                                onExportBackupJson = { v26ViewModel.exportBackupJson() },
                                onBack = { subRoute = AdminSubRoute.NONE }
                            )
                            AdminSubRoute.SETTINGS -> AdminInstituteSettingsScreen(
                                viewModel = viewModel,
                                muhtamimControls = v26MuhtamimControls,
                                onSaveMuhtamimConfig = { cfg, prev -> v26ViewModel.saveMuhtamimConfig(cfg, prev) },
                                onOpenPortalBuilder = { subRoute = AdminSubRoute.PORTAL_BUILDER },
                                onOpenBackups = { subRoute = AdminSubRoute.BACKUPS },
                            )
                            AdminSubRoute.NONE -> saveableStateHolder.SaveableStateProvider(key = "admin_tab_$selectedTab") {
                                when (selectedTab) {
                                    0 -> AdminDashboardTab(
                                        adminName = adminName,
                                        settings = settings,
                                        viewModel = viewModel,
                                        onNavigateTab = { selectedTab = it },
                                        onOpenFeeSubTab = { subIdx ->
                                            feesInitialSubTab = subIdx
                                            selectedTab = 3
                                        },
                                        onOpenSubRoute = {
                                            qrVaultFocusStudentId = null
                                            subRoute = it
                                        },
                                        onOpenDateSheet = {
                                            aiExamsInitialDest = ExamPortalDestination.URDU_DATE_SHEET
                                            selectedTab = 5
                                            subRoute = AdminSubRoute.NONE
                                        },
                                        onOpenPublicPortal = onOpenPublicPortal
                                    )
                                    1 -> AdminStudentsScreen(
                                        viewModel = viewModel,
                                        onOpenAccounts = { subRoute = AdminSubRoute.ACCOUNTS },
                                        onOpenStudentIdCard = { stuId ->
                                            qrVaultFocusStudentId = stuId
                                            subRoute = AdminSubRoute.QR_VAULT
                                        }
                                    )
                                    2 -> AdminAttendanceScreen(
                                        viewModel = viewModel,
                                        onOpenStudentDocuments = { stu ->
                                            docVaultFocusStudentId = stu.id
                                            subRoute = AdminSubRoute.DOCUMENT_VAULT
                                        }
                                    )
                                    3 -> AdminFeesScreen(
                                        viewModel = viewModel,
                                        instituteName = settings.instituteName,
                                        initialSubTab = feesInitialSubTab
                                    )
                                    4 -> AdminExamsScreen(viewModel = viewModel, instituteName = settings.instituteName)
                                    else -> {
                                        val examClasses = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                        val examSubjects = (viewModel.subjectsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                        val savedDateSheets = (viewModel.urduDateSheetsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
                                        AiExamsRootScreen(
                                            viewModel = aiExamsViewModel,
                                            classes = examClasses,
                                            subjects = examSubjects,
                                            savedDateSheets = savedDateSheets,
                                            defaultSession = settings.academicYear.ifBlank { "2026-2027" },
                                            isBusy = feedback.isBusy,
                                            initialDestination = aiExamsInitialDest,
                                            onSaveDateSheet = { sheet -> viewModel.saveUrduDateSheet(sheet) },
                                            onDeleteDateSheet = { sheet -> viewModel.deleteUrduDateSheet(sheet) },
                                            onBackToDashboard = {
                                                aiExamsInitialDest = ExamPortalDestination.HUB
                                                selectedTab = 0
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
        val activeScannerStudent = scannerStudent
        if (activeScannerStudent != null) {
            val scanCategories by viewModel.documentCategoriesState.collectAsStateWithLifecycle()
            CamScannerModal(
                student = activeScannerStudent,
                categories = scanCategories,
                onDismiss = { scannerStudent = null },
                onSaveScannedPdf = { category, prepared, notes, allowStudentAccess ->
                    viewModel.uploadOrReplaceStudentDocument(
                        student = activeScannerStudent,
                        category = category,
                        academicSession = settings.academicYear.ifBlank { "2026-2027" },
                        prepared = prepared,
                        notes = notes,
                        allowStudentAccess = allowStudentAccess,
                        replacingDoc = null,
                        onSuccess = { scannerStudent = null }
                    )
                }
            )
        }
    }

    com.example.ui.components.JmbPremiumLoadingOverlay(
        visible = feedback.isBusy,
        message = if (com.example.auth.AuthErrorFormatter.isUrduLocale()) "ڈیٹا محفوظ ہو رہا ہے..." else "Updating Jamiah records...",
        subtitle = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria" },
        testTag = "admin_3d_loading_overlay"
    )
}

@Composable
private fun AdminDashboardTab(
    adminName: String,
    settings: InstituteSettings,
    viewModel: AdminViewModel,
    onNavigateTab: (Int) -> Unit,
    onOpenFeeSubTab: (Int) -> Unit,
    onOpenSubRoute: (AdminSubRoute) -> Unit,
    onOpenDateSheet: () -> Unit = {},
    onOpenPublicPortal: () -> Unit = {},
) {
    val students = (viewModel.studentsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val teachers = (viewModel.teachersState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val classes = (viewModel.classesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val attendance = (viewModel.attendanceState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val fees = (viewModel.feesState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val exams = (viewModel.examinationsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val logs = (viewModel.activityLogsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()

    var logSearchQuery by remember { mutableStateOf("") }

    val analyticsSummary = remember(students, attendance, settings.academicYear) {
        com.example.data.model.AttendanceAnalyticsEngine.computeInstituteAnalytics(
            students = students,
            rawRecords = attendance,
            defaultAcademicYear = settings.academicYear
        )
    }
    val todayStats = analyticsSummary.todayStats
    val attSummary = remember(todayStats) {
        if (todayStats.markedDays > 0) {
            String.format(Locale.US, "%.1f%%", todayStats.attendancePercentage)
        } else {
            "—"
        }
    }

    val activeStudentsCount = remember(students) { students.count { it.isActive } }
    val activeTeachersCount = remember(teachers) { teachers.count { it.isActive } }
    val totalCollected = remember(fees) { fees.sumOf { it.paidAmount } }
    val totalPending = remember(fees) { fees.sumOf { it.pendingAmount } }
    val publishedExams = remember(exams) { exams.count { it.isPublished } }

    val filteredLogs = remember(logs, logSearchQuery) {
        val q = logSearchQuery.trim().lowercase()
        if (q.isBlank()) logs
        else logs.filter {
            it.action.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .testTag("admin_dashboard_lazy_column"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            InstituteHeroBanner(
                title = "Welcome Back, $adminName",
                subtitle = "${settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria" }} • Admin Control Center",
                badgeText = if (settings.isResultPortalOpen) "Result Portal OPEN" else "Result Portal CLOSED"
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMetricCard(
                    title = "Total Students",
                    value = "${students.size}",
                    subtitle = "$activeStudentsCount active accounts",
                    icon = Icons.Rounded.Groups,
                    subtitleIcon = Icons.Rounded.Groups,
                    accentColor = Color(0xFF2563EB),
                    onClick = { onNavigateTab(1) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Faculty",
                    value = "${teachers.size}",
                    subtitle = "$activeTeachersCount active teachers",
                    icon = Icons.Rounded.Person,
                    subtitleIcon = Icons.Rounded.School,
                    accentColor = Color(0xFF7C3AED),
                    onClick = { onOpenSubRoute(AdminSubRoute.TEACHERS_CLASSES) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMetricCard(
                    title = "Classes",
                    value = "${classes.size}",
                    subtitle = "Session ${settings.academicYear}",
                    icon = Icons.Rounded.Class,
                    subtitleIcon = Icons.Rounded.CalendarMonth,
                    accentColor = Color(0xFF16A34A),
                    onClick = { onOpenSubRoute(AdminSubRoute.TEACHERS_CLASSES) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Today Attendance",
                    value = attSummary,
                    subtitle = "${todayStats.presentCount} / ${todayStats.markedDays} marked today",
                    icon = Icons.Rounded.EventAvailable,
                    subtitleIcon = Icons.Rounded.BarChart,
                    accentColor = Color(0xFFEA580C),
                    onClick = { onNavigateTab(2) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMetricCard(
                    title = "Fee Collected",
                    value = formatAmount(totalCollected),
                    subtitle = "Pending: ${formatAmount(totalPending)}",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    subtitleIcon = Icons.Rounded.Payments,
                    accentColor = if (totalPending > 0) Color(0xFFD97706) else Color(0xFF0D9488),
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Examinations",
                    value = "${exams.size}",
                    subtitle = "$publishedExams published",
                    icon = Icons.Rounded.Assessment,
                    subtitleIcon = Icons.Rounded.Verified,
                    accentColor = Color(0xFF4F46E5),
                    onClick = { onNavigateTab(4) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Real-data Attendance Analytics (Donut + Monthly Line Trend)
        item {
            AttendanceOverviewChartCard(
                records = analyticsSummary.filteredRecords,
                title = "Institute Attendance Overview",
                onViewDetails = { onNavigateTab(2) }
            )
        }

        // Real-data Fee Collection Overview Bar
        item {
            FeeCollectionOverviewCard(
                fees = fees,
                onOpenFees = { onNavigateTab(3) }
            )
        }

        // Real-data Monthly Calendar (Mon-Sun grid)
        item {
            MonthlyAttendanceCalendarCard(
                records = analyticsSummary.filteredRecords,
                title = "Monthly Attendance Calendar"
            )
        }

        item {
            Text(
                text = "Quick Operations & Modules",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "Student Accounts",
                        subtitle = "Usernames, Passwords & Status",
                        icon = Icons.Rounded.ManageAccounts,
                        accent = PrimaryBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.ACCOUNTS) },
                        modifier = Modifier.weight(1f).testTag("dash_accounts_tile")
                    )
                    QuickModuleTile(
                        title = "Faculty & Classes",
                        subtitle = "Teachers, Classes & Subjects",
                        icon = Icons.Rounded.School,
                        accent = RoyalBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.TEACHERS_CLASSES) },
                        modifier = Modifier.weight(1f).testTag("dash_teachers_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "Announcements",
                        subtitle = "Post notices to portals",
                        icon = Icons.Rounded.Campaign,
                        accent = BrightBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.ANNOUNCEMENTS) },
                        modifier = Modifier.weight(1f).testTag("dash_announcements_tile")
                    )
                    QuickModuleTile(
                        title = "Portal Settings",
                        subtitle = "Open/Close Result Portal",
                        icon = Icons.Rounded.Settings,
                        accent = StatusAbsent,
                        onClick = { onOpenSubRoute(AdminSubRoute.SETTINGS) },
                        modifier = Modifier.weight(1f).testTag("dash_settings_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "Bulk Vouchers",
                        subtitle = "Generate for all students",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accent = PrimaryBlue,
                        onClick = { onOpenFeeSubTab(1) },
                        modifier = Modifier.weight(1f).testTag("dash_bulk_vouchers_tile")
                    )
                    QuickModuleTile(
                        title = "Verify EasyPaisa",
                        subtitle = "Approve & settings",
                        icon = Icons.Rounded.EventAvailable,
                        accent = StatusPresent,
                        onClick = { onOpenFeeSubTab(2) },
                        modifier = Modifier.weight(1f).testTag("dash_verify_easypaisa_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "QR CODE VAULT",
                        subtitle = "Digital ID Cards (CR80)",
                        icon = Icons.Rounded.QrCode2,
                        accent = RoyalBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.QR_VAULT) },
                        modifier = Modifier.weight(1f).testTag("dash_qr_vault_tile")
                    )
                    QuickModuleTile(
                        title = "Eid Skin Portal",
                        subtitle = "عید کی کھالوں کا حساب",
                        icon = Icons.Rounded.VolunteerActivism,
                        accent = PrimaryBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.EID_SKIN_COLLECTION) },
                        modifier = Modifier.weight(1f).testTag("dash_eid_skin_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "JMB Document Vault",
                        subtitle = "Private Vault • Scanner & Files",
                        icon = Icons.Rounded.FolderShared,
                        accent = PrimaryBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.DOCUMENT_VAULT) },
                        modifier = Modifier.weight(1f).testTag("dash_document_vault_tile")
                    )
                    QuickModuleTile(
                        title = "Result Portal",
                        subtitle = "Open public marksheets lookup",
                        icon = Icons.Rounded.Public,
                        accent = StatusPresent,
                        onClick = onOpenPublicPortal,
                        modifier = Modifier.weight(1f).testTag("dash_public_portal_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "Reward List Portal",
                        subtitle = "Exam + HW + Beh + Cln",
                        icon = Icons.Rounded.Verified,
                        accent = RoyalBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.REWARD_LIST_PORTAL) },
                        modifier = Modifier.weight(1f).testTag("dash_reward_list_portal_tile")
                    )
                    QuickModuleTile(
                        title = "Monthly Report",
                        subtitle = "7 Core Metrics • PDF",
                        icon = Icons.Rounded.Assessment,
                        accent = StatusPresent,
                        onClick = { onOpenSubRoute(AdminSubRoute.MONTHLY_REPORT_PORTAL) },
                        modifier = Modifier.weight(1f).testTag("dash_monthly_report_portal_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "Homework & Conduct",
                        subtitle = "3-Status HW • اخلاق و صفائی",
                        icon = Icons.Rounded.School,
                        accent = BrightBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.HOMEWORK_CONDUCT) },
                        modifier = Modifier.weight(1f).testTag("dash_homework_conduct_tile")
                    )
                    QuickModuleTile(
                        title = "Urdu Date Sheet",
                        subtitle = "شیڈول امتحانات • A4 PDF",
                        icon = Icons.Rounded.CalendarMonth,
                        accent = PrimaryBlue,
                        onClick = onOpenDateSheet,
                        modifier = Modifier.weight(1f).testTag("dash_date_sheet_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "Smart Notifications",
                        subtitle = "Attendance, Absent & Fee Alerts",
                        icon = Icons.Rounded.NotificationsActive,
                        accent = PrimaryBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.NOTIFICATIONS) },
                        modifier = Modifier.weight(1f).testTag("dash_smart_notifications_tile")
                    )
                    QuickModuleTile(
                        title = "Absence Inquiries",
                        subtitle = "Follow-ups & Guardian Contact",
                        icon = Icons.Rounded.SupportAgent,
                        accent = StatusAbsent,
                        onClick = { onOpenSubRoute(AdminSubRoute.ABSENCE_INQUIRIES) },
                        modifier = Modifier.weight(1f).testTag("dash_absence_inquiries_tile")
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Activities",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            BlueSearchBar(
                query = logSearchQuery,
                onQueryChange = { logSearchQuery = it },
                placeholder = "Search recent admin activities..."
            )
        }

        if (filteredLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (logs.isEmpty()) "No Activity Logs Yet" else "No Matching Logs",
                    subtitle = if (logs.isEmpty()) {
                        "Every admin update saved to Firebase will appear in this audit trail."
                    } else {
                        "Try adjusting your search query."
                    }
                )
            }
        } else {
            items(filteredLogs.take(10), key = { it.id }) { log ->
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.action, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(log.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = log.category,
                            containerColor = StatusPresentBg,
                            contentColor = StatusPresent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp, pressedElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(11.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = urduAwareFontFamily(title, MaterialTheme.typography.titleSmall.fontFamily),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = urduAwareFontFamily(subtitle, MaterialTheme.typography.labelSmall.fontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

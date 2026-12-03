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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.ui.components.GlobalLogoLoadingOverlay
import com.example.ui.components.InstituteHeroBanner
import com.example.ui.components.MonthlyAttendanceCalendarCard
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.components.SectionCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.formatAmount
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.WarningOrange
import com.example.ui.screens.admin.aiexams.AiExamsRootScreen
import com.example.ui.screens.admin.eidskin.EidSkinPortalRootScreen
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AiExamsViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AdminSubRoute {
    NONE,
    ACCOUNTS,
    TEACHERS_CLASSES,
    ANNOUNCEMENTS,
    SETTINGS,
    EID_SKIN_COLLECTION
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShellScreen(
    adminEmail: String,
    adminName: String,
    viewModel: AdminViewModel,
    onOpenPublicPortal: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val settingsState by viewModel.portalSettingsState.collectAsStateWithLifecycle()
    val announcementsCount = (viewModel.announcementsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data?.size ?: 0
    val settings = (settingsState as? UiState.Success)?.data ?: InstituteSettings()

    LaunchedEffect(feedback.message) {
        val msg = feedback.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val aiExamsViewModel: AiExamsViewModel = viewModel()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var subRoute by rememberSaveable { mutableStateOf(AdminSubRoute.NONE) }
    var feesInitialSubTab by rememberSaveable { mutableIntStateOf(0) }

    if (subRoute != AdminSubRoute.NONE) {
        BackHandler { subRoute = AdminSubRoute.NONE }
    }
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val navItems = listOf(
        "Dashboard" to Icons.Outlined.Dashboard,
        "Students" to Icons.Outlined.Groups,
        "Attendance" to Icons.Outlined.EventAvailable,
        "Fees" to Icons.Outlined.AccountBalanceWallet,
        "Exams" to Icons.Outlined.Assessment,
        "AI Exams" to Icons.Outlined.AutoAwesome,
    )

    val subRouteNavItems = listOf(
        Triple(AdminSubRoute.ACCOUNTS, "Student Accounts", Icons.Default.ManageAccounts),
        Triple(AdminSubRoute.TEACHERS_CLASSES, "Faculty & Classes", Icons.Default.School),
        Triple(AdminSubRoute.EID_SKIN_COLLECTION, "Eid Skin Portal • عید کی کھالیں", Icons.Default.VolunteerActivism),
        Triple(AdminSubRoute.ANNOUNCEMENTS, "Announcements", Icons.Default.Campaign),
        Triple(AdminSubRoute.SETTINGS, "Institute Settings", Icons.Default.Settings),
    )

    val topTitle = when (subRoute) {
        AdminSubRoute.ACCOUNTS -> "Student Accounts"
        AdminSubRoute.TEACHERS_CLASSES -> "Faculty, Classes & Subjects"
        AdminSubRoute.EID_SKIN_COLLECTION -> "عید کی کھالوں کا حساب • Eid Skin Portal"
        AdminSubRoute.ANNOUNCEMENTS -> "Announcements"
        AdminSubRoute.SETTINGS -> "Institute Settings"
        AdminSubRoute.NONE -> when (selectedTab) {
            0 -> settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria" }
            1 -> "Student Management"
            2 -> "Attendance Management"
            3 -> "Fee Management"
            4 -> "Examinations & Results"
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
                        roleBadge = "Administrator Portal"
                    )
                    Spacer(Modifier.height(10.dp))
                    DrawerSectionLabel("Core Management")
                    navItems.forEachIndexed { idx, (label, icon) ->
                        val isSelected = subRoute == AdminSubRoute.NONE && selectedTab == idx
                        NavigationDrawerItem(
                            label = { Text(label, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium) },
                            selected = isSelected,
                            onClick = {
                                if (idx == 3) feesInitialSubTab = 0
                                selectedTab = idx
                                subRoute = AdminSubRoute.NONE
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp)) },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("admin_drawer_tab_$idx")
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
                            label = { Text(label, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium) },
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
                    NavigationDrawerItem(
                        label = { Text("Generate Bulk Vouchers", fontWeight = FontWeight.Medium) },
                        selected = false,
                        onClick = {
                            feesInitialSubTab = 1
                            selectedTab = 3
                            subRoute = AdminSubRoute.NONE
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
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
                        icon = { Icon(Icons.Default.ManageAccounts, contentDescription = null) },
                        colors = drawerItemColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("admin_drawer_easypaisa_verify")
                    )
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
                            .testTag("admin_drawer_sign_out")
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
                                    if (subRoute == AdminSubRoute.NONE) {
                                        OfficialInstituteLogo(
                                            size = 34.dp,
                                            cornerRadius = 9.dp,
                                            showBorder = true,
                                            modifier = Modifier.testTag("admin_topbar_logo")
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column {
                                        Text(
                                            text = topTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Admin • $adminName",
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
                                            imageVector = Icons.Default.Menu,
                                            contentDescription = "Open navigation menu"
                                        )
                                    }
                                    if (subRoute != AdminSubRoute.NONE) {
                                        IconButton(
                                            onClick = { subRoute = AdminSubRoute.NONE },
                                            modifier = Modifier.testTag("admin_sub_back_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                        }
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { subRoute = AdminSubRoute.ANNOUNCEMENTS },
                                    modifier = Modifier.testTag("admin_notices_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (announcementsCount > 0) {
                                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                                    Text("$announcementsCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Notifications, contentDescription = "Announcements")
                                    }
                                }
                                ThemeToggleIconButton(testTag = "admin_theme_toggle_button")
                                IconButton(
                                    onClick = { subRoute = AdminSubRoute.SETTINGS },
                                    modifier = Modifier.testTag("admin_settings_button")
                                ) {
                                    Icon(Icons.Default.Settings, contentDescription = "Institute settings")
                                }
                                IconButton(
                                    onClick = { AuthManager.signOut(credentialManager, scope) },
                                    modifier = Modifier.testTag("admin_sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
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
                    if (!useRail && subRoute == AdminSubRoute.NONE) {
                        Column {
                            HorizontalDivider(color = BlueSemantic.divider)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.navigationBarsPadding()
                            ) {
                                navItems.forEachIndexed { idx, (label, icon) ->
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
                                        label = {
                                            Text(
                                                text = label,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("admin_bottom_nav_$idx"),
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
                    if (useRail && subRoute == AdminSubRoute.NONE) {
                        NavigationRail(
                            containerColor = BlueSemantic.navySidebar,
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            navItems.forEachIndexed { idx, (label, icon) ->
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
                                    modifier = Modifier.testTag("admin_rail_nav_$idx"),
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
                            AdminSubRoute.ACCOUNTS -> AdminStudentAccountsScreen(viewModel)
                            AdminSubRoute.TEACHERS_CLASSES -> AdminTeachersClassesScreen(viewModel)
                            AdminSubRoute.EID_SKIN_COLLECTION -> EidSkinPortalRootScreen(
                                viewModel = viewModel,
                                instituteName = settings.instituteName,
                                onBackToAdmin = { subRoute = AdminSubRoute.NONE }
                            )
                            AdminSubRoute.ANNOUNCEMENTS -> AdminAnnouncementsScreen(viewModel)
                            AdminSubRoute.SETTINGS -> AdminInstituteSettingsScreen(viewModel)
                            AdminSubRoute.NONE -> when (selectedTab) {
                                0 -> AdminDashboardTab(
                                    adminName = adminName,
                                    settings = settings,
                                    viewModel = viewModel,
                                    onNavigateTab = { selectedTab = it },
                                    onOpenFeeSubTab = { subIdx ->
                                        feesInitialSubTab = subIdx
                                        selectedTab = 3
                                    },
                                    onOpenSubRoute = { subRoute = it }
                                )
                                1 -> AdminStudentsScreen(
                                    viewModel = viewModel,
                                    onOpenAccounts = { subRoute = AdminSubRoute.ACCOUNTS }
                                )
                                2 -> AdminAttendanceScreen(viewModel = viewModel)
                                3 -> AdminFeesScreen(
                                    viewModel = viewModel,
                                    instituteName = settings.instituteName,
                                    initialSubTab = feesInitialSubTab
                                )
                                4 -> AdminExamsScreen(viewModel = viewModel, instituteName = settings.instituteName)
                                else -> AiExamsRootScreen(
                                    viewModel = aiExamsViewModel,
                                    onBackToDashboard = { selectedTab = 0 }
                                )
                            }
                        }
                    }
                }
            }
            GlobalLogoLoadingOverlay(
                visible = feedback.isBusy,
                message = "Syncing with Firebase...",
                testTag = "admin_global_loading_overlay"
            )
        }
    }
}

@Composable
private fun AdminDashboardTab(
    adminName: String,
    settings: InstituteSettings,
    viewModel: AdminViewModel,
    onNavigateTab: (Int) -> Unit,
    onOpenFeeSubTab: (Int) -> Unit,
    onOpenSubRoute: (AdminSubRoute) -> Unit,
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
    val attSummary = if (todayStats.markedDays > 0) {
        String.format(Locale.US, "%.1f%%", todayStats.attendancePercentage)
    } else {
        "—"
    }

    val totalCollected = fees.sumOf { it.paidAmount }
    val totalPending = fees.sumOf { it.pendingAmount }
    val publishedExams = exams.count { it.isPublished }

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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricCard(
                    title = "Total Students",
                    value = "${students.size}",
                    subtitle = "${students.count { it.isActive }} active accounts",
                    icon = Icons.Default.Groups,
                    accentColor = PrimaryBlue,
                    onClick = { onNavigateTab(1) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Faculty",
                    value = "${teachers.size}",
                    subtitle = "${teachers.count { it.isActive }} active teachers",
                    icon = Icons.Default.Person,
                    accentColor = BrightBlue,
                    onClick = { onOpenSubRoute(AdminSubRoute.TEACHERS_CLASSES) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricCard(
                    title = "Classes",
                    value = "${classes.size}",
                    subtitle = "Session ${settings.academicYear}",
                    icon = Icons.Default.Class,
                    accentColor = RoyalBlue,
                    onClick = { onOpenSubRoute(AdminSubRoute.TEACHERS_CLASSES) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Today Attendance",
                    value = attSummary,
                    subtitle = "${todayStats.presentCount} / ${todayStats.markedDays} marked today",
                    icon = Icons.Default.EventAvailable,
                    accentColor = StatusPresent,
                    onClick = { onNavigateTab(2) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricCard(
                    title = "Fee Collected",
                    value = formatAmount(totalCollected),
                    subtitle = "Pending: ${formatAmount(totalPending)}",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = if (totalPending > 0) WarningOrange else StatusPresent,
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Examinations",
                    value = "${exams.size}",
                    subtitle = "$publishedExams published",
                    icon = Icons.Default.Assessment,
                    accentColor = PrimaryBlue,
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
                        icon = Icons.Default.ManageAccounts,
                        accent = PrimaryBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.ACCOUNTS) },
                        modifier = Modifier.weight(1f).testTag("dash_accounts_tile")
                    )
                    QuickModuleTile(
                        title = "Faculty & Classes",
                        subtitle = "Teachers, Classes & Subjects",
                        icon = Icons.Default.School,
                        accent = RoyalBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.TEACHERS_CLASSES) },
                        modifier = Modifier.weight(1f).testTag("dash_teachers_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "Announcements",
                        subtitle = "Post notices to portals",
                        icon = Icons.Default.Campaign,
                        accent = BrightBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.ANNOUNCEMENTS) },
                        modifier = Modifier.weight(1f).testTag("dash_announcements_tile")
                    )
                    QuickModuleTile(
                        title = "Portal Settings",
                        subtitle = "Open/Close Result Portal",
                        icon = Icons.Default.Settings,
                        accent = StatusAbsent,
                        onClick = { onOpenSubRoute(AdminSubRoute.SETTINGS) },
                        modifier = Modifier.weight(1f).testTag("dash_settings_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "Bulk Vouchers",
                        subtitle = "Generate for all students",
                        icon = Icons.Default.AccountBalanceWallet,
                        accent = PrimaryBlue,
                        onClick = { onOpenFeeSubTab(1) },
                        modifier = Modifier.weight(1f).testTag("dash_bulk_vouchers_tile")
                    )
                    QuickModuleTile(
                        title = "Verify EasyPaisa",
                        subtitle = "Approve & settings",
                        icon = Icons.Default.EventAvailable,
                        accent = StatusPresent,
                        onClick = { onOpenFeeSubTab(2) },
                        modifier = Modifier.weight(1f).testTag("dash_verify_easypaisa_tile")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleTile(
                        title = "Eid Skin Portal",
                        subtitle = "عید کی کھالوں کا حساب • PDF Report",
                        icon = Icons.Default.VolunteerActivism,
                        accent = PrimaryBlue,
                        onClick = { onOpenSubRoute(AdminSubRoute.EID_SKIN_COLLECTION) },
                        modifier = Modifier.fillMaxWidth().testTag("dash_eid_skin_tile")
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
                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

package com.example.ui.screens.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.AuthManager
import com.example.data.model.InstituteSettings
import com.example.data.model.Student
import com.example.ui.components.DrawerBrandHeader
import com.example.ui.components.DrawerSectionLabel
import com.example.ui.components.DrawerThemeToggleRow
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.JmbAnimatedMiniIcon
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.components.RotatingOfficialLogoLoader
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.compactDrawerWidth
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.viewmodel.PortalLoginMode
import kotlinx.coroutines.launch

@Composable
fun SplashScreen() {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Main JMB Logo: strictly stationary (no rotation, bounce, float, or scale)
                OfficialInstituteLogo(
                    size = 156.dp,
                    cornerRadius = 28.dp,
                    modifier = Modifier.testTag("splash_institute_logo")
                )
                Spacer(Modifier.height(10.dp))
                // Separate small madrasah logo icon below moving smoothly on one axis like a 3D globe
                JmbAnimatedMiniIcon(
                    badgeSize = 50.dp,
                    testTag = "splash_jmb_mini_icon"
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Jamiah Muhammadia Badaria",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Ilm • Amal • Islah",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeScreen(
    settings: InstituteSettings,
    onOpenPublicResultPortal: () -> Unit,
    onOpenCardVerification: () -> Unit = {},
    onAuthSuccess: () -> Unit,
    portalLoginMode: PortalLoginMode = PortalLoginMode.STUDENT,
    onSelectLoginMode: (PortalLoginMode) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val isDark = LocalThemeController.current.isDarkTheme
    var authError by remember { mutableStateOf<String?>(null) }
    var authErrorRetryable by remember { mutableStateOf(false) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var selectedPortalTab by rememberSaveable {
        mutableIntStateOf(
            when (portalLoginMode) {
                PortalLoginMode.ADMIN -> 1
                PortalLoginMode.TEACHER -> 2
                PortalLoginMode.MUHTAMIM -> 3
                PortalLoginMode.DEPARTMENT_HEAD -> 4
                else -> 0
            }
        )
    }

    val currentMode = when (selectedPortalTab) {
        1 -> PortalLoginMode.ADMIN
        2 -> PortalLoginMode.TEACHER
        3 -> PortalLoginMode.MUHTAMIM
        4 -> PortalLoginMode.DEPARTMENT_HEAD
        else -> PortalLoginMode.STUDENT
    }
    val activePortalTitle = when (selectedPortalTab) {
        1 -> "Administrator Login"
        2 -> "Teacher Portal Login"
        3 -> "Muhtamim Portal Login"
        4 -> "Management Portal Login"
        else -> "Student Portal Login"
    }
    val activePortalSubtitle = when (selectedPortalTab) {
        1 -> "Authorized administrator Google verification"
        2 -> "Assigned faculty class & Hifz workspace"
        3 -> "Executive Madrasah leadership access"
        4 -> "Department head & staff authorized portal"
        else -> "Connected automatically to institute cloud"
    }

    BackHandler(enabled = drawerState.isOpen && !isAuthLoading) {
        scope.launch { drawerState.close() }
    }

    val instituteTitle = settings.instituteName.ifBlank { "Jamiah Muhammadia Badaria" }
    val instituteTagline = settings.tagline.ifBlank { "Center for Islamic & Modern Academic Excellence" }

    val primaryInk = if (isDark) PureWhite else Color(0xFF0A2240)
    val secondaryInk = if (isDark) Color(0xFFBBD4F5) else Color(0xFF1D3B63)
    val mutedInk = if (isDark) Color(0xFFA7BBD4) else Color(0xFF445D79)
    val topBarSurface = if (isDark) Color(0xFF0E213F).copy(alpha = 0.94f) else PureWhite.copy(alpha = 0.92f)
    val frostedCardBg = if (isDark) Color(0xFF112340).copy(alpha = 0.94f) else PureWhite.copy(alpha = 0.94f)
    val frostedCardBorder = if (isDark) Color(0xFF284776) else Color(0xFFCBE0FA)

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
                        title = instituteTitle,
                        subtitle = instituteTagline,
                        roleBadge = "Institute Portal"
                    )
                    Spacer(Modifier.height(8.dp))
                    DrawerSectionLabel("Portals & Navigation")
                    NavigationDrawerItem(
                        label = { Text("Student Portal Login") },
                        selected = selectedPortalTab == 0,
                        onClick = {
                            selectedPortalTab = 0
                            authError = null
                            onSelectLoginMode(PortalLoginMode.STUDENT)
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Default.School, contentDescription = null) },
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("welcome_drawer_student_login")
                    )
                    NavigationDrawerItem(
                        label = { Text("Administrator Login") },
                        selected = selectedPortalTab == 1,
                        onClick = {
                            selectedPortalTab = 1
                            authError = null
                            onSelectLoginMode(PortalLoginMode.ADMIN)
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("welcome_drawer_admin_login")
                    )
                    NavigationDrawerItem(
                        label = { Text("Public Online Result Portal") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenPublicResultPortal()
                        },
                        icon = { Icon(Icons.Default.Public, contentDescription = null) },
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("welcome_drawer_public_portal")
                    )
                    NavigationDrawerItem(
                        label = { Text("Verify Student ID Card (QR)") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenCardVerification()
                        },
                        icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("welcome_drawer_verify_id_card")
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    DrawerSectionLabel("Appearance")
                    DrawerThemeToggleRow()
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Exact layered blue-wave & icy-white canvas backdrop matching provided theme
            WelcomeBackgroundDecorLayer(isDark = isDark)

            Column(modifier = Modifier.fillMaxSize()) {
                // Clean centered top app bar with hamburger left, title center, sun/theme right
                Surface(
                    color = topBarSurface,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(54.dp)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("welcome_hamburger_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open navigation menu",
                                tint = if (isDark) Color(0xFF93C5FD) else Color(0xFF0E3872),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = instituteTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = primaryInk,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        ThemeToggleIconButton(
                            testTag = "welcome_theme_toggle_button",
                            tintOverride = if (isDark) Color(0xFF93C5FD) else Color(0xFF0E3872)
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 580.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .padding(bottom = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Hero Islamic Skyline + Hanging Golden Lanterns + Official High-Res Jamiah Logo
                        IslamicSkylineHeroSection(
                            isDark = isDark,
                            logoResId = R.drawable.logo_jamiah_official,
                            logoSize = 148.dp
                        )

                        Spacer(Modifier.height(4.dp))

                        OrnamentalDiamondDivider(
                            lineColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4F91),
                            diamondColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF0C2E5E)
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = instituteTitle,
                            fontSize = 23.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = instituteTagline,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = secondaryInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        Spacer(Modifier.height(6.dp))

                        OrnamentalDiamondDivider(
                            lineColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4F91),
                            diamondColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF0C2E5E)
                        )

                        Spacer(Modifier.height(10.dp))

                        AcademicYearPillChip(
                            academicYear = settings.academicYear,
                            instituteName = instituteTitle,
                            isDark = isDark
                        )

                        Spacer(Modifier.height(16.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Frosted Login Header Card with Official High-Res Logo + Vertical Divider
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = frostedCardBg,
                                border = BorderStroke(1.dp, frostedCardBorder),
                                shadowElevation = 6.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    com.example.ui.components.OfficialInstituteLogo(
                                        size = 64.dp,
                                        cornerRadius = 14.dp,
                                        showBorder = true,
                                        modifier = Modifier.testTag("welcome_portal_logo")
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(1.5.dp)
                                            .height(50.dp)
                                            .background(
                                                if (isDark) Color(0xFF60A5FA) else Color(0xFF123B72)
                                            )
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activePortalTitle,
                                            fontSize = 19.sp,
                                            lineHeight = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryInk
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = activePortalSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = mutedInk
                                        )
                                    }
                                }
                            }

                            // Side-by-Side Student Login / Admin Login Toggle Cards
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                WelcomeModeToggleTile(
                                    label = "Student Login",
                                    icon = Icons.Default.School,
                                    selected = selectedPortalTab == 0,
                                    isDark = isDark,
                                    onClick = {
                                        if (isAuthLoading) return@WelcomeModeToggleTile
                                        selectedPortalTab = 0
                                        authError = null
                                        authErrorRetryable = false
                                        onSelectLoginMode(PortalLoginMode.STUDENT)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("welcome_student_tab")
                                )
                                WelcomeModeToggleTile(
                                    label = "Admin Login",
                                    icon = Icons.Default.ManageAccounts,
                                    selected = selectedPortalTab == 1,
                                    isDark = isDark,
                                    onClick = {
                                        if (isAuthLoading) return@WelcomeModeToggleTile
                                        selectedPortalTab = 1
                                        authError = null
                                        authErrorRetryable = false
                                        onSelectLoginMode(PortalLoginMode.ADMIN)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("welcome_admin_tab")
                                )
                            }

                            // Additional Authorized Portals: Teacher, Muhtamim & Management
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple(2, "Teacher", PortalLoginMode.TEACHER),
                                    Triple(3, "Muhtamim", PortalLoginMode.MUHTAMIM),
                                    Triple(4, "Management", PortalLoginMode.DEPARTMENT_HEAD),
                                ).forEach { (tabIdx, chipLabel, mode) ->
                                    val selected = selectedPortalTab == tabIdx
                                    Surface(
                                        onClick = {
                                            if (isAuthLoading) return@Surface
                                            selectedPortalTab = tabIdx
                                            authError = null
                                            authErrorRetryable = false
                                            onSelectLoginMode(mode)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("welcome_portal_chip_${chipLabel.lowercase()}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) {
                                            if (isDark) Color(0xFF1E3A6D) else Color(0xFF0C2E5E)
                                        } else {
                                            frostedCardBg
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color(0xFFD4AF37) else frostedCardBorder
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                            Text(
                                                text = chipLabel,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (selected) PureWhite else primaryInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Two Side-by-Side Feature Cards
                            if (selectedPortalTab == 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    WelcomeFeatureMiniCard(
                                        icon = Icons.Default.VerifiedUser,
                                        title = "Private Profile",
                                        subtitle = "Your records only",
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                    WelcomeFeatureMiniCard(
                                        icon = Icons.Default.CloudSync,
                                        title = "Live Sync",
                                        subtitle = "Attendance, Fees & Marks",
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    WelcomeFeatureMiniCard(
                                        icon = Icons.Default.AdminPanelSettings,
                                        title = "Server Verified",
                                        subtitle = "Strict Firebase RBAC",
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                    WelcomeFeatureMiniCard(
                                        icon = Icons.Default.Lock,
                                        title = "Protected Access",
                                        subtitle = "Authorized Admin Only",
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (authError != null) {
                                ErrorNoticeCard(
                                    message = authError!!,
                                    retryLabel = if (com.example.auth.AuthErrorFormatter.isUrduLocale()) "دوبارہ کوشش کریں" else "Retry",
                                    onRetry = if (authErrorRetryable) {
                                        {
                                            authError = null
                                            authErrorRetryable = false
                                            retryNonce += 1
                                        }
                                    } else {
                                        null
                                    },
                                    testTag = "welcome_auth_error_card"
                                )
                            }

                            // Frosted White Google Sign-In Pill Button
                            val signInButtonLabel = when (selectedPortalTab) {
                                1 -> "Administrator Sign in with Google"
                                2 -> "Teacher Sign in with Google"
                                3 -> "Muhtamim Sign in with Google"
                                4 -> "Management Sign in with Google"
                                else -> "Student Sign in with Google"
                            }
                            val signInButtonTag = when (selectedPortalTab) {
                                1 -> "admin_google_sign_in_button"
                                2 -> "teacher_google_sign_in_button"
                                3 -> "muhtamim_google_sign_in_button"
                                4 -> "management_google_sign_in_button"
                                else -> "student_google_sign_in_button"
                            }
                            FrostedGoogleSignInPillButton(
                                label = signInButtonLabel,
                                testTag = signInButtonTag,
                                isDark = isDark,
                                retryNonce = retryNonce,
                                onLoadingChange = { loading -> isAuthLoading = loading },
                                onAuthFailureInfo = { info ->
                                    authErrorRetryable = info.isRetryable || info.isNetworkError || info.isTimeout
                                },
                                onAuthSuccess = {
                                    onSelectLoginMode(currentMode)
                                    authError = null
                                    authErrorRetryable = false
                                    onAuthSuccess()
                                },
                                onAuthError = { err ->
                                    authError = err
                                }
                            )

                            // Public Online Result Portal Frosted Card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = frostedCardBg,
                                border = BorderStroke(1.dp, frostedCardBorder),
                                shadowElevation = 6.dp
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AssignmentTurnedIn,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF60A5FA) else Color(0xFF0C2E5E),
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Public Online Result Portal",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = primaryInk,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                StatusPill(
                                                    text = if (settings.isResultPortalOpen) "OPEN" else "CLOSED",
                                                    containerColor = if (settings.isResultPortalOpen) {
                                                        Color(0xFF0E7A42)
                                                    } else {
                                                        StatusAbsentBg
                                                    },
                                                    contentColor = if (settings.isResultPortalOpen) {
                                                        PureWhite
                                                    } else {
                                                        StatusAbsent
                                                    }
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Check published examination marksheets by Roll Number and download official PDF certificates without signing in.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = secondaryInk
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(14.dp))

                                    DeepNavyGradientPillButton(
                                        text = "Search Examination Results",
                                        icon = Icons.Default.Search,
                                        onClick = onOpenPublicResultPortal,
                                        modifier = Modifier.testTag("open_public_result_portal_button")
                                    )

                                    Spacer(Modifier.height(10.dp))

                                    OutlinedButton(
                                        onClick = onOpenCardVerification,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.2.dp, if (isDark) Color(0xFF60A5FA) else Color(0xFF0097B2)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("open_card_verification_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCodeScanner,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF60A5FA) else Color(0xFF0C2E5E),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Verify Student ID Card (QR)",
                                            color = if (isDark) Color(0xFF60A5FA) else Color(0xFF0C2E5E),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        OrnamentalDiamondDivider(
                            lineColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4F91),
                            diamondColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF0C2E5E)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "© $instituteTitle",
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryInk,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Centered premium 3D Y-axis flipping logo overlay during active authentication
            com.example.ui.components.JmbPremiumLoadingOverlay(
                visible = isAuthLoading,
                message = com.example.auth.AuthErrorFormatter.portalConnectingMessage(
                    when (selectedPortalTab) {
                        1 -> "Admin Portal"
                        2 -> "Teacher Portal"
                        3 -> "Muhtamim Portal"
                        4 -> "Management Portal"
                        else -> "Student Portal"
                    }
                ),
                subtitle = instituteTitle,
                testTag = "welcome_auth_loading_overlay"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentAccountClaimScreen(
    email: String,
    displayName: String,
    isLoading: Boolean,
    errorMessage: String?,
    onClaim: (username: String, rollNumber: String, accessCode: String) -> Unit,
    onOpenPublicPortal: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var username by remember { mutableStateOf("") }
    var rollNumber by remember { mutableStateOf("") }
    var accessCode by remember { mutableStateOf("") }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Student Account Verification", style = MaterialTheme.typography.titleMedium) },
                actions = { ThemeToggleIconButton(testTag = "claim_theme_toggle_button") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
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
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OfficialInstituteLogo(size = 56.dp, cornerRadius = 14.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Link Your Student Account",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Signed in as $displayName ($email)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Enter the Username, Roll Number, and Access Code assigned by the Jamiah Muhammadia Badaria administration to link your student portal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))

                    if (errorMessage != null) {
                        ErrorNoticeCard(message = errorMessage)
                        Spacer(Modifier.height(12.dp))
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Student Username") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("claim_username_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rollNumber,
                        onValueChange = { rollNumber = it },
                        label = { Text("Roll Number (e.g. JMB-101)") },
                        leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("claim_roll_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = accessCode,
                        onValueChange = { accessCode = it },
                        label = { Text("Access Code / Initial Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("claim_code_input")
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { onClaim(username, rollNumber, accessCode) },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("claim_submit_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            RotatingOfficialLogoLoader(size = 22.dp, testTag = "claim_loading_logo")
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Link Student Portal")
                    }
                }

                OutlinedButton(
                    onClick = onOpenPublicPortal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_public_portal_button")
                ) {
                    Text("Open Public Online Result Portal")
                }

                OutlinedButton(
                    onClick = {
                        AuthManager.signOut(credentialManager, scope)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out & Switch Google Account")
                }
            }

            com.example.ui.components.JmbPremiumLoadingOverlay(
                visible = isLoading,
                message = if (com.example.auth.AuthErrorFormatter.isUrduLocale()) "طالب علم کا اکاؤنٹ لنک ہو رہا ہے..." else "Linking student account...",
                subtitle = "Jamiah Muhammadia Badaria",
                testTag = "claim_loading_overlay"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDeactivatedScreen(student: Student) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Jamiah Muhammadia Badaria", style = MaterialTheme.typography.titleMedium) },
                actions = { ThemeToggleIconButton(testTag = "deactivated_theme_toggle_button") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            SectionCard(modifier = Modifier.widthIn(max = 500.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OfficialInstituteLogo(size = 76.dp, cornerRadius = 18.dp)
                    Spacer(Modifier.height(14.dp))
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Account Deactivated",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${student.name} (Roll: ${student.rollNumber}), your portal access has been temporarily deactivated by the administration.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    OutlinedButton(
                        onClick = { AuthManager.signOut(credentialManager, scope) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("deactivated_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAccessDeniedScreen(
    email: String,
    message: String,
    onSwitchToStudentPortal: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Administrator Access", style = MaterialTheme.typography.titleMedium) },
                actions = { ThemeToggleIconButton(testTag = "admin_denied_theme_toggle_button") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            SectionCard(modifier = Modifier.widthIn(max = 520.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OfficialInstituteLogo(size = 84.dp, cornerRadius = 20.dp)
                    Spacer(Modifier.height(16.dp))
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Administrator Access Denied",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    if (email.isNotBlank()) {
                        Text(
                            text = "Signed in as $email",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onSwitchToStudentPortal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("switch_to_student_portal_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.School, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Continue to Student Portal")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { AuthManager.signOut(credentialManager, scope) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_denied_sign_out_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out & Switch Account")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherAccessDeniedScreen(
    email: String,
    message: String,
    onSwitchToStudentPortal: () -> Unit,
    onSwitchToAdminPortal: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Teacher Portal Access", style = MaterialTheme.typography.titleMedium) },
                actions = { ThemeToggleIconButton(testTag = "teacher_denied_theme_toggle_button") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            SectionCard(modifier = Modifier.widthIn(max = 520.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OfficialInstituteLogo(size = 84.dp, cornerRadius = 20.dp)
                    Spacer(Modifier.height(16.dp))
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Teacher Access Not Approved",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    if (email.isNotBlank()) {
                        Text(
                            text = "Signed in as $email",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onSwitchToStudentPortal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("teacher_denied_switch_student_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.School, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Continue to Student Portal")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { AuthManager.signOut(credentialManager, scope) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("teacher_denied_sign_out_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out & Switch Account")
                    }
                }
            }
        }
    }
}

@Composable
fun SessionResolvingScreen(message: String = "Loading Jamiah Muhammadia Badaria...") {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            com.example.ui.components.Jmb3DFlipLogoLoader(
                size = 96.dp,
                message = message,
                modifier = Modifier.padding(24.dp),
                testTag = "session_resolving_rotating_logo"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionErrorScreen(
    message: String,
    isNetworkError: Boolean = false,
    isTimeout: Boolean = false,
    onRetry: () -> Unit,
    onOpenPublicPortal: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isUrdu = com.example.auth.AuthErrorFormatter.isUrduLocale()
    val heading = when {
        isTimeout -> if (isUrdu) "رابطے کا وقت ختم ہو گیا" else "Connection Timed Out"
        isNetworkError -> if (isUrdu) "انٹرنیٹ کنکشن کی خرابی" else "Network Connection Error"
        else -> if (isUrdu) "تصدیق میں مسئلہ آیا" else "Verification Failed"
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Jamiah Muhammadia Badaria", style = MaterialTheme.typography.titleMedium) },
                actions = { ThemeToggleIconButton(testTag = "session_error_theme_toggle_button") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .testTag("session_error_screen"),
            contentAlignment = Alignment.Center
        ) {
            SectionCard(modifier = Modifier.widthIn(max = 520.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OfficialInstituteLogo(size = 80.dp, cornerRadius = 18.dp)
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    ErrorNoticeCard(
                        message = message,
                        retryLabel = if (isUrdu) "دوبارہ کوشش کریں" else "Retry",
                        onRetry = onRetry,
                        testTag = "session_error_notice_card"
                    )
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("session_error_retry_button")
                    ) {
                        Text(if (isUrdu) "دوبارہ تصدیق کریں" else "Retry Verification")
                    }
                    OutlinedButton(
                        onClick = onOpenPublicPortal,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("session_error_public_portal_button")
                    ) {
                        Text(if (isUrdu) "پبلک رزلٹ پورٹل" else "Open Public Result Portal")
                    }
                    OutlinedButton(
                        onClick = { AuthManager.signOut(credentialManager, scope) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("session_error_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isUrdu) "سائن آؤٹ کریں" else "Sign Out & Switch Account")
                    }
                }
            }
        }
    }
}

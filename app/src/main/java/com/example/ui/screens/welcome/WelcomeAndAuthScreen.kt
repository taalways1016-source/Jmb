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
    onAuthSuccess: () -> Unit,
    portalLoginMode: PortalLoginMode = PortalLoginMode.STUDENT,
    onSelectLoginMode: (PortalLoginMode) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val isDark = LocalThemeController.current.isDarkTheme
    var authError by remember { mutableStateOf<String?>(null) }
    var selectedPortalTab by rememberSaveable {
        mutableIntStateOf(if (portalLoginMode == PortalLoginMode.ADMIN) 1 else 0)
    }

    BackHandler(enabled = drawerState.isOpen) {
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
                                tint = if (isDark) Color(0xFF93C5FD) else Color(0xFF0E3872)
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
                        // Hero Islamic Skyline + Hanging Golden Lanterns + User-Provided Crest Logo
                        IslamicSkylineHeroSection(
                            isDark = isDark,
                            logoResId = R.drawable.logo_jamiah_login_crest,
                            logoSize = 152.dp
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
                            // Frosted Login Header Card with User-Provided Logo + Vertical Divider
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
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_jamiah_login_crest),
                                        contentDescription = "Jamiah Muhammadia Badaria Crest",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(66.dp)
                                            .testTag("welcome_portal_logo")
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
                                            text = if (selectedPortalTab == 0) "Student Portal Login" else "Administrator Login",
                                            fontSize = 19.sp,
                                            lineHeight = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryInk
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = if (selectedPortalTab == 0) {
                                                "Connected automatically to institute cloud"
                                            } else {
                                                "Authorized administrator Google verification"
                                            },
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
                                        selectedPortalTab = 0
                                        authError = null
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
                                        selectedPortalTab = 1
                                        authError = null
                                        onSelectLoginMode(PortalLoginMode.ADMIN)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("welcome_admin_tab")
                                )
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
                                ErrorNoticeCard(message = authError!!)
                            }

                            // Frosted White Google Sign-In Pill Button
                            if (selectedPortalTab == 0) {
                                FrostedGoogleSignInPillButton(
                                    label = "Student Sign in with Google",
                                    testTag = "student_google_sign_in_button",
                                    isDark = isDark,
                                    onAuthSuccess = {
                                        onSelectLoginMode(PortalLoginMode.STUDENT)
                                        authError = null
                                        onAuthSuccess()
                                    },
                                    onAuthError = { err -> authError = err }
                                )
                            } else {
                                FrostedGoogleSignInPillButton(
                                    label = "Administrator Sign in with Google",
                                    testTag = "admin_google_sign_in_button",
                                    isDark = isDark,
                                    onAuthSuccess = {
                                        onSelectLoginMode(PortalLoginMode.ADMIN)
                                        authError = null
                                        onAuthSuccess()
                                    },
                                    onAuthError = { err -> authError = err }
                                )
                            }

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
            RotatingOfficialLogoLoader(
                size = 92.dp,
                message = message,
                modifier = Modifier.padding(24.dp),
                testTag = "session_resolving_rotating_logo"
            )
        }
    }
}

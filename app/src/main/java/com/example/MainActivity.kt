package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.AuthManager
import com.example.data.repository.InstituteRepository
import com.example.ui.screens.admin.AdminShellScreen
import com.example.ui.screens.publicportal.PublicResultPortalScreen
import com.example.ui.screens.student.StudentPortalScreen
import com.example.ui.screens.welcome.AdminAccessDeniedScreen
import com.example.ui.screens.welcome.SessionResolvingScreen
import com.example.ui.screens.welcome.SplashScreen
import com.example.ui.screens.welcome.StudentAccountClaimScreen
import com.example.ui.screens.welcome.StudentDeactivatedScreen
import com.example.ui.screens.welcome.WelcomeScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamiahTheme
import com.example.ui.theme.ThemeController
import com.example.ui.theme.ThemePreferencesRepository
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.PortalLoginMode
import com.example.ui.viewmodel.SessionRoleState
import com.example.ui.viewmodel.SessionViewModel
import com.example.ui.viewmodel.StudentPortalViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val themePrefs = remember(context) {
                ThemePreferencesRepository(context.applicationContext)
            }
            val themeMode by themePrefs.themeModeFlow.collectAsStateWithLifecycle(
                initialValue = AppThemeMode.SYSTEM
            )
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> systemDark
            }

            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            val themeController = remember(themeMode, isDark) {
                ThemeController(
                    themeMode = themeMode,
                    isDarkTheme = isDark,
                    onToggleTheme = {
                        scope.launch { themePrefs.toggleTheme(isDark) }
                    },
                    onSelectThemeMode = { mode ->
                        scope.launch { themePrefs.setThemeMode(mode) }
                    }
                )
            }

            JamiahTheme(
                darkTheme = isDark,
                themeController = themeController
            ) {
                JamiahAppRoot()
            }
        }
    }
}

@Composable
fun JamiahAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val sessionViewModel: SessionViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SessionViewModel(InstituteRepository(db))
            }
        }
    )

    val roleState by sessionViewModel.roleState.collectAsStateWithLifecycle()
    val portalLoginMode by sessionViewModel.portalLoginMode.collectAsStateWithLifecycle()
    val portalSettings by sessionViewModel.portalSettings.collectAsStateWithLifecycle()
    val publicExams by sessionViewModel.publicExams.collectAsStateWithLifecycle()
    val publicPortalState by sessionViewModel.publicPortalState.collectAsStateWithLifecycle()
    val claimState by sessionViewModel.claimState.collectAsStateWithLifecycle()

    var showPublicPortal by rememberSaveable { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        AuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
        delay(1800L)
        showSplash = false
    }

    if (showSplash) {
        SplashScreen()
        return
    }

    if (showPublicPortal) {
        PublicResultPortalScreen(
            settings = portalSettings,
            exams = publicExams,
            uiState = publicPortalState,
            onSelectExam = sessionViewModel::selectPublicExam,
            onRollQueryChange = sessionViewModel::updateRollNumberQuery,
            onSearch = sessionViewModel::searchPublicResult,
            onBack = { showPublicPortal = false }
        )
        return
    }

    when (val state = roleState) {
        is SessionRoleState.Unauthenticated -> {
            WelcomeScreen(
                settings = portalSettings,
                onOpenPublicResultPortal = { showPublicPortal = true },
                onAuthSuccess = {},
                portalLoginMode = portalLoginMode,
                onSelectLoginMode = sessionViewModel::setPortalLoginMode
            )
        }

        is SessionRoleState.Resolving -> {
            SessionResolvingScreen("Verifying Jamiah Muhammadia Badaria credentials...")
        }

        is SessionRoleState.Admin -> {
            key(state.uid) {
                val adminViewModel: AdminViewModel = viewModel(
                    key = "admin_${state.uid}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            AdminViewModel(InstituteRepository(db), state.uid)
                        }
                    }
                )
                AdminShellScreen(
                    adminEmail = state.email,
                    adminName = state.displayName,
                    viewModel = adminViewModel,
                    onOpenPublicPortal = { showPublicPortal = true }
                )
            }
        }

        is SessionRoleState.AdminAccessDenied -> {
            AdminAccessDeniedScreen(
                email = state.email,
                message = state.message,
                onSwitchToStudentPortal = { sessionViewModel.setPortalLoginMode(PortalLoginMode.STUDENT) }
            )
        }

        is SessionRoleState.StudentActive -> {
            key(state.uid) {
                val studentViewModel: StudentPortalViewModel = viewModel(
                    key = "student_${state.uid}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            StudentPortalViewModel(InstituteRepository(db), state.uid)
                        }
                    }
                )
                StudentPortalScreen(
                    initialStudent = state.student,
                    viewModel = studentViewModel,
                    onOpenPublicPortal = { showPublicPortal = true }
                )
            }
        }

        is SessionRoleState.StudentDeactivated -> {
            StudentDeactivatedScreen(student = state.student)
        }

        is SessionRoleState.StudentUnlinked -> {
            StudentAccountClaimScreen(
                email = state.email,
                displayName = state.displayName,
                isLoading = claimState.first,
                errorMessage = claimState.second,
                onClaim = sessionViewModel::claimStudentAccount,
                onOpenPublicPortal = { showPublicPortal = true }
            )
        }

        is SessionRoleState.Error -> {
            StudentAccountClaimScreen(
                email = "",
                displayName = "Student",
                isLoading = claimState.first,
                errorMessage = state.message,
                onClaim = sessionViewModel::claimStudentAccount,
                onOpenPublicPortal = { showPublicPortal = true }
            )
        }
    }
}

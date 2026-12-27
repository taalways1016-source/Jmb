package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.content.ContextCompat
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
import com.example.data.model.StudentIdCardHelper
import com.example.ui.screens.admin.AdminShellScreen
import com.example.ui.screens.admin.AdminWelcomeScreen
import com.example.ui.screens.publicportal.PublicCardVerificationScreen
import com.example.ui.screens.publicportal.PublicResultPortalScreen
import com.example.ui.screens.student.StudentPortalScreen
import com.example.ui.screens.welcome.AdminAccessDeniedScreen
import com.example.ui.screens.welcome.SessionResolvingScreen
import com.example.ui.screens.welcome.SplashScreen
import com.example.ui.screens.welcome.StudentAccountClaimScreen
import com.example.ui.screens.welcome.StudentDeactivatedScreen
import com.example.ui.screens.welcome.TeacherAccessDeniedScreen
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
import com.example.notifications.JmbAutomationWorker
import com.example.notifications.JmbFirebaseMessagingService
import com.example.notifications.JmbNotificationHelper
import com.example.util.UrduDateSheetFontProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var incomingVerifyToken by mutableStateOf<String?>(null)
    private var incomingNavRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UrduDateSheetFontProvider.ensureInitialized(this)
        JmbNotificationHelper.ensureChannels(this)
        configureAppCheck(this, intent)
        incomingVerifyToken = extractVerifyTokenFromIntent(intent)
        incomingNavRoute = intent?.getStringExtra(JmbNotificationHelper.EXTRA_NAV_ROUTE)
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
                JamiahAppRoot(
                    deepLinkVerifyToken = incomingVerifyToken,
                    onConsumeDeepLinkToken = { incomingVerifyToken = null },
                    deepLinkNavRoute = incomingNavRoute,
                    onConsumeDeepLinkNavRoute = { incomingNavRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractVerifyTokenFromIntent(intent)?.let { token ->
            incomingVerifyToken = token
        }
        intent.getStringExtra(JmbNotificationHelper.EXTRA_NAV_ROUTE)?.let { route ->
            incomingNavRoute = route
        }
    }

    private fun extractVerifyTokenFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return StudentIdCardHelper.extractVerificationToken(data.toString())
            ?: data.lastPathSegment?.takeIf { StudentIdCardHelper.extractVerificationToken(it) != null }
    }
}

@Composable
fun JamiahAppRoot(
    deepLinkVerifyToken: String? = null,
    onConsumeDeepLinkToken: () -> Unit = {},
    deepLinkNavRoute: String? = null,
    onConsumeDeepLinkNavRoute: () -> Unit = {},
) {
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
    val cardVerificationState by sessionViewModel.cardVerificationState.collectAsStateWithLifecycle()
    val dismissedAdminWelcomeUid by sessionViewModel.dismissedAdminWelcomeUid.collectAsStateWithLifecycle()
    val claimState by sessionViewModel.claimState.collectAsStateWithLifecycle()

    var showPublicPortal by rememberSaveable { mutableStateOf(false) }
    var showCardVerification by rememberSaveable { mutableStateOf(false) }
    var activeVerifyToken by rememberSaveable { mutableStateOf<String?>(null) }
    var showSplash by rememberSaveable { mutableStateOf(deepLinkVerifyToken == null) }

    LaunchedEffect(deepLinkVerifyToken) {
        if (!deepLinkVerifyToken.isNullOrBlank()) {
            activeVerifyToken = deepLinkVerifyToken
            showCardVerification = true
            showSplash = false
            onConsumeDeepLinkToken()
        }
    }

    LaunchedEffect(roleState) {
        if (roleState is SessionRoleState.Unauthenticated) {
            sessionViewModel.resetAdminWelcomeSession()
        }
    }

    LaunchedEffect(Unit) {
        AuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
        delay(350L)
        showSplash = false
    }

    if (showSplash) {
        SplashScreen()
        return
    }

    if (showCardVerification) {
        PublicCardVerificationScreen(
            state = cardVerificationState,
            initialToken = activeVerifyToken,
            onInputChanged = sessionViewModel::updateVerificationInput,
            onVerify = sessionViewModel::verifyCardByToken,
            onBack = {
                showCardVerification = false
                activeVerifyToken = null
                sessionViewModel.clearVerificationState()
            }
        )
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
                onOpenCardVerification = {
                    activeVerifyToken = null
                    showCardVerification = true
                },
                onAuthSuccess = {},
                portalLoginMode = portalLoginMode,
                onSelectLoginMode = sessionViewModel::setPortalLoginMode
            )
        }

        is SessionRoleState.Resolving -> {
            SessionResolvingScreen("Verifying Jamiah Muhammadia Badaria credentials...")
        }

        is SessionRoleState.Admin -> {
            StaffNotificationSetupEffect(uid = state.uid, role = "admin")
            if (dismissedAdminWelcomeUid != state.uid && deepLinkNavRoute.isNullOrBlank()) {
                AdminWelcomeScreen(
                    adminName = state.displayName,
                    onEnterDashboard = { sessionViewModel.dismissAdminWelcomeForUid(state.uid) }
                )
            } else {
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
                        onOpenPublicPortal = { showPublicPortal = true },
                        onOpenCardVerification = { token ->
                            activeVerifyToken = token
                            showCardVerification = true
                        },
                        initialDeepLinkRoute = deepLinkNavRoute,
                        onConsumeDeepLinkRoute = onConsumeDeepLinkNavRoute,
                    )
                }
            }
        }

        is SessionRoleState.AdminAccessDenied -> {
            AdminAccessDeniedScreen(
                email = state.email,
                message = state.message,
                onSwitchToStudentPortal = { sessionViewModel.setPortalLoginMode(PortalLoginMode.STUDENT) }
            )
        }

        is SessionRoleState.MuhtamimActive -> {
            StaffNotificationSetupEffect(uid = state.uid, role = "muhtamim")
            key("muhtamim_${state.uid}") {
                val execViewModel: AdminViewModel = viewModel(
                    key = "muhtamim_vm_${state.uid}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            AdminViewModel(
                                repository = InstituteRepository(FirebaseFirestore.getInstance(databaseId)),
                                currentUserId = state.uid,
                            )
                        }
                    }
                )
                val v26Vm: com.example.ui.viewmodel.InstitutionalV26ViewModel = viewModel(
                    key = "muhtamim_v26_vm_${state.uid}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            com.example.ui.viewmodel.InstitutionalV26ViewModel(
                                context = app,
                                isAdmin = false,
                                isExecutive = true,
                            )
                        }
                    }
                )
                val v26Busy by v26Vm.isBusy.collectAsStateWithLifecycle()
                V26ToastEffect(v26Vm)
                val stu by execViewModel.studentsState.collectAsStateWithLifecycle()
                val tch by execViewModel.teachersState.collectAsStateWithLifecycle()
                val cls by execViewModel.classesState.collectAsStateWithLifecycle()
                val att by execViewModel.attendanceState.collectAsStateWithLifecycle()
                val hw by execViewModel.homeworkRecordsState.collectAsStateWithLifecycle()
                val res by execViewModel.resultsState.collectAsStateWithLifecycle()
                val fee by execViewModel.feesState.collectAsStateWithLifecycle()
                val ann by execViewModel.announcementsState.collectAsStateWithLifecycle()
                val depts by v26Vm.departments.collectAsStateWithLifecycle()
                val portals by v26Vm.portals.collectAsStateWithLifecycle()
                val approvals by v26Vm.approvals.collectAsStateWithLifecycle()
                val tasks by v26Vm.tasks.collectAsStateWithLifecycle()
                val auditLogs by v26Vm.auditLogs.collectAsStateWithLifecycle()
                com.example.ui.screens.admin.MuhtamimPortalScreen(
                    displayName = state.displayName,
                    instituteName = portalSettings.instituteName,
                    students = (stu as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    teachers = (tch as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    classes = (cls as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    departments = depts,
                    portals = portals,
                    attendance = (att as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    homework = (hw as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    results = (res as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    fees = (fee as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    approvals = approvals,
                    tasks = tasks,
                    announcements = (ann as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    auditLogs = auditLogs,
                    onDecideApproval = { r, st, note -> v26Vm.decideApproval(r, st, note, "muhtamim") },
                    onSubmitApproval = { r -> v26Vm.submitApproval(r) },
                    onSignOut = { com.google.firebase.auth.FirebaseAuth.getInstance().signOut() },
                    onRefresh = { execViewModel.refreshAllData() },
                    isBusy = v26Busy,
                )
            }
        }

        is SessionRoleState.DepartmentHeadActive -> {
            StaffNotificationSetupEffect(uid = state.uid, role = "department_head")
            key("dept_head_${state.uid}") {
                val deptVm: AdminViewModel = viewModel(
                    key = "dept_head_vm_${state.uid}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            AdminViewModel(
                                repository = InstituteRepository(FirebaseFirestore.getInstance(databaseId)),
                                currentUserId = state.uid,
                            )
                        }
                    }
                )
                val v26Vm: com.example.ui.viewmodel.InstitutionalV26ViewModel = viewModel(
                    key = "dept_head_v26_vm_${state.uid}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            com.example.ui.viewmodel.InstitutionalV26ViewModel(
                                context = app,
                                isAdmin = false,
                                isExecutive = false,
                            )
                        }
                    }
                )
                val v26Busy by v26Vm.isBusy.collectAsStateWithLifecycle()
                V26ToastEffect(v26Vm)
                val portals by v26Vm.portals.collectAsStateWithLifecycle()
                val assigned = remember(portals, state.uid, state.email) {
                    com.example.data.model.RoleAccessEvaluator.assignedActivePortals(portals, state.uid, state.email)
                }
                val stu by deptVm.studentsState.collectAsStateWithLifecycle()
                val tch by deptVm.teachersState.collectAsStateWithLifecycle()
                val cls by deptVm.classesState.collectAsStateWithLifecycle()
                val fee by deptVm.feesState.collectAsStateWithLifecycle()
                val att by deptVm.attendanceState.collectAsStateWithLifecycle()
                val hw by deptVm.homeworkRecordsState.collectAsStateWithLifecycle()
                val exams by deptVm.examinationsState.collectAsStateWithLifecycle()
                val res by deptVm.resultsState.collectAsStateWithLifecycle()
                val docs by deptVm.studentDocumentsState.collectAsStateWithLifecycle()
                val hifz by v26Vm.hifzLessons.collectAsStateWithLifecycle()
                val approvals by v26Vm.approvals.collectAsStateWithLifecycle()
                val tasks by v26Vm.tasks.collectAsStateWithLifecycle()
                com.example.ui.screens.admin.DynamicManagementPortalScreen(
                    assignedPortals = assigned,
                    students = (stu as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    fees = (fee as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    attendance = (att as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    teachers = (tch as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    classes = (cls as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    homeworkRecords = (hw as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    hifzLessons = hifz,
                    examinations = (exams as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    results = (res as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    approvals = approvals,
                    tasks = tasks,
                    studentDocuments = (docs as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                    instituteName = portalSettings.instituteName,
                    onBack = { com.google.firebase.auth.FirebaseAuth.getInstance().signOut() },
                    onRefresh = { deptVm.refreshAllData() },
                    onSaveHifzLesson = { v26Vm.saveHifzLesson(it) },
                    onSaveTask = { t, prev -> v26Vm.saveTask(t, prev) },
                    onSubmitApproval = { v26Vm.submitApproval(it) },
                    onDecideApproval = { r, st, note -> v26Vm.decideApproval(r, st, note, "department_head") },
                    isBusy = v26Busy,
                )
            }
        }

        is SessionRoleState.TeacherActive -> {
            StaffNotificationSetupEffect(uid = state.uid, role = "teacher")
            key("teacher_${state.uid}_${state.teacher.id}") {
                val assigned = state.teacher.assignedClasses
                val teacherViewModel: AdminViewModel = viewModel(
                    key = "teacher_${state.uid}_${state.teacher.id}_${assigned.joinToString(",")}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            AdminViewModel(
                                repository = InstituteRepository(db),
                                currentUserId = state.uid,
                                assignedClassIds = assigned,
                                isTeacherRole = true,
                            )
                        }
                    }
                )
                var openWorkspace by remember { mutableStateOf(!deepLinkNavRoute.isNullOrBlank()) }
                if (openWorkspace) {
                    AdminShellScreen(
                        adminEmail = state.email,
                        adminName = state.displayName,
                        viewModel = teacherViewModel,
                        onOpenPublicPortal = { showPublicPortal = true },
                        onOpenCardVerification = { token ->
                            activeVerifyToken = token
                            showCardVerification = true
                        },
                        initialDeepLinkRoute = deepLinkNavRoute,
                        onConsumeDeepLinkRoute = onConsumeDeepLinkNavRoute,
                        onBackToTeacherPortal = { openWorkspace = false },
                    )
                } else {
                    val v26Vm: com.example.ui.viewmodel.InstitutionalV26ViewModel = viewModel(
                        key = "teacher_v26_vm_${state.uid}_${state.teacher.id}",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                com.example.ui.viewmodel.InstitutionalV26ViewModel(
                                    context = app,
                                    isAdmin = false,
                                    isExecutive = false,
                                )
                            }
                        }
                    )
                    val v26Busy by v26Vm.isBusy.collectAsStateWithLifecycle()
                    V26ToastEffect(v26Vm)
                    val cls by teacherViewModel.classesState.collectAsStateWithLifecycle()
                    val stu by teacherViewModel.studentsState.collectAsStateWithLifecycle()
                    val att by teacherViewModel.attendanceState.collectAsStateWithLifecycle()
                    val hw by teacherViewModel.homeworkRecordsState.collectAsStateWithLifecycle()
                    val notifs by teacherViewModel.smartNotificationsState.collectAsStateWithLifecycle()
                    val plans by v26Vm.lessonPlans.collectAsStateWithLifecycle()
                    val syllabus by v26Vm.syllabusProgress.collectAsStateWithLifecycle()
                    val hifz by v26Vm.hifzLessons.collectAsStateWithLifecycle()
                    val timetable by v26Vm.timetable.collectAsStateWithLifecycle()
                    val approvals by v26Vm.approvals.collectAsStateWithLifecycle()
                    com.example.ui.screens.admin.TeacherPortalScreen(
                        teacher = state.teacher,
                        classes = (cls as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                        students = (stu as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                        attendance = (att as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                        homework = (hw as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                        lessonPlans = plans,
                        syllabusProgress = syllabus,
                        hifzLessons = hifz,
                        timetable = timetable,
                        notifications = (notifs as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty(),
                        approvals = approvals,
                        instituteName = portalSettings.instituteName,
                        onOpenClassWorkspace = { openWorkspace = true },
                        onSaveLessonPlan = { v26Vm.saveLessonPlan(it) },
                        onSaveSyllabus = { v26Vm.saveSyllabusProgress(it) },
                        onSaveHifzLesson = { v26Vm.saveHifzLesson(it) },
                        onSubmitLeave = { v26Vm.submitApproval(it) },
                        onSignOut = { com.google.firebase.auth.FirebaseAuth.getInstance().signOut() },
                        onRefresh = { teacherViewModel.refreshAllData() },
                        isBusy = v26Busy,
                    )
                }
            }
        }

        is SessionRoleState.TeacherAccessDenied -> {
            TeacherAccessDeniedScreen(
                email = state.email,
                message = state.message,
                onSwitchToStudentPortal = { sessionViewModel.setPortalLoginMode(PortalLoginMode.STUDENT) },
                onSwitchToAdminPortal = { sessionViewModel.setPortalLoginMode(PortalLoginMode.ADMIN) }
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
                            StudentPortalViewModel(InstituteRepository(db), state.uid, state.student.id)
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
            com.example.ui.screens.welcome.SessionErrorScreen(
                message = state.message,
                isNetworkError = state.isNetworkError,
                isTimeout = state.isTimeout,
                onRetry = sessionViewModel::retrySessionVerification,
                onOpenPublicPortal = { showPublicPortal = true }
            )
        }
    }
}

@Composable
private fun StaffNotificationSetupEffect(uid: String, role: String) {
    val context = LocalContext.current
    var askedForUid by rememberSaveable(uid) { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(uid, role) {
        JmbAutomationWorker.schedulePeriodicChecks(context.applicationContext)
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                JmbFirebaseMessagingService.saveTokenForCurrentUser(context.applicationContext, token, role)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedForUid) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedForUid = true
                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun V26ToastEffect(vm: com.example.ui.viewmodel.InstitutionalV26ViewModel) {
    val context = LocalContext.current
    val msg by vm.toastMessage.collectAsStateWithLifecycle()
    LaunchedEffect(msg) {
        val text = msg ?: return@LaunchedEffect
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        vm.clearToast()
    }
}

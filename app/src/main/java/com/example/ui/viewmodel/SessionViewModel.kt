package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthManager.authStateFlow
import com.example.data.model.InstituteSettings
import com.example.data.model.PublicCardVerification
import com.example.data.model.PublicExam
import com.example.data.model.PublicResult
import com.example.data.model.Student
import com.example.data.model.StudentIdCardHelper
import com.example.data.model.Teacher
import com.example.data.remote.extractFirestoreMessage
import com.example.data.repository.InstituteRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PortalLoginMode {
    AUTO,
    STUDENT,
    TEACHER,
    MUHTAMIM,
    DEPARTMENT_HEAD,
    ADMIN
}

sealed interface SessionRoleState {
    data object Unauthenticated : SessionRoleState
    data object Resolving : SessionRoleState
    data class Admin(
        val uid: String,
        val email: String,
        val displayName: String,
        val isSuperAdmin: Boolean = false,
    ) : SessionRoleState
    data class AdminAccessDenied(val uid: String, val email: String, val message: String) : SessionRoleState
    data class MuhtamimActive(
        val uid: String,
        val email: String,
        val displayName: String,
    ) : SessionRoleState
    data class DepartmentHeadActive(
        val uid: String,
        val email: String,
        val displayName: String,
    ) : SessionRoleState
    data class TeacherActive(
        val uid: String,
        val email: String,
        val displayName: String,
        val teacher: Teacher,
    ) : SessionRoleState
    data class TeacherAccessDenied(val uid: String, val email: String, val message: String) : SessionRoleState
    data class StudentActive(val uid: String, val student: Student) : SessionRoleState
    data class StudentDeactivated(val uid: String, val student: Student) : SessionRoleState
    data class StudentUnlinked(val uid: String, val email: String, val displayName: String) : SessionRoleState
    data class Error(
        val message: String,
        val isNetworkError: Boolean = false,
        val isTimeout: Boolean = false,
        val isRetryable: Boolean = true,
    ) : SessionRoleState
}

data class PublicPortalUiState(
    val selectedExamId: String = "",
    val rollNumberQuery: String = "",
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val result: PublicResult? = null,
    val errorMessage: String? = null,
)

data class PublicCardVerificationUiState(
    val tokenInput: String = "",
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val verification: PublicCardVerification? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModel(
    private val repository: InstituteRepository,
    private val auth: FirebaseAuth = Firebase.auth,
) : ViewModel() {

    private val _portalLoginMode = MutableStateFlow(PortalLoginMode.AUTO)
    val portalLoginMode: StateFlow<PortalLoginMode> = _portalLoginMode.asStateFlow()

    private val _sessionRetryTrigger = MutableStateFlow(0)

    fun setPortalLoginMode(mode: PortalLoginMode) {
        _portalLoginMode.value = mode
    }

    fun retrySessionVerification() {
        _sessionRetryTrigger.value += 1
    }

    val portalSettings: StateFlow<InstituteSettings> = repository.observePortalSettings()
        .catch { e ->
            Log.w(TAG, "Error observing portal settings", e)
            emit(InstituteSettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = InstituteSettings()
        )

    val publicExams: StateFlow<List<PublicExam>> = portalSettings
        .flatMapLatest { settings ->
            if (settings.isResultPortalOpen) repository.observePublicExams() else flowOf(emptyList())
        }
        .catch { e ->
            Log.w(TAG, "Error observing public exams", e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val currentUser: StateFlow<FirebaseUser?> = auth.authStateFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = auth.currentUser
        )

    val roleState: StateFlow<SessionRoleState> = combine(
        currentUser,
        portalLoginMode,
        _sessionRetryTrigger
    ) { user, mode, _ ->
        user to mode
    }.flatMapLatest { (user, mode) ->
        if (user == null) {
            flowOf(SessionRoleState.Unauthenticated)
        } else {
            resolveAuthenticatedFlow(user, mode)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = if (auth.currentUser == null) SessionRoleState.Unauthenticated else SessionRoleState.Resolving
    )

    private fun resolveAuthenticatedFlow(user: FirebaseUser, mode: PortalLoginMode) = kotlinx.coroutines.flow.flow {
        emit(SessionRoleState.Resolving)
        val initialOutcome = try {
            kotlinx.coroutines.withTimeout(com.example.auth.AuthErrorFormatter.AUTH_TIMEOUT_MS) {
                resolveInitialRole(user, mode)
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            val info = com.example.auth.AuthErrorFormatter.format(e)
            emit(
                SessionRoleState.Error(
                    message = info.message,
                    isNetworkError = info.isNetworkError,
                    isTimeout = info.isTimeout,
                    isRetryable = info.isRetryable,
                )
            )
            return@flow
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val info = com.example.auth.AuthErrorFormatter.format(e)
            emit(
                SessionRoleState.Error(
                    message = info.message,
                    isNetworkError = info.isNetworkError,
                    isTimeout = info.isTimeout,
                    isRetryable = info.isRetryable,
                )
            )
            return@flow
        }

        if (initialOutcome != null) {
            emit(initialOutcome)
            return@flow
        }

        repository.observeMyStudentProfile(user.uid)
            .map { student ->
                when {
                    student == null -> SessionRoleState.StudentUnlinked(
                        uid = user.uid,
                        email = user.email ?: "",
                        displayName = user.displayName ?: "Student"
                    )
                    !student.isActive -> SessionRoleState.StudentDeactivated(user.uid, student)
                    else -> {
                        repository.syncStudentUserBinding(user.uid, student)
                        SessionRoleState.StudentActive(user.uid, student)
                    }
                }
            }
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                val info = com.example.auth.AuthErrorFormatter.format(error)
                emit(
                    SessionRoleState.Error(
                        message = info.message.ifBlank { extractFirestoreMessage(error, "Unable to load your student account.") },
                        isNetworkError = info.isNetworkError,
                        isTimeout = info.isTimeout,
                        isRetryable = info.isRetryable,
                    )
                )
            }
            .collect { emit(it) }
    }

    private suspend fun resolveInitialRole(user: FirebaseUser, mode: PortalLoginMode): SessionRoleState? {
        val isAdmin = repository.isCurrentUserAdmin(user.uid, user.email, user.displayName)
        if (mode == PortalLoginMode.ADMIN && !isAdmin) {
            return SessionRoleState.AdminAccessDenied(
                uid = user.uid,
                email = user.email ?: "",
                message = "Access denied. Only an authorized Jamiah Muhammadia Badaria administrator can access Admin Dashboard."
            )
        }

        if (isAdmin && (mode == PortalLoginMode.AUTO || mode == PortalLoginMode.ADMIN)) {
            repository.ensureAdminPortalInitialized(user.uid, user.email, user.displayName)
            val isSuper = repository.isCurrentUserSuperAdmin(user.uid, user.email)
            return SessionRoleState.Admin(
                uid = user.uid,
                email = user.email ?: "",
                displayName = user.displayName ?: "Administrator",
                isSuperAdmin = isSuper,
            )
        }

        if (mode == PortalLoginMode.MUHTAMIM || mode == PortalLoginMode.DEPARTMENT_HEAD || (mode == PortalLoginMode.AUTO && !isAdmin)) {
            val staffRole = repository.resolveInstitutionalStaffRole(user.uid, user.email, user.displayName)
            when (staffRole?.first) {
                "muhtamim" -> if (mode == PortalLoginMode.AUTO || mode == PortalLoginMode.MUHTAMIM) {
                    return SessionRoleState.MuhtamimActive(
                        uid = user.uid,
                        email = user.email ?: "",
                        displayName = staffRole.second.ifBlank { user.displayName ?: "Muhtamim" },
                    )
                }
                "department_head" -> if (mode == PortalLoginMode.AUTO || mode == PortalLoginMode.DEPARTMENT_HEAD) {
                    return SessionRoleState.DepartmentHeadActive(
                        uid = user.uid,
                        email = user.email ?: "",
                        displayName = staffRole.second.ifBlank { user.displayName ?: "Department Head" },
                    )
                }
            }
            if (mode == PortalLoginMode.MUHTAMIM) {
                return SessionRoleState.AdminAccessDenied(
                    uid = user.uid,
                    email = user.email ?: "",
                    message = "Access denied. Your account is not assigned the Muhtamim role by the Jamiah administrator."
                )
            }
            if (mode == PortalLoginMode.DEPARTMENT_HEAD) {
                return SessionRoleState.AdminAccessDenied(
                    uid = user.uid,
                    email = user.email ?: "",
                    message = "Access denied. Your account is not assigned as a Department Head or Management Portal member."
                )
            }
        }

        if (mode == PortalLoginMode.TEACHER || (mode == PortalLoginMode.AUTO && !isAdmin)) {
            val activeTeacher = repository.resolveActiveTeacher(user.uid, user.email, user.displayName)
            if (activeTeacher != null) {
                return SessionRoleState.TeacherActive(
                    uid = user.uid,
                    email = user.email ?: "",
                    displayName = activeTeacher.name.ifBlank { user.displayName ?: "Teacher" },
                    teacher = activeTeacher,
                )
            }
            if (mode == PortalLoginMode.TEACHER) {
                return SessionRoleState.TeacherAccessDenied(
                    uid = user.uid,
                    email = user.email ?: "",
                    message = "Access denied. Your Google email is not linked to an active Teacher record. Ask the Jamiah administrator to add your email in Faculty & Classes."
                )
            }
        }

        repository.ensureStudentUserDoc(user.uid, user.email, user.displayName)
        repository.tryAutoClaimStudentByEmail(user.uid, user.email)
        return null
    }

    private val _claimState = MutableStateFlow<Pair<Boolean, String?>>(false to null)
    val claimState: StateFlow<Pair<Boolean, String?>> = _claimState.asStateFlow()

    fun claimStudentAccount(username: String, rollNumber: String, accessCode: String) {
        if (_claimState.value.first) return // Prevent duplicate submissions
        viewModelScope.launch {
            _claimState.value = true to null
            var errorMsg: String? = null
            try {
                val res = kotlinx.coroutines.withTimeout(com.example.auth.AuthErrorFormatter.AUTH_TIMEOUT_MS) {
                    repository.claimStudentAccount(username, rollNumber, accessCode)
                }
                res.onFailure { e ->
                    errorMsg = com.example.auth.AuthErrorFormatter.format(e).message
                        .ifBlank { extractFirestoreMessage(e, "Failed to link student account.") }
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                errorMsg = com.example.auth.AuthErrorFormatter.format(e).message
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMsg = com.example.auth.AuthErrorFormatter.format(e).message
            } finally {
                _claimState.value = false to errorMsg
            }
        }
    }

    fun clearClaimError() {
        _claimState.value = _claimState.value.first to null
    }

    // --- PUBLIC RESULT PORTAL ---

    private val _publicPortalState = MutableStateFlow(PublicPortalUiState())
    val publicPortalState: StateFlow<PublicPortalUiState> = _publicPortalState.asStateFlow()

    fun selectPublicExam(examId: String) {
        _publicPortalState.value = _publicPortalState.value.copy(
            selectedExamId = examId,
            errorMessage = null
        )
    }

    fun updateRollNumberQuery(query: String) {
        _publicPortalState.value = _publicPortalState.value.copy(
            rollNumberQuery = query,
            errorMessage = null
        )
    }

    fun searchPublicResult() {
        val current = _publicPortalState.value
        val roll = current.rollNumberQuery.trim()
        if (roll.isBlank()) {
            _publicPortalState.value = current.copy(
                errorMessage = "براہِ کرم اپنا رول نمبر درج کریں۔"
            )
            return
        }
        viewModelScope.launch {
            _publicPortalState.value = current.copy(
                isSearching = true,
                errorMessage = null
            )
            repository.searchPublicResultByRollNumber(roll)
                .onSuccess { res ->
                    _publicPortalState.value = _publicPortalState.value.copy(
                        isSearching = false,
                        hasSearched = true,
                        result = res,
                        errorMessage = if (res == null) NOT_FOUND_URDU_MESSAGE else null
                    )
                }
                .onFailure { e ->
                    val rawMsg = e.localizedMessage
                    val displayMsg = if (!rawMsg.isNullOrBlank() && rawMsg.contains("closed", ignoreCase = true)) {
                        rawMsg
                    } else {
                        NOT_FOUND_URDU_MESSAGE
                    }
                    _publicPortalState.value = _publicPortalState.value.copy(
                        isSearching = false,
                        hasSearched = true,
                        result = null,
                        errorMessage = displayMsg
                    )
                }
        }
    }

    // --- PUBLIC CARD QR VERIFICATION (NO LOGIN REQUIRED) ---

    private val _cardVerificationState = MutableStateFlow(PublicCardVerificationUiState())
    val cardVerificationState: StateFlow<PublicCardVerificationUiState> = _cardVerificationState.asStateFlow()

    fun updateVerificationInput(input: String) {
        _cardVerificationState.value = _cardVerificationState.value.copy(
            tokenInput = input,
            errorMessage = null,
        )
    }

    fun verifyCardByToken(rawInput: String) {
        val cleaned = rawInput.trim()
        if (cleaned.isBlank()) {
            _cardVerificationState.value = PublicCardVerificationUiState(
                tokenInput = "",
                isLoading = false,
                hasSearched = true,
                verification = null,
                errorMessage = "Please scan a student QR code or enter a valid verification token.",
            )
            return
        }
        val extracted = StudentIdCardHelper.extractVerificationToken(cleaned)
        if (extracted == null) {
            _cardVerificationState.value = PublicCardVerificationUiState(
                tokenInput = cleaned,
                isLoading = false,
                hasSearched = true,
                verification = null,
                errorMessage = "Invalid QR code or verification token format.",
            )
            return
        }
        viewModelScope.launch {
            _cardVerificationState.value = PublicCardVerificationUiState(
                tokenInput = cleaned,
                isLoading = true,
                hasSearched = false,
            )
            repository.lookupPublicCardVerification(extracted)
                .onSuccess { record ->
                    _cardVerificationState.value = PublicCardVerificationUiState(
                        tokenInput = cleaned,
                        isLoading = false,
                        hasSearched = true,
                        verification = record,
                        errorMessage = if (record == null) {
                            "No student ID card matches this QR code. It may have been regenerated or deleted."
                        } else {
                            null
                        },
                    )
                }
                .onFailure { e ->
                    _cardVerificationState.value = PublicCardVerificationUiState(
                        tokenInput = cleaned,
                        isLoading = false,
                        hasSearched = true,
                        verification = null,
                        errorMessage = extractFirestoreMessage(e, "Unable to verify ID card right now. Please check your internet connection."),
                    )
                }
        }
    }

    fun clearVerificationState() {
        _cardVerificationState.value = PublicCardVerificationUiState()
    }

    // --- ONE-TIME-PER-LOGIN ADMIN WELCOME SCREEN TRACKING ---

    private val _dismissedAdminWelcomeUid = MutableStateFlow<String?>(null)
    val dismissedAdminWelcomeUid: StateFlow<String?> = _dismissedAdminWelcomeUid.asStateFlow()

    fun dismissAdminWelcomeForUid(uid: String) {
        _dismissedAdminWelcomeUid.value = uid
    }

    fun resetAdminWelcomeSession() {
        _dismissedAdminWelcomeUid.value = null
    }

    private companion object {
        const val TAG = "SessionVM"
        const val NOT_FOUND_URDU_MESSAGE =
            "معذرت! اس رول نمبر کا کوئی نتیجہ موجود نہیں۔ براہِ کرم اپنا رول نمبر درست درج کریں۔"
    }
}

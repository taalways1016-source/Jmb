package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthManager.authStateFlow
import com.example.data.model.InstituteSettings
import com.example.data.model.PublicExam
import com.example.data.model.PublicResult
import com.example.data.model.Student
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
    ADMIN
}

sealed interface SessionRoleState {
    data object Unauthenticated : SessionRoleState
    data object Resolving : SessionRoleState
    data class Admin(val uid: String, val email: String, val displayName: String) : SessionRoleState
    data class AdminAccessDenied(val uid: String, val email: String, val message: String) : SessionRoleState
    data class StudentActive(val uid: String, val student: Student) : SessionRoleState
    data class StudentDeactivated(val uid: String, val student: Student) : SessionRoleState
    data class StudentUnlinked(val uid: String, val email: String, val displayName: String) : SessionRoleState
    data class Error(val message: String) : SessionRoleState
}

data class PublicPortalUiState(
    val selectedExamId: String = "",
    val rollNumberQuery: String = "",
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val result: PublicResult? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModel(
    private val repository: InstituteRepository,
    private val auth: FirebaseAuth = Firebase.auth,
) : ViewModel() {

    private val _portalLoginMode = MutableStateFlow(PortalLoginMode.AUTO)
    val portalLoginMode: StateFlow<PortalLoginMode> = _portalLoginMode.asStateFlow()

    fun setPortalLoginMode(mode: PortalLoginMode) {
        _portalLoginMode.value = mode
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

    val roleState: StateFlow<SessionRoleState> = combine(currentUser, portalLoginMode) { user, mode ->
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
        val isAdmin = repository.isCurrentUserAdmin(user.uid, user.email, user.displayName)
        if (mode == PortalLoginMode.ADMIN && !isAdmin) {
            emit(
                SessionRoleState.AdminAccessDenied(
                    uid = user.uid,
                    email = user.email ?: "",
                    message = "Access denied. Only an authorized Jamiah Muhammadia Badaria administrator can access Admin Dashboard."
                )
            )
            return@flow
        }

        if (isAdmin && mode != PortalLoginMode.STUDENT) {
            repository.ensureAdminPortalInitialized(user.uid, user.email, user.displayName)
            emit(
                SessionRoleState.Admin(
                    uid = user.uid,
                    email = user.email ?: "",
                    displayName = user.displayName ?: "Administrator"
                )
            )
            return@flow
        }

        repository.ensureStudentUserDoc(user.uid, user.email, user.displayName)
        repository.tryAutoClaimStudentByEmail(user.uid, user.email)

        repository.observeMyStudentProfile(user.uid)
            .map { student ->
                when {
                    student == null -> SessionRoleState.StudentUnlinked(
                        uid = user.uid,
                        email = user.email ?: "",
                        displayName = user.displayName ?: "Student"
                    )
                    !student.isActive -> SessionRoleState.StudentDeactivated(user.uid, student)
                    else -> SessionRoleState.StudentActive(user.uid, student)
                }
            }
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                val msg = extractFirestoreMessage(error, "Unable to load your student account.")
                emit(SessionRoleState.Error(msg))
            }
            .collect { emit(it) }
    }

    private val _claimState = MutableStateFlow<Pair<Boolean, String?>>(false to null)
    val claimState: StateFlow<Pair<Boolean, String?>> = _claimState.asStateFlow()

    fun claimStudentAccount(username: String, rollNumber: String, accessCode: String) {
        viewModelScope.launch {
            _claimState.value = true to null
            repository.claimStudentAccount(username, rollNumber, accessCode)
                .onSuccess {
                    _claimState.value = false to null
                }
                .onFailure { e ->
                    _claimState.value = false to extractFirestoreMessage(e, "Failed to link student account.")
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

    private companion object {
        const val TAG = "SessionVM"
        const val NOT_FOUND_URDU_MESSAGE =
            "معذرت! اس رول نمبر کا کوئی نتیجہ موجود نہیں۔ براہِ کرم اپنا رول نمبر درست درج کریں۔"
    }
}

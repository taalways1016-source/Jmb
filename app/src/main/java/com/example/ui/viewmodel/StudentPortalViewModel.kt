package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Announcement
import com.example.data.model.AttendanceRecord
import com.example.data.model.EasyPaisaSettings
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.data.model.InstituteSettings
import com.example.data.model.PaymentSubmission
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.StudentIdCard
import com.example.data.remote.extractFirestoreMessage
import com.example.data.repository.InstituteRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StudentPortalViewModel(
    private val repository: InstituteRepository,
    private val studentUid: String,
    private val initialStudentId: String = "",
) : ViewModel() {

    private val _refreshTrigger = MutableStateFlow(0)

    fun refreshPortal() {
        _refreshTrigger.value += 1
        _actionFeedback.value = AdminFeedback(
            isBusy = false,
            message = "Student portal synced with server.",
            isError = false,
        )
    }

    private fun <T> Flow<T>.toStudentState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(extractFirestoreMessage(rootError, "Failed to load $label")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val studentProfile: StateFlow<UiState<Student?>> =
        _refreshTrigger
            .flatMapLatest { repository.observeMyStudentProfile(studentUid) }
            .toStudentState("profile")

    private val resolvedStudentIdFlow: Flow<String> =
        studentProfile
            .map { state ->
                val liveId = (state as? UiState.Success)?.data?.id.orEmpty()
                liveId.ifBlank { initialStudentId }
            }
            .distinctUntilChanged()

    private inline fun <T> observeStudentBound(
        label: String,
        crossinline fetcher: (String) -> Flow<T>,
    ): StateFlow<UiState<T>> =
        combine(resolvedStudentIdFlow, _refreshTrigger) { studentId, _ -> studentId }
            .flatMapLatest { studentId -> fetcher(studentId) }
            .toStudentState(label)

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        observeStudentBound("attendance") { studentId ->
            repository.observeStudentAttendance(studentUid, studentId)
        }

    val feesState: StateFlow<UiState<List<FeeRecord>>> =
        observeStudentBound("fees") { studentId ->
            repository.observeStudentFees(studentUid, studentId)
        }

    val resultsState: StateFlow<UiState<List<ExamResult>>> =
        observeStudentBound("results") { studentId ->
            repository.observeStudentPublishedResults(studentUid, studentId)
        }

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        _refreshTrigger
            .flatMapLatest { repository.observeAnnouncements() }
            .toStudentState("announcements")

    val portalSettingsState: StateFlow<UiState<InstituteSettings>> =
        _refreshTrigger
            .flatMapLatest { repository.observePortalSettings() }
            .toStudentState("settings")

    val easyPaisaSettingsState: StateFlow<UiState<EasyPaisaSettings>> =
        _refreshTrigger
            .flatMapLatest { repository.observeEasyPaisaSettings() }
            .toStudentState("EasyPaisa settings")

    val paymentSubmissionsState: StateFlow<UiState<List<PaymentSubmission>>> =
        observeStudentBound("payment submissions") { studentId ->
            repository.observeStudentPaymentSubmissions(studentUid, studentId)
        }

    val myIdCardsState: StateFlow<UiState<List<StudentIdCard>>> =
        observeStudentBound("digital ID card") { studentId ->
            repository.observeStudentOwnIdCards(studentUid, studentId)
        }

    val myDocumentsState: StateFlow<UiState<List<StudentDocument>>> =
        observeStudentBound("my documents") { studentId ->
            repository.observeStudentOwnDocuments(studentUid, studentId)
        }

    val myHomeworkState: StateFlow<UiState<List<com.example.data.model.DailyHomeworkRecord>>> =
        observeStudentBound("my homework") { studentId ->
            repository.observeStudentHomeworkRecords(studentUid, studentId)
        }

    val myBehaviourState: StateFlow<UiState<List<com.example.data.model.StudentBehaviourRecord>>> =
        observeStudentBound("my behaviour") { studentId ->
            repository.observeStudentBehaviourRecords(studentUid, studentId)
        }

    val myCleanlinessState: StateFlow<UiState<List<com.example.data.model.StudentCleanlinessRecord>>> =
        observeStudentBound("my cleanliness") { studentId ->
            repository.observeStudentCleanlinessRecords(studentUid, studentId)
        }

    val myClassAssignmentsState: StateFlow<UiState<List<com.example.data.model.HomeworkAssignment>>> =
        combine(
            studentProfile.map { (it as? UiState.Success)?.data?.classId.orEmpty() }.distinctUntilChanged(),
            _refreshTrigger
        ) { classId, _ -> classId }
            .flatMapLatest { classId -> repository.observeHomeworkAssignmentsForClass(classId) }
            .toStudentState("class homework assignments")

    val rewardScoringConfigState: StateFlow<com.example.data.model.RewardScoringConfig> =
        repository.observeRewardScoringConfig()
            .catch { emit(com.example.data.model.RewardScoringConfig()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = com.example.data.model.RewardScoringConfig()
            )

    suspend fun loadDocumentBytes(doc: StudentDocument): Result<ByteArray> =
        repository.loadStudentDocumentBytes(doc)

    suspend fun loadStudentIdCardBytes(card: StudentIdCard): Result<ByteArray> =
        repository.loadStudentIdCardBytes(card)

    private val _actionFeedback = MutableStateFlow(AdminFeedback())
    val actionFeedback: StateFlow<AdminFeedback> = _actionFeedback.asStateFlow()

    fun clearFeedback() {
        _actionFeedback.value = _actionFeedback.value.copy(message = null)
    }

    fun submitEasyPaisaPayment(
        voucher: FeeRecord,
        amount: Double,
        transactionId: String,
        proofImageBase64: String,
        studentNote: String,
        onSuccess: () -> Unit = {},
    ) {
        if (_actionFeedback.value.isBusy) return
        viewModelScope.launch {
            _actionFeedback.value = AdminFeedback(isBusy = true)
            repository.submitEasyPaisaPayment(
                voucher = voucher,
                amount = amount,
                transactionId = transactionId,
                proofImageBase64 = proofImageBase64,
                studentNote = studentNote,
            ).onSuccess {
                _actionFeedback.value = AdminFeedback(
                    isBusy = false,
                    message = "EasyPaisa payment submitted for verification (Status: Pending).",
                    isError = false
                )
                onSuccess()
            }.onFailure { e ->
                _actionFeedback.value = AdminFeedback(
                    isBusy = false,
                    message = extractFirestoreMessage(e, "Failed to submit payment proof"),
                    isError = true
                )
            }
        }
    }

    private companion object {
        const val TAG = "StudentVM"
        const val STOP_TIMEOUT_MILLIS = 60_000L
    }
}

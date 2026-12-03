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
import com.example.data.remote.extractFirestoreMessage
import com.example.data.repository.InstituteRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudentPortalViewModel(
    private val repository: InstituteRepository,
    private val studentUid: String,
) : ViewModel() {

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
        repository.observeMyStudentProfile(studentUid).toStudentState("profile")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeStudentAttendance(studentUid).toStudentState("attendance")

    val feesState: StateFlow<UiState<List<FeeRecord>>> =
        repository.observeStudentFees(studentUid).toStudentState("fees")

    val resultsState: StateFlow<UiState<List<ExamResult>>> =
        repository.observeStudentPublishedResults(studentUid).toStudentState("results")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements().toStudentState("announcements")

    val portalSettingsState: StateFlow<UiState<InstituteSettings>> =
        repository.observePortalSettings().toStudentState("settings")

    val easyPaisaSettingsState: StateFlow<UiState<EasyPaisaSettings>> =
        repository.observeEasyPaisaSettings().toStudentState("EasyPaisa settings")

    val paymentSubmissionsState: StateFlow<UiState<List<PaymentSubmission>>> =
        repository.observeStudentPaymentSubmissions(studentUid).toStudentState("payment submissions")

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
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

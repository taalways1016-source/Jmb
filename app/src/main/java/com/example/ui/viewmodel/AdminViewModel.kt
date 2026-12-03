package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountClaim
import com.example.data.model.ActivityLog
import com.example.data.model.Announcement
import com.example.data.model.AttendanceRecord
import com.example.data.model.EasyPaisaSettings
import com.example.data.model.EidSkinRecord
import com.example.data.model.EidSkinStudent
import com.example.data.model.ExamResult
import com.example.data.model.ExamSession
import com.example.data.model.Examination
import com.example.data.model.FeeRecord
import com.example.data.model.GeneratedResultCard
import com.example.data.model.GradingConfig
import com.example.data.model.InstituteClass
import com.example.data.model.InstituteSettings
import com.example.data.model.PaymentSubmission
import com.example.data.model.ResultAuditEntry
import com.example.data.model.RollNumberRecord
import com.example.data.model.Student
import com.example.data.model.Subject
import com.example.data.model.Teacher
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AdminFeedback(
    val isBusy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)

class AdminViewModel(
    private val repository: InstituteRepository,
    @Suppress("unused") private val currentUserId: String,
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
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

    val studentsState: StateFlow<UiState<List<Student>>> =
        repository.observeStudents().toUiState("students")

    val accountClaimsState: StateFlow<UiState<List<AccountClaim>>> =
        repository.observeAccountClaims().toUiState("account claims")

    val teachersState: StateFlow<UiState<List<Teacher>>> =
        repository.observeTeachers().toUiState("teachers")

    val classesState: StateFlow<UiState<List<InstituteClass>>> =
        repository.observeClasses().toUiState("classes")

    val subjectsState: StateFlow<UiState<List<Subject>>> =
        repository.observeSubjects().toUiState("subjects")

    val examSessionsState: StateFlow<UiState<List<ExamSession>>> =
        repository.observeExamSessions().toUiState("exam sessions")

    val rollNumbersState: StateFlow<UiState<List<RollNumberRecord>>> =
        repository.observeRollNumbers().toUiState("roll numbers")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeAttendance().toUiState("attendance")

    val feesState: StateFlow<UiState<List<FeeRecord>>> =
        repository.observeFees().toUiState("fees")

    val examinationsState: StateFlow<UiState<List<Examination>>> =
        repository.observeExaminations().toUiState("examinations")

    val resultsState: StateFlow<UiState<List<ExamResult>>> =
        repository.observeResults().toUiState("results")

    val generatedCardsState: StateFlow<UiState<List<GeneratedResultCard>>> =
        repository.observeGeneratedResultCards().toUiState("generated result cards")

    val resultAuditLogsState: StateFlow<UiState<List<ResultAuditEntry>>> =
        repository.observeResultAuditLogs().toUiState("result audit logs")

    val gradingConfigState: StateFlow<GradingConfig> =
        repository.observeGradingConfig()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = GradingConfig()
            )

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements().toUiState("announcements")

    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> =
        repository.observeActivityLogs().toUiState("activity logs")

    val portalSettingsState: StateFlow<UiState<InstituteSettings>> =
        repository.observePortalSettings().toUiState("institute settings")

    val easyPaisaSettingsState: StateFlow<UiState<EasyPaisaSettings>> =
        repository.observeEasyPaisaSettings().toUiState("EasyPaisa settings")

    val paymentSubmissionsState: StateFlow<UiState<List<PaymentSubmission>>> =
        repository.observePaymentSubmissions().toUiState("payment submissions")

    val eidSkinStudentsState: StateFlow<UiState<List<EidSkinStudent>>> =
        repository.observeEidSkinStudents().toUiState("Eid skin portal students")

    val eidSkinRecordsState: StateFlow<UiState<List<EidSkinRecord>>> =
        repository.observeEidSkinRecords().toUiState("Eid skin records")

    private val _lastBulkGeneratedVouchers = MutableStateFlow<List<FeeRecord>>(emptyList())
    val lastBulkGeneratedVouchers: StateFlow<List<FeeRecord>> = _lastBulkGeneratedVouchers.asStateFlow()

    private val _feedback = MutableStateFlow(AdminFeedback())
    val feedback: StateFlow<AdminFeedback> = _feedback.asStateFlow()

    private val syncedStudentClaimLinks = mutableSetOf<Pair<String, String>>()

    init {
        viewModelScope.launch {
            studentsState.collect { state ->
                val students = (state as? UiState.Success)?.data ?: return@collect
                val newlyClaimed = students.filter { stu ->
                    stu.id.isNotBlank() &&
                        stu.studentUid.isNotBlank() &&
                        !syncedStudentClaimLinks.contains(stu.id to stu.studentUid)
                }
                if (newlyClaimed.isNotEmpty()) {
                    repository.syncClaimedStudentUidsToRecords(newlyClaimed)
                        .onSuccess { updatedCount ->
                            newlyClaimed.forEach { syncedStudentClaimLinks += (it.id to it.studentUid) }
                            if (updatedCount > 0) {
                                Log.d(TAG, "Backfilled studentUid on $updatedCount historical record(s).")
                            }
                        }
                }
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = _feedback.value.copy(message = null)
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            block()
                .onSuccess {
                    _feedback.value = AdminFeedback(isBusy = false, message = successMessage, isError = false)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Operation failed"),
                        isError = true
                    )
                }
        }
    }

    fun saveStudent(
        student: Student,
        accessCode: String,
        previousUsername: String = "",
        sessionId: String = "default_session",
    ) = runMutation(if (student.id.isBlank()) "Student added & synced to Firebase." else "Student updated & synced.") {
        repository.saveStudent(student, accessCode, previousUsername, sessionId)
    }

    fun toggleStudentActive(student: Student, active: Boolean) =
        runMutation(if (active) "Account activated for ${student.name}." else "Account deactivated for ${student.name}.") {
            repository.toggleStudentAccountActive(student, active)
        }

    fun unlinkStudentDevice(student: Student) =
        runMutation("Device link reset for ${student.name}.") {
            repository.unlinkStudentDevice(student)
        }

    fun deleteStudent(student: Student) =
        runMutation("Student deleted from Firebase.") {
            repository.deleteStudent(student)
        }

    fun saveTeacher(teacher: Teacher) =
        runMutation(if (teacher.id.isBlank()) "Teacher added." else "Teacher updated.") {
            repository.saveTeacher(teacher)
        }

    fun deleteTeacher(teacher: Teacher) =
        runMutation("Teacher deleted.") { repository.deleteTeacher(teacher) }

    fun saveClass(item: InstituteClass) =
        runMutation(if (item.id.isBlank()) "Class added." else "Class updated.") {
            repository.saveClass(item)
        }

    fun deleteClass(item: InstituteClass) =
        runMutation("Class deleted.") { repository.deleteClass(item) }

    fun saveSubject(subject: Subject) =
        runMutation(if (subject.id.isBlank()) "Subject added." else "Subject updated.") {
            repository.saveSubject(subject)
        }

    fun deleteSubject(subject: Subject) =
        runMutation("Subject deleted.") { repository.deleteSubject(subject) }

    fun saveExamSession(session: ExamSession) =
        runMutation(if (session.id.isBlank()) "Exam session created." else "Exam session updated.") {
            repository.saveExamSession(session)
        }

    fun deleteExamSession(session: ExamSession) =
        runMutation("Exam session deleted.") { repository.deleteExamSession(session) }

    fun saveGradingConfig(config: GradingConfig) =
        runMutation("Grading rules saved.") { repository.saveGradingConfig(config) }

    fun saveAttendanceBatch(records: List<AttendanceRecord>) =
        runMutation("Attendance saved & synced to student portals.") {
            repository.saveAttendanceBatch(records)
        }

    fun deleteAttendance(record: AttendanceRecord) =
        runMutation("Attendance entry deleted.") { repository.deleteAttendance(record) }

    fun saveFee(fee: FeeRecord) =
        runMutation(if (fee.id.isBlank()) "Fee voucher created & synced." else "Fee record updated & synced.") {
            repository.saveFee(fee)
        }

    fun generateBulkVouchers(
        students: List<Student>,
        classesById: Map<String, InstituteClass>,
        title: String,
        feeType: String,
        month: String,
        year: String,
        totalAmount: Double,
        issueDate: String,
        dueDate: String,
        remarks: String = "",
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.generateBulkFeeVouchers(
                students = students,
                classesById = classesById,
                title = title,
                feeType = feeType,
                month = month,
                year = year,
                totalAmount = totalAmount,
                issueDate = issueDate,
                dueDate = dueDate,
                remarks = remarks,
            ).onSuccess { result ->
                _lastBulkGeneratedVouchers.value = result.createdVouchers
                val created = result.createdVouchers.size
                val skipped = result.skippedDuplicatesCount
                val msg = when {
                    created == 0 && skipped > 0 ->
                        "All $skipped selected student(s) already have a $feeType voucher for $month/$year (duplicates skipped)."
                    skipped > 0 ->
                        "Generated $created voucher(s); skipped $skipped duplicate(s)."
                    else ->
                        "Successfully generated $created individual fee voucher(s)."
                }
                _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
            }.onFailure { e ->
                _feedback.value = AdminFeedback(
                    isBusy = false,
                    message = extractFirestoreMessage(e, "Bulk voucher generation failed"),
                    isError = true
                )
            }
        }
    }

    fun deleteFee(fee: FeeRecord) =
        runMutation("Fee record deleted.") { repository.deleteFee(fee) }

    fun saveEasyPaisaSettings(settings: EasyPaisaSettings) =
        runMutation("EasyPaisa payment settings updated.") {
            repository.saveEasyPaisaSettings(settings)
        }

    fun reviewPaymentSubmission(
        submission: PaymentSubmission,
        newStatus: String,
        approvedAmount: Double? = null,
        adminNote: String = "",
    ) = runMutation("Payment marked $newStatus for ${submission.studentName}.") {
        repository.reviewPaymentSubmission(
            submission = submission,
            newStatus = newStatus,
            approvedAmount = approvedAmount,
            adminNote = adminNote,
        )
    }

    fun saveExamination(exam: Examination) =
        runMutation(if (exam.id.isBlank()) "Examination created." else "Examination updated.") {
            repository.saveExamination(exam)
        }

    fun toggleExamPublished(exam: Examination, publish: Boolean) =
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.toggleExaminationPublished(exam, publish)
                .onSuccess { count ->
                    val msg = if (publish) {
                        "Published $count finalized result(s) for ${exam.name}."
                    } else {
                        "Unpublished $count result(s) for ${exam.name}."
                    }
                    _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Publish toggle failed"),
                        isError = true
                    )
                }
        }

    fun deleteExamination(exam: Examination) =
        runMutation("Examination deleted.") { repository.deleteExamination(exam) }

    fun saveMarksAndCalculateResult(
        exam: Examination,
        student: Student,
        entriesBySubjectName: Map<String, Double?>,
        gradingConfig: GradingConfig,
        existingResult: ExamResult? = null,
        publishIfComplete: Boolean? = null,
    ) = viewModelScope.launch {
        _feedback.value = AdminFeedback(isBusy = true)
        repository.saveMarksAndCalculateResult(
            exam = exam,
            student = student,
            entriesBySubjectName = entriesBySubjectName,
            gradingConfig = gradingConfig,
            existingResult = existingResult,
            publishIfComplete = publishIfComplete,
        ).onSuccess { saved ->
            val msg = if (saved.resultState == "Incomplete") {
                "Saved as Incomplete (${saved.missingSubjectsCount} subject(s) missing). Complete all subjects before publishing."
            } else {
                "Marks calculated & Urdu result card generated (${saved.obtainedMarks}/${saved.totalMarks}, ${saved.urduDivision})."
            }
            _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
        }.onFailure { e ->
            _feedback.value = AdminFeedback(
                isBusy = false,
                message = extractFirestoreMessage(e, "Failed to save marks"),
                isError = true
            )
        }
    }

    fun saveResult(result: ExamResult, gradingConfig: GradingConfig = GradingConfig()) =
        runMutation("Marks saved & Urdu result card updated.") {
            repository.saveResult(result, gradingConfig)
        }

    fun publishOrUnpublishResult(result: ExamResult, publish: Boolean) =
        runMutation(if (publish) "Published result for Roll #${result.rollNumber}." else "Unpublished result for Roll #${result.rollNumber}.") {
            repository.publishOrUnpublishResult(result, publish)
        }

    fun bulkGenerateClassCards(exam: Examination, resultsForExam: List<ExamResult>, gradingConfig: GradingConfig) =
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.bulkGenerateClassCards(exam, resultsForExam, gradingConfig)
                .onSuccess { (generated, skipped) ->
                    val msg = "Generated $generated official Urdu result card(s)" +
                        if (skipped > 0) " ($skipped incomplete skipped)" else "."
                    _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Bulk generation failed"),
                        isError = true
                    )
                }
        }

    fun deleteResult(result: ExamResult) =
        runMutation("Result deleted.") { repository.deleteResult(result) }

    fun saveInstituteSettings(settings: InstituteSettings) =
        runMutation("Institute settings saved.") { repository.saveInstituteSettings(settings) }

    fun saveAnnouncement(announcement: Announcement) =
        runMutation("Announcement published to portals.") { repository.saveAnnouncement(announcement) }

    fun deleteAnnouncement(announcement: Announcement) =
        runMutation("Announcement deleted.") { repository.deleteAnnouncement(announcement) }

    fun addRegisteredStudentsToEidPortal(
        selectedStudents: List<Student>,
        onSuccess: (Int) -> Unit = {},
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.addRegisteredStudentsToEidPortal(selectedStudents)
                .onSuccess { addedCount ->
                    val msg = if (addedCount > 0) {
                        "Added $addedCount registered student(s) to Eid Skin Portal."
                    } else {
                        "Selected student(s) are already enrolled in the Eid Skin Portal."
                    }
                    _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
                    onSuccess(addedCount)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Failed to add registered students"),
                        isError = true
                    )
                }
        }
    }

    fun saveManualEidSkinStudent(
        existing: EidSkinStudent? = null,
        name: String,
        photoBase64: String,
        onSuccess: (String) -> Unit = {},
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.saveManualEidSkinStudent(existing, name, photoBase64)
                .onSuccess { docId ->
                    val msg = if (existing == null) {
                        "Manual student added to Eid Skin Portal."
                    } else {
                        "Student details updated."
                    }
                    _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
                    onSuccess(docId)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Failed to save student"),
                        isError = true
                    )
                }
        }
    }

    fun removeStudentFromEidPortal(
        portalStudent: EidSkinStudent,
        onSuccess: () -> Unit = {},
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.removeStudentFromEidPortal(portalStudent)
                .onSuccess {
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = "Removed ${portalStudent.name} from Eid Skin Portal.",
                        isError = false
                    )
                    onSuccess()
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Failed to remove student"),
                        isError = true
                    )
                }
        }
    }

    fun saveEidSkinRecord(
        portalStudent: EidSkinStudent,
        existingRecord: EidSkinRecord? = null,
        skinName: String,
        photoBase64: String,
        onSuccess: () -> Unit = {},
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.saveEidSkinRecord(portalStudent, existingRecord, skinName, photoBase64)
                .onSuccess {
                    val msg = if (existingRecord == null) {
                        "Skin record saved under ${portalStudent.name}."
                    } else {
                        "Skin record updated."
                    }
                    _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
                    onSuccess()
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Failed to save skin record"),
                        isError = true
                    )
                }
        }
    }

    fun deleteEidSkinRecord(record: EidSkinRecord) =
        runMutation("Skin record deleted & total updated.") {
            repository.deleteEidSkinRecord(record)
        }

    private companion object {
        const val TAG = "AdminVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}


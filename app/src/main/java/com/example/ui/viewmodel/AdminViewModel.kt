package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountClaim
import com.example.data.model.ActivityLog
import com.example.data.model.Announcement
import com.example.data.model.AttendanceRecord
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentSettings
import com.example.data.model.DocumentUploadProgress
import com.example.data.model.DocumentVerificationStatus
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
import com.example.data.model.StudentDocument
import com.example.data.model.StudentIdCard
import com.example.data.model.StudentIdCardConstants
import com.example.data.model.Subject
import com.example.data.model.Teacher
import com.example.data.model.UrduDateSheet
import com.example.data.model.AbsenceInquiry
import com.example.data.model.AttendanceReminderSchedule
import com.example.data.model.DeadlineSettlementLog
import com.example.data.model.DocumentAuditLog
import com.example.data.model.FeeReminderConfig
import com.example.data.model.SmartAutomationEngine
import com.example.data.model.SmartNotification
import com.example.data.model.StorageQuotaConfig
import com.example.data.model.VaultFolder
import com.example.data.remote.extractFirestoreMessage
import com.example.data.repository.InstituteRepository
import com.example.data.repository.SmartAutomationRepository
import com.example.notifications.JmbNotificationHelper
import com.example.util.PreparedDocumentUpload
import android.content.Context
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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
    private val assignedClassIds: List<String> = emptyList(),
    private val isTeacherRole: Boolean = false,
) : ViewModel() {

    val isTeacherMode: Boolean get() = isTeacherRole

    private val _refreshTrigger = MutableStateFlow(0)

    fun refreshAllData() {
        _refreshTrigger.value += 1
        _feedback.value = AdminFeedback(
            isBusy = false,
            message = "Portal refreshed & synced with server.",
            isError = false,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        _refreshTrigger.flatMapLatest {
            this.map<T, UiState<T>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing $label", rootError)
                    emit(UiState.Error(extractFirestoreMessage(rootError, "Failed to load $label")))
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val studentsState: StateFlow<UiState<List<Student>>> =
        repository.observeStudents(assignedClassIds).toUiState("students")

    val accountClaimsState: StateFlow<UiState<List<AccountClaim>>> =
        (if (isTeacherRole) flowOf(emptyList()) else repository.observeAccountClaims())
            .toUiState("account claims")

    val teachersState: StateFlow<UiState<List<Teacher>>> =
        repository.observeTeachers().toUiState("teachers")

    val classesState: StateFlow<UiState<List<InstituteClass>>> =
        repository.observeClasses().toUiState("classes")

    val subjectsState: StateFlow<UiState<List<Subject>>> =
        repository.observeSubjects().toUiState("subjects")

    val examSessionsState: StateFlow<UiState<List<ExamSession>>> =
        repository.observeExamSessions().toUiState("exam sessions")

    val rollNumbersState: StateFlow<UiState<List<RollNumberRecord>>> =
        repository.observeRollNumbers(assignedClassIds).toUiState("roll numbers")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeAttendance(assignedClassIds).toUiState("attendance")

    val feesState: StateFlow<UiState<List<FeeRecord>>> =
        (if (isTeacherRole) flowOf(emptyList()) else repository.observeFees())
            .toUiState("fees")

    val examinationsState: StateFlow<UiState<List<Examination>>> =
        repository.observeExaminations().toUiState("examinations")

    val resultsState: StateFlow<UiState<List<ExamResult>>> =
        repository.observeResults(assignedClassIds).toUiState("results")

    val generatedCardsState: StateFlow<UiState<List<GeneratedResultCard>>> =
        repository.observeGeneratedResultCards(assignedClassIds).toUiState("generated result cards")

    val resultAuditLogsState: StateFlow<UiState<List<ResultAuditEntry>>> =
        (if (isTeacherRole) flowOf(emptyList()) else repository.observeResultAuditLogs())
            .toUiState("result audit logs")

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
        (if (isTeacherRole) flowOf(emptyList()) else repository.observeActivityLogs())
            .toUiState("activity logs")

    val portalSettingsState: StateFlow<UiState<InstituteSettings>> =
        repository.observePortalSettings().toUiState("institute settings")

    val easyPaisaSettingsState: StateFlow<UiState<EasyPaisaSettings>> =
        repository.observeEasyPaisaSettings().toUiState("EasyPaisa settings")

    val paymentSubmissionsState: StateFlow<UiState<List<PaymentSubmission>>> =
        (if (isTeacherRole) flowOf(emptyList()) else repository.observePaymentSubmissions())
            .toUiState("payment submissions")

    val eidSkinStudentsState: StateFlow<UiState<List<EidSkinStudent>>> =
        (if (isTeacherRole) flowOf(emptyList()) else repository.observeEidSkinStudents())
            .toUiState("Eid skin portal students")

    val eidSkinRecordsState: StateFlow<UiState<List<EidSkinRecord>>> =
        (if (isTeacherRole) flowOf(emptyList()) else repository.observeEidSkinRecords())
            .toUiState("Eid skin records")

    val studentIdCardsState: StateFlow<UiState<List<StudentIdCard>>> =
        (if (isTeacherRole) flowOf(emptyList()) else repository.observeStudentIdCards())
            .toUiState("student ID cards")

    val documentCategoriesState: StateFlow<List<DocumentCategory>> =
        repository.observeDocumentCategories()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = com.example.data.model.StudentDocumentDefaults.BUILT_IN_CATEGORIES
            )

    val documentSettingsState: StateFlow<DocumentSettings> =
        repository.observeDocumentSettings()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DocumentSettings()
            )

    val studentDocumentsState: StateFlow<UiState<List<StudentDocument>>> =
        repository.observeAllStudentDocuments().toUiState("student documents")

    val urduDateSheetsState: StateFlow<UiState<List<UrduDateSheet>>> =
        repository.observeUrduDateSheets().toUiState("date sheets")

    val homeworkRecordsState: StateFlow<UiState<List<com.example.data.model.DailyHomeworkRecord>>> =
        repository.observeHomeworkRecords(assignedClassIds).toUiState("homework records")

    val behaviourRecordsState: StateFlow<UiState<List<com.example.data.model.StudentBehaviourRecord>>> =
        repository.observeBehaviourRecords(assignedClassIds).toUiState("behaviour records")

    val cleanlinessRecordsState: StateFlow<UiState<List<com.example.data.model.StudentCleanlinessRecord>>> =
        repository.observeCleanlinessRecords(assignedClassIds).toUiState("cleanliness records")

    val homeworkAssignmentsState: StateFlow<UiState<List<com.example.data.model.HomeworkAssignment>>> =
        repository.observeHomeworkAssignments().toUiState("homework assignments")

    val rewardScoringConfigState: StateFlow<com.example.data.model.RewardScoringConfig> =
        repository.observeRewardScoringConfig()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = com.example.data.model.RewardScoringConfig()
            )

    val savedRewardListsState: StateFlow<UiState<List<com.example.data.model.SavedRewardListRecord>>> =
        repository.observeRewardLists(assignedClassIds).toUiState("reward lists")

    // --- SMART AUTOMATION, NOTIFICATIONS, ABSENCE INQUIRIES & JMB DOCUMENT VAULT ---
    private val smartRepo = SmartAutomationRepository(repository.dbAccess())

    val smartNotificationsState: StateFlow<UiState<List<SmartNotification>>> =
        smartRepo.observeSmartNotifications().toUiState("smart notifications")

    val attendanceSchedulesState: StateFlow<UiState<List<AttendanceReminderSchedule>>> =
        smartRepo.observeAttendanceReminderSchedules().toUiState("attendance reminder schedules")

    val deadlineSettlementsState: StateFlow<UiState<List<DeadlineSettlementLog>>> =
        smartRepo.observeDeadlineSettlements().toUiState("deadline settlements")

    val absenceInquiriesState: StateFlow<UiState<List<AbsenceInquiry>>> =
        smartRepo.observeAbsenceInquiries().toUiState("absence inquiries")

    val feeReminderConfigState: StateFlow<FeeReminderConfig> =
        smartRepo.observeFeeReminderConfig()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FeeReminderConfig()
            )

    val vaultFoldersState: StateFlow<UiState<List<VaultFolder>>> =
        smartRepo.observeVaultFolders().toUiState("vault folders")

    val documentAuditLogsState: StateFlow<UiState<List<DocumentAuditLog>>> =
        (if (isTeacherRole) flowOf(emptyList()) else smartRepo.observeDocumentAuditLogs())
            .toUiState("document audit logs")

    val storageQuotaConfigState: StateFlow<StorageQuotaConfig> =
        smartRepo.observeStorageQuotaConfig()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StorageQuotaConfig()
            )

    private val _lastEidSkinQtyUndo = MutableStateFlow<Pair<EidSkinRecord, Int>?>(null)
    val lastEidSkinQtyUndo: StateFlow<Pair<EidSkinRecord, Int>?> = _lastEidSkinQtyUndo.asStateFlow()

    private val _lastBulkGeneratedVouchers = MutableStateFlow<List<FeeRecord>>(emptyList())
    val lastBulkGeneratedVouchers: StateFlow<List<FeeRecord>> = _lastBulkGeneratedVouchers.asStateFlow()

    private val _feedback = MutableStateFlow(AdminFeedback())
    val feedback: StateFlow<AdminFeedback> = _feedback.asStateFlow()

    private val _documentUploadProgress = MutableStateFlow<DocumentUploadProgress?>(null)
    val documentUploadProgress: StateFlow<DocumentUploadProgress?> = _documentUploadProgress.asStateFlow()

    private val _idCardUploadProgress = MutableStateFlow<DocumentUploadProgress?>(null)
    val idCardUploadProgress: StateFlow<DocumentUploadProgress?> = _idCardUploadProgress.asStateFlow()

    private val syncedStudentClaimLinks = mutableSetOf<Pair<String, String>>()

    init {
        if (!isTeacherRole) {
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
    }

    fun clearFeedback() {
        _feedback.value = _feedback.value.copy(message = null)
    }

    private fun runMutation(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<*>,
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            var nextFeedback = AdminFeedback(isBusy = false)
            var succeeded = false
            try {
                val result = kotlinx.coroutines.withTimeout(20_000L) {
                    block()
                }
                result
                    .onSuccess {
                        succeeded = true
                        nextFeedback = AdminFeedback(isBusy = false, message = successMessage, isError = false)
                    }
                    .onFailure { e ->
                        nextFeedback = AdminFeedback(
                            isBusy = false,
                            message = com.example.auth.AuthErrorFormatter.format(e).message
                                .ifBlank { extractFirestoreMessage(e, "Operation failed") },
                            isError = true
                        )
                    }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                nextFeedback = AdminFeedback(
                    isBusy = false,
                    message = com.example.auth.AuthErrorFormatter.format(e).message,
                    isError = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                nextFeedback = AdminFeedback(
                    isBusy = false,
                    message = com.example.auth.AuthErrorFormatter.format(e).message,
                    isError = true
                )
            } finally {
                _feedback.value = nextFeedback
            }
            if (succeeded) {
                onSuccess()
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

    fun saveStudentUrduNames(updates: Map<String, String>) =
        runMutation("Urdu student names saved to Firebase.") {
            repository.batchUpdateStudentUrduNames(updates)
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
        quantity: Int = existingRecord?.effectiveQuantity ?: 1,
        entryDate: String = existingRecord?.entryDate.orEmpty(),
        notes: String = existingRecord?.notes.orEmpty(),
        onSuccess: () -> Unit = {},
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.saveEidSkinRecord(
                portalStudent = portalStudent,
                existingRecord = existingRecord,
                skinName = skinName,
                photoBase64 = photoBase64,
                quantity = quantity,
                entryDate = entryDate,
                notes = notes,
            )
                .onSuccess {
                    val msg = if (existingRecord == null) {
                        "Skin record saved under ${portalStudent.name} (Qty: ${quantity.coerceAtLeast(0)})."
                    } else {
                        "Skin record updated (Qty: ${quantity.coerceAtLeast(0)})."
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

    fun setEidSkinRecordQuantity(
        record: EidSkinRecord,
        newQuantity: Int,
        isUndo: Boolean = false,
    ) {
        val clamped = newQuantity.coerceIn(0, 100000)
        val previous = record.effectiveQuantity
        if (clamped == previous && !isUndo) {
            if (newQuantity < 0) {
                _feedback.value = AdminFeedback(
                    isBusy = false,
                    message = "Quantity cannot be negative (minimum is 0).",
                    isError = false
                )
            }
            return
        }
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.setEidSkinRecordQuantity(record, clamped)
                .onSuccess { prevQty ->
                    if (isUndo) {
                        _lastEidSkinQtyUndo.value = null
                    } else {
                        _lastEidSkinQtyUndo.value = record.copy(quantity = clamped) to prevQty
                    }
                    val msg = if (isUndo) {
                        "Reverted ${record.skinName} quantity back to $clamped."
                    } else {
                        "${record.skinName} quantity updated: $prevQty → $clamped"
                    }
                    _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Failed to update quantity"),
                        isError = true
                    )
                }
        }
    }

    fun undoLastEidSkinQuantityChange() {
        val pending = _lastEidSkinQtyUndo.value ?: return
        setEidSkinRecordQuantity(pending.first, pending.second, isUndo = true)
    }

    fun clearEidSkinQtyUndo() {
        _lastEidSkinQtyUndo.value = null
    }

    fun deleteEidSkinRecord(record: EidSkinRecord) =
        runMutation("Skin record deleted & total updated.") {
            repository.deleteEidSkinRecord(record)
        }

    // --- DIGITAL STUDENT ID CARDS & QR CODE VAULT ---

    fun generateMissingStudentIdCards(
        students: List<Student>,
        academicSession: String,
        baseUrl: String = StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL,
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.generateMissingStudentIdCards(students, academicSession, baseUrl)
                .onSuccess { (created, skipped) ->
                    val msg = when {
                        created == 0 && skipped > 0 -> "All $skipped student(s) already have a digital ID card for $academicSession."
                        skipped > 0 -> "Generated $created new digital ID card(s); skipped $skipped existing."
                        created > 0 -> "Generated $created unique CR80 digital ID card(s) for $academicSession."
                        else -> "No eligible students found to generate ID cards."
                    }
                    _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Failed to generate ID cards"),
                        isError = true
                    )
                }
        }
    }

    fun regenerateCardQrToken(
        card: StudentIdCard,
        baseUrl: String = StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL,
        onSuccess: (StudentIdCard) -> Unit = {},
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.regenerateCardQrToken(card, baseUrl)
                .onSuccess { updated ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = "New QR code generated for ${card.fullName}. Previous QR token invalidated.",
                        isError = false
                    )
                    onSuccess(updated)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Failed to regenerate QR code"),
                        isError = true
                    )
                }
        }
    }

    fun updateCardStatus(
        card: StudentIdCard,
        newStatus: String,
        onSuccess: (StudentIdCard) -> Unit = {},
    ) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.updateCardStatus(card, newStatus)
                .onSuccess { updated ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = "Card status for ${card.fullName} updated to $newStatus.",
                        isError = false
                    )
                    onSuccess(updated)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Failed to update card status"),
                        isError = true
                    )
                }
        }
    }

    fun clearIdCardUploadProgress() {
        _idCardUploadProgress.value = null
    }

    fun uploadStudentIdCardFile(
        student: Student,
        academicSession: String,
        prepared: PreparedDocumentUpload,
        baseUrl: String = StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL,
        onSuccess: (StudentIdCard) -> Unit = {},
    ) {
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            _idCardUploadProgress.value = DocumentUploadProgress(
                fileName = prepared.fileName,
                categoryName = "Student ID Card",
                studentName = student.name,
                bytesTransferred = 0L,
                totalBytes = prepared.fileSizeBytes,
                phase = "Starting ID card upload...",
            )
            repository.uploadStudentIdCardFile(
                student = student,
                academicSession = academicSession,
                prepared = prepared,
                baseUrl = baseUrl,
                onProgress = { transferred, total, phase ->
                    _idCardUploadProgress.value = DocumentUploadProgress(
                        fileName = prepared.fileName,
                        categoryName = "Student ID Card",
                        studentName = student.name,
                        bytesTransferred = transferred,
                        totalBytes = total.coerceAtLeast(1L),
                        phase = phase,
                    )
                },
            ).onSuccess { issuedCard ->
                val msg = "ID card uploaded & synced to ${student.name}'s portal."
                _idCardUploadProgress.value = DocumentUploadProgress(
                    fileName = prepared.fileName,
                    categoryName = "Student ID Card",
                    studentName = student.name,
                    bytesTransferred = prepared.fileSizeBytes,
                    totalBytes = prepared.fileSizeBytes,
                    phase = msg,
                    isCompleted = true,
                )
                _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
                onSuccess(issuedCard)
            }.onFailure { e ->
                val errMsg = extractFirestoreMessage(e, "ID card upload failed")
                _idCardUploadProgress.value = DocumentUploadProgress(
                    fileName = prepared.fileName,
                    categoryName = "Student ID Card",
                    studentName = student.name,
                    bytesTransferred = 0L,
                    totalBytes = prepared.fileSizeBytes,
                    phase = "ID card upload failed",
                    errorMessage = errMsg,
                    isCompleted = false,
                )
                _feedback.value = AdminFeedback(isBusy = false, message = errMsg, isError = true)
            }
        }
    }

    suspend fun loadStudentIdCardBytes(card: StudentIdCard): Result<ByteArray> =
        repository.loadStudentIdCardBytes(card)

    // --- STUDENT DOCUMENT MANAGEMENT SYSTEM ---

    fun saveDocumentCategory(name: String, urduLabel: String = "", onSuccess: () -> Unit = {}) {
        runMutation("Document category saved.", onSuccess) {
            repository.saveDocumentCategory(name, urduLabel)
        }
    }

    fun deleteDocumentCategory(categoryId: String) {
        runMutation("Document category deleted.") {
            repository.deleteDocumentCategory(categoryId)
        }
    }

    fun saveDocumentSettings(mandatoryCategoryIds: List<String>, onSuccess: () -> Unit = {}) {
        runMutation("Admission document checklist updated.", onSuccess) {
            repository.saveDocumentSettings(mandatoryCategoryIds)
        }
    }

    fun clearDocumentUploadProgress() {
        _documentUploadProgress.value = null
    }

    fun uploadOrReplaceStudentDocument(
        student: Student,
        category: DocumentCategory,
        academicSession: String,
        prepared: PreparedDocumentUpload,
        notes: String,
        allowStudentAccess: Boolean,
        replacingDoc: StudentDocument? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            _documentUploadProgress.value = DocumentUploadProgress(
                fileName = prepared.fileName,
                categoryName = category.name,
                studentName = student.name,
                bytesTransferred = 0L,
                totalBytes = prepared.fileSizeBytes,
                phase = "Starting upload...",
            )
            repository.uploadOrReplaceStudentDocument(
                student = student,
                category = category,
                academicSession = academicSession,
                prepared = prepared,
                notes = notes,
                allowStudentAccess = allowStudentAccess,
                replacingDoc = replacingDoc,
                onProgress = { transferred, total, phase ->
                    _documentUploadProgress.value = DocumentUploadProgress(
                        fileName = prepared.fileName,
                        categoryName = category.name,
                        studentName = student.name,
                        bytesTransferred = transferred,
                        totalBytes = total.coerceAtLeast(1L),
                        phase = phase,
                    )
                },
            ).onSuccess {
                val msg = if (replacingDoc != null) {
                    "Replaced '${replacingDoc.fileName}' with '${prepared.fileName}'."
                } else {
                    "Uploaded '${prepared.fileName}' to ${category.name}."
                }
                _documentUploadProgress.value = DocumentUploadProgress(
                    fileName = prepared.fileName,
                    categoryName = category.name,
                    studentName = student.name,
                    bytesTransferred = prepared.fileSizeBytes,
                    totalBytes = prepared.fileSizeBytes,
                    phase = msg,
                    isCompleted = true,
                )
                _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
                onSuccess()
            }.onFailure { e ->
                val errMsg = extractFirestoreMessage(e, "Document upload failed")
                _documentUploadProgress.value = DocumentUploadProgress(
                    fileName = prepared.fileName,
                    categoryName = category.name,
                    studentName = student.name,
                    bytesTransferred = 0L,
                    totalBytes = prepared.fileSizeBytes,
                    phase = "Upload failed",
                    errorMessage = errMsg,
                    isCompleted = false,
                )
                _feedback.value = AdminFeedback(
                    isBusy = false,
                    message = errMsg,
                    isError = true,
                )
            }
        }
    }

    suspend fun loadStudentDocumentBytes(doc: StudentDocument): Result<ByteArray> =
        repository.loadStudentDocumentBytes(doc)

    fun reviewStudentDocument(
        doc: StudentDocument,
        newStatus: DocumentVerificationStatus,
        notes: String,
        rejectionReason: String,
        allowStudentAccess: Boolean,
        onSuccess: () -> Unit = {},
    ) {
        runMutation("Document marked as ${newStatus.label}.", onSuccess) {
            repository.reviewStudentDocument(doc, newStatus, notes, rejectionReason, allowStudentAccess)
        }
    }

    fun deleteStudentDocument(doc: StudentDocument, onSuccess: () -> Unit = {}) {
        runMutation("Document deleted.", onSuccess) {
            repository.deleteStudentDocument(doc)
        }
    }

    // --- URDU DATE SHEET GENERATOR ---

    fun saveUrduDateSheet(sheet: UrduDateSheet, onSuccess: (UrduDateSheet) -> Unit = {}) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            repository.saveUrduDateSheet(sheet)
                .onSuccess { saved ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = "Urdu date sheet saved for ${saved.className} (${saved.academicSession}).",
                        isError = false
                    )
                    onSuccess(saved)
                }
                .onFailure { e ->
                    _feedback.value = AdminFeedback(
                        isBusy = false,
                        message = extractFirestoreMessage(e, "Failed to save date sheet"),
                        isError = true
                    )
                }
        }
    }

    fun deleteUrduDateSheet(sheet: UrduDateSheet) {
        runMutation("Date sheet deleted.") {
            repository.deleteUrduDateSheet(sheet)
        }
    }

    // --- HOMEWORK, BEHAVIOUR & CLEANLINESS ---

    fun saveHomeworkBatch(records: List<com.example.data.model.DailyHomeworkRecord>, onSuccess: () -> Unit = {}) {
        runMutation("Homework records saved (${records.size} students).", onSuccess) {
            repository.batchUpsertHomeworkRecords(records)
        }
    }

    fun saveBehaviourBatch(records: List<com.example.data.model.StudentBehaviourRecord>, onSuccess: () -> Unit = {}) {
        runMutation("Behaviour ratings saved (${records.size} students).", onSuccess) {
            repository.batchUpsertBehaviourRecords(records)
        }
    }

    fun saveCleanlinessBatch(records: List<com.example.data.model.StudentCleanlinessRecord>, onSuccess: () -> Unit = {}) {
        runMutation("Cleanliness ratings saved (${records.size} students).", onSuccess) {
            repository.batchUpsertCleanlinessRecords(records)
        }
    }

    fun saveHomeworkAssignment(assignment: com.example.data.model.HomeworkAssignment, onSuccess: () -> Unit = {}) {
        runMutation("Homework assignment saved.", onSuccess) {
            repository.saveHomeworkAssignment(assignment)
        }
    }

    fun deleteHomeworkAssignment(assignment: com.example.data.model.HomeworkAssignment) {
        runMutation("Homework assignment deleted.") {
            repository.deleteHomeworkAssignment(assignment)
        }
    }

    fun saveRewardScoringConfig(config: com.example.data.model.RewardScoringConfig, onSuccess: () -> Unit = {}) {
        runMutation("Reward scoring weights saved.", onSuccess) {
            repository.saveRewardScoringConfig(config)
        }
    }

    fun saveRewardList(record: com.example.data.model.SavedRewardListRecord, onSuccess: () -> Unit = {}) {
        runMutation("Reward list saved to history.", onSuccess) {
            repository.saveRewardList(record)
        }
    }

    fun deleteRewardList(record: com.example.data.model.SavedRewardListRecord) {
        runMutation("Reward list deleted.") {
            repository.deleteRewardList(record)
        }
    }

    // --- SMART AUTOMATION & VAULT MANAGEMENT ---

    fun markNotificationRead(notifId: String, isRead: Boolean = true) =
        viewModelScope.launch { smartRepo.markNotificationRead(notifId, isRead) }

    fun markAllNotificationsRead(ids: List<String>) {
        if (ids.isEmpty()) return
        runMutation("Marked ${ids.size} notification(s) as read.") {
            smartRepo.markAllNotificationsRead(ids)
        }
    }

    fun deleteSmartNotification(notifId: String) =
        runMutation("Notification removed.") { smartRepo.deleteSmartNotification(notifId) }

    fun saveAttendanceSchedule(schedule: AttendanceReminderSchedule) =
        runMutation("Attendance reminder schedule saved.") {
            smartRepo.saveAttendanceReminderSchedule(schedule)
        }

    fun deleteAttendanceSchedule(scheduleId: String) =
        runMutation("Reminder schedule deleted.") {
            smartRepo.deleteAttendanceReminderSchedule(scheduleId)
        }

    fun saveDeadlineSettlement(log: DeadlineSettlementLog) =
        runMutation(
            if (log.sessionClosed) "Attendance session closed & logged (no students auto-marked)."
            else "Deadline extended to ${log.revisedDeadline} & logged."
        ) {
            smartRepo.saveDeadlineSettlement(log)
        }

    fun saveAbsenceInquiry(inquiry: AbsenceInquiry) =
        runMutation("Absence inquiry saved for ${inquiry.studentName}.") {
            smartRepo.saveAbsenceInquiry(inquiry)
        }

    fun deleteAbsenceInquiry(inquiryId: String) =
        runMutation("Absence inquiry deleted.") { smartRepo.deleteAbsenceInquiry(inquiryId) }

    fun saveFeeReminderConfig(config: FeeReminderConfig) =
        runMutation("Fee reminder rules saved.") { smartRepo.saveFeeReminderConfig(config) }

    fun saveVaultFolder(folder: VaultFolder) =
        runMutation("Vault folder '${folder.name}' saved.") { smartRepo.saveVaultFolder(folder) }

    fun deleteVaultFolder(folderId: String) =
        runMutation("Vault folder removed.") { smartRepo.deleteVaultFolder(folderId) }

    fun saveStorageQuotaConfig(config: StorageQuotaConfig) =
        runMutation("Storage quota updated.") { smartRepo.saveStorageQuotaConfig(config) }

    fun renameStudentDocument(doc: StudentDocument, newFileName: String) =
        runMutation("Document renamed to '$newFileName'.") {
            smartRepo.renameStudentDocument(doc, newFileName)
        }

    fun moveStudentDocument(doc: StudentDocument, folderId: String, folderName: String) =
        runMutation("Document moved to '${folderName.ifBlank { "Root" }}'.") {
            smartRepo.moveStudentDocument(doc, folderId, folderName)
        }

    fun migrateLegacyDriveDocument(doc: StudentDocument) =
        runMutation("Migrated '${doc.fileName}' to JMB Document Vault (original preserved).") {
            smartRepo.migrateLegacyDriveDocument(doc)
        }

    fun logDocumentAuditEvent(doc: StudentDocument, action: String, details: String) {
        viewModelScope.launch {
            smartRepo.logDocumentAuditEvent(
                doc = doc,
                action = action,
                details = details,
                role = if (isTeacherRole) "teacher" else "admin"
            )
        }
    }

    fun runSmartAutomationChecksNow(context: Context? = null) {
        if (_feedback.value.isBusy) return
        viewModelScope.launch {
            _feedback.value = AdminFeedback(isBusy = true)
            val todayIso = SmartAutomationEngine.nowIsoDate()
            val yesterdayIso = SmartAutomationEngine.shiftDateIso(todayIso, -1)
            val nowHHmm = SmartAutomationEngine.nowTimeHHmm()

            val classes = (classesState.value as? UiState.Success)?.data.orEmpty()
            val students = (studentsState.value as? UiState.Success)?.data.orEmpty()
            val attendance = (attendanceState.value as? UiState.Success)?.data.orEmpty()
            val schedules = (attendanceSchedulesState.value as? UiState.Success)?.data.orEmpty()
            val settlements = (deadlineSettlementsState.value as? UiState.Success)?.data.orEmpty()
            val fees = (feesState.value as? UiState.Success)?.data.orEmpty()
            val feeConfig = feeReminderConfigState.value
            val existingKeys = (smartNotificationsState.value as? UiState.Success)?.data
                .orEmpty()
                .map { it.dedupeKey }
                .filter { it.isNotBlank() }
                .toSet()

            val generated = mutableListOf<SmartNotification>()
            generated += SmartAutomationEngine.evaluateAttendanceAlerts(
                dateIso = todayIso,
                currentTimeHHmm = nowHHmm,
                schedules = schedules,
                settlements = settlements,
                classes = classes,
                students = students,
                attendance = attendance,
                existingDedupeKeys = existingKeys,
            )
            generated += SmartAutomationEngine.generateYesterdayAbsenteeNotifications(
                todayDateIso = todayIso,
                previousDateIso = yesterdayIso,
                classes = classes,
                students = students,
                attendance = attendance,
                existingDedupeKeys = existingKeys,
            )
            if (!isTeacherRole) {
                generated += SmartAutomationEngine.generateFeeReminderNotifications(
                    fees = fees,
                    todayDateIso = todayIso,
                    config = feeConfig,
                    existingDedupeKeys = existingKeys,
                )
            }

            var savedCount = 0
            generated.forEach { notif ->
                val res = smartRepo.saveSmartNotification(notif)
                if (res.isSuccess) {
                    savedCount++
                    if (context != null) {
                        JmbNotificationHelper.showLocalNotification(context, notif)
                    }
                }
            }
            val msg = if (savedCount == 0) {
                "All attendance & fee checks are up to date (0 new alerts)."
            } else {
                "Generated $savedCount new smart notification(s) & synced."
            }
            _feedback.value = AdminFeedback(isBusy = false, message = msg, isError = false)
        }
    }

    private companion object {
        const val TAG = "AdminVM"
        const val STOP_TIMEOUT_MILLIS = 60_000L
    }
}


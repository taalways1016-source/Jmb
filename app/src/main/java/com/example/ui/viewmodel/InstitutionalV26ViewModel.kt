package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ApprovalRequest
import com.example.data.model.ApprovalStatus
import com.example.data.model.BackupLog
import com.example.data.model.Department
import com.example.data.model.HifzLessonRecord
import com.example.data.model.InstitutionalAuditLog
import com.example.data.model.InstitutionalTask
import com.example.data.model.LessonPlan
import com.example.data.model.ManagementPortal
import com.example.data.model.MuhtamimAccessConfig
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.SyllabusProgress
import com.example.data.model.TimetableEntry
import com.example.data.repository.InstitutionalV26Repository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.File

class InstitutionalV26ViewModel(
    private val repo: InstitutionalV26Repository,
    isAdmin: Boolean = true,
    isExecutive: Boolean = isAdmin,
) : ViewModel() {
    constructor(
        context: Context,
        isAdmin: Boolean = true,
        isExecutive: Boolean = isAdmin,
    ) : this(
        repo = InstitutionalV26Repository(context.applicationContext),
        isAdmin = isAdmin,
        isExecutive = isExecutive,
    )

    val portals: StateFlow<List<ManagementPortal>> = repo.observeManagementPortals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val departments: StateFlow<List<Department>> = repo.observeDepartments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val muhtamimControls: StateFlow<List<MuhtamimAccessConfig>> =
        (if (isAdmin) repo.observeMuhtamimControls() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val approvals: StateFlow<List<ApprovalRequest>> = repo.observeApprovals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditLogs: StateFlow<List<InstitutionalAuditLog>> =
        (if (isExecutive) repo.observeAuditLogs() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasks: StateFlow<List<InstitutionalTask>> = repo.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val lessonPlans: StateFlow<List<LessonPlan>> = repo.observeLessonPlans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val syllabusProgress: StateFlow<List<SyllabusProgress>> = repo.observeSyllabusProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val hifzLessons: StateFlow<List<HifzLessonRecord>> = repo.observeHifzLessons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val timetable: StateFlow<List<TimetableEntry>> = repo.observeTimetable()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val backupLogs: StateFlow<List<BackupLog>> =
        (if (isAdmin) repo.observeBackupLogs() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val deliveryLogs: StateFlow<List<NotificationDeliveryLog>> =
        (if (isExecutive) repo.observeNotificationDeliveryLogs() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _lastExportedBackup = MutableStateFlow<File?>(null)
    val lastExportedBackup: StateFlow<File?> = _lastExportedBackup.asStateFlow()

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearExportedBackup() {
        _lastExportedBackup.value = null
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<*>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                withTimeout(20_000L) { block() }
                    .onSuccess { _toastMessage.value = successMessage }
                    .onFailure { _toastMessage.value = it.message ?: "Operation failed." }
            } catch (_: TimeoutCancellationException) {
                _toastMessage.value = "Request timed out. Please check your connection and try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _toastMessage.value = e.message ?: "Operation failed."
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun savePortal(portal: ManagementPortal, previous: ManagementPortal? = null) {
        runAction("Portal '${portal.name}' saved.") { repo.saveManagementPortal(portal, previous) }
    }

    fun archivePortal(portal: ManagementPortal) {
        runAction("Portal '${portal.name}' archived (history kept).") { repo.archiveManagementPortal(portal) }
    }

    fun revokeMember(portal: ManagementPortal, email: String) {
        runAction("Access revoked for $email.") { repo.revokePortalMember(portal, email) }
    }

    fun saveDepartment(dept: Department, previous: Department? = null) {
        runAction("Department '${dept.name}' saved.") { repo.saveDepartment(dept, previous) }
    }

    fun saveMuhtamimConfig(config: MuhtamimAccessConfig, previous: MuhtamimAccessConfig? = null) {
        runAction("Executive access configuration updated.") { repo.saveMuhtamimAccessConfig(config, previous) }
    }

    fun submitApproval(request: ApprovalRequest) {
        runAction("Approval request submitted.") { repo.submitApprovalRequest(request) }
    }

    fun decideApproval(request: ApprovalRequest, status: ApprovalStatus, note: String, actorRole: String = "admin") {
        runAction("Marked as ${status.label}.") { repo.decideApprovalRequest(request, status, note, actorRole) }
    }

    fun saveTask(task: InstitutionalTask, previous: InstitutionalTask? = null) {
        runAction("Task '${task.title}' saved.") { repo.saveTask(task, previous) }
    }

    fun saveLessonPlan(plan: LessonPlan) {
        runAction("Lesson plan saved.") { repo.saveLessonPlan(plan) }
    }

    fun saveSyllabusProgress(item: SyllabusProgress) {
        runAction("Syllabus progress saved.") { repo.saveSyllabusProgress(item) }
    }

    fun saveHifzLesson(record: HifzLessonRecord) {
        runAction("Hifz record saved.") { repo.saveHifzLesson(record) }
    }

    fun saveTimetableEntry(entry: TimetableEntry) {
        runAction("Timetable entry saved.") { repo.saveTimetableEntry(entry) }
    }

    fun exportBackupJson() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                withTimeout(30_000L) { repo.exportInstitutionalBackupJson() }
                    .onSuccess { (file, log) ->
                        _lastExportedBackup.value = file
                        _toastMessage.value = "Backup complete: ${log.recordCount} records (${log.sizeBytes / 1024} KB)."
                    }
                    .onFailure {
                        _toastMessage.value = it.message ?: "Backup export failed."
                    }
            } catch (_: TimeoutCancellationException) {
                _toastMessage.value = "Backup export timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _toastMessage.value = e.message ?: "Backup export failed."
            } finally {
                _isBusy.value = false
            }
        }
    }
}

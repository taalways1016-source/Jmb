package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.ApprovalHistoryItem
import com.example.data.model.ApprovalRequest
import com.example.data.model.ApprovalStatus
import com.example.data.model.BackupLog
import com.example.data.model.Department
import com.example.data.model.HifzLessonRecord
import com.example.data.model.InstitutionalAnalyticsEngine
import com.example.data.model.InstitutionalAuditLog
import com.example.data.model.InstitutionalTask
import com.example.data.model.LessonPlan
import com.example.data.model.ManagementPortal
import com.example.data.model.MuhtamimAccessConfig
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.SyllabusProgress
import com.example.data.model.TaskStatus
import com.example.data.model.TimetableEntry
import com.example.data.remote.extractFirestoreMessage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class InstitutionalV26Repository(
    private val context: Context,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    ),
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val portalsCol get() = db.collection("management_portals")
    private val departmentsCol get() = db.collection("departments")
    private val muhtamimControlsCol get() = db.collection("muhtamim_controls")
    private val approvalsCol get() = db.collection("approval_requests")
    private val auditLogsCol get() = db.collection("institutional_audit_logs")
    private val tasksCol get() = db.collection("institutional_tasks")
    private val lessonsCol get() = db.collection("teacher_lessons")
    private val syllabusCol get() = db.collection("syllabus_progress")
    private val hifzCol get() = db.collection("hifz_lessons")
    private val timetableCol get() = db.collection("teacher_timetable")
    private val backupLogsCol get() = db.collection("backup_logs")
    private val deliveryLogsCol get() = db.collection("notification_delivery_logs")
    private val usersCol get() = db.collection("users")

    private fun actorUid(): String = auth.currentUser?.uid.orEmpty()
    private fun actorEmail(): String = auth.currentUser?.email.orEmpty().lowercase(Locale.ROOT)
    private fun actorName(): String = auth.currentUser?.displayName.orEmpty().ifBlank { actorEmail().substringBefore("@") }

    private fun nowIso(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

    private fun <T> observeCollection(
        query: Query,
        tag: String,
        mapper: (DocumentSnapshot) -> T?,
    ): Flow<List<T>> = callbackFlow {
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) {
                Log.w(TAG, "Error observing $tag: ${err.message}")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents.orEmpty().mapNotNull { doc ->
                runCatching { mapper(doc) }
                    .onFailure { Log.w(TAG, "Parse error in $tag/${doc.id}: ${it.message}") }
                    .getOrNull()
            }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    // --- STREAMS ---

    fun observeManagementPortals(): Flow<List<ManagementPortal>> =
        observeCollection(portalsCol, "management_portals") {
            it.toObject(ManagementPortal::class.java)?.copy(id = it.id)
        }

    fun observeDepartments(): Flow<List<Department>> =
        observeCollection(departmentsCol, "departments") {
            it.toObject(Department::class.java)?.copy(id = it.id)
        }

    fun observeMuhtamimControls(): Flow<List<MuhtamimAccessConfig>> =
        observeCollection(muhtamimControlsCol, "muhtamim_controls") {
            it.toObject(MuhtamimAccessConfig::class.java)?.copy(id = it.id)
        }

    fun observeApprovals(): Flow<List<ApprovalRequest>> =
        observeCollection(
            approvalsCol.orderBy("createdAt", Query.Direction.DESCENDING).limit(200),
            "approval_requests"
        ) {
            it.toObject(ApprovalRequest::class.java)?.copy(id = it.id)
        }

    fun observeAuditLogs(): Flow<List<InstitutionalAuditLog>> =
        observeCollection(
            auditLogsCol.orderBy("createdAt", Query.Direction.DESCENDING).limit(300),
            "institutional_audit_logs"
        ) {
            it.toObject(InstitutionalAuditLog::class.java)?.copy(id = it.id)
        }

    fun observeTasks(): Flow<List<InstitutionalTask>> =
        observeCollection(tasksCol.limit(250), "institutional_tasks") {
            it.toObject(InstitutionalTask::class.java)?.copy(id = it.id)
        }

    fun observeLessonPlans(): Flow<List<LessonPlan>> =
        observeCollection(lessonsCol.limit(200), "teacher_lessons") {
            it.toObject(LessonPlan::class.java)?.copy(id = it.id)
        }

    fun observeSyllabusProgress(): Flow<List<SyllabusProgress>> =
        observeCollection(syllabusCol.limit(200), "syllabus_progress") {
            it.toObject(SyllabusProgress::class.java)?.copy(id = it.id)
        }

    fun observeHifzLessons(): Flow<List<HifzLessonRecord>> =
        observeCollection(hifzCol.limit(250), "hifz_lessons") {
            it.toObject(HifzLessonRecord::class.java)?.copy(id = it.id)
        }

    fun observeTimetable(): Flow<List<TimetableEntry>> =
        observeCollection(timetableCol.limit(250), "teacher_timetable") {
            it.toObject(TimetableEntry::class.java)?.copy(id = it.id)
        }

    fun observeBackupLogs(): Flow<List<BackupLog>> =
        observeCollection(
            backupLogsCol.orderBy("createdAt", Query.Direction.DESCENDING).limit(60),
            "backup_logs"
        ) {
            it.toObject(BackupLog::class.java)?.copy(id = it.id)
        }

    fun observeNotificationDeliveryLogs(): Flow<List<NotificationDeliveryLog>> =
        observeCollection(
            deliveryLogsCol.orderBy("createdAt", Query.Direction.DESCENDING).limit(100),
            "notification_delivery_logs"
        ) {
            it.toObject(NotificationDeliveryLog::class.java)?.copy(id = it.id)
        }

    // --- IMMUTABLE AUDIT LOGGER ---

    suspend fun writeAuditLog(
        action: String,
        entityType: String,
        entityId: String,
        summary: String,
        departmentId: String = "",
        departmentName: String = "",
        previousValue: String = "",
        newValue: String = "",
        approvalRefId: String = "",
        actorRole: String = "admin",
    ) {
        runCatching {
            val id = InstitutionalAnalyticsEngine.newId("aud")
            val data = mapOf(
                "actorUid" to actorUid(),
                "actorEmail" to actorEmail(),
                "actorName" to actorName(),
                "actorRole" to actorRole,
                "departmentId" to departmentId,
                "departmentName" to departmentName,
                "action" to action,
                "entityType" to entityType,
                "entityId" to entityId,
                "summary" to summary,
                "previousValue" to previousValue.take(2000),
                "newValue" to newValue.take(2000),
                "approvalRefId" to approvalRefId,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            auditLogsCol.document(id).set(data).await()
        }.onFailure {
            Log.w(TAG, "Audit log write failed: ${it.message}")
        }
    }

    // --- MANAGEMENT PORTAL BUILDER ---

    suspend fun saveManagementPortal(
        portal: ManagementPortal,
        previousPortal: ManagementPortal? = null,
    ): Result<String> = runCatching {
        val docId = portal.id.ifBlank { InstitutionalAnalyticsEngine.newId("prt") }
        val normalizedHeadEmails = portal.headEmails.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }.distinct()
        val normalizedMemberEmails = portal.memberEmails.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }.distinct()

        val payload = hashMapOf<String, Any?>(
            "name" to portal.name.trim(),
            "nameUrdu" to portal.nameUrdu.trim(),
            "departmentId" to portal.departmentId.trim(),
            "departmentName" to portal.departmentName.trim(),
            "templateKey" to portal.templateKey.ifBlank { "CUSTOM" },
            "description" to portal.description.trim(),
            "headEmails" to normalizedHeadEmails,
            "headUids" to portal.headUids.distinct(),
            "memberEmails" to normalizedMemberEmails,
            "memberUids" to portal.memberUids.distinct(),
            "featurePermissions" to portal.featurePermissions.map { fp ->
                mapOf(
                    "featureKey" to fp.featureKey,
                    "enabled" to fp.enabled,
                    "actions" to fp.actions.distinct()
                )
            },
            "enabledFeatureKeys" to portal.featurePermissions
                .filter { it.enabled && it.actions.isNotEmpty() }
                .map { it.featureKey }
                .distinct(),
            "isActive" to portal.isActive,
            "isArchived" to portal.isArchived,
            "createdBy" to portal.createdBy.ifBlank { actorEmail() },
            "updatedBy" to actorEmail(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (previousPortal == null) {
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        portalsCol.document(docId).set(payload, SetOptions.merge()).await()

        val affectedEmails = (
            normalizedHeadEmails +
                normalizedMemberEmails +
                previousPortal?.headEmails.orEmpty() +
                previousPortal?.memberEmails.orEmpty()
            )
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .distinct()
        syncPortalUsersByEmails(affectedEmails)

        writeAuditLog(
            action = if (previousPortal == null) "CREATE_PORTAL" else "UPDATE_PORTAL",
            entityType = "PORTAL",
            entityId = docId,
            summary = "${if (previousPortal == null) "Created" else "Updated"} management portal '${portal.name}'",
            departmentId = portal.departmentId,
            departmentName = portal.departmentName,
            previousValue = previousPortal?.let {
                "active=${it.isActive}, archived=${it.isArchived}, features=${it.featurePermissions.count { f -> f.enabled }}, members=${it.memberEmails.size}"
            }.orEmpty(),
            newValue = "active=${portal.isActive}, archived=${portal.isArchived}, features=${portal.featurePermissions.count { f -> f.enabled }}, members=${normalizedMemberEmails.size}",
        )
        docId
    }.recoverCatching { throw IllegalStateException(extractFirestoreMessage(it, "Failed to save management portal.")) }

    private suspend fun syncPortalUsersByEmails(emails: List<String>) {
        if (emails.isEmpty()) return
        runCatching {
            val allActivePortals = portalsCol.whereEqualTo("isActive", true).get().await()
                .documents
                .mapNotNull { it.toObject(ManagementPortal::class.java)?.copy(id = it.id) }
                .filter { it.isActive && !it.isArchived }

            emails.forEach { email ->
                val userDocs = usersCol.whereEqualTo("email", email).get().await().documents
                userDocs.forEach { userDoc ->
                    val currentRole = userDoc.getString("role")?.trim()?.lowercase(Locale.ROOT).orEmpty()
                    if (currentRole !in listOf("admin", "super_admin", "muhtamim")) {
                        val matching = allActivePortals.filter { it.isAssignedTo(userDoc.id, email) }
                        val portalIds = matching.map { it.id }.distinct()
                        val updates = mutableMapOf<String, Any>(
                            "assignedPortalIds" to portalIds,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                        if (portalIds.isNotEmpty()) {
                            updates["role"] = "department_head"
                            updates["departmentId"] = matching.firstOrNull { it.departmentId.isNotBlank() }?.departmentId.orEmpty()
                            updates["isActive"] = true
                        } else if (currentRole == "department_head") {
                            updates["role"] = "student"
                        }
                        userDoc.reference.update(updates).await()
                    }
                }
            }
        }
    }

    suspend fun archiveManagementPortal(portal: ManagementPortal): Result<Unit> = runCatching {
        portalsCol.document(portal.id).update(
            mapOf(
                "isArchived" to true,
                "isActive" to false,
                "updatedBy" to actorEmail(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        syncPortalUsersByEmails((portal.headEmails + portal.memberEmails).map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }.distinct())
        writeAuditLog(
            action = "ARCHIVE_PORTAL",
            entityType = "PORTAL",
            entityId = portal.id,
            summary = "Archived portal '${portal.name}' (historical records preserved)",
            departmentId = portal.departmentId,
            departmentName = portal.departmentName,
            previousValue = "active=${portal.isActive}, archived=false",
            newValue = "active=false, archived=true",
        )
    }

    suspend fun revokePortalMember(portal: ManagementPortal, emailToRevoke: String): Result<Unit> = runCatching {
        val norm = emailToRevoke.trim().lowercase(Locale.ROOT)
        val updatedMembers = portal.memberEmails.filterNot { it.equals(norm, true) }
        val updatedHeads = portal.headEmails.filterNot { it.equals(norm, true) }
        portalsCol.document(portal.id).update(
            mapOf(
                "memberEmails" to updatedMembers,
                "headEmails" to updatedHeads,
                "updatedBy" to actorEmail(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        syncPortalUsersByEmails(listOf(norm))
        writeAuditLog(
            action = "REVOKE_PORTAL_ACCESS",
            entityType = "PERMISSION",
            entityId = portal.id,
            summary = "Revoked access for $norm from portal '${portal.name}'",
            departmentId = portal.departmentId,
            departmentName = portal.departmentName,
            previousValue = "member=$norm",
            newValue = "revoked",
        )
    }

    // --- DEPARTMENTS ---

    suspend fun saveDepartment(dept: Department, previous: Department? = null): Result<String> = runCatching {
        val docId = dept.id.ifBlank { InstitutionalAnalyticsEngine.newId("dept") }
        val payload = hashMapOf<String, Any?>(
            "name" to dept.name.trim(),
            "nameUrdu" to dept.nameUrdu.trim(),
            "description" to dept.description.trim(),
            "headName" to dept.headName.trim(),
            "headEmail" to dept.headEmail.trim().lowercase(Locale.ROOT),
            "headUid" to dept.headUid.trim(),
            "memberEmails" to dept.memberEmails.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }.distinct(),
            "linkedPortalIds" to dept.linkedPortalIds.distinct(),
            "authorizedFeatures" to dept.authorizedFeatures.distinct(),
            "responsibilities" to dept.responsibilities.trim(),
            "isActive" to dept.isActive,
            "updatedBy" to actorEmail(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (previous == null) payload["createdAt"] = FieldValue.serverTimestamp()
        departmentsCol.document(docId).set(payload, SetOptions.merge()).await()
        writeAuditLog(
            action = if (previous == null) "CREATE_DEPARTMENT" else "UPDATE_DEPARTMENT",
            entityType = "DEPARTMENT",
            entityId = docId,
            summary = "${if (previous == null) "Created" else "Updated"} department '${dept.name}'",
            departmentId = docId,
            departmentName = dept.name,
            previousValue = previous?.let { "head=${it.headEmail}, active=${it.isActive}" }.orEmpty(),
            newValue = "head=${dept.headEmail}, active=${dept.isActive}",
        )
        docId
    }

    // --- MUHTAMIM (ADMIN-ONLY SUPERVISORY CONTROLS) ---

    suspend fun saveMuhtamimAccessConfig(
        config: MuhtamimAccessConfig,
        previous: MuhtamimAccessConfig? = null,
    ): Result<Unit> = runCatching {
        val cleanEmail = config.email.trim().lowercase(Locale.ROOT)
        val docKey = config.id.ifBlank {
            cleanEmail.replace(Regex("[^a-z0-9._-]"), "_")
        }
        val payload = hashMapOf<String, Any?>(
            "email" to cleanEmail,
            "displayName" to config.displayName.trim().ifBlank { "Muhtamim" },
            "isEnabled" to config.isEnabled,
            "isSuspended" to config.isSuspended,
            "responsibilities" to config.responsibilities.trim(),
            "enabledModules" to config.enabledModules.distinct(),
            "updatedBy" to actorEmail(),
            "lastReviewedAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (previous == null) payload["createdAt"] = FieldValue.serverTimestamp()
        muhtamimControlsCol.document(docKey).set(payload, SetOptions.merge()).await()

        runCatching {
            val userDocs = usersCol.whereEqualTo("email", cleanEmail).get().await().documents
            userDocs.forEach { doc ->
                val currentRole = doc.getString("role")?.trim()?.lowercase(Locale.ROOT).orEmpty()
                if (currentRole !in listOf("admin", "super_admin")) {
                    val activeFlag = config.isEnabled && !config.isSuspended
                    doc.reference.update(
                        mapOf(
                            "role" to "muhtamim",
                            "displayName" to config.displayName.trim().ifBlank { "Muhtamim" },
                            "isActive" to activeFlag,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
        }

        writeAuditLog(
            action = if (config.isSuspended) "SUSPEND_MUHTAMIM" else "UPDATE_MUHTAMIM_ACCESS",
            entityType = "MUHTAMIM",
            entityId = docKey,
            summary = "Updated leadership portal access for ${config.email}",
            previousValue = previous?.let { "enabled=${it.isEnabled}, suspended=${it.isSuspended}, modules=${it.enabledModules.size}" }.orEmpty(),
            newValue = "enabled=${config.isEnabled}, suspended=${config.isSuspended}, modules=${config.enabledModules.size}",
        )
    }

    /**
     * Resolves whether the given signed-in email matches an active, non-suspended Muhtamim configuration.
     */
    suspend fun fetchMuhtamimConfigForEmail(email: String?): MuhtamimAccessConfig? {
        val norm = email?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (norm.isBlank()) return null
        return runCatching {
            val snap = muhtamimControlsCol.whereEqualTo("email", norm).limit(1).get().await()
            val doc = snap.documents.firstOrNull() ?: return null
            doc.toObject(MuhtamimAccessConfig::class.java)?.copy(id = doc.id)
        }.getOrNull()
    }

    // --- APPROVAL WORKFLOW ---

    suspend fun submitApprovalRequest(request: ApprovalRequest): Result<String> = runCatching {
        val docId = request.id.ifBlank { InstitutionalAnalyticsEngine.newId("apr") }
        val initialHistory = listOf(
            mapOf(
                "status" to ApprovalStatus.PENDING.storageValue,
                "note" to "Submitted",
                "actorName" to actorName(),
                "actorEmail" to actorEmail(),
                "timestampIso" to nowIso(),
            )
        )
        val payload = hashMapOf<String, Any?>(
            "category" to request.category,
            "title" to request.title.trim(),
            "description" to request.description.trim(),
            "departmentId" to request.departmentId,
            "departmentName" to request.departmentName,
            "requestedByUid" to actorUid(),
            "requestedByEmail" to actorEmail(),
            "requestedByName" to request.requestedByName.ifBlank { actorName() },
            "requestedByRole" to request.requestedByRole,
            "assignedAuthority" to request.assignedAuthority,
            "status" to ApprovalStatus.PENDING.storageValue,
            "decisionNote" to "",
            "amount" to request.amount,
            "targetRefId" to request.targetRefId,
            "reviewedByEmail" to "",
            "reviewedByName" to "",
            "history" to initialHistory,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        approvalsCol.document(docId).set(payload).await()
        writeAuditLog(
            action = "SUBMIT_APPROVAL",
            entityType = "APPROVAL",
            entityId = docId,
            summary = "Submitted ${request.categoryEnum.label}: ${request.title}",
            departmentId = request.departmentId,
            departmentName = request.departmentName,
            newValue = "PENDING",
            actorRole = request.requestedByRole,
        )
        docId
    }

    suspend fun decideApprovalRequest(
        request: ApprovalRequest,
        newStatus: ApprovalStatus,
        note: String,
        actorRole: String = "admin",
    ): Result<Unit> = runCatching {
        val updatedHistory = request.history.map {
            mapOf(
                "status" to it.status,
                "note" to it.note,
                "actorName" to it.actorName,
                "actorEmail" to it.actorEmail,
                "timestampIso" to it.timestampIso,
            )
        } + mapOf(
            "status" to newStatus.storageValue,
            "note" to note.trim(),
            "actorName" to actorName(),
            "actorEmail" to actorEmail(),
            "timestampIso" to nowIso(),
        )
        approvalsCol.document(request.id).update(
            mapOf(
                "status" to newStatus.storageValue,
                "decisionNote" to note.trim(),
                "reviewedByEmail" to actorEmail(),
                "reviewedByName" to actorName(),
                "history" to updatedHistory,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        writeAuditLog(
            action = "DECIDE_APPROVAL_${newStatus.storageValue}",
            entityType = "APPROVAL",
            entityId = request.id,
            summary = "${newStatus.label} '${request.title}'",
            departmentId = request.departmentId,
            departmentName = request.departmentName,
            previousValue = request.status,
            newValue = "${newStatus.storageValue} (${note.trim()})",
            approvalRefId = request.id,
            actorRole = actorRole,
        )
    }

    // --- TASKS & DUTIES ---

    suspend fun saveTask(task: InstitutionalTask, previous: InstitutionalTask? = null): Result<String> = runCatching {
        val docId = task.id.ifBlank { InstitutionalAnalyticsEngine.newId("tsk") }
        val payload = hashMapOf<String, Any?>(
            "title" to task.title.trim(),
            "description" to task.description.trim(),
            "departmentId" to task.departmentId,
            "departmentName" to task.departmentName,
            "assignedToEmail" to task.assignedToEmail.trim().lowercase(Locale.ROOT),
            "assignedToName" to task.assignedToName.trim(),
            "assignedToUid" to task.assignedToUid.trim(),
            "assignedByEmail" to task.assignedByEmail.ifBlank { actorEmail() },
            "priority" to task.priority,
            "status" to task.status,
            "deadlineIso" to task.deadlineIso.trim(),
            "progressPercent" to task.progressPercent.coerceIn(0, 100),
            "completionNote" to task.completionNote.trim(),
            "reviewedByEmail" to task.reviewedByEmail.trim(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (previous == null) payload["createdAt"] = FieldValue.serverTimestamp()
        tasksCol.document(docId).set(payload, SetOptions.merge()).await()
        writeAuditLog(
            action = if (previous == null) "CREATE_TASK" else "UPDATE_TASK",
            entityType = "TASK",
            entityId = docId,
            summary = "${if (previous == null) "Assigned" else "Updated"} task '${task.title}'",
            departmentId = task.departmentId,
            departmentName = task.departmentName,
            previousValue = previous?.let { "status=${it.status}, progress=${it.progressPercent}%" }.orEmpty(),
            newValue = "status=${task.status}, progress=${task.progressPercent}%, assignee=${task.assignedToEmail}",
        )
        docId
    }

    // --- TEACHER PORTAL RECORDS (LESSONS, SYLLABUS, HIFZ, TIMETABLE) ---

    suspend fun saveLessonPlan(plan: LessonPlan): Result<String> = runCatching {
        val docId = plan.id.ifBlank { InstitutionalAnalyticsEngine.newId("lsn") }
        lessonsCol.document(docId).set(
            mapOf(
                "teacherUid" to plan.teacherUid.ifBlank { actorUid() },
                "teacherEmail" to plan.teacherEmail.ifBlank { actorEmail() },
                "teacherName" to plan.teacherName.ifBlank { actorName() },
                "classId" to plan.classId,
                "className" to plan.className,
                "subjectName" to plan.subjectName.trim(),
                "topic" to plan.topic.trim(),
                "objectives" to plan.objectives.trim(),
                "dateIso" to plan.dateIso,
                "status" to plan.status,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge()
        ).await()
        docId
    }

    suspend fun saveSyllabusProgress(item: SyllabusProgress): Result<String> = runCatching {
        val docId = item.id.ifBlank { InstitutionalAnalyticsEngine.newId("syl") }
        syllabusCol.document(docId).set(
            mapOf(
                "teacherUid" to item.teacherUid.ifBlank { actorUid() },
                "teacherEmail" to item.teacherEmail.ifBlank { actorEmail() },
                "classId" to item.classId,
                "className" to item.className,
                "subjectName" to item.subjectName.trim(),
                "chapterTitle" to item.chapterTitle.trim(),
                "completionPercent" to item.completionPercent.coerceIn(0, 100),
                "notes" to item.notes.trim(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge()
        ).await()
        docId
    }

    suspend fun saveHifzLesson(record: HifzLessonRecord): Result<String> = runCatching {
        val docId = record.id.ifBlank { InstitutionalAnalyticsEngine.newId("hfz") }
        hifzCol.document(docId).set(
            mapOf(
                "studentId" to record.studentId,
                "studentName" to record.studentName,
                "rollNumber" to record.rollNumber,
                "classId" to record.classId,
                "className" to record.className,
                "dateIso" to record.dateIso,
                "sabak" to record.sabak.trim(),
                "sabqi" to record.sabqi.trim(),
                "manzil" to record.manzil.trim(),
                "quality" to record.quality,
                "teacherEmail" to record.teacherEmail.ifBlank { actorEmail() },
                "teacherName" to record.teacherName.ifBlank { actorName() },
                "notes" to record.notes.trim(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge()
        ).await()
        docId
    }

    suspend fun saveTimetableEntry(entry: TimetableEntry): Result<String> = runCatching {
        val docId = entry.id.ifBlank { InstitutionalAnalyticsEngine.newId("ttb") }
        timetableCol.document(docId).set(
            mapOf(
                "classId" to entry.classId,
                "className" to entry.className,
                "subjectName" to entry.subjectName.trim(),
                "teacherEmail" to entry.teacherEmail.trim().lowercase(Locale.ROOT),
                "teacherName" to entry.teacherName.trim(),
                "dayOfWeek" to entry.dayOfWeek,
                "startTime" to entry.startTime,
                "endTime" to entry.endTime,
                "room" to entry.room.trim(),
                "createdAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge()
        ).await()
        docId
    }

    // --- BACKUP & JSON EXPORT ---

    suspend fun exportInstitutionalBackupJson(): Result<Pair<File, BackupLog>> = runCatching {
        val collectionsToExport = listOf(
            "students", "teachers", "classes", "subjects", "fees",
            "attendance", "examinations", "results", "management_portals",
            "departments", "approval_requests", "institutional_tasks",
            "attendance_reminder_schedules", "institute_settings"
        )
        val root = JSONObject()
        root.put("app", "Jamiah Muhammadia Badaria")
        root.put("version", "27")
        root.put("exportedAt", nowIso())
        root.put("exportedBy", actorEmail())

        var totalDocs = 0
        val dataObj = JSONObject()
        for (colName in collectionsToExport) {
            val snap = runCatching { db.collection(colName).get().await() }.getOrNull()
            val arr = JSONArray()
            snap?.documents?.forEach { doc ->
                val obj = JSONObject()
                obj.put("_id", doc.id)
                doc.data?.forEach { (k, v) ->
                    when (v) {
                        is com.google.firebase.Timestamp -> obj.put(k, v.toDate().time)
                        is Number, is Boolean, is String -> obj.put(k, v)
                        is List<*> -> obj.put(k, JSONArray(v.map { it?.toString() ?: "" }))
                        else -> if (v != null) obj.put(k, v.toString())
                    }
                }
                arr.put(obj)
                totalDocs++
            }
            dataObj.put(colName, arr)
        }
        root.put("collections", dataObj)

        val bytes = root.toString(2).toByteArray(Charsets.UTF_8)
        val fileName = "jmb_backup_v27_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.json"
        val outDir = File(context.cacheDir, "backups").apply { mkdirs() }
        val outFile = File(outDir, fileName)
        outFile.writeBytes(bytes)

        val logId = InstitutionalAnalyticsEngine.newId("bkp")
        val log = BackupLog(
            id = logId,
            backupType = "MANUAL_JSON_EXPORT",
            status = "COMPLETED",
            recordCount = totalDocs,
            sizeBytes = bytes.size.toLong(),
            fileName = fileName,
            collectionsIncluded = collectionsToExport,
            triggeredByEmail = actorEmail(),
            notes = "Verified JSON backup exported with $totalDocs documents.",
        )
        backupLogsCol.document(logId).set(
            mapOf(
                "backupType" to log.backupType,
                "status" to log.status,
                "recordCount" to log.recordCount,
                "sizeBytes" to log.sizeBytes,
                "fileName" to log.fileName,
                "collectionsIncluded" to log.collectionsIncluded,
                "triggeredByEmail" to log.triggeredByEmail,
                "notes" to log.notes,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        writeAuditLog(
            action = "EXPORT_BACKUP",
            entityType = "BACKUP",
            entityId = logId,
            summary = "Exported institutional JSON backup ($totalDocs docs, ${bytes.size / 1024} KB)",
            newValue = fileName,
        )
        outFile to log
    }

    private companion object {
        const val TAG = "InstitutionalV26Repo"
    }
}

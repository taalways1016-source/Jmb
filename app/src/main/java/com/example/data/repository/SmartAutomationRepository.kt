package com.example.data.repository

import com.example.data.model.AbsenceInquiry
import com.example.data.model.AttendanceReminderSchedule
import com.example.data.model.DeadlineSettlementLog
import com.example.data.model.DocumentAuditLog
import com.example.data.model.FeeReminderConfig
import com.example.data.model.SmartNotification
import com.example.data.model.StorageQuotaConfig
import com.example.data.model.StudentDocument
import com.example.data.model.VaultFolder
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.util.GoogleDriveStorageHelper
import com.example.util.StudentDocumentFileHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Modular repository class for JMB Master Upgrade collections:
 * - Smart Notifications, Attendance Reminder Schedules, Deadline Settlements
 * - Absence Inquiries, Fee Reminder Config
 * - JMB Document Vault Folders, Rename/Move, Audit Logs, Storage Quota & Legacy Migration
 */
class SmartAutomationRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun actorEmail(): String = auth.currentUser?.email.orEmpty().take(200)
    private fun actorName(): String = auth.currentUser?.displayName.orEmpty().ifBlank { actorEmail() }.take(140)

    // ---- Smart Notifications ----

    fun observeSmartNotifications(): Flow<List<SmartNotification>> =
        db.collection("smart_notifications")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(200)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap -> snap.documents.mapNotNull { it.toObject(SmartNotification::class.java)?.copy(id = it.id) } }

    suspend fun saveSmartNotification(notif: SmartNotification): Result<String> = runCatching {
        requireUid()
        val cleanId = if (notif.dedupeKey.isNotBlank()) {
            notif.dedupeKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(140)
        } else {
            notif.id.ifBlank { "notif_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}" }
        }
        val ref = db.collection("smart_notifications").document(cleanId)
        val existing = ref.get().await()
        if (existing.exists() && notif.dedupeKey.isNotBlank()) {
            return@runCatching cleanId // Duplicate prevention!
        }
        val payload = hashMapOf<String, Any?>(
            "dedupeKey" to notif.dedupeKey.take(200),
            "title" to notif.title.trim().take(200),
            "titleUrdu" to notif.titleUrdu.trim().take(200),
            "body" to notif.body.trim().take(2000),
            "category" to notif.category,
            "priority" to notif.priority,
            "classId" to notif.classId.take(128),
            "className" to notif.className.take(100),
            "dateIso" to notif.dateIso.take(20),
            "studentIds" to notif.studentIds.take(300),
            "rollNumbers" to notif.rollNumbers.take(300),
            "outstandingAmount" to notif.outstandingAmount.coerceAtLeast(0.0),
            "isRead" to notif.isRead,
            "targetRole" to notif.targetRole.take(40),
            "targetUid" to notif.targetUid.take(128),
            "deepLinkRoute" to notif.deepLinkRoute.take(80),
            "deliveryStatus" to notif.deliveryStatus.ifBlank { "RECORDED" }.take(40),
            "deliveryNote" to notif.deliveryNote.take(300),
            "createdBy" to (notif.createdBy.ifBlank { actorEmail() }).take(200),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        cleanId
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.WRITE, "smart_notifications") }

    suspend fun markNotificationRead(notifId: String, isRead: Boolean = true): Result<Unit> = runCatching {
        requireUid()
        db.collection("smart_notifications").document(notifId).update(
            mapOf("isRead" to isRead, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.UPDATE, "smart_notifications/$notifId") }

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> = runCatching {
        requireUid()
        ids.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { id ->
                batch.update(
                    db.collection("smart_notifications").document(id),
                    mapOf("isRead" to true, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.UPDATE, "smart_notifications") }

    suspend fun deleteSmartNotification(notifId: String): Result<Unit> = runCatching {
        requireUid()
        db.collection("smart_notifications").document(notifId).delete().await()
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.DELETE, "smart_notifications/$notifId") }

    // ---- Attendance Reminder Schedules ----

    fun observeAttendanceReminderSchedules(): Flow<List<AttendanceReminderSchedule>> =
        db.collection("attendance_reminder_schedules")
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap -> snap.documents.mapNotNull { it.toObject(AttendanceReminderSchedule::class.java)?.copy(id = it.id) } }

    suspend fun saveAttendanceReminderSchedule(schedule: AttendanceReminderSchedule): Result<String> = runCatching {
        requireUid()
        val id = schedule.id.ifBlank { "sched_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}" }
        val payload = hashMapOf<String, Any?>(
            "title" to schedule.title.trim().ifBlank { "Attendance Schedule" }.take(140),
            "scope" to if (schedule.scope == "CLASS") "CLASS" else "ALL",
            "classId" to schedule.classId.take(128),
            "className" to schedule.className.take(120),
            "deadlineTime" to schedule.deadlineTime.trim().ifBlank { "09:00" }.take(10),
            "reminderTimes" to schedule.reminderTimes.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(24),
            "workingDays" to schedule.workingDays.take(7),
            "holidays" to schedule.holidays.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(120),
            "recipientRoles" to schedule.recipientRoles.take(10),
            "intervalMinutes" to schedule.intervalMinutes.coerceIn(1, 240),
            "escalationEnabled" to schedule.escalationEnabled,
            "escalationAfterMinutes" to schedule.escalationAfterMinutes.coerceIn(5, 720),
            "escalationRecipientEmail" to schedule.escalationRecipientEmail.trim().take(200),
            "timezone" to schedule.timezone.ifBlank { AttendanceReminderSchedule.DEFAULT_TIMEZONE }.take(60),
            "isEnabled" to schedule.isEnabled,
            "updatedBy" to actorEmail(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val ref = db.collection("attendance_reminder_schedules").document(id)
        if (schedule.createdAt == null) payload["createdAt"] = FieldValue.serverTimestamp()
        ref.set(payload).await()
        id
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.WRITE, "attendance_reminder_schedules") }

    suspend fun deleteAttendanceReminderSchedule(id: String): Result<Unit> = runCatching {
        requireUid()
        db.collection("attendance_reminder_schedules").document(id).delete().await()
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.DELETE, "attendance_reminder_schedules/$id") }

    // ---- Deadline Settlement History ----

    fun observeDeadlineSettlements(): Flow<List<DeadlineSettlementLog>> =
        db.collection("deadline_settlements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(120)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap -> snap.documents.mapNotNull { it.toObject(DeadlineSettlementLog::class.java)?.copy(id = it.id) } }

    suspend fun saveDeadlineSettlement(log: DeadlineSettlementLog): Result<String> = runCatching {
        requireUid()
        val id = "settle_${log.dateIso}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        db.collection("deadline_settlements").document(id).set(
            mapOf(
                "dateIso" to log.dateIso.take(20),
                "classId" to log.classId.take(128),
                "className" to log.className.ifBlank { "All Classes" }.take(120),
                "originalDeadline" to log.originalDeadline.take(12),
                "revisedDeadline" to log.revisedDeadline.take(12),
                "sessionClosed" to log.sessionClosed,
                "reason" to log.reason.trim().take(500),
                "changedBy" to actorName(),
                "changedByEmail" to actorEmail(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        id
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.WRITE, "deadline_settlements") }

    // ---- Absence Inquiries ----

    fun observeAbsenceInquiries(): Flow<List<AbsenceInquiry>> =
        db.collection("absence_inquiries")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(300)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap -> snap.documents.mapNotNull { it.toObject(AbsenceInquiry::class.java)?.copy(id = it.id) } }

    suspend fun saveAbsenceInquiry(inquiry: AbsenceInquiry): Result<String> = runCatching {
        requireUid()
        val id = inquiry.id.ifBlank { "inq_${inquiry.absentDateIso}_${inquiry.studentId.take(40)}" }
        val ref = db.collection("absence_inquiries").document(id)
        val existing = ref.get().await()
        val payload = hashMapOf<String, Any?>(
            "studentId" to inquiry.studentId.take(128),
            "studentName" to inquiry.studentName.trim().ifBlank { "Student" }.take(120),
            "rollNumber" to inquiry.rollNumber.take(64),
            "classId" to inquiry.classId.take(128),
            "className" to inquiry.className.take(120),
            "absentDateIso" to inquiry.absentDateIso.take(20),
            "status" to inquiry.status,
            "absenceReason" to inquiry.absenceReason.trim().take(500),
            "parentContacted" to inquiry.parentContacted,
            "followUpNotes" to inquiry.followUpNotes.trim().take(1000),
            "inquiryDateIso" to inquiry.inquiryDateIso.take(20),
            "staffMember" to inquiry.staffMember.ifBlank { actorName() }.take(140),
            "staffEmail" to inquiry.staffEmail.ifBlank { actorEmail() }.take(200),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (existing.exists()) {
            payload["createdAt"] = existing.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
        } else {
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        ref.set(payload).await()
        id
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.WRITE, "absence_inquiries") }

    suspend fun deleteAbsenceInquiry(id: String): Result<Unit> = runCatching {
        requireUid()
        db.collection("absence_inquiries").document(id).delete().await()
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.DELETE, "absence_inquiries/$id") }

    // ---- Fee Reminder Config ----

    fun observeFeeReminderConfig(): Flow<FeeReminderConfig> =
        db.collection("institute_settings").document("fee_reminders")
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap -> snap.toObject(FeeReminderConfig::class.java) ?: FeeReminderConfig() }

    suspend fun saveFeeReminderConfig(config: FeeReminderConfig): Result<Unit> = runCatching {
        requireUid()
        db.collection("institute_settings").document("fee_reminders").set(
            mapOf(
                "isEnabled" to config.isEnabled,
                "daysBeforeDue" to config.daysBeforeDue.take(12),
                "daysAfterDue" to config.daysAfterDue.take(12),
                "notifyRoles" to config.notifyRoles.take(10),
                "recipientEmails" to config.recipientEmails.take(30),
                "updatedBy" to actorEmail(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.WRITE, "institute_settings/fee_reminders") }

    // ---- JMB Document Vault: Folders, Rename/Move, Audit Logs, Storage Quota & Migration ----

    fun observeVaultFolders(): Flow<List<VaultFolder>> =
        db.collection("vault_folders")
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap -> snap.documents.mapNotNull { it.toObject(VaultFolder::class.java)?.copy(id = it.id) } }

    suspend fun saveVaultFolder(folder: VaultFolder): Result<String> = runCatching {
        requireUid()
        val id = folder.id.ifBlank { "fld_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}" }
        val payload = hashMapOf<String, Any?>(
            "name" to folder.name.trim().ifBlank { "Folder" }.take(120),
            "parentFolderId" to folder.parentFolderId.take(128),
            "classId" to folder.classId.take(128),
            "className" to folder.className.take(120),
            "createdBy" to actorEmail(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (folder.createdAt == null) payload["createdAt"] = FieldValue.serverTimestamp()
        db.collection("vault_folders").document(id).set(payload).await()
        id
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.WRITE, "vault_folders") }

    suspend fun deleteVaultFolder(id: String): Result<Unit> = runCatching {
        requireUid()
        db.collection("vault_folders").document(id).delete().await()
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.DELETE, "vault_folders/$id") }

    fun observeDocumentAuditLogs(): Flow<List<DocumentAuditLog>> =
        db.collection("document_audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(200)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap -> snap.documents.mapNotNull { it.toObject(DocumentAuditLog::class.java)?.copy(id = it.id) } }

    suspend fun logDocumentAuditEvent(
        doc: StudentDocument,
        action: String,
        details: String,
        role: String = "admin",
    ): Result<Unit> = runCatching {
        requireUid()
        db.collection("document_audit_logs").add(
            mapOf(
                "documentId" to doc.id.take(160),
                "fileName" to doc.fileName.take(200),
                "studentId" to doc.studentId.take(128),
                "studentName" to doc.studentName.take(140),
                "action" to action,
                "actorEmail" to actorEmail(),
                "actorRole" to role.take(40),
                "details" to details.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }

    fun observeStorageQuotaConfig(): Flow<StorageQuotaConfig> =
        db.collection("institute_settings").document("storage_quota")
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap -> snap.toObject(StorageQuotaConfig::class.java) ?: StorageQuotaConfig() }

    suspend fun saveStorageQuotaConfig(config: StorageQuotaConfig): Result<Unit> = runCatching {
        requireUid()
        db.collection("institute_settings").document("storage_quota").set(
            mapOf(
                "quotaBytes" to config.quotaBytes.coerceIn(10L * 1024 * 1024, 1024L * 1024 * 1024 * 1024),
                "warn80Enabled" to config.warn80Enabled,
                "warn90Enabled" to config.warn90Enabled,
                "updatedBy" to actorEmail(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.WRITE, "institute_settings/storage_quota") }

    suspend fun renameStudentDocument(doc: StudentDocument, newFileName: String): Result<Unit> = runCatching {
        requireUid()
        val clean = newFileName.trim().take(180)
        require(clean.isNotBlank()) { "Document name cannot be empty." }
        db.collection("student_documents").document(doc.id).update(
            mapOf("fileName" to clean, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        logDocumentAuditEvent(doc, "RENAME", "Renamed from '${doc.fileName}' to '$clean'")
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.UPDATE, "student_documents/${doc.id}") }

    suspend fun moveStudentDocument(doc: StudentDocument, folderId: String, folderName: String): Result<Unit> = runCatching {
        requireUid()
        db.collection("student_documents").document(doc.id).update(
            mapOf(
                "folderId" to folderId.take(128),
                "folderName" to folderName.take(120),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logDocumentAuditEvent(doc, "MOVE", "Moved to folder '${folderName.ifBlank { "Root" }}'")
        Unit
    }.onFailure { if (it !is CancellationException) handleFirestoreError(it, OperationType.UPDATE, "student_documents/${doc.id}") }

    /**
     * Migrates a legacy Google Drive document into JMB Native Document Vault Storage.
     * Verifies stored bytes/chunks before updating Firestore reference and NEVER deletes the original automatically.
     */
    suspend fun migrateLegacyDriveDocument(doc: StudentDocument): Result<Unit> = runCatching {
        requireUid()
        require(doc.isGoogleDriveBacked) { "Document is already stored inside JMB Document Vault." }
        val fileId = doc.googleDriveFileId.ifBlank { doc.storagePath }
        val bytes = GoogleDriveStorageHelper.downloadFileFromDrive(fileId).getOrThrow()
        require(bytes.isNotEmpty()) { "Legacy document downloaded empty bytes." }

        val prepared = StudentDocumentFileHelper.prepareUploadFromBytes(
            fileName = doc.fileName,
            mimeType = doc.mimeType,
            rawBytes = bytes,
        ).getOrThrow()

        val docRef = db.collection("student_documents").document(doc.id)
        val safeName = StudentDocumentFileHelper.sanitizeFileName(prepared.fileName).take(120)
        val path = "jmb_vault/student_documents/${doc.studentId}/${doc.categoryId}/${doc.id}/migrated_$safeName"
        val vaultUrl = "jmb://vault/student_documents/${doc.studentId}/${doc.id}"

        val chunksCol = docRef.collection("chunks")
        if (prepared.storageMode == StudentDocument.STORAGE_CHUNKED) {
            prepared.chunks.forEachIndexed { idx, chunkData ->
                chunksCol.document("chunk_$idx").set(
                    mapOf(
                        "index" to idx,
                        "data" to chunkData,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }

        docRef.update(
            mapOf(
                "fileName" to prepared.fileName,
                "mimeType" to prepared.mimeType,
                "fileSizeBytes" to prepared.fileSizeBytes,
                "storageMode" to prepared.storageMode,
                "inlineDataBase64" to prepared.inlineDataBase64,
                "chunkCount" to prepared.chunks.size,
                "storagePath" to path,
                "downloadUrl" to vaultUrl,
                "migratedFromLegacy" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logDocumentAuditEvent(doc, "MIGRATE", "Migrated safely from legacy storage to JMB Native Storage (${prepared.fileSizeBytes} bytes). Original preserved.")
        Unit
    }
}

/**
 * Convenience helpers on InstituteRepository for WorkManager worker compatibility.
 */
fun InstituteRepository.observeAttendanceReminderSchedules() =
    SmartAutomationRepository(dbAccess()).observeAttendanceReminderSchedules()

fun InstituteRepository.observeDeadlineSettlements() =
    SmartAutomationRepository(dbAccess()).observeDeadlineSettlements()

fun InstituteRepository.observeFeeReminderConfig() =
    SmartAutomationRepository(dbAccess()).observeFeeReminderConfig()

fun InstituteRepository.observeSmartNotifications() =
    SmartAutomationRepository(dbAccess()).observeSmartNotifications()

suspend fun InstituteRepository.saveSmartNotification(n: SmartNotification) =
    SmartAutomationRepository(dbAccess()).saveSmartNotification(n)

package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AccountClaim
import com.example.data.model.ActivityLog
import com.example.data.model.AdminRecord
import com.example.data.model.Announcement
import com.example.data.model.AppUser
import com.example.data.model.AttendanceRecord
import com.example.data.model.ClaimToken
import com.example.data.model.DateSheetEntry
import com.example.data.model.DateSheetHelpers
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentSettings
import com.example.data.model.DocumentVerificationStatus
import com.example.data.model.DocumentVersionEntry
import com.example.data.model.EasyPaisaSettings
import com.example.data.model.EidSkinPortalHelper
import com.example.data.model.EidSkinRecord
import com.example.data.model.EidSkinStudent
import com.example.data.model.ExamResult
import com.example.data.model.ExamSession
import com.example.data.model.ExamTypeUrdu
import com.example.data.model.Examination
import com.example.data.model.FeeRecord
import com.example.data.model.FeeVoucherHelper
import com.example.data.model.GeneratedResultCard
import com.example.data.model.GradingBand
import com.example.data.model.GradingConfig
import com.example.data.model.InstituteClass
import com.example.data.model.InstituteSettings
import com.example.data.model.PaymentSubmission
import com.example.data.model.PublicCardVerification
import com.example.data.model.PublicExam
import com.example.data.model.PublicResult
import com.example.data.model.ResultAuditEntry
import com.example.data.model.ResultCalculationEngine
import com.example.data.model.ResultCalculator
import com.example.data.model.RollNumberGenerator
import com.example.data.model.RollNumberRecord
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.StudentIdCard
import com.example.data.model.StudentIdCardConstants
import com.example.data.model.StudentIdCardHelper
import com.example.data.model.StudentMarksSheet
import com.example.data.model.Subject
import com.example.data.model.SubjectMark
import com.example.data.model.SubjectMarkEntry
import com.example.data.model.Teacher
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.HomeworkAssignment
import com.example.data.model.HomeworkStatus
import com.example.data.model.RatingStatus
import com.example.data.model.ReportDataHelpers
import com.example.data.model.RewardListEntrySnapshot
import com.example.data.model.RewardScoringConfig
import com.example.data.model.SavedRewardListRecord
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.data.model.UrduDateSheet
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.util.GoogleDriveStorageHelper
import com.example.util.PreparedDocumentUpload
import com.example.util.SecurityHash
import com.example.util.StudentDocumentFileHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class InstituteRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    internal fun dbAccess(): FirebaseFirestore = db

    private val auth get() = Firebase.auth
    private val storage: FirebaseStorage get() = Firebase.storage

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun currentEmail(): String = auth.currentUser?.email ?: ""

    private fun <T> observeCollection(
        path: String,
        buildQuery: () -> com.google.firebase.firestore.Query,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> List<T>,
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            buildQuery()
                .snapshots()
                .map(mapper)
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun <T> observeMergedStudentCollection(
        path: String,
        studentId: String,
        buildUidQuery: () -> com.google.firebase.firestore.Query,
        buildStudentIdQuery: () -> com.google.firebase.firestore.Query,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> List<T>,
        idSelector: (T) -> String,
        sortResults: (List<T>) -> List<T>,
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val uidFlow = buildUidQuery()
            .snapshots()
            .map(mapper)
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                throw error
            }
        val cleanStudentId = studentId.trim()
        if (cleanStudentId.isBlank()) {
            emitAll(uidFlow.map(sortResults))
        } else {
            val idFlow = buildStudentIdQuery()
                .snapshots()
                .map(mapper)
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    emit(emptyList())
                }
            emitAll(
                combine(idFlow, uidFlow) { byId, byUid ->
                    sortResults((byId + byUid).distinctBy(idSelector))
                }
            )
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- AUTH & ROLE RESOLUTION ---

    suspend fun isCurrentUserAdmin(uid: String, email: String?, displayName: String? = null): Boolean {
        return try {
            val adminRef = db.collection("admins").document(uid)
            if (adminRef.get().await().exists()) return true
            val cleanEmail = email?.trim().orEmpty()
            if (cleanEmail.length < 3) return false
            val cleanName = displayName?.takeIf { it.isNotBlank() } ?: "Administrator"
            // Server-side Firebase Security Rules decide whether this signed-in account
            // is authorized to bootstrap /admins/{uid}; ordinary users receive PERMISSION_DENIED.
            adminRef.set(
                mapOf(
                    "uid" to uid,
                    "email" to cleanEmail,
                    "name" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun isCurrentUserSuperAdmin(uid: String, email: String?): Boolean {
        val cleanEmail = email?.trim()?.lowercase().orEmpty()
        if (cleanEmail == "taalways1016@gmail.com") return true
        val adminSnap = db.collection("admins").document(uid).get().await()
        if (adminSnap.exists() && adminSnap.getString("role") == "super_admin") return true
        val userSnap = db.collection("users").document(uid).get().await()
        if (userSnap.exists() && userSnap.getBoolean("isActive") == true && userSnap.getString("role") == "super_admin") return true
        return false
    }

    /**
     * Resolves V26 institutional executive/department-head roles from /users/{uid}, and also
     * self-binds first-time Department Head / Management Portal assignees when Admin listed
     * their verified email in an active, non-archived management_portal.
     * Never reads Admin-only muhtamim_controls from the client.
     */
    suspend fun resolveInstitutionalStaffRole(
        uid: String,
        email: String? = null,
        displayName: String? = null,
    ): Pair<String, String>? {
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (snap.exists() && snap.getBoolean("isActive") == false) return null

            val existingRole = snap.getString("role")?.trim()?.lowercase().orEmpty()
            if (existingRole == "muhtamim") {
                return "muhtamim" to snap.getString("displayName").orEmpty()
            }

            val cleanEmail = email?.trim()?.lowercase().orEmpty()
            val matchedPortals = if (cleanEmail.isNotBlank() || existingRole == "department_head") {
                runCatching {
                    db.collection("management_portals")
                        .whereEqualTo("isActive", true)
                        .get()
                        .await()
                        .documents
                        .mapNotNull { doc ->
                            doc.toObject(com.example.data.model.ManagementPortal::class.java)?.copy(id = doc.id)
                        }
                        .filter { it.isActive && !it.isArchived && it.isAssignedTo(uid, cleanEmail) }
                }.getOrNull()
            } else null

            if (existingRole == "department_head") {
                val portalIds = matchedPortals?.map { it.id }?.distinct()
                if (portalIds != null && portalIds.isEmpty()) {
                    // Admin revoked all assigned portals for this user
                    return null
                }
                if (!portalIds.isNullOrEmpty()) {
                    val currentIds = (snap.get("assignedPortalIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    if (currentIds != portalIds) {
                        runCatching {
                            userRef.update(
                                mapOf(
                                    "assignedPortalIds" to portalIds,
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            ).await()
                        }
                    }
                }
                return "department_head" to snap.getString("displayName").orEmpty()
            }

            if (!matchedPortals.isNullOrEmpty() && cleanEmail.isNotBlank()) {
                val resolvedName = displayName?.takeIf { it.isNotBlank() }
                    ?: cleanEmail.substringBefore("@").ifBlank { "Department Head" }
                val portalIds = matchedPortals.map { it.id }.distinct()
                val deptId = matchedPortals.firstOrNull { it.departmentId.isNotBlank() }?.departmentId.orEmpty()
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "email" to cleanEmail,
                    "displayName" to resolvedName,
                    "role" to "department_head",
                    "departmentId" to deptId,
                    "assignedPortalIds" to portalIds,
                    "isActive" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!snap.exists()) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    userRef.set(payload).await()
                } else if (existingRole in listOf("", "student", "parent")) {
                    if (snap.getTimestamp("createdAt") == null) {
                        payload["createdAt"] = FieldValue.serverTimestamp()
                    }
                    userRef.update(payload).await()
                } else {
                    return null
                }
                return "department_head" to resolvedName
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun resolveActiveTeacher(uid: String, email: String?, displayName: String?): Teacher? {
        val cleanEmail = email?.trim()?.lowercase().orEmpty()
        val userSnap = db.collection("users").document(uid).get().await()
        val linkedTeacherId = userSnap.getString("teacherId").orEmpty()
        if (linkedTeacherId.isNotBlank()) {
            val tSnap = db.collection("teachers").document(linkedTeacherId).get().await()
            if (tSnap.exists()) {
                val t = tSnap.toObject(Teacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (t != null && t.isActive) {
                    if (t.teacherUid.isBlank()) {
                        db.collection("teachers").document(t.id).update(
                            mapOf(
                                "teacherUid" to uid,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    }
                    return t
                }
            }
        }
        val teachers = db.collection("teachers").get().await()
            .toObjects(Teacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val matched = teachers.firstOrNull { t ->
            t.isActive && (
                t.teacherUid == uid ||
                (cleanEmail.isNotBlank() && t.email.trim().lowercase() == cleanEmail)
            )
        }
        if (matched != null) {
            if (matched.teacherUid.isBlank()) {
                db.collection("teachers").document(matched.id).update(
                    mapOf(
                        "teacherUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val userRef = db.collection("users").document(uid)
            val userPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "email" to cleanEmail,
                "displayName" to matched.name.ifBlank { displayName ?: "Teacher" },
                "role" to "teacher",
                "teacherId" to matched.id,
                "assignedClasses" to matched.assignedClasses,
                "isActive" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!userSnap.exists()) {
                userPayload["createdAt"] = FieldValue.serverTimestamp()
                userRef.set(userPayload).await()
            } else {
                if (userSnap.getTimestamp("createdAt") == null) {
                    userPayload["createdAt"] = FieldValue.serverTimestamp()
                }
                userRef.update(userPayload).await()
            }
            return matched
        }
        return null
    }

    suspend fun ensureAdminPortalInitialized(uid: String, email: String?, displayName: String?) {
        val cleanEmail = email ?: ""
        val cleanName = displayName?.takeIf { it.isNotBlank() } ?: "Administrator"
        try {
            val adminRef = db.collection("admins").document(uid)
            if (!adminRef.get().await().exists()) {
                adminRef.set(
                    mapOf(
                        "uid" to uid,
                        "email" to cleanEmail,
                        "name" to cleanName,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to cleanEmail,
                        "displayName" to cleanName,
                        "role" to "admin",
                        "studentId" to "",
                        "rollNumber" to "",
                        "username" to "",
                        "isActive" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val portalRef = db.collection("institute_settings").document("portal")
            if (!portalRef.get().await().exists()) {
                portalRef.set(
                    mapOf(
                        "instituteName" to "Jamiah Muhammadia Badaria",
                        "tagline" to "Center for Islamic & Modern Academic Excellence",
                        "address" to "",
                        "phone" to "",
                        "email" to cleanEmail,
                        "academicYear" to "2026-2027",
                        "isResultPortalOpen" to true,
                        "portalClosedMessage" to "The Online Result Portal is currently closed by the administration.",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val gradingRef = db.collection("institute_settings").document("grading")
            if (!gradingRef.get().await().exists()) {
                gradingRef.set(
                    mapOf(
                        "requireAllSubjectsPassed" to true,
                        "passStatusUrdu" to "پاس",
                        "failStatusUrdu" to "فیل",
                        "bands" to GradingConfig.defaultBands().map {
                            mapOf(
                                "grade" to it.grade,
                                "minPercentage" to it.minPercentage,
                                "urduDivision" to it.urduDivision,
                            )
                        },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admins/$uid")
        }
    }

    suspend fun ensureStudentUserDoc(uid: String, email: String?, displayName: String?) {
        val docRef = db.collection("users").document(uid)
        try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to (email ?: ""),
                        "displayName" to (displayName?.takeIf { it.isNotBlank() } ?: "Student"),
                        "role" to "student",
                        "studentId" to "",
                        "rollNumber" to "",
                        "username" to "",
                        "isActive" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
        }
    }

    suspend fun syncStudentUserBinding(uid: String, student: Student) {
        if (uid.isBlank() || student.id.isBlank()) return
        runCatching {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                ensureStudentUserDoc(uid, auth.currentUser?.email, auth.currentUser?.displayName)
            }
            val currentStudentId = snap.getString("studentId").orEmpty()
            val currentRoll = snap.getString("rollNumber").orEmpty()
            val currentUsername = snap.getString("username").orEmpty()
            if (currentStudentId != student.id || currentRoll != student.rollNumber || currentUsername != student.username) {
                userRef.update(
                    mapOf(
                        "studentId" to student.id,
                        "rollNumber" to student.rollNumber,
                        "username" to student.username,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
    }

    suspend fun tryAutoClaimStudentByEmail(uid: String, email: String?): Result<Student?> = runCatching {
        if (email.isNullOrBlank()) return@runCatching null
        val normalizedEmail = email.trim().lowercase()
        val existing = db.collection("students")
            .whereEqualTo("studentUid", uid)
            .limit(1)
            .get()
            .await()
            .toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .firstOrNull()
        if (existing != null) {
            syncStudentUserBinding(uid, existing)
            return@runCatching existing
        }

        val matched = db.collection("students")
            .whereEqualTo("linkedEmail", normalizedEmail)
            .limit(1)
            .get()
            .await()
            .toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .firstOrNull()
            ?: return@runCatching null

        if (matched.studentUid.isBlank() && matched.isActive) {
            val batch = db.batch()
            batch.update(
                db.collection("students").document(matched.id),
                mapOf("studentUid" to uid, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (matched.claimTokenHash.isNotBlank()) {
                batch.update(
                    db.collection("claim_tokens").document(matched.claimTokenHash),
                    mapOf("studentUid" to uid, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            val claimed = matched.copy(studentUid = uid)
            syncStudentUserBinding(uid, claimed)
            return@runCatching claimed
        }
        if (matched.studentUid == uid) {
            syncStudentUserBinding(uid, matched)
        }
        matched
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "students")
    }

    suspend fun claimStudentAccount(
        usernameInput: String,
        rollNumberInput: String,
        accessCodeInput: String,
    ): Result<Student> = runCatching {
        val uid = requireUserId()
        val cleanUsername = usernameInput.trim().lowercase()
        val cleanRoll = rollNumberInput.trim()
        val cleanCode = accessCodeInput.trim()

        require(cleanUsername.isNotBlank()) { "Username is required" }
        require(cleanRoll.isNotBlank()) { "Roll number is required" }
        require(cleanCode.isNotBlank()) { "Access code / password is required" }

        val tokenHash = SecurityHash.claimTokenHash(cleanUsername, cleanRoll, cleanCode)
        val tokenRef = db.collection("claim_tokens").document(tokenHash)
        val tokenSnap = tokenRef.get().await()
        if (!tokenSnap.exists()) {
            throw IllegalArgumentException("Invalid username, roll number, or access code. Please verify with administration.")
        }
        val claimToken = tokenSnap.toObject(ClaimToken::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: throw IllegalStateException("Invalid account claim token.")

        if (!claimToken.isActive) {
            throw IllegalStateException("This student account is deactivated. Please contact administration.")
        }
        if (claimToken.studentUid.isNotBlank() && claimToken.studentUid != uid) {
            throw IllegalStateException("This student account is already linked to another Google account. Ask Admin to reset the device link.")
        }

        val studentRef = db.collection("students").document(claimToken.studentId)
        if (claimToken.studentUid.isBlank()) {
            val batch = db.batch()
            batch.update(tokenRef, mapOf("studentUid" to uid, "updatedAt" to FieldValue.serverTimestamp()))
            batch.update(studentRef, mapOf("studentUid" to uid, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
        }

        val studentSnap = studentRef.get().await()
        val student = studentSnap.toObject(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: throw IllegalStateException("Student profile could not be loaded.")
        syncStudentUserBinding(uid, student)
        student
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.UPDATE, "claim_tokens")
    }

    // --- LIVE OBSERVERS (STUDENT & ADMIN) ---

    fun observeMyStudentProfile(uid: String): Flow<Student?> = flow {
        val authUid = requireUserId()
        val path = "students"
        emitAll(
            db.collection(path)
                .whereEqualTo("studentUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, authUid)
                    throw error
                }
        )
    }

    fun observeStudentAttendance(uid: String, studentId: String = ""): Flow<List<AttendanceRecord>> =
        observeMergedStudentCollection(
            path = "attendance",
            studentId = studentId,
            buildUidQuery = { db.collection("attendance").whereEqualTo("studentUid", uid) },
            buildStudentIdQuery = { db.collection("attendance").whereEqualTo("studentId", studentId.trim()) },
            mapper = { snap -> snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) },
            idSelector = { it.id },
            sortResults = { list -> list.sortedByDescending { it.date } },
        )

    fun observeStudentFees(uid: String, studentId: String = ""): Flow<List<FeeRecord>> =
        observeMergedStudentCollection(
            path = "fees",
            studentId = studentId,
            buildUidQuery = { db.collection("fees").whereEqualTo("studentUid", uid) },
            buildStudentIdQuery = { db.collection("fees").whereEqualTo("studentId", studentId.trim()) },
            mapper = { snap -> snap.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) },
            idSelector = { it.id },
            sortResults = { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } },
        )

    fun observeStudentPublishedResults(uid: String, studentId: String = ""): Flow<List<ExamResult>> =
        observeMergedStudentCollection(
            path = "results",
            studentId = studentId,
            buildUidQuery = {
                db.collection("results")
                    .whereEqualTo("studentUid", uid)
                    .whereEqualTo("isPublished", true)
            },
            buildStudentIdQuery = {
                db.collection("results")
                    .whereEqualTo("studentId", studentId.trim())
                    .whereEqualTo("isPublished", true)
            },
            mapper = { snap -> snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) },
            idSelector = { it.id },
            sortResults = { list -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L } },
        )

    fun observeStudents(assignedClassIds: List<String> = emptyList()): Flow<List<Student>> =
        observeCollection("students", { db.collection("students") }) { snap ->
            val all = snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val filtered = if (assignedClassIds.isEmpty()) all else all.filter { it.classId in assignedClassIds }
            filtered.sortedBy { it.rollNumber }
        }

    fun observeAccountClaims(): Flow<List<AccountClaim>> =
        observeCollection("account_claims", { db.collection("account_claims") }) { snap ->
            snap.toObjects(AccountClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.username }
        }

    fun observeTeachers(): Flow<List<Teacher>> =
        observeCollection("teachers", { db.collection("teachers") }) { snap ->
            snap.toObjects(Teacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name }
        }

    fun observeClasses(): Flow<List<InstituteClass>> =
        observeCollection("classes", { db.collection("classes") }) { snap ->
            snap.toObjects(InstituteClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name }
        }

    fun observeSubjects(): Flow<List<Subject>> =
        observeCollection("subjects", { db.collection("subjects") }) { snap ->
            snap.toObjects(Subject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name }
        }

    fun observeAttendance(assignedClassIds: List<String> = emptyList()): Flow<List<AttendanceRecord>> =
        observeCollection("attendance", { db.collection("attendance") }) { snap ->
            val all = snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val filtered = if (assignedClassIds.isEmpty()) all else all.filter { it.classId in assignedClassIds }
            filtered.sortedByDescending { it.date }
        }

    fun observeFees(): Flow<List<FeeRecord>> =
        observeCollection("fees", { db.collection("fees") }) { snap ->
            snap.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeExaminations(): Flow<List<Examination>> =
        observeCollection("examinations", { db.collection("examinations") }) { snap ->
            snap.toObjects(Examination::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeResults(assignedClassIds: List<String> = emptyList()): Flow<List<ExamResult>> =
        observeCollection("results", { db.collection("results") }) { snap ->
            val all = snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val filtered = if (assignedClassIds.isEmpty()) all else all.filter { it.classId in assignedClassIds }
            filtered.sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeAnnouncements(): Flow<List<Announcement>> =
        observeCollection("announcements", { db.collection("announcements") }) { snap ->
            snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeActivityLogs(): Flow<List<ActivityLog>> =
        observeCollection("activity_logs", { db.collection("activity_logs") }) { snap ->
            snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAdmins(): Flow<List<AdminRecord>> =
        observeCollection("admins", { db.collection("admins") }) { snap ->
            snap.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.email }
        }

    fun observeExamSessions(): Flow<List<ExamSession>> =
        observeCollection("exam_sessions", { db.collection("exam_sessions") }) { snap ->
            snap.toObjects(ExamSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeRollNumbers(assignedClassIds: List<String> = emptyList()): Flow<List<RollNumberRecord>> =
        observeCollection("roll_numbers", { db.collection("roll_numbers") }) { snap ->
            val all = snap.toObjects(RollNumberRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val filtered = if (assignedClassIds.isEmpty()) all else all.filter { it.classId in assignedClassIds }
            filtered.sortedBy { it.rollNumber }
        }

    fun observeStudentMarksSheets(): Flow<List<StudentMarksSheet>> =
        observeCollection("student_marks", { db.collection("student_marks") }) { snap ->
            snap.toObjects(StudentMarksSheet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeGeneratedResultCards(assignedClassIds: List<String> = emptyList()): Flow<List<GeneratedResultCard>> =
        observeCollection("generated_result_cards", { db.collection("generated_result_cards") }) { snap ->
            val all = snap.toObjects(GeneratedResultCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val filtered = if (assignedClassIds.isEmpty()) all else all.filter { it.classId in assignedClassIds }
            filtered.sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeStudentGeneratedCards(uid: String, studentId: String = ""): Flow<List<GeneratedResultCard>> =
        observeMergedStudentCollection(
            path = "generated_result_cards",
            studentId = studentId,
            buildUidQuery = {
                db.collection("generated_result_cards")
                    .whereEqualTo("studentUid", uid)
                    .whereEqualTo("isPublished", true)
            },
            buildStudentIdQuery = {
                db.collection("generated_result_cards")
                    .whereEqualTo("studentId", studentId.trim())
                    .whereEqualTo("isPublished", true)
            },
            mapper = { snap -> snap.toObjects(GeneratedResultCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) },
            idSelector = { it.id },
            sortResults = { list -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L } },
        )

    fun observeResultAuditLogs(): Flow<List<ResultAuditEntry>> =
        observeCollection("result_audit_logs", { db.collection("result_audit_logs") }) { snap ->
            snap.toObjects(ResultAuditEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeGradingConfig(): Flow<GradingConfig> =
        db.collection("institute_settings").document("grading")
            .snapshots()
            .map { snap ->
                snap.toObject(GradingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.takeIf { it.bands.isNotEmpty() }
                    ?: GradingConfig()
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(GradingConfig())
            }

    fun observeEasyPaisaSettings(): Flow<EasyPaisaSettings> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("institute_settings").document("easypaisa")
                .snapshots()
                .map { snap ->
                    snap.toObject(EasyPaisaSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: EasyPaisaSettings()
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, "institute_settings/easypaisa", uid)
                    throw error
                }
        )
    }

    fun observePaymentSubmissions(): Flow<List<PaymentSubmission>> =
        observeCollection("payment_submissions", { db.collection("payment_submissions") }) { snap ->
            snap.toObjects(PaymentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeStudentPaymentSubmissions(uid: String, studentId: String = ""): Flow<List<PaymentSubmission>> =
        observeMergedStudentCollection(
            path = "payment_submissions",
            studentId = studentId,
            buildUidQuery = { db.collection("payment_submissions").whereEqualTo("studentUid", uid) },
            buildStudentIdQuery = { db.collection("payment_submissions").whereEqualTo("studentId", studentId.trim()) },
            mapper = { snap -> snap.toObjects(PaymentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) },
            idSelector = { it.id },
            sortResults = { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } },
        )

    fun observeStudentIdCards(): Flow<List<StudentIdCard>> =
        observeCollection("student_id_cards", { db.collection("student_id_cards") }) { snap ->
            snap.toObjects(StudentIdCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy({ it.className.lowercase() }, { it.rollNumber.lowercase() }, { it.fullName.lowercase() }))
        }

    fun observeStudentOwnIdCards(uid: String, studentId: String = ""): Flow<List<StudentIdCard>> =
        observeMergedStudentCollection(
            path = "student_id_cards",
            studentId = studentId,
            buildUidQuery = { db.collection("student_id_cards").whereEqualTo("studentUid", uid) },
            buildStudentIdQuery = { db.collection("student_id_cards").whereEqualTo("studentId", studentId.trim()) },
            mapper = { snap -> snap.toObjects(StudentIdCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) },
            idSelector = { it.id },
            sortResults = { list -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L } },
        )

    suspend fun lookupPublicCardVerification(rawTokenOrUrl: String): Result<PublicCardVerification?> = runCatching {
        val token = StudentIdCardHelper.extractVerificationToken(rawTokenOrUrl)
            ?: return@runCatching null
        val snap = db.collection("public_card_verifications").document(token).get().await()
        if (!snap.exists()) null
        else snap.toObject(PublicCardVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }.onFailure { e ->
        if (e !is CancellationException) {
            handleFirestoreError(e, OperationType.GET, "public_card_verifications")
        }
    }

    // --- PUBLIC PORTAL OBSERVERS & QUERIES ---

    fun observePortalSettings(): Flow<InstituteSettings> =
        db.collection("institute_settings").document("portal")
            .snapshots()
            .map { snap ->
                snap.toObject(InstituteSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: InstituteSettings()
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.GET, "institute_settings/portal")
                emit(InstituteSettings())
            }

    fun observePublicExams(): Flow<List<PublicExam>> =
        db.collection("public_exams")
            .whereEqualTo("isPublished", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(PublicExam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.examName }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "public_exams")
                emit(emptyList())
            }

    suspend fun searchPublicResultByRollNumber(rollNumber: String): Result<PublicResult?> = runCatching {
        val normalizedRoll = ResultCalculator.publicRollKey(rollNumber)
        require(normalizedRoll.isNotBlank()) { "Roll number is required." }
        val docRef = db.collection("public_results").document(normalizedRoll)
        val snap = try {
            docRef.get().await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                // Either portal is closed OR document exists with isPublished == false.
                // Never disclose unpublished results to the public portal.
                val portalSnap = runCatching { db.collection("institute_settings").document("portal").get().await() }.getOrNull()
                val portalOpen = portalSnap?.getBoolean("isResultPortalOpen") ?: true
                if (!portalOpen) {
                    val closedMsg = portalSnap?.getString("portalClosedMessage")
                        ?.takeIf { it.isNotBlank() }
                        ?: "The Online Result Portal is currently closed by the administration."
                    throw IllegalStateException(closedMsg)
                }
                return@runCatching null
            }
            throw e
        }
        if (!snap.exists()) {
            null
        } else {
            snap.toObject(PublicResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.takeIf { it.isPublished }
        }
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalStateException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.GET, "public_results")
        }
    }

    suspend fun searchPublicResult(examId: String, rollNumber: String): Result<PublicResult?> = runCatching {
        val lookupKey = ResultCalculator.publicResultKey(examId, rollNumber)
        val docRef = db.collection("public_results").document(lookupKey)
        val snap = docRef.get().await()
        if (!snap.exists()) null
        else snap.toObject(PublicResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.GET, "public_results")
    }

    // --- ADMIN MUTATIONS ---

    private suspend fun logActivity(category: String, action: String, description: String) {
        val uid = auth.currentUser?.uid ?: return
        val email = currentEmail()
        val id = UUID.randomUUID().toString()
        try {
            db.collection("activity_logs").document(id).set(
                mapOf(
                    "action" to action,
                    "category" to category,
                    "description" to description,
                    "actorEmail" to email,
                    "actorUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activity_logs/$id")
        }
    }

    suspend fun batchUpdateStudentUrduNames(updates: Map<String, String>): Result<Int> = runCatching {
        requireUserId()
        val cleanUpdates = updates.entries
            .mapNotNull { (id, urdu) ->
                val cid = id.trim()
                val cu = urdu.trim().take(120)
                if (cid.isNotBlank() && cu.isNotBlank()) cid to cu else null
            }
        if (cleanUpdates.isEmpty()) return@runCatching 0
        for (chunk in cleanUpdates.chunked(400)) {
            val batch = db.batch()
            for ((studentId, urduName) in chunk) {
                batch.update(
                    db.collection("students").document(studentId),
                    mapOf(
                        "urduName" to urduName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
        }
        runCatching {
            logActivity("Students", "Urdu Names Updated", "${cleanUpdates.size} student Urdu names saved")
        }
        cleanUpdates.size
    }

    suspend fun saveStudent(
        student: Student,
        accessCode: String,
        previousUsername: String = "",
        sessionId: String = "default_session",
    ): Result<String> = runCatching {
        requireUserId()
        val isNew = student.id.isBlank()
        val studentId = if (isNew) UUID.randomUUID().toString() else student.id
        val cleanRoll = student.rollNumber.trim()
        require(cleanRoll.isNotBlank()) { "Roll number is required." }

        // Enforce unique roll number across all classes in the institute/session
        val normalizedRoll = ResultCalculator.normalizeIdPart(cleanRoll)
        val allStudents = db.collection("students").get().await()
            .toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val colliding = allStudents.firstOrNull { existing ->
            existing.id != studentId && ResultCalculator.normalizeIdPart(existing.rollNumber) == normalizedRoll
        }
        if (colliding != null) {
            throw IllegalArgumentException(
                "Duplicate roll number '$cleanRoll'. Already assigned to ${colliding.name} (${colliding.className})."
            )
        }

        val effectiveSessionId = sessionId.ifBlank { "default_session" }
        val rollKey = ResultCalculator.sessionRollKey(effectiveSessionId, cleanRoll)
        val existingRollSnap = db.collection("roll_numbers").document(rollKey).get().await()
        if (existingRollSnap.exists()) {
            val ownerId = existingRollSnap.getString("studentId").orEmpty()
            if (ownerId.isNotBlank() && ownerId != studentId) {
                throw IllegalArgumentException("Roll number '$cleanRoll' is already reserved in this session.")
            }
        }

        val cleanUsername = student.username.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "")
        require(cleanUsername.length >= 2) { "Username must be at least 2 alphanumeric characters." }
        val cleanEmail = student.linkedEmail.trim().lowercase()
        val cleanAccessCode = accessCode.trim().ifBlank { "123456" }

        val studentRef = db.collection("students").document(studentId)
        val claimRef = db.collection("account_claims").document(cleanUsername)
        val newTokenHash = SecurityHash.claimTokenHash(cleanUsername, cleanRoll, cleanAccessCode)
        val tokenRef = db.collection("claim_tokens").document(newTokenHash)

        val existingClaim = claimRef.get().await()
        val existingTokenSnap = tokenRef.get().await()
        val prevClaimSnap = if (previousUsername.isNotBlank() && previousUsername.lowercase() != cleanUsername) {
            db.collection("account_claims").document(previousUsername.lowercase()).get().await()
        } else {
            null
        }

        val staleTokenHashes = linkedSetOf<String>().apply {
            if (student.claimTokenHash.isNotBlank() && student.claimTokenHash != newTokenHash) {
                add(student.claimTokenHash)
            }
            existingClaim.getString("claimTokenHash")?.takeIf { it.isNotBlank() && it != newTokenHash }?.let { add(it) }
            prevClaimSnap?.getString("claimTokenHash")?.takeIf { it.isNotBlank() && it != newTokenHash }?.let { add(it) }
        }

        val batch = db.batch()

        val studentPayload = mutableMapOf<String, Any>(
            "studentUid" to student.studentUid,
            "linkedEmail" to cleanEmail,
            "name" to student.name.trim(),
            "urduName" to student.urduName.trim().take(120),
            "fatherName" to student.fatherName.trim(),
            "rollNumber" to cleanRoll,
            "username" to cleanUsername,
            "classId" to student.classId,
            "className" to student.className.trim(),
            "level" to student.level.trim(),
            "district" to student.district.trim(),
            "dateOfBirth" to student.dateOfBirth.trim(),
            "admissionDate" to student.admissionDate.trim(),
            "contactNumber" to student.contactNumber.trim(),
            "address" to student.address.trim(),
            "photoBase64" to student.photoBase64,
            "photoUrl" to student.photoUrl.trim(),
            "claimTokenHash" to newTokenHash,
            "isActive" to student.isActive,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (isNew || student.createdAt == null) {
            studentPayload["createdAt"] = FieldValue.serverTimestamp()
        } else {
            studentPayload["createdAt"] = student.createdAt
        }
        batch.set(studentRef, studentPayload)

        // Register/update permanent roll number association
        val rollPayload = mutableMapOf<String, Any>(
            "sessionId" to effectiveSessionId,
            "rollNumber" to cleanRoll,
            "normalizedRoll" to normalizedRoll,
            "studentId" to studentId,
            "studentName" to student.name.trim(),
            "classId" to student.classId,
            "className" to student.className.trim(),
            "isActive" to student.isActive,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        rollPayload["createdAt"] = existingRollSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
        batch.set(db.collection("roll_numbers").document(rollKey), rollPayload)

        // Clean up any stale roll_numbers entry owned by this student if roll number changed
        val prevRolls = db.collection("roll_numbers")
            .whereEqualTo("studentId", studentId)
            .get()
            .await()
        for (doc in prevRolls.documents) {
            if (doc.id != rollKey && doc.getString("sessionId") == effectiveSessionId) {
                batch.delete(doc.reference)
            }
        }

        if (previousUsername.isNotBlank() && previousUsername.lowercase() != cleanUsername) {
            batch.delete(db.collection("account_claims").document(previousUsername.lowercase()))
        }
        staleTokenHashes.forEach { oldHash ->
            batch.delete(db.collection("claim_tokens").document(oldHash))
        }

        val claimPayload = mutableMapOf<String, Any>(
            "studentId" to studentId,
            "username" to cleanUsername,
            "rollNumber" to cleanRoll,
            "accessCode" to cleanAccessCode,
            "claimTokenHash" to newTokenHash,
            "linkedEmail" to cleanEmail,
            "studentUid" to student.studentUid,
            "isActive" to student.isActive,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val existingCreatedAt = existingClaim.getTimestamp("createdAt")
        claimPayload["createdAt"] = existingCreatedAt ?: FieldValue.serverTimestamp()
        batch.set(claimRef, claimPayload)

        val tokenPayload = mutableMapOf<String, Any>(
            "studentId" to studentId,
            "studentUid" to student.studentUid,
            "isActive" to student.isActive,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val existingTokenCreatedAt = existingTokenSnap.getTimestamp("createdAt")
        tokenPayload["createdAt"] = existingTokenCreatedAt ?: FieldValue.serverTimestamp()
        batch.set(tokenRef, tokenPayload)

        batch.commit().await()

        val savedStudent = student.copy(
            id = studentId,
            rollNumber = cleanRoll,
            username = cleanUsername,
            claimTokenHash = newTokenHash,
        )

        // Propagate student metadata updates (uid, name, roll, class, district) to linked records
        if (!isNew) {
            propagateStudentChanges(studentId, savedStudent)
        }

        // Automatically generate or sync unique CR80 digital student ID card for the active academic session
        val activeSession = runCatching {
            db.collection("institute_settings").document("portal").get().await()
                .getString("academicYear")?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: "2026-2027"
        runCatching {
            upsertStudentIdCardForStudent(savedStudent, activeSession)
        }

        logActivity(
            category = "Student",
            action = if (isNew) "Student Added" else "Student Updated",
            description = "${student.name} (Roll: $cleanRoll, Class: ${student.className})"
        )
        studentId
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) handleFirestoreError(e, OperationType.WRITE, "students")
    }

    private suspend fun propagateStudentChanges(studentId: String, student: Student) {
        val pendingUpdates = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

        val attDocs = db.collection("attendance").whereEqualTo("studentId", studentId).get().await()
        for (doc in attDocs.documents) {
            pendingUpdates += doc.reference to mapOf(
                "studentUid" to student.studentUid,
                "studentName" to student.name,
                "rollNumber" to student.rollNumber,
                "className" to student.className,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

        val feeDocs = db.collection("fees").whereEqualTo("studentId", studentId).get().await()
        for (doc in feeDocs.documents) {
            pendingUpdates += doc.reference to mapOf(
                "studentUid" to student.studentUid,
                "studentName" to student.name,
                "rollNumber" to student.rollNumber,
                "className" to student.className,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

        val resultDocs = db.collection("results").whereEqualTo("studentId", studentId).get().await()
        for (doc in resultDocs.documents) {
            pendingUpdates += doc.reference to mapOf(
                "studentUid" to student.studentUid,
                "studentName" to student.name,
                "fatherName" to student.fatherName,
                "rollNumber" to student.rollNumber,
                "className" to student.className,
                "district" to student.district,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

        val generatedCardDocs = db.collection("generated_result_cards").whereEqualTo("studentId", studentId).get().await()
        for (doc in generatedCardDocs.documents) {
            pendingUpdates += doc.reference to mapOf(
                "studentUid" to student.studentUid,
                "studentName" to student.name,
                "fatherName" to student.fatherName,
                "rollNumber" to student.rollNumber,
                "className" to student.className,
                "district" to student.district,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

        val idCardDocs = db.collection("student_id_cards").whereEqualTo("studentId", studentId).get().await()
        for (doc in idCardDocs.documents) {
            pendingUpdates += doc.reference to mapOf(
                "studentUid" to student.studentUid,
                "fullName" to student.name,
                "fatherName" to student.fatherName,
                "rollNumber" to student.rollNumber,
                "classId" to student.classId,
                "className" to student.className,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cardPath = doc.getString("uploadedCardStoragePath").orEmpty()
            if (cardPath.isNotBlank() && student.studentUid.isNotBlank()) {
                runCatching {
                    val meta = storageMetadata {
                        setCustomMetadata("studentId", studentId)
                        setCustomMetadata("studentUid", student.studentUid)
                    }
                    storage.reference.child(cardPath).updateMetadata(meta).await()
                }
            }
        }

        val studentDocs = db.collection("student_documents").whereEqualTo("studentId", studentId).get().await()
        for (doc in studentDocs.documents) {
            pendingUpdates += doc.reference to mapOf(
                "studentUid" to student.studentUid,
                "studentName" to student.name,
                "rollNumber" to student.rollNumber,
                "classId" to student.classId,
                "className" to student.className,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

        if (pendingUpdates.isNotEmpty()) {
            pendingUpdates.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.update(ref, payload) }
                batch.commit().await()
            }
        }
    }

    suspend fun syncClaimedStudentUidsToRecords(students: List<Student>): Result<Int> = runCatching {
        requireUserId()
        val claimedById = students
            .filter { it.id.isNotBlank() && it.studentUid.isNotBlank() }
            .associate { it.id to it.studentUid }
        if (claimedById.isEmpty()) return@runCatching 0

        val pendingUpdates = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
        val collections = listOf(
            "attendance",
            "fees",
            "results",
            "generated_result_cards",
            "student_id_cards",
            "student_documents",
        )
        for (collection in collections) {
            val snap = db.collection(collection).get().await()
            for (doc in snap.documents) {
                val studentId = doc.getString("studentId").orEmpty()
                val expectedUid = claimedById[studentId]
                if (!expectedUid.isNullOrBlank() && doc.getString("studentUid") != expectedUid) {
                    pendingUpdates += doc.reference to mapOf(
                        "studentUid" to expectedUid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    val storagePath = when (collection) {
                        "student_id_cards" -> doc.getString("uploadedCardStoragePath").orEmpty()
                        else -> ""
                    }
                    if (storagePath.isNotBlank()) {
                        runCatching {
                            val meta = storageMetadata {
                                setCustomMetadata("studentId", studentId)
                                setCustomMetadata("studentUid", expectedUid)
                            }
                            storage.reference.child(storagePath).updateMetadata(meta).await()
                        }
                    }
                }
            }
        }

        if (pendingUpdates.isNotEmpty()) {
            pendingUpdates.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.update(ref, payload) }
                batch.commit().await()
            }
        }
        pendingUpdates.size
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "attendance")
    }

    suspend fun toggleStudentAccountActive(student: Student, isActive: Boolean): Result<Unit> = runCatching {
        requireUserId()
        val batch = db.batch()
        batch.update(
            db.collection("students").document(student.id),
            mapOf("isActive" to isActive, "updatedAt" to FieldValue.serverTimestamp())
        )
        if (student.username.isNotBlank()) {
            batch.update(
                db.collection("account_claims").document(student.username.lowercase()),
                mapOf("isActive" to isActive, "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        if (student.claimTokenHash.isNotBlank()) {
            batch.update(
                db.collection("claim_tokens").document(student.claimTokenHash),
                mapOf("isActive" to isActive, "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        batch.commit().await()
        if (student.studentUid.isNotBlank()) {
            runCatching {
                val userRef = db.collection("users").document(student.studentUid)
                if (userRef.get().await().exists()) {
                    userRef.update(mapOf("isActive" to isActive, "updatedAt" to FieldValue.serverTimestamp())).await()
                }
            }
        }
        // Sync student active/inactive status onto all non-revoked digital ID cards & public verification records
        runCatching {
            val cardsSnap = db.collection("student_id_cards")
                .whereEqualTo("studentId", student.id)
                .get()
                .await()
            if (cardsSnap.documents.isNotEmpty()) {
                val cardBatch = db.batch()
                var writes = 0
                for (doc in cardsSnap.documents) {
                    val card = doc.toObject(StudentIdCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: continue
                    if (card.status == StudentIdCardConstants.STATUS_REVOKED) continue
                    val nextStatus = StudentIdCardHelper.resolveCardStatus(isActive, card.status)
                    cardBatch.update(
                        doc.reference,
                        mapOf("status" to nextStatus, "updatedAt" to FieldValue.serverTimestamp())
                    )
                    writes++
                    if (card.qrToken.isNotBlank()) {
                        cardBatch.set(
                            db.collection("public_card_verifications").document(card.qrToken),
                            buildPublicVerificationPayload(card.copy(status = nextStatus)),
                        )
                        writes++
                    }
                }
                if (writes > 0) cardBatch.commit().await()
            }
        }
        logActivity(
            "Account",
            if (isActive) "Account Activated" else "Account Deactivated",
            "${student.name} (@${student.username})"
        )
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.UPDATE, "students/${student.id}")
    }

    suspend fun unlinkStudentDevice(student: Student): Result<Unit> = runCatching {
        requireUserId()
        val batch = db.batch()
        batch.update(
            db.collection("students").document(student.id),
            mapOf("studentUid" to "", "updatedAt" to FieldValue.serverTimestamp())
        )
        if (student.username.isNotBlank()) {
            batch.update(
                db.collection("account_claims").document(student.username.lowercase()),
                mapOf("studentUid" to "", "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        if (student.claimTokenHash.isNotBlank()) {
            batch.update(
                db.collection("claim_tokens").document(student.claimTokenHash),
                mapOf("studentUid" to "", "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        batch.commit().await()
        if (student.studentUid.isNotBlank()) {
            runCatching {
                val userRef = db.collection("users").document(student.studentUid)
                if (userRef.get().await().exists()) {
                    userRef.update(
                        mapOf(
                            "studentId" to "",
                            "rollNumber" to "",
                            "username" to "",
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
        }
        propagateStudentChanges(student.id, student.copy(studentUid = ""))
        logActivity("Account", "Device Access Revoked", "Unlinked UID for ${student.name} (@${student.username})")
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.UPDATE, "students/${student.id}")
    }

    suspend fun deleteStudent(student: Student): Result<Unit> = runCatching {
        requireUserId()
        val refsToDelete = linkedSetOf<com.google.firebase.firestore.DocumentReference>()

        // Core student & portal credential docs
        refsToDelete.add(db.collection("students").document(student.id))
        if (student.username.isNotBlank()) {
            refsToDelete.add(db.collection("account_claims").document(student.username.lowercase()))
        }
        if (student.claimTokenHash.isNotBlank()) {
            refsToDelete.add(db.collection("claim_tokens").document(student.claimTokenHash))
        }
        if (student.studentUid.isNotBlank()) {
            refsToDelete.add(db.collection("users").document(student.studentUid))
            refsToDelete.add(db.collection("chat_directory").document(student.studentUid))
        }

        // Student ID cards + public QR verifications
        val cardsSnap = try {
            db.collection("student_id_cards").whereEqualTo("studentId", student.id).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        cardsSnap?.documents?.forEach { doc ->
            val qrToken = doc.getString("qrToken").orEmpty()
            if (qrToken.isNotBlank()) {
                refsToDelete.add(db.collection("public_card_verifications").document(qrToken))
            }
            refsToDelete.add(doc.reference)
        }

        // Student documents + chunk subcollections
        val docsSnap = try {
            db.collection("student_documents").whereEqualTo("studentId", student.id).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        docsSnap?.documents?.forEach { doc ->
            val chunksSnap = try {
                doc.reference.collection("chunks").get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            chunksSnap?.documents?.forEach { chunk ->
                refsToDelete.add(chunk.reference)
            }
            refsToDelete.add(doc.reference)
        }

        // Related student records across institute collections
        val relatedCollections = listOf(
            "attendance",
            "fees",
            "payment_submissions",
            "results",
            "student_marks",
            "roll_numbers",
            "generated_result_cards",
            "homework_records",
            "behaviour_records",
            "cleanliness_records",
        )
        for (collectionName in relatedCollections) {
            val snap = try {
                db.collection(collectionName).whereEqualTo("studentId", student.id).get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            snap?.documents?.forEach { doc ->
                refsToDelete.add(doc.reference)
            }
        }

        // Commit deletions in batches under Firestore's 500-write limit
        refsToDelete.toList().chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { ref -> batch.delete(ref) }
            batch.commit().await()
        }

        try {
            logActivity("Student", "Student Deleted", "${student.name} (Roll: ${student.rollNumber})")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal audit log failure after successful cascade delete
        }
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "students/${student.id}")
    }

    // --- DIGITAL STUDENT ID CARDS & CENTRAL QR CODE VAULT ---

    private fun buildStudentIdCardPayload(card: StudentIdCard, includeCreatedAt: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "studentId" to card.studentId,
            "studentUid" to card.studentUid,
            "fullName" to card.fullName.trim().take(120),
            "fatherName" to card.fatherName.trim().take(120),
            "rollNumber" to card.rollNumber.trim().take(64),
            "classId" to card.classId.trim().take(128),
            "className" to card.className.trim().take(100),
            "academicSession" to card.academicSession.trim().take(40).ifBlank { "2026-2027" },
            "photoBase64" to card.photoBase64.take(290000),
            "photoUrl" to card.photoUrl.trim().take(500),
            "qrToken" to card.qrToken.trim().take(128),
            "verificationUrl" to card.verificationUrl.trim().take(300),
            "status" to card.status.ifBlank { StudentIdCardConstants.STATUS_ACTIVE },
            "cardType" to card.cardType.ifBlank { StudentIdCardConstants.CARD_TYPE_GENERATED },
            "uploadedCardUrl" to card.uploadedCardUrl.trim().take(1500),
            "uploadedCardStoragePath" to card.uploadedCardStoragePath.trim().take(400),
            "uploadedCardFileName" to card.uploadedCardFileName.trim().take(180),
            "uploadedCardMimeType" to card.uploadedCardMimeType.trim().take(120),
            "uploadedCardSizeBytes" to card.uploadedCardSizeBytes.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        map["createdAt"] = if (includeCreatedAt || card.createdAt == null) {
            FieldValue.serverTimestamp()
        } else {
            card.createdAt
        }
        return map
    }

    private fun buildPublicVerificationPayload(card: StudentIdCard): Map<String, Any> = mapOf(
        "cardId" to card.id,
        "studentId" to card.studentId,
        "fullName" to card.fullName.trim().take(120),
        "rollNumber" to card.rollNumber.trim().take(64),
        "className" to card.className.trim().take(100),
        "academicSession" to card.academicSession.trim().take(64).ifBlank { "2026-2027" },
        "photoBase64" to card.photoBase64.take(290000),
        "photoUrl" to card.photoUrl.trim().take(500),
        "status" to card.status.ifBlank { StudentIdCardConstants.STATUS_ACTIVE },
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    suspend fun upsertStudentIdCardForStudent(
        student: Student,
        academicSession: String,
        baseUrl: String = StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL,
    ): StudentIdCard {
        val cleanSession = academicSession.trim().ifBlank { "2026-2027" }
        val cardId = StudentIdCardHelper.cardDocId(student.id, cleanSession)
        val cardRef = db.collection("student_id_cards").document(cardId)
        val existingSnap = cardRef.get().await()
        val existingCard = if (existingSnap.exists()) {
            existingSnap.toObject(StudentIdCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else {
            null
        }
        val effectiveBase = existingCard?.verificationUrl
            ?.substringBefore("/verify/")
            ?.takeIf { it.startsWith("http") }
            ?: baseUrl
        val merged = StudentIdCardHelper.buildCardFromStudent(
            student = student,
            academicSession = cleanSession,
            existingCard = existingCard,
            baseUrl = effectiveBase,
        )
        val batch = db.batch()
        batch.set(cardRef, buildStudentIdCardPayload(merged, includeCreatedAt = existingCard == null))
        batch.set(
            db.collection("public_card_verifications").document(merged.qrToken),
            buildPublicVerificationPayload(merged),
        )
        batch.commit().await()
        return merged
    }

    suspend fun generateMissingStudentIdCards(
        students: List<Student>,
        academicSession: String,
        baseUrl: String = StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL,
    ): Result<Pair<Int, Int>> = runCatching {
        requireUserId()
        val cleanSession = academicSession.trim().ifBlank { "2026-2027" }
        val normalizedBase = StudentIdCardHelper.normalizeBaseUrl(baseUrl)
        val existingSnap = db.collection("student_id_cards").get().await()
        val existingByDocId = existingSnap.documents.mapNotNull { doc ->
            doc.toObject(StudentIdCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.let { doc.id to it }
        }.toMap()

        val toCreate = mutableListOf<StudentIdCard>()
        var skipped = 0
        for (stu in students.distinctBy { it.id }) {
            if (stu.id.isBlank()) continue
            val docId = StudentIdCardHelper.cardDocId(stu.id, cleanSession)
            if (existingByDocId.containsKey(docId)) {
                skipped++
            } else {
                toCreate += StudentIdCardHelper.buildCardFromStudent(
                    student = stu,
                    academicSession = cleanSession,
                    existingCard = null,
                    baseUrl = normalizedBase,
                )
            }
        }

        // Each card creates 2 docs (student_id_cards + public_card_verifications), so chunk by 200 (<=400 writes/batch)
        for (chunk in toCreate.chunked(200)) {
            val batch = db.batch()
            for (card in chunk) {
                batch.set(
                    db.collection("student_id_cards").document(card.id),
                    buildStudentIdCardPayload(card, includeCreatedAt = true),
                )
                batch.set(
                    db.collection("public_card_verifications").document(card.qrToken),
                    buildPublicVerificationPayload(card),
                )
            }
            batch.commit().await()
        }

        if (toCreate.isNotEmpty()) {
            logActivity(
                "ID Cards",
                "Bulk ID Cards Generated",
                "Created ${toCreate.size} CR80 digital ID card(s) for session $cleanSession ($skipped skipped)"
            )
        }
        toCreate.size to skipped
    }.onFailure { e ->
        if (e !is CancellationException) {
            handleFirestoreError(e, OperationType.WRITE, "student_id_cards")
        }
    }

    suspend fun regenerateCardQrToken(
        card: StudentIdCard,
        baseUrl: String = StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL,
    ): Result<StudentIdCard> = runCatching {
        requireUserId()
        require(card.id.isNotBlank()) { "Invalid ID card reference." }
        val newToken = StudentIdCardHelper.generateVerificationToken()
        val newUrl = StudentIdCardHelper.buildVerificationUrl(newToken, baseUrl)
        val updated = card.copy(qrToken = newToken, verificationUrl = newUrl)

        val batch = db.batch()
        if (card.qrToken.isNotBlank() && card.qrToken != newToken) {
            batch.delete(db.collection("public_card_verifications").document(card.qrToken))
        }
        batch.set(
            db.collection("student_id_cards").document(card.id),
            buildStudentIdCardPayload(updated, includeCreatedAt = false),
        )
        batch.set(
            db.collection("public_card_verifications").document(newToken),
            buildPublicVerificationPayload(updated),
        )
        batch.commit().await()

        logActivity(
            "ID Cards",
            "QR Token Regenerated",
            "Regenerated secure QR token for ${card.fullName} (Roll: ${card.rollNumber})"
        )
        updated
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.UPDATE, "student_id_cards/${card.id}")
        }
    }

    suspend fun updateCardStatus(
        card: StudentIdCard,
        newStatus: String,
    ): Result<StudentIdCard> = runCatching {
        requireUserId()
        require(
            newStatus == StudentIdCardConstants.STATUS_ACTIVE ||
                newStatus == StudentIdCardConstants.STATUS_INACTIVE ||
                newStatus == StudentIdCardConstants.STATUS_REVOKED
        ) { "Unsupported card status: $newStatus" }
        val updated = card.copy(status = newStatus)
        val batch = db.batch()
        batch.update(
            db.collection("student_id_cards").document(card.id),
            mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()),
        )
        if (card.qrToken.isNotBlank()) {
            batch.set(
                db.collection("public_card_verifications").document(card.qrToken),
                buildPublicVerificationPayload(updated),
            )
        }
        batch.commit().await()
        logActivity(
            "ID Cards",
            "Card Status Updated",
            "${card.fullName} (Roll: ${card.rollNumber}) → $newStatus"
        )
        updated
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.UPDATE, "student_id_cards/${card.id}")
        }
    }

    suspend fun uploadStudentIdCardFile(
        student: Student,
        academicSession: String,
        prepared: PreparedDocumentUpload,
        baseUrl: String = StudentIdCardConstants.DEFAULT_VERIFICATION_BASE_URL,
        onProgress: (bytesTransferred: Long, totalBytes: Long, phase: String) -> Unit = { _, _, _ -> },
    ): Result<StudentIdCard> = runCatching {
        requireUserId()
        require(student.id.isNotBlank()) { "Valid student record is required." }
        require(prepared.rawBytes.isNotEmpty()) { "Selected ID card file is empty." }
        require(prepared.rawBytes.size.toLong() <= StudentDocument.MAX_FILE_BYTES) {
            "ID card file exceeds 15 MB maximum limit."
        }
        val cleanMime = prepared.mimeType.lowercase()
        require(
            cleanMime in setOf("application/pdf", "image/jpeg", "image/jpg", "image/png", "image/webp")
        ) {
            "ID cards must be an image (JPG, JPEG, PNG, WEBP) or PDF file."
        }

        val cleanSession = academicSession.trim().ifBlank { "2026-2027" }
        val cardId = StudentIdCardHelper.cardDocId(student.id, cleanSession)
        val cardRef = db.collection("student_id_cards").document(cardId)
        val existingSnap = cardRef.get().await()
        val existingCard = if (existingSnap.exists()) {
            existingSnap.toObject(StudentIdCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else {
            null
        }

        val safeStudentSeg = StudentDocumentFileHelper.sanitizeFileName(student.id).take(64)
        val safeFileSeg = StudentDocumentFileHelper.sanitizeFileName(prepared.fileName).take(120)
        val storagePath = "student_id_cards/$safeStudentSeg/${cardId}_${System.currentTimeMillis()}_$safeFileSeg"
        val storageRef = storage.reference.child(storagePath)
        val metadata = storageMetadata {
            contentType = cleanMime
            setCustomMetadata("studentId", student.id)
            setCustomMetadata("studentUid", student.studentUid)
            setCustomMetadata("cardId", cardId)
            setCustomMetadata("academicSession", cleanSession)
        }

        onProgress(0L, prepared.fileSizeBytes, "Uploading ID card to Firebase Storage...")
        val downloadUrl: String = try {
            val uploadTask = storageRef.putBytes(prepared.rawBytes, metadata)
            uploadTask.addOnProgressListener { snap ->
                onProgress(
                    snap.bytesTransferred,
                    snap.totalByteCount.coerceAtLeast(prepared.fileSizeBytes),
                    "Uploading ID card..."
                )
            }
            uploadTask.await()
            onProgress(prepared.fileSizeBytes, prepared.fileSizeBytes, "Finalizing ID card link...")
            storageRef.downloadUrl.await().toString()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            throw formatStorageError(e, "uploading ID card")
        }

        require(downloadUrl.isNotBlank()) { "Firebase Storage returned an empty download URL." }

        val effectiveBase = existingCard?.verificationUrl
            ?.substringBefore("/verify/")
            ?.takeIf { it.startsWith("http") }
            ?: StudentIdCardHelper.normalizeBaseUrl(baseUrl)
        val baseCard = StudentIdCardHelper.buildCardFromStudent(
            student = student,
            academicSession = cleanSession,
            existingCard = existingCard,
            baseUrl = effectiveBase,
        )
        val issuedCard = baseCard.copy(
            studentId = student.id,
            studentUid = student.studentUid,
            status = StudentIdCardHelper.resolveCardStatus(student.isActive, existingCard?.status),
            cardType = StudentIdCardConstants.CARD_TYPE_UPLOADED,
            uploadedCardUrl = downloadUrl.take(1500),
            uploadedCardStoragePath = storagePath.take(400),
            uploadedCardFileName = prepared.fileName.trim().take(180),
            uploadedCardMimeType = cleanMime.take(120),
            uploadedCardSizeBytes = prepared.fileSizeBytes,
        )

        onProgress(prepared.fileSizeBytes, prepared.fileSizeBytes, "Syncing ID card to Student Portal...")
        try {
            val batch = db.batch()
            batch.set(cardRef, buildStudentIdCardPayload(issuedCard, includeCreatedAt = existingCard == null))
            batch.set(
                db.collection("public_card_verifications").document(issuedCard.qrToken),
                buildPublicVerificationPayload(issuedCard),
            )
            batch.commit().await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (firestoreErr: Exception) {
            runCatching { storageRef.delete().await() }
            throw firestoreErr
        }

        val oldPath = existingCard?.uploadedCardStoragePath.orEmpty()
        if (oldPath.isNotBlank() && oldPath != storagePath) {
            runCatching { storage.reference.child(oldPath).delete().await() }
        }

        logActivity(
            "ID Cards",
            "Uploaded Student ID Card",
            "${student.name} (Roll: ${student.rollNumber}) • ${prepared.fileName}"
        )
        issuedCard
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "student_id_cards")
        }
    }

    suspend fun loadStudentIdCardBytes(card: StudentIdCard): Result<ByteArray> = runCatching {
        require(card.hasUploadedCardFile) { "This card is a digital CR80 card without an uploaded file." }
        val storageBytes = runCatching {
            when {
                card.uploadedCardStoragePath.isNotBlank() ->
                    storage.reference.child(card.uploadedCardStoragePath).getBytes(StudentDocument.MAX_FILE_BYTES).await()
                card.uploadedCardUrl.isNotBlank() ->
                    storage.getReferenceFromUrl(card.uploadedCardUrl).getBytes(StudentDocument.MAX_FILE_BYTES).await()
                else -> ByteArray(0)
            }
        }.getOrNull()

        val bytes = if (storageBytes != null && storageBytes.isNotEmpty()) {
            storageBytes
        } else if (card.uploadedCardUrl.isNotBlank()) {
            downloadBytesFromHttpsUrl(card.uploadedCardUrl)
        } else {
            throw IllegalStateException("ID card file is unavailable.")
        }
        require(bytes.isNotEmpty()) { "Downloaded ID card file is empty." }
        bytes
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.GET, "student_id_cards/${card.id}")
        }
    }

    private suspend fun downloadBytesFromHttpsUrl(urlString: String): ByteArray = withContext(Dispatchers.IO) {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            instanceFollowRedirects = true
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Unable to load file from cloud storage (HTTP $code).")
            }
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    // --- TEACHERS, CLASSES, SUBJECTS ---

    suspend fun saveTeacher(teacher: Teacher): Result<String> = runCatching {
        requireUserId()
        val isNew = teacher.id.isBlank()
        val id = if (isNew) UUID.randomUUID().toString() else teacher.id
        val normalizedClasses = teacher.assignedClasses.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val normalizedPerms = teacher.allowedPermissions.map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct()
        val cleanEmail = teacher.email.trim().lowercase()
        val payload = mutableMapOf<String, Any>(
            "teacherUid" to teacher.teacherUid.trim(),
            "name" to teacher.name.trim(),
            "qualification" to teacher.qualification.trim(),
            "subjectSpecialty" to teacher.subjectSpecialty.trim(),
            "phone" to teacher.phone.trim(),
            "email" to cleanEmail,
            "teacherCode" to teacher.teacherCode.trim(),
            "departmentId" to teacher.departmentId.trim(),
            "departmentName" to teacher.departmentName.trim(),
            "joiningDate" to teacher.joiningDate.trim(),
            "employmentStatus" to teacher.employmentStatus.trim().ifBlank {
                if (teacher.isActive) "Active" else "Inactive"
            },
            "photoBase64" to teacher.photoBase64,
            "photoUrl" to teacher.photoUrl.trim(),
            "responsibilities" to teacher.responsibilities.trim(),
            "allowedPermissions" to normalizedPerms,
            "assignedClasses" to normalizedClasses,
            "isActive" to teacher.isActive,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        payload["createdAt"] = if (isNew || teacher.createdAt == null) FieldValue.serverTimestamp() else teacher.createdAt
        db.collection("teachers").document(id).set(payload).await()
        if (teacher.teacherUid.isNotBlank()) {
            runCatching {
                val userSnap = db.collection("users").document(teacher.teacherUid).get().await()
                if (userSnap.exists() && userSnap.getString("role") == "teacher") {
                    db.collection("users").document(teacher.teacherUid).update(
                        mapOf(
                            "displayName" to teacher.name.trim(),
                            "email" to cleanEmail,
                            "assignedClasses" to normalizedClasses,
                            "isActive" to teacher.isActive,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
        }
        logActivity("Teacher", if (isNew) "Teacher Added" else "Teacher Updated", teacher.name)
        id
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "teachers")
    }

    suspend fun deleteTeacher(teacher: Teacher): Result<Unit> = runCatching {
        requireUserId()
        db.collection("teachers").document(teacher.id).delete().await()
        logActivity("Teacher", "Teacher Deleted", teacher.name)
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "teachers/${teacher.id}")
    }

    suspend fun saveClass(item: InstituteClass): Result<String> = runCatching {
        requireUserId()
        val isNew = item.id.isBlank()
        val id = if (isNew) UUID.randomUUID().toString() else item.id
        val payload = mutableMapOf<String, Any>(
            "name" to item.name.trim(),
            "urduName" to item.urduName.trim(),
            "level" to item.level.trim(),
            "section" to item.section.trim(),
            "teacherId" to item.teacherId,
            "teacherName" to item.teacherName.trim(),
            "roomNumber" to item.roomNumber.trim(),
            "academicYear" to item.academicYear.trim(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        payload["createdAt"] = if (isNew || item.createdAt == null) FieldValue.serverTimestamp() else item.createdAt
        db.collection("classes").document(id).set(payload).await()
        logActivity("Class", if (isNew) "Class Added" else "Class Updated", item.name)
        id
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "classes")
    }

    suspend fun deleteClass(item: InstituteClass): Result<Unit> = runCatching {
        requireUserId()
        db.collection("classes").document(item.id).delete().await()
        logActivity("Class", "Class Deleted", item.name)
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "classes/${item.id}")
    }

    suspend fun saveSubject(subject: Subject): Result<String> = runCatching {
        requireUserId()
        val isNew = subject.id.isBlank()
        val id = if (isNew) UUID.randomUUID().toString() else subject.id
        val payload = mutableMapOf<String, Any>(
            "name" to subject.name.trim(),
            "urduName" to subject.urduName.trim(),
            "code" to subject.code.trim(),
            "classId" to subject.classId,
            "className" to subject.className.trim(),
            "totalMarks" to subject.totalMarks,
            "passingMarks" to subject.passingMarks,
            "displayOrder" to subject.displayOrder,
            "teacherName" to subject.teacherName.trim(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        payload["createdAt"] = if (isNew || subject.createdAt == null) FieldValue.serverTimestamp() else subject.createdAt
        db.collection("subjects").document(id).set(payload).await()
        logActivity("Subject", if (isNew) "Subject Added" else "Subject Updated", "${subject.name} (${subject.className})")
        id
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "subjects")
    }

    suspend fun deleteSubject(subject: Subject): Result<Unit> = runCatching {
        requireUserId()
        db.collection("subjects").document(subject.id).delete().await()
        logActivity("Subject", "Subject Deleted", subject.name)
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "subjects/${subject.id}")
    }

    // --- EXAM SESSIONS & GRADING CONFIG ---

    suspend fun saveExamSession(session: ExamSession): Result<String> = runCatching {
        requireUserId()
        val isNew = session.id.isBlank()
        val id = if (isNew) UUID.randomUUID().toString() else session.id
        val payload = mutableMapOf<String, Any>(
            "name" to session.name.trim(),
            "urduTitle" to session.urduTitle.trim(),
            "academicYear" to session.academicYear.trim().ifBlank { "2026-2027" },
            "rollPrefix" to session.rollPrefix.trim(),
            "startingRollNumber" to session.startingRollNumber.coerceAtLeast(1),
            "isActive" to session.isActive,
            "isPublished" to session.isPublished,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        payload["createdAt"] = if (isNew || session.createdAt == null) FieldValue.serverTimestamp() else session.createdAt
        db.collection("exam_sessions").document(id).set(payload).await()
        logActivity("Exam", if (isNew) "Exam Session Created" else "Exam Session Updated", session.name)
        id
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "exam_sessions")
    }

    suspend fun deleteExamSession(session: ExamSession): Result<Unit> = runCatching {
        requireUserId()
        db.collection("exam_sessions").document(session.id).delete().await()
        logActivity("Exam", "Exam Session Deleted", session.name)
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "exam_sessions/${session.id}")
    }

    suspend fun saveGradingConfig(config: GradingConfig): Result<Unit> = runCatching {
        requireUserId()
        require(config.bands.isNotEmpty()) { "At least one grading band is required." }
        db.collection("institute_settings").document("grading").set(
            mapOf(
                "requireAllSubjectsPassed" to config.requireAllSubjectsPassed,
                "passStatusUrdu" to config.passStatusUrdu.trim().ifBlank { "پاس" },
                "failStatusUrdu" to config.failStatusUrdu.trim().ifBlank { "فیل" },
                "bands" to config.bands.sortedByDescending { it.minPercentage }.map {
                    mapOf(
                        "grade" to it.grade.trim(),
                        "minPercentage" to it.minPercentage,
                        "urduDivision" to it.urduDivision.trim(),
                    )
                },
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logActivity("Exam", "Grading Rules Updated", "${config.bands.size} grade bands configured")
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "institute_settings/grading")
        }
    }

    // --- ATTENDANCE ---

    suspend fun saveAttendanceBatch(records: List<AttendanceRecord>): Result<Unit> = runCatching {
        requireUserId()
        if (records.isEmpty()) return@runCatching
        val batch = db.batch()
        val email = currentEmail()
        for (record in records) {
            val docId = record.id.ifBlank { "${record.date}_${record.studentId}" }
            val ref = db.collection("attendance").document(docId)
            val payload = mutableMapOf<String, Any>(
                "studentId" to record.studentId,
                "studentUid" to record.studentUid,
                "studentName" to record.studentName,
                "rollNumber" to record.rollNumber,
                "classId" to record.classId,
                "className" to record.className,
                "date" to record.date,
                "month" to record.date.take(7),
                "status" to record.status,
                "remarks" to record.remarks,
                "markedBy" to email,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            payload["createdAt"] = record.createdAt ?: FieldValue.serverTimestamp()
            batch.set(ref, payload)
        }
        batch.commit().await()
        val first = records.first()
        logActivity("Attendance", "Attendance Marked", "${records.size} students for ${first.className} on ${first.date}")
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "attendance")
    }

    suspend fun deleteAttendance(record: AttendanceRecord): Result<Unit> = runCatching {
        requireUserId()
        db.collection("attendance").document(record.id).delete().await()
        logActivity("Attendance", "Attendance Deleted", "${record.studentName} (${record.date})")
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "attendance/${record.id}")
    }

    // --- FEES, BULK VOUCHERS & EASYPAISA PAYMENTS ---

    data class BulkVoucherResult(
        val createdVouchers: List<FeeRecord>,
        val skippedDuplicatesCount: Int,
    )

    private fun buildFeeMap(
        fee: FeeRecord,
        existingCreatedAt: com.google.firebase.Timestamp? = null,
        isNew: Boolean,
    ): MutableMap<String, Any> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val effMonth = fee.month.trim().ifBlank { today.take(7) }
        val effYear = fee.year.trim().ifBlank { today.take(4) }
        val effFeeType = fee.feeType.trim().ifBlank { "Tuition" }
        val pending = (fee.totalAmount - fee.paidAmount).coerceAtLeast(0.0)
        val status = when {
            fee.paidAmount >= fee.totalAmount && fee.totalAmount > 0 -> "Paid"
            fee.paidAmount > 0 -> "Partial"
            else -> "Unpaid"
        }
        val receipt = fee.receiptNumber.ifBlank {
            if (fee.paidAmount > 0) "JMB-${System.currentTimeMillis().toString().takeLast(6)}" else ""
        }
        val billingPeriod = fee.billingPeriod.trim().ifBlank {
            FeeVoucherHelper.normalizeBillingPeriodKey(effMonth, effYear, effFeeType)
        }
        val voucherNumber = fee.voucherNumber.trim().ifBlank {
            val periodTag = effMonth.replace(Regex("[^A-Za-z0-9]"), "").take(6).ifBlank { "2026" }
            val rollTag = fee.rollNumber.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").takeLast(6).ifBlank { "STU" }
            val randTag = UUID.randomUUID().toString().take(4).uppercase()
            "VCH-$periodTag-$rollTag-$randTag"
        }
        val payload = mutableMapOf<String, Any>(
            "studentId" to fee.studentId,
            "studentUid" to fee.studentUid,
            "studentName" to fee.studentName,
            "rollNumber" to fee.rollNumber,
            "className" to fee.className,
            "classId" to fee.classId.trim(),
            "section" to fee.section.trim(),
            "title" to fee.title.trim(),
            "feeType" to effFeeType,
            "month" to effMonth,
            "year" to effYear,
            "billingPeriod" to billingPeriod,
            "voucherNumber" to voucherNumber,
            "issueDate" to fee.issueDate.trim().ifBlank { today },
            "dueDate" to fee.dueDate.trim(),
            "totalAmount" to fee.totalAmount,
            "paidAmount" to fee.paidAmount,
            "pendingAmount" to pending,
            "status" to status,
            "paymentDate" to fee.paymentDate.trim(),
            "receiptNumber" to receipt,
            "paymentMethod" to fee.paymentMethod.trim(),
            "remarks" to fee.remarks.trim(),
            "latestSubmissionStatus" to fee.latestSubmissionStatus.trim(),
            "latestSubmissionId" to fee.latestSubmissionId.trim(),
            "latestTransactionId" to fee.latestTransactionId.trim(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        payload["createdAt"] = if (isNew || existingCreatedAt == null) FieldValue.serverTimestamp() else existingCreatedAt
        return payload
    }

    suspend fun saveFee(fee: FeeRecord): Result<String> = runCatching {
        requireUserId()
        val isNew = fee.id.isBlank()
        val id = if (isNew) UUID.randomUUID().toString() else fee.id
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val effMonth = fee.month.trim().ifBlank { today.take(7) }
        val effYear = fee.year.trim().ifBlank { today.take(4) }
        val effFeeType = fee.feeType.trim().ifBlank { "Tuition" }

        if (isNew) {
            val existing = db.collection("fees").whereEqualTo("studentId", fee.studentId).get().await()
                .toObjects(FeeRecord::class.java)
            if (existing.any { FeeVoucherHelper.isDuplicatePeriod(it, fee.studentId, effMonth, effYear, effFeeType) }) {
                throw IllegalStateException("Duplicate prevented: a $effFeeType voucher for ${fee.studentName} ($effMonth/$effYear) already exists.")
            }
        }

        val payload = buildFeeMap(
            fee = fee.copy(month = effMonth, year = effYear, feeType = effFeeType),
            existingCreatedAt = fee.createdAt,
            isNew = isNew
        )
        db.collection("fees").document(id).set(payload).await()
        logActivity(
            "Fee",
            if (isNew) "Fee Voucher Created" else "Fee Updated",
            "${fee.studentName} - ${fee.title} (${payload["voucherNumber"]})"
        )
        id
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalStateException) {
            handleFirestoreError(e, OperationType.WRITE, "fees")
        }
    }

    suspend fun generateBulkFeeVouchers(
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
    ): Result<BulkVoucherResult> = runCatching {
        requireUserId()
        require(students.isNotEmpty()) { "Select at least one student to generate vouchers." }
        require(title.trim().isNotBlank()) { "Fee title is required." }
        require(totalAmount > 0.0) { "Fee amount must be greater than zero." }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val effMonth = month.trim().ifBlank { today.take(7) }
        val effYear = year.trim().ifBlank { today.take(4) }
        val effType = feeType.trim().ifBlank { "Tuition" }
        val effIssue = issueDate.trim().ifBlank { today }
        val effPeriod = FeeVoucherHelper.normalizeBillingPeriodKey(effMonth, effYear, effType)

        val existingFees = db.collection("fees").get().await()
            .toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val usedVoucherNumbers = existingFees
            .mapNotNull { it.voucherNumber.trim().takeIf { v -> v.isNotBlank() } }
            .toMutableSet()

        val createdList = mutableListOf<FeeRecord>()
        var skippedCount = 0

        val writes = mutableListOf<Pair<String, MutableMap<String, Any>>>()
        students.forEachIndexed { idx, stu ->
            val duplicateExists = existingFees.any {
                FeeVoucherHelper.isDuplicatePeriod(it, stu.id, effMonth, effYear, effType)
            } || createdList.any { it.studentId == stu.id }
            if (duplicateExists) {
                skippedCount++
                return@forEachIndexed
            }

            val id = UUID.randomUUID().toString()
            val section = classesById[stu.classId]?.section.orEmpty()
            val voucherNo = FeeVoucherHelper.generateUniqueVoucherNumber(
                month = effMonth,
                rollNumber = stu.rollNumber,
                existingVoucherNumbers = usedVoucherNumbers,
                sequenceHint = existingFees.size + idx + 1
            )
            val record = FeeRecord(
                id = id,
                studentId = stu.id,
                studentUid = stu.studentUid,
                studentName = stu.name,
                rollNumber = stu.rollNumber,
                className = stu.className,
                classId = stu.classId,
                section = section,
                title = title.trim(),
                feeType = effType,
                month = effMonth,
                year = effYear,
                billingPeriod = effPeriod,
                voucherNumber = voucherNo,
                issueDate = effIssue,
                dueDate = dueDate.trim(),
                totalAmount = totalAmount,
                paidAmount = 0.0,
                pendingAmount = totalAmount,
                status = "Unpaid",
                remarks = remarks.trim(),
            )
            createdList += record
            writes += id to buildFeeMap(record, existingCreatedAt = null, isNew = true)
        }

        if (writes.isNotEmpty()) {
            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, map) ->
                    batch.set(db.collection("fees").document(docId), map)
                }
                batch.commit().await()
            }
            logActivity(
                "Fee",
                "Bulk Vouchers Generated",
                "${createdList.size} voucher(s) created, $skippedCount duplicate(s) skipped • ${title.trim()} ($effMonth/$effYear)"
            )
        }
        BulkVoucherResult(createdVouchers = createdList, skippedDuplicatesCount = skippedCount)
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "fees")
        }
    }

    suspend fun deleteFee(fee: FeeRecord): Result<Unit> = runCatching {
        requireUserId()
        db.collection("fees").document(fee.id).delete().await()
        logActivity("Fee", "Fee Record Deleted", "${fee.studentName} - ${fee.title}")
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "fees/${fee.id}")
    }

    suspend fun saveEasyPaisaSettings(settings: EasyPaisaSettings): Result<Unit> = runCatching {
        requireUserId()
        val email = currentEmail()
        val cleanNumber = settings.accountNumber.trim()
        if (settings.isEnabled && cleanNumber.isBlank()) {
            throw IllegalArgumentException("Please enter an EasyPaisa account or mobile number before enabling payments.")
        }
        require(cleanNumber.length <= 40) { "Account number is too long (max 40 characters)." }
        require(settings.accountTitle.trim().length <= 120) { "Account title is too long (max 120 characters)." }
        require(settings.instructions.trim().length <= 2000) { "Instructions must be 2000 characters or fewer." }

        db.collection("institute_settings").document("easypaisa").set(
            mapOf(
                "isEnabled" to settings.isEnabled,
                "accountNumber" to cleanNumber,
                "accountTitle" to settings.accountTitle.trim(),
                "instructions" to settings.instructions.trim(),
                "requireProofImage" to settings.requireProofImage,
                "updatedBy" to email,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logActivity(
            "Fee",
            "EasyPaisa Settings Updated",
            if (settings.isEnabled) "Enabled EasyPaisa payments" else "Disabled EasyPaisa payments"
        )
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "institute_settings/easypaisa")
        }
    }

    suspend fun submitEasyPaisaPayment(
        voucher: FeeRecord,
        amount: Double,
        transactionId: String,
        proofImageBase64: String,
        studentNote: String,
    ): Result<String> = runCatching {
        val uid = requireUserId()
        require(voucher.id.isNotBlank()) { "Invalid fee voucher." }
        require(voucher.studentUid == uid) { "You can only submit payment for your own fee voucher." }
        require(voucher.status != "Paid" && voucher.pendingAmount > 0.0) { "This fee voucher is already settled." }
        require(amount > 0.0 && amount <= voucher.totalAmount) { "Enter a valid payment amount up to ${voucher.totalAmount}." }

        val cleanTid = transactionId.trim()
        require(cleanTid.length in 3..120) { "Enter a valid EasyPaisa Transaction ID (3–120 characters)." }
        require(proofImageBase64.length <= 350_000) { "Payment proof image is too large; select a smaller image." }

        val settingsSnap = db.collection("institute_settings").document("easypaisa").get().await()
        val settings = settingsSnap.toObject(EasyPaisaSettings::class.java) ?: EasyPaisaSettings()
        if (!settings.isConfiguredAndActive()) {
            throw IllegalStateException("EasyPaisa payment details are not available right now. Please contact administration.")
        }
        if (settings.requireProofImage && proofImageBase64.isBlank()) {
            throw IllegalArgumentException("Please attach a payment proof screenshot.")
        }

        val mySubs = db.collection("payment_submissions")
            .whereEqualTo("studentUid", uid)
            .get().await()
            .toObjects(PaymentSubmission::class.java)
        if (mySubs.any { it.voucherId == voucher.id && it.status == "Pending" }) {
            throw IllegalStateException("A payment submission for this voucher is already pending admin verification.")
        }

        val id = UUID.randomUUID().toString()
        val billingPeriod = voucher.billingPeriod.ifBlank {
            FeeVoucherHelper.normalizeBillingPeriodKey(voucher.month, voucher.year, voucher.feeType)
        }
        val payload = mapOf(
            "voucherId" to voucher.id,
            "voucherNumber" to voucher.voucherNumber.ifBlank { voucher.id.take(10) },
            "studentId" to voucher.studentId,
            "studentUid" to uid,
            "studentName" to voucher.studentName,
            "rollNumber" to voucher.rollNumber,
            "className" to voucher.className,
            "feeTitle" to voucher.title,
            "billingPeriod" to billingPeriod,
            "submittedAmount" to amount,
            "paymentMethod" to "EasyPaisa",
            "transactionId" to cleanTid,
            "proofImageBase64" to proofImageBase64,
            "studentNote" to studentNote.trim().take(500),
            "status" to "Pending",
            "adminNote" to "",
            "reviewedBy" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("payment_submissions").document(id).set(payload).await()
        id
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException && e !is IllegalStateException) {
            handleFirestoreError(e, OperationType.CREATE, "payment_submissions")
        }
    }

    suspend fun reviewPaymentSubmission(
        submission: PaymentSubmission,
        newStatus: String,
        approvedAmount: Double? = null,
        adminNote: String = "",
    ): Result<Unit> = runCatching {
        requireUserId()
        require(newStatus in setOf("Verified", "Rejected", "Paid")) { "Invalid verification status." }
        val email = currentEmail()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val subRef = db.collection("payment_submissions").document(submission.id)
        val feeRef = db.collection("fees").document(submission.voucherId)

        db.runTransaction { tx ->
            val feeSnap = tx.get(feeRef)
            tx.update(
                subRef,
                mapOf(
                    "status" to newStatus,
                    "adminNote" to adminNote.trim().take(500),
                    "reviewedBy" to email,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (feeSnap.exists()) {
                val totalAmt = (feeSnap.get("totalAmount") as? Number)?.toDouble() ?: 0.0
                val currentPaid = (feeSnap.get("paidAmount") as? Number)?.toDouble() ?: 0.0
                val existingReceipt = feeSnap.getString("receiptNumber").orEmpty()
                val existingPayDate = feeSnap.getString("paymentDate").orEmpty()
                val existingMethod = feeSnap.getString("paymentMethod").orEmpty()

                val feeUpdates = mutableMapOf<String, Any>(
                    "latestSubmissionStatus" to newStatus,
                    "latestSubmissionId" to submission.id,
                    "latestTransactionId" to submission.transactionId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (newStatus == "Paid") {
                    val remaining = (totalAmt - currentPaid).coerceAtLeast(0.0)
                    val credit = (approvedAmount ?: submission.submittedAmount).coerceIn(0.0, remaining)
                    val nextPaid = (currentPaid + credit).coerceIn(0.0, totalAmt)
                    val nextPending = (totalAmt - nextPaid).coerceAtLeast(0.0)
                    val nextFeeStatus = when {
                        nextPaid >= totalAmt && totalAmt > 0.0 -> "Paid"
                        nextPaid > 0.0 -> "Partial"
                        else -> "Unpaid"
                    }
                    feeUpdates["paidAmount"] = nextPaid
                    feeUpdates["pendingAmount"] = nextPending
                    feeUpdates["status"] = nextFeeStatus
                    feeUpdates["paymentDate"] = existingPayDate.ifBlank { today }
                    feeUpdates["receiptNumber"] = existingReceipt.ifBlank { submission.transactionId }
                    feeUpdates["paymentMethod"] = existingMethod.ifBlank { "EasyPaisa" }
                }
                tx.update(feeRef, feeUpdates)
            }
        }.await()

        logActivity(
            "Fee",
            "EasyPaisa Payment $newStatus",
            "${submission.studentName} • ${submission.feeTitle} • TID: ${submission.transactionId}"
        )
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.UPDATE, "payment_submissions/${submission.id}")
        }
    }

    // --- EXAMINATIONS & RESULTS ---

    suspend fun saveExamination(exam: Examination): Result<String> = runCatching {
        requireUserId()
        val isNew = exam.id.isBlank()
        val id = if (isNew) UUID.randomUUID().toString() else exam.id
        val subjectsPayload = exam.subjects.mapIndexed { idx, it ->
            mapOf(
                "subjectId" to it.subjectId,
                "name" to it.name.trim(),
                "urduName" to it.urduName.trim().ifBlank { it.name.trim() },
                "totalMarks" to it.totalMarks,
                "passingMarks" to it.passingMarks,
                "displayOrder" to idx,
            )
        }
        val batch = db.batch()
        val examRef = db.collection("examinations").document(id)
        val examPayload = mutableMapOf<String, Any>(
            "name" to exam.name.trim(),
            "sessionId" to exam.sessionId.trim(),
            "sessionName" to exam.sessionName.trim(),
            "term" to exam.term.trim(),
            "academicYear" to exam.academicYear.trim(),
            "classId" to exam.classId,
            "className" to exam.className.trim(),
            "examDate" to exam.examDate.trim(),
            "isPublished" to exam.isPublished,
            "subjects" to subjectsPayload,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        examPayload["createdAt"] = if (isNew || exam.createdAt == null) FieldValue.serverTimestamp() else exam.createdAt
        batch.set(examRef, examPayload)

        val pubExamRef = db.collection("public_exams").document(id)
        batch.set(
            pubExamRef,
            mapOf(
                "examName" to exam.name.trim(),
                "academicYear" to exam.academicYear.trim(),
                "className" to exam.className.trim(),
                "isPublished" to exam.isPublished,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.commit().await()
        logActivity("Exam", if (isNew) "Examination Created" else "Examination Updated", "${exam.name} (${exam.className})")
        id
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "examinations")
    }

    suspend fun toggleExaminationPublished(exam: Examination, publish: Boolean): Result<Int> = runCatching {
        val uid = requireUserId()
        val email = currentEmail()
        val batch = db.batch()
        batch.update(
            db.collection("examinations").document(exam.id),
            mapOf("isPublished" to publish, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.set(
            db.collection("public_exams").document(exam.id),
            mapOf(
                "examName" to exam.name,
                "academicYear" to exam.academicYear,
                "className" to exam.className,
                "isPublished" to publish,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )

        val examResults = db.collection("results").whereEqualTo("examId", exam.id).get().await()
        var affectedCount = 0
        var skippedIncomplete = 0

        for (doc in examResults.documents) {
            val resObj = doc.toObject(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: continue
            val isIncomplete = resObj.resultState == "Incomplete" ||
                resObj.passFailStatus == "Incomplete" ||
                resObj.missingSubjectsCount > 0

            if (publish && isIncomplete) {
                skippedIncomplete++
                continue
            }

            affectedCount++
            batch.update(doc.reference, mapOf("isPublished" to publish, "updatedAt" to FieldValue.serverTimestamp()))

            val cardId = resObj.cardId.ifBlank { resObj.id }
            val cardSnap = db.collection("generated_result_cards").document(cardId).get().await()
            if (cardSnap.exists()) {
                batch.update(
                    cardSnap.reference,
                    mapOf("isPublished" to publish, "updatedAt" to FieldValue.serverTimestamp())
                )
            } else if (!isIncomplete) {
                val cardObj = buildGeneratedCardPayload(resObj.copy(isPublished = publish), isNew = true)
                batch.set(db.collection("generated_result_cards").document(cardId), cardObj)
            }

            if (!isIncomplete) {
                val updatedRes = resObj.copy(isPublished = publish, cardId = cardId)
                val pubMap = buildPublicResultMap(updatedRes)
                batch.set(
                    db.collection("public_results").document(ResultCalculator.publicRollKey(resObj.rollNumber)),
                    pubMap
                )
                batch.set(
                    db.collection("public_results").document(ResultCalculator.publicResultKey(resObj.examId, resObj.rollNumber)),
                    pubMap
                )
            }

            val auditRef = db.collection("result_audit_logs").document(UUID.randomUUID().toString())
            batch.set(
                auditRef,
                mapOf(
                    "resultId" to resObj.id,
                    "examId" to resObj.examId,
                    "studentId" to resObj.studentId,
                    "rollNumber" to resObj.rollNumber,
                    "action" to if (publish) "Class Publish" else "Class Unpublish",
                    "summary" to "${if (publish) "Published" else "Unpublished"} ${resObj.studentName} (${resObj.rollNumber}) in ${exam.name}",
                    "previousState" to if (resObj.isPublished) "Published" else "Draft",
                    "newState" to if (publish) "Published" else "Unpublished",
                    "actorUid" to uid,
                    "actorEmail" to email,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        batch.commit().await()
        val extraNote = if (skippedIncomplete > 0) " ($skippedIncomplete incomplete results skipped)" else ""
        logActivity(
            "Exam",
            if (publish) "Results Published" else "Results Unpublished",
            "${exam.name}: $affectedCount results$extraNote"
        )
        affectedCount
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.UPDATE, "examinations/${exam.id}")
    }

    suspend fun saveMarksAndCalculateResult(
        exam: Examination,
        student: Student,
        entriesBySubjectName: Map<String, Double?>,
        gradingConfig: GradingConfig,
        existingResult: ExamResult? = null,
        publishIfComplete: Boolean? = null,
    ): Result<ExamResult> = runCatching {
        val uid = requireUserId()
        val email = currentEmail()
        val id = existingResult?.id?.ifBlank { "${exam.id}_${student.id}" } ?: "${exam.id}_${student.id}"
        val summary = ResultCalculationEngine.calculate(exam.subjects, entriesBySubjectName, gradingConfig)

        val effectivePublish = if (!summary.isComplete) {
            false
        } else {
            publishIfComplete ?: (existingResult?.isPublished ?: exam.isPublished)
        }

        val marksEntries = exam.subjects.map { sub ->
            val enteredVal = entriesBySubjectName[sub.name]?.takeIf { !it.isNaN() }
                ?.coerceIn(0.0, sub.totalMarks.coerceAtLeast(1.0))
            SubjectMarkEntry(
                subjectId = sub.subjectId,
                subjectName = sub.name,
                urduName = sub.urduName.ifBlank { sub.name },
                obtainedMarks = enteredVal,
                maxMarks = sub.totalMarks,
                passingMarks = sub.passingMarks,
                isEntered = enteredVal != null,
            )
        }

        val finalResult = ExamResult(
            id = id,
            examId = exam.id,
            examName = exam.name,
            sessionId = exam.sessionId,
            sessionName = exam.sessionName,
            academicYear = exam.academicYear,
            studentId = student.id,
            studentUid = student.studentUid,
            studentName = student.name,
            fatherName = student.fatherName,
            rollNumber = student.rollNumber,
            classId = student.classId,
            className = student.className,
            district = student.district,
            subjectMarks = summary.subjectMarks,
            totalMarks = summary.totalMarks,
            obtainedMarks = summary.obtainedMarks,
            percentage = summary.percentage,
            grade = summary.grade,
            urduDivision = summary.urduDivision,
            passFailStatus = summary.passFailStatus,
            resultState = summary.resultState,
            missingSubjectsCount = summary.missingSubjectsCount,
            cardStatus = if (summary.isComplete) "Generated" else "Pending",
            cardId = if (summary.isComplete) id else "",
            isPublished = effectivePublish,
            remarks = existingResult?.remarks.orEmpty(),
        )

        val batch = db.batch()
        val marksRef = db.collection("student_marks").document(id)
        val marksSnap = marksRef.get().await()
        batch.set(
            marksRef,
            mutableMapOf<String, Any>(
                "examId" to exam.id,
                "sessionId" to exam.sessionId,
                "studentId" to student.id,
                "rollNumber" to student.rollNumber,
                "classId" to student.classId,
                "entries" to marksEntries.map { e ->
                    mutableMapOf<String, Any>(
                        "subjectId" to e.subjectId,
                        "subjectName" to e.subjectName,
                        "urduName" to e.urduName,
                        "maxMarks" to e.maxMarks,
                        "passingMarks" to e.passingMarks,
                        "isEntered" to e.isEntered,
                    ).apply {
                        if (e.obtainedMarks != null) put("obtainedMarks", e.obtainedMarks)
                    }
                },
                "missingSubjectsCount" to summary.missingSubjectsCount,
                "updatedBy" to email,
                "createdAt" to (marksSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )

        val resRef = db.collection("results").document(id)
        val resSnap = resRef.get().await()
        batch.set(
            resRef,
            buildExamResultMap(finalResult, existingCreatedAt = existingResult?.createdAt ?: resSnap.getTimestamp("createdAt"))
        )

        val rollKey = ResultCalculator.publicRollKey(finalResult.rollNumber)
        val legacyKey = ResultCalculator.publicResultKey(finalResult.examId, finalResult.rollNumber)

        if (summary.isComplete) {
            val cardRef = db.collection("generated_result_cards").document(id)
            val cardSnap = cardRef.get().await()
            batch.set(cardRef, buildGeneratedCardPayload(finalResult, isNew = !cardSnap.exists(), existingCreatedAt = cardSnap.getTimestamp("createdAt")))

            val pubMap = buildPublicResultMap(finalResult)
            batch.set(db.collection("public_results").document(rollKey), pubMap)
            batch.set(db.collection("public_results").document(legacyKey), pubMap)
        } else {
            // Incomplete results must NEVER remain published in public_results or generated_result_cards
            batch.delete(db.collection("public_results").document(rollKey))
            batch.delete(db.collection("public_results").document(legacyKey))
            batch.delete(db.collection("generated_result_cards").document(id))
        }

        val auditRef = db.collection("result_audit_logs").document(UUID.randomUUID().toString())
        batch.set(
            auditRef,
            mapOf(
                "resultId" to id,
                "examId" to exam.id,
                "studentId" to student.id,
                "rollNumber" to student.rollNumber,
                "action" to if (existingResult == null) "Marks Entered" else "Marks Updated",
                "summary" to "${student.name} (Roll: ${student.rollNumber}): ${finalResult.obtainedMarks}/${finalResult.totalMarks} (${finalResult.resultState})",
                "previousState" to (existingResult?.resultState ?: "None"),
                "newState" to finalResult.resultState,
                "actorUid" to uid,
                "actorEmail" to email,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )

        batch.commit().await()
        logActivity(
            "Exam",
            if (summary.isComplete) "Result Calculated & Card Generated" else "Incomplete Marks Saved",
            "${finalResult.studentName} - ${finalResult.examName} (${finalResult.obtainedMarks}/${finalResult.totalMarks}, ${finalResult.passFailStatus})"
        )
        finalResult
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "results")
    }

    suspend fun saveResult(result: ExamResult, gradingConfig: GradingConfig = GradingConfig()): Result<String> = runCatching {
        val uid = requireUserId()
        val email = currentEmail()
        val id = result.id.ifBlank { "${result.examId}_${result.studentId}" }
        val summary = ResultCalculationEngine.calculateFromSubjectMarks(result.subjectMarks, gradingConfig)

        val effectivePublish = if (!summary.isComplete) false else result.isPublished
        val finalResult = result.copy(
            id = id,
            subjectMarks = summary.subjectMarks,
            totalMarks = summary.totalMarks,
            obtainedMarks = summary.obtainedMarks,
            percentage = summary.percentage,
            grade = summary.grade,
            urduDivision = summary.urduDivision,
            passFailStatus = summary.passFailStatus,
            resultState = summary.resultState,
            missingSubjectsCount = summary.missingSubjectsCount,
            cardStatus = if (summary.isComplete) "Generated" else "Pending",
            cardId = if (summary.isComplete) id else "",
            isPublished = effectivePublish,
        )

        val batch = db.batch()
        val resRef = db.collection("results").document(id)
        val resSnap = resRef.get().await()
        batch.set(
            resRef,
            buildExamResultMap(finalResult, existingCreatedAt = finalResult.createdAt ?: resSnap.getTimestamp("createdAt"))
        )

        val rollKey = ResultCalculator.publicRollKey(finalResult.rollNumber)
        val legacyKey = ResultCalculator.publicResultKey(finalResult.examId, finalResult.rollNumber)
        if (summary.isComplete) {
            val cardRef = db.collection("generated_result_cards").document(id)
            val cardSnap = cardRef.get().await()
            batch.set(cardRef, buildGeneratedCardPayload(finalResult, isNew = !cardSnap.exists(), existingCreatedAt = cardSnap.getTimestamp("createdAt")))

            val pubMap = buildPublicResultMap(finalResult)
            batch.set(db.collection("public_results").document(rollKey), pubMap)
            batch.set(db.collection("public_results").document(legacyKey), pubMap)
        } else {
            batch.delete(db.collection("public_results").document(rollKey))
            batch.delete(db.collection("public_results").document(legacyKey))
            batch.delete(db.collection("generated_result_cards").document(id))
        }

        val auditRef = db.collection("result_audit_logs").document(UUID.randomUUID().toString())
        batch.set(
            auditRef,
            mapOf(
                "resultId" to id,
                "examId" to finalResult.examId,
                "studentId" to finalResult.studentId,
                "rollNumber" to finalResult.rollNumber,
                "action" to "Result Recalculated",
                "summary" to "${finalResult.studentName} (${finalResult.rollNumber}): ${finalResult.obtainedMarks}/${finalResult.totalMarks}",
                "previousState" to result.resultState,
                "newState" to finalResult.resultState,
                "actorUid" to uid,
                "actorEmail" to email,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.commit().await()

        logActivity(
            "Exam",
            "Result Saved",
            "${finalResult.studentName} - ${finalResult.examName} (${finalResult.obtainedMarks}/${finalResult.totalMarks}, ${finalResult.grade})"
        )
        id
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "results")
    }

    suspend fun publishOrUnpublishResult(result: ExamResult, publish: Boolean): Result<Unit> = runCatching {
        val uid = requireUserId()
        val email = currentEmail()
        val isIncomplete = result.resultState == "Incomplete" ||
            result.passFailStatus == "Incomplete" ||
            result.missingSubjectsCount > 0 ||
            result.subjectMarks.isEmpty() ||
            result.subjectMarks.any { !it.isEntered }

        if (publish && isIncomplete) {
            throw IllegalStateException(
                "Cannot publish incomplete result for ${result.studentName} (${result.rollNumber}). Complete all subject marks first."
            )
        }

        val updated = result.copy(isPublished = publish, cardStatus = if (!isIncomplete) "Generated" else result.cardStatus, cardId = result.id)
        val batch = db.batch()
        batch.update(
            db.collection("results").document(result.id),
            mapOf("isPublished" to publish, "updatedAt" to FieldValue.serverTimestamp())
        )

        if (!isIncomplete) {
            val cardRef = db.collection("generated_result_cards").document(result.id)
            val cardSnap = cardRef.get().await()
            if (cardSnap.exists()) {
                batch.update(cardRef, mapOf("isPublished" to publish, "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                batch.set(cardRef, buildGeneratedCardPayload(updated, isNew = true))
            }

            val pubMap = buildPublicResultMap(updated)
            batch.set(db.collection("public_results").document(ResultCalculator.publicRollKey(result.rollNumber)), pubMap)
            batch.set(db.collection("public_results").document(ResultCalculator.publicResultKey(result.examId, result.rollNumber)), pubMap)
        }

        batch.set(
            db.collection("result_audit_logs").document(UUID.randomUUID().toString()),
            mapOf(
                "resultId" to result.id,
                "examId" to result.examId,
                "studentId" to result.studentId,
                "rollNumber" to result.rollNumber,
                "action" to if (publish) "Result Published" else "Result Unpublished",
                "summary" to "${if (publish) "Published" else "Unpublished"} ${result.studentName} (Roll: ${result.rollNumber})",
                "previousState" to if (result.isPublished) "Published" else "Unpublished",
                "newState" to if (publish) "Published" else "Unpublished",
                "actorUid" to uid,
                "actorEmail" to email,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.commit().await()
        logActivity(
            "Exam",
            if (publish) "Result Published" else "Result Unpublished",
            "${result.studentName} (Roll: ${result.rollNumber}) • ${result.examName}"
        )
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalStateException) {
            handleFirestoreError(e, OperationType.UPDATE, "results/${result.id}")
        }
    }

    suspend fun bulkGenerateClassCards(
        exam: Examination,
        resultsForExam: List<ExamResult>,
        gradingConfig: GradingConfig,
    ): Result<Pair<Int, Int>> = runCatching {
        val uid = requireUserId()
        val email = currentEmail()
        val batch = db.batch()
        var generatedCount = 0
        var skippedIncomplete = 0

        for (rawResult in resultsForExam) {
            val summary = ResultCalculationEngine.calculateFromSubjectMarks(rawResult.subjectMarks, gradingConfig)
            if (!summary.isComplete) {
                skippedIncomplete++
                continue
            }
            generatedCount++
            val updated = rawResult.copy(
                subjectMarks = summary.subjectMarks,
                totalMarks = summary.totalMarks,
                obtainedMarks = summary.obtainedMarks,
                percentage = summary.percentage,
                grade = summary.grade,
                urduDivision = summary.urduDivision,
                passFailStatus = summary.passFailStatus,
                resultState = "Finalized",
                missingSubjectsCount = 0,
                cardStatus = "Generated",
                cardId = rawResult.id,
            )
            batch.set(
                db.collection("results").document(rawResult.id),
                buildExamResultMap(updated, existingCreatedAt = rawResult.createdAt)
            )
            val cardRef = db.collection("generated_result_cards").document(rawResult.id)
            val cardSnap = cardRef.get().await()
            batch.set(
                cardRef,
                buildGeneratedCardPayload(updated, isNew = !cardSnap.exists(), existingCreatedAt = cardSnap.getTimestamp("createdAt"))
            )
            val pubMap = buildPublicResultMap(updated)
            batch.set(db.collection("public_results").document(ResultCalculator.publicRollKey(updated.rollNumber)), pubMap)
            batch.set(db.collection("public_results").document(ResultCalculator.publicResultKey(updated.examId, updated.rollNumber)), pubMap)
        }

        if (generatedCount > 0) {
            batch.set(
                db.collection("result_audit_logs").document(UUID.randomUUID().toString()),
                mapOf(
                    "resultId" to exam.id,
                    "examId" to exam.id,
                    "studentId" to "bulk_${exam.classId}",
                    "rollNumber" to "CLASS",
                    "action" to "Bulk Cards Generated",
                    "summary" to "Generated $generatedCount official Urdu result cards for ${exam.className} ($skippedIncomplete incomplete skipped)",
                    "previousState" to "Pending",
                    "newState" to "Generated",
                    "actorUid" to uid,
                    "actorEmail" to email,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
        }
        logActivity(
            "Exam",
            "Bulk Result Cards Generated",
            "${exam.name} (${exam.className}): $generatedCount cards generated, $skippedIncomplete incomplete skipped"
        )
        generatedCount to skippedIncomplete
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "generated_result_cards")
    }

    private fun buildSubjectListPayload(subjectMarks: List<SubjectMark>): List<Map<String, Any>> =
        subjectMarks.map {
            mapOf(
                "subjectId" to it.subjectId,
                "subjectName" to it.subjectName,
                "urduName" to it.urduName.ifBlank { it.subjectName },
                "obtainedMarks" to it.obtainedMarks,
                "totalMarks" to it.totalMarks,
                "passingMarks" to it.passingMarks,
                "percentage" to it.percentage,
                "isEntered" to it.isEntered,
            )
        }

    private fun buildExamResultMap(
        finalResult: ExamResult,
        existingCreatedAt: com.google.firebase.Timestamp? = null,
    ): MutableMap<String, Any> = mutableMapOf<String, Any>(
        "examId" to finalResult.examId,
        "examName" to finalResult.examName,
        "sessionId" to finalResult.sessionId,
        "sessionName" to finalResult.sessionName,
        "academicYear" to finalResult.academicYear,
        "studentId" to finalResult.studentId,
        "studentUid" to finalResult.studentUid,
        "studentName" to finalResult.studentName,
        "fatherName" to finalResult.fatherName,
        "rollNumber" to finalResult.rollNumber,
        "classId" to finalResult.classId,
        "className" to finalResult.className,
        "district" to finalResult.district,
        "subjectMarks" to buildSubjectListPayload(finalResult.subjectMarks),
        "totalMarks" to finalResult.totalMarks,
        "obtainedMarks" to finalResult.obtainedMarks,
        "percentage" to finalResult.percentage,
        "grade" to finalResult.grade,
        "urduDivision" to finalResult.urduDivision,
        "passFailStatus" to finalResult.passFailStatus,
        "resultState" to finalResult.resultState,
        "missingSubjectsCount" to finalResult.missingSubjectsCount,
        "cardStatus" to finalResult.cardStatus,
        "cardId" to finalResult.cardId,
        "isPublished" to finalResult.isPublished,
        "remarks" to finalResult.remarks,
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun buildGeneratedCardPayload(
        result: ExamResult,
        isNew: Boolean,
        existingCreatedAt: com.google.firebase.Timestamp? = null,
    ): MutableMap<String, Any> = mutableMapOf<String, Any>(
        "resultId" to result.id,
        "examId" to result.examId,
        "examName" to result.examName,
        "sessionId" to result.sessionId,
        "sessionName" to result.sessionName,
        "academicYear" to result.academicYear,
        "studentId" to result.studentId,
        "studentUid" to result.studentUid,
        "studentName" to result.studentName,
        "fatherName" to result.fatherName,
        "rollNumber" to result.rollNumber,
        "classId" to result.classId,
        "className" to result.className,
        "district" to result.district,
        "subjectMarks" to buildSubjectListPayload(result.subjectMarks),
        "totalMarks" to result.totalMarks,
        "obtainedMarks" to result.obtainedMarks,
        "percentage" to result.percentage,
        "grade" to result.grade,
        "urduDivision" to result.urduDivision.ifBlank { "اول" },
        "passFailStatus" to if (result.passFailStatus == "Pass") "Pass" else "Fail",
        "templateId" to "jamiah_urdu_v1",
        "isPublished" to result.isPublished,
        "createdAt" to if (isNew || existingCreatedAt == null) FieldValue.serverTimestamp() else existingCreatedAt,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun buildPublicResultMap(result: ExamResult): Map<String, Any> = mapOf(
        "examId" to result.examId,
        "examName" to result.examName,
        "sessionId" to result.sessionId,
        "sessionName" to result.sessionName,
        "academicYear" to result.academicYear,
        "studentName" to result.studentName,
        "fatherName" to result.fatherName,
        "rollNumber" to result.rollNumber,
        "className" to result.className,
        "district" to result.district,
        "subjectMarks" to buildSubjectListPayload(result.subjectMarks),
        "totalMarks" to result.totalMarks,
        "obtainedMarks" to result.obtainedMarks,
        "percentage" to result.percentage,
        "grade" to result.grade,
        "urduDivision" to result.urduDivision,
        "passFailStatus" to if (result.passFailStatus == "Pass") "Pass" else "Fail",
        "cardId" to result.cardId.ifBlank { result.id },
        "isPublished" to result.isPublished,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    suspend fun deleteResult(result: ExamResult): Result<Unit> = runCatching {
        requireUserId()
        val batch = db.batch()
        batch.delete(db.collection("results").document(result.id))
        batch.delete(db.collection("student_marks").document(result.id))
        batch.delete(db.collection("generated_result_cards").document(result.id))
        batch.delete(db.collection("public_results").document(ResultCalculator.publicRollKey(result.rollNumber)))
        batch.delete(db.collection("public_results").document(ResultCalculator.publicResultKey(result.examId, result.rollNumber)))
        batch.commit().await()
        logActivity("Exam", "Result Deleted", "${result.studentName} - ${result.examName}")
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "results/${result.id}")
    }

    suspend fun deleteExamination(exam: Examination): Result<Unit> = runCatching {
        requireUserId()
        val batch = db.batch()
        batch.delete(db.collection("examinations").document(exam.id))
        batch.delete(db.collection("public_exams").document(exam.id))
        batch.commit().await()
        logActivity("Exam", "Examination Deleted", exam.name)
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "examinations/${exam.id}")
    }

    // --- SETTINGS & ANNOUNCEMENTS ---

    suspend fun saveInstituteSettings(settings: InstituteSettings): Result<Unit> = runCatching {
        requireUserId()
        db.collection("institute_settings").document("portal").set(
            mapOf(
                "instituteName" to settings.instituteName.trim().ifBlank { "Jamiah Muhammadia Badaria" },
                "tagline" to settings.tagline.trim(),
                "address" to settings.address.trim(),
                "phone" to settings.phone.trim(),
                "email" to settings.email.trim(),
                "academicYear" to settings.academicYear.trim().ifBlank { "2026-2027" },
                "isResultPortalOpen" to settings.isResultPortalOpen,
                "portalClosedMessage" to settings.portalClosedMessage.trim(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logActivity(
            "Settings",
            "Institute Settings Updated",
            "Result Portal: ${if (settings.isResultPortalOpen) "OPEN" else "CLOSED"}, Year: ${settings.academicYear}"
        )
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "institute_settings/portal")
    }

    suspend fun saveAnnouncement(announcement: Announcement): Result<String> = runCatching {
        requireUserId()
        val isNew = announcement.id.isBlank()
        val id = if (isNew) UUID.randomUUID().toString() else announcement.id
        val payload = mutableMapOf<String, Any>(
            "title" to announcement.title.trim(),
            "message" to announcement.message.trim(),
            "audience" to announcement.audience,
            "priority" to announcement.priority,
            "postedBy" to (announcement.postedBy.ifBlank { currentEmail() }),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        payload["createdAt"] = if (isNew || announcement.createdAt == null) FieldValue.serverTimestamp() else announcement.createdAt
        db.collection("announcements").document(id).set(payload).await()
        logActivity("Settings", if (isNew) "Announcement Posted" else "Announcement Updated", announcement.title)
        id
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.WRITE, "announcements")
    }

    suspend fun deleteAnnouncement(announcement: Announcement): Result<Unit> = runCatching {
        requireUserId()
        db.collection("announcements").document(announcement.id).delete().await()
        logActivity("Settings", "Announcement Deleted", announcement.title)
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "announcements/${announcement.id}")
    }

    // --- EID SKIN COLLECTION PORTAL (ADMIN-ONLY & SEPARATE FROM MAIN STUDENT PORTAL) ---

    fun observeEidSkinStudents(): Flow<List<EidSkinStudent>> =
        observeCollection("eid_skin_students", { db.collection("eid_skin_students") }) { snap ->
            snap.toObjects(EidSkinStudent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name.lowercase() }
        }

    fun observeEidSkinRecords(): Flow<List<EidSkinRecord>> =
        observeCollection("eid_skin_records", { db.collection("eid_skin_records") }) { snap ->
            snap.toObjects(EidSkinRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }

    suspend fun addRegisteredStudentsToEidPortal(selectedStudents: List<Student>): Result<Int> = runCatching {
        requireUserId()
        require(selectedStudents.isNotEmpty()) { "Select at least one registered student." }

        val existingSnap = db.collection("eid_skin_students").get().await()
        val existingByRegId = existingSnap.documents.mapNotNull { doc ->
            doc.getString("registeredStudentId")?.takeIf { it.isNotBlank() }
        }.toMutableSet()
        val existingIds = existingSnap.documents.map { it.id }.toMutableSet()

        var addedCount = 0
        val chunks = selectedStudents.distinctBy { it.id }.chunked(400)
        for (chunk in chunks) {
            val batch = db.batch()
            var chunkHasWrites = false
            for (stu in chunk) {
                val docId = EidSkinPortalHelper.registeredPortalStudentDocId(stu.id)
                if (existingIds.contains(docId) || existingByRegId.contains(stu.id)) {
                    continue
                }
                existingIds += docId
                existingByRegId += stu.id
                chunkHasWrites = true
                addedCount++
                val payload = mapOf(
                    "sourceType" to "REGISTERED",
                    "registeredStudentId" to stu.id,
                    "name" to stu.name.trim().take(120).ifBlank { "Student" },
                    "rollNumber" to stu.rollNumber.trim().take(64),
                    "className" to stu.className.trim().take(100),
                    "photoBase64" to stu.photoBase64.take(290000),
                    "photoUrl" to stu.photoUrl.take(500),
                    "totalSkins" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(db.collection("eid_skin_students").document(docId), payload)
            }
            if (chunkHasWrites) {
                batch.commit().await()
            }
        }
        if (addedCount > 0) {
            logActivity(
                "Eid Skin Portal",
                "Registered Students Added",
                "Enrolled $addedCount registered student(s) to Eid Skin Collection Portal"
            )
        }
        addedCount
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "eid_skin_students")
        }
    }

    suspend fun saveManualEidSkinStudent(
        existing: EidSkinStudent? = null,
        name: String,
        photoBase64: String,
    ): Result<String> = runCatching {
        requireUserId()
        val cleanName = name.trim()
        require(cleanName.isNotEmpty() && cleanName.length <= 120) {
            "Student name must be between 1 and 120 characters."
        }
        require(photoBase64.length <= 290000) {
            "Selected student photo is too large. Please pick a smaller image."
        }

        val normalizedInput = EidSkinPortalHelper.normalizeName(cleanName)
        val existingSnap = db.collection("eid_skin_students").get().await()
        val duplicateExists = existingSnap.documents.any { doc ->
            doc.id != (existing?.id ?: "") &&
                EidSkinPortalHelper.normalizeName(doc.getString("name").orEmpty()) == normalizedInput
        }
        require(!duplicateExists) {
            "A student named \"$cleanName\" is already enrolled in the Eid Skin Collection Portal."
        }

        val isNew = existing == null || existing.id.isBlank()
        val docId = if (isNew) "man_${UUID.randomUUID()}" else existing!!.id
        val docRef = db.collection("eid_skin_students").document(docId)

        if (isNew) {
            val payload = mapOf(
                "sourceType" to "MANUAL",
                "registeredStudentId" to "",
                "name" to cleanName,
                "rollNumber" to "",
                "className" to "",
                "photoBase64" to photoBase64,
                "photoUrl" to "",
                "totalSkins" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            logActivity("Eid Skin Portal", "Manual Student Added", cleanName)
        } else {
            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "name" to cleanName,
                    "photoBase64" to photoBase64,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val linkedRecords = db.collection("eid_skin_records")
                .whereEqualTo("portalStudentId", docId)
                .get()
                .await()
            linkedRecords.documents.forEach { recDoc ->
                batch.update(
                    recDoc.reference,
                    mapOf(
                        "studentName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            logActivity("Eid Skin Portal", "Student Updated", cleanName)
        }
        docId
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "eid_skin_students")
        }
    }

    suspend fun removeStudentFromEidPortal(portalStudent: EidSkinStudent): Result<Unit> = runCatching {
        requireUserId()
        require(portalStudent.id.isNotBlank()) { "Invalid student reference." }
        val recordsSnap = db.collection("eid_skin_records")
            .whereEqualTo("portalStudentId", portalStudent.id)
            .get()
            .await()

        val recordRefs = recordsSnap.documents.map { it.reference }
        for (chunk in recordRefs.chunked(400)) {
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
        db.collection("eid_skin_students").document(portalStudent.id).delete().await()
        logActivity(
            "Eid Skin Portal",
            "Student Removed From Portal",
            "${portalStudent.name} (${recordsSnap.size()} skin record(s) removed)"
        )
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.DELETE, "eid_skin_students/${portalStudent.id}")
        }
    }

    private suspend fun computeStudentTotalSkinQuantity(
        portalStudentId: String,
        overrideRecordId: String? = null,
        overrideQuantity: Int? = null,
        excludeRecordId: String? = null,
    ): Int {
        val snap = db.collection("eid_skin_records")
            .whereEqualTo("portalStudentId", portalStudentId)
            .get()
            .await()
        var total = 0
        var sawOverride = false
        for (doc in snap.documents) {
            if (doc.id == excludeRecordId) continue
            val qty = if (doc.id == overrideRecordId && overrideQuantity != null) {
                sawOverride = true
                overrideQuantity
            } else {
                val rawQty = doc.getLong("quantity")
                rawQty?.toInt()?.coerceAtLeast(0) ?: 1
            }
            total += qty
        }
        if (!sawOverride && overrideRecordId != null && overrideQuantity != null) {
            total += overrideQuantity
        }
        return total.coerceAtLeast(0)
    }

    suspend fun saveEidSkinRecord(
        portalStudent: EidSkinStudent,
        existingRecord: EidSkinRecord? = null,
        skinName: String,
        photoBase64: String,
        quantity: Int = existingRecord?.effectiveQuantity ?: 1,
        entryDate: String = existingRecord?.entryDate.orEmpty(),
        notes: String = existingRecord?.notes.orEmpty(),
    ): Result<String> = runCatching {
        requireUserId()
        require(portalStudent.id.isNotBlank()) { "Select a student first." }
        val cleanSkinName = skinName.trim()
        require(cleanSkinName.isNotEmpty() && cleanSkinName.length <= 120) {
            "Skin name must be between 1 and 120 characters."
        }
        require(photoBase64.length <= 340000) {
            "Selected skin photo is too large. Please pick a smaller image."
        }
        val safeQty = quantity.coerceIn(0, 100000)
        val cleanDate = entryDate.trim().take(32)
            .ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        val cleanNotes = notes.trim().take(500)

        val isNew = existingRecord == null || existingRecord.id.isBlank()
        val recordId = if (isNew) "skin_${UUID.randomUUID()}" else existingRecord!!.id
        val recordRef = db.collection("eid_skin_records").document(recordId)
        val studentRef = db.collection("eid_skin_students").document(portalStudent.id)

        val newTotalSkins = computeStudentTotalSkinQuantity(
            portalStudentId = portalStudent.id,
            overrideRecordId = recordId,
            overrideQuantity = safeQty,
        )

        val batch = db.batch()
        if (isNew) {
            batch.set(
                recordRef,
                mapOf(
                    "portalStudentId" to portalStudent.id,
                    "studentName" to portalStudent.name.trim().take(120).ifBlank { "Student" },
                    "skinName" to cleanSkinName,
                    "photoBase64" to photoBase64,
                    "quantity" to safeQty,
                    "entryDate" to cleanDate,
                    "notes" to cleanNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        } else {
            batch.update(
                recordRef,
                mapOf(
                    "studentName" to portalStudent.name.trim().take(120).ifBlank { "Student" },
                    "skinName" to cleanSkinName,
                    "photoBase64" to photoBase64,
                    "quantity" to safeQty,
                    "entryDate" to cleanDate,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        batch.update(
            studentRef,
            mapOf(
                "totalSkins" to newTotalSkins,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.commit().await()
        logActivity(
            "Eid Skin Portal",
            if (isNew) "Eid Skin Added" else "Eid Skin Updated",
            "${portalStudent.name} • $cleanSkinName (Qty: $safeQty)"
        )
        recordId
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "eid_skin_records")
        }
    }

    /**
     * Updates a skin record's quantity (clamped to >= 0) and atomically recomputes the student's totalSkins.
     * Returns the previous quantity so callers can offer immediate Undo.
     */
    suspend fun setEidSkinRecordQuantity(
        record: EidSkinRecord,
        newQuantity: Int,
    ): Result<Int> = runCatching {
        requireUserId()
        require(record.id.isNotBlank()) { "Invalid skin record." }
        val prevQty = record.effectiveQuantity
        val clampedQty = newQuantity.coerceIn(0, 100000)
        val recordRef = db.collection("eid_skin_records").document(record.id)
        val newTotalSkins = computeStudentTotalSkinQuantity(
            portalStudentId = record.portalStudentId,
            overrideRecordId = record.id,
            overrideQuantity = clampedQty,
        )
        val batch = db.batch()
        batch.update(
            recordRef,
            mapOf(
                "quantity" to clampedQty,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        if (record.portalStudentId.isNotBlank()) {
            val studentRef = db.collection("eid_skin_students").document(record.portalStudentId)
            if (studentRef.get().await().exists()) {
                batch.update(
                    studentRef,
                    mapOf(
                        "totalSkins" to newTotalSkins,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
        }
        batch.commit().await()
        prevQty
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.UPDATE, "eid_skin_records/${record.id}")
        }
    }

    suspend fun deleteEidSkinRecord(record: EidSkinRecord): Result<Unit> = runCatching {
        requireUserId()
        require(record.id.isNotBlank()) { "Invalid skin record." }
        val remainingTotal = computeStudentTotalSkinQuantity(
            portalStudentId = record.portalStudentId,
            excludeRecordId = record.id,
        )

        val batch = db.batch()
        batch.delete(db.collection("eid_skin_records").document(record.id))
        if (record.portalStudentId.isNotBlank()) {
            val studentRef = db.collection("eid_skin_students").document(record.portalStudentId)
            if (studentRef.get().await().exists()) {
                batch.update(
                    studentRef,
                    mapOf(
                        "totalSkins" to remainingTotal,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
        }
        batch.commit().await()
        logActivity(
            "Eid Skin Portal",
            "Eid Skin Deleted",
            "${record.studentName} • ${record.skinName}"
        )
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.DELETE, "eid_skin_records/${record.id}")
        }
    }

    // --- STUDENT DOCUMENT MANAGEMENT SYSTEM ---

    private fun DocumentSnapshot.toDocumentCategory(): DocumentCategory = DocumentCategory(
        id = id,
        name = getString("name").orEmpty(),
        urduLabel = getString("urduLabel").orEmpty(),
        isBuiltIn = getBoolean("isBuiltIn") ?: false,
        sortOrder = getLong("sortOrder")?.toInt() ?: 100,
        createdAt = getTimestamp("createdAt"),
        updatedAt = getTimestamp("updatedAt"),
    )

    private fun DocumentSnapshot.toStudentDocument(): StudentDocument {
        val rawHistory = get("versionHistory") as? List<*>
        val history = rawHistory?.mapNotNull { (it as? Map<*, *>)?.let(DocumentVersionEntry::fromMap) }.orEmpty()
        return StudentDocument(
            id = id,
            studentId = getString("studentId").orEmpty(),
            studentUid = getString("studentUid").orEmpty(),
            studentName = getString("studentName").orEmpty(),
            rollNumber = getString("rollNumber").orEmpty(),
            classId = getString("classId").orEmpty(),
            className = getString("className").orEmpty(),
            academicSession = getString("academicSession").orEmpty(),
            categoryId = getString("categoryId").orEmpty(),
            categoryName = getString("categoryName").orEmpty(),
            fileName = getString("fileName").orEmpty(),
            mimeType = getString("mimeType").orEmpty(),
            fileSizeBytes = getLong("fileSizeBytes") ?: 0L,
            storageMode = getString("storageMode") ?: StudentDocument.STORAGE_INLINE,
            googleDriveFileId = getString("googleDriveFileId").orEmpty(),
            downloadUrl = getString("downloadUrl").orEmpty(),
            storagePath = getString("storagePath").orEmpty(),
            inlineDataBase64 = getString("inlineDataBase64").orEmpty(),
            chunkCount = getLong("chunkCount")?.toInt() ?: 0,
            status = DocumentVerificationStatus.fromStorage(getString("status")),
            notes = getString("notes").orEmpty(),
            rejectionReason = getString("rejectionReason").orEmpty(),
            allowStudentAccess = getBoolean("allowStudentAccess") ?: false,
            uploadedBy = getString("uploadedBy").orEmpty(),
            reviewedBy = getString("reviewedBy").orEmpty(),
            folderId = getString("folderId").orEmpty(),
            folderName = getString("folderName").orEmpty(),
            migratedFromLegacy = getBoolean("migratedFromLegacy") ?: false,
            createdAt = getTimestamp("createdAt"),
            updatedAt = getTimestamp("updatedAt"),
            reviewedAt = getTimestamp("reviewedAt"),
            versionHistory = history,
        )
    }

    private fun formatStorageError(e: Throwable, action: String): IllegalStateException {
        val storageEx = generateSequence(e) { it.cause }.filterIsInstance<StorageException>().firstOrNull()
        val msg = when (storageEx?.errorCode) {
            StorageException.ERROR_NOT_AUTHENTICATED ->
                "Please sign in with your administrator Google account before $action."
            StorageException.ERROR_NOT_AUTHORIZED ->
                "Storage permission denied. Deploy storage.rules to Firebase Storage and ensure you are signed in as admin."
            StorageException.ERROR_BUCKET_NOT_FOUND, StorageException.ERROR_PROJECT_NOT_FOUND ->
                "Firebase Storage bucket is not initialized yet for this project (${storageEx.errorCode}). Enable Storage in Firebase Console."
            StorageException.ERROR_OBJECT_NOT_FOUND ->
                "Document file was not found in Firebase Storage."
            StorageException.ERROR_RETRY_LIMIT_EXCEEDED ->
                "Network timeout during $action. Please check your internet connection and retry."
            StorageException.ERROR_CANCELED ->
                "Document transfer was cancelled."
            else -> e.localizedMessage ?: "Cloud Storage $action failed."
        }
        return IllegalStateException(msg, e)
    }

    fun observeDocumentCategories(): Flow<List<DocumentCategory>> =
        db.collection("document_categories")
            .snapshots()
            .map { snap ->
                StudentDocumentDefaults.mergeCategories(snap.documents.map { it.toDocumentCategory() })
            }

    suspend fun saveDocumentCategory(
        name: String,
        urduLabel: String = "",
        sortOrder: Int = 50,
    ): Result<DocumentCategory> = runCatching {
        requireUserId()
        val cleanName = name.trim().take(100)
        require(cleanName.isNotBlank()) { "Category name is required." }
        val catId = StudentDocumentDefaults.slugifyCategoryId(cleanName)
        val ref = db.collection("document_categories").document(catId)
        val existing = ref.get().await()
        val data = hashMapOf<String, Any>(
            "name" to cleanName,
            "urduLabel" to urduLabel.trim().take(120),
            "isBuiltIn" to false,
            "sortOrder" to sortOrder,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!existing.exists()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        logActivity("Documents", "Category Saved", "Saved custom document category '$cleanName'")
        DocumentCategory(id = catId, name = cleanName, urduLabel = urduLabel.trim(), isBuiltIn = false, sortOrder = sortOrder)
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "document_categories")
        }
    }

    suspend fun deleteDocumentCategory(categoryId: String): Result<Unit> = runCatching {
        requireUserId()
        require(categoryId.isNotBlank()) { "Invalid category." }
        db.collection("document_categories").document(categoryId).delete().await()
        logActivity("Documents", "Category Deleted", "Deleted custom category $categoryId")
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.DELETE, "document_categories/$categoryId")
        }
    }

    fun observeDocumentSettings(): Flow<DocumentSettings> =
        db.collection("institute_settings").document("documents")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    DocumentSettings()
                } else {
                    val raw = snap.get("mandatoryCategoryIds") as? List<*>
                    val ids = raw?.mapNotNull { it as? String }?.filter { it.isNotBlank() }
                        ?: StudentDocumentDefaults.DEFAULT_MANDATORY_CATEGORY_IDS
                    DocumentSettings(
                        mandatoryCategoryIds = ids,
                        updatedAt = snap.getTimestamp("updatedAt"),
                        updatedBy = snap.getString("updatedBy").orEmpty(),
                    )
                }
            }

    suspend fun saveDocumentSettings(mandatoryCategoryIds: List<String>): Result<Unit> = runCatching {
        requireUserId()
        val clean = mandatoryCategoryIds.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(40)
        db.collection("institute_settings").document("documents").set(
            mapOf(
                "mandatoryCategoryIds" to clean,
                "updatedBy" to currentEmail().take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logActivity("Documents", "Checklist Updated", "Updated mandatory documents (${clean.size} required)")
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "institute_settings/documents")
        }
    }

    fun observeAllStudentDocuments(): Flow<List<StudentDocument>> =
        db.collection("student_documents")
            .snapshots()
            .map { snap ->
                snap.documents.map { it.toStudentDocument() }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    fun observeStudentOwnDocuments(studentUid: String, studentId: String = ""): Flow<List<StudentDocument>> =
        observeMergedStudentCollection(
            path = "student_documents",
            studentId = studentId,
            buildUidQuery = {
                db.collection("student_documents")
                    .whereEqualTo("studentUid", studentUid)
                    .whereEqualTo("allowStudentAccess", true)
            },
            buildStudentIdQuery = {
                db.collection("student_documents")
                    .whereEqualTo("studentId", studentId.trim())
                    .whereEqualTo("allowStudentAccess", true)
            },
            mapper = { snap -> snap.documents.map { it.toStudentDocument() } },
            idSelector = { it.id },
            sortResults = { list -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L } },
        )

    suspend fun uploadOrReplaceStudentDocument(
        student: Student,
        category: DocumentCategory,
        academicSession: String,
        prepared: PreparedDocumentUpload,
        notes: String,
        allowStudentAccess: Boolean,
        replacingDoc: StudentDocument? = null,
        onProgress: (bytesTransferred: Long, totalBytes: Long, phase: String) -> Unit = { _, _, _ -> },
    ): Result<String> = runCatching {
        requireUserId()
        require(student.id.isNotBlank()) { "Valid student record is required." }
        require(prepared.rawBytes.isNotEmpty()) { "Selected file is empty." }
        require(prepared.rawBytes.size.toLong() <= StudentDocument.MAX_FILE_BYTES) {
            "File exceeds ${StudentDocumentDefaults.formatFileSize(StudentDocument.MAX_FILE_BYTES)} JMB Document Vault limit."
        }

        val isReplace = replacingDoc != null && replacingDoc.id.isNotBlank()
        val shortSuffix = UUID.randomUUID().toString().take(6)
        val docId = if (isReplace) replacingDoc!!.id
        else "doc_${student.id.take(36)}_${category.id.take(28)}_${System.currentTimeMillis()}_$shortSuffix"

        val docRef = db.collection("student_documents").document(docId)
        val actorEmail = currentEmail().take(200)
        val safeName = StudentDocumentFileHelper.sanitizeFileName(prepared.fileName).take(120)
        val resolvedStoragePath = "jmb_vault/student_documents/${student.id}/${category.id}/$docId/$safeName"
        val resolvedVaultUrl = "jmb://vault/student_documents/${student.id}/$docId"

        onProgress(0L, prepared.fileSizeBytes, "Encoding document for JMB Document Vault...")
        val (resolvedStorageMode, resolvedInlineBase64, resolvedChunks) =
            if (
                (prepared.storageMode == StudentDocument.STORAGE_INLINE && prepared.inlineDataBase64.isNotBlank()) ||
                (prepared.storageMode == StudentDocument.STORAGE_CHUNKED && prepared.chunks.isNotEmpty())
            ) {
                Triple(prepared.storageMode, prepared.inlineDataBase64, prepared.chunks)
            } else {
                StudentDocumentFileHelper.encodeForJmbVault(prepared.rawBytes)
            }

        val nextHistory = if (isReplace) {
            val prev = replacingDoc!!
            val entry = DocumentVersionEntry(
                fileName = prev.fileName,
                mimeType = prev.mimeType,
                fileSizeBytes = prev.fileSizeBytes,
                uploadedAtMillis = prev.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                uploadedBy = prev.uploadedBy,
                status = prev.status.storageValue,
                notes = prev.notes,
                downloadUrl = prev.downloadUrl,
                storagePath = prev.storagePath,
            )
            (listOf(entry) + prev.versionHistory).take(15)
        } else emptyList()

        val payload = hashMapOf<String, Any?>(
            "studentId" to student.id,
            "studentUid" to student.studentUid,
            "studentName" to student.name.trim().take(120),
            "rollNumber" to student.rollNumber.trim().take(64),
            "classId" to student.classId.trim().take(128),
            "className" to student.className.trim().take(100),
            "academicSession" to academicSession.trim().take(40).ifBlank { "2026-2027" },
            "categoryId" to category.id.take(80),
            "categoryName" to category.name.trim().take(100),
            "fileName" to prepared.fileName.trim().take(180),
            "mimeType" to prepared.mimeType,
            "fileSizeBytes" to prepared.fileSizeBytes,
            "storageMode" to resolvedStorageMode,
            "googleDriveFileId" to "",
            "downloadUrl" to resolvedVaultUrl.take(1500),
            "storagePath" to resolvedStoragePath.take(400),
            "inlineDataBase64" to resolvedInlineBase64,
            "chunkCount" to resolvedChunks.size,
            "status" to DocumentVerificationStatus.UPLOADED.storageValue,
            "notes" to notes.trim().take(500),
            "rejectionReason" to "",
            "allowStudentAccess" to allowStudentAccess,
            "uploadedBy" to actorEmail,
            "reviewedBy" to "",
            "reviewedAt" to null,
            "folderId" to (replacingDoc?.folderId.orEmpty()),
            "folderName" to (replacingDoc?.folderName.orEmpty()),
            "migratedFromLegacy" to false,
            "versionHistory" to nextHistory.map { it.toMap() },
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        val chunksCol = docRef.collection("chunks")
        val existingDocExists = isReplace && runCatching { docRef.get().await().exists() }.getOrDefault(false)
        val oldChunksSnap = if (isReplace) runCatching { chunksCol.get().await() }.getOrNull() else null
        val writtenChunkIds = mutableListOf<String>()

        try {
            if (resolvedStorageMode == StudentDocument.STORAGE_CHUNKED) {
                val totalChunks = resolvedChunks.size.coerceAtLeast(1)
                resolvedChunks.forEachIndexed { idx, chunkData ->
                    val chunkId = "chunk_$idx"
                    chunksCol.document(chunkId).set(
                        mapOf(
                            "index" to idx,
                            "data" to chunkData,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    writtenChunkIds.add(chunkId)
                    val transferred = ((prepared.fileSizeBytes * (idx + 1).toLong()) / totalChunks.toLong())
                        .coerceAtMost((prepared.fileSizeBytes * 88L) / 100L)
                    onProgress(
                        transferred,
                        prepared.fileSizeBytes,
                        "Storing file chunk ${idx + 1}/$totalChunks in JMB Storage..."
                    )
                }
            } else {
                onProgress(
                    (prepared.fileSizeBytes * 70L) / 100L,
                    prepared.fileSizeBytes,
                    "Storing document payload in JMB Storage..."
                )
            }

            // Clean up any stale chunks (e.g. previous version had more chunks or switched from chunked -> inline)
            val staleChunks = oldChunksSnap?.documents
                ?.filter { it.id !in writtenChunkIds }
                .orEmpty()

            if (!existingDocExists) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                if (staleChunks.isEmpty()) {
                    docRef.set(payload).await()
                } else {
                    val batch = db.batch()
                    staleChunks.forEach { batch.delete(it.reference) }
                    batch.set(docRef, payload)
                    batch.commit().await()
                }
            } else {
                val batch = db.batch()
                staleChunks.forEach { batch.delete(it.reference) }
                batch.update(docRef, payload)
                batch.commit().await()
            }

            // Mandatory Storage Integrity Verification BEFORE reporting success
            onProgress(
                (prepared.fileSizeBytes * 92L) / 100L,
                prepared.fileSizeBytes,
                "Verifying stored document in JMB Storage..."
            )
            val verifiedDocSnap = runCatching { docRef.get(com.google.firebase.firestore.Source.SERVER).await() }
                .getOrElse { docRef.get().await() }
            require(verifiedDocSnap.exists()) {
                "Verification failed: document record was not saved to JMB Storage."
            }
            require(verifiedDocSnap.getString("storageMode") == resolvedStorageMode) {
                "Verification failed: stored document mode mismatch."
            }

            val verifiedBase64 = if (resolvedStorageMode == StudentDocument.STORAGE_CHUNKED) {
                val verifiedChunksSnap = runCatching {
                    chunksCol.get(com.google.firebase.firestore.Source.SERVER).await()
                }.getOrElse { chunksCol.get().await() }
                require(verifiedChunksSnap.size() == resolvedChunks.size) {
                    "Verification failed: expected ${resolvedChunks.size} stored chunk(s), found ${verifiedChunksSnap.size()}."
                }
                verifiedChunksSnap.documents
                    .sortedBy { it.getLong("index") ?: 0L }
                    .joinToString("") { it.getString("data").orEmpty() }
            } else {
                verifiedDocSnap.getString("inlineDataBase64").orEmpty()
            }
            require(verifiedBase64.isNotBlank()) {
                "Verification failed: stored JMB Storage payload is empty."
            }
            val verifiedDecoded = android.util.Base64.decode(verifiedBase64, android.util.Base64.NO_WRAP)
            require(verifiedDecoded.size == prepared.rawBytes.size) {
                "Verification failed: stored byte count (${verifiedDecoded.size}) does not match file size (${prepared.rawBytes.size})."
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (uploadErr: Exception) {
            if (!existingDocExists) {
                runCatching {
                    writtenChunkIds.forEach { cid -> chunksCol.document(cid).delete().await() }
                    docRef.delete().await()
                }
            }
            throw uploadErr
        }

        onProgress(prepared.fileSizeBytes, prepared.fileSizeBytes, "Verified & saved in JMB Document Vault")

        runCatching {
            db.collection("document_audit_logs").add(
                mapOf(
                    "documentId" to docId,
                    "fileName" to prepared.fileName.trim().take(200),
                    "studentId" to student.id,
                    "studentName" to student.name.trim().take(140),
                    "action" to "UPLOAD",
                    "actorEmail" to actorEmail,
                    "actorRole" to "admin",
                    "details" to "${if (isReplace) "Replaced" else "Uploaded"} in ${category.name} via JMB Storage (${StudentDocumentDefaults.formatFileSize(prepared.fileSizeBytes)})",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

        logActivity(
            "Documents",
            if (isReplace) "Document Replaced" else "Document Uploaded",
            "${student.name} (${student.rollNumber}) • ${category.name} • ${prepared.fileName}"
        )
        docId
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "student_documents")
        }
    }

    suspend fun loadStudentDocumentBytes(doc: StudentDocument): Result<ByteArray> = runCatching {
        require(doc.id.isNotBlank()) { "Document reference ID is missing." }

        // 1. Primary path: JMB Native Storage (inline_base64 or chunked_base64 in Firestore)
        if (doc.isJmbVaultBacked || doc.inlineDataBase64.isNotBlank() || doc.chunkCount > 0) {
            var base64 = ""
            if (doc.storageMode == StudentDocument.STORAGE_CHUNKED || doc.chunkCount > 0) {
                val snap = db.collection("student_documents")
                    .document(doc.id)
                    .collection("chunks")
                    .get()
                    .await()
                base64 = snap.documents
                    .sortedBy { (it.getLong("index") ?: 0L) }
                    .joinToString("") { it.getString("data").orEmpty() }
            }
            if (base64.isBlank()) {
                base64 = doc.inlineDataBase64
            }
            // Refresh from document snapshot in case local UI snapshot is stale
            if (base64.isBlank()) {
                val freshDoc = db.collection("student_documents").document(doc.id).get().await()
                val freshInline = freshDoc.getString("inlineDataBase64").orEmpty()
                if (freshInline.isNotBlank()) {
                    base64 = freshInline
                } else {
                    val freshChunks = db.collection("student_documents")
                        .document(doc.id)
                        .collection("chunks")
                        .get()
                        .await()
                    base64 = freshChunks.documents
                        .sortedBy { (it.getLong("index") ?: 0L) }
                        .joinToString("") { it.getString("data").orEmpty() }
                }
            }
            require(base64.isNotBlank()) {
                "Stored file data in JMB Document Vault is missing or empty for '${doc.fileName}'."
            }
            val decoded = android.util.Base64.decode(base64, android.util.Base64.NO_WRAP)
            require(decoded.isNotEmpty()) { "Decoded document content is empty." }
            return@runCatching decoded
        }

        // 2. Legacy Google Drive compatibility fallback for historical un-migrated docs
        if (doc.isGoogleDriveBacked) {
            val fileId = doc.googleDriveFileId.ifBlank { doc.storagePath }
            val bytes = GoogleDriveStorageHelper.downloadFileFromDrive(fileId).getOrThrow()
            require(bytes.isNotEmpty()) { "Downloaded Google Drive document is empty." }
            return@runCatching bytes
        }

        // 3. Legacy HTTPS downloadUrl fallback for any archival pre-existing records
        if (doc.downloadUrl.startsWith("http", ignoreCase = true)) {
            val bytes = downloadBytesFromHttpsUrl(doc.downloadUrl)
            require(bytes.isNotEmpty()) { "Downloaded document is empty." }
            return@runCatching bytes
        }

        throw IllegalStateException("Document payload is unavailable in JMB Document Vault for '${doc.fileName}'.")
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.GET, "student_documents/${doc.id}")
        }
    }

    suspend fun reviewStudentDocument(
        doc: StudentDocument,
        newStatus: DocumentVerificationStatus,
        notes: String,
        rejectionReason: String,
        allowStudentAccess: Boolean,
    ): Result<Unit> = runCatching {
        requireUserId()
        require(doc.id.isNotBlank()) { "Invalid document." }
        db.collection("student_documents").document(doc.id).update(
            mapOf(
                "status" to newStatus.storageValue,
                "notes" to notes.trim().take(500),
                "rejectionReason" to if (newStatus == DocumentVerificationStatus.REJECTED) rejectionReason.trim().take(500) else "",
                "allowStudentAccess" to allowStudentAccess,
                "reviewedBy" to currentEmail().take(200),
                "reviewedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()

        logActivity(
            "Documents",
            "Document ${newStatus.label}",
            "${doc.studentName} (${doc.rollNumber}) • ${doc.categoryName}"
        )
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.UPDATE, "student_documents/${doc.id}")
        }
    }

    suspend fun deleteStudentDocument(doc: StudentDocument): Result<Unit> = runCatching {
        requireUserId()
        require(doc.id.isNotBlank()) { "Invalid document." }
        val docRef = db.collection("student_documents").document(doc.id)
        val chunks = docRef.collection("chunks").get().await()
        val chunkRefs = chunks.documents.map { it.reference }
        if (chunkRefs.isNotEmpty()) {
            chunkRefs.chunked(350).forEach { slice ->
                val batch = db.batch()
                slice.forEach { batch.delete(it) }
                batch.commit().await()
            }
        }
        docRef.delete().await()

        runCatching {
            db.collection("document_audit_logs").add(
                mapOf(
                    "documentId" to doc.id,
                    "fileName" to doc.fileName.trim().take(200),
                    "studentId" to doc.studentId,
                    "studentName" to doc.studentName.trim().take(140),
                    "action" to "DELETE",
                    "actorEmail" to currentEmail().take(200),
                    "actorRole" to "admin",
                    "details" to "Deleted ${doc.categoryName} (${doc.fileName}) from JMB Document Vault",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

        logActivity(
            "Documents",
            "Document Deleted",
            "${doc.studentName} (${doc.rollNumber}) • ${doc.categoryName} • ${doc.fileName}"
        )
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.DELETE, "student_documents/${doc.id}")
        }
    }

    // --- URDU DATE SHEET GENERATOR ---

    private fun DocumentSnapshot.toUrduDateSheet(): UrduDateSheet {
        val rawEntries = get("entries") as? List<*>
        val entries = rawEntries?.mapNotNull { (it as? Map<*, *>)?.let(DateSheetEntry::fromMap) }.orEmpty()
        return UrduDateSheet(
            id = id,
            jamiahNameUrdu = getString("jamiahNameUrdu").orEmpty().ifBlank { "جامعہ محمدیہ بدریہ" },
            examType = ExamTypeUrdu.fromStorage(getString("examType")),
            examTitleUrdu = getString("examTitleUrdu").orEmpty(),
            academicSession = getString("academicSession").orEmpty(),
            classId = getString("classId").orEmpty(),
            className = getString("className").orEmpty(),
            section = getString("section").orEmpty(),
            entries = entries,
            instructionsUrdu = getString("instructionsUrdu").orEmpty().ifBlank { DateSheetHelpers.DEFAULT_INSTRUCTIONS_URDU },
            issueDateIso = getString("issueDateIso").orEmpty(),
            authorizedSignatureTitle = getString("authorizedSignatureTitle").orEmpty().ifBlank { "ناظم امتحانات / مہتمم جامعہ" },
            includePrincipalSignature = getBoolean("includePrincipalSignature") ?: true,
            updatedBy = getString("updatedBy").orEmpty(),
            createdAt = getTimestamp("createdAt"),
            updatedAt = getTimestamp("updatedAt"),
        )
    }

    fun observeUrduDateSheets(): Flow<List<UrduDateSheet>> =
        db.collection("date_sheets")
            .snapshots()
            .map { snap ->
                snap.documents.map { it.toUrduDateSheet() }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    suspend fun saveUrduDateSheet(sheet: UrduDateSheet): Result<UrduDateSheet> = runCatching {
        requireUserId()
        val sheetId = sheet.id.ifBlank {
            DateSheetHelpers.deterministicSheetId(
                academicSession = sheet.academicSession,
                examType = sheet.examType,
                className = sheet.className,
                section = sheet.section,
            )
        }
        val ref = db.collection("date_sheets").document(sheetId)
        val existing = ref.get().await()
        val normalizedEntries = sheet.entries.map { entry ->
            entry.copy(
                id = entry.id.ifBlank { UUID.randomUUID().toString().take(8) },
                urduDayName = DateSheetHelpers.computeUrduDayName(entry.dateIso).ifBlank { entry.urduDayName },
            )
        }
        val payload = hashMapOf<String, Any>(
            "jamiahNameUrdu" to sheet.jamiahNameUrdu.trim().ifBlank { "جامعہ محمدیہ بدریہ" }.take(140),
            "examType" to sheet.examType.storageValue,
            "examTitleUrdu" to sheet.examTitleUrdu.trim().ifBlank { sheet.examType.urduLabel }.take(140),
            "academicSession" to sheet.academicSession.trim().take(40),
            "classId" to sheet.classId.trim().take(128),
            "className" to sheet.className.trim().take(100),
            "section" to sheet.section.trim().take(40),
            "entries" to normalizedEntries.take(30).map { it.toMap() },
            "instructionsUrdu" to sheet.instructionsUrdu.trim().take(2000),
            "issueDateIso" to sheet.issueDateIso.trim().take(20),
            "authorizedSignatureTitle" to sheet.authorizedSignatureTitle.trim().take(120),
            "includePrincipalSignature" to sheet.includePrincipalSignature,
            "updatedBy" to currentEmail().take(200),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            ref.update(payload).await()
        }
        logActivity(
            "Examinations",
            "Urdu Date Sheet Saved",
            "${sheet.examType.urduLabel} • ${sheet.className} (${sheet.academicSession})"
        )
        sheet.copy(id = sheetId, entries = normalizedEntries)
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "date_sheets")
        }
    }

    suspend fun deleteUrduDateSheet(sheet: UrduDateSheet): Result<Unit> = runCatching {
        requireUserId()
        require(sheet.id.isNotBlank()) { "Invalid date sheet." }
        db.collection("date_sheets").document(sheet.id).delete().await()
        logActivity("Examinations", "Date Sheet Deleted", "${sheet.className} • ${sheet.academicSession}")
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.DELETE, "date_sheets/${sheet.id}")
        }
    }

    // --- HOMEWORK, BEHAVIOUR & CLEANLINESS TRACKING ---

    fun observeHomeworkRecords(assignedClassIds: List<String> = emptyList()): Flow<List<DailyHomeworkRecord>> =
        db.collection("homework_records")
            .snapshots()
            .map { snap ->
                val all = snap.documents.map { doc ->
                    val legacyDone = doc.getBoolean("isCompleted") ?: false
                    val status = HomeworkStatus.fromStorage(doc.getString("status"), legacyDone)
                    DailyHomeworkRecord(
                        id = doc.id,
                        studentId = doc.getString("studentId").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        rollNumber = doc.getString("rollNumber").orEmpty(),
                        classId = doc.getString("classId").orEmpty(),
                        className = doc.getString("className").orEmpty(),
                        subjectName = doc.getString("subjectName").orEmpty(),
                        assignmentId = doc.getString("assignmentId").orEmpty(),
                        dateIso = doc.getString("dateIso").orEmpty(),
                        status = status,
                        isCompleted = status == HomeworkStatus.COMPLETE,
                        teacherNotes = doc.getString("teacherNotes").orEmpty(),
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt"),
                    )
                }
                val filtered = if (assignedClassIds.isEmpty()) all else all.filter { it.classId in assignedClassIds }
                filtered.sortedByDescending { it.dateIso }
            }

    fun observeStudentHomeworkRecords(studentUid: String, studentId: String): Flow<List<DailyHomeworkRecord>> {
        if (studentId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("homework_records")
            .whereEqualTo("studentId", studentId)
            .snapshots()
            .map { snap ->
                snap.documents.map { doc ->
                    val legacyDone = doc.getBoolean("isCompleted") ?: false
                    val status = HomeworkStatus.fromStorage(doc.getString("status"), legacyDone)
                    DailyHomeworkRecord(
                        id = doc.id,
                        studentId = doc.getString("studentId").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        rollNumber = doc.getString("rollNumber").orEmpty(),
                        classId = doc.getString("classId").orEmpty(),
                        className = doc.getString("className").orEmpty(),
                        subjectName = doc.getString("subjectName").orEmpty(),
                        assignmentId = doc.getString("assignmentId").orEmpty(),
                        dateIso = doc.getString("dateIso").orEmpty(),
                        status = status,
                        isCompleted = status == HomeworkStatus.COMPLETE,
                        teacherNotes = doc.getString("teacherNotes").orEmpty(),
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt"),
                    )
                }.sortedByDescending { it.dateIso }
            }
    }

    fun observeStudentBehaviourRecords(studentUid: String, studentId: String): Flow<List<StudentBehaviourRecord>> {
        if (studentId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("behaviour_records")
            .whereEqualTo("studentId", studentId)
            .snapshots()
            .map { snap ->
                snap.documents.map { doc ->
                    StudentBehaviourRecord(
                        id = doc.id,
                        studentId = doc.getString("studentId").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        rollNumber = doc.getString("rollNumber").orEmpty(),
                        classId = doc.getString("classId").orEmpty(),
                        className = doc.getString("className").orEmpty(),
                        dateIso = doc.getString("dateIso").orEmpty(),
                        rating = RatingStatus.fromStorage(doc.getString("rating")),
                        note = doc.getString("note").orEmpty(),
                        teacherName = doc.getString("teacherName").orEmpty(),
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt"),
                    )
                }.sortedByDescending { it.dateIso }
            }
    }

    fun observeStudentCleanlinessRecords(studentUid: String, studentId: String): Flow<List<StudentCleanlinessRecord>> {
        if (studentId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("cleanliness_records")
            .whereEqualTo("studentId", studentId)
            .snapshots()
            .map { snap ->
                snap.documents.map { doc ->
                    StudentCleanlinessRecord(
                        id = doc.id,
                        studentId = doc.getString("studentId").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        rollNumber = doc.getString("rollNumber").orEmpty(),
                        classId = doc.getString("classId").orEmpty(),
                        className = doc.getString("className").orEmpty(),
                        dateIso = doc.getString("dateIso").orEmpty(),
                        rating = RatingStatus.fromStorage(doc.getString("rating")),
                        note = doc.getString("note").orEmpty(),
                        teacherName = doc.getString("teacherName").orEmpty(),
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt"),
                    )
                }.sortedByDescending { it.dateIso }
            }
    }

    fun observeBehaviourRecords(assignedClassIds: List<String> = emptyList()): Flow<List<StudentBehaviourRecord>> =
        db.collection("behaviour_records")
            .snapshots()
            .map { snap ->
                val all = snap.documents.map { doc ->
                    StudentBehaviourRecord(
                        id = doc.id,
                        studentId = doc.getString("studentId").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        rollNumber = doc.getString("rollNumber").orEmpty(),
                        classId = doc.getString("classId").orEmpty(),
                        className = doc.getString("className").orEmpty(),
                        dateIso = doc.getString("dateIso").orEmpty(),
                        rating = RatingStatus.fromStorage(doc.getString("rating")),
                        note = doc.getString("note").orEmpty(),
                        teacherName = doc.getString("teacherName").orEmpty(),
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt"),
                    )
                }
                val filtered = if (assignedClassIds.isEmpty()) all else all.filter { it.classId in assignedClassIds }
                filtered.sortedByDescending { it.dateIso }
            }

    fun observeCleanlinessRecords(assignedClassIds: List<String> = emptyList()): Flow<List<StudentCleanlinessRecord>> =
        db.collection("cleanliness_records")
            .snapshots()
            .map { snap ->
                val all = snap.documents.map { doc ->
                    StudentCleanlinessRecord(
                        id = doc.id,
                        studentId = doc.getString("studentId").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        rollNumber = doc.getString("rollNumber").orEmpty(),
                        classId = doc.getString("classId").orEmpty(),
                        className = doc.getString("className").orEmpty(),
                        dateIso = doc.getString("dateIso").orEmpty(),
                        rating = RatingStatus.fromStorage(doc.getString("rating")),
                        note = doc.getString("note").orEmpty(),
                        teacherName = doc.getString("teacherName").orEmpty(),
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt"),
                    )
                }
                val filtered = if (assignedClassIds.isEmpty()) all else all.filter { it.classId in assignedClassIds }
                filtered.sortedByDescending { it.dateIso }
            }

    suspend fun upsertHomeworkRecord(record: DailyHomeworkRecord): Result<Unit> = runCatching {
        requireUserId()
        require(record.studentId.isNotBlank()) { "Valid student is required." }
        val docId = record.id.ifBlank {
            ReportDataHelpers.deterministicRecordId("hw", record.studentId, record.dateIso, record.subjectName)
        }
        val ref = db.collection("homework_records").document(docId)
        val existing = ref.get().await()
        val effStatus = record.effectiveStatus
        val payload = hashMapOf<String, Any>(
            "studentId" to record.studentId.trim().take(128),
            "studentName" to record.studentName.trim().take(120),
            "rollNumber" to record.rollNumber.trim().take(64),
            "classId" to record.classId.trim().take(128),
            "className" to record.className.trim().take(100),
            "subjectName" to record.subjectName.trim().take(120),
            "assignmentId" to record.assignmentId.trim().take(128),
            "dateIso" to record.dateIso.trim().take(20),
            "status" to effStatus.name,
            "isCompleted" to (effStatus == HomeworkStatus.COMPLETE),
            "teacherNotes" to record.teacherNotes.trim().take(500),
            "updatedBy" to currentEmail().take(200),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            if (existing.getTimestamp("createdAt") == null) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            ref.update(payload).await()
        }
        Unit
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "homework_records")
        }
    }

    suspend fun batchUpsertHomeworkRecords(records: List<DailyHomeworkRecord>): Result<Int> = runCatching {
        requireUserId()
        if (records.isEmpty()) return@runCatching 0
        val email = currentEmail().take(200)
        val deduped = records
            .filter { it.studentId.isNotBlank() }
            .associateBy { rec ->
                rec.id.ifBlank {
                    ReportDataHelpers.deterministicRecordId("hw", rec.studentId, rec.dateIso, rec.subjectName)
                }
            }
            .entries
            .toList()
        if (deduped.isEmpty()) return@runCatching 0
        var count = 0
        deduped.chunked(200).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (docId, rec) ->
                val ref = db.collection("homework_records").document(docId)
                val existingSnap = try {
                    ref.get().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val effStatus = rec.effectiveStatus
                val payload = hashMapOf<String, Any>(
                    "studentId" to rec.studentId.trim().take(128),
                    "studentName" to rec.studentName.trim().take(120),
                    "rollNumber" to rec.rollNumber.trim().take(64),
                    "classId" to rec.classId.trim().take(128),
                    "className" to rec.className.trim().take(100),
                    "subjectName" to rec.subjectName.trim().take(120),
                    "assignmentId" to rec.assignmentId.trim().take(128),
                    "dateIso" to rec.dateIso.trim().take(20),
                    "status" to effStatus.name,
                    "isCompleted" to (effStatus == HomeworkStatus.COMPLETE),
                    "teacherNotes" to rec.teacherNotes.trim().take(500),
                    "updatedBy" to email,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (existingSnap != null && existingSnap.exists()) {
                    if (existingSnap.getTimestamp("createdAt") == null) {
                        payload["createdAt"] = FieldValue.serverTimestamp()
                    }
                    batch.update(ref, payload)
                } else {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    batch.set(ref, payload)
                }
                count++
            }
            batch.commit().await()
        }
        try {
            logActivity("Conduct", "Homework Batch Saved", "Saved $count homework record(s).")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal audit log failure after homework records were saved
        }
        count
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "homework_records")
        }
    }

    suspend fun upsertBehaviourRecord(record: StudentBehaviourRecord): Result<Unit> = runCatching {
        requireUserId()
        require(record.studentId.isNotBlank()) { "Valid student is required." }
        val docId = record.id.ifBlank {
            ReportDataHelpers.deterministicRecordId("beh", record.studentId, record.dateIso)
        }
        val ref = db.collection("behaviour_records").document(docId)
        val existing = ref.get().await()
        val payload = hashMapOf<String, Any>(
            "studentId" to record.studentId.trim().take(128),
            "studentName" to record.studentName.trim().take(120),
            "rollNumber" to record.rollNumber.trim().take(64),
            "classId" to record.classId.trim().take(128),
            "className" to record.className.trim().take(100),
            "dateIso" to record.dateIso.trim().take(20),
            "rating" to record.rating.name,
            "note" to record.note.trim().take(500),
            "teacherName" to record.teacherName.trim().take(120),
            "updatedBy" to currentEmail().take(200),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            if (existing.getTimestamp("createdAt") == null) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            ref.update(payload).await()
        }
        Unit
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "behaviour_records")
        }
    }

    suspend fun upsertCleanlinessRecord(record: StudentCleanlinessRecord): Result<Unit> = runCatching {
        requireUserId()
        require(record.studentId.isNotBlank()) { "Valid student is required." }
        val docId = record.id.ifBlank {
            ReportDataHelpers.deterministicRecordId("cln", record.studentId, record.dateIso)
        }
        val ref = db.collection("cleanliness_records").document(docId)
        val existing = ref.get().await()
        val payload = hashMapOf<String, Any>(
            "studentId" to record.studentId.trim().take(128),
            "studentName" to record.studentName.trim().take(120),
            "rollNumber" to record.rollNumber.trim().take(64),
            "classId" to record.classId.trim().take(128),
            "className" to record.className.trim().take(100),
            "dateIso" to record.dateIso.trim().take(20),
            "rating" to record.rating.name,
            "note" to record.note.trim().take(500),
            "teacherName" to record.teacherName.trim().take(120),
            "updatedBy" to currentEmail().take(200),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            if (existing.getTimestamp("createdAt") == null) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            ref.update(payload).await()
        }
        Unit
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "cleanliness_records")
        }
    }

    suspend fun batchUpsertBehaviourRecords(records: List<StudentBehaviourRecord>): Result<Int> = runCatching {
        requireUserId()
        if (records.isEmpty()) return@runCatching 0
        val email = currentEmail().take(200)
        val deduped = records
            .filter { it.studentId.isNotBlank() }
            .associateBy { rec ->
                rec.id.ifBlank {
                    ReportDataHelpers.deterministicRecordId("beh", rec.studentId, rec.dateIso)
                }
            }
            .entries
            .toList()
        if (deduped.isEmpty()) return@runCatching 0
        var count = 0
        deduped.chunked(200).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (docId, rec) ->
                val ref = db.collection("behaviour_records").document(docId)
                val existingSnap = try {
                    ref.get().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val payload = hashMapOf<String, Any>(
                    "studentId" to rec.studentId.trim().take(128),
                    "studentName" to rec.studentName.trim().take(120),
                    "rollNumber" to rec.rollNumber.trim().take(64),
                    "classId" to rec.classId.trim().take(128),
                    "className" to rec.className.trim().take(100),
                    "dateIso" to rec.dateIso.trim().take(20),
                    "rating" to rec.rating.name,
                    "note" to rec.note.trim().take(500),
                    "teacherName" to rec.teacherName.trim().take(120),
                    "updatedBy" to email,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (existingSnap != null && existingSnap.exists()) {
                    if (existingSnap.getTimestamp("createdAt") == null) {
                        payload["createdAt"] = FieldValue.serverTimestamp()
                    }
                    batch.update(ref, payload)
                } else {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    batch.set(ref, payload)
                }
                count++
            }
            batch.commit().await()
        }
        try {
            logActivity("Conduct", "Behaviour Batch Saved", "Saved $count behaviour record(s).")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal audit log failure after behaviour records were saved
        }
        count
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "behaviour_records")
        }
    }

    suspend fun batchUpsertCleanlinessRecords(records: List<StudentCleanlinessRecord>): Result<Int> = runCatching {
        requireUserId()
        if (records.isEmpty()) return@runCatching 0
        val email = currentEmail().take(200)
        val deduped = records
            .filter { it.studentId.isNotBlank() }
            .associateBy { rec ->
                rec.id.ifBlank {
                    ReportDataHelpers.deterministicRecordId("cln", rec.studentId, rec.dateIso)
                }
            }
            .entries
            .toList()
        if (deduped.isEmpty()) return@runCatching 0
        var count = 0
        deduped.chunked(200).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (docId, rec) ->
                val ref = db.collection("cleanliness_records").document(docId)
                val existingSnap = try {
                    ref.get().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val payload = hashMapOf<String, Any>(
                    "studentId" to rec.studentId.trim().take(128),
                    "studentName" to rec.studentName.trim().take(120),
                    "rollNumber" to rec.rollNumber.trim().take(64),
                    "classId" to rec.classId.trim().take(128),
                    "className" to rec.className.trim().take(100),
                    "dateIso" to rec.dateIso.trim().take(20),
                    "rating" to rec.rating.name,
                    "note" to rec.note.trim().take(500),
                    "teacherName" to rec.teacherName.trim().take(120),
                    "updatedBy" to email,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (existingSnap != null && existingSnap.exists()) {
                    if (existingSnap.getTimestamp("createdAt") == null) {
                        payload["createdAt"] = FieldValue.serverTimestamp()
                    }
                    batch.update(ref, payload)
                } else {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    batch.set(ref, payload)
                }
                count++
            }
            batch.commit().await()
        }
        try {
            logActivity("Conduct", "Cleanliness Batch Saved", "Saved $count cleanliness record(s).")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal audit log failure after cleanliness records were saved
        }
        count
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "cleanliness_records")
        }
    }

    // --- HOMEWORK ASSIGNMENTS, REWARD SCORING CONFIG & HISTORICAL REWARD LISTS ---

    fun observeHomeworkAssignments(): Flow<List<HomeworkAssignment>> =
        db.collection("homework_assignments")
            .snapshots()
            .map { snap ->
                snap.documents.map { doc ->
                    HomeworkAssignment(
                        id = doc.id,
                        classId = doc.getString("classId").orEmpty(),
                        className = doc.getString("className").orEmpty(),
                        subjectName = doc.getString("subjectName").orEmpty(),
                        title = doc.getString("title").orEmpty(),
                        details = doc.getString("details").orEmpty(),
                        assignedDateIso = doc.getString("assignedDateIso").orEmpty(),
                        dueDateIso = doc.getString("dueDateIso").orEmpty(),
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt"),
                    )
                }.sortedByDescending { it.dueDateIso }
            }

    fun observeHomeworkAssignmentsForClass(classId: String): Flow<List<HomeworkAssignment>> {
        if (classId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("homework_assignments")
            .whereEqualTo("classId", classId)
            .snapshots()
            .map { snap ->
                snap.documents.map { doc ->
                    HomeworkAssignment(
                        id = doc.id,
                        classId = doc.getString("classId").orEmpty(),
                        className = doc.getString("className").orEmpty(),
                        subjectName = doc.getString("subjectName").orEmpty(),
                        title = doc.getString("title").orEmpty(),
                        details = doc.getString("details").orEmpty(),
                        assignedDateIso = doc.getString("assignedDateIso").orEmpty(),
                        dueDateIso = doc.getString("dueDateIso").orEmpty(),
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt"),
                    )
                }.sortedByDescending { it.dueDateIso }
            }
    }

    suspend fun saveHomeworkAssignment(assignment: HomeworkAssignment): Result<Unit> = runCatching {
        requireUserId()
        require(assignment.title.isNotBlank()) { "Assignment title is required." }
        require(assignment.subjectName.isNotBlank()) { "Subject name is required." }
        val docId = assignment.id.ifBlank { java.util.UUID.randomUUID().toString() }
        val ref = db.collection("homework_assignments").document(docId)
        val existing = ref.get().await()
        val payload = hashMapOf<String, Any>(
            "classId" to assignment.classId.trim().take(128),
            "className" to assignment.className.trim().take(100),
            "subjectName" to assignment.subjectName.trim().take(120),
            "title" to assignment.title.trim().take(160),
            "details" to assignment.details.trim().take(1500),
            "assignedDateIso" to assignment.assignedDateIso.trim().take(20),
            "dueDateIso" to assignment.dueDateIso.trim().take(20),
            "updatedBy" to currentEmail().take(200),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            ref.update(payload).await()
        }
        logActivity("Homework", "Assignment Saved", "${assignment.title} (${assignment.subjectName})")
        Unit
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "homework_assignments")
        }
    }

    suspend fun deleteHomeworkAssignment(assignment: HomeworkAssignment): Result<Unit> = runCatching {
        requireUserId()
        db.collection("homework_assignments").document(assignment.id).delete().await()
        logActivity("Homework", "Assignment Deleted", assignment.title)
        Unit
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.DELETE, "homework_assignments/${assignment.id}")
        }
    }

    fun observeRewardScoringConfig(): Flow<RewardScoringConfig> =
        db.collection("institute_settings").document("reward_scoring")
            .snapshots()
            .map { doc ->
                if (!doc.exists()) {
                    RewardScoringConfig()
                } else {
                    @Suppress("UNCHECKED_CAST")
                    val criteria = (doc.get("behaviourCriteria") as? List<*>)
                        ?.mapNotNull { it?.toString()?.takeIf { s -> s.isNotBlank() } }
                        .orEmpty()
                        .ifEmpty { RewardScoringConfig().behaviourCriteria }
                    RewardScoringConfig(
                        examWeight = (doc.getDouble("examWeight") ?: 40.0).coerceIn(0.0, 100.0),
                        homeworkWeight = (doc.getDouble("homeworkWeight") ?: 20.0).coerceIn(0.0, 100.0),
                        behaviourWeight = (doc.getDouble("behaviourWeight") ?: 20.0).coerceIn(0.0, 100.0),
                        cleanlinessWeight = (doc.getDouble("cleanlinessWeight") ?: 20.0).coerceIn(0.0, 100.0),
                        partialHomeworkScorePercent = (doc.getDouble("partialHomeworkScorePercent") ?: 50.0).coerceIn(0.0, 100.0),
                        goodRatingPercent = (doc.getDouble("goodRatingPercent") ?: 100.0).coerceIn(0.0, 100.0),
                        normalRatingPercent = (doc.getDouble("normalRatingPercent") ?: 70.0).coerceIn(0.0, 100.0),
                        badRatingPercent = (doc.getDouble("badRatingPercent") ?: 40.0).coerceIn(0.0, 100.0),
                        behaviourCriteria = criteria,
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        updatedAt = doc.getTimestamp("updatedAt"),
                    )
                }
            }

    suspend fun saveRewardScoringConfig(config: RewardScoringConfig): Result<Unit> = runCatching {
        requireUserId()
        val payload = hashMapOf<String, Any>(
            "examWeight" to config.examWeight.coerceIn(0.0, 100.0),
            "homeworkWeight" to config.homeworkWeight.coerceIn(0.0, 100.0),
            "behaviourWeight" to config.behaviourWeight.coerceIn(0.0, 100.0),
            "cleanlinessWeight" to config.cleanlinessWeight.coerceIn(0.0, 100.0),
            "partialHomeworkScorePercent" to config.partialHomeworkScorePercent.coerceIn(0.0, 100.0),
            "goodRatingPercent" to config.goodRatingPercent.coerceIn(0.0, 100.0),
            "normalRatingPercent" to config.normalRatingPercent.coerceIn(0.0, 100.0),
            "badRatingPercent" to config.badRatingPercent.coerceIn(0.0, 100.0),
            "behaviourCriteria" to config.behaviourCriteria.map { it.trim() }.filter { it.isNotBlank() }.take(20),
            "updatedBy" to currentEmail().take(200),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("institute_settings").document("reward_scoring").set(payload).await()
        logActivity("Rewards", "Scoring Config Updated", "Exam ${config.examWeight.toInt()}% • HW ${config.homeworkWeight.toInt()}% • Beh ${config.behaviourWeight.toInt()}% • Cln ${config.cleanlinessWeight.toInt()}% (Partial HW: ${config.partialHomeworkScorePercent.toInt()}%)")
        Unit
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "institute_settings/reward_scoring")
        }
    }

    fun observeRewardLists(assignedClassIds: List<String> = emptyList()): Flow<List<SavedRewardListRecord>> =
        db.collection("reward_lists")
            .snapshots()
            .map { snap ->
                val all = snap.documents.map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    val rawEntries = (doc.get("entries") as? List<Map<String, Any?>>).orEmpty()
                    val parsedEntries = rawEntries.map { m ->
                        RewardListEntrySnapshot(
                            studentId = m["studentId"]?.toString().orEmpty(),
                            studentName = m["studentName"]?.toString().orEmpty(),
                            rollNumber = m["rollNumber"]?.toString().orEmpty(),
                            classId = m["classId"]?.toString().orEmpty(),
                            className = m["className"]?.toString().orEmpty(),
                            examPercent = (m["examPercent"] as? Number)?.toDouble(),
                            homeworkPercent = (m["homeworkPercent"] as? Number)?.toDouble(),
                            behaviourPercent = (m["behaviourPercent"] as? Number)?.toDouble(),
                            cleanlinessPercent = (m["cleanlinessPercent"] as? Number)?.toDouble(),
                            weightedScore = (m["weightedScore"] as? Number)?.toDouble(),
                            rank = (m["rank"] as? Number)?.toInt() ?: 0,
                            positionLabel = m["positionLabel"]?.toString().orEmpty().ifBlank { "—" },
                            contributingCategories = (m["contributingCategories"] as? Number)?.toInt() ?: 0,
                        )
                    }
                    SavedRewardListRecord(
                        id = doc.id,
                        title = doc.getString("title").orEmpty(),
                        periodLabel = doc.getString("periodLabel").orEmpty(),
                        classId = doc.getString("classId").orEmpty(),
                        className = doc.getString("className").orEmpty(),
                        academicSession = doc.getString("academicSession").orEmpty(),
                        examWeight = doc.getDouble("examWeight") ?: 40.0,
                        homeworkWeight = doc.getDouble("homeworkWeight") ?: 20.0,
                        behaviourWeight = doc.getDouble("behaviourWeight") ?: 20.0,
                        cleanlinessWeight = doc.getDouble("cleanlinessWeight") ?: 20.0,
                        partialHomeworkScorePercent = doc.getDouble("partialHomeworkScorePercent") ?: 50.0,
                        entries = parsedEntries,
                        isPublished = doc.getBoolean("isPublished") ?: false,
                        generatedBy = doc.getString("generatedBy").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                    )
                }
                val filtered = if (assignedClassIds.isEmpty()) all else all.filter { rec ->
                    rec.classId.isBlank() || rec.classId == "__ALL__" || rec.classId in assignedClassIds || rec.entries.any { it.classId in assignedClassIds }
                }
                filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun saveRewardList(record: SavedRewardListRecord): Result<Unit> = runCatching {
        requireUserId()
        require(record.title.isNotBlank()) { "Reward list title is required." }
        val docId = record.id.ifBlank { java.util.UUID.randomUUID().toString() }
        val entryMaps = record.entries.take(500).map { e ->
            hashMapOf<String, Any?>(
                "studentId" to e.studentId,
                "studentName" to e.studentName,
                "rollNumber" to e.rollNumber,
                "classId" to e.classId,
                "className" to e.className,
                "examPercent" to e.examPercent,
                "homeworkPercent" to e.homeworkPercent,
                "behaviourPercent" to e.behaviourPercent,
                "cleanlinessPercent" to e.cleanlinessPercent,
                "weightedScore" to e.weightedScore,
                "rank" to e.rank,
                "positionLabel" to e.positionLabel,
                "contributingCategories" to e.contributingCategories,
            )
        }
        val payload = hashMapOf<String, Any>(
            "title" to record.title.trim().take(160),
            "periodLabel" to record.periodLabel.trim().take(80),
            "classId" to record.classId.trim().take(128),
            "className" to record.className.trim().take(120),
            "academicSession" to record.academicSession.trim().take(40),
            "examWeight" to record.examWeight.coerceIn(0.0, 100.0),
            "homeworkWeight" to record.homeworkWeight.coerceIn(0.0, 100.0),
            "behaviourWeight" to record.behaviourWeight.coerceIn(0.0, 100.0),
            "cleanlinessWeight" to record.cleanlinessWeight.coerceIn(0.0, 100.0),
            "partialHomeworkScorePercent" to record.partialHomeworkScorePercent.coerceIn(0.0, 100.0),
            "entries" to entryMaps,
            "isPublished" to record.isPublished,
            "generatedBy" to currentEmail().take(200),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        db.collection("reward_lists").document(docId).set(payload).await()
        logActivity("Rewards", "Reward List Saved", "${record.title} (${record.entries.size} students)")
        Unit
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "reward_lists")
        }
    }

    suspend fun deleteRewardList(record: SavedRewardListRecord): Result<Unit> = runCatching {
        requireUserId()
        db.collection("reward_lists").document(record.id).delete().await()
        logActivity("Rewards", "Reward List Deleted", record.title)
        Unit
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.DELETE, "reward_lists/${record.id}")
        }
    }

}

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
import com.example.data.model.EasyPaisaSettings
import com.example.data.model.EidSkinPortalHelper
import com.example.data.model.EidSkinRecord
import com.example.data.model.EidSkinStudent
import com.example.data.model.ExamResult
import com.example.data.model.ExamSession
import com.example.data.model.Examination
import com.example.data.model.FeeRecord
import com.example.data.model.FeeVoucherHelper
import com.example.data.model.GeneratedResultCard
import com.example.data.model.GradingBand
import com.example.data.model.GradingConfig
import com.example.data.model.InstituteClass
import com.example.data.model.InstituteSettings
import com.example.data.model.PaymentSubmission
import com.example.data.model.PublicExam
import com.example.data.model.PublicResult
import com.example.data.model.ResultAuditEntry
import com.example.data.model.ResultCalculationEngine
import com.example.data.model.ResultCalculator
import com.example.data.model.RollNumberGenerator
import com.example.data.model.RollNumberRecord
import com.example.data.model.Student
import com.example.data.model.StudentMarksSheet
import com.example.data.model.Subject
import com.example.data.model.SubjectMark
import com.example.data.model.SubjectMarkEntry
import com.example.data.model.Teacher
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.util.SecurityHash
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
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

    private val auth get() = Firebase.auth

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
        if (existing != null) return@runCatching existing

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
            return@runCatching matched.copy(studentUid = uid)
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
        studentSnap.toObject(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: throw IllegalStateException("Student profile could not be loaded.")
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

    fun observeStudentAttendance(uid: String): Flow<List<AttendanceRecord>> =
        observeCollection("attendance", {
            db.collection("attendance").whereEqualTo("studentUid", uid)
        }) { snap ->
            snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.date }
        }

    fun observeStudentFees(uid: String): Flow<List<FeeRecord>> =
        observeCollection("fees", {
            db.collection("fees").whereEqualTo("studentUid", uid)
        }) { snap ->
            snap.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeStudentPublishedResults(uid: String): Flow<List<ExamResult>> =
        observeCollection("results", {
            db.collection("results")
                .whereEqualTo("studentUid", uid)
                .whereEqualTo("isPublished", true)
        }) { snap ->
            snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeStudents(): Flow<List<Student>> =
        observeCollection("students", { db.collection("students") }) { snap ->
            snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.rollNumber }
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

    fun observeAttendance(): Flow<List<AttendanceRecord>> =
        observeCollection("attendance", { db.collection("attendance") }) { snap ->
            snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.date }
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

    fun observeResults(): Flow<List<ExamResult>> =
        observeCollection("results", { db.collection("results") }) { snap ->
            snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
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

    fun observeRollNumbers(): Flow<List<RollNumberRecord>> =
        observeCollection("roll_numbers", { db.collection("roll_numbers") }) { snap ->
            snap.toObjects(RollNumberRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.rollNumber }
        }

    fun observeStudentMarksSheets(): Flow<List<StudentMarksSheet>> =
        observeCollection("student_marks", { db.collection("student_marks") }) { snap ->
            snap.toObjects(StudentMarksSheet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeGeneratedResultCards(): Flow<List<GeneratedResultCard>> =
        observeCollection("generated_result_cards", { db.collection("generated_result_cards") }) { snap ->
            snap.toObjects(GeneratedResultCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeStudentGeneratedCards(uid: String): Flow<List<GeneratedResultCard>> =
        observeCollection("generated_result_cards", {
            db.collection("generated_result_cards")
                .whereEqualTo("studentUid", uid)
                .whereEqualTo("isPublished", true)
        }) { snap ->
            snap.toObjects(GeneratedResultCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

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

    fun observeStudentPaymentSubmissions(uid: String): Flow<List<PaymentSubmission>> =
        observeCollection("payment_submissions", {
            db.collection("payment_submissions").whereEqualTo("studentUid", uid)
        }) { snap ->
            snap.toObjects(PaymentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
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

        // Propagate student metadata updates (uid, name, roll, class, district) to linked records
        if (!isNew) {
            propagateStudentChanges(
                studentId,
                student.copy(id = studentId, rollNumber = cleanRoll, username = cleanUsername, claimTokenHash = newTokenHash)
            )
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
        val collections = listOf("attendance", "fees", "results", "generated_result_cards")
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
        propagateStudentChanges(student.id, student.copy(studentUid = ""))
        logActivity("Account", "Device Access Revoked", "Unlinked UID for ${student.name} (@${student.username})")
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.UPDATE, "students/${student.id}")
    }

    suspend fun deleteStudent(student: Student): Result<Unit> = runCatching {
        requireUserId()
        val batch = db.batch()
        batch.delete(db.collection("students").document(student.id))
        if (student.username.isNotBlank()) {
            batch.delete(db.collection("account_claims").document(student.username.lowercase()))
        }
        if (student.claimTokenHash.isNotBlank()) {
            batch.delete(db.collection("claim_tokens").document(student.claimTokenHash))
        }
        batch.commit().await()
        logActivity("Student", "Student Deleted", "${student.name} (Roll: ${student.rollNumber})")
    }.onFailure { e ->
        if (e !is CancellationException) handleFirestoreError(e, OperationType.DELETE, "students/${student.id}")
    }

    // --- TEACHERS, CLASSES, SUBJECTS ---

    suspend fun saveTeacher(teacher: Teacher): Result<String> = runCatching {
        requireUserId()
        val isNew = teacher.id.isBlank()
        val id = if (isNew) UUID.randomUUID().toString() else teacher.id
        val payload = mutableMapOf<String, Any>(
            "name" to teacher.name.trim(),
            "qualification" to teacher.qualification.trim(),
            "subjectSpecialty" to teacher.subjectSpecialty.trim(),
            "phone" to teacher.phone.trim(),
            "email" to teacher.email.trim(),
            "assignedClasses" to teacher.assignedClasses,
            "isActive" to teacher.isActive,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        payload["createdAt"] = if (isNew || teacher.createdAt == null) FieldValue.serverTimestamp() else teacher.createdAt
        db.collection("teachers").document(id).set(payload).await()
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

    suspend fun saveEidSkinRecord(
        portalStudent: EidSkinStudent,
        existingRecord: EidSkinRecord? = null,
        skinName: String,
        photoBase64: String,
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

        val isNew = existingRecord == null || existingRecord.id.isBlank()
        val recordId = if (isNew) "skin_${UUID.randomUUID()}" else existingRecord!!.id
        val recordRef = db.collection("eid_skin_records").document(recordId)
        val studentRef = db.collection("eid_skin_students").document(portalStudent.id)

        val currentRecordsCount = db.collection("eid_skin_records")
            .whereEqualTo("portalStudentId", portalStudent.id)
            .get()
            .await()
            .size()

        val batch = db.batch()
        if (isNew) {
            batch.set(
                recordRef,
                mapOf(
                    "portalStudentId" to portalStudent.id,
                    "studentName" to portalStudent.name.trim().take(120).ifBlank { "Student" },
                    "skinName" to cleanSkinName,
                    "photoBase64" to photoBase64,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                studentRef,
                mapOf(
                    "totalSkins" to (currentRecordsCount + 1),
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
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                studentRef,
                mapOf(
                    "totalSkins" to currentRecordsCount,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        batch.commit().await()
        logActivity(
            "Eid Skin Portal",
            if (isNew) "Eid Skin Added" else "Eid Skin Updated",
            "${portalStudent.name} • $cleanSkinName"
        )
        recordId
    }.onFailure { e ->
        if (e !is CancellationException && e !is IllegalArgumentException) {
            handleFirestoreError(e, OperationType.WRITE, "eid_skin_records")
        }
    }

    suspend fun deleteEidSkinRecord(record: EidSkinRecord): Result<Unit> = runCatching {
        requireUserId()
        require(record.id.isNotBlank()) { "Invalid skin record." }
        val studentRecordsSnap = db.collection("eid_skin_records")
            .whereEqualTo("portalStudentId", record.portalStudentId)
            .get()
            .await()
        val remainingCount = studentRecordsSnap.documents.count { it.id != record.id }

        val batch = db.batch()
        batch.delete(db.collection("eid_skin_records").document(record.id))
        if (record.portalStudentId.isNotBlank()) {
            val studentRef = db.collection("eid_skin_students").document(record.portalStudentId)
            if (studentRef.get().await().exists()) {
                batch.update(
                    studentRef,
                    mapOf(
                        "totalSkins" to remainingCount,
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

}

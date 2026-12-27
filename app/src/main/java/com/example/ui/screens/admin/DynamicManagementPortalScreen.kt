package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Approval
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ApprovalCategory
import com.example.data.model.ApprovalRequest
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.ExamResult
import com.example.data.model.Examination
import com.example.data.model.FeeRecord
import com.example.data.model.HifzLessonRecord
import com.example.data.model.InstituteClass
import com.example.data.model.InstitutionalAnalyticsEngine
import com.example.data.model.InstitutionalAuditLog
import com.example.data.model.InstitutionalTask
import com.example.data.model.ManagementPortal
import com.example.data.model.PortalAction
import com.example.data.model.PortalFeatureKey
import com.example.data.model.ResultValidationEngine
import com.example.data.model.SmartAutomationEngine
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.Teacher
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.util.ImageUtils
import java.util.Locale

@Composable
fun DynamicManagementPortalScreen(
    assignedPortals: List<ManagementPortal>,
    initialPortalId: String? = null,
    students: List<Student>,
    fees: List<FeeRecord>,
    attendance: List<AttendanceRecord>,
    teachers: List<Teacher> = emptyList(),
    classes: List<InstituteClass> = emptyList(),
    homeworkRecords: List<DailyHomeworkRecord> = emptyList(),
    hifzLessons: List<HifzLessonRecord> = emptyList(),
    examinations: List<Examination> = emptyList(),
    results: List<ExamResult> = emptyList(),
    approvals: List<ApprovalRequest> = emptyList(),
    tasks: List<InstitutionalTask> = emptyList(),
    studentDocuments: List<StudentDocument> = emptyList(),
    auditLogs: List<InstitutionalAuditLog> = emptyList(),
    instituteName: String = "Jamiah Muhammadia Badaria",
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    onSaveHifzLesson: ((HifzLessonRecord) -> Unit)? = null,
    onSaveTask: ((InstitutionalTask, InstitutionalTask?) -> Unit)? = null,
    onSubmitApproval: ((ApprovalRequest) -> Unit)? = null,
    onDecideApproval: ((ApprovalRequest, ApprovalStatus, String) -> Unit)? = null,
    isBusy: Boolean = false,
) {
    val activePortals = remember(assignedPortals) {
        assignedPortals.filter { it.isActive && !it.isArchived }
    }
    var activePortalId by remember(initialPortalId, activePortals) {
        mutableStateOf(
            activePortals.firstOrNull { it.id == initialPortalId }?.id
                ?: activePortals.firstOrNull()?.id.orEmpty()
        )
    }
    val currentPortal = activePortals.firstOrNull { it.id == activePortalId }
    val enabledFeatures = remember(currentPortal) {
        currentPortal?.enabledFeatures().orEmpty()
    }
    var selectedFeatureKey by remember(currentPortal?.id, enabledFeatures) {
        mutableStateOf(enabledFeatures.firstOrNull())
    }

    var showNewHifzDialog by remember { mutableStateOf(false) }
    var showNewTaskDialog by remember { mutableStateOf(false) }
    var newApprovalCategory by remember { mutableStateOf<ApprovalCategory?>(null) }

    val navItems = remember(enabledFeatures) {
        enabledFeatures.map { fk ->
            val icon = when (fk) {
                PortalFeatureKey.FEE_COLLECTION, PortalFeatureKey.FEE_RECEIPTS,
                PortalFeatureKey.EXPENSE_MANAGEMENT, PortalFeatureKey.TEACHER_SALARIES -> Icons.Rounded.AccountBalanceWallet
                PortalFeatureKey.FEE_DEFAULTERS -> Icons.Rounded.ReportProblem
                PortalFeatureKey.FINANCIAL_REPORTS, PortalFeatureKey.ANALYTICS,
                PortalFeatureKey.EXAMS, PortalFeatureKey.RESULTS -> Icons.Rounded.Assessment
                PortalFeatureKey.AWARDS -> Icons.Rounded.EmojiEvents
                PortalFeatureKey.HIFZ -> Icons.Rounded.AutoStories
                PortalFeatureKey.APPROVALS -> Icons.Rounded.Approval
                PortalFeatureKey.TASKS -> Icons.Rounded.TaskAlt
                PortalFeatureKey.DOCUMENTS -> Icons.Rounded.FolderShared
                PortalFeatureKey.HR, PortalFeatureKey.STUDENTS, PortalFeatureKey.ADMISSIONS -> Icons.Rounded.Groups
                else -> Icons.Rounded.Dashboard
            }
            JmbNavEntry(fk.storageValue, fk.label, icon, "dyn_feat_${fk.storageValue}") {
                selectedFeatureKey = fk
            }
        }.ifEmpty {
            listOf(JmbNavEntry("none", "Access", Icons.Rounded.Lock, "dyn_feat_none") {})
        }
    }

    JmbPortalShell(
        portalTitle = currentPortal?.name ?: "Management Portal",
        instituteName = instituteName,
        tagline = currentPortal?.departmentName?.ifBlank { "Authorized Workspace" } ?: "Access Restricted",
        navItems = navItems,
        selectedNavId = selectedFeatureKey?.storageValue ?: "none",
        onBack = onBack,
        onRefresh = onRefresh,
        isBusy = isBusy,
        screenTestTag = "dynamic_portal_screen"
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(JmbPortalPalette.canvasBackground())
        ) {
            if (activePortals.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activePortals.forEach { p ->
                        FilterChip(
                            selected = p.id == currentPortal?.id,
                            onClick = { activePortalId = p.id },
                            label = { Text(p.name) },
                            modifier = Modifier.testTag("dyn_switch_portal_${p.id}")
                        )
                    }
                }
            }

            if (currentPortal == null) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        title = "Portal Access Unavailable",
                        subtitle = "This portal is inactive, archived, or your access has been revoked by administration."
                    )
                }
            } else if (enabledFeatures.isEmpty() || selectedFeatureKey == null) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        title = "No Enabled Features",
                        subtitle = "All features for '${currentPortal.name}' are currently turned off. Contact administration if you need access."
                    )
                }
            } else {
                val activeFeature = selectedFeatureKey!!
                val allowedActions = currentPortal.permissionFor(activeFeature)?.actions.orEmpty()
                val canView = currentPortal.canAccess(activeFeature, PortalAction.VIEW)
                val canCreate = currentPortal.canAccess(activeFeature, PortalAction.CREATE)
                val canEdit = currentPortal.canAccess(activeFeature, PortalAction.EDIT)
                val canApprove = currentPortal.canAccess(activeFeature, PortalAction.APPROVE)

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize().testTag("dyn_feature_list")
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                            border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        activeFeature.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = JmbPortalPalette.headingColor()
                                    )
                                    Text(
                                        "Actions: ${allowedActions.joinToString(", ").ifBlank { "None" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JmbPortalPalette.mutedTextColor()
                                    )
                                }
                                StatusPill(
                                    text = if (canView) "Authorized" else "Blocked",
                                    containerColor = if (canView) JmbPortalPalette.SubmittedBg else JmbPortalPalette.DangerBg,
                                    contentColor = if (canView) JmbPortalPalette.SubmittedFg else JmbPortalPalette.DangerFg
                                )
                            }
                        }
                    }

                    if (!canView) {
                        item {
                            EmptyStateCard(
                                title = "Access Denied",
                                subtitle = "You do not have VIEW permission for ${activeFeature.label}."
                            )
                        }
                    } else {
                        when (activeFeature) {
                            PortalFeatureKey.FEE_COLLECTION, PortalFeatureKey.FEE_RECEIPTS -> {
                                val collected = fees.sumOf { it.paidAmount }
                                item {
                                    Surface(
                                        color = JmbPortalPalette.subCardSurface(),
                                        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("dyn_fee_collection_panel")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = JmbPortalPalette.TopBarNavy)
                                                Text("Total Collected", fontWeight = FontWeight.SemiBold)
                                            }
                                            Text(
                                                String.format(Locale.US, "Rs. %,.0f", collected),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = JmbPortalPalette.SubmittedFg
                                            )
                                        }
                                    }
                                }
                                items(fees.take(40), key = { it.id }) { fee ->
                                    val bal = SmartAutomationEngine.computeFeeOutstanding(fee)
                                    DynRowCard(
                                        title = "${fee.studentName} (${fee.rollNumber})",
                                        subtitle = "${fee.className} • ${fee.title.ifBlank { fee.feeType }}",
                                        badge = if (bal > 0.01) String.format(Locale.US, "Due Rs. %,.0f", bal) else "Paid",
                                        isPositive = bal <= 0.01
                                    )
                                }
                            }

                            PortalFeatureKey.FEE_DEFAULTERS -> {
                                val defaulters = fees.filter { SmartAutomationEngine.computeFeeOutstanding(it) > 0.01 }
                                if (defaulters.isEmpty()) {
                                    item { EmptyStateCard("No Fee Defaulters", "All student fee records are currently settled.") }
                                } else {
                                    items(defaulters.take(50), key = { it.id }) { fee ->
                                        val bal = SmartAutomationEngine.computeFeeOutstanding(fee)
                                        DynRowCard(
                                            title = "${fee.studentName} (${fee.rollNumber})",
                                            subtitle = "${fee.className} • Due: ${fee.dueDate.ifBlank { "—" }}",
                                            badge = String.format(Locale.US, "Rs. %,.0f", bal),
                                            isPositive = false
                                        )
                                    }
                                }
                            }

                            PortalFeatureKey.EXPENSE_MANAGEMENT, PortalFeatureKey.TEACHER_SALARIES -> {
                                val cat = if (activeFeature == PortalFeatureKey.EXPENSE_MANAGEMENT) ApprovalCategory.EXPENSE else ApprovalCategory.STAFF_REQUEST
                                val itemsList = approvals.filter { it.categoryEnum == cat }
                                if (canCreate && onSubmitApproval != null) {
                                    item {
                                        Button(
                                            onClick = { newApprovalCategory = cat },
                                            colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null)
                                            Spacer(Modifier.size(6.dp))
                                            Text(if (cat == ApprovalCategory.EXPENSE) "Submit Expense Request" else "Submit Salary / Payroll Request")
                                        }
                                    }
                                }
                                if (itemsList.isEmpty()) {
                                    item { EmptyStateCard("No Requests Yet", "Finance requests submitted here route to Executive approval.") }
                                } else {
                                    items(itemsList, key = { it.id }) { req ->
                                        DynApprovalCard(req = req, canApprove = canApprove, onDecide = onDecideApproval)
                                    }
                                }
                            }

                            PortalFeatureKey.FINANCIAL_REPORTS -> {
                                val billed = fees.sumOf { it.totalAmount }
                                val collected = fees.sumOf { it.paidAmount }
                                val pending = fees.sumOf { SmartAutomationEngine.computeFeeOutstanding(it) }
                                val rate = if (billed > 0.0) (collected / billed) * 100.0 else 0.0
                                item {
                                    DynSummaryGrid(
                                        listOf(
                                            "Total Billed" to String.format(Locale.US, "Rs. %,.0f", billed),
                                            "Collected (${String.format(Locale.US, "%.1f", rate)}%)" to String.format(Locale.US, "Rs. %,.0f", collected),
                                            "Outstanding Dues" to String.format(Locale.US, "Rs. %,.0f", pending),
                                            "Vouchers Issued" to "${fees.size}",
                                        )
                                    )
                                }
                            }

                            PortalFeatureKey.STUDENTS, PortalFeatureKey.ADMISSIONS -> {
                                if (students.isEmpty()) {
                                    item { EmptyStateCard("No Student Records", "Student directory records will appear here.") }
                                } else {
                                    items(students.take(50), key = { it.id }) { st ->
                                        DynRowCard(
                                            title = st.name,
                                            subtitle = "${st.className} • Roll: ${st.rollNumber}",
                                            badge = if (st.isActive) "Active" else "Inactive",
                                            isPositive = st.isActive
                                        )
                                    }
                                }
                            }

                            PortalFeatureKey.ATTENDANCE -> {
                                val today = SmartAutomationEngine.nowIsoDate()
                                val todayAtt = attendance.filter { it.date == today }
                                item {
                                    Text("Today ($today): ${todayAtt.size} attendance entries recorded.", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                if (todayAtt.isEmpty()) {
                                    item { EmptyStateCard("No Attendance Today", "Attendance entries recorded today will appear here.") }
                                } else {
                                    items(todayAtt.take(50), key = { it.id }) { rec ->
                                        DynRowCard(
                                            title = "${rec.studentName} (${rec.className})",
                                            subtitle = rec.date,
                                            badge = rec.status,
                                            isPositive = rec.status.equals("Present", true)
                                        )
                                    }
                                }
                            }

                            PortalFeatureKey.HOMEWORK -> {
                                if (homeworkRecords.isEmpty()) {
                                    item { EmptyStateCard("No Homework Records", "Daily homework completion logs appear here.") }
                                } else {
                                    items(homeworkRecords.take(50), key = { it.id }) { hw ->
                                        val st = hw.effectiveStatus
                                        DynRowCard(
                                            title = "${hw.studentName} • ${hw.subjectName.ifBlank { hw.className }}",
                                            subtitle = "${hw.className} • ${hw.dateIso}",
                                            badge = st.labelEn,
                                            isPositive = st.defaultScore >= 80.0
                                        )
                                    }
                                }
                            }

                            PortalFeatureKey.HIFZ -> {
                                if (canCreate && onSaveHifzLesson != null) {
                                    item {
                                        Button(
                                            onClick = { showNewHifzDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy),
                                            modifier = Modifier.fillMaxWidth().testTag("dyn_add_hifz_btn")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null)
                                            Spacer(Modifier.size(6.dp))
                                            Text("Record Daily Sabak / Sabqi / Manzil")
                                        }
                                    }
                                }
                                if (hifzLessons.isEmpty()) {
                                    item { EmptyStateCard("No Hifz Records Yet", "Track daily Sabak, Sabqi, and Manzil for Hifz students.") }
                                } else {
                                    items(hifzLessons.take(50), key = { it.id }) { h ->
                                        DynRowCard(
                                            title = "${h.studentName} • ${h.dateIso}",
                                            subtitle = "Sabak: ${h.sabak.ifBlank { "—" }} • Sabqi: ${h.sabqi.ifBlank { "—" }} • Manzil: ${h.manzil.ifBlank { "—" }}",
                                            badge = h.quality,
                                            isPositive = !h.quality.contains("Needs", true)
                                        )
                                    }
                                }
                            }

                            PortalFeatureKey.EXAMS -> {
                                if (examinations.isEmpty()) {
                                    item { EmptyStateCard("No Examinations", "Configured examinations will appear here.") }
                                } else {
                                    items(examinations.take(40), key = { it.id }) { ex ->
                                        DynRowCard(
                                            title = ex.name,
                                            subtitle = "${ex.className} • ${ex.subjects.size} subjects • ${ex.academicYear}",
                                            badge = if (ex.isPublished) "Published" else "Draft",
                                            isPositive = ex.isPublished
                                        )
                                    }
                                }
                            }

                            PortalFeatureKey.RESULTS -> {
                                val finalized = ResultValidationEngine.filterEligibleResults(results)
                                if (finalized.isEmpty()) {
                                    item { EmptyStateCard("No Finalized Results", "Entered and finalized examination results appear here.") }
                                } else {
                                    items(finalized.take(50), key = { it.id }) { res ->
                                        DynRowCard(
                                            title = "${res.studentName} (${res.rollNumber})",
                                            subtitle = "${res.examName} • ${res.obtainedMarks.toInt()}/${res.totalMarks.toInt()} (${String.format(Locale.US, "%.1f%%", res.percentage)})",
                                            badge = "${res.grade} • ${res.passFailStatus}",
                                            isPositive = res.passFailStatus.equals("Pass", true)
                                        )
                                    }
                                }
                            }

                            PortalFeatureKey.AWARDS -> {
                                val eligibleClasses = ResultValidationEngine.filterEligibleClassesForAwards(classes, students, results)
                                val eligibleResults = ResultValidationEngine.filterEligibleResults(results)
                                    .sortedByDescending { it.percentage }
                                item {
                                    Text(
                                        "Classes with finalized results (${eligibleClasses.size}/${classes.size}): classes without entered results are automatically excluded.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JmbPortalPalette.mutedTextColor()
                                    )
                                }
                                if (eligibleResults.isEmpty()) {
                                    item { EmptyStateCard("No Eligible Award Rankings", "No classes currently have finalized exam results.") }
                                } else {
                                    items(eligibleResults.take(30), key = { it.id }) { res ->
                                        DynRowCard(
                                            title = "${res.studentName} (${res.className})",
                                            subtitle = "${res.examName} • ${res.obtainedMarks.toInt()}/${res.totalMarks.toInt()}",
                                            badge = String.format(Locale.US, "%.1f%% (%s)", res.percentage, res.grade),
                                            isPositive = true
                                        )
                                    }
                                }
                            }

                            PortalFeatureKey.DISCIPLINE, PortalFeatureKey.LIBRARY -> {
                                val cat = if (activeFeature == PortalFeatureKey.DISCIPLINE) ApprovalCategory.STUDENT_CORRECTION else ApprovalCategory.STAFF_REQUEST
                                val relevantTasks = tasks.filter {
                                    it.departmentName.contains(if (activeFeature == PortalFeatureKey.DISCIPLINE) "Discipline" else "Library", true)
                                }
                                if (canCreate && onSubmitApproval != null) {
                                    item {
                                        Button(
                                            onClick = { newApprovalCategory = cat },
                                            colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null)
                                            Spacer(Modifier.size(6.dp))
                                            Text(if (activeFeature == PortalFeatureKey.DISCIPLINE) "Log Conduct / Inquiry Request" else "Log Library Request")
                                        }
                                    }
                                }
                                if (relevantTasks.isEmpty()) {
                                    item { EmptyStateCard("${activeFeature.label} Ready", "Active tasks and follow-ups for ${currentPortal.name} appear here.") }
                                } else {
                                    items(relevantTasks, key = { it.id }) { task ->
                                        DynTaskCard(task = task, canEdit = canEdit, onSaveTask = onSaveTask)
                                    }
                                }
                            }

                            PortalFeatureKey.HR -> {
                                if (teachers.isEmpty()) {
                                    item { EmptyStateCard("No Faculty Records", "Teacher profiles managed by administration appear here.") }
                                } else {
                                    items(teachers, key = { it.id }) { t ->
                                        val bmp = remember(t.photoBase64) {
                                            if (t.photoBase64.isBlank()) null else ImageUtils.decodeBase64Scaled(t.photoBase64, 150)
                                        }
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                            border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                if (bmp != null) {
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = "Teacher photo of ${t.name}",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(44.dp).clip(CircleShape)
                                                    )
                                                } else if (t.photoUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = t.photoUrl,
                                                        contentDescription = "Teacher photo of ${t.name}",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(44.dp).clip(CircleShape)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(t.name, fontWeight = FontWeight.SemiBold)
                                                    Text(
                                                        listOfNotNull(t.departmentName.takeIf { it.isNotBlank() }, t.subjectSpecialty.takeIf { it.isNotBlank() }, t.teacherCode.takeIf { it.isNotBlank() }).joinToString(" • ").ifBlank { t.email },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = JmbPortalPalette.mutedTextColor()
                                                    )
                                                }
                                                StatusPill(
                                                    text = if (t.isActive) "Active" else "Inactive",
                                                    containerColor = if (t.isActive) JmbPortalPalette.SubmittedBg else JmbPortalPalette.DangerBg,
                                                    contentColor = if (t.isActive) JmbPortalPalette.SubmittedFg else JmbPortalPalette.DangerFg
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            PortalFeatureKey.APPROVALS -> {
                                if (canCreate && onSubmitApproval != null) {
                                    item {
                                        Button(
                                            onClick = { newApprovalCategory = ApprovalCategory.ADMIN_CHANGE },
                                            colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy),
                                            modifier = Modifier.fillMaxWidth().testTag("dyn_submit_approval_btn")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null)
                                            Spacer(Modifier.size(6.dp))
                                            Text("Submit Approval Request")
                                        }
                                    }
                                }
                                if (approvals.isEmpty()) {
                                    item { EmptyStateCard("No Pending Approvals", "All institutional requests are currently resolved.") }
                                } else {
                                    items(approvals, key = { it.id }) { req ->
                                        DynApprovalCard(req = req, canApprove = canApprove, onDecide = onDecideApproval)
                                    }
                                }
                            }

                            PortalFeatureKey.TASKS -> {
                                if (canCreate && onSaveTask != null) {
                                    item {
                                        Button(
                                            onClick = { showNewTaskDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy),
                                            modifier = Modifier.fillMaxWidth().testTag("dyn_add_task_btn")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null)
                                            Spacer(Modifier.size(6.dp))
                                            Text("Assign Task / Duty")
                                        }
                                    }
                                }
                                if (tasks.isEmpty()) {
                                    item { EmptyStateCard("No Assigned Tasks", "Department duties and follow-up tasks appear here.") }
                                } else {
                                    items(tasks, key = { it.id }) { task ->
                                        DynTaskCard(task = task, canEdit = canEdit, onSaveTask = onSaveTask)
                                    }
                                }
                            }

                            PortalFeatureKey.ANALYTICS -> {
                                val today = SmartAutomationEngine.nowIsoDate()
                                val snap = InstitutionalAnalyticsEngine.computeSnapshot(
                                    dateIso = today,
                                    monthPrefixIso = today.take(7),
                                    students = students,
                                    teachers = teachers,
                                    classes = classes,
                                    attendance = attendance,
                                    homework = homeworkRecords,
                                    results = results,
                                    fees = fees,
                                    approvals = approvals,
                                    tasks = tasks,
                                    portals = activePortals,
                                    departments = emptyList(),
                                    auditLogs = auditLogs
                                )
                                item {
                                    DynSummaryGrid(
                                        listOf(
                                            "Active Students" to "${snap.activeStudents} / ${snap.totalStudents}",
                                            "Daily Attendance" to (snap.dailyAttendanceRate?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"),
                                            "Homework Rate" to (snap.homeworkCompletionRate?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"),
                                            "Finalized Avg" to (snap.examAveragePercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"),
                                            "Pending Approvals" to "${snap.pendingApprovals}",
                                            "Active Tasks" to "${snap.activeTasks}",
                                        )
                                    )
                                }
                            }

                            PortalFeatureKey.DOCUMENTS -> {
                                if (studentDocuments.isEmpty()) {
                                    item { EmptyStateCard("Document Vault Empty", "Verified student admission and transfer documents appear here.") }
                                } else {
                                    items(studentDocuments.take(50), key = { it.id }) { doc ->
                                        DynRowCard(
                                            title = "${doc.studentName} • ${doc.categoryName}",
                                            subtitle = "${doc.fileName} (${doc.academicSession})",
                                            badge = doc.status.label,
                                            isPositive = doc.status.name == "VERIFIED"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewHifzDialog && onSaveHifzLesson != null) {
        var studentName by remember { mutableStateOf(students.firstOrNull()?.name.orEmpty()) }
        var sabak by remember { mutableStateOf("") }
        var sabqi by remember { mutableStateOf("") }
        var manzil by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewHifzDialog = false },
            title = { Text("Record Hifz Progress") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Student Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sabak, onValueChange = { sabak = it }, label = { Text("Sabak") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sabqi, onValueChange = { sabqi = it }, label = { Text("Sabqi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = manzil, onValueChange = { manzil = it }, label = { Text("Manzil") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (studentName.isBlank()) return@Button
                    val st = students.firstOrNull { it.name.equals(studentName.trim(), true) }
                    onSaveHifzLesson(
                        HifzLessonRecord(
                            studentId = st?.id.orEmpty(),
                            studentName = studentName.trim(),
                            rollNumber = st?.rollNumber.orEmpty(),
                            classId = st?.classId.orEmpty(),
                            className = st?.className.orEmpty(),
                            dateIso = SmartAutomationEngine.nowIsoDate(),
                            sabak = sabak.trim(),
                            sabqi = sabqi.trim(),
                            manzil = manzil.trim(),
                            teacherName = currentPortal?.departmentName.orEmpty()
                        )
                    )
                    showNewHifzDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNewHifzDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNewTaskDialog && onSaveTask != null) {
        var title by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var deadline by remember { mutableStateOf(SmartAutomationEngine.shiftDateIso(SmartAutomationEngine.nowIsoDate(), 3)) }
        AlertDialog(
            onDismissRequest = { showNewTaskDialog = false },
            title = { Text("Assign Department Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Assignee Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isBlank()) return@Button
                    onSaveTask(
                        InstitutionalTask(
                            title = title.trim(),
                            departmentId = currentPortal?.departmentId.orEmpty(),
                            departmentName = currentPortal?.departmentName.orEmpty(),
                            assignedToEmail = email.trim().lowercase(),
                            priority = TaskPriority.MEDIUM.storageValue,
                            status = TaskStatus.PENDING.storageValue,
                            deadlineIso = deadline.trim()
                        ),
                        null
                    )
                    showNewTaskDialog = false
                }) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showNewTaskDialog = false }) { Text("Cancel") } }
        )
    }

    newApprovalCategory?.let { cat ->
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newApprovalCategory = null },
            title = { Text(cat.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details *") }, modifier = Modifier.fillMaxWidth())
                    if (cat == ApprovalCategory.EXPENSE || cat == ApprovalCategory.STAFF_REQUEST) {
                        OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Amount (Rs.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isBlank() || desc.isBlank()) return@Button
                    onSubmitApproval?.invoke(
                        ApprovalRequest(
                            category = cat.storageValue,
                            title = title.trim(),
                            description = desc.trim(),
                            departmentId = currentPortal?.departmentId.orEmpty(),
                            departmentName = currentPortal?.departmentName.orEmpty(),
                            requestedByRole = "department_head",
                            amount = amountStr.toDoubleOrNull() ?: 0.0
                        )
                    )
                    newApprovalCategory = null
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { newApprovalCategory = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DynRowCard(
    title: String,
    subtitle: String,
    badge: String,
    isPositive: Boolean,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = JmbPortalPalette.headingColor())
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                }
            }
            Spacer(Modifier.size(8.dp))
            StatusPill(
                text = badge,
                containerColor = if (isPositive) JmbPortalPalette.SubmittedBg else JmbPortalPalette.DangerBg,
                contentColor = if (isPositive) JmbPortalPalette.SubmittedFg else JmbPortalPalette.DangerFg
            )
        }
    }
}

@Composable
private fun DynSummaryGrid(items: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (label, value) ->
                    Surface(
                        color = JmbPortalPalette.cardSurface(),
                        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                            Spacer(Modifier.height(4.dp))
                            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DynApprovalCard(
    req: ApprovalRequest,
    canApprove: Boolean,
    onDecide: ((ApprovalRequest, ApprovalStatus, String) -> Unit)?,
) {
    val positive = req.statusEnum == ApprovalStatus.APPROVED
    Card(
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(req.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusPill(
                    text = req.statusEnum.label,
                    containerColor = if (positive) JmbPortalPalette.SubmittedBg else JmbPortalPalette.PendingBg,
                    contentColor = if (positive) JmbPortalPalette.SubmittedFg else JmbPortalPalette.PendingFg
                )
            }
            if (req.description.isNotBlank()) {
                Text(req.description, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
            }
            if (canApprove && req.statusEnum == ApprovalStatus.PENDING && onDecide != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onDecide(req, ApprovalStatus.APPROVED, "Approved in portal") },
                        colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.SubmittedFg),
                        modifier = Modifier.weight(1f)
                    ) { Text("Approve") }
                    OutlinedButton(
                        onClick = { onDecide(req, ApprovalStatus.REJECTED, "Rejected in portal") },
                        modifier = Modifier.weight(1f)
                    ) { Text("Reject") }
                }
            }
        }
    }
}

@Composable
private fun DynTaskCard(
    task: InstitutionalTask,
    canEdit: Boolean,
    onSaveTask: ((InstitutionalTask, InstitutionalTask?) -> Unit)?,
) {
    val effective = task.effectiveStatus(SmartAutomationEngine.nowIsoDate())
    Card(
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(task.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusPill(
                    text = effective.label,
                    containerColor = if (effective == TaskStatus.COMPLETED) JmbPortalPalette.SubmittedBg else JmbPortalPalette.PendingBg,
                    contentColor = if (effective == TaskStatus.COMPLETED) JmbPortalPalette.SubmittedFg else JmbPortalPalette.PendingFg
                )
            }
            Text(
                listOfNotNull(task.departmentName.takeIf { it.isNotBlank() }, task.deadlineIso.takeIf { it.isNotBlank() }?.let { "Due: $it" }).joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = JmbPortalPalette.mutedTextColor()
            )
            if (canEdit && effective != TaskStatus.COMPLETED && onSaveTask != null) {
                OutlinedButton(
                    onClick = {
                        onSaveTask(task.copy(status = TaskStatus.COMPLETED.storageValue, progressPercent = 100), task)
                    }
                ) { Text("Mark Completed") }
            }
        }
    }
}

package com.example.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecord
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.data.model.HomeworkAssignment
import com.example.data.model.HomeworkStatus
import com.example.data.model.ReportDataHelpers
import com.example.data.model.RewardScoringConfig
import com.example.data.model.Student
import com.example.data.model.StudentBehaviourRecord
import com.example.data.model.StudentCleanlinessRecord
import com.example.ui.components.PrimaryBlueButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.components.formatAmount
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.urduAwareFontFamily
import java.util.Locale

data class StudentPortalMetricsSummary(
    val attendancePercent: Double?,
    val attendanceMarkedCount: Int,
    val attendancePresentCount: Int,
    val homeworkPercent: Double?,
    val homeworkRecordsCount: Int,
    val homeworkCompleteCount: Int,
    val homeworkPartialCount: Int,
    val homeworkNotDoneCount: Int,
    val behaviourPercent: Double?,
    val cleanlinessPercent: Double?,
    val publishedResultsCount: Int,
    val latestExamName: String?,
    val latestExamPercent: Double?,
    val pendingFeeAmount: Double,
    val unpaidVouchersCount: Int,
)

fun computeStudentPortalSnapshot(
    student: Student,
    attendance: List<AttendanceRecord>,
    fees: List<FeeRecord>,
    results: List<ExamResult>,
    homeworkRecords: List<DailyHomeworkRecord>,
    behaviourRecords: List<StudentBehaviourRecord>,
    cleanlinessRecords: List<StudentCleanlinessRecord>,
    scoringConfig: RewardScoringConfig = RewardScoringConfig(),
): StudentPortalMetricsSummary {
    val stAtt = attendance.filter { it.studentId == student.id }
    val presentCount = stAtt.count { it.status.equals("Present", ignoreCase = true) }
    val attPct = if (stAtt.isEmpty()) null else (presentCount.toDouble() / stAtt.size) * 100.0

    val stHw = homeworkRecords.filter { it.studentId == student.id }
    val hwPct = ReportDataHelpers.computeHomeworkPercent(stHw, scoringConfig)
    val hwComplete = stHw.count { it.effectiveStatus == HomeworkStatus.COMPLETE }
    val hwPartial = stHw.count { it.effectiveStatus == HomeworkStatus.PARTIAL }
    val hwNotDone = stHw.count { it.effectiveStatus == HomeworkStatus.NOT_DONE }

    val stBeh = behaviourRecords.filter { it.studentId == student.id }
    val behPct = ReportDataHelpers.computeConductPercent(stBeh.map { it.rating }, scoringConfig)

    val stCln = cleanlinessRecords.filter { it.studentId == student.id }
    val clnPct = ReportDataHelpers.computeConductPercent(stCln.map { it.rating }, scoringConfig)

    val stPublished = results.filter { it.studentId == student.id && it.isPublished }
        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
    val latestRes = stPublished.firstOrNull()

    val stFees = fees.filter { it.studentId == student.id }
    val pendingFee = stFees.sumOf { it.pendingAmount }
    val unpaidCount = stFees.count { !it.status.equals("Paid", ignoreCase = true) && it.pendingAmount > 0.0 }

    return StudentPortalMetricsSummary(
        attendancePercent = attPct,
        attendanceMarkedCount = stAtt.size,
        attendancePresentCount = presentCount,
        homeworkPercent = hwPct,
        homeworkRecordsCount = stHw.size,
        homeworkCompleteCount = hwComplete,
        homeworkPartialCount = hwPartial,
        homeworkNotDoneCount = hwNotDone,
        behaviourPercent = behPct,
        cleanlinessPercent = clnPct,
        publishedResultsCount = stPublished.size,
        latestExamName = latestRes?.examName?.takeIf { it.isNotBlank() },
        latestExamPercent = latestRes?.takeIf { it.totalMarks > 0.0 }?.percentage,
        pendingFeeAmount = pendingFee,
        unpaidVouchersCount = unpaidCount,
    )
}

fun buildStudentPortalInviteText(
    student: Student,
    accessCode: String,
    instituteName: String = "Jamiah Muhammadia Badaria",
): String = buildString {
    appendLine(instituteName.ifBlank { "Jamiah Muhammadia Badaria" })
    appendLine("Student Portal Login Details")
    appendLine("------------------------------")
    appendLine("Student: ${student.name}")
    if (student.fatherName.isNotBlank()) appendLine("Father: ${student.fatherName}")
    if (student.className.isNotBlank()) appendLine("Class: ${student.className}")
    appendLine("Roll Number: ${student.rollNumber}")
    appendLine("Username: ${student.username}")
    appendLine("Access Code: ${accessCode.ifBlank { "123456" }}")
    if (student.linkedEmail.isNotBlank()) appendLine("Linked Google Email: ${student.linkedEmail}")
    appendLine("Status: ${if (student.isActive) "Active" else "Disabled"}")
    appendLine("Open the JMB app -> Student Portal to view attendance, homework, documents, fees, and published results.")
}.trimEnd()

fun copyStudentPortalInvite(
    context: Context,
    student: Student,
    accessCode: String,
    instituteName: String = "Jamiah Muhammadia Badaria",
) {
    val text = buildStudentPortalInviteText(student, accessCode, instituteName)
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Student Portal Invite", text))
    Toast.makeText(context, "Copied portal invite for ${student.name}", Toast.LENGTH_SHORT).show()
}

fun shareStudentPortalInvite(
    context: Context,
    student: Student,
    accessCode: String,
    instituteName: String = "Jamiah Muhammadia Badaria",
) {
    val text = buildStudentPortalInviteText(student, accessCode, instituteName)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "$instituteName • Student Portal Login (${student.rollNumber})")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Share Student Portal Login"))
    }.onFailure {
        copyStudentPortalInvite(context, student, accessCode, instituteName)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminStudentPortalPreviewDialog(
    student: Student,
    accessCode: String,
    instituteName: String,
    docCompletionPercent: Int,
    docCount: Int,
    attendance: List<AttendanceRecord>,
    fees: List<FeeRecord>,
    results: List<ExamResult>,
    homeworkRecords: List<DailyHomeworkRecord>,
    homeworkAssignments: List<HomeworkAssignment>,
    behaviourRecords: List<StudentBehaviourRecord>,
    cleanlinessRecords: List<StudentCleanlinessRecord>,
    scoringConfig: RewardScoringConfig,
    onDismiss: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenIdCard: () -> Unit,
    onEditCredentials: () -> Unit,
) {
    val context = LocalContext.current
    val summary = remember(
        student, attendance, fees, results, homeworkRecords, behaviourRecords, cleanlinessRecords, scoringConfig
    ) {
        computeStudentPortalSnapshot(
            student = student,
            attendance = attendance,
            fees = fees,
            results = results,
            homeworkRecords = homeworkRecords,
            behaviourRecords = behaviourRecords,
            cleanlinessRecords = cleanlinessRecords,
            scoringConfig = scoringConfig,
        )
    }
    val studentHw = remember(student.id, homeworkRecords) {
        homeworkRecords.filter { it.studentId == student.id }.sortedByDescending { it.dateIso }.take(5)
    }
    val classAssignments = remember(student.classId, student.className, homeworkAssignments) {
        homeworkAssignments.filter {
            (student.classId.isNotBlank() && it.classId == student.classId) ||
                (student.className.isNotBlank() && it.className.equals(student.className, ignoreCase = true))
        }.sortedByDescending { it.dueDateIso }.take(4)
    }
    val publishedResults = remember(student.id, results) {
        results.filter { it.studentId == student.id && it.isPublished }
            .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            .take(4)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(22.dp))
                Text(
                    text = "Student Portal Preview",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("admin_student_portal_preview_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Identity banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudentAvatar(
                                name = student.name,
                                photoBase64 = student.photoBase64,
                                photoUrl = student.photoUrl,
                                size = 58.dp,
                                borderWidth = 2.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Roll ${student.rollNumber} • ${student.className.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFDCEAFE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${student.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE68A),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                text = if (student.isActive) "Portal Active" else "Portal Disabled",
                                containerColor = if (student.isActive) StatusPresentBg else StatusAbsentBg,
                                contentColor = if (student.isActive) StatusPresent else StatusAbsent
                            )
                            StatusPill(
                                text = if (student.studentUid.isNotBlank()) "Device Linked" else "Not Linked",
                                containerColor = if (student.studentUid.isNotBlank()) Color(0xFFDBEAFE) else StatusLeaveBg,
                                contentColor = if (student.studentUid.isNotBlank()) RoyalBlue else StatusLeave
                            )
                            StatusPill(
                                text = "Read-Only View",
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White
                            )
                        }
                    }
                }

                // 4 Real Monthly / Overall Summary Bars
                Text(
                    text = "Portal Performance Summary",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PortalMiniProgressTile(
                            label = "Attendance",
                            percent = summary.attendancePercent,
                            subtitle = if (summary.attendanceMarkedCount > 0) "${summary.attendancePresentCount}/${summary.attendanceMarkedCount} present" else "No records",
                            accent = PrimaryBlue,
                            modifier = Modifier.weight(1f)
                        )
                        PortalMiniProgressTile(
                            label = "Homework",
                            percent = summary.homeworkPercent,
                            subtitle = if (summary.homeworkRecordsCount > 0) "${summary.homeworkCompleteCount}C • ${summary.homeworkPartialCount}P • ${summary.homeworkNotDoneCount}N" else "No records",
                            accent = Color(0xFF0D9488),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PortalMiniProgressTile(
                            label = "Behaviour",
                            percent = summary.behaviourPercent,
                            subtitle = if (summary.behaviourPercent != null) "اخلاق و نظم" else "No records",
                            accent = Color(0xFF7C3AED),
                            modifier = Modifier.weight(1f)
                        )
                        PortalMiniProgressTile(
                            label = "Cleanliness",
                            percent = summary.cleanlinessPercent,
                            subtitle = if (summary.cleanlinessPercent != null) "صفائی" else "No records",
                            accent = Color(0xFFD97706),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Fee & Docs row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, BlueSemantic.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (summary.pendingFeeAmount > 0) StatusWarning else StatusPresent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text("Pending Fee", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = formatAmount(summary.pendingFeeAmount),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, BlueSemantic.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = BlueSemantic.cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text("Documents", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "$docCompletionPercent% ($docCount)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Recent 3-status homework
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, BlueSemantic.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(17.dp))
                            Text("Recent Homework (3-Status)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        if (studentHw.isEmpty() && classAssignments.isEmpty()) {
                            Text(
                                "No homework records or class assignments yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            studentHw.forEach { hw ->
                                val st = hw.effectiveStatus
                                val (bg, fg) = homeworkStatusColors(st)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hw.subjectName.ifBlank { "Homework" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = hw.dateIso,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(text = "${st.labelUrdu} (${scoringConfig.homeworkScoreFor(st).toInt()}%)", containerColor = bg, contentColor = fg)
                                }
                            }
                            if (classAssignments.isNotEmpty()) {
                                HorizontalDivider(color = BlueSemantic.divider, modifier = Modifier.padding(vertical = 2.dp))
                                Text(
                                    text = "Class Assignments (${classAssignments.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                classAssignments.forEach { a ->
                                    Text(
                                        text = "• ${a.title.ifBlank { a.subjectName }} — Due ${a.dueDateIso}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Published Exam Results
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, BlueSemantic.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Assessment, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(17.dp))
                            Text(
                                text = "Published Results (${summary.publishedResultsCount})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (publishedResults.isEmpty()) {
                            Text(
                                "No published exam results visible in this student's portal yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            publishedResults.forEach { res ->
                                val isPass = res.passFailStatus.equals("Pass", ignoreCase = true)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = res.examName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatAmount(res.obtainedMarks)}/${formatAmount(res.totalMarks)} • ${String.format(Locale.US, "%.1f%%", res.percentage)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = "${res.grade} • ${res.passFailStatus}",
                                        containerColor = if (isPass) StatusPresentBg else StatusAbsentBg,
                                        contentColor = if (isPass) StatusPresent else StatusAbsent
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Admin Actions for this student's portal
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { shareStudentPortalInvite(context, student, accessCode, instituteName) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("portal_preview_share_login_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Login")
                    }
                    OutlinedButton(
                        onClick = { copyStudentPortalInvite(context, student, accessCode, instituteName) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("portal_preview_copy_login_btn")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Invite")
                    }
                    OutlinedButton(
                        onClick = onOpenDocuments,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("portal_preview_docs_btn")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Docs")
                    }
                    OutlinedButton(
                        onClick = onOpenIdCard,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("portal_preview_id_card_btn")
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ID / QR")
                    }
                }
            }
        },
        confirmButton = {
            PrimaryBlueButton(
                text = "Credentials",
                icon = Icons.Rounded.Key,
                onClick = onEditCredentials,
                modifier = Modifier.testTag("portal_preview_edit_credentials_btn")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close")
            }
        }
    )
}

@Composable
fun PortalMiniProgressTile(
    label: String,
    percent: Double?,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = percent?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (percent != null) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { ((percent ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (percent != null) accent else MaterialTheme.colorScheme.surfaceContainerHighest,
                trackColor = accent.copy(alpha = 0.14f)
            )
            Text(
                text = if (percent != null) subtitle else "No Data",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = if (percent != null) urduAwareFontFamily(subtitle, MaterialTheme.typography.labelSmall.fontFamily) else MaterialTheme.typography.labelSmall.fontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun homeworkStatusColors(status: HomeworkStatus): Pair<Color, Color> = when (status) {
    HomeworkStatus.COMPLETE -> StatusPresentBg to StatusPresent
    HomeworkStatus.PARTIAL -> StatusWarningBg to StatusWarning
    HomeworkStatus.NOT_DONE -> StatusAbsentBg to StatusAbsent
}

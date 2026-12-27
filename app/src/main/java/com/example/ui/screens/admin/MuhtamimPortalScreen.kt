package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Approval
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.ApprovalRequest
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.Department
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.data.model.InstituteClass
import com.example.data.model.InstitutionalAnalyticsEngine
import com.example.data.model.InstitutionalAuditLog
import com.example.data.model.InstitutionalTask
import com.example.data.model.ManagementPortal
import com.example.data.model.SmartAutomationEngine
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import java.util.Locale

/**
 * Executive Head of Madrasah / Muhtamim Portal.
 * Provides full authorized institutional visibility and workflows in the official JMB Navy & Gold theme.
 */
@Composable
fun MuhtamimPortalScreen(
    displayName: String,
    instituteName: String = "Jamiah Muhammadia Badaria",
    students: List<Student>,
    teachers: List<Teacher>,
    classes: List<InstituteClass>,
    departments: List<Department>,
    portals: List<ManagementPortal>,
    attendance: List<AttendanceRecord>,
    homework: List<DailyHomeworkRecord>,
    results: List<ExamResult>,
    fees: List<FeeRecord>,
    approvals: List<ApprovalRequest>,
    tasks: List<InstitutionalTask>,
    announcements: List<Announcement>,
    auditLogs: List<InstitutionalAuditLog>,
    onDecideApproval: (ApprovalRequest, ApprovalStatus, String) -> Unit,
    onSubmitApproval: ((ApprovalRequest) -> Unit)? = null,
    onSignOut: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    isBusy: Boolean = false,
) {
    var selectedSection by remember { mutableStateOf("overview") }
    val todayIso = remember { SmartAutomationEngine.nowIsoDate() }
    val monthIso = remember(todayIso) { todayIso.take(7) }

    val snapshot = remember(
        todayIso, monthIso, students, teachers, classes, attendance, homework,
        results, fees, approvals, tasks, portals, departments, auditLogs
    ) {
        InstitutionalAnalyticsEngine.computeSnapshot(
            dateIso = todayIso,
            monthPrefixIso = monthIso,
            students = students,
            teachers = teachers,
            classes = classes,
            attendance = attendance,
            homework = homework,
            results = results,
            fees = fees,
            approvals = approvals,
            tasks = tasks,
            portals = portals,
            departments = departments,
            auditLogs = auditLogs
        )
    }

    val navItems = listOf(
        JmbNavEntry("overview", "Overview", Icons.Rounded.Dashboard, "muh_nav_overview") { selectedSection = "overview" },
        JmbNavEntry("students", "Students", Icons.Rounded.Groups, "muh_nav_students") { selectedSection = "students" },
        JmbNavEntry("teachers", "Faculty", Icons.Rounded.School, "muh_nav_teachers") { selectedSection = "teachers" },
        JmbNavEntry("departments", "Departments", Icons.Rounded.Apartment, "muh_nav_departments") { selectedSection = "departments" },
        JmbNavEntry("attendance", "Attendance", Icons.Rounded.EventAvailable, "muh_nav_attendance") { selectedSection = "attendance" },
        JmbNavEntry("finance", "Finance", Icons.Rounded.AccountBalanceWallet, "muh_nav_finance") { selectedSection = "finance" },
        JmbNavEntry("approvals", "Approvals (${snapshot.pendingApprovals})", Icons.Rounded.Approval, "muh_nav_approvals") { selectedSection = "approvals" },
        JmbNavEntry("reports", "Reports", Icons.Rounded.Assessment, "muh_nav_reports") { selectedSection = "reports" },
        JmbNavEntry("announcements", "Notices", Icons.Rounded.Campaign, "muh_nav_announcements") { selectedSection = "announcements" },
        JmbNavEntry("activity", "Activity", Icons.Rounded.History, "muh_nav_activity") { selectedSection = "activity" },
    )

    JmbPortalShell(
        portalTitle = "Muhtamim Executive Portal",
        instituteName = instituteName,
        instituteUrduName = "جامعہ محمدیہ بدریہ — دفترِ مہتمم",
        tagline = "Institutional Leadership & Academic Excellence",
        adminLabel = displayName.ifBlank { "Muhtamim" },
        navItems = navItems,
        selectedNavId = selectedSection,
        onBack = onSignOut,
        onRefresh = onRefresh,
        isBusy = isBusy,
        screenTestTag = "muhtamim_portal_screen"
    ) {
        when (selectedSection) {
            "overview" -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.TopBarNavy),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Assalamu Alaikum, ${displayName.ifBlank { "Muhtamim" }}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = JmbPortalPalette.WarmGold)
                            Text("Live Institutional Snapshot • $todayIso", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.surface)
                        }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExecKpiCard("Students", "${snapshot.totalStudents}", "${snapshot.activeStudents} active", Modifier.weight(1f))
                        ExecKpiCard("Active Faculty", "${snapshot.activeTeachers}", "${snapshot.totalClasses} classes", Modifier.weight(1f))
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val attText = snapshot.dailyAttendanceRate?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"
                        ExecKpiCard("Today Attendance", attText, "${snapshot.attendanceMarkedClasses}/${snapshot.attendanceTotalClasses} classes marked", Modifier.weight(1f))
                        val hwText = snapshot.homeworkCompletionRate?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"
                        ExecKpiCard("Homework Rate", hwText, "Month: $monthIso", Modifier.weight(1f))
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExecKpiCard("Fee Collected", String.format(Locale.US, "Rs. %,.0f", snapshot.feeCollected), "Outstanding: Rs. ${String.format(Locale.US, "%,.0f", snapshot.feeOutstanding)}", Modifier.weight(1f))
                        val examText = snapshot.examAveragePercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"
                        ExecKpiCard("Exam Average", examText, "${snapshot.finalizedResultsCount} finalized results", Modifier.weight(1f))
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExecKpiCard("Departments", "${snapshot.departmentCount}", "${snapshot.activePortals} active portals", Modifier.weight(1f))
                        ExecKpiCard("Workflows", "${snapshot.pendingApprovals} Pending", "${snapshot.overdueTasks} overdue tasks", Modifier.weight(1f))
                    }
                }
            }

            "students" -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
                if (students.isEmpty()) item { EmptyStateCard("No Students Found", "Enrolled students will appear here.") }
                items(students.take(80), key = { it.id }) { st ->
                    ExecSimpleRow(title = st.name, subtitle = "${st.className} • Roll: ${st.rollNumber}", badge = if (st.isActive) "Active" else "Inactive")
                }
            }

            "teachers" -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
                if (teachers.isEmpty()) item { EmptyStateCard("No Faculty Records", "Active teachers will appear here.") }
                items(teachers, key = { it.id }) { t ->
                    ExecSimpleRow(title = t.name, subtitle = "${t.subjectSpecialty.ifBlank { "Faculty" }} • ${t.departmentName.ifBlank { "Academic" }}", badge = t.employmentStatus.ifBlank { if (t.isActive) "Active" else "Inactive" })
                }
            }

            "departments" -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
                if (departments.isEmpty()) item { EmptyStateCard("No Departments", "Institutional departments will appear here.") }
                items(departments, key = { it.id }) { d ->
                    ExecSimpleRow(title = d.name, subtitle = "Head: ${d.headName.ifBlank { d.headEmail.ifBlank { "Unassigned" } }} • ${d.memberEmails.size} staff", badge = if (d.isActive) "Active" else "Inactive")
                }
            }

            "attendance" -> {
                val digest = remember(todayIso, classes, students, attendance) {
                    SmartAutomationEngine.computeDailyDigest(todayIso, classes, students, attendance, emptyList())
                }
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
                    item {
                        ExecKpiCard("Attendance Compliance ($todayIso)", "${digest.markedClasses}/${digest.totalClasses} Marked", "Present: ${digest.totalPresent} • Absent: ${digest.totalAbsent} • Leave: ${digest.totalLeave}")
                    }
                    items(digest.classSummaries, key = { it.classId }) { cs ->
                        ExecSimpleRow(
                            title = cs.className,
                            subtitle = "P: ${cs.presentCount} • A: ${cs.absentCount} • L: ${cs.leaveCount} / ${cs.totalStudents}",
                            badge = if (cs.isFinalized) "Marked" else "Pending"
                        )
                    }
                }
            }

            "finance" -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
                item {
                    ExecKpiCard("Institutional Fee Summary", String.format(Locale.US, "Collected: Rs. %,.0f", snapshot.feeCollected), String.format(Locale.US, "Outstanding: Rs. %,.0f", snapshot.feeOutstanding))
                }
                items(fees.take(60), key = { it.id }) { fee ->
                    val due = SmartAutomationEngine.computeFeeOutstanding(fee)
                    ExecSimpleRow(title = "${fee.studentName} (${fee.rollNumber})", subtitle = "${fee.className} • ${fee.title.ifBlank { fee.feeType }}", badge = if (due > 0.01) String.format(Locale.US, "Due Rs. %,.0f", due) else "Paid")
                }
            }

            "approvals" -> AdminApprovalsScreen(
                approvals = approvals,
                departments = departments,
                isBusy = false,
                canDecide = true,
                actorRole = "muhtamim",
                instituteName = instituteName,
                onSubmitApproval = onSubmitApproval,
                onDecideApproval = onDecideApproval,
                onBack = { selectedSection = "overview" }
            )

            "reports" -> AdminInstitutionalAnalyticsScreen(
                students = students,
                teachers = teachers,
                classes = classes,
                attendance = attendance,
                homework = homework,
                results = results,
                fees = fees,
                approvals = approvals,
                tasks = tasks,
                portals = portals,
                departments = departments,
                auditLogs = auditLogs,
                instituteName = instituteName,
                onBack = { selectedSection = "overview" },
                onRefresh = onRefresh
            )

            "announcements" -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
                if (announcements.isEmpty()) item { EmptyStateCard("No Announcements", "Official institutional announcements appear here.") }
                items(announcements, key = { it.id }) { ann ->
                    ExecSimpleRow(title = ann.title, subtitle = ann.message, badge = ann.priority)
                }
            }

            else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())) {
                if (auditLogs.isEmpty()) item { EmptyStateCard("No Activity Logged", "Institutional activity logs will appear here.") }
                items(auditLogs.take(60), key = { it.id }) { log ->
                    ExecSimpleRow(title = log.action, subtitle = "${log.summary} (${log.actorEmail})", badge = log.entityType)
                }
            }
        }
    }
}

@Composable
private fun ExecKpiCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(
        color = JmbPortalPalette.cardSurface(),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
        }
    }
}

@Composable
private fun ExecSimpleRow(title: String, subtitle: String, badge: String) {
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
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = JmbPortalPalette.headingColor())
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                }
            }
            StatusPill(badge, JmbPortalPalette.CheckedBg, JmbPortalPalette.CheckedFg)
        }
    }
}

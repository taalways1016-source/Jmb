package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ApprovalRequest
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
import java.util.Locale

@Composable
fun AdminInstitutionalAnalyticsScreen(
    students: List<Student>,
    teachers: List<Teacher>,
    classes: List<InstituteClass>,
    attendance: List<AttendanceRecord>,
    homework: List<DailyHomeworkRecord>,
    results: List<ExamResult>,
    fees: List<FeeRecord>,
    approvals: List<ApprovalRequest>,
    tasks: List<InstitutionalTask>,
    portals: List<ManagementPortal>,
    departments: List<Department>,
    auditLogs: List<InstitutionalAuditLog>,
    instituteName: String = "Jamiah Muhammadia Badaria",
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    val todayIso = remember { SmartAutomationEngine.nowIsoDate() }
    var periodMode by remember { mutableStateOf("MONTH") } // TODAY | MONTH | ALL
    val monthFilter = when (periodMode) {
        "TODAY" -> todayIso
        "MONTH" -> todayIso.take(7)
        else -> ""
    }

    val snapshot = remember(
        todayIso, monthFilter, students, teachers, classes, attendance, homework,
        results, fees, approvals, tasks, portals, departments, auditLogs
    ) {
        InstitutionalAnalyticsEngine.computeSnapshot(
            dateIso = todayIso,
            monthPrefixIso = monthFilter,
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

    JmbPortalShell(
        portalTitle = "Institutional Analytics",
        instituteName = instituteName,
        tagline = "Real Data-Driven Performance Metrics",
        navItems = listOf(
            JmbNavEntry("kpi", "Overview", Icons.Rounded.Analytics, "ana_tab_kpi") {},
        ),
        selectedNavId = "kpi",
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "admin_analytics_screen"
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = periodMode == "TODAY", onClick = { periodMode = "TODAY" }, label = { Text("Today ($todayIso)") })
                    FilterChip(selected = periodMode == "MONTH", onClick = { periodMode = "MONTH" }, label = { Text("This Month (${todayIso.take(7)})") })
                    FilterChip(selected = periodMode == "ALL", onClick = { periodMode = "ALL" }, label = { Text("All Time") })
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsTile("Total Students", "${snapshot.totalStudents}", "${snapshot.activeStudents} active", Modifier.weight(1f))
                    AnalyticsTile("Active Teachers", "${snapshot.activeTeachers}", "${snapshot.totalClasses} classes", Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsTile(
                        "Daily Attendance",
                        snapshot.dailyAttendanceRate?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—",
                        "${snapshot.attendanceMarkedClasses}/${snapshot.attendanceTotalClasses} classes marked",
                        Modifier.weight(1f)
                    )
                    AnalyticsTile(
                        "Homework Rate",
                        snapshot.homeworkCompletionRate?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—",
                        "From real entries only",
                        Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsTile(
                        "Fee Collected",
                        String.format(Locale.US, "Rs. %,.0f", snapshot.feeCollected),
                        "All recorded payments",
                        Modifier.weight(1f)
                    )
                    AnalyticsTile(
                        "Fee Outstanding",
                        String.format(Locale.US, "Rs. %,.0f", snapshot.feeOutstanding),
                        "Unpaid & partial balances",
                        Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsTile(
                        "Exam Average",
                        snapshot.examAveragePercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—",
                        "${snapshot.finalizedResultsCount} finalized result(s)",
                        Modifier.weight(1f)
                    )
                    AnalyticsTile(
                        "Operations",
                        "${snapshot.pendingApprovals} Approvals",
                        "${snapshot.overdueTasks} overdue / ${snapshot.activeTasks} active tasks",
                        Modifier.weight(1f)
                    )
                }
            }

            item {
                Text("Department Activity Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
            }
            if (snapshot.departmentActivityCounts.isEmpty()) {
                item {
                    EmptyStateCard("No Department Activity Yet", "Real activity counts appear automatically as staff use departments and portals.")
                }
            } else {
                val maxAct = snapshot.departmentActivityCounts.maxOf { it.second }.coerceAtLeast(1)
                items(snapshot.departmentActivityCounts, key = { it.first }) { (dept, count) ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(dept, fontWeight = FontWeight.SemiBold)
                                Text("$count logged actions", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                            }
                            LinearProgressIndicator(progress = { (count.toFloat() / maxAct.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsTile(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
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

package com.example.ui.screens.admin

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceReminderSchedule
import com.example.data.model.DeadlineSettlementLog
import com.example.data.model.FeeReminderConfig
import com.example.data.model.InstituteClass
import com.example.data.model.NotificationCategory
import com.example.data.model.NotificationPriority
import com.example.data.model.SmartNotification
import com.example.notifications.JmbNotificationHelper
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.JmbDateHelpers
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.UrduNastaliqFamily
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminNotificationsScreen(
    notifications: List<SmartNotification>,
    schedules: List<AttendanceReminderSchedule>,
    settlements: List<DeadlineSettlementLog>,
    feeConfig: FeeReminderConfig,
    classes: List<InstituteClass>,
    onMarkRead: (String, Boolean) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onSaveSchedule: (AttendanceReminderSchedule) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSaveSettlement: (DeadlineSettlementLog) -> Unit,
    onSaveFeeConfig: (FeeReminderConfig) -> Unit,
    onRunSmartChecksNow: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    isBusy: Boolean = false,
    instituteName: String = "Jamiah Muhammadia Badaria (JMB)",
    adminLabel: String = "Admin",
    onRefresh: (() -> Unit)? = null,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val isDark = LocalThemeController.current.isDarkTheme
    var activeTab by remember { mutableIntStateOf(0) } // 0=Center, 1=Scheduler, 2=Settlements, 3=Fee Rules
    var categoryFilter by remember { mutableStateOf("ALL") }
    var unreadOnly by remember { mutableStateOf(false) }
    var hasPushPerm by remember { mutableStateOf(JmbNotificationHelper.hasNotificationPermission(context)) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<AttendanceReminderSchedule?>(null) }
    var showExtendDialog by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPushPerm = granted
        Toast.makeText(
            context,
            if (granted) "Push notifications enabled!" else "Notifications remain available inside JMB Center.",
            Toast.LENGTH_SHORT
        ).show()
    }

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
    val urgentCount = remember(notifications) {
        notifications.count { it.priorityEnum == NotificationPriority.URGENT && !it.isRead }
    }
    val activeSchedulesCount = remember(schedules) { schedules.count { it.isEnabled } }

    val filteredNotifications = remember(notifications, categoryFilter, unreadOnly) {
        notifications.filter { n ->
            val catOk = categoryFilter == "ALL" || n.category == categoryFilter
            val readOk = !unreadOnly || !n.isRead
            catOk && readOk
        }
    }

    if (showScheduleDialog) {
        AttendanceScheduleEditorDialog(
            initial = editingSchedule,
            classes = classes,
            onDismiss = { showScheduleDialog = false; editingSchedule = null },
            onSave = {
                onSaveSchedule(it)
                showScheduleDialog = false
                editingSchedule = null
            }
        )
    }

    if (showExtendDialog) {
        DeadlineSettlementDialog(
            classes = classes,
            defaultDeadline = schedules.firstOrNull()?.deadlineTime ?: "09:00",
            onDismiss = { showExtendDialog = false },
            onSave = {
                onSaveSettlement(it)
                showExtendDialog = false
            }
        )
    }

    val navItems = remember(unreadCount) {
        listOf(
            JmbNavEntry(
                id = "0",
                label = "Inbox ($unreadCount)",
                icon = Icons.Rounded.NotificationsActive,
                testTag = "notif_tab_inbox",
                onClick = { activeTab = 0 }
            ),
            JmbNavEntry(
                id = "1",
                label = "Scheduler",
                icon = Icons.Rounded.Schedule,
                testTag = "notif_tab_scheduler",
                onClick = { activeTab = 1 }
            ),
            JmbNavEntry(
                id = "2",
                label = "History",
                icon = Icons.Rounded.History,
                testTag = "notif_tab_settlements",
                onClick = { activeTab = 2 }
            ),
            JmbNavEntry(
                id = "3",
                label = "Fee Rules",
                icon = Icons.Rounded.Payments,
                testTag = "notif_tab_fee_rules",
                onClick = { activeTab = 3 }
            ),
        )
    }

    JmbPortalShell(
        portalTitle = "Smart Notifications • سمارٹ اطلاعات",
        instituteName = instituteName,
        adminLabel = adminLabel,
        navItems = navItems,
        selectedNavId = activeTab.toString(),
        isBusy = isBusy,
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "admin_notifications_screen",
    ) { _ ->
        when (activeTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            JmbReferenceKpiCard(
                                value = "$unreadCount",
                                label = "Unread Alerts",
                                icon = Icons.Rounded.MarkEmailUnread,
                                iconTint = PrimaryBlue,
                                modifier = Modifier.weight(1f)
                            )
                            JmbReferenceKpiCard(
                                value = "$urgentCount",
                                label = "Urgent Unread",
                                icon = Icons.Rounded.Warning,
                                iconTint = StatusAbsent,
                                modifier = Modifier.weight(1f)
                            )
                            JmbReferenceKpiCard(
                                value = "$activeSchedulesCount",
                                label = "Active Schedules",
                                icon = Icons.Rounded.Alarm,
                                iconTint = JmbPortalPalette.RichGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (!hasPushPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                border = BorderStroke(1.dp, JmbPortalPalette.RichGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(JmbPortalPalette.PendingBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = JmbPortalPalette.PendingFg,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = "Enable Android push alerts for live background notifications.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JmbPortalPalette.headingColor(),
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    JmbGoldButton(
                                        text = "Allow",
                                        onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JmbNavyButton(
                                text = "Run Checks Now",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = onRunSmartChecksNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("notif_run_checks_btn")
                            )
                            OutlinedButton(
                                enabled = unreadCount > 0,
                                onClick = { onMarkAllRead(notifications.filter { !it.isRead }.map { it.id }) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("notif_mark_all_read_btn")
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Mark All Read", maxLines = 1, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = categoryFilter == "ALL",
                                onClick = { categoryFilter = "ALL" },
                                label = { Text("All (${notifications.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                                    selectedLabelColor = PureWhite
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = unreadOnly,
                                onClick = { unreadOnly = !unreadOnly },
                                label = { Text("Unread ($unreadCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JmbPortalPalette.WarmGold,
                                    selectedLabelColor = JmbPortalPalette.SidebarNavy
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            NotificationCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = categoryFilter == cat.storageValue,
                                    onClick = { categoryFilter = cat.storageValue },
                                    label = { Text(cat.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                                        selectedLabelColor = PureWhite
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    if (filteredNotifications.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Notifications",
                                subtitle = "Tap 'Run Checks Now' to evaluate today's attendance deadlines, yesterday's absentees, and due fees."
                            )
                        }
                    } else {
                        items(filteredNotifications, key = { it.id.ifBlank { it.dedupeKey } }) { item ->
                            val isUrgent = item.priorityEnum == NotificationPriority.URGENT
                            val accent = when {
                                isUrgent -> StatusAbsent
                                item.priorityEnum == NotificationPriority.HIGH -> StatusWarning
                                else -> PrimaryBlue
                            }
                            val badgeBg = when {
                                isUrgent -> JmbPortalPalette.DangerBg
                                item.priorityEnum == NotificationPriority.HIGH -> JmbPortalPalette.PendingBg
                                else -> JmbPortalPalette.CheckedBg
                            }
                            val badgeFg = when {
                                isUrgent -> JmbPortalPalette.DangerFg
                                item.priorityEnum == NotificationPriority.HIGH -> JmbPortalPalette.PendingFg
                                else -> JmbPortalPalette.CheckedFg
                            }
                            val cardBg = if (isDark) {
                                JmbPortalPalette.cardSurface()
                            } else when {
                                isUrgent -> Color(0xFFFFF5F5)
                                !item.isRead -> Color(0xFFF5F9FF)
                                else -> PureWhite
                            }

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = cardBg),
                                border = BorderStroke(
                                    1.dp,
                                    if (!item.isRead) accent.copy(alpha = 0.55f) else JmbPortalPalette.cardBorder()
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (!item.isRead) 3.dp else 1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notif_card_${item.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(if (!item.isRead) accent else JmbPortalPalette.mutedTextColor().copy(alpha = 0.4f))
                                            )
                                            JmbStatusBadge(
                                                text = item.categoryEnum.label,
                                                backgroundColor = badgeBg,
                                                foregroundColor = badgeFg
                                            )
                                            if (isUrgent) {
                                                JmbStatusBadge(
                                                    text = "URGENT",
                                                    backgroundColor = StatusAbsent,
                                                    foregroundColor = PureWhite
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onDeleteNotification(item.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Delete alert",
                                                tint = JmbPortalPalette.mutedTextColor(),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = JmbPortalPalette.headingColor()
                                    )
                                    if (item.titleUrdu.isNotBlank()) {
                                        Text(
                                            text = item.titleUrdu,
                                            fontFamily = UrduNastaliqFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDark) JmbPortalPalette.SoftGoldText else PrimaryBlue,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = item.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JmbPortalPalette.headingColor().copy(alpha = 0.88f)
                                    )

                                    HorizontalDivider(color = JmbPortalPalette.cardBorder())

                                    val timeStr = item.createdAt?.toDate()?.let {
                                        SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(it)
                                    } ?: item.dateIso
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$timeStr • ${item.deliveryStatus}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = JmbPortalPalette.mutedTextColor(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                onClick = { onMarkRead(item.id, !item.isRead) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(
                                                    text = if (item.isRead) "Unread" else "Read",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            if (item.deepLinkRoute.isNotBlank() && item.deepLinkRoute != "notifications") {
                                                JmbNavyButton(
                                                    text = "Open",
                                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                                    onClick = {
                                                        onMarkRead(item.id, true)
                                                        onNavigateRoute(item.deepLinkRoute)
                                                    }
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

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JmbNavyButton(
                                text = "Add Schedule",
                                icon = Icons.Rounded.Add,
                                onClick = { editingSchedule = null; showScheduleDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_attendance_schedule_btn")
                            )
                            JmbGoldButton(
                                text = "Settle Deadline",
                                icon = Icons.Rounded.Schedule,
                                onClick = { showExtendDialog = true },
                                modifier = Modifier.testTag("extend_deadline_btn")
                            )
                        }
                    }

                    if (schedules.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Default Schedule Active (09:00 AM)",
                                subtitle = "Add custom schedules with multiple reminder times, class-specific deadlines, working days, holidays, and escalation rules."
                            )
                        }
                    } else {
                        items(schedules, key = { it.id }) { sch ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                border = BorderStroke(
                                    1.dp,
                                    if (sch.isEnabled) JmbPortalPalette.cardBorder() else JmbPortalPalette.cardBorder().copy(alpha = 0.5f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = sch.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = JmbPortalPalette.headingColor()
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                JmbStatusBadge(
                                                    text = if (sch.scope == "ALL") "All Classes" else sch.className,
                                                    backgroundColor = JmbPortalPalette.CheckedBg,
                                                    foregroundColor = JmbPortalPalette.CheckedFg
                                                )
                                                JmbStatusBadge(
                                                    text = "Deadline ${sch.deadlineTime}",
                                                    backgroundColor = JmbPortalPalette.PendingBg,
                                                    foregroundColor = JmbPortalPalette.PendingFg
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = sch.isEnabled,
                                            onCheckedChange = { onSaveSchedule(sch.copy(isEnabled = it)) }
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = JmbPortalPalette.subCardSurface(),
                                        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Reminders (${sch.reminderTimes.size}): ${sch.reminderTimes.joinToString(" • ")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = JmbPortalPalette.headingColor(),
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = "Working Days: ${sch.workingDays.joinToString(", ")}" +
                                                    (if (sch.holidays.isNotEmpty()) " | Holidays: ${sch.holidays.size}" else ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = JmbPortalPalette.mutedTextColor()
                                            )
                                            if (sch.escalationEnabled) {
                                                Text(
                                                    text = "Escalates after ${sch.escalationAfterMinutes} mins to Head Admin (${sch.timezone})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StatusWarning,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = { editingSchedule = sch; showScheduleDialog = true },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Edit Schedule", fontWeight = FontWeight.SemiBold) }
                                        TextButton(
                                            onClick = { onDeleteSchedule(sch.id) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Delete", color = StatusAbsent, fontWeight = FontWeight.SemiBold) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (settlements.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Deadline Settlements Yet",
                                subtitle = "When an authorized admin extends a deadline or closes a session, it is permanently recorded here."
                            )
                        }
                    } else {
                        items(settlements, key = { it.id }) { log ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${log.dateIso} • ${log.className}",
                                            fontWeight = FontWeight.Bold,
                                            color = JmbPortalPalette.headingColor(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        JmbStatusBadge(
                                            text = if (log.sessionClosed) "Session Closed" else "Extended",
                                            backgroundColor = if (log.sessionClosed) JmbPortalPalette.SubmittedBg else JmbPortalPalette.PendingBg,
                                            foregroundColor = if (log.sessionClosed) JmbPortalPalette.SubmittedFg else JmbPortalPalette.PendingFg
                                        )
                                    }
                                    Text(
                                        text = if (log.sessionClosed) "Session closed (Original: ${log.originalDeadline})"
                                        else "Extended: ${log.originalDeadline} → ${log.revisedDeadline}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isDark) JmbPortalPalette.SoftGoldText else PrimaryBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (log.reason.isNotBlank()) {
                                        Text(
                                            text = "Reason: ${log.reason}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = JmbPortalPalette.headingColor()
                                        )
                                    }
                                    Text(
                                        text = "Changed by: ${log.changedBy} (${log.changedByEmail})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JmbPortalPalette.mutedTextColor()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                FeeReminderSettingsTab(config = feeConfig, onSave = onSaveFeeConfig)
            }
        }
    }
}

@Composable
private fun FeeReminderSettingsTab(
    config: FeeReminderConfig,
    onSave: (FeeReminderConfig) -> Unit,
) {
    var enabled by remember(config) { mutableStateOf(config.isEnabled) }
    var beforeInput by remember(config) { mutableStateOf(config.daysBeforeDue.joinToString(", ")) }
    var afterInput by remember(config) { mutableStateOf(config.daysAfterDue.joinToString(", ")) }
    var emailsInput by remember(config) { mutableStateOf(config.recipientEmails.joinToString(", ")) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Automatic Fee Reminders",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = JmbPortalPalette.headingColor()
                            )
                            Text(
                                text = "Due-date alerts, partial payments & staff notifications",
                                style = MaterialTheme.typography.labelSmall,
                                color = JmbPortalPalette.mutedTextColor()
                            )
                        }
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = JmbPortalPalette.subCardSurface(),
                        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Reminders automatically stop when the student's verified balance becomes Rs. 0. Partial payments, discounts, and adjustments are respected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JmbPortalPalette.mutedTextColor(),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = beforeInput,
                        onValueChange = { beforeInput = it },
                        label = { Text("Days BEFORE due date (e.g. 3, 1)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = afterInput,
                        onValueChange = { afterInput = it },
                        label = { Text("Days AFTER due date (e.g. 1, 3, 7, 14)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emailsInput,
                        onValueChange = { emailsInput = it },
                        label = { Text("Fee staff recipient emails (comma-separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    JmbNavyButton(
                        text = "Save Fee Reminder Rules",
                        icon = Icons.Rounded.CheckCircle,
                        onClick = {
                            val before = beforeInput.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }.distinct()
                            val after = afterInput.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }.distinct()
                            val emails = emailsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
                            onSave(
                                config.copy(
                                    isEnabled = enabled,
                                    daysBeforeDue = before.ifEmpty { listOf(3, 1) },
                                    daysAfterDue = after.ifEmpty { listOf(1, 3, 7) },
                                    recipientEmails = emails
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AttendanceScheduleEditorDialog(
    initial: AttendanceReminderSchedule?,
    classes: List<InstituteClass>,
    onDismiss: () -> Unit,
    onSave: (AttendanceReminderSchedule) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "Morning Attendance Reminder") }
    var scopeAll by remember { mutableStateOf(initial?.scope != "CLASS") }
    var selectedClassId by remember { mutableStateOf(initial?.classId.orEmpty()) }
    var deadline by remember { mutableStateOf(initial?.deadlineTime ?: "09:00") }
    val reminderList = remember {
        mutableStateListOf<String>().apply {
            addAll(initial?.reminderTimes?.ifEmpty { listOf("09:00", "09:15", "09:30", "10:00") } ?: listOf("09:00", "09:15", "09:30", "10:00"))
        }
    }
    var newTimeInput by remember { mutableStateOf("") }
    var holidaysInput by remember { mutableStateOf(initial?.holidays?.joinToString(", ").orEmpty()) }
    var escalationEnabled by remember { mutableStateOf(initial?.escalationEnabled ?: true) }
    var escalationMins by remember { mutableStateOf((initial?.escalationAfterMinutes ?: 45).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JmbPortalPalette.cardSurface(),
        title = {
            Text(
                text = if (initial == null) "New Attendance Schedule" else "Edit Schedule",
                fontWeight = FontWeight.Bold,
                color = JmbPortalPalette.headingColor()
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = scopeAll,
                        onClick = { scopeAll = true },
                        label = { Text("All Classes") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                            selectedLabelColor = PureWhite
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = !scopeAll,
                        onClick = { scopeAll = false },
                        label = { Text("Single Class") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                            selectedLabelColor = PureWhite
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                if (!scopeAll && classes.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        classes.forEach { cls ->
                            FilterChip(
                                selected = selectedClassId == cls.id,
                                onClick = { selectedClassId = cls.id },
                                label = { Text("${cls.name} ${cls.section}".trim()) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                                    selectedLabelColor = PureWhite
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("Deadline (HH:mm, e.g. 09:00)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Reminder Times (${reminderList.size}):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = JmbPortalPalette.headingColor()
                )
                reminderList.forEachIndexed { idx, t ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = JmbPortalPalette.subCardSurface(),
                        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(start = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryBlue)
                            Text(t, color = JmbPortalPalette.headingColor(), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val tmp = reminderList[idx]; reminderList[idx] = reminderList[idx - 1]; reminderList[idx - 1] = tmp
                                }
                            ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp)) }
                            IconButton(
                                enabled = idx < reminderList.lastIndex,
                                onClick = {
                                    val tmp = reminderList[idx]; reminderList[idx] = reminderList[idx + 1]; reminderList[idx + 1] = tmp
                                }
                            ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { reminderList.removeAt(idx) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove", modifier = Modifier.size(18.dp), tint = StatusAbsent)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newTimeInput,
                        onValueChange = { newTimeInput = it },
                        label = { Text("Add HH:mm") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    JmbGoldButton(
                        text = "Add",
                        enabled = newTimeInput.matches(Regex("""^\d{2}:\d{2}$""")) && reminderList.size < AttendanceReminderSchedule.MAX_REMINDERS,
                        onClick = {
                            reminderList.add(newTimeInput.trim())
                            newTimeInput = ""
                        }
                    )
                }
                OutlinedTextField(
                    value = holidaysInput,
                    onValueChange = { holidaysInput = it },
                    label = { Text("Holidays YYYY-MM-DD (comma-sep)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Escalate to Head Admin", style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.headingColor())
                    Switch(checked = escalationEnabled, onCheckedChange = { escalationEnabled = it })
                }
                if (escalationEnabled) {
                    OutlinedTextField(
                        value = escalationMins,
                        onValueChange = { escalationMins = it.filter(Char::isDigit) },
                        label = { Text("Escalate after (minutes)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            JmbNavyButton(
                text = "Save Schedule",
                icon = Icons.Rounded.CheckCircle,
                onClick = {
                    val cls = classes.firstOrNull { it.id == selectedClassId }
                    onSave(
                        AttendanceReminderSchedule(
                            id = initial?.id.orEmpty(),
                            title = title,
                            scope = if (scopeAll) "ALL" else "CLASS",
                            classId = if (scopeAll) "" else selectedClassId,
                            className = if (scopeAll) "All Classes" else (cls?.let { "${it.name} ${it.section}".trim() } ?: "Class"),
                            deadlineTime = deadline.trim().ifBlank { "09:00" },
                            reminderTimes = reminderList.toList().ifEmpty { listOf("09:00") },
                            holidays = holidaysInput.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            escalationEnabled = escalationEnabled,
                            escalationAfterMinutes = escalationMins.toIntOrNull()?.coerceIn(5, 720) ?: 45,
                            isEnabled = initial?.isEnabled ?: true,
                            createdAt = initial?.createdAt,
                        )
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DeadlineSettlementDialog(
    classes: List<InstituteClass>,
    defaultDeadline: String,
    onDismiss: () -> Unit,
    onSave: (DeadlineSettlementLog) -> Unit,
) {
    var selectedClassId by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(JmbDateHelpers.todayIso()) }
    var revised by remember { mutableStateOf("10:00") }
    var closeSession by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JmbPortalPalette.cardSurface(),
        title = {
            Text(
                text = "Settle / Extend Deadline",
                fontWeight = FontWeight.Bold,
                color = JmbPortalPalette.headingColor()
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = JmbPortalPalette.PendingBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Extending the deadline pauses reminders until the new time. Students are NEVER marked automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JmbPortalPalette.PendingFg,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (classes.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedClassId.isBlank(),
                            onClick = { selectedClassId = "" },
                            label = { Text("All Classes") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                                selectedLabelColor = PureWhite
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        classes.forEach { cls ->
                            FilterChip(
                                selected = selectedClassId == cls.id,
                                onClick = { selectedClassId = cls.id },
                                label = { Text("${cls.name} ${cls.section}".trim()) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                                    selectedLabelColor = PureWhite
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = revised,
                    onValueChange = { revised = it },
                    enabled = !closeSession,
                    label = { Text("Revised Deadline (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close attendance session", style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.headingColor())
                    Switch(checked = closeSession, onCheckedChange = { closeSession = it })
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            JmbNavyButton(
                text = "Save Settlement",
                icon = Icons.Rounded.CheckCircle,
                onClick = {
                    val cls = classes.firstOrNull { it.id == selectedClassId }
                    onSave(
                        DeadlineSettlementLog(
                            dateIso = dateIso.trim(),
                            classId = selectedClassId,
                            className = cls?.let { "${it.name} ${it.section}".trim() } ?: "All Classes",
                            originalDeadline = defaultDeadline,
                            revisedDeadline = revised.trim().ifBlank { defaultDeadline },
                            sessionClosed = closeSession,
                            reason = reason.trim(),
                        )
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

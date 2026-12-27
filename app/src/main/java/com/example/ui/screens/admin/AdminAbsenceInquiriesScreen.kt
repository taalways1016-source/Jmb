package com.example.ui.screens.admin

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AbsenceInquiry
import com.example.data.model.AbsenceInquiryStatus
import com.example.data.model.AttendanceAnalyticsEngine
import com.example.data.model.AttendanceRecord
import com.example.data.model.InstituteClass
import com.example.data.model.Student
import com.example.ui.components.BlueSearchBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.JmbDateHelpers
import com.example.ui.components.JmbDateSectionCard
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.urduAwareFontFamily

@Composable
fun AdminAbsenceInquiriesScreen(
    inquiries: List<AbsenceInquiry>,
    classes: List<InstituteClass>,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    onSaveInquiry: (AbsenceInquiry) -> Unit,
    onDeleteInquiry: (String) -> Unit,
    isBusy: Boolean = false,
    instituteName: String = "Jamiah Muhammadia Badaria (JMB)",
    adminLabel: String = "Admin",
    onRefresh: (() -> Unit)? = null,
    onBack: () -> Unit = {},
) {
    var selectedDateIso by remember { mutableStateOf(JmbDateHelpers.yesterdayIso()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("ALL") }
    var selectedClassId by remember { mutableStateOf("ALL") }
    var editingInquiry by remember { mutableStateOf<AbsenceInquiry?>(null) }

    val existingIds = remember(inquiries) {
        inquiries.map { "${it.absentDateIso}_${it.studentId}" }.toSet()
    }

    val absenteesForDate = remember(attendance, students, selectedDateIso) {
        val deduped = AttendanceAnalyticsEngine.deduplicateRecords(attendance)
        val stuMap = students.associateBy { it.id }
        deduped.filter { it.date == selectedDateIso && it.status.equals("Absent", ignoreCase = true) }
            .map { rec ->
                val stu = stuMap[rec.studentId]
                AbsenceInquiry(
                    id = "inq_${selectedDateIso}_${rec.studentId}",
                    studentId = rec.studentId,
                    studentName = stu?.name?.ifBlank { rec.studentName } ?: rec.studentName,
                    rollNumber = stu?.rollNumber?.ifBlank { rec.rollNumber } ?: rec.rollNumber,
                    classId = rec.classId.ifBlank { stu?.classId.orEmpty() },
                    className = rec.className.ifBlank { stu?.className.orEmpty() },
                    absentDateIso = selectedDateIso,
                    status = AbsenceInquiryStatus.PENDING.storageValue,
                    inquiryDateIso = JmbDateHelpers.todayIso(),
                )
            }
    }

    val pendingCount = remember(inquiries) {
        inquiries.count { it.status == AbsenceInquiryStatus.PENDING.storageValue }
    }
    val resolvedCount = remember(inquiries) {
        inquiries.count {
            it.status == AbsenceInquiryStatus.RESOLVED.storageValue ||
                it.status == AbsenceInquiryStatus.EXPLAINED.storageValue
        }
    }

    val filtered = remember(inquiries, searchQuery, selectedStatus, selectedClassId) {
        val q = searchQuery.trim().lowercase()
        inquiries.filter { inq ->
            val stOk = selectedStatus == "ALL" || inq.status == selectedStatus
            val clsOk = selectedClassId == "ALL" || inq.classId == selectedClassId
            val qOk = q.isBlank() ||
                inq.studentName.lowercase().contains(q) ||
                inq.rollNumber.lowercase().contains(q) ||
                inq.className.lowercase().contains(q) ||
                inq.absentDateIso.contains(q)
            stOk && clsOk && qOk
        }
    }

    editingInquiry?.let { current ->
        InquiryEditDialog(
            inquiry = current,
            onDismiss = { editingInquiry = null },
            onSave = {
                onSaveInquiry(it)
                editingInquiry = null
            }
        )
    }

    val navItems = remember(inquiries.size, pendingCount) {
        listOf(
            JmbNavEntry(
                id = "ALL",
                label = "All (${inquiries.size})",
                icon = Icons.Rounded.SupportAgent,
                testTag = "inq_nav_all",
                onClick = { selectedStatus = "ALL" }
            ),
            JmbNavEntry(
                id = AbsenceInquiryStatus.PENDING.storageValue,
                label = "Pending ($pendingCount)",
                icon = Icons.Rounded.HourglassEmpty,
                testTag = "inq_nav_pending",
                onClick = { selectedStatus = AbsenceInquiryStatus.PENDING.storageValue }
            ),
            JmbNavEntry(
                id = AbsenceInquiryStatus.CONTACTED.storageValue,
                label = AbsenceInquiryStatus.CONTACTED.label,
                icon = Icons.Rounded.PhoneInTalk,
                testTag = "inq_nav_contacted",
                onClick = { selectedStatus = AbsenceInquiryStatus.CONTACTED.storageValue }
            ),
            JmbNavEntry(
                id = AbsenceInquiryStatus.EXPLAINED.storageValue,
                label = AbsenceInquiryStatus.EXPLAINED.label,
                icon = Icons.Rounded.Description,
                testTag = "inq_nav_explained",
                onClick = { selectedStatus = AbsenceInquiryStatus.EXPLAINED.storageValue }
            ),
            JmbNavEntry(
                id = AbsenceInquiryStatus.RESOLVED.storageValue,
                label = AbsenceInquiryStatus.RESOLVED.label,
                icon = Icons.Rounded.CheckCircle,
                testTag = "inq_nav_resolved",
                onClick = { selectedStatus = AbsenceInquiryStatus.RESOLVED.storageValue }
            ),
        )
    }

    JmbPortalShell(
        portalTitle = "Absence Inquiries • غیر حاضری انکوائری",
        instituteName = instituteName,
        adminLabel = adminLabel,
        navItems = navItems,
        selectedNavId = selectedStatus,
        isBusy = isBusy,
        onBack = onBack,
        onRefresh = onRefresh,
        screenTestTag = "admin_absence_inquiries_screen",
    ) { _ ->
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
                        value = "${absenteesForDate.size}",
                        label = "Absent on Date",
                        icon = Icons.Rounded.PersonOff,
                        iconTint = StatusAbsent,
                        modifier = Modifier.weight(1f)
                    )
                    JmbReferenceKpiCard(
                        value = "$pendingCount",
                        label = "Pending Inquiries",
                        icon = Icons.Rounded.HourglassEmpty,
                        iconTint = StatusWarning,
                        modifier = Modifier.weight(1f)
                    )
                    JmbReferenceKpiCard(
                        value = "$resolvedCount",
                        label = "Resolved / Explained",
                        icon = Icons.Rounded.Verified,
                        iconTint = StatusPresent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                JmbDateSectionCard(
                    selectedDateIso = selectedDateIso,
                    onDateSelected = { selectedDateIso = it },
                    titleEn = "Absence Date",
                    titleUrdu = "غیر حاضری کی تاریخ",
                    subtitle = "Pulls absentees strictly from finalized attendance",
                    testTagPrefix = "absence_inquiry_date_section"
                )
            }

            item {
                val missingCount = absenteesForDate.count { "${it.absentDateIso}_${it.studentId}" !in existingIds }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                    border = BorderStroke(
                        1.dp,
                        if (missingCount > 0) JmbPortalPalette.RichGold else JmbPortalPalette.cardBorder()
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${absenteesForDate.size} absent on $selectedDateIso",
                                fontWeight = FontWeight.Bold,
                                color = JmbPortalPalette.headingColor(),
                                fontSize = 15.sp
                            )
                            Text(
                                text = if (missingCount > 0) "$missingCount absentee(s) need inquiry record(s)"
                                else "All recorded absentees are tracked",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (missingCount > 0) StatusWarning else StatusPresent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        JmbNavyButton(
                            text = "Create Inquiries",
                            icon = Icons.Rounded.Sync,
                            enabled = missingCount > 0,
                            onClick = {
                                absenteesForDate.forEach { inq ->
                                    if ("${inq.absentDateIso}_${inq.studentId}" !in existingIds) {
                                        onSaveInquiry(inq)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("sync_absentees_btn")
                        )
                    }
                }
            }

            item {
                BlueSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search student, roll #, class, date...",
                    modifier = Modifier.testTag("absence_inquiry_search")
                )
            }

            if (classes.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedClassId == "ALL",
                            onClick = { selectedClassId = "ALL" },
                            label = { Text("All Classes") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        classes.forEach { cls ->
                            FilterChip(
                                selected = selectedClassId == cls.id,
                                onClick = { selectedClassId = if (selectedClassId == cls.id) "ALL" else cls.id },
                                label = { Text("${cls.name} ${cls.section}".trim()) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Absence Inquiries Found",
                        subtitle = "Select a date with finalized absent records and tap 'Create Inquiries'."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { inq ->
                    val (bg, fg) = when (inq.statusEnum) {
                        AbsenceInquiryStatus.RESOLVED -> JmbPortalPalette.SubmittedBg to JmbPortalPalette.SubmittedFg
                        AbsenceInquiryStatus.EXPLAINED -> JmbPortalPalette.CheckedBg to JmbPortalPalette.CheckedFg
                        AbsenceInquiryStatus.CONTACTED -> JmbPortalPalette.PendingBg to JmbPortalPalette.PendingFg
                        AbsenceInquiryStatus.PENDING -> JmbPortalPalette.DangerBg to JmbPortalPalette.DangerFg
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
                        border = BorderStroke(
                            1.dp,
                            if (inq.statusEnum == AbsenceInquiryStatus.PENDING) {
                                StatusAbsent.copy(alpha = 0.42f)
                            } else {
                                JmbPortalPalette.cardBorder()
                            }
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(fg)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = JmbPortalPalette.subCardSurface(),
                                    border = BorderStroke(1.dp, JmbPortalPalette.cardBorder())
                                ) {
                                    Text(
                                        text = inq.rollNumber.ifBlank { "—" },
                                        color = JmbPortalPalette.headingColor(),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = inq.studentName,
                                        fontWeight = FontWeight.Bold,
                                        color = JmbPortalPalette.headingColor(),
                                        fontFamily = urduAwareFontFamily(inq.studentName),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${inq.className} • Absent: ${inq.absentDateIso}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JmbPortalPalette.mutedTextColor()
                                    )
                                }
                                JmbStatusBadge(
                                    text = inq.statusEnum.label,
                                    backgroundColor = bg,
                                    foregroundColor = fg
                                )
                            }

                            if (inq.absenceReason.isNotBlank() || inq.followUpNotes.isNotBlank()) {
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
                                        if (inq.absenceReason.isNotBlank()) {
                                            Text(
                                                text = "Reason: ${inq.absenceReason}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = JmbPortalPalette.headingColor(),
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        if (inq.followUpNotes.isNotBlank()) {
                                            Text(
                                                text = "Notes: ${inq.followUpNotes}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = JmbPortalPalette.mutedTextColor()
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = JmbPortalPalette.cardBorder())

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (inq.parentContacted) JmbPortalPalette.SubmittedBg else JmbPortalPalette.subCardSurface(),
                                    border = BorderStroke(
                                        1.dp,
                                        if (inq.parentContacted) JmbPortalPalette.SubmittedFg.copy(alpha = 0.28f) else JmbPortalPalette.cardBorder()
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhoneInTalk,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = if (inq.parentContacted) JmbPortalPalette.SubmittedFg else JmbPortalPalette.mutedTextColor()
                                        )
                                        Text(
                                            text = if (inq.parentContacted) "Parent Contacted" else "Not Contacted",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (inq.parentContacted) JmbPortalPalette.SubmittedFg else JmbPortalPalette.mutedTextColor()
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { editingInquiry = inq },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryBlue)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Update", fontWeight = FontWeight.SemiBold)
                                    }
                                    TextButton(
                                        onClick = { onDeleteInquiry(inq.id) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusAbsent)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete", color = StatusAbsent, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InquiryEditDialog(
    inquiry: AbsenceInquiry,
    onDismiss: () -> Unit,
    onSave: (AbsenceInquiry) -> Unit,
) {
    var status by remember { mutableStateOf(inquiry.statusEnum) }
    var reason by remember { mutableStateOf(inquiry.absenceReason) }
    var parentContacted by remember { mutableStateOf(inquiry.parentContacted) }
    var notes by remember { mutableStateOf(inquiry.followUpNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JmbPortalPalette.cardSurface(),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Update Inquiry • ${inquiry.studentName}",
                    fontWeight = FontWeight.Bold,
                    color = JmbPortalPalette.headingColor(),
                    fontSize = 17.sp
                )
                Text(
                    text = "Roll ${inquiry.rollNumber} • ${inquiry.className} • Absent ${inquiry.absentDateIso}",
                    style = MaterialTheme.typography.labelSmall,
                    color = JmbPortalPalette.mutedTextColor()
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Inquiry Status",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = JmbPortalPalette.headingColor()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AbsenceInquiryStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = JmbPortalPalette.NavyButtonBg,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = JmbPortalPalette.subCardSurface(),
                    border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Parent/Guardian Contacted",
                            color = JmbPortalPalette.headingColor(),
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(checked = parentContacted, onCheckedChange = { parentContacted = it })
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Absence Reason (verified only)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Follow-up Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            JmbNavyButton(
                text = "Save Inquiry",
                icon = Icons.Rounded.CheckCircle,
                onClick = {
                    onSave(
                        inquiry.copy(
                            status = status.storageValue,
                            absenceReason = reason.trim(),
                            parentContacted = parentContacted,
                            followUpNotes = notes.trim(),
                            inquiryDateIso = JmbDateHelpers.todayIso(),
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

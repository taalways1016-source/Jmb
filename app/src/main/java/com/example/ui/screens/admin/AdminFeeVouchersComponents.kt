package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.EasyPaisaSettings
import com.example.data.model.FeeRecord
import com.example.data.model.FeeVoucherHelper
import com.example.data.model.InstituteClass
import com.example.data.model.PaymentSubmission
import com.example.data.model.Student
import com.example.ui.components.BlueSearchBar
import com.example.ui.components.DangerActionButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeeCollectionOverviewCard
import com.example.ui.components.OutlineBlueButton
import com.example.ui.components.PrimaryBlueButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.SuccessActionButton
import com.example.ui.components.formatAmount
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.util.ImageUtils
import com.example.util.PdfExportHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BulkFeeVouchersTab(
    students: List<Student>,
    classes: List<InstituteClass>,
    existingFees: List<FeeRecord>,
    lastGeneratedVouchers: List<FeeRecord>,
    easyPaisaSettings: EasyPaisaSettings,
    instituteName: String,
    headerContent: @Composable () -> Unit,
    onGenerateBulk: (
        targetStudents: List<Student>,
        classesById: Map<String, InstituteClass>,
        title: String,
        feeType: String,
        month: String,
        year: String,
        amount: Double,
        issueDate: String,
        dueDate: String,
        remarks: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val defaultDue = remember {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 10) }
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    // Modes: 0 = All Students, 1 = Class & Section, 2 = Specific Students
    var mode by remember { mutableIntStateOf(0) }
    var includeInactive by remember { mutableStateOf(false) }

    val availableClasses = remember(classes, students) {
        if (classes.isNotEmpty()) classes
        else students
            .filter { it.classId.isNotBlank() || it.className.isNotBlank() }
            .distinctBy { it.classId.ifBlank { it.className } }
            .map { InstituteClass(id = it.classId.ifBlank { it.className }, name = it.className) }
    }
    var selectedClass by remember(availableClasses) { mutableStateOf(availableClasses.firstOrNull()) }
    var classDropdownExpanded by remember { mutableStateOf(false) }
    var selectedSection by remember { mutableStateOf("All Sections") }

    val sectionsForSelectedClass = remember(availableClasses, selectedClass) {
        val className = selectedClass?.name.orEmpty()
        val secs = availableClasses
            .filter { it.name.equals(className, ignoreCase = true) && it.section.isNotBlank() }
            .map { it.section }
            .distinct()
        listOf("All Sections") + secs
    }

    var specificSearch by remember { mutableStateOf("") }
    val selectedSpecificIds = remember { mutableStateListOf<String>() }

    var title by remember { mutableStateOf("Monthly Tuition Fee") }
    var feeType by remember { mutableStateOf("Tuition") }
    var month by remember { mutableStateOf(today.take(7)) }
    var year by remember { mutableStateOf(today.take(4)) }
    var amountStr by remember { mutableStateOf("2500") }
    var issueDate by remember { mutableStateOf(today) }
    var dueDate by remember { mutableStateOf(defaultDue) }
    var remarks by remember { mutableStateOf("") }

    val eligiblePool = remember(students, includeInactive) {
        if (includeInactive) students else students.filter { it.isActive }
    }

    val classesById = remember(classes) { classes.associateBy { it.id } }

    val targetStudents = remember(
        mode,
        eligiblePool,
        selectedClass,
        selectedSection,
        classesById,
        selectedSpecificIds.toList(),
    ) {
        when (mode) {
            0 -> eligiblePool
            1 -> {
                val cls = selectedClass
                if (cls == null) emptyList()
                else eligiblePool.filter { stu ->
                    val matchesClass = stu.classId == cls.id ||
                        stu.className.equals(cls.name, ignoreCase = true)
                    val stuSec = classesById[stu.classId]?.section.orEmpty()
                    val matchesSection = selectedSection == "All Sections" ||
                        stuSec.equals(selectedSection, ignoreCase = true)
                    matchesClass && matchesSection
                }
            }
            else -> eligiblePool.filter { it.id in selectedSpecificIds }
        }
    }

    val duplicateCount = remember(targetStudents, existingFees, month, year, feeType) {
        targetStudents.count { stu ->
            existingFees.any { fee ->
                FeeVoucherHelper.isDuplicatePeriod(fee, stu.id, month, year, feeType)
            }
        }
    }
    val newToGenerateCount = (targetStudents.size - duplicateCount).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .imePadding()
            .testTag("admin_bulk_vouchers_list"),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "bulk_tabs_header") { headerContent() }

        item(key = "bulk_hero_title") {
            Box(Modifier.padding(horizontal = 16.dp)) {
                SectionCard(title = "Generate Vouchers for All Students") {
                    Text(
                        "Create individual numbered fee vouchers in one click for all students, a specific class & section, or selected students. Existing vouchers for the same student and billing period are automatically protected from duplicates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = mode == 0,
                            onClick = { mode = 0 },
                            label = { Text("All Students (${eligiblePool.size})") },
                            modifier = Modifier.testTag("bulk_mode_all")
                        )
                        FilterChip(
                            selected = mode == 1,
                            onClick = { mode = 1 },
                            label = { Text("By Class & Section") },
                            modifier = Modifier.testTag("bulk_mode_class")
                        )
                        FilterChip(
                            selected = mode == 2,
                            onClick = { mode = 2 },
                            label = { Text("Select Students (${selectedSpecificIds.size})") },
                            modifier = Modifier.testTag("bulk_mode_specific")
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Include inactive students",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = includeInactive,
                            onCheckedChange = { includeInactive = it }
                        )
                    }

                    if (mode == 1) {
                        Spacer(Modifier.height(10.dp))
                        ExposedDropdownMenuBox(
                            expanded = classDropdownExpanded,
                            onExpandedChange = { classDropdownExpanded = !classDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedClass?.let {
                                    if (it.section.isNotBlank()) "${it.name} (${it.section})" else it.name
                                } ?: "Select Class",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Class") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = classDropdownExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = classDropdownExpanded,
                                onDismissRequest = { classDropdownExpanded = false }
                            ) {
                                availableClasses.forEach { cls ->
                                    val label = if (cls.section.isNotBlank()) "${cls.name} (${cls.section})" else cls.name
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            selectedClass = cls
                                            selectedSection = cls.section.ifBlank { "All Sections" }
                                            classDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (sectionsForSelectedClass.size > 1) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                sectionsForSelectedClass.forEach { sec ->
                                    FilterChip(
                                        selected = selectedSection == sec,
                                        onClick = { selectedSection = sec },
                                        label = { Text(sec) }
                                    )
                                }
                            }
                        }
                    }

                    if (mode == 2) {
                        Spacer(Modifier.height(10.dp))
                        BlueSearchBar(
                            query = specificSearch,
                            onQueryChange = { specificSearch = it },
                            placeholder = "Filter students by name, roll #, class..."
                        )
                        Spacer(Modifier.height(6.dp))
                        val visibleList = eligiblePool.filter {
                            val q = specificSearch.trim().lowercase()
                            q.isBlank() ||
                                it.name.lowercase().contains(q) ||
                                it.rollNumber.lowercase().contains(q) ||
                                it.className.lowercase().contains(q)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(onClick = {
                                visibleList.forEach { stu ->
                                    if (stu.id !in selectedSpecificIds) selectedSpecificIds += stu.id
                                }
                            }) { Text("Select All (${visibleList.size})") }
                            TextButton(onClick = { selectedSpecificIds.clear() }) { Text("Clear Selection") }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState())
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (visibleList.isEmpty()) {
                                Text(
                                    "No matching students.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp)
                                )
                            } else {
                                visibleList.forEach { stu ->
                                    val checked = stu.id in selectedSpecificIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (checked) selectedSpecificIds.remove(stu.id)
                                                else selectedSpecificIds += stu.id
                                            }
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChk ->
                                                if (isChk) {
                                                    if (stu.id !in selectedSpecificIds) selectedSpecificIds += stu.id
                                                } else {
                                                    selectedSpecificIds.remove(stu.id)
                                                }
                                            }
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(stu.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "Roll #${stu.rollNumber} • ${stu.className}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

        item(key = "bulk_voucher_fields") {
            Box(Modifier.padding(horizontal = 16.dp)) {
                SectionCard(title = "Voucher Billing Details") {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Voucher Title *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Tuition", "Exam", "Admission", "Hostel", "Annual").forEach { ft ->
                            FilterChip(
                                selected = feeType.equals(ft, ignoreCase = true),
                                onClick = {
                                    feeType = ft
                                    if (title.startsWith("Monthly ") || title.endsWith(" Fee")) {
                                        title = "$ft Fee"
                                    }
                                },
                                label = { Text(ft) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = feeType,
                        onValueChange = { feeType = it },
                        label = { Text("Fee Category / Type *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = month,
                            onValueChange = { month = it },
                            label = { Text("Month (YYYY-MM) *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it },
                            label = { Text("Year *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Fee Amount (PKR) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = issueDate,
                            onValueChange = { issueDate = it },
                            label = { Text("Issue Date") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dueDate,
                            onValueChange = { dueDate = it },
                            label = { Text("Due Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text("Remarks / Note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, BlueSemantic.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                "Summary Preview",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Target Students: ${targetStudents.size}  •  New Vouchers: $newToGenerateCount  •  Already Issued (Skipped): $duplicateCount",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    PrimaryBlueButton(
                        text = if (targetStudents.isEmpty()) "Select Students" else "Generate $newToGenerateCount Vouchers",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        enabled = targetStudents.isNotEmpty() && newToGenerateCount > 0,
                        onClick = {
                            val amount = amountStr.toDoubleOrNull() ?: 0.0
                            if (title.isBlank() || amount <= 0.0) {
                                Toast.makeText(
                                    context,
                                    "Enter a valid fee title and positive amount.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                onGenerateBulk(
                                    targetStudents,
                                    classesById,
                                    title,
                                    feeType.ifBlank { "Tuition" },
                                    month.ifBlank { today.take(7) },
                                    year.ifBlank { today.take(4) },
                                    amount,
                                    issueDate.ifBlank { today },
                                    dueDate,
                                    remarks,
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_bulk_vouchers_button")
                    )
                }
            }
        }

        if (lastGeneratedVouchers.isNotEmpty()) {
            item(key = "last_bulk_downloads") {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    SectionCard(title = "Last Generated Batch (${lastGeneratedVouchers.size} Vouchers)") {
                        Text(
                            "Download all newly generated individual vouchers together as a multi-page PDF or a ZIP bundle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PrimaryBlueButton(
                                text = "Download PDF",
                                icon = Icons.Default.PictureAsPdf,
                                onClick = {
                                    PdfExportHelper.generateAndShareBulkVouchersPdf(
                                        context = context,
                                        instituteName = instituteName,
                                        vouchers = lastGeneratedVouchers,
                                        easyPaisaSettings = easyPaisaSettings,
                                        reportLabel = "GeneratedVouchers",
                                    ).onFailure {
                                        Toast.makeText(context, "PDF error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            OutlineBlueButton(
                                text = "Download ZIP",
                                icon = Icons.Default.FolderZip,
                                onClick = {
                                    PdfExportHelper.generateAndShareBulkVouchersZip(
                                        context = context,
                                        instituteName = instituteName,
                                        vouchers = lastGeneratedVouchers,
                                        easyPaisaSettings = easyPaisaSettings,
                                        archiveLabel = "GeneratedVouchers",
                                    ).onFailure {
                                        Toast.makeText(context, "ZIP error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EasyPaisaSettingsTab(
    currentSettings: EasyPaisaSettings,
    headerContent: @Composable () -> Unit,
    onSaveSettings: (EasyPaisaSettings) -> Unit,
) {
    val context = LocalContext.current
    var isEnabled by remember(currentSettings) { mutableStateOf(currentSettings.isEnabled) }
    var accountNumber by remember(currentSettings) { mutableStateOf(currentSettings.accountNumber) }
    var accountTitle by remember(currentSettings) { mutableStateOf(currentSettings.accountTitle) }
    var instructions by remember(currentSettings) { mutableStateOf(currentSettings.instructions) }
    var requireProof by remember(currentSettings) { mutableStateOf(currentSettings.requireProofImage) }

    LaunchedEffect(currentSettings) {
        isEnabled = currentSettings.isEnabled
        accountNumber = currentSettings.accountNumber
        accountTitle = currentSettings.accountTitle
        instructions = currentSettings.instructions
        requireProof = currentSettings.requireProofImage
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .imePadding()
            .testTag("admin_easypaisa_settings_list"),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ep_tabs_header") { headerContent() }

        item(key = "ep_status_card") {
            Box(Modifier.padding(horizontal = 16.dp)) {
                val configured = isEnabled && accountNumber.trim().isNotBlank()
                SectionCard(title = "EasyPaisa Payment Configuration") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (configured) "EasyPaisa Active" else if (isEnabled) "Account Number Needed" else "EasyPaisa Disabled",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Students only see the Pay with EasyPaisa details you enter and enable here. Submissions always require Admin verification before marking any voucher Paid.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = if (configured) "Enabled" else "Off",
                            containerColor = if (configured) StatusPresentBg else StatusWarningBg,
                            contentColor = if (configured) StatusPresent else StatusWarning
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable EasyPaisa Payments", style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { isEnabled = it },
                            modifier = Modifier.testTag("easypaisa_enable_switch")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it },
                        label = { Text("EasyPaisa Account / Mobile Number") },
                        placeholder = { Text("Enter your official EasyPaisa number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("easypaisa_number_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = accountTitle,
                        onValueChange = { accountTitle = it },
                        label = { Text("Account Title (Optional)") },
                        placeholder = { Text("Account holder name shown to students") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("easypaisa_title_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Payment Instructions for Students") },
                        placeholder = { Text("Enter step-by-step transfer & Transaction ID instructions") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("easypaisa_instructions_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Require Payment Proof Screenshot", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "When off, students may submit Transaction ID alone or attach a screenshot.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = requireProof,
                            onCheckedChange = { requireProof = it }
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    PrimaryBlueButton(
                        text = "Save EasyPaisa Settings",
                        icon = Icons.Default.Save,
                        onClick = {
                            if (isEnabled && accountNumber.trim().isBlank()) {
                                Toast.makeText(
                                    context,
                                    "Enter an EasyPaisa number before enabling EasyPaisa payments.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                onSaveSettings(
                                    currentSettings.copy(
                                        isEnabled = isEnabled,
                                        accountNumber = accountNumber.trim(),
                                        accountTitle = accountTitle.trim(),
                                        instructions = instructions.trim(),
                                        requireProofImage = requireProof
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("easypaisa_save_button")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentVerificationTab(
    submissions: List<PaymentSubmission>,
    headerContent: @Composable () -> Unit,
    onReviewSubmission: (
        submission: PaymentSubmission,
        newStatus: String,
        approvedAmount: Double?,
        adminNote: String,
    ) -> Unit,
) {
    var statusFilter by remember { mutableStateOf("Pending") }
    var searchQuery by remember { mutableStateOf("") }
    var proofPreviewTarget by remember { mutableStateOf<PaymentSubmission?>(null) }
    var reviewTarget by remember { mutableStateOf<Pair<PaymentSubmission, String>?>(null) }

    val pendingCount = submissions.count { it.status == "Pending" }
    val verifiedCount = submissions.count { it.status == "Verified" }
    val paidCount = submissions.count { it.status == "Paid" }
    val rejectedCount = submissions.count { it.status == "Rejected" }

    val filtered = remember(submissions, statusFilter, searchQuery) {
        submissions.filter { sub ->
            val matchesStatus = statusFilter == "All" || sub.status.equals(statusFilter, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val matchesQ = q.isBlank() ||
                sub.studentName.lowercase().contains(q) ||
                sub.rollNumber.lowercase().contains(q) ||
                sub.transactionId.lowercase().contains(q) ||
                sub.voucherNumber.lowercase().contains(q) ||
                sub.feeTitle.lowercase().contains(q)
            matchesStatus && matchesQ
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .imePadding()
            .testTag("admin_payment_verification_list"),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "verify_tabs_header") { headerContent() }

        item(key = "verify_filters") {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                BlueSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search student, roll #, TID, voucher #..."
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "Pending" to pendingCount,
                        "Verified" to verifiedCount,
                        "Paid" to paidCount,
                        "Rejected" to rejectedCount,
                        "All" to submissions.size
                    ).forEach { (st, cnt) ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text("$st ($cnt)") }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "verify_empty") {
                Box(Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "No $statusFilter Submissions",
                        subtitle = "Student EasyPaisa payment submissions and verification history will appear here in real time."
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { sub ->
                val (bg, fg) = when (sub.status) {
                    "Paid" -> StatusPresentBg to StatusPresent
                    "Verified" -> MaterialTheme.colorScheme.primaryContainer to PrimaryBlue
                    "Rejected" -> StatusAbsentBg to StatusAbsent
                    else -> StatusWarningBg to StatusWarning
                }
                Box(Modifier.padding(horizontal = 16.dp)) {
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(sub.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Roll #${sub.rollNumber} • ${sub.className} • ${sub.voucherNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(sub.status, bg, fg)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${sub.feeTitle}  •  Amount: PKR ${formatAmount(sub.submittedAmount)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            "Transaction ID: ${sub.transactionId} (${sub.paymentMethod})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (sub.studentNote.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Student Note: ${sub.studentNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (sub.adminNote.isNotBlank() || sub.reviewedBy.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                buildString {
                                    if (sub.reviewedBy.isNotBlank()) append("Reviewed by ${sub.reviewedBy}")
                                    if (sub.adminNote.isNotBlank()) {
                                        if (isNotEmpty()) append(" • ")
                                        append(sub.adminNote)
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (sub.proofImageBase64.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            OutlineBlueButton(
                                text = "View Payment Proof Image",
                                icon = Icons.Default.Image,
                                onClick = { proofPreviewTarget = sub },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (sub.status == "Pending" || sub.status == "Verified") {
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SuccessActionButton(
                                    text = "Approve & Mark Paid",
                                    icon = Icons.Default.CheckCircle,
                                    onClick = { reviewTarget = sub to "Paid" }
                                )
                                if (sub.status == "Pending") {
                                    OutlineBlueButton(
                                        text = "Mark Verified",
                                        icon = Icons.Default.Verified,
                                        onClick = { reviewTarget = sub to "Verified" }
                                    )
                                }
                                DangerActionButton(
                                    text = "Reject",
                                    icon = Icons.Default.Cancel,
                                    onClick = { reviewTarget = sub to "Rejected" }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    proofPreviewTarget?.let { sub ->
        val bmp = remember(sub.proofImageBase64) { ImageUtils.decodeBase64Bitmap(sub.proofImageBase64) }
        AlertDialog(
            onDismissRequest = { proofPreviewTarget = null },
            title = { Text("Payment Proof • TID: ${sub.transactionId}") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "EasyPaisa payment proof screenshot",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text("Unable to decode payment proof image.")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${sub.studentName} (${sub.rollNumber}) • PKR ${formatAmount(sub.submittedAmount)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { proofPreviewTarget = null }) { Text("Close") }
            }
        )
    }

    reviewTarget?.let { (sub, actionStatus) ->
        var amountText by remember(sub, actionStatus) { mutableStateOf(sub.submittedAmount.toString()) }
        var noteText by remember(sub, actionStatus) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = {
                Text(
                    when (actionStatus) {
                        "Paid" -> "Approve & Mark Voucher Paid"
                        "Verified" -> "Verify Transaction Details"
                        else -> "Reject Payment Submission"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${sub.studentName} (${sub.rollNumber}) • TID: ${sub.transactionId}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (actionStatus == "Paid") {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("Approved Amount (PKR)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(if (actionStatus == "Rejected") "Rejection Reason *" else "Admin Note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val approvedAmt = if (actionStatus == "Paid") amountText.toDoubleOrNull() ?: sub.submittedAmount else null
                    onReviewSubmission(sub, actionStatus, approvedAmt, noteText.trim())
                    reviewTarget = null
                }) {
                    Text(
                        when (actionStatus) {
                            "Paid" -> "Mark Paid"
                            "Verified" -> "Confirm Verified"
                            else -> "Reject"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeeReportsTab(
    fees: List<FeeRecord>,
    easyPaisaSettings: EasyPaisaSettings,
    instituteName: String,
    headerContent: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var reportFilter by remember { mutableStateOf("Overdue") }

    val paidList = remember(fees) { fees.filter { FeeVoucherHelper.effectiveStatus(it, todayIso) == "Paid" } }
    val unpaidList = remember(fees) { fees.filter { it.status != "Paid" && it.pendingAmount > 0.0 } }
    val overdueList = remember(fees, todayIso) { fees.filter { FeeVoucherHelper.isOverdue(it, todayIso) } }

    val reportTargetList = when (reportFilter) {
        "Paid" -> paidList
        "Unpaid" -> unpaidList
        "Overdue" -> overdueList
        else -> fees
    }

    val totalBilled = fees.sumOf { it.totalAmount }
    val totalCollected = fees.sumOf { it.paidAmount }
    val totalPending = fees.sumOf { it.pendingAmount }
    val totalOverdueAmt = overdueList.sumOf { it.pendingAmount }
    val byMonth = fees.groupBy { it.month }.toSortedMap(compareByDescending { it })
    val byYear = fees.groupBy { it.year }.toSortedMap(compareByDescending { it })

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .testTag("admin_fee_reports_lazy_column"),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "fees_tabs_reports") { headerContent() }

        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                FeeCollectionOverviewCard(fees = fees)
            }
        }
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        "Collected (${paidList.size})",
                        formatAmount(totalCollected),
                        "Billed: ${formatAmount(totalBilled)}",
                        Icons.AutoMirrored.Filled.ReceiptLong,
                        StatusPresent,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        "Unpaid (${unpaidList.size})",
                        formatAmount(totalPending),
                        "Open balances",
                        Icons.Default.AccountBalanceWallet,
                        if (totalPending > 0) StatusWarning else StatusPresent,
                        modifier = Modifier.weight(1f)
                    )
                }
                StatMetricCard(
                    "Overdue Vouchers (${overdueList.size})",
                    formatAmount(totalOverdueAmt),
                    "Past due date ($todayIso)",
                    Icons.Default.Warning,
                    if (overdueList.isNotEmpty()) StatusAbsent else StatusPresent,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text("Fee Status Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "Overdue" to overdueList.size,
                        "Unpaid" to unpaidList.size,
                        "Paid" to paidList.size,
                        "All Generated" to fees.size
                    ).forEach { (label, count) ->
                        FilterChip(
                            selected = reportFilter == label,
                            onClick = { reportFilter = label },
                            label = { Text("$label ($count)") }
                        )
                    }
                }
                if (reportTargetList.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlineBlueButton(
                            text = "Export PDF (${reportTargetList.size})",
                            icon = Icons.Default.Download,
                            onClick = {
                                PdfExportHelper.generateAndShareBulkVouchersPdf(
                                    context = context,
                                    instituteName = instituteName,
                                    vouchers = reportTargetList,
                                    easyPaisaSettings = easyPaisaSettings,
                                    reportLabel = "${reportFilter.replace(" ", "")}Report",
                                ).onFailure {
                                    Toast.makeText(context, "PDF error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlineBlueButton(
                            text = "Export ZIP",
                            icon = Icons.Default.FolderZip,
                            onClick = {
                                PdfExportHelper.generateAndShareBulkVouchersZip(
                                    context = context,
                                    instituteName = instituteName,
                                    vouchers = reportTargetList,
                                    easyPaisaSettings = easyPaisaSettings,
                                    archiveLabel = "${reportFilter.replace(" ", "")}Report",
                                ).onFailure {
                                    Toast.makeText(context, "ZIP error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (reportTargetList.isEmpty()) {
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateCard(
                        title = "No $reportFilter Vouchers",
                        subtitle = "All matching vouchers for this report category will be listed here."
                    )
                }
            }
        } else {
            items(reportTargetList.take(25), key = { "rep_${reportFilter}_${it.id}" }) { fee ->
                val eff = FeeVoucherHelper.effectiveStatus(fee, todayIso)
                val (bg, fg) = when (eff) {
                    "Paid" -> StatusPresentBg to StatusPresent
                    "Partial" -> StatusWarningBg to StatusWarning
                    else -> StatusAbsentBg to StatusAbsent
                }
                Box(Modifier.padding(horizontal = 16.dp)) {
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${fee.studentName} (${fee.rollNumber})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${fee.voucherNumber.ifBlank { fee.title }} • Due: ${fee.dueDate.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(eff, bg, fg)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Total: ${formatAmount(fee.totalAmount)} • Paid: ${formatAmount(fee.paidAmount)} • Balance: ${formatAmount(fee.pendingAmount)}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Yearly Fee Summary",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        items(byYear.entries.toList(), key = { "y_${it.key}" }) { (year, list) ->
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Year $year", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${list.size} vouchers", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Collected: ${formatAmount(list.sumOf { it.paidAmount })}  •  Pending: ${formatAmount(list.sumOf { it.pendingAmount })}")
                }
            }
        }

        item {
            Text(
                "Monthly Fee Summary",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        items(byMonth.entries.toList(), key = { "m_${it.key}" }) { (month, list) ->
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(month, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${list.count { it.status == "Paid" }}/${list.size} paid", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Collected: ${formatAmount(list.sumOf { it.paidAmount })}  •  Pending: ${formatAmount(list.sumOf { it.pendingAmount })}")
                }
            }
        }
    }
}

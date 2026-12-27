package com.example.ui.screens.admin

import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EasyPaisaSettings
import com.example.data.model.FeeRecord
import com.example.data.model.FeeVoucherHelper
import com.example.data.model.Student
import com.example.ui.components.BlueSearchBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.OutlineBlueButton
import com.example.ui.components.PrimaryBlueButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UniversalDeleteIconButton
import com.example.ui.components.formatAmount
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.PdfExportHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFeesScreen(
    viewModel: AdminViewModel,
    instituteName: String,
    initialSubTab: Int = 0,
) {
    val context = LocalContext.current
    val feesState by viewModel.feesState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val easyPaisaState by viewModel.easyPaisaSettingsState.collectAsStateWithLifecycle()
    val submissionsState by viewModel.paymentSubmissionsState.collectAsStateWithLifecycle()
    val lastBulkGenerated by viewModel.lastBulkGeneratedVouchers.collectAsStateWithLifecycle()

    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val classes = (classesState as? UiState.Success)?.data.orEmpty()
    val classesById = remember(classes) { classes.associateBy { it.id } }
    val easyPaisaSettings = (easyPaisaState as? UiState.Success)?.data ?: EasyPaisaSettings()
    val submissions = (submissionsState as? UiState.Success)?.data.orEmpty()
    val pendingVerificationCount = submissions.count { it.status == "Pending" }

    var subTab by remember { mutableIntStateOf(initialSubTab.coerceIn(0, 4)) }
    LaunchedEffect(initialSubTab) {
        subTab = initialSubTab.coerceIn(0, 4)
    }

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<FeeRecord?>(null) }
    var previewVoucherTarget by remember { mutableStateOf<FeeRecord?>(null) }
    var deleteTarget by remember { mutableStateOf<FeeRecord?>(null) }

    val resolvedInstituteName = instituteName.ifBlank { "Jamiah Muhammadia Badaria" }
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    val tabHeader: @Composable () -> Unit = {
        FeesTabRow(
            subTab = subTab,
            pendingVerificationCount = pendingVerificationCount,
            onSelect = { subTab = it }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (subTab == 0) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("add_fee_fab"),
                    containerColor = BlueSemantic.cyanAccent,
                    contentColor = PureWhite
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create individual fee voucher")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = feesState) {
                is UiState.Loading -> Column(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxSize()
                ) {
                    tabHeader()
                    LoadingCard("Loading fee vouchers...")
                }

                is UiState.Error -> Column(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxSize()
                ) {
                    tabHeader()
                    Box(Modifier.padding(16.dp)) { ErrorNoticeCard(state.message) }
                }

                is UiState.Success -> {
                    val fees = state.data
                    when (subTab) {
                        0 -> {
                            val filtered = remember(fees, statusFilter, searchQuery, todayIso) {
                                fees.filter { fee ->
                                    val eff = FeeVoucherHelper.effectiveStatus(fee, todayIso)
                                    val matchesStatus = when (statusFilter) {
                                        "All" -> true
                                        "Unpaid" -> fee.status == "Unpaid" || (fee.status != "Paid" && fee.pendingAmount > 0.0)
                                        "Overdue" -> FeeVoucherHelper.isOverdue(fee, todayIso)
                                        else -> eff.equals(statusFilter, ignoreCase = true) || fee.status.equals(statusFilter, ignoreCase = true)
                                    }
                                    val q = searchQuery.trim().lowercase()
                                    val matchesQ = q.isBlank() ||
                                        fee.studentName.lowercase().contains(q) ||
                                        fee.rollNumber.lowercase().contains(q) ||
                                        fee.voucherNumber.lowercase().contains(q) ||
                                        fee.receiptNumber.lowercase().contains(q) ||
                                        fee.title.lowercase().contains(q)
                                    matchesStatus && matchesQ
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .widthIn(max = 880.dp)
                                    .fillMaxSize()
                                    .testTag("admin_fees_lazy_column"),
                                contentPadding = PaddingValues(bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item(key = "fees_tabs_0") { tabHeader() }

                                item(key = "fees_kpi_summary") {
                                    val totalBilled = remember(fees) { fees.sumOf { it.totalAmount } }
                                    val totalPaid = remember(fees) { fees.sumOf { it.paidAmount } }
                                    val totalPending = remember(fees) { fees.sumOf { it.pendingAmount } }
                                    val paidCount = remember(fees) { fees.count { it.status == "Paid" } }
                                    val overdueCount = remember(fees, todayIso) { fees.count { FeeVoucherHelper.isOverdue(it, todayIso) } }
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StatMetricCard(
                                                title = "Collected",
                                                value = formatAmount(totalPaid),
                                                subtitle = "$paidCount paid vouchers",
                                                icon = Icons.Default.CheckCircle,
                                                accentColor = StatusPresent,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatMetricCard(
                                                title = "Pending",
                                                value = formatAmount(totalPending),
                                                subtitle = "$overdueCount overdue",
                                                icon = Icons.Default.PendingActions,
                                                accentColor = if (totalPending > 0.0) StatusAbsent else BlueSemantic.cyanAccent,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StatMetricCard(
                                                title = "Total Billed",
                                                value = formatAmount(totalBilled),
                                                subtitle = "${fees.size} total vouchers",
                                                icon = Icons.Default.AccountBalanceWallet,
                                                accentColor = BlueSemantic.cyanAccent,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatMetricCard(
                                                title = "Verifications",
                                                value = pendingVerificationCount.toString(),
                                                subtitle = "EasyPaisa pending",
                                                icon = Icons.Default.VerifiedUser,
                                                accentColor = if (pendingVerificationCount > 0) StatusWarning else BlueSemantic.cyanAccent,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        val followUpSummary = remember(fees, todayIso) {
                                            com.example.data.model.SmartAutomationEngine.computeFeeFollowUpItems(fees, todayIso)
                                        }
                                        if (followUpSummary.isNotEmpty()) {
                                            val overdueItems = followUpSummary.count { it.isOverdue }
                                            val dueSoonItems = followUpSummary.count { !it.isOverdue }
                                            val totalFollowUpBalance = followUpSummary.sumOf { it.outstandingBalance }
                                            SectionCard(
                                                modifier = Modifier.testTag("fees_followup_dashboard_card")
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            "Fee Follow-Up Dashboard",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            "$overdueItems overdue • $dueSoonItems upcoming • Balance Rs. ${totalFollowUpBalance.toInt()} (auto-stops at Rs. 0)",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Spacer(Modifier.width(8.dp))
                                                    Button(
                                                        onClick = { viewModel.runSmartAutomationChecksNow(context) },
                                                        modifier = Modifier.testTag("fees_send_due_reminders_btn")
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.NotificationsActive,
                                                            contentDescription = "Send fee due reminders"
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Remind")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "fees_search_filters") {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                        BlueSearchBar(
                                            query = searchQuery,
                                            onQueryChange = { searchQuery = it },
                                            placeholder = "Search student, roll #, voucher #, receipt #..."
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            listOf("All", "Unpaid", "Overdue", "Partial", "Paid").forEach { st ->
                                                FilterChip(
                                                    selected = statusFilter == st,
                                                    onClick = { statusFilter = st },
                                                    label = { Text(if (st == "All") "All Generated (${fees.size})" else st) }
                                                )
                                            }
                                        }
                                        if (filtered.isNotEmpty()) {
                                            Spacer(Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlineBlueButton(
                                                    text = "Bulk PDF (${filtered.size})",
                                                    icon = Icons.Default.PictureAsPdf,
                                                    onClick = {
                                                        PdfExportHelper.generateAndShareBulkVouchersPdf(
                                                            context = context,
                                                            instituteName = resolvedInstituteName,
                                                            vouchers = filtered,
                                                            easyPaisaSettings = easyPaisaSettings,
                                                            reportLabel = "${statusFilter}Vouchers",
                                                        ).onFailure {
                                                            Toast.makeText(context, "PDF error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("download_filtered_vouchers_pdf")
                                                )
                                                OutlineBlueButton(
                                                    text = "Bulk ZIP",
                                                    icon = Icons.Default.FolderZip,
                                                    onClick = {
                                                        PdfExportHelper.generateAndShareBulkVouchersZip(
                                                            context = context,
                                                            instituteName = resolvedInstituteName,
                                                            vouchers = filtered,
                                                            easyPaisaSettings = easyPaisaSettings,
                                                            archiveLabel = "${statusFilter}Vouchers",
                                                        ).onFailure {
                                                            Toast.makeText(context, "ZIP error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("download_filtered_vouchers_zip")
                                                )
                                            }
                                        }
                                    }
                                }

                                if (filtered.isEmpty()) {
                                    item(key = "fees_empty") {
                                        Box(Modifier.padding(16.dp)) {
                                            EmptyStateCard(
                                                title = "No Fee Vouchers",
                                                subtitle = "Tap + to assign an individual voucher or use Bulk Generate for all students."
                                            )
                                        }
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { fee ->
                                        val effStatus = FeeVoucherHelper.effectiveStatus(fee, todayIso)
                                        val (bg, fg) = when (effStatus) {
                                            "Paid" -> StatusPresentBg to StatusPresent
                                            "Partial" -> StatusWarningBg to StatusWarning
                                            else -> StatusAbsentBg to StatusAbsent
                                        }
                                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                            SectionCard {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(fee.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                        Text(
                                                            "${fee.rollNumber} • ${fee.className} • ${fee.title} (${fee.month}/${fee.year})",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        if (fee.voucherNumber.isNotBlank()) {
                                                            Text(
                                                                "Voucher: ${fee.voucherNumber}" +
                                                                    if (fee.dueDate.isNotBlank()) " • Due: ${fee.dueDate}" else "",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = PrimaryBlue
                                                            )
                                                        }
                                                    }
                                                    StatusPill(effStatus, bg, fg)
                                                }
                                                Spacer(Modifier.height(8.dp))
                                                Text(
                                                    "Total: ${formatAmount(fee.totalAmount)}  •  Paid: ${formatAmount(fee.paidAmount)}  •  Pending: ${formatAmount(fee.pendingAmount)}",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                if (fee.latestSubmissionStatus.isNotBlank()) {
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        "EasyPaisa Verification: ${fee.latestSubmissionStatus}" +
                                                            if (fee.latestTransactionId.isNotBlank()) " (TID: ${fee.latestTransactionId})" else "",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = PrimaryBlue
                                                    )
                                                } else if (fee.receiptNumber.isNotBlank()) {
                                                    Text(
                                                        "Receipt: ${fee.receiptNumber} (${fee.paymentDate})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(Modifier.height(10.dp))
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    PrimaryBlueButton(
                                                        text = if (fee.status == "Paid") "Edit Payment" else "Enter Payment",
                                                        icon = Icons.Default.Payments,
                                                        onClick = { paymentTarget = fee }
                                                    )
                                                    OutlineBlueButton(
                                                        text = "View",
                                                        icon = Icons.Default.Visibility,
                                                        onClick = { previewVoucherTarget = fee }
                                                    )
                                                    OutlineBlueButton(
                                                        text = "PDF",
                                                        icon = Icons.Default.Download,
                                                        onClick = {
                                                            PdfExportHelper.generateAndShareFeeVoucher(
                                                                context,
                                                                resolvedInstituteName,
                                                                fee,
                                                                easyPaisaSettings
                                                            ).onFailure {
                                                                Toast.makeText(context, "PDF error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                                            }
                                                        }
                                                    )
                                                    OutlineBlueButton(
                                                        text = "Print",
                                                        icon = Icons.Default.Print,
                                                        onClick = {
                                                            PdfExportHelper.printFeeVoucher(
                                                                context,
                                                                resolvedInstituteName,
                                                                fee,
                                                                easyPaisaSettings
                                                            ).onFailure {
                                                                Toast.makeText(context, "Print error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                                            }
                                                        }
                                                    )
                                                    UniversalDeleteIconButton(
                                                        onClick = { deleteTarget = fee },
                                                        testTag = "delete_fee_btn_${fee.id}"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> BulkFeeVouchersTab(
                            students = students,
                            classes = classes,
                            existingFees = fees,
                            lastGeneratedVouchers = lastBulkGenerated,
                            easyPaisaSettings = easyPaisaSettings,
                            instituteName = resolvedInstituteName,
                            headerContent = tabHeader,
                            onGenerateBulk = viewModel::generateBulkVouchers,
                        )

                        2 -> PaymentVerificationTab(
                            submissions = submissions,
                            headerContent = tabHeader,
                            onReviewSubmission = viewModel::reviewPaymentSubmission,
                        )

                        3 -> EasyPaisaSettingsTab(
                            currentSettings = easyPaisaSettings,
                            headerContent = tabHeader,
                            onSaveSettings = viewModel::saveEasyPaisaSettings,
                        )

                        else -> FeeReportsTab(
                            fees = fees,
                            easyPaisaSettings = easyPaisaSettings,
                            instituteName = resolvedInstituteName,
                            headerContent = tabHeader,
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateFeeDialog(
            students = students,
            classesById = classesById,
            onDismiss = { showCreateDialog = false },
            onSave = { fee ->
                viewModel.saveFee(fee)
                showCreateDialog = false
            }
        )
    }

    paymentTarget?.let { target ->
        EnterPaymentDialog(
            fee = target,
            onDismiss = { paymentTarget = null },
            onSave = { updated ->
                viewModel.saveFee(updated)
                paymentTarget = null
            }
        )
    }

    previewVoucherTarget?.let { voucher ->
        VoucherDetailDialog(
            voucher = voucher,
            instituteName = resolvedInstituteName,
            todayIso = todayIso,
            onDownloadPdf = {
                PdfExportHelper.generateAndShareFeeVoucher(
                    context,
                    resolvedInstituteName,
                    voucher,
                    easyPaisaSettings
                ).onFailure {
                    Toast.makeText(context, "PDF error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            },
            onPrint = {
                PdfExportHelper.printFeeVoucher(
                    context,
                    resolvedInstituteName,
                    voucher,
                    easyPaisaSettings
                ).onFailure {
                    Toast.makeText(context, "Print error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { previewVoucherTarget = null }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Fee Voucher") },
            text = { Text("Delete voucher ${target.voucherNumber.ifBlank { target.title }} for ${target.studentName}?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteFee(target)
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun VoucherDetailDialog(
    voucher: FeeRecord,
    instituteName: String,
    todayIso: String,
    onDownloadPdf: () -> Unit,
    onPrint: () -> Unit,
    onDismiss: () -> Unit,
) {
    val effStatus = FeeVoucherHelper.effectiveStatus(voucher, todayIso)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(voucher.voucherNumber.ifBlank { "Fee Voucher" }) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(instituteName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = PrimaryBlue)
                HorizontalDivider(color = BlueSemantic.divider)
                VoucherInfoLine("Student", "${voucher.studentName} (${voucher.rollNumber})")
                VoucherInfoLine("Class", if (voucher.section.isNotBlank()) "${voucher.className} (${voucher.section})" else voucher.className)
                VoucherInfoLine("Title", "${voucher.title} (${voucher.feeType})")
                VoucherInfoLine("Period", "${voucher.month} / ${voucher.year}")
                VoucherInfoLine("Issue Date", voucher.issueDate.ifBlank { "—" })
                VoucherInfoLine("Due Date", voucher.dueDate.ifBlank { "—" })
                VoucherInfoLine("Status", effStatus)
                VoucherInfoLine("Total Amount", "PKR ${formatAmount(voucher.totalAmount)}")
                VoucherInfoLine("Paid Amount", "PKR ${formatAmount(voucher.paidAmount)}")
                VoucherInfoLine("Pending Balance", "PKR ${formatAmount(voucher.pendingAmount)}")
                if (voucher.receiptNumber.isNotBlank()) VoucherInfoLine("Receipt #", voucher.receiptNumber)
                if (voucher.paymentMethod.isNotBlank()) VoucherInfoLine("Method", voucher.paymentMethod)
                if (voucher.paymentDate.isNotBlank()) VoucherInfoLine("Payment Date", voucher.paymentDate)
                if (voucher.remarks.isNotBlank()) VoucherInfoLine("Remarks", voucher.remarks)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onPrint) {
                    Icon(Icons.Default.Print, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Print")
                }
                Button(onClick = onDownloadPdf) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("PDF")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun VoucherInfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateFeeDialog(
    students: List<Student>,
    classesById: Map<String, com.example.data.model.InstituteClass>,
    onDismiss: () -> Unit,
    onSave: (FeeRecord) -> Unit,
) {
    val context = LocalContext.current
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var stuExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("Monthly Tuition Fee") }
    var feeType by remember { mutableStateOf("Tuition") }
    var month by remember { mutableStateOf(SimpleDateFormat("yyyy-MM", Locale.US).format(Date())) }
    var year by remember { mutableStateOf(SimpleDateFormat("yyyy", Locale.US).format(Date())) }
    var totalStr by remember { mutableStateOf("2500") }
    var paidStr by remember { mutableStateOf("0") }
    var issueDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var dueDate by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("Cash") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Individual Fee Voucher") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(expanded = stuExpanded, onExpandedChange = { stuExpanded = !stuExpanded }) {
                    OutlinedTextField(
                        value = selectedStudent?.let { "${it.name} (${it.rollNumber})" } ?: "No students available",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Student") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stuExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = stuExpanded, onDismissRequest = { stuExpanded = false }) {
                        students.forEach { stu ->
                            DropdownMenuItem(
                                text = { Text("${stu.name} (${stu.rollNumber} • ${stu.className})") },
                                onClick = {
                                    selectedStudent = stu
                                    stuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Fee Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = feeType, onValueChange = { feeType = it }, label = { Text("Fee Type (Tuition / Exam / Admission)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = month, onValueChange = { month = it }, label = { Text("Month") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = totalStr, onValueChange = { totalStr = it }, label = { Text("Total Amount *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = paidStr, onValueChange = { paidStr = it }, label = { Text("Initial Paid") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = issueDate, onValueChange = { issueDate = it }, label = { Text("Issue Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("Payment Method") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val stu = selectedStudent
                val total = totalStr.toDoubleOrNull() ?: 0.0
                val paid = paidStr.toDoubleOrNull() ?: 0.0
                if (stu == null || title.isBlank() || total <= 0.0) {
                    Toast.makeText(context, "Select a student and enter a valid fee amount.", Toast.LENGTH_SHORT).show()
                } else {
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    onSave(
                        FeeRecord(
                            studentId = stu.id,
                            studentUid = stu.studentUid,
                            studentName = stu.name,
                            rollNumber = stu.rollNumber,
                            className = stu.className,
                            classId = stu.classId,
                            section = classesById[stu.classId]?.section.orEmpty(),
                            title = title,
                            feeType = feeType.ifBlank { "Tuition" },
                            month = month.ifBlank { today.take(7) },
                            year = year.ifBlank { today.take(4) },
                            issueDate = issueDate.ifBlank { today },
                            dueDate = dueDate,
                            totalAmount = total,
                            paidAmount = paid.coerceAtMost(total),
                            paymentDate = if (paid > 0) today else "",
                            paymentMethod = if (paid > 0) method else ""
                        )
                    )
                }
            }) { Text("Save Voucher") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EnterPaymentDialog(
    fee: FeeRecord,
    onDismiss: () -> Unit,
    onSave: (FeeRecord) -> Unit,
) {
    var paidStr by remember { mutableStateOf(fee.totalAmount.toString()) }
    var method by remember { mutableStateOf(fee.paymentMethod.ifBlank { "Cash" }) }
    var paymentDate by remember {
        mutableStateOf(fee.paymentDate.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) })
    }
    var remarks by remember { mutableStateOf(fee.remarks) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment • ${fee.studentName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("${fee.title} • Total Fee: ${formatAmount(fee.totalAmount)}", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(value = paidStr, onValueChange = { paidStr = it }, label = { Text("Total Paid Amount") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("Payment Method (Cash / EasyPaisa / Bank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = paymentDate, onValueChange = { paymentDate = it }, label = { Text("Payment Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Remarks") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val paid = (paidStr.toDoubleOrNull() ?: fee.paidAmount).coerceIn(0.0, fee.totalAmount)
                onSave(
                    fee.copy(
                        paidAmount = paid,
                        paymentMethod = method,
                        paymentDate = paymentDate,
                        remarks = remarks
                    )
                )
            }) { Text("Save Payment") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun FeesTabRow(
    subTab: Int,
    pendingVerificationCount: Int,
    onSelect: (Int) -> Unit,
) {
    val verifyLabel = if (pendingVerificationCount > 0) {
        "Verify ($pendingVerificationCount)"
    } else {
        "Verify & History"
    }
    val tabs = listOf(
        "Vouchers",
        "Bulk Generate",
        verifyLabel,
        "EasyPaisa",
        "Reports"
    )
    ScrollableTabRow(
        selectedTabIndex = subTab.coerceIn(0, tabs.lastIndex),
        edgePadding = 12.dp,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.primary,
        indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(tabPositions[subTab.coerceIn(0, tabs.lastIndex)]),
                color = PrimaryBlue
            )
        }
    ) {
        tabs.forEachIndexed { idx, label ->
            Tab(
                selected = subTab == idx,
                onClick = { onSelect(idx) },
                text = { Text(label, maxLines = 1) },
                modifier = Modifier.testTag("admin_fees_tab_$idx")
            )
        }
    }
}

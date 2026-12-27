package com.example.ui.screens.student

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.EasyPaisaSettings
import com.example.data.model.FeeRecord
import com.example.data.model.FeeVoucherHelper
import com.example.data.model.PaymentSubmission
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCard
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
import com.example.ui.viewmodel.UiState
import com.example.util.ImageUtils
import com.example.util.PdfExportHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentFeesAndEasyPaisaTab(
    instituteName: String,
    feesState: UiState<List<FeeRecord>>,
    easyPaisaSettingsState: UiState<EasyPaisaSettings>,
    paymentSubmissionsState: UiState<List<PaymentSubmission>>,
    onSubmitEasyPaisa: (
        voucher: FeeRecord,
        amount: Double,
        transactionId: String,
        proofBase64: String,
        studentNote: String,
        onDone: () -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val easyPaisaSettings = (easyPaisaSettingsState as? UiState.Success)?.data ?: EasyPaisaSettings()
    val submissions = (paymentSubmissionsState as? UiState.Success)?.data.orEmpty()

    var statusFilter by remember { mutableStateOf("All") }
    var payTargetVoucher by remember { mutableStateOf<FeeRecord?>(null) }

    when (feesState) {
        is UiState.Loading -> LoadingCard("Loading fee vouchers...")
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorNoticeCard(feesState.message) }
        is UiState.Success -> {
            val fees = feesState.data
            val totalPaid = fees.sumOf { it.paidAmount }
            val totalPending = fees.sumOf { it.pendingAmount }

            val submissionsByVoucher = remember(submissions) {
                submissions.groupBy { it.voucherId }
            }

            val filteredFees = remember(fees, submissionsByVoucher, statusFilter, todayIso) {
                fees.filter { fee ->
                    val eff = FeeVoucherHelper.effectiveStatus(fee, todayIso)
                    val latestSub = submissionsByVoucher[fee.id]?.firstOrNull()?.status ?: fee.latestSubmissionStatus
                    when (statusFilter) {
                        "All" -> true
                        "Unpaid" -> eff == "Unpaid" || eff == "Partial"
                        "Overdue" -> eff == "Overdue"
                        "Pending" -> latestSub == "Pending"
                        "Paid" -> eff == "Paid"
                        else -> true
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize()
                    .testTag("student_fees_lazy_column"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "student_fee_kpis") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMetricCard(
                            "Total Paid",
                            formatAmount(totalPaid),
                            "Cleared",
                            Icons.AutoMirrored.Filled.ReceiptLong,
                            StatusPresent,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            "Pending Dues",
                            formatAmount(totalPending),
                            "Open balance",
                            Icons.Default.AccountBalanceWallet,
                            if (totalPending > 0) StatusAbsent else StatusPresent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item(key = "student_easypaisa_banner") {
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Pay with EasyPaisa",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (easyPaisaSettings.isConfiguredAndActive()) {
                                    Text(
                                        "Account: ${easyPaisaSettings.accountNumber}" +
                                            if (easyPaisaSettings.accountTitle.isNotBlank()) " (${easyPaisaSettings.accountTitle})" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (easyPaisaSettings.instructions.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            easyPaisaSettings.instructions,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        "EasyPaisa payment details are not available yet. Please contact administration.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("student_easypaisa_unavailable_text")
                                    )
                                }
                            }
                            if (easyPaisaSettings.isConfiguredAndActive()) {
                                IconButton(
                                    onClick = {
                                        copyToClipboard(context, "EasyPaisa Number", easyPaisaSettings.accountNumber)
                                        Toast.makeText(context, "EasyPaisa number copied", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy EasyPaisa number", tint = PrimaryBlue)
                                }
                            }
                        }
                    }
                }

                item(key = "student_fee_filters") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("All", "Unpaid", "Overdue", "Pending", "Paid").forEach { f ->
                            FilterChip(
                                selected = statusFilter == f,
                                onClick = { statusFilter = f },
                                label = { Text(if (f == "Pending") "Pending Review" else f) }
                            )
                        }
                    }
                }

                if (filteredFees.isEmpty()) {
                    item(key = "student_fees_empty") {
                        EmptyStateCard(
                            title = if (fees.isEmpty()) "No fee vouchers issued yet." else "No Matching Fee Vouchers",
                            subtitle = if (fees.isEmpty()) {
                                "Your profile, attendance, results, and ID card work normally even with no fee vouchers issued."
                            } else {
                                "Try selecting a different filter chip above."
                            },
                            modifier = Modifier.testTag("student_no_vouchers_empty")
                        )
                    }
                } else {
                    items(filteredFees, key = { it.id }) { fee ->
                        val effStatus = FeeVoucherHelper.effectiveStatus(fee, todayIso)
                        val (bg, fg) = when (effStatus) {
                            "Paid" -> StatusPresentBg to StatusPresent
                            "Partial" -> StatusWarningBg to StatusWarning
                            else -> StatusAbsentBg to StatusAbsent
                        }
                        val latestSub = submissionsByVoucher[fee.id]?.firstOrNull()
                        val subStatus = latestSub?.status ?: fee.latestSubmissionStatus
                        val hasPendingSubmission = subStatus == "Pending"

                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fee.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${fee.feeType} • ${fee.month}/${fee.year}" +
                                            if (fee.voucherNumber.isNotBlank()) " • ${fee.voucherNumber}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(effStatus, bg, fg)
                            }

                            Spacer(Modifier.height(10.dp))
                            StudentVoucherLine("Total Fee", "PKR ${formatAmount(fee.totalAmount)}")
                            StudentVoucherLine("Paid Amount", "PKR ${formatAmount(fee.paidAmount)}")
                            StudentVoucherLine("Pending Balance", "PKR ${formatAmount(fee.pendingAmount)}")
                            if (fee.issueDate.isNotBlank()) StudentVoucherLine("Issue Date", fee.issueDate)
                            if (fee.dueDate.isNotBlank()) StudentVoucherLine("Due Date", fee.dueDate)
                            if (fee.receiptNumber.isNotBlank()) StudentVoucherLine("Receipt #", fee.receiptNumber)
                            if (fee.paymentDate.isNotBlank()) StudentVoucherLine("Payment Date", fee.paymentDate)

                            if (subStatus.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                val (subBg, subFg) = when (subStatus) {
                                    "Paid" -> StatusPresentBg to StatusPresent
                                    "Verified" -> MaterialTheme.colorScheme.primaryContainer to PrimaryBlue
                                    "Rejected" -> StatusAbsentBg to StatusAbsent
                                    else -> StatusWarningBg to StatusWarning
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = subBg,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text(
                                            "EasyPaisa Status: $subStatus" +
                                                if (!latestSub?.transactionId.isNullOrBlank()) " • TID: ${latestSub?.transactionId}" else "",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = subFg,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (subStatus == "Pending") {
                                            Text(
                                                "Awaiting authorized Admin verification. Voucher remains unpaid until verified.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = subFg
                                            )
                                        }
                                        val note = latestSub?.adminNote.orEmpty()
                                        if (note.isNotBlank()) {
                                            Text(
                                                "Admin Note: $note",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = subFg
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (effStatus != "Paid" && fee.pendingAmount > 0.0) {
                                    SuccessActionButton(
                                        text = if (hasPendingSubmission) "Payment Pending" else "Pay with EasyPaisa",
                                        icon = Icons.Default.Payments,
                                        enabled = !hasPendingSubmission,
                                        onClick = { payTargetVoucher = fee },
                                        modifier = Modifier.testTag("pay_easypaisa_btn_${fee.id}")
                                    )
                                }
                                OutlineBlueButton(
                                    text = "PDF Voucher",
                                    icon = Icons.Default.Download,
                                    onClick = {
                                        PdfExportHelper.generateAndShareFeeVoucher(
                                            context,
                                            instituteName,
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
                                            instituteName,
                                            fee,
                                            easyPaisaSettings
                                        ).onFailure {
                                            Toast.makeText(context, "Print error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (submissions.isNotEmpty()) {
                    item(key = "student_payment_history_header") {
                        Text(
                            text = "My EasyPaisa Payment Submissions (${submissions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(submissions, key = { "sub_${it.id}" }) { sub ->
                        val (bg, fg) = when (sub.status) {
                            "Paid" -> StatusPresentBg to StatusPresent
                            "Verified" -> MaterialTheme.colorScheme.primaryContainer to PrimaryBlue
                            "Rejected" -> StatusAbsentBg to StatusAbsent
                            else -> StatusWarningBg to StatusWarning
                        }
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(sub.feeTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "TID: ${sub.transactionId} • Voucher: ${sub.voucherNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(sub.status, bg, fg)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Submitted: PKR ${formatAmount(sub.submittedAmount)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (sub.adminNote.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Admin Note: ${sub.adminNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    payTargetVoucher?.let { voucher ->
        EasyPaisaPaymentDialog(
            voucher = voucher,
            easyPaisaSettings = easyPaisaSettings,
            onDismiss = { payTargetVoucher = null },
            onSubmit = { amount, tid, proofBase64, note ->
                onSubmitEasyPaisa(voucher, amount, tid, proofBase64, note) {
                    payTargetVoucher = null
                }
            }
        )
    }
}

@Composable
private fun EasyPaisaPaymentDialog(
    voucher: FeeRecord,
    easyPaisaSettings: EasyPaisaSettings,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, tid: String, proofBase64: String, note: String) -> Unit,
) {
    val context = LocalContext.current
    var amountStr by remember(voucher) { mutableStateOf(voucher.pendingAmount.toString()) }
    var transactionId by remember { mutableStateOf("") }
    var studentNote by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf("") }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = ImageUtils.uriToCompressedBase64(context, uri, maxDim = 512)
            if (encoded == null) {
                Toast.makeText(context, "Unable to read selected image.", Toast.LENGTH_SHORT).show()
            } else if (encoded.length > 340_000) {
                Toast.makeText(context, "Image too large; please choose a smaller screenshot.", Toast.LENGTH_LONG).show()
            } else {
                proofBase64 = encoded
            }
        }
    }

    val isConfigured = easyPaisaSettings.isConfiguredAndActive()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pay with EasyPaisa") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "${voucher.title} • Pending: PKR ${formatAmount(voucher.pendingAmount)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = BlueSemantic.divider)

                if (!isConfigured) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusWarningBg,
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = StatusWarning)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "EasyPaisa payment details are not available yet. Please check back later or contact the institute office.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusWarning
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Send Payment To:", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        easyPaisaSettings.accountNumber,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlue
                                    )
                                    if (easyPaisaSettings.accountTitle.isNotBlank()) {
                                        Text(
                                            "Account Title: ${easyPaisaSettings.accountTitle}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                TextButton(onClick = {
                                    copyToClipboard(context, "EasyPaisa Number", easyPaisaSettings.accountNumber)
                                    Toast.makeText(context, "Copied number", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                            }
                            if (easyPaisaSettings.instructions.isNotBlank()) {
                                Text(
                                    easyPaisaSettings.instructions,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Paid Amount (PKR) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = transactionId,
                        onValueChange = { transactionId = it },
                        label = { Text("EasyPaisa Transaction ID (TID) *") },
                        placeholder = { Text("Enter the exact TID from your receipt") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_easypaisa_tid_input")
                    )

                    OutlinedButton(
                        onClick = {
                            pickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_easypaisa_proof_picker")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (proofBase64.isNotBlank()) "Change Payment Screenshot"
                            else if (easyPaisaSettings.requireProofImage) "Attach Payment Proof Screenshot *"
                            else "Attach Payment Proof Screenshot (Optional)"
                        )
                    }

                    if (proofBase64.isNotBlank()) {
                        val bmp = remember(proofBase64) { ImageUtils.decodeBase64Bitmap(proofBase64) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Selected payment screenshot",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 180.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }

                    OutlinedTextField(
                        value = studentNote,
                        onValueChange = { studentNote = it },
                        label = { Text("Note for Admin (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        "Note: Submitting marks your payment as Pending. Your voucher updates to Paid only after Admin verification.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (isConfigured) {
                Button(
                    onClick = {
                        val amount = amountStr.toDoubleOrNull() ?: 0.0
                        val cleanTid = transactionId.trim()
                        when {
                            amount <= 0.0 || amount > voucher.totalAmount -> {
                                Toast.makeText(context, "Enter a valid amount up to ${voucher.totalAmount}.", Toast.LENGTH_SHORT).show()
                            }
                            cleanTid.length < 3 -> {
                                Toast.makeText(context, "Enter a valid Transaction ID (min 3 characters).", Toast.LENGTH_SHORT).show()
                            }
                            easyPaisaSettings.requireProofImage && proofBase64.isBlank() -> {
                                Toast.makeText(context, "Please attach a payment proof screenshot.", Toast.LENGTH_SHORT).show()
                            }
                            else -> onSubmit(amount, cleanTid, proofBase64, studentNote.trim())
                        }
                    },
                    modifier = Modifier.testTag("student_easypaisa_submit_button")
                ) {
                    Text("Submit for Verification")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun StudentVoucherLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

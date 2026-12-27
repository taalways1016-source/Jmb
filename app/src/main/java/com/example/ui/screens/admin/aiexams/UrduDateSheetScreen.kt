package com.example.ui.screens.admin.aiexams

import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DateSheetEntry
import com.example.data.model.DateSheetHelpers
import com.example.data.model.ExamTypeUrdu
import com.example.data.model.InstituteClass
import com.example.data.model.Subject
import com.example.data.model.UrduDateSheet
import com.example.ui.theme.UrduNastaliqFamily
import com.example.util.UrduDateSheetFontProvider
import com.example.util.UrduDateSheetPdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@Composable
fun UrduDateSheetScreen(
    classes: List<InstituteClass>,
    subjects: List<Subject> = emptyList(),
    savedSheets: List<UrduDateSheet>,
    defaultSession: String,
    isBusy: Boolean,
    onSaveDateSheet: (UrduDateSheet) -> Unit,
    onDeleteDateSheet: (UrduDateSheet) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fontStatus = remember(context) { UrduDateSheetFontProvider.inspectFontStatus(context) }

    var editingId by remember { mutableStateOf("") }
    var jamiahNameUrdu by remember { mutableStateOf("جامعہ محمدیہ بدریہ") }
    var examType by remember { mutableStateOf(ExamTypeUrdu.ANNUAL) }
    var examTitleUrdu by remember { mutableStateOf(ExamTypeUrdu.ANNUAL.urduLabel) }
    var academicSession by remember { mutableStateOf(defaultSession.ifBlank { "2026-2027" }) }
    var className by remember { mutableStateOf(classes.firstOrNull()?.urduName?.ifBlank { classes.firstOrNull()?.name }.orEmpty()) }
    var classId by remember { mutableStateOf(classes.firstOrNull()?.id.orEmpty()) }
    var section by remember { mutableStateOf("") }

    LaunchedEffect(classes) {
        if (className.isBlank() && classes.isNotEmpty()) {
            val first = classes.first()
            classId = first.id
            className = first.urduName.ifBlank { first.name }
        }
    }

    LaunchedEffect(defaultSession) {
        if (academicSession.isBlank() && defaultSession.isNotBlank()) {
            academicSession = defaultSession
        }
    }
    var instructionsUrdu by remember { mutableStateOf(DateSheetHelpers.DEFAULT_INSTRUCTIONS_URDU) }
    var issueDateIso by remember { mutableStateOf(DateSheetHelpers.todayIso()) }
    var signatureTitle by remember { mutableStateOf("ناظم امتحانات / مہتمم جامعہ") }
    var includePrincipalSig by remember { mutableStateOf(true) }

    val entries = remember {
        mutableStateListOf<DateSheetEntry>()
    }

    // Subject draft editor state
    var subjUrdu by remember { mutableStateOf("") }
    var subjArabic by remember { mutableStateOf("") }
    var subjDate by remember { mutableStateOf(DateSheetHelpers.todayIso()) }
    var subjStart by remember { mutableStateOf("09:00") }
    var subjEnd by remember { mutableStateOf("12:00") }
    var subjRoom by remember { mutableStateOf("") }
    var editingEntryIdx by remember { mutableStateOf<Int?>(null) }

    val bulkSelectedIds = remember { mutableStateListOf<String>() }
    var previewBitmaps by remember { mutableStateOf<List<Bitmap>?>(null) }
    var previewPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewTitle by remember { mutableStateOf("") }
    var isRenderingPdf by remember { mutableStateOf(false) }

    val validationIssues = remember(className, academicSession, issueDateIso, entries.toList()) {
        DateSheetHelpers.validateDateSheet(
            className = className,
            academicSession = academicSession,
            issueDateIso = issueDateIso,
            entries = entries.toList(),
        )
    }
    val hasBlockingIssues = validationIssues.any { it.isBlocking }

    fun currentSheet(): UrduDateSheet = UrduDateSheet(
        id = editingId,
        jamiahNameUrdu = jamiahNameUrdu.trim().ifBlank { "جامعہ محمدیہ بدریہ" },
        examType = examType,
        examTitleUrdu = examTitleUrdu.trim().ifBlank { examType.urduLabel },
        academicSession = academicSession.trim(),
        classId = classId,
        className = className.trim(),
        section = section.trim(),
        entries = entries.toList(),
        instructionsUrdu = instructionsUrdu,
        issueDateIso = issueDateIso.trim(),
        authorizedSignatureTitle = signatureTitle.trim(),
        includePrincipalSignature = includePrincipalSig,
    )

    fun loadSheetIntoEditor(sheet: UrduDateSheet) {
        editingId = sheet.id
        jamiahNameUrdu = sheet.jamiahNameUrdu
        examType = sheet.examType
        examTitleUrdu = sheet.examTitleUrdu
        academicSession = sheet.academicSession
        classId = sheet.classId
        className = sheet.className
        section = sheet.section
        instructionsUrdu = sheet.instructionsUrdu
        issueDateIso = sheet.issueDateIso
        signatureTitle = sheet.authorizedSignatureTitle
        includePrincipalSig = sheet.includePrincipalSignature
        entries.clear()
        entries.addAll(sheet.entries)
    }

    fun openDatePicker(currentIso: String, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        if (DateSheetHelpers.isValidIsoDate(currentIso)) {
            val parts = currentIso.split("-")
            cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onPicked(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    fun populateClassSubjects() {
        val matchingSubjects = subjects.filter {
            (classId.isNotBlank() && it.classId == classId) ||
                (className.isNotBlank() && it.className.equals(className, ignoreCase = true))
        }
        val namesToAdd = if (matchingSubjects.isNotEmpty()) {
            matchingSubjects.map { it.urduName.ifBlank { it.name } }
        } else {
            DateSheetHelpers.SAMPLE_URDU_SUBJECTS.take(4)
        }
        val existingSet = entries.map { it.subjectUrdu.trim() }.toSet()
        val cal = Calendar.getInstance()
        if (DateSheetHelpers.isValidIsoDate(subjDate)) {
            val parts = subjDate.split("-")
            cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
        }
        var added = 0
        namesToAdd.forEach { rawName ->
            val clean = rawName.trim()
            if (clean.isNotBlank() && clean !in existingSet) {
                val dateIso = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                entries.add(
                    DateSheetEntry(
                        id = UUID.randomUUID().toString().take(8),
                        subjectUrdu = clean,
                        dateIso = dateIso,
                        urduDayName = DateSheetHelpers.computeUrduDayName(dateIso),
                        startTime = subjStart.ifBlank { "09:00" },
                        endTime = subjEnd.ifBlank { "12:00" },
                        roomOrNote = subjRoom.trim(),
                    )
                )
                cal.add(Calendar.DAY_OF_MONTH, 1)
                added++
            }
        }
        if (className.isBlank()) {
            className = classes.firstOrNull()?.let { it.urduName.ifBlank { it.name } } ?: "عام"
        }
        Toast.makeText(
            context,
            if (added > 0) {
                if (matchingSubjects.isNotEmpty()) "Loaded $added registered subject(s)."
                else "Added $added starter subject(s) — edit names/dates as needed."
            } else {
                "All listed subjects are already in the schedule."
            },
            Toast.LENGTH_SHORT
        ).show()
    }

    fun explainBlockingIssue(): Boolean {
        val blocker = validationIssues.firstOrNull { it.isBlocking } ?: return false
        Toast.makeText(context, blocker.messageEnglish, Toast.LENGTH_LONG).show()
        return true
    }

    fun buildAndPreview(sheetsToRender: List<UrduDateSheet>, title: String) {
        isRenderingPdf = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = UrduDateSheetPdfGenerator.generateBulkPdfBytes(context, sheetsToRender)
                    val bitmaps = UrduDateSheetPdfGenerator.renderPreviewBitmaps(context, bytes)
                    bytes to bitmaps
                }
            }
            isRenderingPdf = false
            res.onSuccess { (bytes, bmps) ->
                previewPdfBytes = bytes
                previewBitmaps = bmps
                previewTitle = title
            }.onFailure { e ->
                Toast.makeText(context, e.message ?: "Failed to generate Urdu PDF.", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamPortalColors.CanvasWhite)
            .testTag("urdu_date_sheet_screen")
    ) {
        PortalInstitutionTopHeader(
            onBackClick = onBack,
            title = "Urdu Date Sheet • ڈیٹ شیٹ جنریٹر"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Honest Font Status Banner
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (fontStatus.isJameelNooriAvailable) ExamPortalColors.SuccessSoft else ExamPortalColors.WarningSoft
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (fontStatus.isJameelNooriAvailable) ExamPortalColors.SuccessGreen.copy(alpha = 0.5f) else ExamPortalColors.WarningAmber.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("datesheet_font_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (fontStatus.isJameelNooriAvailable) Icons.Rounded.PictureAsPdf else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (fontStatus.isJameelNooriAvailable) ExamPortalColors.SuccessGreen else ExamPortalColors.WarningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Urdu Font: ${fontStatus.activeUrduFontName} | Arabic Font: ${fontStatus.activeArabicFontName}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExamPortalColors.DeepNavy
                            )
                            if (fontStatus.warningMessage != null) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = fontStatus.warningMessage,
                                    fontSize = 11.sp,
                                    color = ExamPortalColors.TextDark
                                )
                            }
                        }
                    }
                }
            }

            // Step 1: Exam Metadata
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("1. Exam & Class Details • امتحان کی تفصیل", fontWeight = FontWeight.Bold, color = ExamPortalColors.DeepNavy)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExamTypeUrdu.entries.forEach { type ->
                                    FilterChip(
                                        selected = examType == type,
                                        onClick = {
                                            examType = type
                                            examTitleUrdu = type.urduLabel
                                        },
                                        label = { Text(type.urduLabel, fontFamily = UrduNastaliqFamily) },
                                        modifier = Modifier.testTag("datesheet_type_${type.name.lowercase()}")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = jamiahNameUrdu,
                                onValueChange = { jamiahNameUrdu = it },
                                label = { Text("نام جامعہ") },
                                textStyle = TextStyle(fontFamily = UrduNastaliqFamily, fontSize = 16.sp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = examTitleUrdu,
                                onValueChange = { examTitleUrdu = it },
                                label = { Text("عنوان امتحان") },
                                textStyle = TextStyle(fontFamily = UrduNastaliqFamily, fontSize = 15.sp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = academicSession,
                                onValueChange = { academicSession = it },
                                label = { Text("Academic Session") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = section,
                                onValueChange = { section = it },
                                label = { Text("Section (Optional)") },
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                        if (classes.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                classes.forEach { cls ->
                                    val label = cls.urduName.ifBlank { cls.name }
                                    FilterChip(
                                        selected = className == label,
                                        onClick = {
                                            classId = cls.id
                                            className = label
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            OutlinedTextField(
                                value = className,
                                onValueChange = { className = it },
                                label = { Text("درجہ / کلاس") },
                                textStyle = TextStyle(fontFamily = UrduNastaliqFamily, fontSize = 15.sp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("datesheet_class_input")
                            )
                        }
                    }
                }
            }

            // Step 2: Add / Edit Subjects
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (editingEntryIdx != null) "Edit Subject • مضمون میں ترمیم" else "2. Add Subject Schedule • مضمون شامل کریں",
                            fontWeight = FontWeight.Bold,
                            color = ExamPortalColors.DeepNavy
                        )
                        OutlinedButton(
                            onClick = { populateClassSubjects() },
                            modifier = Modifier.fillMaxWidth().testTag("datesheet_load_subjects_btn")
                        ) {
                            Icon(Icons.Rounded.LibraryBooks, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (subjects.any { classId.isNotBlank() && it.classId == classId }) {
                                    "Load Class Subjects (درجہ کے مضامین لوڈ کریں)"
                                } else {
                                    "Add Starter Subjects (مضامین تیزی سے شامل کریں)"
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DateSheetHelpers.SAMPLE_URDU_SUBJECTS.forEach { sample ->
                                FilterChip(
                                    selected = subjUrdu == sample,
                                    onClick = { subjUrdu = sample },
                                    label = { Text(sample, fontFamily = UrduNastaliqFamily, fontSize = 12.sp) }
                                )
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            OutlinedTextField(
                                value = subjUrdu,
                                onValueChange = { subjUrdu = it },
                                label = { Text("مضمون کا نام (اردو) *") },
                                textStyle = TextStyle(fontFamily = UrduNastaliqFamily, fontSize = 15.sp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("datesheet_subject_input")
                            )
                            OutlinedTextField(
                                value = subjArabic,
                                onValueChange = { subjArabic = it },
                                label = { Text("عربی عنوان (اختیاری)") },
                                textStyle = TextStyle(fontFamily = UrduDateSheetFontProvider.ArabicComposeFontFamily, fontSize = 15.sp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        val autoDay = remember(subjDate) { DateSheetHelpers.computeUrduDayName(subjDate) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = subjDate,
                                onValueChange = { subjDate = it },
                                label = { Text("Date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("datesheet_date_input")
                            )
                            IconButton(onClick = { openDatePicker(subjDate) { subjDate = it } }) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick date", tint = ExamPortalColors.RoyalBlue)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ExamPortalColors.PaleBlue,
                                border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder)
                            ) {
                                Text(
                                    text = autoDay.ifBlank { "Invalid" },
                                    fontFamily = UrduNastaliqFamily,
                                    color = ExamPortalColors.DeepNavy,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = subjStart,
                                onValueChange = { subjStart = it },
                                label = { Text("Start (HH:mm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = subjEnd,
                                onValueChange = { subjEnd = it },
                                label = { Text("End (HH:mm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = subjRoom,
                            onValueChange = { subjRoom = it },
                            label = { Text("Room / Note (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (subjUrdu.isBlank()) {
                                        Toast.makeText(context, "Subject name is required.", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    val newEntry = DateSheetEntry(
                                        id = editingEntryIdx?.let { entries[it].id } ?: UUID.randomUUID().toString().take(8),
                                        subjectUrdu = subjUrdu.trim(),
                                        subjectArabic = subjArabic.trim(),
                                        dateIso = subjDate.trim(),
                                        urduDayName = DateSheetHelpers.computeUrduDayName(subjDate.trim()),
                                        startTime = subjStart.trim(),
                                        endTime = subjEnd.trim(),
                                        roomOrNote = subjRoom.trim(),
                                    )
                                    val idx = editingEntryIdx
                                    if (idx != null && idx in entries.indices) {
                                        entries[idx] = newEntry
                                        editingEntryIdx = null
                                    } else {
                                        entries.add(newEntry)
                                    }
                                    subjUrdu = ""
                                    subjArabic = ""
                                    subjRoom = ""
                                },
                                modifier = Modifier.testTag("datesheet_add_subject_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (editingEntryIdx != null) "Update Row" else "Add Subject")
                            }
                            if (editingEntryIdx != null) {
                                TextButton(onClick = {
                                    editingEntryIdx = null
                                    subjUrdu = ""
                                    subjArabic = ""
                                    subjRoom = ""
                                }) { Text("Cancel Edit") }
                            }
                        }
                    }
                }
            }

            // Current Schedule Rows
            if (entries.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Schedule Rows (${entries.size})", fontWeight = FontWeight.Bold, color = ExamPortalColors.DeepNavy)
                            entries.forEachIndexed { idx, row ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ExamPortalColors.PaleBlue.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${idx + 1}. ${row.subjectUrdu}",
                                                fontFamily = UrduNastaliqFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = ExamPortalColors.DeepNavy
                                            )
                                            if (row.subjectArabic.isNotBlank()) {
                                                Text(
                                                    row.subjectArabic,
                                                    fontFamily = UrduDateSheetFontProvider.ArabicComposeFontFamily,
                                                    fontSize = 12.sp,
                                                    color = ExamPortalColors.RoyalBlue
                                                )
                                            }
                                            Text(
                                                "${row.dateIso} (${row.urduDayName.ifBlank { DateSheetHelpers.computeUrduDayName(row.dateIso) }}) • ${row.startTime}-${row.endTime}",
                                                fontSize = 11.5.sp,
                                                color = ExamPortalColors.TextMuted
                                            )
                                        }
                                        IconButton(enabled = idx > 0, onClick = {
                                            val item = entries.removeAt(idx)
                                            entries.add(idx - 1, item)
                                        }) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                        }
                                        IconButton(enabled = idx < entries.lastIndex, onClick = {
                                            val item = entries.removeAt(idx)
                                            entries.add(idx + 1, item)
                                        }) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                                        }
                                        IconButton(onClick = {
                                            editingEntryIdx = idx
                                            subjUrdu = row.subjectUrdu
                                            subjArabic = row.subjectArabic
                                            subjDate = row.dateIso
                                            subjStart = row.startTime
                                            subjEnd = row.endTime
                                            subjRoom = row.roomOrNote
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit subject")
                                        }
                                        IconButton(onClick = { entries.removeAt(idx) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete subject", tint = ExamPortalColors.DangerRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Validation & Conflict Warnings
            if (validationIssues.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ExamPortalColors.DangerSoft),
                        border = BorderStroke(1.dp, ExamPortalColors.DangerRed.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("datesheet_validation_banner")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Validation / Conflict Warnings (${validationIssues.size})", fontWeight = FontWeight.Bold, color = ExamPortalColors.DangerRed, fontSize = 13.sp)
                            validationIssues.forEach { issue ->
                                Text("• ${issue.messageEnglish}", fontSize = 11.5.sp, color = ExamPortalColors.TextDark)
                                Text("  ${issue.messageUrdu}", fontFamily = UrduNastaliqFamily, fontSize = 12.sp, color = ExamPortalColors.DangerRed)
                            }
                        }
                    }
                }
            }

            // Instructions & Signature
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("3. Instructions & Signature • ہدایات و دستخط", fontWeight = FontWeight.Bold, color = ExamPortalColors.DeepNavy)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            OutlinedTextField(
                                value = instructionsUrdu,
                                onValueChange = { instructionsUrdu = it },
                                label = { Text("ضروری ہدایات") },
                                textStyle = TextStyle(fontFamily = UrduNastaliqFamily, fontSize = 13.5.sp),
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = signatureTitle,
                                onValueChange = { signatureTitle = it },
                                label = { Text("دستخط کنندہ کا عہدہ") },
                                textStyle = TextStyle(fontFamily = UrduNastaliqFamily, fontSize = 14.sp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = issueDateIso,
                                onValueChange = { issueDateIso = it },
                                label = { Text("Issue Date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { openDatePicker(issueDateIso) { issueDateIso = it } }) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick issue date")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Include Principal Signature Image", fontSize = 13.sp, color = ExamPortalColors.TextDark)
                            Switch(checked = includePrincipalSig, onCheckedChange = { includePrincipalSig = it })
                        }
                    }
                }
            }

            // Primary Action Bar: Preview, Save, Download, Print
            item {
                if (hasBlockingIssues) {
                    Text(
                        text = "Tip: Select a class and tap \"Add Starter Subjects\" or add at least one subject to generate/print the PDF.",
                        fontSize = 12.sp,
                        color = ExamPortalColors.RoyalBlue,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        enabled = !isRenderingPdf,
                        onClick = {
                            if (explainBlockingIssue()) return@Button
                            buildAndPreview(listOf(currentSheet()), "${currentSheet().className} • ${currentSheet().examTitleUrdu}")
                        },
                        modifier = Modifier.testTag("datesheet_preview_pdf_btn")
                    ) {
                        if (isRenderingPdf) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        else Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Preview PDF")
                    }
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = {
                            if (explainBlockingIssue()) return@OutlinedButton
                            onSaveDateSheet(currentSheet())
                        },
                        modifier = Modifier.testTag("datesheet_save_btn")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Record")
                    }
                    OutlinedButton(
                        enabled = !isRenderingPdf,
                        onClick = {
                            if (explainBlockingIssue()) return@OutlinedButton
                            scope.launch {
                                val s = currentSheet()
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val bytes = UrduDateSheetPdfGenerator.generateSinglePdfBytes(context, s)
                                        UrduDateSheetPdfGenerator.savePdfToDownloads(
                                            context,
                                            "DateSheet_${s.className}_${s.academicSession}.pdf",
                                            bytes
                                        ).getOrThrow()
                                    }
                                }
                                res.onSuccess {
                                    Toast.makeText(context, "A4 Urdu PDF saved to Downloads/JamiahBadaria/DateSheets.", Toast.LENGTH_LONG).show()
                                }.onFailure { e ->
                                    Toast.makeText(context, e.message ?: "PDF export failed.", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.testTag("datesheet_download_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download PDF")
                    }
                    OutlinedButton(
                        enabled = !isRenderingPdf,
                        onClick = {
                            if (explainBlockingIssue()) return@OutlinedButton
                            scope.launch {
                                val s = currentSheet()
                                val res = withContext(Dispatchers.IO) {
                                    runCatching { UrduDateSheetPdfGenerator.generateSinglePdfBytes(context, s) }
                                }
                                res.onSuccess { bytes ->
                                    UrduDateSheetPdfGenerator.printDateSheetPdf(context, "Jamiah_DateSheet_${s.className}", bytes)
                                        .onFailure { e ->
                                            Toast.makeText(context, e.message ?: "Printing failed.", Toast.LENGTH_LONG).show()
                                        }
                                }.onFailure { e ->
                                    Toast.makeText(context, e.message ?: "Failed to build PDF for printing.", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.testTag("datesheet_print_btn")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print A4")
                    }
                }
            }

            // Saved Session-Wise Date Sheets & Bulk Multi-Class Export
            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Saved Date Sheets (${savedSheets.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = ExamPortalColors.DeepNavy
                    )
                    if (bulkSelectedIds.isNotEmpty()) {
                        Button(
                            onClick = {
                                val list = savedSheets.filter { it.id in bulkSelectedIds }
                                buildAndPreview(list, "Bulk Date Sheets (${list.size} classes)")
                            },
                            modifier = Modifier.testTag("datesheet_bulk_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.LibraryBooks, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bulk PDF (${bulkSelectedIds.size})")
                        }
                    }
                }
            }

            items(savedSheets, key = { it.id }) { sheet ->
                val checked = sheet.id in bulkSelectedIds
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, ExamPortalColors.SoftBlueBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = {
                            if (checked) bulkSelectedIds.remove(sheet.id) else bulkSelectedIds.add(sheet.id)
                        })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${sheet.className} • ${sheet.examTitleUrdu}",
                                fontFamily = UrduNastaliqFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ExamPortalColors.DeepNavy
                            )
                            Text(
                                "Session: ${sheet.academicSession} • ${sheet.entries.size} subject(s)",
                                fontSize = 11.5.sp,
                                color = ExamPortalColors.TextMuted
                            )
                        }
                        TextButton(onClick = { loadSheetIntoEditor(sheet) }) { Text("Edit") }
                        IconButton(onClick = { buildAndPreview(listOf(sheet), "${sheet.className} • ${sheet.examTitleUrdu}") }) {
                            Icon(Icons.Rounded.Visibility, contentDescription = "Preview saved date sheet")
                        }
                        IconButton(onClick = { onDeleteDateSheet(sheet) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete date sheet", tint = ExamPortalColors.DangerRed)
                        }
                    }
                }
            }
        }
    }

    // Exact PDF Preview Dialog (rendered via Android PdfRenderer so preview == exported PDF 100%)
    if (previewBitmaps != null && previewPdfBytes != null) {
        Dialog(onDismissRequest = { previewBitmaps = null; previewPdfBytes = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.fillMaxSize(0.95f).widthIn(max = 780.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.White
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(previewTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ExamPortalColors.DeepNavy, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            val bytes = previewPdfBytes!!
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    UrduDateSheetPdfGenerator.savePdfToDownloads(context, "DateSheet_${System.currentTimeMillis()}.pdf", bytes)
                                }.onSuccess {
                                    Toast.makeText(context, "Saved PDF to Downloads/JamiahBadaria/DateSheets.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }) { Icon(Icons.Rounded.Download, contentDescription = "Download PDF") }
                        IconButton(onClick = {
                            UrduDateSheetPdfGenerator.printDateSheetPdf(context, "Jamiah_DateSheet", previewPdfBytes!!)
                                .onFailure { e ->
                                    Toast.makeText(context, e.message ?: "Printing failed.", Toast.LENGTH_LONG).show()
                                }
                        }) { Icon(Icons.Rounded.Print, contentDescription = "Print PDF") }
                        IconButton(onClick = { previewBitmaps = null; previewPdfBytes = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                        }
                    }
                    HorizontalDivider(color = ExamPortalColors.SoftBlueBorder)
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF334155)).verticalScroll(rememberScrollState()).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        previewBitmaps!!.forEachIndexed { idx, bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Date Sheet Page ${idx + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

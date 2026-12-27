package com.example.ui.screens.admin.eidskin

import android.net.Uri
import com.example.ui.components.StudentPhotoCropDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EidSkinPortalHelper
import com.example.data.model.EidSkinStudent
import com.example.data.model.Student
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.UrduNastaliqFamily
import com.example.ui.theme.urduAwareFontFamily
import com.example.ui.viewmodel.AdminViewModel
import com.example.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EidSkinRegisteredSelectScreen(
    viewModel: AdminViewModel,
    mainStudents: List<Student>,
    enrolledPortalStudents: List<EidSkinStudent>,
    palette: EidSkinPalette,
    onBack: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    val alreadyAddedRegIds = remember(enrolledPortalStudents) {
        enrolledPortalStudents
            .filter { it.isRegisteredSource && it.registeredStudentId.isNotBlank() }
            .map { it.registeredStudentId }
            .toSet()
    }

    val filteredStudents = remember(mainStudents, searchQuery) {
        val q = searchQuery.trim().lowercase()
        mainStudents
            .sortedBy { it.name.lowercase() }
            .filter { stu ->
                q.isBlank() ||
                    stu.name.lowercase().contains(q) ||
                    stu.rollNumber.lowercase().contains(q) ||
                    stu.className.lowercase().contains(q)
            }
    }

    val selectedStudentsList = remember(mainStudents, selectedIds, alreadyAddedRegIds) {
        mainStudents.filter { it.id in selectedIds && it.id !in alreadyAddedRegIds }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .padding(16.dp)
            .testTag("eid_registered_select_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EidSkinSubHeaderBar(
            title = "Select Registered Students",
            urduSubtitle = "رجسٹرڈ طلباء کا انتخاب • Explicit Opt-In Only",
            palette = palette,
            onBack = onBack
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.emeraldLightContainer,
            border = BorderStroke(1.dp, palette.emeraldBorder)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = palette.emeraldPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Only students you select below will be added to Eid Skin Portal. Main student portal accounts and profiles remain completely untouched.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.bodyText
                )
            }
        }

        EidSkinSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search Jamiah students by name, roll #, or class...",
            palette = palette,
            testTag = "eid_reg_search_input"
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filteredStudents.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Registered Students Found",
                        subtitle = if (mainStudents.isEmpty()) {
                            "No registered students exist in the main institute directory yet."
                        } else {
                            "No students matched your search query."
                        },
                        icon = Icons.Default.HowToReg
                    )
                }
            } else {
                items(filteredStudents, key = { it.id }) { stu ->
                    val alreadyAdded = stu.id in alreadyAddedRegIds
                    val isChecked = alreadyAdded || (stu.id in selectedIds)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !alreadyAdded) {
                                selectedIds = if (stu.id in selectedIds) {
                                    selectedIds - stu.id
                                } else {
                                    selectedIds + stu.id
                                }
                            }
                            .testTag("eid_reg_student_row_${stu.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (alreadyAdded) {
                                palette.creamSurface
                            } else {
                                palette.cardSurface
                            }
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (stu.id in selectedIds) palette.emeraldPrimary else palette.emeraldBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                enabled = !alreadyAdded,
                                onCheckedChange = { checked ->
                                    if (!alreadyAdded) {
                                        selectedIds = if (checked) selectedIds + stu.id else selectedIds - stu.id
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = palette.emeraldPrimary),
                                modifier = Modifier.testTag("eid_reg_checkbox_${stu.id}")
                            )
                            Spacer(Modifier.width(8.dp))
                            EidSkinStudentPhotoThumb(
                                name = stu.name,
                                photoBase64 = stu.photoBase64,
                                photoUrl = stu.photoUrl,
                                palette = palette,
                                size = 44.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stu.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.titleText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(
                                        stu.rollNumber.takeIf { it.isNotBlank() }?.let { "Roll #$it" },
                                        stu.className.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ").ifBlank { "Registered Jamiah Student" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText
                                )
                            }
                            if (alreadyAdded) {
                                StatusPill(
                                    text = "Added",
                                    containerColor = palette.emeraldLightContainer,
                                    contentColor = palette.emeraldPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                viewModel.addRegisteredStudentsToEidPortal(selectedStudentsList) {
                    onBack()
                }
            },
            enabled = selectedStudentsList.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("eid_confirm_add_registered_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.emeraldPrimary,
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (selectedStudentsList.isEmpty()) {
                    "Select Students to Add"
                } else {
                    "Add ${selectedStudentsList.size} Selected Student(s)"
                },
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun EidSkinManualStudentFormScreen(
    viewModel: AdminViewModel,
    editingStudent: EidSkinStudent?,
    existingPortalStudents: List<EidSkinStudent>,
    palette: EidSkinPalette,
    onSaved: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var studentName by rememberSaveable(editingStudent?.id) {
        mutableStateOf(editingStudent?.name.orEmpty())
    }
    var photoBase64 by remember(editingStudent?.id) {
        mutableStateOf(editingStudent?.photoBase64.orEmpty())
    }
    var processingImage by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var showCropDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
            showCropDialog = true
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("eid_manual_student_form"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EidSkinSubHeaderBar(
            title = if (editingStudent == null) "Add Manual Student" else "Edit Student Details",
            urduSubtitle = "دستی طالب علم شامل کریں",
            palette = palette,
            onBack = onBack
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.goldContainer,
            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = palette.emeraldPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Manual students are tracked strictly inside the Eid Skin Collection Portal and do NOT receive any main student portal login or account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.titleText
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = palette.cardSurface),
            border = BorderStroke(1.dp, palette.emeraldBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EidSkinStudentPhotoThumb(
                    name = studentName.ifBlank { "Student" },
                    photoBase64 = photoBase64,
                    photoUrl = "",
                    palette = palette,
                    size = 92.dp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !processingImage,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("eid_manual_student_photo_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, palette.emeraldPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.emeraldPrimary)
                    ) {
                        if (processingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoBase64.isBlank()) "Optional Photo" else "Change Photo")
                    }

                    if (photoBase64.isNotBlank()) {
                        IconButton(
                            onClick = {
                                pendingCropUri = null
                                showCropDialog = true
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Default.Crop, contentDescription = "Crop Photo", tint = palette.emeraldPrimary)
                        }

                        TextButton(
                            onClick = { photoBase64 = "" },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove photo", tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(4.dp))
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                OutlinedTextField(
                    value = studentName,
                    onValueChange = {
                        studentName = it
                        formError = null
                    },
                    label = { Text("Student Name * (طالب علم کا نام)", fontFamily = UrduNastaliqFamily) },
                    placeholder = { Text("e.g., Muhammad Ahmad") },
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = urduAwareFontFamily(studentName)),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.emeraldPrimary,
                        unfocusedBorderColor = palette.emeraldBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("eid_manual_student_name_input")
                )

                if (formError != null) {
                    Text(
                        text = formError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val clean = studentName.trim()
                            if (clean.isEmpty()) {
                                formError = "Student Name is required."
                                return@Button
                            }
                            val normalized = EidSkinPortalHelper.normalizeName(clean)
                            val duplicate = existingPortalStudents.any {
                                !it.isRegisteredSource &&
                                    it.id != editingStudent?.id &&
                                    EidSkinPortalHelper.normalizeName(it.name) == normalized
                            }
                            if (duplicate) {
                                formError = "A manual student named \"$clean\" already exists in this portal."
                                return@Button
                            }
                            viewModel.saveManualEidSkinStudent(
                                existing = editingStudent,
                                name = clean,
                                photoBase64 = photoBase64,
                                onSuccess = { savedId -> onSaved(savedId) }
                            )
                        },
                        enabled = !processingImage,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("eid_manual_student_save_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.emeraldPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (editingStudent == null) "Save Student" else "Update Student",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showCropDialog) {
        StudentPhotoCropDialog(
            imageUri = pendingCropUri,
            imageBase64 = if (pendingCropUri == null) photoBase64 else null,
            onDismiss = {
                showCropDialog = false
                pendingCropUri = null
            },
            onPhotoCropped = { cropped ->
                photoBase64 = cropped
                showCropDialog = false
                pendingCropUri = null
            }
        )
    }
}


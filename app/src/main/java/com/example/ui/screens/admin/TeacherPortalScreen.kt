package com.example.ui.screens.admin

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Approval
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ApprovalCategory
import com.example.data.model.ApprovalRequest
import com.example.data.model.AttendanceRecord
import com.example.data.model.DailyHomeworkRecord
import com.example.data.model.HifzLessonRecord
import com.example.data.model.InstituteClass
import com.example.data.model.LessonPlan
import com.example.data.model.RoleAccessEvaluator
import com.example.data.model.SmartAutomationEngine
import com.example.data.model.SmartNotification
import com.example.data.model.Student
import com.example.data.model.SyllabusProgress
import com.example.data.model.Teacher
import com.example.data.model.TimetableEntry
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill

/**
 * Professional Teacher Portal & Profile.
 * Enforces assigned-class isolation and STRICT PHOTO RULE:
 * If the teacher has no photo, NO empty image container, icon, or blank placeholder is rendered.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherPortalScreen(
    teacher: Teacher,
    classes: List<InstituteClass>,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    homework: List<DailyHomeworkRecord>,
    lessonPlans: List<LessonPlan>,
    syllabusProgress: List<SyllabusProgress>,
    hifzLessons: List<HifzLessonRecord>,
    timetable: List<TimetableEntry>,
    notifications: List<SmartNotification>,
    approvals: List<ApprovalRequest>,
    instituteName: String = "Jamiah Muhammadia Badaria",
    onOpenClassWorkspace: () -> Unit,
    onSaveLessonPlan: (LessonPlan) -> Unit,
    onSaveSyllabus: (SyllabusProgress) -> Unit,
    onSaveHifzLesson: (HifzLessonRecord) -> Unit,
    onSubmitLeave: (ApprovalRequest) -> Unit,
    onSignOut: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    isBusy: Boolean = false,
) {
    var activeTab by remember { mutableStateOf("overview") }
    var showAddLesson by remember { mutableStateOf(false) }
    var showAddSyllabus by remember { mutableStateOf(false) }
    var showAddHifz by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    val assignedClasses = remember(classes, teacher) {
        classes.filter { cls ->
            RoleAccessEvaluator.isTeacherAssignedToClass(teacher, cls.id, cls.name)
        }
    }
    val assignedStudents = remember(students, teacher) {
        students.filter { st ->
            RoleAccessEvaluator.isTeacherAssignedToClass(teacher, st.classId, st.className)
        }
    }
    val myTimetable = remember(timetable, teacher) {
        timetable.filter { it.teacherEmail.equals(teacher.email, true) || it.teacherName.equals(teacher.name, true) }
    }
    val myPlans = remember(lessonPlans, teacher) {
        lessonPlans.filter { it.teacherEmail.equals(teacher.email, true) || it.teacherUid == teacher.teacherUid }
    }
    val mySyllabus = remember(syllabusProgress, teacher) {
        syllabusProgress.filter { it.teacherEmail.equals(teacher.email, true) || it.teacherUid == teacher.teacherUid }
    }
    val myLeaves = remember(approvals, teacher) {
        approvals.filter { it.requestedByEmail.equals(teacher.email, true) }
    }
    val hifzAuthorized = remember(teacher) {
        teacher.allowedPermissions.any { it.equals("HIFZ", true) } ||
            teacher.departmentName.contains("Hifz", ignoreCase = true) ||
            teacher.subjectSpecialty.contains("Hifz", ignoreCase = true) ||
            teacher.subjectSpecialty.contains("Quran", ignoreCase = true)
    }

    val navItems = buildList {
        add(JmbNavEntry("overview", "Dashboard", Icons.Rounded.Dashboard, "tch_nav_overview") { activeTab = "overview" })
        add(JmbNavEntry("classes", "Classes (${assignedClasses.size})", Icons.Rounded.School, "tch_nav_classes") { activeTab = "classes" })
        add(JmbNavEntry("lessons", "Lessons", Icons.Rounded.MenuBook, "tch_nav_lessons") { activeTab = "lessons" })
        add(JmbNavEntry("syllabus", "Syllabus", Icons.Rounded.EventAvailable, "tch_nav_syllabus") { activeTab = "syllabus" })
        if (hifzAuthorized) {
            add(JmbNavEntry("hifz", "Hifz", Icons.Rounded.AutoStories, "tch_nav_hifz") { activeTab = "hifz" })
        }
        add(JmbNavEntry("timetable", "Timetable", Icons.Rounded.CalendarMonth, "tch_nav_timetable") { activeTab = "timetable" })
        add(JmbNavEntry("leaves", "Leaves", Icons.Rounded.Approval, "tch_nav_leaves") { activeTab = "leaves" })
        add(JmbNavEntry("notifications", "Alerts", Icons.Rounded.NotificationsActive, "tch_nav_notifications") { activeTab = "notifications" })
        add(JmbNavEntry("profile", "Profile", Icons.Rounded.Person, "tch_nav_profile") { activeTab = "profile" })
    }

    JmbPortalShell(
        portalTitle = "Teacher Portal",
        instituteName = instituteName,
        tagline = teacher.departmentName.ifBlank { "Faculty Workspace" },
        adminLabel = teacher.name.ifBlank { "Teacher" },
        navItems = navItems,
        selectedNavId = activeTab,
        onBack = onSignOut,
        onRefresh = onRefresh,
        isBusy = isBusy,
        screenTestTag = "teacher_portal_screen"
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().background(JmbPortalPalette.canvasBackground())
        ) {
            when (activeTab) {
                "overview" -> {
                    item {
                        TeacherIdentityCard(teacher = teacher)
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(color = JmbPortalPalette.cardSurface(), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Assigned Classes", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                    Text("${assignedClasses.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                                }
                            }
                            Surface(color = JmbPortalPalette.cardSurface(), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Assigned Students", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                    Text("${assignedStudents.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                                }
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = onOpenClassWorkspace,
                            colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("tch_open_workspace_btn")
                        ) {
                            Text("Open Attendance, Homework & Marks Workspace")
                        }
                    }
                    item {
                        Text("Recent Alerts (${notifications.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                    }
                    items(notifications.take(5), key = { it.id }) { n ->
                        Card(colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(n.title, fontWeight = FontWeight.SemiBold)
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                            }
                        }
                    }
                }

                "classes" -> {
                    if (assignedClasses.isEmpty()) {
                        item { EmptyStateCard("No Classes Assigned", "Only classes assigned by administration are accessible in your Teacher Portal.") }
                    } else {
                        items(assignedClasses, key = { it.id }) { cls ->
                            val count = assignedStudents.count { it.classId == cls.id }
                            Card(colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("${cls.name} ${cls.section}".trim(), fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                                        Text("Room: ${cls.roomNumber.ifBlank { "—" }} • $count students", style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                                    }
                                    StatusPill("Assigned", JmbPortalPalette.SubmittedBg, JmbPortalPalette.SubmittedFg)
                                }
                            }
                        }
                    }
                }

                "lessons" -> {
                    item {
                        Button(onClick = { showAddLesson = true }, colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy), modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Add Lesson Plan")
                        }
                    }
                    if (myPlans.isEmpty()) {
                        item { EmptyStateCard("No Lesson Plans Yet", "Plan your daily lessons by class and subject.") }
                    } else {
                        items(myPlans, key = { it.id }) { p ->
                            Card(colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${p.subjectName} — ${p.topic}", fontWeight = FontWeight.Bold)
                                        StatusPill(p.status, JmbPortalPalette.CheckedBg, JmbPortalPalette.CheckedFg)
                                    }
                                    Text("${p.className} • ${p.dateIso}", style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                    if (p.objectives.isNotBlank()) Text(p.objectives, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                "syllabus" -> {
                    item {
                        Button(onClick = { showAddSyllabus = true }, colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy), modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Update Syllabus Progress")
                        }
                    }
                    if (mySyllabus.isEmpty()) {
                        item { EmptyStateCard("No Syllabus Entries", "Track chapter completion percentage for your assigned subjects.") }
                    } else {
                        items(mySyllabus, key = { it.id }) { s ->
                            Card(colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${s.subjectName}: ${s.chapterTitle}", fontWeight = FontWeight.Bold)
                                        Text("${s.completionPercent}%", fontWeight = FontWeight.Bold, color = JmbPortalPalette.TopBarNavy)
                                    }
                                    LinearProgressIndicator(progress = { (s.completionPercent / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                    Text(s.className, style = MaterialTheme.typography.labelSmall, color = JmbPortalPalette.mutedTextColor())
                                }
                            }
                        }
                    }
                }

                "hifz" -> {
                    item {
                        Button(onClick = { showAddHifz = true }, colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy), modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Record Hifz Lesson (Sabak/Sabqi/Manzil)")
                        }
                    }
                    if (hifzLessons.isEmpty()) {
                        item { EmptyStateCard("No Hifz Entries", "Log daily Sabak, Sabqi, and Manzil progress for Hifz students.") }
                    } else {
                        items(hifzLessons.take(50), key = { it.id }) { h ->
                            Card(colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${h.studentName} (${h.dateIso})", fontWeight = FontWeight.Bold)
                                        StatusPill(h.quality, JmbPortalPalette.SubmittedBg, JmbPortalPalette.SubmittedFg)
                                    }
                                    Text("Sabak: ${h.sabak} | Sabqi: ${h.sabqi} | Manzil: ${h.manzil}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                "timetable" -> {
                    if (myTimetable.isEmpty()) {
                        item { EmptyStateCard("No Timetable Assigned", "Your weekly class schedule will appear here once published.") }
                    } else {
                        items(myTimetable, key = { it.id }) { entry ->
                            Card(colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("${entry.dayOfWeek}: ${entry.subjectName}", fontWeight = FontWeight.Bold)
                                        Text("${entry.className} • Room: ${entry.room.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                                    }
                                    StatusPill("${entry.startTime}-${entry.endTime}", JmbPortalPalette.CheckedBg, JmbPortalPalette.CheckedFg)
                                }
                            }
                        }
                    }
                }

                "leaves" -> {
                    item {
                        Button(onClick = { showLeaveDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = JmbPortalPalette.TopBarNavy), modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Apply for Leave")
                        }
                    }
                    if (myLeaves.isEmpty()) {
                        item { EmptyStateCard("No Leave Applications", "Submit leave requests for approval here.") }
                    } else {
                        items(myLeaves, key = { it.id }) { l ->
                            Card(colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(l.title, fontWeight = FontWeight.Bold)
                                        Text(l.description, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                                    }
                                    StatusPill(l.statusEnum.label, JmbPortalPalette.PendingBg, JmbPortalPalette.PendingFg)
                                }
                            }
                        }
                    }
                }

                "notifications" -> {
                    if (notifications.isEmpty()) {
                        item { EmptyStateCard("All Caught Up", "No attendance reminders or institutional alerts at this moment.") }
                    } else {
                        items(notifications, key = { it.id }) { n ->
                            Card(colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(n.title, fontWeight = FontWeight.Bold)
                                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                                }
                            }
                        }
                    }
                }

                else -> {
                    item { TeacherIdentityCard(teacher = teacher) }
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()), border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Profile Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                                HorizontalDivider(color = JmbPortalPalette.cardBorder())
                                ProfileField("Teacher ID", teacher.teacherCode.ifBlank { teacher.id.take(10) })
                                ProfileField("Email", teacher.email)
                                ProfileField("Contact", teacher.phone.ifBlank { "Not provided" })
                                ProfileField("Qualification", teacher.qualification.ifBlank { "—" })
                                ProfileField("Department", teacher.departmentName.ifBlank { "Academic" })
                                ProfileField("Joining Date", teacher.joiningDate.ifBlank { "—" })
                                ProfileField("Status", teacher.employmentStatus.ifBlank { if (teacher.isActive) "Active" else "Inactive" })
                                ProfileField("Subjects", teacher.subjectSpecialty.ifBlank { "—" })
                                ProfileField("Responsibilities", teacher.responsibilities.ifBlank { "Class teaching & student mentoring" })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddLesson) {
        var subject by remember { mutableStateOf(teacher.subjectSpecialty) }
        var topic by remember { mutableStateOf("") }
        var objectives by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddLesson = false },
            title = { Text("New Lesson Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = objectives, onValueChange = { objectives = it }, label = { Text("Objectives") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (topic.isBlank()) return@Button
                    val cls = assignedClasses.firstOrNull()
                    onSaveLessonPlan(
                        LessonPlan(
                            teacherUid = teacher.teacherUid,
                            teacherEmail = teacher.email,
                            teacherName = teacher.name,
                            classId = cls?.id.orEmpty(),
                            className = cls?.name.orEmpty(),
                            subjectName = subject,
                            topic = topic,
                            objectives = objectives,
                            dateIso = SmartAutomationEngine.nowIsoDate()
                        )
                    )
                    showAddLesson = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddLesson = false }) { Text("Cancel") } }
        )
    }

    if (showAddSyllabus) {
        var subject by remember { mutableStateOf(teacher.subjectSpecialty) }
        var chapter by remember { mutableStateOf("") }
        var pct by remember { mutableFloatStateOf(50f) }
        AlertDialog(
            onDismissRequest = { showAddSyllabus = false },
            title = { Text("Syllabus Progress") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Completion: ${pct.toInt()}%")
                    Slider(value = pct, onValueChange = { pct = it }, valueRange = 0f..100f)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (chapter.isBlank()) return@Button
                    val cls = assignedClasses.firstOrNull()
                    onSaveSyllabus(
                        SyllabusProgress(
                            teacherUid = teacher.teacherUid,
                            teacherEmail = teacher.email,
                            classId = cls?.id.orEmpty(),
                            className = cls?.name.orEmpty(),
                            subjectName = subject,
                            chapterTitle = chapter,
                            completionPercent = pct.toInt()
                        )
                    )
                    showAddSyllabus = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddSyllabus = false }) { Text("Cancel") } }
        )
    }

    if (showAddHifz) {
        var studentName by remember { mutableStateOf(assignedStudents.firstOrNull()?.name.orEmpty()) }
        var sabak by remember { mutableStateOf("") }
        var sabqi by remember { mutableStateOf("") }
        var manzil by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddHifz = false },
            title = { Text("Record Hifz Progress") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Student Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sabak, onValueChange = { sabak = it }, label = { Text("Sabak") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sabqi, onValueChange = { sabqi = it }, label = { Text("Sabqi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = manzil, onValueChange = { manzil = it }, label = { Text("Manzil") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (studentName.isBlank()) return@Button
                    val st = assignedStudents.firstOrNull { it.name.equals(studentName, true) }
                    onSaveHifzLesson(
                        HifzLessonRecord(
                            studentId = st?.id.orEmpty(),
                            studentName = studentName,
                            rollNumber = st?.rollNumber.orEmpty(),
                            classId = st?.classId.orEmpty(),
                            className = st?.className.orEmpty(),
                            dateIso = SmartAutomationEngine.nowIsoDate(),
                            sabak = sabak,
                            sabqi = sabqi,
                            manzil = manzil,
                            teacherEmail = teacher.email,
                            teacherName = teacher.name
                        )
                    )
                    showAddHifz = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddHifz = false }) { Text("Cancel") } }
        )
    }

    if (showLeaveDialog) {
        var title by remember { mutableStateOf("Leave Request") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Apply for Leave") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Dates & Reason *") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isBlank() || reason.isBlank()) return@Button
                    onSubmitLeave(
                        ApprovalRequest(
                            category = ApprovalCategory.LEAVE.storageValue,
                            title = title.trim(),
                            description = reason.trim(),
                            departmentId = teacher.departmentId,
                            departmentName = teacher.departmentName,
                            requestedByName = teacher.name,
                            requestedByRole = "teacher"
                        )
                    )
                    showLeaveDialog = false
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showLeaveDialog = false }) { Text("Cancel") } }
        )
    }
}

/**
 * STRICT PHOTO RULE: Renders the photo ONLY if photoBase64 or photoUrl is actually present.
 * When no photo exists, renders ZERO image box, icon, circle, or blank placeholder.
 */
@Composable
fun TeacherIdentityCard(teacher: Teacher) {
    val decodedBitmap = remember(teacher.photoBase64) {
        if (teacher.photoBase64.isBlank()) null
        else runCatching {
            val bytes = Base64.decode(teacher.photoBase64.substringAfter("base64,", teacher.photoBase64), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("teacher_identity_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap.asImageBitmap(),
                    contentDescription = "Teacher photo of ${teacher.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(CircleShape).testTag("teacher_profile_photo")
                )
            } else if (teacher.photoUrl.isNotBlank()) {
                AsyncImage(
                    model = teacher.photoUrl,
                    contentDescription = "Teacher photo of ${teacher.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(CircleShape).testTag("teacher_profile_photo")
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(teacher.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = JmbPortalPalette.headingColor())
                if (teacher.subjectSpecialty.isNotBlank()) {
                    Text(teacher.subjectSpecialty, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
                }
                Text(
                    listOfNotNull(
                        teacher.departmentName.takeIf { it.isNotBlank() },
                        teacher.teacherCode.takeIf { it.isNotBlank() }?.let { "ID: $it" }
                    ).joinToString(" • ").ifBlank { teacher.employmentStatus.ifBlank { "Active Faculty" } },
                    style = MaterialTheme.typography.labelSmall,
                    color = JmbPortalPalette.mutedTextColor()
                )
            }
            StatusPill(
                teacher.employmentStatus.ifBlank { if (teacher.isActive) "Active" else "Inactive" },
                JmbPortalPalette.SubmittedBg,
                JmbPortalPalette.SubmittedFg
            )
        }
    }
}

@Composable
private fun ProfileField(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = JmbPortalPalette.mutedTextColor())
        Spacer(Modifier.size(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = JmbPortalPalette.headingColor())
    }
}

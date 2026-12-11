package com.example.feature.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.firebase.CloudClassroom
import com.example.core.firebase.CloudClassroomAssignment
import com.example.core.firebase.CloudSubmission
import com.example.core.firebase.CloudUserProfile
import com.example.core.glass.LiquidGlassCard
import com.example.core.ui.PyStudioExpandableBottomSheet
import com.example.core.ui.SheetDetent

/**
 * Dedicated Teacher Dashboard for managing assigned Class XI & XII Computer Science sections,
 * publishing assignments, and reviewing/grading student submissions.
 */
@Composable
fun TeacherDashboardScreen(
    teacherName: String,
    classrooms: List<CloudClassroom>,
    selectedClassroom: CloudClassroom?,
    assignments: List<CloudClassroomAssignment>,
    submissions: List<CloudSubmission>,
    students: List<CloudUserProfile> = emptyList(),
    initialSection: Int = 0, // 0=Overview, 1=Classes, 2=Create, 3=Submissions
    onSelectClassroom: (CloudClassroom) -> Unit,
    onCreateAssignment: (classroomId: String, title: String, instructions: String, language: String, starterCode: String, maxMarks: Long, dueLabel: String, assignmentType: String, quizQuestionsJson: String) -> Unit,
    onPublishLesson: (classroomId: String, title: String, summary: String, bodyMarkdown: String, starterCode: String, language: String) -> Unit = { _, _, _, _, _, _ -> },
    onPublishAnnouncement: (classroomId: String, memberUids: List<String>, title: String, body: String) -> Unit = { _, _, _, _ -> },
    onGradeSubmission: (submissionId: String, marksAwarded: Long, feedback: String, status: String) -> Unit,
    onToggleStudentStatus: (studentUid: String, newStatus: String) -> Unit = { _, _ -> },
    onUpdateStudentProfile: (studentUid: String, classLevel: String, section: String, rollNumber: String) -> Unit = { _, _, _, _ -> },
    onEnrollStudentInClass: (classroomId: String, studentUid: String) -> Unit = { _, _ -> },
    onSaveAttendance: (classroomId: String, dateKey: String, presentUids: List<String>, absentUids: List<String>) -> Unit = { _, _, _, _ -> },
    onBulkEnrollCsv: (classroomId: String, csvText: String) -> Unit = { _, _ -> },
    onOpenEditor: () -> Unit = {},
    onOpenTerminal: () -> Unit = {},
    onOpenSqlStudio: () -> Unit = {},
    onOpenPracticals: () -> Unit = {},
    onTestStudentCode: (fileName: String, code: String) -> Unit = { _, _ -> },
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val context = androidx.compose.ui.platform.LocalContext.current

    var showCreateAssignment by remember(initialSection) { mutableStateOf(initialSection == 2) }
    var showCreateLesson by remember { mutableStateOf(false) }
    var showAnnouncement by remember { mutableStateOf(false) }
    var showAttendanceSheet by remember { mutableStateOf(false) }
    var showCsvEnrollSheet by remember { mutableStateOf(false) }
    var submissionFilter by remember { mutableStateOf("ALL") }
    var reviewingSubmission by remember { mutableStateOf<CloudSubmission?>(null) }
    var studentSearch by remember { mutableStateOf("") }
    var editingStudent by remember { mutableStateOf<CloudUserProfile?>(null) }

    val studentList = remember(students, studentSearch) {
        students.filter {
            it.role.equals("student", ignoreCase = true) &&
                (studentSearch.isBlank() || it.displayName.contains(studentSearch, ignoreCase = true) || it.userId.contains(studentSearch, ignoreCase = true))
        }
    }

    val filteredSubmissions = remember(submissions, submissionFilter) {
        if (submissionFilter == "ALL") submissions
        else submissions.filter { it.status.equals(submissionFilter, ignoreCase = true) }
    }

    Box(modifier = modifier.fillMaxSize().testTag("teacher_dashboard_screen")) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onOpenDrawer, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Open sidebar", tint = tokens.strongText)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val headerTitle = when (initialSection) {
                            1 -> "My Classes"
                            2 -> "Create Content"
                            3 -> "Review Submissions"
                            else -> "Teacher Overview"
                        }
                        Text(headerTitle, style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                        Text(
                            text = "${teacherName.ifBlank { "Faculty" }} • Computer Science",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                    }
                }
            }

            // Summary metrics
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TeacherMetricTile("Classes", "${classrooms.size}", Modifier.weight(1f))
                    TeacherMetricTile("Assignments", "${assignments.size}", Modifier.weight(1f))
                    TeacherMetricTile("Submissions", "${submissions.size}", Modifier.weight(1f))
                }
            }

            // Teacher Coding Studio Tools (same Python Editor, Terminal, SQL & Practicals)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Teacher Coding Studio", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        OutlinedButton(onClick = onOpenEditor, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Python Editor")
                        }
                        OutlinedButton(onClick = onOpenTerminal, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Terminal & REPL")
                        }
                        OutlinedButton(onClick = onOpenSqlStudio, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SQL Studio")
                        }
                        OutlinedButton(onClick = onOpenPracticals, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Practicals")
                        }
                    }
                }
            }

            // Assigned Classes
            item {
                Text("Assigned Classes", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
            }
            if (classrooms.isEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No classes assigned yet. Ask your administrator to assign your Class XI / XII sections.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.subtleText
                        )
                    }
                }
            } else {
                items(classrooms, key = { it.id }) { cls ->
                    val selected = selectedClassroom?.id == cls.id
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 1.5.dp else 0.75.dp,
                                color = if (selected) accent else tokens.dividerColor,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { onSelectClassroom(cls) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cls.name, style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                Text(
                                    "${cls.classLevel.replace('_', ' ')} ${if (cls.section.isNotBlank()) "• Section ${cls.section}" else ""} • ${cls.memberUids.size} students",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.subtleText
                                )
                            }
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = accent)
                        }
                    }
                }
            }

            // Quick Publish Actions (Assignment, Custom Lesson, Announcement)
            if (selectedClassroom != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showCreateAssignment = true },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Publish Assignment for ${selectedClassroom.name}")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showCreateLesson = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Lesson")
                            }
                            OutlinedButton(
                                onClick = { showAnnouncement = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Announce")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showAttendanceSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Attendance", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showCsvEnrollSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("CSV Enroll", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val csvBuilder = StringBuilder("Student,AssignmentID,Status,Marks,Feedback\n")
                                    submissions.forEach { s ->
                                        val cleanName = s.studentName.replace(",", " ")
                                        val cleanFb = s.teacherFeedback.replace(",", " ").replace("\n", " ")
                                        csvBuilder.append("$cleanName,${s.assignmentId},${s.status},${s.marksAwarded},$cleanFb\n")
                                    }
                                    val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        putExtra(android.content.Intent.EXTRA_SUBJECT, "${selectedClassroom.name} Gradebook CSV")
                                        putExtra(android.content.Intent.EXTRA_TEXT, csvBuilder.toString())
                                    }
                                    context.startActivity(android.content.Intent.createChooser(sendIntent, "Export Gradebook CSV"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Export CSV", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Submissions to Review
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Student Submissions", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL" to "All", "submitted" to "Pending", "graded" to "Graded", "returned" to "Returned").forEach { (key, label) ->
                            val active = submissionFilter == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                    .border(0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                    .clickable { submissionFilter = key }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) accent else tokens.strongText)
                            }
                        }
                    }
                }
            }
            if (filteredSubmissions.isEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No student submissions match this filter.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                    }
                }
            } else {
                items(filteredSubmissions, key = { it.id }) { sub ->
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { reviewingSubmission = sub }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sub.studentName, style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                                Text(
                                    text = if (sub.status == "graded") "${sub.marksAwarded} marks" else sub.status.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sub.status == "graded") Color(0xFF30D158) else accent
                                )
                            }
                            Text(
                                text = sub.sourceCode.lines().take(2).joinToString("\n"),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.RateReview, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text("Tap to review & grade", style = MaterialTheme.typography.labelSmall, color = accent)
                            }
                        }
                    }
                }
            }

            // A-to-Z Student Management (Teacher IS Admin)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Student Management (${studentList.size})", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                    OutlinedTextField(
                        value = studentSearch,
                        onValueChange = { studentSearch = it },
                        placeholder = { Text("Search students by name or User ID...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            items(studentList, key = { it.uid.ifBlank { it.id } }) { stu ->
                val isDisabled = stu.accountStatus == "disabled"
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingStudent = stu }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${stu.displayName} (${stu.userId.ifBlank { stu.uid.take(8) }})", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            Text(
                                "${stu.classLevel.replace('_', ' ')} ${if (stu.section.isNotBlank()) "Sec ${stu.section}" else ""} ${if (stu.rollNumber.isNotBlank()) "• Roll ${stu.rollNumber}" else ""} • ${stu.accountStatus}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDisabled) Color(0xFFFF453A) else tokens.subtleText
                            )
                        }
                        Text("Manage", style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }
            }
        }

        // Edit / Enroll / Disable Student Sheet
        val targetStu = editingStudent
        PyStudioExpandableBottomSheet(
            visible = targetStu != null,
            title = "Manage ${targetStu?.displayName ?: "Student"}",
            subtitle = "Update class, section, roll number, enrollment, or account status.",
            initialDetent = SheetDetent.MEDIUM,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { editingStudent = null },
            testTagName = "teacher_manage_student_sheet"
        ) {
            if (targetStu != null) {
                var clsLevel by remember(targetStu.uid) { mutableStateOf(targetStu.classLevel) }
                var sec by remember(targetStu.uid) { mutableStateOf(targetStu.section) }
                var roll by remember(targetStu.uid) { mutableStateOf(targetStu.rollNumber) }
                val isDisabled = targetStu.accountStatus == "disabled"
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("CLASS_XI" to "Class XI CS", "CLASS_XII" to "Class XII CS").forEach { (id, label) ->
                            val active = clsLevel == id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) accent else tokens.surfaceGlass)
                                    .clickable { clsLevel = id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(label, color = if (active) Color.White else tokens.strongText, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sec, onValueChange = { sec = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll No.") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            onUpdateStudentProfile(targetStu.uid, clsLevel, sec, roll)
                            editingStudent = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Student Details") }
                    if (selectedClassroom != null) {
                        OutlinedButton(
                            onClick = {
                                onEnrollStudentInClass(selectedClassroom.id, targetStu.uid)
                                editingStudent = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Enroll in ${selectedClassroom.name}") }
                    }
                    OutlinedButton(
                        onClick = {
                            onToggleStudentStatus(targetStu.uid, if (isDisabled) "active" else "disabled")
                            editingStudent = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isDisabled) "Reactivate Account" else "Disable Account") }
                }
            }
        }

        // Create Assignment / Quiz / Homework Sheet
        PyStudioExpandableBottomSheet(
            visible = showCreateAssignment && selectedClassroom != null,
            title = "Publish Assignment, Quiz or Homework",
            subtitle = "Automatically delivered to students in ${selectedClassroom?.name ?: "class"}.",
            initialDetent = SheetDetent.EXPANDED,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showCreateAssignment = false },
            testTagName = "teacher_create_assignment_sheet"
        ) {
            var assignmentType by remember { mutableStateOf("ASSIGNMENT") }
            var title by remember { mutableStateOf("") }
            var instructions by remember { mutableStateOf("") }
            var starterCode by remember { mutableStateOf("# Starter code\n") }
            var maxMarks by remember { mutableStateOf("10") }
            var dueLabel by remember { mutableStateOf("This Friday") }
            var quizDraftQuestions by remember { mutableStateOf<List<Triple<String, List<String>, Int>>>(emptyList()) }
            var qPrompt by remember { mutableStateOf("") }
            var qOptA by remember { mutableStateOf("") }
            var qOptB by remember { mutableStateOf("") }
            var qOptC by remember { mutableStateOf("") }
            var qOptD by remember { mutableStateOf("") }
            var qCorrect by remember { mutableStateOf(0) }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("ASSIGNMENT" to "Coding", "QUIZ" to "Quiz / Test", "HOMEWORK" to "Homework").forEach { (typeKey, typeLabel) ->
                        val active = assignmentType == typeKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                .border(0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                .clickable { assignmentType = typeKey }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(typeLabel, style = MaterialTheme.typography.labelMedium, color = if (active) accent else tokens.strongText)
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                if (assignmentType == "ASSIGNMENT") {
                    OutlinedTextField(value = starterCode, onValueChange = { starterCode = it }, label = { Text("Starter Code") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                } else if (assignmentType == "QUIZ") {
                    Text("Quiz Questions (${quizDraftQuestions.size} added)", style = MaterialTheme.typography.labelLarge, color = accent)
                    quizDraftQuestions.forEachIndexed { idx, item ->
                        Text("${idx + 1}. ${item.first} (Ans: Option ${'A' + item.third})", style = MaterialTheme.typography.bodySmall, color = tokens.strongText)
                    }
                    OutlinedTextField(value = qPrompt, onValueChange = { qPrompt = it }, label = { Text("Question") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = qOptA, onValueChange = { qOptA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = qOptB, onValueChange = { qOptB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = qOptC, onValueChange = { qOptC = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = qOptD, onValueChange = { qOptD = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Correct:", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
                        listOf("A", "B", "C", "D").forEachIndexed { idx, lbl ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (qCorrect == idx) accent.copy(alpha = 0.20f) else tokens.surfaceGlass)
                                    .clickable { qCorrect = idx }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelMedium, color = if (qCorrect == idx) accent else tokens.strongText)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(
                            onClick = {
                                val opts = listOf(qOptA.trim(), qOptB.trim(), qOptC.trim(), qOptD.trim())
                                if (qPrompt.isNotBlank() && opts.all { it.isNotBlank() }) {
                                    quizDraftQuestions = quizDraftQuestions + Triple(qPrompt.trim(), opts, qCorrect)
                                    qPrompt = ""; qOptA = ""; qOptB = ""; qOptC = ""; qOptD = ""; qCorrect = 0
                                }
                            },
                            enabled = qPrompt.isNotBlank() && qOptA.isNotBlank() && qOptB.isNotBlank() && qOptC.isNotBlank() && qOptD.isNotBlank()
                        ) {
                            Text("Add Q")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = maxMarks, onValueChange = { maxMarks = it.filter(Char::isDigit) }, label = { Text("Max Marks") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dueLabel, onValueChange = { dueLabel = it }, label = { Text("Due Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        val cls = selectedClassroom ?: return@Button
                        val quizJson = if (assignmentType == "QUIZ" && quizDraftQuestions.isNotEmpty()) {
                            val arr = org.json.JSONArray()
                            quizDraftQuestions.forEach { (q, opts, ans) ->
                                val obj = org.json.JSONObject()
                                obj.put("q", q)
                                obj.put("opts", org.json.JSONArray(opts))
                                obj.put("ans", ans)
                                arr.put(obj)
                            }
                            arr.toString()
                        } else ""
                        onCreateAssignment(
                            cls.id,
                            title,
                            instructions,
                            if (assignmentType == "ASSIGNMENT") "Python" else assignmentType,
                            if (assignmentType == "ASSIGNMENT") starterCode else "",
                            maxMarks.toLongOrNull() ?: 10L,
                            dueLabel,
                            assignmentType,
                            quizJson
                        )
                        showCreateAssignment = false
                    },
                    enabled = title.trim().length >= 2 && instructions.isNotBlank() && (assignmentType != "QUIZ" || quizDraftQuestions.isNotEmpty()),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        when (assignmentType) {
                            "QUIZ" -> "Publish Quiz to Class"
                            "HOMEWORK" -> "Publish Homework to Class"
                            else -> "Publish Assignment to Class"
                        }
                    )
                }
            }
        }

        // Grade Submission Sheet
        val targetSub = reviewingSubmission
        PyStudioExpandableBottomSheet(
            visible = targetSub != null,
            title = "Review ${targetSub?.studentName ?: "Submission"}",
            subtitle = "Award marks and write feedback or return for correction.",
            initialDetent = SheetDetent.EXPANDED,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { reviewingSubmission = null },
            testTagName = "teacher_grade_sheet"
        ) {
            if (targetSub != null) {
                var marksInput by remember(targetSub.id) { mutableStateOf(targetSub.marksAwarded.toString()) }
                var feedbackInput by remember(targetSub.id) { mutableStateOf(targetSub.teacherFeedback) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Submitted Code", style = MaterialTheme.typography.labelMedium, color = accent)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surfaceGlass)
                            .padding(10.dp)
                    ) {
                        Text(targetSub.sourceCode, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall, color = tokens.strongText)
                    }
                    if (targetSub.runtimeOutput.isNotBlank()) {
                        Text("Output: ${targetSub.runtimeOutput}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                    }
                    OutlinedButton(
                        onClick = {
                            onTestStudentCode("review_${targetSub.studentName.replace(" ", "_")}.py", targetSub.sourceCode)
                            reviewingSubmission = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open & Run Student Code in Editor")
                    }
                    OutlinedTextField(value = marksInput, onValueChange = { marksInput = it.filter(Char::isDigit) }, label = { Text("Marks Awarded") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = feedbackInput, onValueChange = { feedbackInput = it }, label = { Text("Feedback") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                onGradeSubmission(targetSub.id, marksInput.toLongOrNull() ?: 0L, feedbackInput, "returned")
                                reviewingSubmission = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Return")
                        }
                        Button(
                            onClick = {
                                onGradeSubmission(targetSub.id, marksInput.toLongOrNull() ?: 0L, feedbackInput, "graded")
                                reviewingSubmission = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Marks")
                        }
                    }
                }
            }
        }

        // Publish Custom Lesson Sheet
        PyStudioExpandableBottomSheet(
            visible = showCreateLesson && selectedClassroom != null,
            title = "Publish Custom Lesson",
            subtitle = "Students in ${selectedClassroom?.name ?: "class"} receive this lesson automatically.",
            initialDetent = SheetDetent.EXPANDED,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showCreateLesson = false },
            testTagName = "teacher_create_lesson_sheet"
        ) {
            var title by remember { mutableStateOf("") }
            var summary by remember { mutableStateOf("") }
            var body by remember { mutableStateOf("") }
            var starter by remember { mutableStateOf("# Example code\nprint(\"Hello Class!\")\n") }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Lesson Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Short Summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Explanation / Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = starter, onValueChange = { starter = it }, label = { Text("Starter Code") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val cls = selectedClassroom ?: return@Button
                        onPublishLesson(cls.id, title, summary, body, starter, "Python")
                        showCreateLesson = false
                    },
                    enabled = title.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Publish Lesson")
                }
            }
        }

        // Publish Announcement Sheet
        PyStudioExpandableBottomSheet(
            visible = showAnnouncement && selectedClassroom != null,
            title = "Send Class Announcement",
            subtitle = "Notifies all enrolled students in ${selectedClassroom?.name ?: "class"}.",
            initialDetent = SheetDetent.MEDIUM,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showAnnouncement = false },
            testTagName = "teacher_announcement_sheet"
        ) {
            var title by remember { mutableStateOf("") }
            var message by remember { mutableStateOf("") }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Announcement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message to Students") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val cls = selectedClassroom ?: return@Button
                        onPublishAnnouncement(cls.id, cls.memberUids, title, message)
                        showAnnouncement = false
                    },
                    enabled = title.isNotBlank() && message.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Send Announcement")
                }
            }
        }

        // Attendance Sheet
        PyStudioExpandableBottomSheet(
            visible = showAttendanceSheet && selectedClassroom != null,
            title = "Mark Attendance",
            subtitle = "Toggle Present / Absent for ${selectedClassroom?.name ?: "class"}",
            initialDetent = SheetDetent.EXPANDED,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showAttendanceSheet = false },
            testTagName = "teacher_attendance_sheet"
        ) {
            val todayKey = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) }
            val classRoster = remember(studentList, selectedClassroom) {
                val cls = selectedClassroom ?: return@remember emptyList()
                studentList.filter { it.uid in cls.memberUids || it.classLevel == cls.classLevel }
            }
            var presentMap by remember(todayKey, classRoster) {
                mutableStateOf(classRoster.associate { it.uid to true })
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Date: $todayKey • ${classRoster.size} students", style = MaterialTheme.typography.labelLarge, color = accent)
                if (classRoster.isEmpty()) {
                    Text("No students in roster yet. Enroll students first.", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                } else {
                    classRoster.forEach { stu ->
                        val isPresent = presentMap[stu.uid] ?: true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isPresent) Color(0xFF30D158).copy(alpha = 0.12f) else Color(0xFFFF453A).copy(alpha = 0.12f))
                                .clickable { presentMap = presentMap + (stu.uid to !isPresent) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(stu.displayName, style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                                Text(stu.userId.ifBlank { stu.uid.take(8) }, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                            }
                            Text(
                                text = if (isPresent) "PRESENT" else "ABSENT",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPresent) Color(0xFF30D158) else Color(0xFFFF453A),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val cls = selectedClassroom ?: return@Button
                            val present = classRoster.filter { presentMap[it.uid] == true }.map { it.uid }
                            val absent = classRoster.filter { presentMap[it.uid] != true }.map { it.uid }
                            onSaveAttendance(cls.id, todayKey, present, absent)
                            showAttendanceSheet = false
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Save Attendance")
                    }
                }
            }
        }

        // Bulk CSV Enrollment Sheet
        PyStudioExpandableBottomSheet(
            visible = showCsvEnrollSheet && selectedClassroom != null,
            title = "Bulk CSV Student Enrollment",
            subtitle = "Format per line: USER_ID,CLASS_XI,A,101",
            initialDetent = SheetDetent.EXPANDED,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showCsvEnrollSheet = false },
            testTagName = "teacher_csv_enroll_sheet"
        ) {
            var csvInput by remember { mutableStateOf("STU11A01,CLASS_XI,A,101") }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = csvInput,
                    onValueChange = { csvInput = it },
                    label = { Text("Paste CSV Rows") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val cls = selectedClassroom ?: return@Button
                        onBulkEnrollCsv(cls.id, csvInput)
                        showCsvEnrollSheet = false
                    },
                    enabled = csvInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Enroll CSV Batch")
                }
            }
        }
    }
}

@Composable
private fun TeacherMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    LiquidGlassCard(contentPadding = PaddingValues(12.dp), modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.subtleText, maxLines = 1)
        }
    }
}

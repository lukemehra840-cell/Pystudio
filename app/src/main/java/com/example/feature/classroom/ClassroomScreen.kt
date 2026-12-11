package com.example.feature.classroom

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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.firebase.CloudClassroom
import com.example.core.firebase.CloudClassroomAssignment
import com.example.core.firebase.CloudClassroomLesson
import com.example.core.firebase.CloudDoubt
import com.example.core.firebase.CloudSubmission
import com.example.core.glass.LiquidGlassCard
import com.example.core.ui.PyStudioExpandableBottomSheet
import com.example.core.ui.SheetDetent

enum class ClassroomTab(val label: String) {
    OVERVIEW("Overview"),
    ASSIGNMENTS("Classwork"),
    LESSONS("Lessons"),
    GRADES("Grades"),
    DOUBTS("Doubts")
}

@Composable
fun ClassroomScreen(
    isSignedIn: Boolean,
    isTeacher: Boolean,
    isAuthLoading: Boolean,
    userDisplayName: String,
    academicTrack: String,
    classrooms: List<CloudClassroom>,
    selectedClassroom: CloudClassroom?,
    lessons: List<CloudClassroomLesson>,
    assignments: List<CloudClassroomAssignment>,
    submissions: List<CloudSubmission>,
    doubts: List<CloudDoubt>,
    statusMessage: String?,
    onGoogleSignIn: () -> Unit,
    onSelectTrack: (String) -> Unit,
    onSelectClassroom: (CloudClassroom) -> Unit,
    onJoinByCode: (String) -> Unit,
    onCreateClassroomAsTeacher: (name: String, classLevel: String, section: String, joinCode: String, description: String) -> Unit,
    onCreateAssignmentAsTeacher: (classroomId: String, title: String, instructions: String, language: String, starterCode: String, maxMarks: Long, dueLabel: String, assignmentType: String, quizQuestionsJson: String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onSubmitAssignment: (classroomId: String, assignmentId: String, sourceCode: String, runtimeOutput: String) -> Unit,
    onAskDoubt: (classroomId: String, lessonTitle: String, question: String, codeSnippet: String) -> Unit,
    onOpenCodeInEditor: (fileName: String, code: String) -> Unit,
    onOpenAcademyTrack: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current

    var activeTab by remember { mutableStateOf(ClassroomTab.OVERVIEW) }
    var joinCodeInput by remember { mutableStateOf("") }
    var showCreateClassSheet by remember { mutableStateOf(false) }
    var showCreateAssignmentSheet by remember { mutableStateOf(false) }
    var submittingAssignment by remember { mutableStateOf<CloudClassroomAssignment?>(null) }
    var activeQuizAssignment by remember { mutableStateOf<CloudClassroomAssignment?>(null) }
    var submissionCode by remember { mutableStateOf("") }
    var doubtTopic by remember { mutableStateOf("") }
    var doubtQuestion by remember { mutableStateOf("") }
    var doubtCode by remember { mutableStateOf("") }

    // Teacher create classroom state
    var newClassName by remember { mutableStateOf("Class XI Computer Science") }
    var newClassLevel by remember { mutableStateOf("CLASS_XI") }
    var newClassSection by remember { mutableStateOf("A") }
    var newClassCode by remember { mutableStateOf("CS11A26") }
    var newClassDesc by remember { mutableStateOf("Python 3.12, Boolean Logic, and CBSE Practicals") }

    Box(modifier = modifier.fillMaxSize().testTag("classroom_screen")) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = onOpenDrawer, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Menu, contentDescription = "Open sidebar", tint = tokens.strongText)
                            }
                            Text("Classroom", style = MaterialTheme.typography.displaySmall, color = tokens.strongText)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.surfaceGlass)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isSignedIn) Color(0xFF30D158) else tokens.subtleText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isSignedIn) "Synced" else "Offline Mode",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.strongText
                            )
                        }
                    }
                    Text(
                        text = "Official classrooms, teacher-published lessons, assignment submissions, and private academic doubts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.subtleText
                    )
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    ) {
                        Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
                    }
                }
            }

            // Academic Class Track Selector (works offline & online)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Academic Track", style = MaterialTheme.typography.headlineSmall, color = tokens.strongText)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            Triple("CLASS_XI", "Class XI CS", "Python & Systems"),
                            Triple("CLASS_XII", "Class XII CS", "Files, Stacks & SQL"),
                            Triple("INDEPENDENT", "Independent", "Full Dev Track")
                        ).forEach { (id, title, sub) ->
                            val selected = academicTrack == id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (selected) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                    .border(
                                        width = if (selected) 1.25.dp else 0.75.dp,
                                        color = if (selected) accent else tokens.dividerColor,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onSelectTrack(id) }
                                    .padding(12.dp)
                                    .testTag("classroom_track_$id")
                            ) {
                                Text(title, style = MaterialTheme.typography.titleSmall, color = if (selected) accent else tokens.strongText)
                                Spacer(Modifier.height(2.dp))
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { onOpenAcademyTrack(academicTrack) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("classroom_open_curriculum_btn")
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Built-in Offline Curriculum")
                    }
                }
            }

            // Auth gate for live Firestore classrooms
            if (!isSignedIn) {
                item {
                    LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                                Column {
                                    Text("Connect to Cloud Classroom", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                    Text(
                                        "Sign in with your administrator-issued User ID to view teacher lessons, submit assignments, and sync progress.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.subtleText
                                    )
                                }
                            }
                            Button(
                                onClick = onGoogleSignIn,
                                enabled = !isAuthLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("classroom_signin_btn")
                            ) {
                                if (isAuthLoading) {
                                    CircularProgressIndicator(Modifier.size(20.dp), Color.White, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sign in with User ID", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Text(
                                text = "Offline IDE, SQL Studio, Practical Notebook, and Built-in Coding Academy always work without signing in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                        }
                    }
                }
            } else {
                // Signed-in Classroom Tabs
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        ClassroomTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) accent else tokens.surfaceGlass)
                                    .clickable { activeTab = tab }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("classroom_tab_${tab.name}")
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else tokens.strongText
                                )
                            }
                        }
                    }
                }

                when (activeTab) {
                    ClassroomTab.OVERVIEW -> {
                        // Join Classroom by Code
                        item {
                            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Join with Teacher Code", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedTextField(
                                            value = joinCodeInput,
                                            onValueChange = { joinCodeInput = it.uppercase() },
                                            placeholder = { Text("e.g. CS11A26") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).testTag("classroom_join_code_input")
                                        )
                                        Button(
                                            onClick = {
                                                if (joinCodeInput.isNotBlank()) {
                                                    onJoinByCode(joinCodeInput)
                                                    joinCodeInput = ""
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.height(54.dp).testTag("classroom_join_btn")
                                        ) {
                                            Text("Join")
                                        }
                                    }
                                    if (isTeacher) {
                                        OutlinedButton(
                                            onClick = { showCreateClassSheet = true },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("teacher_create_class_btn")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Create Classroom (Verified Teacher)")
                                        }
                                    }
                                }
                            }
                        }

                        if (classrooms.isEmpty()) {
                            item {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        "No classrooms enrolled yet for $userDisplayName. Enter a teacher join code above to enroll.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.subtleText
                                    )
                                }
                            }
                        } else {
                            items(classrooms, key = { it.id }) { cls ->
                                val isSelected = selectedClassroom?.id == cls.id
                                LiquidGlassCard(
                                    elevated = isSelected,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isSelected) 1.25.dp else 0.dp,
                                            color = if (isSelected) accent else Color.Transparent,
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .clickable {
                                            onSelectClassroom(cls)
                                            activeTab = ClassroomTab.LESSONS
                                        }
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(cls.name, style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                            Text(cls.joinCode, style = MaterialTheme.typography.labelSmall, color = accent)
                                        }
                                        Text(
                                            "${cls.classLevel.replace('_', ' ')} ${if (cls.section.isNotBlank()) "• Section ${cls.section}" else ""} • ${cls.teacherName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.subtleText
                                        )
                                        if (cls.description.isNotBlank()) {
                                            Text(cls.description, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ClassroomTab.LESSONS -> {
                        if (selectedClassroom == null) {
                            item {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Select or join a classroom first to view teacher-published lessons.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                                }
                            }
                        } else if (lessons.isEmpty()) {
                            item {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        "No teacher lessons published yet in ${selectedClassroom.name}. Built-in offline lessons remain available in the Learn tab.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.subtleText
                                    )
                                }
                            }
                        } else {
                            items(lessons, key = { it.id }) { lesson ->
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(lesson.title, style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                        Text(lesson.summary, style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                                        if (lesson.starterCode.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { onOpenCodeInEditor("lesson_${lesson.orderIndex}.py", lesson.starterCode) },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Open Starter Code in Editor")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ClassroomTab.ASSIGNMENTS -> {
                        if (selectedClassroom != null && isTeacher) {
                            item {
                                Button(
                                    onClick = { showCreateAssignmentSheet = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("teacher_new_assignment_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Create Assignment in ${selectedClassroom.name}")
                                }
                            }
                        }
                        if (selectedClassroom == null) {
                            item {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Join or select a classroom to see assignments and submit code.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                                }
                            }
                        } else if (assignments.isEmpty()) {
                            item {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("No active assignments in ${selectedClassroom.name}.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                                }
                            }
                        } else {
                            items(assignments, key = { it.id }) { asgn ->
                                val mySub = submissions.firstOrNull { it.assignmentId == asgn.id }
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                                val badgeLabel = when (asgn.assignmentType) {
                                                    "QUIZ" -> "QUIZ"
                                                    "HOMEWORK" -> "HOMEWORK"
                                                    else -> "CODING"
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(accent.copy(alpha = 0.14f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(badgeLabel, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                                                }
                                                Text(asgn.title, style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                            }
                                            Text("${asgn.maxMarks} marks • ${asgn.dueLabel}", style = MaterialTheme.typography.labelSmall, color = accent)
                                        }
                                        Text(asgn.instructions, style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                                        if (mySub != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFF30D158).copy(alpha = 0.14f))
                                                    .padding(10.dp)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF30D158), modifier = Modifier.size(18.dp))
                                                Column {
                                                    Text(
                                                        if (mySub.status == "graded") "Graded: ${mySub.marksAwarded}/${asgn.maxMarks}" else "Submitted (awaiting teacher review)",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = tokens.strongText
                                                    )
                                                    if (mySub.teacherFeedback.isNotBlank()) {
                                                        Text("Feedback: ${mySub.teacherFeedback}", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                                                    }
                                                }
                                            }
                                        }
                                        if (mySub?.status != "graded") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (asgn.assignmentType == "QUIZ" && asgn.quizQuestionsJson.isNotBlank()) {
                                                    Button(
                                                        onClick = { activeQuizAssignment = asgn },
                                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(if (mySub != null) "Retake Quiz" else "Take Quiz")
                                                    }
                                                } else if (asgn.assignmentType == "HOMEWORK") {
                                                    Button(
                                                        onClick = {
                                                            submittingAssignment = asgn
                                                            submissionCode = mySub?.sourceCode ?: ""
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(if (mySub != null) "Edit Homework" else "Write Homework")
                                                    }
                                                } else {
                                                    OutlinedButton(
                                                        onClick = { onOpenCodeInEditor("assignment_${asgn.id.take(6)}.py", asgn.starterCode.ifBlank { "# Write solution here\n" }) },
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Code in IDE")
                                                    }
                                                    Button(
                                                        onClick = {
                                                            submittingAssignment = asgn
                                                            submissionCode = mySub?.sourceCode ?: asgn.starterCode
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(if (mySub != null) "Update Submission" else "Submit Code")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ClassroomTab.GRADES -> {
                        val gradedSubs = submissions.filter { it.status == "graded" || it.status == "returned" || it.marksAwarded > 0 }
                        if (gradedSubs.isEmpty()) {
                            item {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        "No graded assignments yet. Once your teacher reviews your submission, your marks and feedback will appear here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.subtleText
                                    )
                                }
                            }
                        } else {
                            items(gradedSubs, key = { it.id }) { sub ->
                                val asgn = assignments.firstOrNull { it.id == sub.assignmentId }
                                val maxM = asgn?.maxMarks ?: 10L
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(asgn?.title ?: "Assignment", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                            Text(
                                                text = if (sub.status == "returned") "Returned" else "${sub.marksAwarded} / $maxM",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (sub.status == "returned") Color(0xFFFF9F0A) else Color(0xFF30D158)
                                            )
                                        }
                                        if (sub.teacherFeedback.isNotBlank()) {
                                            Text("Teacher Feedback: ${sub.teacherFeedback}", style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
                                        }
                                        if (sub.status == "returned" && asgn != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    submittingAssignment = asgn
                                                    submissionCode = sub.sourceCode
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Revise & Resubmit")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ClassroomTab.DOUBTS -> {
                        item {
                            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Ask Your Teacher Privately", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                    OutlinedTextField(
                                        value = doubtTopic,
                                        onValueChange = { doubtTopic = it },
                                        label = { Text("Chapter or lesson title") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = doubtQuestion,
                                        onValueChange = { doubtQuestion = it },
                                        label = { Text("Your question") },
                                        minLines = 2,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = doubtCode,
                                        onValueChange = { doubtCode = it },
                                        label = { Text("Optional code snippet") },
                                        minLines = 2,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            if (doubtQuestion.trim().length >= 3) {
                                                onAskDoubt(
                                                    selectedClassroom?.id ?: "general_cs",
                                                    doubtTopic.ifBlank { "General CS Doubt" },
                                                    doubtQuestion,
                                                    doubtCode
                                                )
                                                doubtTopic = ""
                                                doubtQuestion = ""
                                                doubtCode = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("classroom_send_doubt_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Send Private Doubt")
                                    }
                                }
                            }
                        }

                        items(doubts, key = { it.id }) { dbt ->
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(dbt.lessonTitle, style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                                        Text(dbt.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                                    }
                                    Text(dbt.question, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
                                    if (dbt.teacherReply.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(accent.copy(alpha = 0.12f))
                                                .padding(10.dp)
                                        ) {
                                            Text("Teacher reply: ${dbt.teacherReply}", style = MaterialTheme.typography.bodySmall, color = tokens.strongText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Assignment Submission Sheet
        PyStudioExpandableBottomSheet(
            visible = submittingAssignment != null,
            title = "Submit Assignment",
            subtitle = submittingAssignment?.title,
            initialDetent = SheetDetent.EXPANDED,
            onDismiss = { submittingAssignment = null },
            testTagName = "submit_assignment_sheet"
        ) {
            val asgn = submittingAssignment
            if (asgn != null) {
                Text(asgn.instructions, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = submissionCode,
                    onValueChange = { submissionCode = it },
                    label = { Text("Source Code") },
                    minLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSubmitAssignment(asgn.classroomId, asgn.id, submissionCode, "")
                        submittingAssignment = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Submit Officially (Server Timestamp)")
                }
            }
        }

        // Verified Teacher Quick Classroom Creation Sheet
        PyStudioExpandableBottomSheet(
            visible = showCreateClassSheet,
            title = "Create Classroom",
            subtitle = "Generates an official classroom & invite code in Firestore.",
            initialDetent = SheetDetent.EXPANDED,
            onDismiss = { showCreateClassSheet = false },
            testTagName = "create_classroom_sheet"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = newClassName, onValueChange = { newClassName = it }, label = { Text("Classroom Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = newClassSection, onValueChange = { newClassSection = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newClassCode, onValueChange = { newClassCode = it.uppercase() }, label = { Text("Join Code") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = newClassDesc, onValueChange = { newClassDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CLASS_XI", "CLASS_XII", "INDEPENDENT").forEach { lvl ->
                        val active = newClassLevel == lvl
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent else tokens.surfaceGlass)
                                .clickable { newClassLevel = lvl }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(lvl.replace('_', ' '), color = if (active) Color.White else tokens.strongText, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onCreateClassroomAsTeacher(newClassName, newClassLevel, newClassSection, newClassCode, newClassDesc)
                        showCreateClassSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Create Classroom & Invite Code")
                }
            }
        }

        // Teacher Create Assignment Sheet
        PyStudioExpandableBottomSheet(
            visible = showCreateAssignmentSheet && selectedClassroom != null,
            title = "Create Assignment",
            subtitle = "Publish a programming or SQL assignment to ${selectedClassroom?.name ?: "classroom"}.",
            initialDetent = SheetDetent.EXPANDED,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showCreateAssignmentSheet = false },
            testTagName = "create_assignment_sheet"
        ) {
            var asgnTitle by remember { mutableStateOf("") }
            var asgnInstructions by remember { mutableStateOf("") }
            var asgnLanguage by remember { mutableStateOf("Python") }
            var asgnStarter by remember { mutableStateOf("# Write your solution below\n") }
            var asgnMarks by remember { mutableStateOf("10") }
            var asgnDue by remember { mutableStateOf("This Friday") }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = asgnTitle,
                    onValueChange = { asgnTitle = it },
                    label = { Text("Assignment Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = asgnInstructions,
                    onValueChange = { asgnInstructions = it },
                    label = { Text("Instructions") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Python", "SQL", "HTML/JS").forEach { lang ->
                        val active = asgnLanguage == lang
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent else tokens.surfaceGlass)
                                .clickable { asgnLanguage = lang }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(lang, color = if (active) Color.White else tokens.strongText, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                OutlinedTextField(
                    value = asgnStarter,
                    onValueChange = { asgnStarter = it },
                    label = { Text("Starter Code (optional)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = asgnMarks,
                        onValueChange = { asgnMarks = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Max Marks") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = asgnDue,
                        onValueChange = { asgnDue = it },
                        label = { Text("Due Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val cls = selectedClassroom ?: return@Button
                        onCreateAssignmentAsTeacher(
                            cls.id,
                            asgnTitle,
                            asgnInstructions,
                            asgnLanguage,
                            asgnStarter,
                            asgnMarks.toLongOrNull() ?: 10L,
                            asgnDue,
                            "ASSIGNMENT",
                            ""
                        )
                        showCreateAssignmentSheet = false
                    },
                    enabled = asgnTitle.trim().length >= 2 && asgnInstructions.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Publish Assignment")
                }
            }
        }

        // Interactive Student Quiz Runner Sheet
        val quizAsgn = activeQuizAssignment
        PyStudioExpandableBottomSheet(
            visible = quizAsgn != null,
            title = quizAsgn?.title ?: "Quiz",
            subtitle = "${quizAsgn?.maxMarks ?: 10} marks • Answer all questions and submit",
            initialDetent = SheetDetent.EXPANDED,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { activeQuizAssignment = null },
            testTagName = "student_quiz_runner_sheet"
        ) {
            if (quizAsgn != null) {
                val parsedQuestions = remember(quizAsgn.id, quizAsgn.quizQuestionsJson) {
                    runCatching {
                        val arr = org.json.JSONArray(quizAsgn.quizQuestionsJson)
                        List(arr.length()) { idx ->
                            val obj = arr.getJSONObject(idx)
                            val optsArr = obj.getJSONArray("opts")
                            val opts = List(optsArr.length()) { o -> optsArr.getString(o) }
                            Triple(obj.getString("q"), opts, obj.optInt("ans", 0))
                        }
                    }.getOrDefault(emptyList())
                }
                var selectedAnswers by remember(quizAsgn.id) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    parsedQuestions.forEachIndexed { qIdx, (prompt, opts, _) ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Q${qIdx + 1}. $prompt", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                                opts.forEachIndexed { oIdx, optText ->
                                    val chosen = selectedAnswers[qIdx] == oIdx
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (chosen) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                            .clickable { selectedAnswers = selectedAnswers + (qIdx to oIdx) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text("${'A' + oIdx}. $optText", style = MaterialTheme.typography.bodyMedium, color = if (chosen) accent else tokens.strongText)
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val cls = selectedClassroom ?: return@Button
                            val correctCount = parsedQuestions.indices.count { i -> selectedAnswers[i] == parsedQuestions[i].third }
                            val answerSummary = parsedQuestions.indices.joinToString("\n") { i ->
                                val chosenIdx = selectedAnswers[i] ?: -1
                                val chosenChar = if (chosenIdx in 0..3) ('A' + chosenIdx).toString() else "-"
                                val correctChar = ('A' + parsedQuestions[i].third).toString()
                                "Q${i + 1}: Selected $chosenChar (Key: $correctChar)"
                            }
                            onSubmitAssignment(
                                cls.id,
                                quizAsgn.id,
                                answerSummary,
                                "Quiz Score: $correctCount / ${parsedQuestions.size} correct"
                            )
                            activeQuizAssignment = null
                        },
                        enabled = parsedQuestions.isNotEmpty() && selectedAnswers.size == parsedQuestions.size,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Submit Quiz (${selectedAnswers.size}/${parsedQuestions.size})")
                    }
                }
            }
        }
    }
}

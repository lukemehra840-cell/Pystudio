package com.example.feature.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.RateReview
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
    initialSection: Int = 0, // 0=Overview, 1=Classes, 2=Create, 3=Submissions
    onSelectClassroom: (CloudClassroom) -> Unit,
    onCreateAssignment: (classroomId: String, title: String, instructions: String, language: String, starterCode: String, maxMarks: Long, dueLabel: String) -> Unit,
    onGradeSubmission: (submissionId: String, marksAwarded: Long, feedback: String, status: String) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current

    var showCreateAssignment by remember(initialSection) { mutableStateOf(initialSection == 2) }
    var submissionFilter by remember { mutableStateOf("ALL") }
    var reviewingSubmission by remember { mutableStateOf<CloudSubmission?>(null) }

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

            // Quick Publish Assignment
            if (selectedClassroom != null) {
                item {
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
        }

        // Create Assignment Sheet
        PyStudioExpandableBottomSheet(
            visible = showCreateAssignment && selectedClassroom != null,
            title = "Publish Assignment",
            subtitle = "Automatically delivered to students in ${selectedClassroom?.name ?: "class"}.",
            initialDetent = SheetDetent.EXPANDED,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showCreateAssignment = false },
            testTagName = "teacher_create_assignment_sheet"
        ) {
            var title by remember { mutableStateOf("") }
            var instructions by remember { mutableStateOf("") }
            var starterCode by remember { mutableStateOf("# Starter code\n") }
            var maxMarks by remember { mutableStateOf("10") }
            var dueLabel by remember { mutableStateOf("This Friday") }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = starterCode, onValueChange = { starterCode = it }, label = { Text("Starter Code") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = maxMarks, onValueChange = { maxMarks = it.filter(Char::isDigit) }, label = { Text("Max Marks") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dueLabel, onValueChange = { dueLabel = it }, label = { Text("Due Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        val cls = selectedClassroom ?: return@Button
                        onCreateAssignment(cls.id, title, instructions, "Python", starterCode, maxMarks.toLongOrNull() ?: 10L, dueLabel)
                        showCreateAssignment = false
                    },
                    enabled = title.trim().length >= 2 && instructions.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Publish to Class")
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

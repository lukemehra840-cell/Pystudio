package com.example.feature.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.curriculum.ExecutionTimelineEvent
import com.example.core.curriculum.ProgramConvertTarget
import com.example.core.curriculum.ProgramDistributionMode
import com.example.core.curriculum.SolutionReleasePolicy
import com.example.core.curriculum.TeacherProgramItem
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalCodeTypography
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalRadiusTokens
import com.example.core.designsystem.LocalSpacingTokens
import com.example.core.designsystem.LocalStatusColors

/**
 * Teacher Universal Program Library, Distribution Modes, Solution Release & Execution Timeline (Tasks 105–109).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgramLibraryScreen(
    classroomId: String,
    programs: List<TeacherProgramItem>,
    timeline: List<ExecutionTimelineEvent>,
    onSaveProgram: (TeacherProgramItem) -> Unit,
    onDuplicateProgram: (String) -> Unit,
    onConvertProgram: (TeacherProgramItem, ProgramConvertTarget) -> Unit,
    onRunInEditor: (fileName: String, code: String) -> Unit
) {
    val glass = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val status = LocalStatusColors.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current
    val codeTypo = LocalCodeTypography.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var convertTargetProgram by remember { mutableStateOf<TeacherProgramItem?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(spacing.lg)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Program Library", style = MaterialTheme.typography.headlineMedium, color = glass.strongText, fontWeight = FontWeight.Bold)
                Text("Create once -> distribute as Practice, Challenge, Debug, Practical or Assessment", style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
            }
            Button(onClick = { showCreateDialog = true }) { Text("+ Program") }
        }

        statusMsg?.let {
            Spacer(Modifier.height(spacing.xs))
            Text(it, style = MaterialTheme.typography.bodySmall, color = status.success)
        }

        Spacer(Modifier.height(spacing.sm))
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Library (${programs.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Execution Timeline (${timeline.size})") })
        }
        Spacer(Modifier.height(spacing.md))

        if (selectedTab == 0) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                items(programs, key = { it.id }) { prog ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(radius.md))
                            .background(glass.surfaceGlass)
                            .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
                            .padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(prog.title, style = MaterialTheme.typography.titleMedium, color = glass.strongText, fontWeight = FontWeight.SemiBold)
                            Text(prog.difficulty, style = MaterialTheme.typography.labelMedium, color = accent)
                        }
                        Text("${prog.chapter} • Mode: ${prog.distributionMode.label} • Solution: ${prog.solutionReleasePolicy.label}", style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                        if (prog.objective.isNotEmpty()) {
                            Text(prog.objective, style = MaterialTheme.typography.bodySmall, color = glass.strongText)
                        }
                        Text(
                            prog.sourceCode.lines().take(4).joinToString("\n"),
                            style = codeTypo.inlineCode,
                            color = glass.strongText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius.sm))
                                .background(glass.canvasBackground)
                                .padding(spacing.sm)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            OutlinedButton(onClick = { onRunInEditor("${prog.id}.py", prog.sourceCode) }) {
                                Text("Run in Editor")
                            }
                            OutlinedButton(onClick = { convertTargetProgram = prog }) {
                                Text("Convert / Publish")
                            }
                            TextButton(onClick = {
                                onDuplicateProgram(prog.id)
                                statusMsg = "Duplicated '${prog.title}'."
                            }) { Text("Duplicate") }
                        }
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                if (timeline.isEmpty()) {
                    item {
                        Text("No academic execution events yet. Student task opens, test runs, submissions, and teacher reviews appear here.", style = MaterialTheme.typography.bodyMedium, color = glass.subtleText)
                    }
                } else {
                    items(timeline, key = { it.id }) { ev ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius.sm))
                                .background(glass.surfaceGlass)
                                .padding(spacing.md)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${ev.studentName} • ${ev.programTitle}", style = MaterialTheme.typography.titleSmall, color = glass.strongText)
                                Text(ev.stage, style = MaterialTheme.typography.labelMedium, color = accent)
                            }
                            Text(ev.summary, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                        }
                    }
                }
            }
        }
    }

    convertTargetProgram?.let { prog ->
        AlertDialog(
            onDismissRequest = { convertTargetProgram = null },
            title = { Text("Convert '${prog.title}' Into...") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProgramConvertTarget.entries.forEach { target ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                onConvertProgram(prog.copy(assignedClassroomIds = (prog.assignedClassroomIds + classroomId).distinct()), target)
                                statusMsg = "Published '${prog.title}' as ${target.label}."
                                convertTargetProgram = null
                            },
                            label = { Text(target.label) }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { convertTargetProgram = null }) { Text("Close") } }
        )
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var chapter by remember { mutableStateOf("Python Lab") }
        var code by remember { mutableStateOf("def solve():\n    print('Hello')\n\nsolve()") }
        var mode by remember { mutableStateOf(ProgramDistributionMode.PRACTICE) }
        var releasePolicy by remember { mutableStateOf(SolutionReleasePolicy.AFTER_SUBMISSION) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Library Program") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Program Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Reference Python Code *") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    Text("Distribution Mode", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProgramDistributionMode.entries.forEach { m ->
                            FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                        }
                    }
                    Text("Solution Release", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SolutionReleasePolicy.entries.take(4).forEach { p ->
                            FilterChip(selected = releasePolicy == p, onClick = { releasePolicy = p }, label = { Text(p.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProgram(
                            TeacherProgramItem(
                                id = "prog_${System.currentTimeMillis()}",
                                title = title.trim(),
                                chapter = chapter.trim(),
                                sourceCode = code,
                                starterCode = "# Complete: ${title.trim()}\n",
                                distributionMode = mode,
                                solutionReleasePolicy = releasePolicy,
                                assignedClassroomIds = listOf(classroomId)
                            )
                        )
                        statusMsg = "Saved '${title.trim()}' to Program Library."
                        showCreateDialog = false
                    },
                    enabled = title.isNotBlank() && code.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }
}

package com.example.feature.productivity

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalRadiusTokens
import com.example.core.designsystem.LocalSpacingTokens
import com.example.core.designsystem.LocalStatusColors
import com.example.core.productivity.AcademicInboxCategory
import com.example.core.productivity.AcademicInboxItem
import com.example.core.productivity.FocusActivityMode
import com.example.core.productivity.PersonalTaskItem
import com.example.core.productivity.TimetableEntry
import com.example.core.productivity.TimetableImporter
import kotlinx.coroutines.delay

/**
 * Unified Academic Productivity Hub (Tasks 99–104):
 * Smart Academic Inbox, Academic Calendar & Timetable (with JSON/CSV import),
 * Focus Workspace, and Reorderable Personal Tasks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductivityHubScreen(
    isTeacher: Boolean,
    classroomId: String,
    inboxItems: List<AcademicInboxItem>,
    timetable: List<TimetableEntry>,
    personalTasks: List<PersonalTaskItem>,
    onAddPersonalTask: (title: String, notes: String) -> Unit,
    onTogglePersonalTask: (id: String) -> Unit,
    onMovePersonalTask: (id: String, delta: Int) -> Unit,
    onImportTimetable: (List<TimetableEntry>) -> Unit,
    onOpenInboxItem: (AcademicInboxItem) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val glass = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val status = LocalStatusColors.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Inbox", "Planner", "Timetable", "Focus")

    var inboxFilter by remember { mutableStateOf<AcademicInboxCategory?>(null) }
    var newTaskTitle by remember { mutableStateOf("") }
    var showImportTimetable by remember { mutableStateOf(false) }
    var timetableText by remember { mutableStateOf("") }

    // Focus timer state
    var focusMode by remember { mutableStateOf(FocusActivityMode.LEARN_LESSON) }
    var focusRunning by remember { mutableStateOf(false) }
    var focusSecondsLeft by remember { mutableIntStateOf(25 * 60) }
    var focusSummary by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(focusRunning) {
        while (focusRunning && focusSecondsLeft > 0) {
            delay(1000L)
            focusSecondsLeft--
            if (focusSecondsLeft == 0) {
                focusRunning = false
                focusSummary = "Completed 25m focus session on ${focusMode.label}!"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(spacing.lg)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Academic Productivity", style = MaterialTheme.typography.headlineMedium, color = glass.strongText, fontWeight = FontWeight.Bold)
                Text("Smart Inbox, Timetable, Personal Planner & Focus Workspace", style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
            }
            if (onBack != null) {
                TextButton(onClick = onBack) { Text("Back") }
            }
        }

        Spacer(Modifier.height(spacing.sm))
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label) })
            }
        }
        Spacer(Modifier.height(spacing.md))

        when (selectedTab) {
            0 -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = inboxFilter == null, onClick = { inboxFilter = null }, label = { Text("All (${inboxItems.size})") })
                    AcademicInboxCategory.entries.take(5).forEach { cat ->
                        FilterChip(
                            selected = inboxFilter == cat,
                            onClick = { inboxFilter = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Spacer(Modifier.height(spacing.sm))
                val filtered = if (inboxFilter == null) inboxItems else inboxItems.filter { it.category == inboxFilter }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    if (filtered.isEmpty()) {
                        item {
                            Text("Your Smart Academic Inbox is clear for this filter.", style = MaterialTheme.typography.bodyMedium, color = glass.subtleText)
                        }
                    } else {
                        items(filtered, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radius.md))
                                    .background(glass.surfaceGlass)
                                    .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
                                    .clickable { onOpenInboxItem(item) }
                                    .padding(spacing.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = glass.strongText)
                                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                                }
                                Text(
                                    item.category.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (item.category == AcademicInboxCategory.DUE_SOON) status.warning else accent
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newTaskTitle,
                        onValueChange = { newTaskTitle = it },
                        placeholder = { Text("Quick capture personal task...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            onAddPersonalTask(newTaskTitle, "")
                            newTaskTitle = ""
                        },
                        enabled = newTaskTitle.isNotBlank()
                    ) { Text("Add") }
                }
                Spacer(Modifier.height(spacing.md))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    items(personalTasks, key = { it.id }) { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius.md))
                                .background(glass.surfaceGlass)
                                .padding(horizontal = spacing.sm, vertical = spacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = task.completed, onCheckedChange = { onTogglePersonalTask(task.id) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.bodyLarge, color = glass.strongText)
                                if (task.notes.isNotEmpty()) {
                                    Text(task.notes, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                                }
                            }
                            IconButton(onClick = { onMovePersonalTask(task.id, -1) }) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move task up")
                            }
                            IconButton(onClick = { onMovePersonalTask(task.id, 1) }) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move task down")
                            }
                        }
                    }
                }
            }

            2 -> {
                if (isTeacher) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        OutlinedButton(onClick = { showImportTimetable = true }) {
                            Text("Import Timetable (JSON / CSV)")
                        }
                    }
                    Spacer(Modifier.height(spacing.sm))
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    items(timetable, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius.md))
                                .background(glass.surfaceGlass)
                                .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
                                .padding(spacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${entry.day} • ${entry.startTime} - ${entry.endTime}", style = MaterialTheme.typography.labelMedium, color = accent)
                                Text(entry.subject, style = MaterialTheme.typography.titleSmall, color = glass.strongText)
                                if (entry.topic.isNotEmpty()) {
                                    Text(entry.topic, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    Text("Distraction-Free Focus Workspace", style = MaterialTheme.typography.titleMedium, color = glass.strongText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FocusActivityMode.entries.forEach { mode ->
                            FilterChip(selected = focusMode == mode, onClick = { focusMode = mode }, label = { Text(mode.label) })
                        }
                    }
                    val mins = focusSecondsLeft / 60
                    val secs = focusSecondsLeft % 60
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.displaySmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Button(onClick = { focusRunning = !focusRunning }) {
                            Icon(if (focusRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                            Text(if (focusRunning) " Pause" else " Start Focus")
                        }
                        OutlinedButton(onClick = {
                            val elapsedMin = ((25 * 60) - focusSecondsLeft) / 60
                            focusRunning = false
                            focusSecondsLeft = 25 * 60
                            focusSummary = "Saved focus session (${elapsedMin}m on ${focusMode.label})."
                        }) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                            Text(" End & Summarize")
                        }
                    }
                    focusSummary?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = status.success)
                    }
                }
            }
        }
    }

    if (showImportTimetable) {
        AlertDialog(
            onDismissRequest = { showImportTimetable = false },
            title = { Text("Import Timetable (CSV or JSON)") },
            text = {
                OutlinedTextField(
                    value = timetableText,
                    onValueChange = { timetableText = it },
                    label = { Text("Day,Start,End,Subject,Topic OR JSON") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = timetableText.trim()
                    val parsed = if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                        runCatching { TimetableImporter.parseJson(trimmed, classroomId) }.getOrElse { emptyList() }
                    } else {
                        TimetableImporter.parseCsv(trimmed, classroomId)
                    }
                    onImportTimetable(parsed)
                    showImportTimetable = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImportTimetable = false }) { Text("Cancel") } }
        )
    }
}

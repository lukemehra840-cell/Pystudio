package com.example.feature.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.curriculum.ClassroomCurriculumConfig
import com.example.core.curriculum.ContentBlock
import com.example.core.curriculum.ContentBlockType
import com.example.core.curriculum.ContentLifecycleState
import com.example.core.curriculum.CurriculumBackupSnapshot
import com.example.core.curriculum.CurriculumPackage
import com.example.core.curriculum.DynamicChapter
import com.example.core.curriculum.DynamicCourse
import com.example.core.curriculum.DynamicLesson
import com.example.core.curriculum.ImportCorrectionAssistant
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalRadiusTokens
import com.example.core.designsystem.LocalSpacingTokens
import com.example.core.designsystem.LocalStatusColors
import com.example.feature.learning.DynamicBlockCard

/**
 * Teacher Curriculum Studio & Visual Content Builder (Tasks 85–90, 93, 123).
 */
@Composable
fun CurriculumStudioScreen(
    classroomId: String,
    classroomName: String,
    packages: List<CurriculumPackage>,
    activeCourses: List<DynamicCourse>,
    config: ClassroomCurriculumConfig?,
    backups: List<CurriculumBackupSnapshot>,
    onToggleCourse: (courseId: String, enabled: Boolean) -> Unit,
    onImportPackage: (CurriculumPackage, replaceAll: Boolean) -> Unit,
    onRemovePackage: (packageId: String) -> Unit,
    onRestoreDefault: () -> Unit,
    onRunPythonCode: (String) -> Unit,
    onOpenInEditor: (String, String) -> Unit
) {
    val glass = LocalGlassTokens.current
    val status = LocalStatusColors.current
    val accent = LocalAccentColor.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Courses", "Packages", "Visual Builder", "Backups")

    var showRestoreConfirm by remember { mutableStateOf(false) }
    var previewLesson by remember { mutableStateOf<DynamicLesson?>(null) }
    var showQuickImport by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }
    var replaceAllOnImport by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Visual Builder state
    var builderTitle by remember { mutableStateOf("Custom Python Lesson") }
    var builderCourseTitle by remember { mutableStateOf("Teacher Custom Track") }
    val builderBlocks = remember {
        mutableStateListOf(
            ContentBlock("b1", ContentBlockType.HEADING, title = "Introduction to Lists"),
            ContentBlock("b2", ContentBlockType.PARAGRAPH, body = "Lists store ordered, mutable collections in Python."),
            ContentBlock("b3", ContentBlockType.EDITABLE_CODE, title = "Try List Indexing", code = "nums = [10, 20, 30]\nprint(nums[1])")
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(spacing.lg)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Curriculum Studio", style = MaterialTheme.typography.headlineMedium, color = glass.strongText, fontWeight = FontWeight.Bold)
                Text("Classroom: $classroomName • Mode: ${config?.mode?.label ?: "Keep Built-In"}", style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
            }
            OutlinedButton(onClick = { showQuickImport = true }) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import JSON")
            }
        }

        statusBanner?.let { msg ->
            Spacer(Modifier.height(spacing.xs))
            Text(msg, style = MaterialTheme.typography.bodySmall, color = status.success)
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
                val allBuiltInCourses = packages.flatMap { it.courses }
                val disabled = config?.disabledCourseIds ?: emptySet()
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    items(allBuiltInCourses, key = { it.id }) { course ->
                        val isEnabled = course.id !in disabled
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius.md))
                                .background(glass.surfaceGlass)
                                .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
                                .padding(spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(course.title, style = MaterialTheme.typography.titleMedium, color = glass.strongText)
                                Text(
                                    "${course.chapters.size} chapters • ${course.totalLessons} lessons • ${course.targetClass}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.subtleText
                                )
                                val firstLesson = course.chapters.firstOrNull()?.lessons?.firstOrNull()
                                if (firstLesson != null) {
                                    TextButton(onClick = { previewLesson = firstLesson }) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Preview First Lesson")
                                    }
                                }
                            }
                            Switch(
                                checked = isEnabled,
                                onCheckedChange = { onToggleCourse(course.id, it) }
                            )
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Button(onClick = { showQuickImport = true }) {
                                Text("Install / Import Package")
                            }
                            OutlinedButton(onClick = { showRestoreConfirm = true }) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Restore Default")
                            }
                        }
                    }
                    items(packages, key = { it.packageId }) { pkg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius.md))
                                .background(glass.surfaceGlass)
                                .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
                                .padding(spacing.md),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    Text(pkg.title, style = MaterialTheme.typography.titleMedium, color = glass.strongText)
                                }
                                Text(pkg.status.label, style = MaterialTheme.typography.labelMedium, color = status.published)
                            }
                            Text(pkg.description, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                            Text(
                                "v${pkg.version} • Schema ${pkg.schemaVersion} • ${pkg.courses.size} courses • ${pkg.lessonCount} lessons • Checksum ${pkg.checksum}",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.subtleText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                TextButton(onClick = {
                                    clipboard.setText(AnnotatedString(pkg.toJson().toString(2)))
                                    statusBanner = "Exported ${pkg.title} JSON to clipboard."
                                }) {
                                    Text("Export JSON")
                                }
                                if (!pkg.isBuiltIn) {
                                    TextButton(onClick = { onRemovePackage(pkg.packageId) }) {
                                        Text("Remove", color = status.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Visual Content Builder (Task 89)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    item {
                        OutlinedTextField(
                            value = builderCourseTitle,
                            onValueChange = { builderCourseTitle = it },
                            label = { Text("Course Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(spacing.xs))
                        OutlinedTextField(
                            value = builderTitle,
                            onValueChange = { builderTitle = it },
                            label = { Text("Lesson Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Text("Add Content Block", style = MaterialTheme.typography.labelLarge, color = glass.strongText)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                ContentBlockType.PARAGRAPH,
                                ContentBlockType.EDITABLE_CODE,
                                ContentBlockType.MCQ,
                                ContentBlockType.KEY_TAKEAWAY,
                                ContentBlockType.WARNING
                            ).forEach { bType ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        builderBlocks.add(
                                            ContentBlock(
                                                id = "blk_${System.nanoTime()}",
                                                type = bType,
                                                title = bType.displayName,
                                                body = if (bType == ContentBlockType.MCQ) "Sample question?" else "Enter content...",
                                                code = if (bType == ContentBlockType.EDITABLE_CODE) "print('Hello PyStudio')" else "",
                                                options = if (bType == ContentBlockType.MCQ) listOf("Option A", "Option B") else emptyList(),
                                                correctIndices = if (bType == ContentBlockType.MCQ) listOf(0) else emptyList()
                                            )
                                        )
                                    },
                                    label = { Text("+ ${bType.displayName}") }
                                )
                            }
                        }
                    }

                    itemsIndexed(builderBlocks, key = { _, b -> b.id }) { idx, blk ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius.md))
                                .background(glass.surfaceGlass)
                                .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
                                .padding(spacing.md),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("${idx + 1}. ${blk.type.displayName}", style = MaterialTheme.typography.titleSmall, color = accent)
                                Row {
                                    IconButton(onClick = {
                                        if (idx > 0) {
                                            val item = builderBlocks.removeAt(idx)
                                            builderBlocks.add(idx - 1, item)
                                        }
                                    }) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up") }
                                    IconButton(onClick = {
                                        if (idx < builderBlocks.lastIndex) {
                                            val item = builderBlocks.removeAt(idx)
                                            builderBlocks.add(idx + 1, item)
                                        }
                                    }) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down") }
                                    IconButton(onClick = { builderBlocks.removeAt(idx) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete block", tint = status.error)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = blk.body,
                                onValueChange = { builderBlocks[idx] = blk.copy(body = it) },
                                label = { Text("Text / Prompt") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (blk.type == ContentBlockType.CODE || blk.type == ContentBlockType.EDITABLE_CODE) {
                                OutlinedTextField(
                                    value = blk.code,
                                    onValueChange = { builderBlocks[idx] = blk.copy(code = it) },
                                    label = { Text("Python Code") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    item {
                        val constructedLesson = DynamicLesson(
                            id = "custom_${builderTitle.lowercase().replace(" ", "_")}",
                            title = builderTitle,
                            chapterId = "custom_ch1",
                            courseId = "custom_course",
                            blocks = builderBlocks.toList(),
                            status = ContentLifecycleState.PUBLISHED
                        )
                        val pkg = CurriculumPackage(
                            packageId = "pkg_visual_${System.currentTimeMillis() / 1000}",
                            title = builderCourseTitle,
                            description = "Created in Visual Content Builder",
                            courses = listOf(
                                DynamicCourse(
                                    id = "custom_course",
                                    title = builderCourseTitle,
                                    chapters = listOf(DynamicChapter("custom_ch1", "Chapter 1", "custom_course", lessons = listOf(constructedLesson)))
                                )
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            OutlinedButton(onClick = { previewLesson = constructedLesson }) {
                                Text("Preview as Student")
                            }
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(pkg.toJson().toString(2)))
                                statusBanner = "Exported lesson JSON to clipboard."
                            }) {
                                Text("Export JSON")
                            }
                            Button(onClick = {
                                onImportPackage(pkg, false)
                                statusBanner = "Published '$builderTitle' to Curriculum Studio!"
                            }) {
                                Text("Publish")
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    if (backups.isEmpty()) {
                        item {
                            Text(
                                "No curriculum backups yet. Backups are created automatically before replacing a classroom's active curriculum.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.subtleText
                            )
                        }
                    } else {
                        items(backups, key = { it.backupId }) { bkp ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radius.md))
                                    .background(glass.surfaceGlass)
                                    .padding(spacing.md)
                            ) {
                                Text(bkp.reason, style = MaterialTheme.typography.titleSmall, color = glass.strongText)
                                Text(
                                    "Backed up ${bkp.affectedCourses} courses, ${bkp.affectedLessons} lessons",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.subtleText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickImport) {
        val validation = remember(importJsonText) { ImportCorrectionAssistant.validateCurriculumJson(importJsonText) }
        AlertDialog(
            onDismissRequest = { showQuickImport = false },
            title = { Text("Import Curriculum Package JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = importJsonText,
                        onValueChange = { importJsonText = it },
                        label = { Text("Paste JSON (Markdown fences stripped automatically)") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Replace active classroom curriculum", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = replaceAllOnImport, onCheckedChange = { replaceAllOnImport = it })
                    }
                    if (importJsonText.isNotBlank() && !validation.isValid) {
                        Text(
                            "${validation.issues.size} validation issue(s): ${validation.issues.firstOrNull()?.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = status.error
                        )
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(validation.buildErrorReport()))
                            statusBanner = "Copied validation error report to clipboard."
                        }) {
                            Text("Copy Error Report")
                        }
                    } else if (validation.parsedPackage != null) {
                        Text(
                            "Valid package: ${validation.parsedPackage.title} (${validation.parsedPackage.lessonCount} lessons)",
                            style = MaterialTheme.typography.bodySmall,
                            color = status.success
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        validation.parsedPackage?.let {
                            onImportPackage(it, replaceAllOnImport)
                            statusBanner = "Imported ${it.title} (${it.lessonCount} lessons)."
                            showQuickImport = false
                        }
                    },
                    enabled = validation.isValid && validation.parsedPackage != null
                ) {
                    Text(if (replaceAllOnImport) "Backup & Replace" else "Import & Merge")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickImport = false }) { Text("Cancel") }
            }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text("Restore Default Curriculum?") },
            text = {
                Text("This restores the bundled PyStudio courses for $classroomName. Student progress, assessment records, and personal projects will be preserved.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreDefault()
                        statusBanner = "Default curriculum restored for $classroomName."
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = status.warning, contentColor = status.onWarning)
                ) { Text("Restore Default") }
            },
            dismissButton = { TextButton(onClick = { showRestoreConfirm = false }) { Text("Cancel") } }
        )
    }

    previewLesson?.let { lesson ->
        AlertDialog(
            onDismissRequest = { previewLesson = null },
            title = { Text("Student Preview: ${lesson.title}") },
            text = {
                LazyColumn(modifier = Modifier.height(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lesson.blocks, key = { it.id }) { block ->
                        DynamicBlockCard(
                            block = block,
                            onRunPythonCode = onRunPythonCode,
                            onOpenInEditor = onOpenInEditor
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewLesson = null }) { Text("Close Preview") }
            }
        )
    }
}

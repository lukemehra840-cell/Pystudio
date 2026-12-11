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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.curriculum.AutomationAuditEntry
import com.example.core.curriculum.AutomationRule
import com.example.core.curriculum.CurriculumPackage
import com.example.core.curriculum.DynamicPromptLibrary
import com.example.core.curriculum.ImportCorrectionAssistant
import com.example.core.curriculum.PromptContentType
import com.example.core.curriculum.PromptTemplateConfig
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalCodeTypography
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalRadiusTokens
import com.example.core.designsystem.LocalSpacingTokens
import com.example.core.designsystem.LocalStatusColors

/**
 * Automation Center: Universal Import Validator, Dynamic Prompt Library (26 types),
 * Deterministic Workflow Presets, and Audit History (Tasks 90–92, 110–113).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationCenterScreen(
    initialTab: Int = 0,
    rules: List<AutomationRule>,
    auditLog: List<AutomationAuditEntry>,
    onToggleRule: (ruleId: String, enabled: Boolean) -> Unit,
    onImportPackage: (CurriculumPackage) -> Unit
) {
    val glass = LocalGlassTokens.current
    val status = LocalStatusColors.current
    val accent = LocalAccentColor.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current
    val codeTypo = LocalCodeTypography.current
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Import Center", "Prompt Library", "Workflows", "Audit Log")
    var feedback by remember { mutableStateOf<String?>(null) }

    // Import Center state
    var rawJson by remember { mutableStateOf("") }
    val validation = remember(rawJson) {
        if (rawJson.isBlank()) null else ImportCorrectionAssistant.validateCurriculumJson(rawJson)
    }

    // Prompt Library state
    var selectedPromptType by remember { mutableStateOf(PromptContentType.SINGLE_LESSON) }
    var promptSubject by remember { mutableStateOf("Python Programming") }
    var promptClass by remember { mutableStateOf("Class XI") }
    var promptLanguage by remember { mutableStateOf("English") }
    var customOverride by remember(selectedPromptType) { mutableStateOf(DynamicPromptLibrary.getCustomTemplate(selectedPromptType)) }
    val generatedPrompt = remember(selectedPromptType, promptSubject, promptClass, promptLanguage, customOverride) {
        DynamicPromptLibrary.generatePrompt(
            PromptTemplateConfig(
                type = selectedPromptType,
                subject = promptSubject,
                targetClass = promptClass,
                language = promptLanguage
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(spacing.lg)) {
        Text("Automation & Content OS", style = MaterialTheme.typography.headlineMedium, color = glass.strongText, fontWeight = FontWeight.Bold)
        Text("Zero-AI deterministic validation, schema-locked prompt generation & safe workflows", style = MaterialTheme.typography.bodySmall, color = glass.subtleText)

        feedback?.let {
            Spacer(Modifier.height(spacing.xs))
            Text(it, style = MaterialTheme.typography.bodySmall, color = status.info)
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
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    item {
                        OutlinedTextField(
                            value = rawJson,
                            onValueChange = { rawJson = it },
                            label = { Text("Paste JSON Package (Markdown fences stripped automatically)") },
                            minLines = 6,
                            maxLines = 12,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(spacing.sm))
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            OutlinedButton(onClick = {
                                val clip = clipboard.getText()?.text
                                if (!clip.isNullOrBlank()) rawJson = clip
                            }) { Text("Paste Clipboard") }
                            if (validation != null && !validation.isValid) {
                                OutlinedButton(onClick = {
                                    clipboard.setText(AnnotatedString(validation.buildErrorReport()))
                                    feedback = "Copied detailed error report for external AI correction."
                                }) { Text("Copy Error Report") }
                            }
                            if (validation?.parsedPackage != null) {
                                Button(onClick = {
                                    onImportPackage(validation.parsedPackage)
                                    feedback = "Published '${validation.parsedPackage.title}' (${validation.parsedPackage.lessonCount} lessons)."
                                    rawJson = ""
                                }) { Text("Publish Package") }
                            }
                        }
                    }

                    if (validation != null) {
                        item {
                            val headerColor = if (validation.isValid) status.success else status.error
                            Text(
                                if (validation.isValid) {
                                    "Validated: ${validation.parsedPackage?.title} • ${validation.parsedPackage?.lessonCount ?: 0} lessons"
                                } else {
                                    "Found ${validation.issues.size} issue(s)"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = headerColor
                            )
                        }
                        items(validation.issues) { issue ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radius.sm))
                                    .background(if (issue.severity == "ERROR") status.errorContainer else status.warningContainer)
                                    .padding(spacing.sm)
                            ) {
                                val lineStr = issue.line?.let { " (line ~$it)" } ?: ""
                                Text("[${issue.severity}] ${issue.jsonPath}$lineStr", style = MaterialTheme.typography.labelLarge, color = glass.strongText)
                                Text(issue.message, style = MaterialTheme.typography.bodySmall, color = glass.strongText)
                                Text("Fix: ${issue.suggestion}", style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    item {
                        Text("Select Content Type (26 Schema-Locked Prompts)", style = MaterialTheme.typography.titleSmall, color = glass.strongText)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PromptContentType.entries.forEach { pt ->
                                FilterChip(
                                    selected = selectedPromptType == pt,
                                    onClick = { selectedPromptType = pt },
                                    label = { Text(pt.title) }
                                )
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            OutlinedTextField(
                                value = promptSubject,
                                onValueChange = { promptSubject = it },
                                label = { Text("Subject") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = promptClass,
                                onValueChange = { promptClass = it },
                                label = { Text("Class") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = promptLanguage,
                                onValueChange = { promptLanguage = it },
                                label = { Text("Language") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = customOverride,
                            onValueChange = {
                                customOverride = it
                                val res = DynamicPromptLibrary.updateCustomTemplate(selectedPromptType, it)
                                if (res.isFailure) feedback = res.exceptionOrNull()?.message
                            },
                            label = { Text("Teacher Custom Template Instructions (Optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }
                    item {
                        Button(onClick = {
                            clipboard.setText(AnnotatedString(generatedPrompt))
                            feedback = "Copied ${selectedPromptType.title} prompt + JSON schema to clipboard."
                        }) {
                            Text("Copy Full Generation Prompt")
                        }
                        Spacer(Modifier.height(spacing.sm))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius.md))
                                .background(glass.canvasBackground)
                                .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
                                .padding(spacing.md)
                        ) {
                            Text(generatedPrompt, style = codeTypo.terminal, color = glass.strongText)
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    items(rules, key = { it.id }) { rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius.md))
                                .background(glass.surfaceGlass)
                                .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
                                .padding(spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(rule.name, style = MaterialTheme.typography.titleSmall, color = glass.strongText)
                                Text(rule.description, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                                Text("When: ${rule.trigger.label} -> ${rule.action.label}", style = MaterialTheme.typography.labelMedium, color = accent)
                            }
                            Switch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule.id, it) })
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.weight(1f)) {
                    if (auditLog.isEmpty()) {
                        item {
                            Text("No automation or import audit events recorded yet.", style = MaterialTheme.typography.bodyMedium, color = glass.subtleText)
                        }
                    } else {
                        items(auditLog, key = { it.id }) { entry ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radius.sm))
                                    .background(glass.surfaceGlass)
                                    .padding(spacing.md)
                            ) {
                                Text(entry.ruleName, style = MaterialTheme.typography.titleSmall, color = glass.strongText)
                                Text(entry.summary, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.feature.learning

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.curriculum.ContentBlock
import com.example.core.curriculum.ContentBlockType
import com.example.core.curriculum.DynamicLesson
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalCodeTypography
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalRadiusTokens
import com.example.core.designsystem.LocalSpacingTokens
import com.example.core.designsystem.LocalStatusColors

/**
 * Reusable Educational Block Renderer (Tasks 88, 95, 96).
 * Renders structured JSON ContentBlocks safely without executing arbitrary scripts.
 * Python code blocks execute only via the isolated educational runtime callback.
 */
@Composable
fun DynamicBlockCard(
    block: ContentBlock,
    onRunPythonCode: (String) -> Unit,
    onOpenInEditor: (String, String) -> Unit,
    onAnswerRecorded: (blockId: String, isCorrect: Boolean) -> Unit = { _, _ -> }
) {
    val glass = LocalGlassTokens.current
    val status = LocalStatusColors.current
    val accent = LocalAccentColor.current
    val codeTypo = LocalCodeTypography.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current

    var editableCode by remember(block.id) { mutableStateOf(block.code) }
    var textAnswer by remember(block.id) { mutableStateOf("") }
    var selectedIndices by remember(block.id) { mutableStateOf(setOf<Int>()) }
    var checked by remember(block.id) { mutableStateOf(false) }

    val cardBg = when (block.type) {
        ContentBlockType.WARNING -> status.warningContainer
        ContentBlockType.HINT, ContentBlockType.KEY_TAKEAWAY -> status.infoContainer
        ContentBlockType.DEFINITION -> glass.surfaceGlassElevated
        else -> glass.surfaceGlass
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius.md))
            .background(cardBg)
            .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        when (block.type) {
            ContentBlockType.HEADING -> {
                Text(
                    text = block.title.ifEmpty { block.body },
                    style = MaterialTheme.typography.headlineSmall,
                    color = glass.strongText,
                    fontWeight = FontWeight.Bold
                )
                if (block.title.isNotEmpty() && block.body.isNotEmpty()) {
                    Text(block.body, style = MaterialTheme.typography.bodyMedium, color = glass.subtleText)
                }
            }

            ContentBlockType.PARAGRAPH, ContentBlockType.RICH_TEXT -> {
                if (block.title.isNotEmpty()) {
                    Text(block.title, style = MaterialTheme.typography.titleMedium, color = glass.strongText)
                }
                Text(block.body, style = MaterialTheme.typography.bodyLarge, color = glass.strongText)
            }

            ContentBlockType.DEFINITION, ContentBlockType.KEY_TAKEAWAY, ContentBlockType.HINT, ContentBlockType.WARNING -> {
                val (icon, tint, label) = when (block.type) {
                    ContentBlockType.WARNING -> Triple(Icons.Rounded.WarningAmber, status.warning, "Warning")
                    ContentBlockType.HINT -> Triple(Icons.Rounded.Lightbulb, status.info, "Hint")
                    ContentBlockType.KEY_TAKEAWAY -> Triple(Icons.Rounded.CheckCircle, status.success, "Key Takeaway")
                    else -> Triple(Icons.Rounded.Info, accent, "Definition")
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
                    Text(
                        text = block.title.ifEmpty { label },
                        style = MaterialTheme.typography.titleSmall,
                        color = tint,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(block.body, style = MaterialTheme.typography.bodyMedium, color = glass.strongText)
            }

            ContentBlockType.CODE, ContentBlockType.EXAMPLE, ContentBlockType.EDITABLE_CODE,
            ContentBlockType.INTERACTIVE_EXERCISE, ContentBlockType.DEBUGGING_CHALLENGE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = block.title.ifEmpty { block.type.displayName },
                            style = MaterialTheme.typography.titleSmall,
                            color = glass.strongText
                        )
                    }
                    Text(
                        text = block.language.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.subtleText
                    )
                }
                if (block.body.isNotEmpty()) {
                    Text(block.body, style = MaterialTheme.typography.bodyMedium, color = glass.subtleText)
                }
                if (block.type == ContentBlockType.EDITABLE_CODE ||
                    block.type == ContentBlockType.INTERACTIVE_EXERCISE ||
                    block.type == ContentBlockType.DEBUGGING_CHALLENGE
                ) {
                    OutlinedTextField(
                        value = editableCode,
                        onValueChange = { editableCode = it },
                        textStyle = codeTypo.editor.copy(color = glass.strongText),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 12
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(radius.sm))
                            .background(glass.canvasBackground)
                            .padding(spacing.md)
                    ) {
                        Text(
                            text = block.code,
                            style = codeTypo.editor,
                            color = glass.strongText
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    if (block.language.equals("python", ignoreCase = true) || block.language.equals("py", ignoreCase = true)) {
                        Button(
                            onClick = { onRunPythonCode(editableCode.ifEmpty { block.code }) },
                            colors = ButtonDefaults.buttonColors(containerColor = status.success, contentColor = status.onSuccess),
                            modifier = Modifier.semantics { contentDescription = "Run Python code" }
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Run")
                        }
                    }
                    OutlinedButton(onClick = { onOpenInEditor("${block.id}.py", editableCode.ifEmpty { block.code }) }) {
                        Text("Open in Editor")
                    }
                }
            }

            ContentBlockType.TERMINAL_OUTPUT -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, tint = status.success, modifier = Modifier.size(16.dp))
                    Text(block.title.ifEmpty { "Terminal Output" }, style = MaterialTheme.typography.titleSmall, color = glass.strongText)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(radius.sm))
                        .background(glass.canvasBackground)
                        .padding(spacing.md)
                ) {
                    Text(block.expectedOutput.ifEmpty { block.body }, style = codeTypo.terminal, color = status.success)
                }
            }

            ContentBlockType.MCQ, ContentBlockType.MULTI_SELECT, ContentBlockType.TRUE_FALSE -> {
                val opts = if (block.type == ContentBlockType.TRUE_FALSE && block.options.isEmpty()) {
                    listOf("True", "False")
                } else block.options
                val isMulti = block.type == ContentBlockType.MULTI_SELECT

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(block.title.ifEmpty { block.type.displayName }, style = MaterialTheme.typography.titleSmall, color = accent)
                    if (block.marks > 0) {
                        Spacer(Modifier.weight(1f))
                        Text("${block.marks} pts", style = MaterialTheme.typography.labelMedium, color = glass.subtleText)
                    }
                }
                Text(block.body, style = MaterialTheme.typography.bodyLarge, color = glass.strongText)

                opts.forEachIndexed { idx, opt ->
                    val isSelected = idx in selectedIndices
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(radius.sm))
                            .background(if (isSelected) accent.copy(alpha = 0.14f) else glass.surfaceGlassElevated)
                            .clickable {
                                checked = false
                                selectedIndices = if (isMulti) {
                                    if (isSelected) selectedIndices - idx else selectedIndices + idx
                                } else setOf(idx)
                            }
                            .padding(horizontal = spacing.sm, vertical = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isMulti) {
                            Checkbox(checked = isSelected, onCheckedChange = null)
                        } else {
                            RadioButton(selected = isSelected, onClick = null)
                        }
                        Spacer(Modifier.width(spacing.xs))
                        Text(opt, style = MaterialTheme.typography.bodyMedium, color = glass.strongText)
                    }
                }

                Button(
                    onClick = {
                        checked = true
                        val ok = selectedIndices == block.correctIndices.toSet()
                        onAnswerRecorded(block.id, ok)
                    },
                    enabled = selectedIndices.isNotEmpty()
                ) {
                    Text("Check Answer")
                }

                if (checked) {
                    val ok = selectedIndices == block.correctIndices.toSet()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Icon(
                            if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (ok) status.success else status.error
                        )
                        Text(
                            text = if (ok) "Correct! ${block.explanation}" else "Not quite. ${block.explanation}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (ok) status.success else status.error
                        )
                    }
                }
            }

            ContentBlockType.FILL_BLANK, ContentBlockType.OUTPUT_PREDICTION -> {
                Text(block.title.ifEmpty { block.type.displayName }, style = MaterialTheme.typography.titleSmall, color = accent)
                Text(block.body, style = MaterialTheme.typography.bodyLarge, color = glass.strongText)
                if (block.code.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(radius.sm))
                            .background(glass.canvasBackground)
                            .padding(spacing.md)
                    ) {
                        Text(block.code, style = codeTypo.editor, color = glass.strongText)
                    }
                }
                OutlinedTextField(
                    value = textAnswer,
                    onValueChange = { textAnswer = it; checked = false },
                    label = { Text("Your Answer") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        checked = true
                        val ok = textAnswer.trim().equals(block.expectedOutput.trim(), ignoreCase = true)
                        onAnswerRecorded(block.id, ok)
                    },
                    enabled = textAnswer.isNotBlank()
                ) {
                    Text("Check Answer")
                }
                if (checked) {
                    val ok = textAnswer.trim().equals(block.expectedOutput.trim(), ignoreCase = true)
                    Text(
                        text = if (ok) "Correct! ${block.explanation}" else "Expected: ${block.expectedOutput}. ${block.explanation}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (ok) status.success else status.error
                    )
                }
            }

            ContentBlockType.TABLE -> {
                Text(block.title.ifEmpty { "Reference Table" }, style = MaterialTheme.typography.titleSmall, color = glass.strongText)
                block.rows.forEachIndexed { rIdx, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (rIdx == 0) glass.surfaceGlassElevated else glass.canvasBackground.copy(alpha = 0.3f))
                            .padding(spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        row.forEach { cell ->
                            Text(
                                text = cell,
                                style = if (rIdx == 0) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
                                color = glass.strongText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    HorizontalDivider(color = glass.dividerColor)
                }
            }

            else -> {
                // Covers STEP_BY_STEP, MEMORY_VIZ, VARIABLE_VIZ, LOOP_TRACE, FLOWCHART, DIAGRAM,
                // FLASHCARD, VIVA_QUESTION, PROJECT_MILESTONE, ASSESSMENT, MATCHING, CODE_ARRANGEMENT, AUDIO_EXPLANATION, IMAGE_REF
                Text(
                    text = block.title.ifEmpty { block.type.displayName },
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
                if (block.body.isNotEmpty()) {
                    Text(block.body, style = MaterialTheme.typography.bodyMedium, color = glass.strongText)
                }
                if (block.code.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(radius.sm))
                            .background(glass.canvasBackground)
                            .padding(spacing.md)
                    ) {
                        Text(block.code, style = codeTypo.editor, color = glass.strongText)
                    }
                }
                if (block.rows.isNotEmpty()) {
                    block.rows.forEachIndexed { idx, row ->
                        Text("${idx + 1}. ${row.joinToString(" -> ")}", style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                    }
                }
                if (block.explanation.isNotEmpty()) {
                    Text(block.explanation, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                }
            }
        }
    }
}

/**
 * Contextual Sticky Learning Action Bar (Tasks 95–96).
 * Shows only the relevant action for the current step without covering content.
 */
@Composable
fun ContextualLearningActionBar(
    lesson: DynamicLesson,
    currentStepIndex: Int,
    totalSteps: Int,
    isCompleted: Boolean,
    hasNextLesson: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinishLesson: () -> Unit,
    onNextLesson: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val status = LocalStatusColors.current
    val spacing = LocalSpacingTokens.current

    Surface(
        color = glass.surfaceGlassElevated,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val progress = if (totalSteps > 0) (currentStepIndex + 1).toFloat() / totalSteps.toFloat() else 1f
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = if (isCompleted) status.success else accent
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = currentStepIndex > 0
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Previous step", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Previous")
                }

                Text(
                    text = "${(currentStepIndex + 1).coerceAtMost(totalSteps.coerceAtLeast(1))} / ${totalSteps.coerceAtLeast(1)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.subtleText
                )

                when {
                    currentStepIndex < totalSteps - 1 -> {
                        Button(onClick = onNext) {
                            Text("Continue")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    !isCompleted -> {
                        Button(
                            onClick = onFinishLesson,
                            colors = ButtonDefaults.buttonColors(containerColor = status.success, contentColor = status.onSuccess)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Finish Lesson")
                        }
                    }
                    hasNextLesson -> {
                        Button(onClick = onNextLesson) {
                            Text("Next Lesson")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    else -> {
                        Button(
                            onClick = onFinishLesson,
                            colors = ButtonDefaults.buttonColors(containerColor = status.success, contentColor = status.onSuccess)
                        ) {
                            Text("Completed")
                        }
                    }
                }
            }
        }
    }
}

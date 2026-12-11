package com.example.feature.terminal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassPill
import com.example.core.glass.LiquidGlassSurface
import com.example.core.runtime.ConsoleEntry
import com.example.core.runtime.ConsoleLineKind
import com.example.core.runtime.ExecutionUiState

@Composable
fun TerminalScreen(
    executionState: ExecutionUiState,
    terminalFontSizeSp: Float,
    onSubmitStdin: (String) -> Unit,
    onStopExecution: () -> Unit,
    onRunActiveScript: () -> Unit,
    onClearConsole: () -> Unit,
    onExecuteRepl: (String) -> Unit,
    onResetRepl: () -> Unit,
    onJumpToTraceback: (fileName: String, line: Int) -> Unit,
    onOpenDrawer: () -> Unit,
    onBackToEditor: (() -> Unit)? = null,
    onAskAiHelp: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    val clipboard = LocalClipboardManager.current

    var activeSessionTab by remember { mutableIntStateOf(0) } // 0 = Run Console, 1 = Python REPL
    var stdinDraft by remember { mutableStateOf("") }
    var replDraft by remember { mutableStateOf("") }
    val replHistory = remember { mutableStateListOf<String>() }
    var historyCursor by remember { mutableIntStateOf(-1) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showErrorHelper by remember { mutableStateOf(false) }

    val errorEntry = remember(executionState.consoleEntries) {
        executionState.consoleEntries.lastOrNull { it.kind == ConsoleLineKind.STDERR }
    }

    val activeEntries = if (activeSessionTab == 0) executionState.consoleEntries else executionState.replEntries
    val filteredEntries = remember(activeEntries, searchQuery) {
        if (searchQuery.isBlank()) activeEntries
        else activeEntries.filter { it.text.contains(searchQuery, ignoreCase = true) }
    }

    val listState = rememberLazyListState()
    val inlineInputFocus = remember { FocusRequester() }
    LaunchedEffect(filteredEntries.size, executionState.awaitingInput) {
        if (filteredEntries.isNotEmpty()) {
            listState.animateScrollToItem(filteredEntries.lastIndex)
        }
        if (executionState.awaitingInput && activeSessionTab == 0) {
            runCatching { inlineInputFocus.requestFocus() }
        }
    }

    // Automatically jump to Console tab when script awaits input
    LaunchedEffect(executionState.awaitingInput) {
        if (executionState.awaitingInput) activeSessionTab = 0
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 10.dp)
    ) {
        // Header Glass Bar
        LiquidGlassSurface(
            cornerRadius = 16.dp,
            elevated = true,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBackToEditor != null) {
                        LiquidGlassPill(
                            onClick = onBackToEditor,
                            modifier = Modifier.height(34.dp).padding(end = 6.dp).testTag("terminal_back_editor_btn")
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Editor", tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Editor", style = MaterialTheme.typography.labelMedium, color = accent)
                            }
                        }
                    } else {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open sidebar", tint = tokens.strongText)
                        }
                    }
                    Column {
                        Text("Terminal & REPL", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                        val status = when {
                            executionState.awaitingInput -> "Awaiting input()..."
                            executionState.isRunning -> "Running ${executionState.activeScriptName}"
                            executionState.lastExitCode != null -> {
                                val dur = executionState.lastDurationMs?.let { " • ${it}ms" } ?: ""
                                if (executionState.lastExitCode == 0) "✓ Exit 0$dur" else "✗ Exit ${executionState.lastExitCode}$dur"
                            }
                            else -> "Offline Python Engine Ready"
                        }
                        Text(status, style = MaterialTheme.typography.labelSmall, color = if (executionState.isRunning) accent else tokens.subtleText)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search output", tint = if (showSearch) accent else tokens.subtleText, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = {
                        val allText = activeEntries.joinToString("\n") { it.text }
                        clipboard.setText(AnnotatedString(allText))
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy output", tint = tokens.subtleText, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { if (activeSessionTab == 0) onClearConsole() else onResetRepl() }) {
                        Icon(
                            if (activeSessionTab == 0) Icons.Rounded.DeleteSweep else Icons.Rounded.Refresh,
                            contentDescription = if (activeSessionTab == 0) "Clear console" else "Reset REPL",
                            tint = tokens.subtleText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (executionState.isRunning) {
                        LiquidGlassPill(
                            onClick = onStopExecution,
                            highlighted = true,
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("terminal_stop_button")
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Ctrl+C Stop", tint = syntax.errorUnderline, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Ctrl+C", style = MaterialTheme.typography.labelMedium, color = syntax.errorUnderline)
                            }
                        }
                    } else {
                        IconButton(onClick = onRunActiveScript, modifier = Modifier.testTag("terminal_run_button")) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Re-run active script", tint = accent)
                        }
                    }
                }
            }
        }

        // Session Tabs (Clearly distinguishes Execution Console vs Interactive Python REPL)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SessionPillTab(
                label = "Execution Output",
                selected = activeSessionTab == 0,
                badgeDot = executionState.isRunning,
                onClick = { activeSessionTab = 0 },
                modifier = Modifier.testTag("tab_execution_output")
            )
            SessionPillTab(
                label = "Python 3 REPL (>>>)",
                selected = activeSessionTab == 1,
                badgeDot = false,
                onClick = { activeSessionTab = 1 },
                modifier = Modifier.testTag("tab_python_repl")
            )
        }

        AnimatedVisibility(visible = activeSessionTab == 0 && errorEntry != null && !executionState.isRunning) {
            val errText = errorEntry?.text.orEmpty()
            val friendlyHint = remember(errText) { explainPythonError(errText) }
            LiquidGlassSurface(
                cornerRadius = 14.dp,
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .border(1.dp, syntax.errorUnderline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Error Helper", style = MaterialTheme.typography.labelLarge, color = syntax.errorUnderline, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (errorEntry?.linkedFile != null && errorEntry.linkedLine != null) {
                                LiquidGlassPill(
                                    onClick = { onJumpToTraceback(errorEntry.linkedFile, errorEntry.linkedLine) },
                                    highlighted = true,
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("Fix Line ${errorEntry.linkedLine}", style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.padding(horizontal = 10.dp))
                                }
                            }
                            if (onAskAiHelp != null) {
                                LiquidGlassPill(
                                    onClick = { onAskAiHelp("Fix this Python error in ${executionState.activeScriptName}:\n$errText") },
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                        Text("Help & Fix", style = MaterialTheme.typography.labelSmall, color = accent)
                                    }
                                }
                            }
                        }
                    }
                    Text(friendlyHint, style = MaterialTheme.typography.bodySmall, color = tokens.strongText)
                }
            }
        }

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter terminal output...", fontSize = 12.sp) },
                singleLine = true,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = tokens.strongText),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )
        }

        // Terminal Output Buffer
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(syntax.editorBackground)
                .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            if (filteredEntries.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (activeSessionTab == 0) "No execution output yet" else "Python REPL Ready",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.subtleText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (activeSessionTab == 0) "Tap Run in the Editor or top bar to execute your script."
                        else "Try: 2 ** 32, import math; math.sqrt(144), or [x*x for x in range(5)]",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.subtleText.copy(alpha = 0.8f)
                    )
                }
            } else {
                SelectionContainer(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("terminal_output_list")
                    ) {
                        items(filteredEntries, key = { it.id }) { entry ->
                            TerminalLineItem(
                                entry = entry,
                                fontSizeSp = terminalFontSizeSp,
                                onJumpToTraceback = onJumpToTraceback
                            )
                        }
                        if (activeSessionTab == 0 && executionState.awaitingInput) {
                            item(key = "inline_stdin_prompt") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 8.dp)
                                ) {
                                    Text(
                                        text = executionState.inputPrompt.ifBlank { "> " },
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = terminalFontSizeSp.sp,
                                        color = syntax.terminalPrompt
                                    )
                                    BasicTextField(
                                        value = stdinDraft,
                                        onValueChange = { next ->
                                            if ('\n' in next) {
                                                val submitted = next.substringBefore('\n')
                                                onSubmitStdin(submitted)
                                                stdinDraft = ""
                                            } else {
                                                stdinDraft = next
                                            }
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = terminalFontSizeSp.sp,
                                            color = syntax.terminalSuccess
                                        ),
                                        cursorBrush = SolidColor(accent),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = {
                                            onSubmitStdin(stdinDraft)
                                            stdinDraft = ""
                                        }),
                                        modifier = Modifier
                                            .weight(1f)
                                            .focusRequester(inlineInputFocus)
                                            .testTag("stdin_input_field")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // REPL Prompt Input (Run Console uses inline terminal input above)
        if (activeSessionTab != 0) {
            // REPL Prompt Input
            LiquidGlassSurface(
                cornerRadius = 14.dp,
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = ">>>",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = syntax.terminalPrompt,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = replDraft,
                        onValueChange = { replDraft = it },
                        placeholder = { Text("Enter Python expression...", fontSize = 12.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = tokens.strongText),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (replDraft.isNotBlank()) {
                                replHistory.add(0, replDraft)
                                historyCursor = -1
                                onExecuteRepl(replDraft)
                                replDraft = ""
                            }
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("repl_input_field")
                    )
                    if (replHistory.isNotEmpty()) {
                        IconButton(onClick = {
                            historyCursor = (historyCursor + 1).coerceAtMost(replHistory.lastIndex)
                            replDraft = replHistory[historyCursor]
                        }) {
                            Icon(Icons.Rounded.History, contentDescription = "Previous command", tint = tokens.subtleText, modifier = Modifier.size(18.dp))
                        }
                    }
                    LiquidGlassPill(
                        onClick = {
                            if (replDraft.isNotBlank()) {
                                replHistory.add(0, replDraft)
                                historyCursor = -1
                                onExecuteRepl(replDraft)
                                replDraft = ""
                            }
                        },
                        highlighted = true,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("repl_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Execute REPL", tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionPillTab(
    label: String,
    selected: Boolean,
    badgeDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
            .border(0.75.dp, if (selected) accent.copy(alpha = 0.55f) else tokens.dividerColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        if (badgeDot) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accent))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) tokens.strongText else tokens.subtleText
        )
    }
}

@Composable
private fun TerminalLineItem(
    entry: ConsoleEntry,
    fontSizeSp: Float,
    onJumpToTraceback: (String, Int) -> Unit
) {
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    val color = when (entry.kind) {
        ConsoleLineKind.STDOUT -> syntax.plainText
        ConsoleLineKind.STDERR -> syntax.terminalError
        ConsoleLineKind.STDIN -> syntax.terminalSuccess
        ConsoleLineKind.PROMPT -> syntax.terminalPrompt
        ConsoleLineKind.REPL_RESULT -> syntax.number
        ConsoleLineKind.SYSTEM -> syntax.terminalInfo
    }

    val annotated = remember(entry.text, color) {
        AnsiTextParser.parse(entry.text, color)
    }

    Column {
        Text(
            text = annotated,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.4f).sp,
            color = color
        )
        if (entry.linkedFile != null && entry.linkedLine != null) {
            Text(
                text = "↗ Jump to ${entry.linkedFile}:${entry.linkedLine}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = accent,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .padding(top = 2.dp, bottom = 4.dp)
                    .clickable { onJumpToTraceback(entry.linkedFile, entry.linkedLine) }
            )
        }
    }
}

private fun explainPythonError(errText: String): String = when {
    "SyntaxError" in errText -> "SyntaxError: Check for a missing quote (\" or '), colon (:), or closing parenthesis )."
    "IndentationError" in errText -> "IndentationError: Make sure spaces/tabs align cleanly inside if, for, while, or def blocks."
    "NameError" in errText -> "NameError: You used a variable or function name before defining it (check spelling & case)."
    "ZeroDivisionError" in errText -> "ZeroDivisionError: A number cannot be divided by 0. Check your divisor."
    "TypeError" in errText -> "TypeError: Incompatible types were combined (e.g. adding str + int — use str() or int())."
    "IndexError" in errText -> "IndexError: List or string index is out of range. Remember indexing starts at 0."
    "KeyError" in errText -> "KeyError: That dictionary key does not exist. Try dict.get(key) for safe lookup."
    "ValueError" in errText -> "ValueError: The value passed has the right type but an invalid value (e.g. int('abc'))."
    "FileNotFoundError" in errText -> "FileNotFoundError: The file was not found in the active project workspace."
    else -> "Python reported an error. Tap 'Fix Line' to jump straight to the failing line in the editor."
}

package com.example.feature.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassPill
import com.example.core.glass.LiquidGlassSurface
import com.example.core.language.CodeDiagnostic
import com.example.core.language.CodeSymbol
import com.example.core.language.CompletionItem
import com.example.core.language.EmmetEngine
import com.example.core.language.LanguageId
import com.example.core.language.SmartEditorTransform
import com.example.core.language.UniversalLanguageEngine
import com.example.core.language.UniversalSyntaxVisualTransformation
import com.example.core.runtime.DebugAction
import com.example.core.runtime.DebugSessionState
import com.example.core.storage.UserPreferences
import com.example.feature.debugger.DebuggerInlinePanel
import java.io.File

data class EditorTabState(
    val filePath: String,
    val fileName: String,
    val value: TextFieldValue,
    val savedContent: String,
    val undoStack: List<TextFieldValue> = emptyList(),
    val redoStack: List<TextFieldValue> = emptyList()
) {
    val isDirty: Boolean get() = value.text != savedContent
    val language: LanguageId get() = LanguageId.fromFileName(fileName)
}

@Composable
fun CodeEditorScreen(
    tabs: List<EditorTabState>,
    activeTabIndex: Int,
    projectDir: File?,
    preferences: UserPreferences,
    isRunning: Boolean,
    debugState: DebugSessionState,
    onSelectTab: (Int) -> Unit,
    onCloseTab: (Int) -> Unit,
    onCreateNewFile: () -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onRun: () -> Unit,
    onPreviewWeb: () -> Unit,
    onDebug: () -> Unit,
    onStop: () -> Unit,
    onToggleBreakpoint: (filePath: String, line: Int) -> Unit,
    onDebugAction: (DebugAction) -> Unit,
    onAddWatch: (String) -> Unit,
    onRemoveWatch: (String) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onToggleWordWrap: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current

    val activeTab = tabs.getOrNull(activeTabIndex)
    val language = activeTab?.language ?: LanguageId.PYTHON
    val isWebLanguage = language == LanguageId.HTML || language == LanguageId.CSS || language == LanguageId.JAVASCRIPT

    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var useRegex by remember { mutableStateOf(false) }
    var showOutlineDialog by remember { mutableStateOf(false) }
    var showGoToLineDialog by remember { mutableStateOf(false) }
    var showCssTools by remember { mutableStateOf(false) }
    var goToLineInput by remember { mutableStateOf("") }

    val diagnostics: List<CodeDiagnostic> = remember(activeTab?.value?.text, language) {
        if (activeTab != null) UniversalLanguageEngine.analyzeDiagnostics(activeTab.value.text, activeTab.fileName, language)
        else emptyList()
    }

    val symbols: List<CodeSymbol> = remember(activeTab?.value?.text, language) {
        if (activeTab != null) UniversalLanguageEngine.extractSymbols(activeTab.value.text, language)
        else emptyList()
    }

    val completions: List<CompletionItem> = remember(activeTab?.value?.text, activeTab?.value?.selection, language, projectDir) {
        if (activeTab != null) {
            UniversalLanguageEngine.suggestCompletions(activeTab.value.text, activeTab.value.selection.start, language, projectDir)
        } else emptyList()
    }

    val emmetPreview = remember(activeTab?.value?.text, activeTab?.value?.selection, language) {
        if (activeTab != null) EmmetEngine.detectAbbreviationAtCursor(activeTab.value.text, activeTab.value.selection.start, language)
        else null
    }

    val visualTransformation = remember(language, syntax) {
        UniversalSyntaxVisualTransformation(language, syntax)
    }

    fun applyEmmet(preview: EmmetEngine.EmmetPreview) {
        val tab = activeTab ?: return
        val txt = tab.value.text
        val updated = txt.substring(0, preview.startOffset) + preview.expanded + txt.substring(preview.endOffset)
        val newCursor = (preview.startOffset + preview.expanded.length).coerceIn(0, updated.length)
        onValueChange(TextFieldValue(updated, TextRange(newCursor)))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Top Glass Toolbar
        LiquidGlassSurface(
            cornerRadius = 16.dp,
            elevated = true,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("editor_drawer_button")) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Open sidebar", tint = tokens.strongText)
                    }
                    Column {
                        Text(
                            text = activeTab?.fileName ?: "No file open",
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.strongText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val cursorInfo = activeTab?.let {
                            val (l, c) = SmartEditorTransform.offsetToLineCol(it.value.text, it.value.selection.start)
                            "${language.displayName} • Ln ${l + 1}:${c + 1}" + if (it.isDirty) " • *" else ""
                        } ?: "Tap + to create a file"
                        Text(
                            text = cursorInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    IconButton(onClick = onOpenCommandPalette, modifier = Modifier.size(36.dp).testTag("editor_command_palette_button")) {
                        Icon(Icons.Rounded.Terminal, contentDescription = "Command palette", tint = tokens.subtleText, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showFindBar = !showFindBar }, modifier = Modifier.size(36.dp).testTag("editor_find_button")) {
                        Icon(Icons.Rounded.Search, contentDescription = "Find and replace", tint = if (showFindBar) accent else tokens.subtleText, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showOutlineDialog = true }, modifier = Modifier.size(36.dp).testTag("editor_outline_button")) {
                        Icon(Icons.AutoMirrored.Rounded.List, contentDescription = "Symbol outline", tint = tokens.subtleText, modifier = Modifier.size(18.dp))
                    }
                    if (language == LanguageId.CSS) {
                        IconButton(onClick = { showCssTools = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Palette, contentDescription = "CSS visual studio", tint = accent, modifier = Modifier.size(18.dp))
                        }
                    } else if (language == LanguageId.PYTHON) {
                        IconButton(onClick = onDebug, modifier = Modifier.size(36.dp).testTag("editor_debug_button")) {
                            Icon(Icons.Rounded.BugReport, contentDescription = "Debug script", tint = if (debugState.isDebugging) Color(0xFFFBBF24) else tokens.subtleText, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(
                        onClick = {
                            activeTab?.let { tab ->
                                val formatted = UniversalLanguageEngine.formatCode(tab.value.text, language, preferences.tabWidth)
                                onValueChange(tab.value.copy(text = formatted))
                            }
                        },
                        modifier = Modifier.size(36.dp).testTag("editor_format_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, contentDescription = "Format document", tint = tokens.subtleText, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onSave, modifier = Modifier.size(36.dp).testTag("editor_save_button")) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save file", tint = if (activeTab?.isDirty == true) accent else tokens.subtleText, modifier = Modifier.size(18.dp))
                    }
                    LiquidGlassPill(
                        onClick = {
                            when {
                                isWebLanguage -> onPreviewWeb()
                                isRunning -> onStop()
                                else -> onRun()
                            }
                        },
                        highlighted = true,
                        modifier = Modifier
                            .height(34.dp)
                            .padding(start = 2.dp)
                            .testTag("editor_run_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isWebLanguage -> Icons.Rounded.Public
                                    isRunning -> Icons.Rounded.Stop
                                    else -> Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (isWebLanguage) "Live Preview" else if (isRunning) "Stop" else "Run",
                                tint = if (!isWebLanguage && isRunning) syntax.errorUnderline else accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isWebLanguage) "Live" else if (isRunning) "Stop" else "Run",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (!isWebLanguage && isRunning) syntax.errorUnderline else accent
                            )
                        }
                    }
                }
            }
        }

        // Open Tabs Strip + Execution Capability Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, tab ->
                val selected = idx == activeTabIndex
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                        .border(0.75.dp, if (selected) accent.copy(alpha = 0.55f) else tokens.dividerColor, RoundedCornerShape(10.dp))
                        .clickable { onSelectTab(idx) }
                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                        .testTag("editor_tab_${tab.fileName}")
                ) {
                    if (tab.isDirty) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = tab.fileName,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) tokens.strongText else tokens.subtleText
                    )
                    if (tabs.size > 1) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close ${tab.fileName}",
                            tint = tokens.subtleText,
                            modifier = Modifier.size(15.dp).clickable { onCloseTab(idx) }
                        )
                    }
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tokens.surfaceGlass)
                    .clickable { onCreateNewFile() }
                    .testTag("editor_new_tab_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New file", tint = tokens.subtleText, modifier = Modifier.size(16.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (preferences.wordWrap) accent.copy(alpha = 0.18f) else tokens.surfaceGlass)
                    .clickable { onToggleWordWrap() }
            ) {
                Icon(Icons.Rounded.WrapText, contentDescription = "Toggle word wrap", tint = if (preferences.wordWrap) accent else tokens.subtleText, modifier = Modifier.size(16.dp))
            }
            // Explicit language execution capability badge
            Text(
                text = language.execution.badge,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.subtleText,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(tokens.surfaceGlass)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Live Emmet Preview Strip
        AnimatedVisibility(visible = emmetPreview != null) {
            emmetPreview?.let { preview ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .border(0.75.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable { applyEmmet(preview) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                        Text(
                            text = preview.expanded.lines().first().take(48),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = tokens.strongText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("Tap / Tab", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Find & Replace Bar
        AnimatedVisibility(visible = showFindBar && activeTab != null) {
            LiquidGlassSurface(
                cornerRadius = 12.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { findQuery = it },
                            placeholder = { Text("Find...", fontSize = 12.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = tokens.strongText),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            placeholder = { Text("Replace...", fontSize = 12.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = tokens.strongText),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val matchCount = remember(activeTab?.value?.text, findQuery, useRegex) {
                            if (activeTab == null || findQuery.isEmpty()) 0 else runCatching {
                                if (useRegex) Regex(findQuery).findAll(activeTab.value.text).count()
                                else activeTab.value.text.windowed(findQuery.length).count { it.equals(findQuery, ignoreCase = true) }
                            }.getOrDefault(0)
                        }
                        Text(if (findQuery.isEmpty()) "Type to search" else "$matchCount matches", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { useRegex = !useRegex }) { Text(if (useRegex) "Regex: ON" else "Regex: OFF", fontSize = 11.sp) }
                            TextButton(onClick = {
                                if (activeTab != null && findQuery.isNotEmpty()) {
                                    val replaced = runCatching {
                                        if (useRegex) Regex(findQuery).replace(activeTab.value.text, replaceQuery)
                                        else activeTab.value.text.replace(findQuery, replaceQuery, ignoreCase = true)
                                    }.getOrDefault(activeTab.value.text)
                                    onValueChange(activeTab.value.copy(text = replaced))
                                }
                            }) { Text("Replace All", fontSize = 11.sp) }
                            TextButton(onClick = { showGoToLineDialog = true }) { Text("Go to Line", fontSize = 11.sp) }
                        }
                    }
                }
            }
        }

        // Inline Live Diagnostics Bar
        AnimatedVisibility(visible = diagnostics.isNotEmpty()) {
            val first = diagnostics.firstOrNull()
            if (first != null && activeTab != null) {
                val diagColor = if (first.isError) syntax.errorUnderline else syntax.warningUnderline
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(diagColor.copy(alpha = 0.14f))
                        .border(0.75.dp, diagColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable { onValueChange(SmartEditorTransform.goToLine(activeTab.value, first.line)) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = "Diagnostic", tint = diagColor, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Ln ${first.line}: ${first.message} (${diagnostics.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = diagColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Active Debugger Panel
        AnimatedVisibility(visible = debugState.isDebugging) {
            DebuggerInlinePanel(
                debugState = debugState,
                onAction = onDebugAction,
                onStop = onStop,
                onAddWatch = onAddWatch,
                onRemoveWatch = onRemoveWatch,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        // Code Editor Viewport (Crisp unblurred editor text!)
        if (activeTab == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                Text("Select or create a file to begin coding.", color = tokens.subtleText)
            }
        } else {
            val verticalScroll = rememberScrollState()
            val horizontalScroll = rememberScrollState()
            val lines = remember(activeTab.value.text) { activeTab.value.text.split("\n") }
            val currentLineOneBased = remember(activeTab.value.text, activeTab.value.selection) {
                SmartEditorTransform.offsetToLineCol(activeTab.value.text, activeTab.value.selection.start).first + 1
            }
            val lineHeightSp = (preferences.editorFontSizeSp * 1.48f).sp
            val breakpointsForFile = remember(debugState.breakpoints, activeTab.filePath) {
                debugState.breakpoints.filter { it.filePath == activeTab.filePath || it.filePath == activeTab.fileName }.map { it.line }.toSet()
            }
            val errorLines = remember(diagnostics) { diagnostics.filter { it.isError }.map { it.line }.toSet() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(syntax.editorBackground)
                    .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(16.dp))
                    .pointerInput(preferences.editorFontSizeSp) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) {
                                val next = (preferences.editorFontSizeSp * zoom).coerceIn(10f, 26f)
                                if (kotlin.math.abs(next - preferences.editorFontSizeSp) > 0.4f) onUpdateFontSize(next)
                            }
                        }
                    }
            ) {
                Row(modifier = Modifier.fillMaxSize().verticalScroll(verticalScroll)) {
                    if (preferences.showLineNumbers) {
                        Column(
                            modifier = Modifier
                                .background(syntax.gutterBackground)
                                .padding(vertical = 10.dp, horizontal = 6.dp)
                                .widthIn(min = 42.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            for (lineNum in 1..lines.size.coerceAtLeast(1)) {
                                val hasBp = lineNum in breakpointsForFile
                                val isDebugLine = debugState.isPaused && debugState.currentLine == lineNum
                                val isErrorLine = lineNum in errorLines
                                val isCurrent = lineNum == currentLineOneBased
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier
                                        .clickable { if (language == LanguageId.PYTHON) onToggleBreakpoint(activeTab.filePath, lineNum) }
                                        .background(
                                            when {
                                                isDebugLine -> syntax.debugLineHighlight
                                                isCurrent -> syntax.activeLineBackground
                                                else -> Color.Transparent
                                            },
                                            RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 3.dp)
                                ) {
                                    if (hasBp) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(syntax.breakpointColor))
                                        Spacer(Modifier.width(3.dp))
                                    } else if (isErrorLine) {
                                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(syntax.errorUnderline))
                                        Spacer(Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = lineNum.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = (preferences.editorFontSizeSp - 1.5f).coerceAtLeast(9f).sp,
                                        lineHeight = lineHeightSp,
                                        color = when {
                                            isDebugLine -> Color(0xFFFBBF24)
                                            isCurrent -> syntax.activeLineNumber
                                            else -> syntax.lineNumber
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val textModifier = if (preferences.wordWrap) {
                        Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 10.dp)
                    } else {
                        Modifier.weight(1f).horizontalScroll(horizontalScroll).padding(horizontal = 10.dp, vertical = 10.dp)
                    }

                    BasicTextField(
                        value = activeTab.value,
                        onValueChange = { incoming ->
                            val prev = activeTab.value
                            val addedOneChar = incoming.text.length == prev.text.length + 1 && incoming.selection.start > 0
                            val typedChar = if (addedOneChar) incoming.text[incoming.selection.start - 1] else null
                            when {
                                typedChar == '\n' -> onValueChange(SmartEditorTransform.smartEnter(prev, preferences.tabWidth))
                                typedChar == '>' && language == LanguageId.HTML -> {
                                    val beforeCursor = incoming.text.substring(0, incoming.selection.start)
                                    val closeInfo = EmmetEngine.autoCloseHtmlTag(beforeCursor)
                                    if (closeInfo != null) {
                                        onValueChange(SmartEditorTransform.insertText(incoming, closeInfo.first, closeInfo.second))
                                    } else onValueChange(incoming)
                                }
                                else -> onValueChange(incoming)
                            }
                        },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = preferences.editorFontSizeSp.sp,
                            lineHeight = lineHeightSp,
                            color = syntax.plainText
                        ),
                        cursorBrush = SolidColor(syntax.cursorColor),
                        visualTransformation = visualTransformation,
                        modifier = textModifier.testTag("python_code_editor")
                    )
                }
            }

            if (language == LanguageId.PYTHON) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    listOf(
                        "print()" to ("print(\"\")" to 2),
                        "input()" to ("input(\"\")" to 2),
                        "if/else" to ("if :\n    \nelse:\n    " to 12),
                        "for" to ("for i in range():\n    " to 7),
                        "def" to ("def fn():\n    return " to 15),
                        "try/except" to ("try:\n    \nexcept Exception as e:\n    print(e)" to 28)
                    ).forEach { (label, pair) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.surfaceGlass)
                                .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(8.dp))
                                .clickable {
                                    onValueChange(SmartEditorTransform.insertText(activeTab.value, pair.first, pair.second))
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(label, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = accent)
                        }
                    }
                }
            }

            if (preferences.showCodingToolbar) {
                SmartCodingKeyboardToolbar(
                    language = language,
                    completions = completions,
                    emmetPreview = emmetPreview,
                    hapticEnabled = preferences.hapticFeedback,
                    canUndo = activeTab.undoStack.isNotEmpty(),
                    canRedo = activeTab.redoStack.isNotEmpty(),
                    onInsertPair = { open, close -> onValueChange(SmartEditorTransform.insertPairOrWrap(activeTab.value, open, close)) },
                    onInsertText = { ins, back -> onValueChange(SmartEditorTransform.insertText(activeTab.value, ins, back)) },
                    onApplyCompletion = { comp -> onValueChange(SmartEditorTransform.insertText(activeTab.value, comp.insertText, comp.cursorOffsetFromEnd)) },
                    onExpandEmmet = { applyEmmet(it) },
                    onOpenCssTools = { showCssTools = true },
                    onTab = { onValueChange(SmartEditorTransform.indent(activeTab.value, preferences.tabWidth)) },
                    onShiftTab = { onValueChange(SmartEditorTransform.dedent(activeTab.value, preferences.tabWidth)) },
                    onEnter = { onValueChange(SmartEditorTransform.smartEnter(activeTab.value, preferences.tabWidth)) },
                    onBackspace = { onValueChange(SmartEditorTransform.smartBackspace(activeTab.value)) },
                    onMoveLeft = { onValueChange(SmartEditorTransform.moveCursorHorizontal(activeTab.value, -1)) },
                    onMoveRight = { onValueChange(SmartEditorTransform.moveCursorHorizontal(activeTab.value, 1)) },
                    onMoveUp = { onValueChange(SmartEditorTransform.moveCursorVertical(activeTab.value, -1)) },
                    onMoveDown = { onValueChange(SmartEditorTransform.moveCursorVertical(activeTab.value, 1)) },
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onToggleComment = { onValueChange(SmartEditorTransform.toggleComment(activeTab.value)) },
                    onPrimaryExecute = { if (isWebLanguage) onPreviewWeb() else onRun() }
                )
            }
        }
    }

    if (showCssTools && activeTab != null) {
        CssVisualToolsDialog(
            onInsertCss = { css -> onValueChange(SmartEditorTransform.insertText(activeTab.value, css)) },
            onDismiss = { showCssTools = false }
        )
    }

    if (showOutlineDialog && activeTab != null) {
        AlertDialog(
            onDismissRequest = { showOutlineDialog = false },
            title = { Text("Outline — ${activeTab.fileName}") },
            text = {
                if (symbols.isEmpty()) Text("No symbols detected yet.")
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(symbols) { sym ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onValueChange(SmartEditorTransform.goToLine(activeTab.value, sym.line))
                                    showOutlineDialog = false
                                }
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(sym.signature, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp)
                            Text("Ln ${sym.line}", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showOutlineDialog = false }) { Text("Close") } }
        )
    }

    if (showGoToLineDialog && activeTab != null) {
        AlertDialog(
            onDismissRequest = { showGoToLineDialog = false },
            title = { Text("Go to Line") },
            text = {
                OutlinedTextField(
                    value = goToLineInput,
                    onValueChange = { goToLineInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Line number") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    goToLineInput.toIntOrNull()?.let { onValueChange(SmartEditorTransform.goToLine(activeTab.value, it)) }
                    goToLineInput = ""
                    showGoToLineDialog = false
                }) { Text("Jump") }
            },
            dismissButton = { TextButton(onClick = { showGoToLineDialog = false }) { Text("Cancel") } }
        )
    }
}

package com.example.feature.debugger

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassSurface
import com.example.core.runtime.DebugAction
import com.example.core.runtime.DebugSessionState

@Composable
fun DebuggerInlinePanel(
    debugState: DebugSessionState,
    onAction: (DebugAction) -> Unit,
    onStop: () -> Unit,
    onAddWatch: (String) -> Unit,
    onRemoveWatch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var watchInput by remember { mutableStateOf("") }
    val tabs = listOf("Locals", "Stack", "Watches", "Breakpoints")

    LiquidGlassSurface(
        cornerRadius = 14.dp,
        elevated = true,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("debugger_panel")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (debugState.isPaused) "Paused at ${debugState.currentFile}:${debugState.currentLine}"
                        else "Debugger Running",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (debugState.isPaused) Color(0xFFFBBF24) else accent
                    )
                    Text(
                        text = "Tap line numbers in gutter to toggle breakpoints",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.subtleText
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onAction(DebugAction.CONTINUE) },
                        enabled = debugState.isPaused,
                        modifier = Modifier.testTag("debug_continue")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Continue", tint = syntax.terminalSuccess, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { onAction(DebugAction.STEP_OVER) },
                        enabled = debugState.isPaused,
                        modifier = Modifier.testTag("debug_step_over")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Step over", tint = accent, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { onAction(DebugAction.STEP_INTO) },
                        enabled = debugState.isPaused,
                        modifier = Modifier.testTag("debug_step_into")
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Step into", tint = accent, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { onAction(DebugAction.STEP_OUT) },
                        enabled = debugState.isPaused,
                        modifier = Modifier.testTag("debug_step_out")
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Step out", tint = accent, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onStop, modifier = Modifier.testTag("debug_stop")) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop debug", tint = syntax.errorUnderline, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) accent else tokens.subtleText,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) accent.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            when (selectedTab) {
                0 -> {
                    val vars = if (debugState.locals.isNotEmpty()) debugState.locals else debugState.globals
                    if (vars.isEmpty()) {
                        Text("No variables in scope yet.", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 120.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(vars) { v ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${v.name}: ${v.typeName}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = accent)
                                    Text(v.valuePreview, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = tokens.strongText)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(modifier = Modifier.heightIn(max = 120.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(debugState.callStack) { frame ->
                            Text(
                                text = "${frame.functionName}()  ${frame.fileName}:${frame.line}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = tokens.strongText
                            )
                        }
                    }
                }
                2 -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = watchInput,
                            onValueChange = { watchInput = it },
                            placeholder = { Text("Add watch expr (e.g. len(items))", fontSize = 11.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = tokens.strongText),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (watchInput.isNotBlank()) {
                                onAddWatch(watchInput)
                                watchInput = ""
                            }
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add watch", tint = accent)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    debugState.watches.forEach { w ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${w.expression} = ${w.value}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = if (w.isError) syntax.errorUnderline else tokens.strongText
                            )
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove watch",
                                tint = tokens.subtleText,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onRemoveWatch(w.expression) }
                            )
                        }
                    }
                }
                3 -> {
                    if (debugState.breakpoints.isEmpty()) {
                        Text("No breakpoints set. Tap any line number in the editor gutter.", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                    } else {
                        debugState.breakpoints.forEach { bp ->
                            Text(
                                text = "● ${bp.filePath.substringAfterLast('/')} : line ${bp.line}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = syntax.breakpointColor
                            )
                        }
                    }
                }
            }
        }
    }
}

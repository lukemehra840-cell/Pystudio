package com.example.feature.commandpalette

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.glass.LiquidGlassSurface

data class PaletteCommand(
    val id: String,
    val title: String,
    val category: String,
    val shortcut: String = "",
    val icon: ImageVector,
    val action: () -> Unit
)

object CommandPaletteMatcher {
    fun fuzzyScore(query: String, text: String): Int {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 100
        val t = text.lowercase()
        if (t.contains(q)) return 200 - t.indexOf(q)
        var qi = 0
        var score = 0
        for (ch in t) {
            if (qi < q.length && ch == q[qi]) {
                score += 10
                qi++
            }
        }
        return if (qi == q.length) score else -1
    }
}

@Composable
fun CommandPaletteDialog(
    commands: List<PaletteCommand>,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    var query by remember { mutableStateOf("") }

    val matched = remember(commands, query) {
        commands
            .mapNotNull { cmd ->
                val score = CommandPaletteMatcher.fuzzyScore(query, "${cmd.category} ${cmd.title}")
                if (score >= 0) cmd to score else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LiquidGlassSurface(
            cornerRadius = 22.dp,
            elevated = true,
            shadowElevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 520.dp)
                .testTag("command_palette_dialog")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Command Palette", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close command palette", tint = tokens.subtleText)
                    }
                }

                Spacer(Modifier.height(6.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Type a command (e.g. Live Server, Browser, Theme)...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_palette_input")
                )

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = tokens.dividerColor)
                Spacer(Modifier.height(6.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (matched.isEmpty()) {
                        item {
                            Text(
                                "No matching commands.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        items(matched, key = { it.id }) { cmd ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onDismiss()
                                        cmd.action()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("cmd_${cmd.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(cmd.icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cmd.title, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
                                    Text(cmd.category, style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
                                }
                                if (cmd.shortcut.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(tokens.surfaceGlass)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            cmd.shortcut,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = tokens.subtleText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

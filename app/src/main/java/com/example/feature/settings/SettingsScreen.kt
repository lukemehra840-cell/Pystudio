package com.example.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.AccentPreset
import com.example.core.designsystem.IdeThemeMode
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.glass.LiquidGlassPill
import com.example.core.glass.LiquidGlassSurface
import com.example.core.storage.UserPreferences
import org.json.JSONObject

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSelectTheme: (IdeThemeMode) -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onGlassIntensityChange: (Float) -> Unit,
    onBlurStrengthChange: (Float) -> Unit,
    onReducedTransparencyChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    onEditorFontSizeChange: (Float) -> Unit,
    onTerminalFontSizeChange: (Float) -> Unit,
    onTabWidthChange: (Int) -> Unit,
    onWordWrapChange: (Boolean) -> Unit,
    onLineNumbersChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onCodingToolbarChange: (Boolean) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current

    var searchQuery by remember { mutableStateOf("") }
    var showJsonView by remember { mutableStateOf(false) }
    var jsonDraft by remember { mutableStateOf("") }
    var jsonStatus by remember { mutableStateOf<String?>(null) }

    fun buildSettingsJson(p: UserPreferences): String = JSONObject().apply {
        put("workbench.colorTheme", p.themeMode.name)
        put("workbench.accentPreset", p.accentPreset.name)
        put("liquidGlass.intensity", p.glassIntensity.toDouble())
        put("liquidGlass.blurStrength", p.blurStrength.toDouble())
        put("liquidGlass.reducedTransparency", p.reducedTransparency)
        put("liquidGlass.reducedMotion", p.reducedMotion)
        put("liquidGlass.highContrast", p.highContrast)
        put("editor.fontSize", p.editorFontSizeSp.toDouble())
        put("terminal.fontSize", p.terminalFontSizeSp.toDouble())
        put("editor.tabSize", p.tabWidth)
        put("editor.wordWrap", p.wordWrap)
        put("editor.lineNumbers", p.showLineNumbers)
        put("editor.smartKeyboard", p.showCodingToolbar)
        put("files.autoSave", p.autoSave)
        put("haptics.enabled", p.hapticFeedback)
    }.toString(2)

    LaunchedEffect(preferences, showJsonView) {
        if (showJsonView) {
            jsonDraft = buildSettingsJson(preferences)
            jsonStatus = null
        }
    }

    fun matches(vararg keywords: String): Boolean {
        if (searchQuery.isBlank()) return true
        return keywords.any { it.contains(searchQuery.trim(), ignoreCase = true) }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("settings_list")
        ) {
            item {
                LiquidGlassSurface(cornerRadius = 16.dp, elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Appearance & IDE Settings", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            Text("Searchable settings & settings.json", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                        LiquidGlassPill(
                            onClick = { showJsonView = !showJsonView },
                            highlighted = showJsonView,
                            modifier = Modifier.height(34.dp).testTag("settings_json_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.DataObject, contentDescription = "Toggle settings.json", tint = accent, modifier = Modifier.size(15.dp))
                                Text(if (showJsonView) "UI View" else "JSON", fontSize = 11.sp, color = tokens.strongText)
                            }
                        }
                    }
                }
            }

            if (showJsonView) {
                item {
                    LiquidGlassSurface(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("settings.json", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                            OutlinedTextField(
                                value = jsonDraft,
                                onValueChange = { jsonDraft = it },
                                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.5.sp, color = tokens.strongText),
                                minLines = 12,
                                maxLines = 22,
                                modifier = Modifier.fillMaxWidth().testTag("settings_json_editor")
                            )
                            jsonStatus?.let { msg ->
                                Text(
                                    msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (msg.startsWith("Applied")) Color(0xFF10B981) else Color(0xFFEF4444)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        try {
                                            val obj = JSONObject(jsonDraft)
                                            obj.optString("workbench.colorTheme").takeIf { it.isNotBlank() }?.let { name ->
                                                IdeThemeMode.entries.firstOrNull { it.name.equals(name, true) }?.let(onSelectTheme)
                                            }
                                            obj.optString("workbench.accentPreset").takeIf { it.isNotBlank() }?.let { name ->
                                                AccentPreset.entries.firstOrNull { it.name.equals(name, true) }?.let(onSelectAccent)
                                            }
                                            if (obj.has("liquidGlass.intensity")) onGlassIntensityChange(obj.getDouble("liquidGlass.intensity").toFloat().coerceIn(0.35f, 1f))
                                            if (obj.has("liquidGlass.blurStrength")) onBlurStrengthChange(obj.getDouble("liquidGlass.blurStrength").toFloat().coerceIn(0f, 36f))
                                            if (obj.has("liquidGlass.reducedTransparency")) onReducedTransparencyChange(obj.getBoolean("liquidGlass.reducedTransparency"))
                                            if (obj.has("liquidGlass.reducedMotion")) onReducedMotionChange(obj.getBoolean("liquidGlass.reducedMotion"))
                                            if (obj.has("liquidGlass.highContrast")) onHighContrastChange(obj.getBoolean("liquidGlass.highContrast"))
                                            if (obj.has("editor.fontSize")) onEditorFontSizeChange(obj.getDouble("editor.fontSize").toFloat().coerceIn(10f, 24f))
                                            if (obj.has("terminal.fontSize")) onTerminalFontSizeChange(obj.getDouble("terminal.fontSize").toFloat().coerceIn(10f, 20f))
                                            if (obj.has("editor.tabSize")) onTabWidthChange(obj.getInt("editor.tabSize").coerceIn(2, 8))
                                            if (obj.has("editor.wordWrap")) onWordWrapChange(obj.getBoolean("editor.wordWrap"))
                                            if (obj.has("editor.lineNumbers")) onLineNumbersChange(obj.getBoolean("editor.lineNumbers"))
                                            if (obj.has("editor.smartKeyboard")) onCodingToolbarChange(obj.getBoolean("editor.smartKeyboard"))
                                            if (obj.has("files.autoSave")) onAutoSaveChange(obj.getBoolean("files.autoSave"))
                                            if (obj.has("haptics.enabled")) onHapticChange(obj.getBoolean("haptics.enabled"))
                                            jsonStatus = "Applied settings.json successfully."
                                        } catch (e: Exception) {
                                            jsonStatus = "Invalid JSON: ${e.message}"
                                        }
                                    },
                                    modifier = Modifier.testTag("settings_json_apply_btn")
                                ) {
                                    Text("Apply JSON")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val defaults = UserPreferences()
                                        onSelectTheme(defaults.themeMode)
                                        onSelectAccent(defaults.accentPreset)
                                        onGlassIntensityChange(defaults.glassIntensity)
                                        onBlurStrengthChange(defaults.blurStrength)
                                        onReducedTransparencyChange(defaults.reducedTransparency)
                                        onReducedMotionChange(defaults.reducedMotion)
                                        onHighContrastChange(defaults.highContrast)
                                        onEditorFontSizeChange(defaults.editorFontSizeSp)
                                        onTerminalFontSizeChange(defaults.terminalFontSizeSp)
                                        onTabWidthChange(defaults.tabWidth)
                                        onWordWrapChange(defaults.wordWrap)
                                        onLineNumbersChange(defaults.showLineNumbers)
                                        onCodingToolbarChange(defaults.showCodingToolbar)
                                        onAutoSaveChange(defaults.autoSave)
                                        onHapticChange(defaults.hapticFeedback)
                                        jsonStatus = "Applied default configuration."
                                    }
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Reset Defaults")
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search settings (e.g. font, blur, theme, wrap)...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_search_input")
                    )
                }

                // Themes Selector
                if (matches("theme", "accent", "color", "dark", "light", "amoled", "monokai", "dracula", "nord")) {
                    item {
                        LiquidGlassSurface(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("IDE Theme", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IdeThemeMode.entries.forEach { mode ->
                                        val selected = mode == preferences.themeMode
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (selected) accent.copy(alpha = 0.2f) else tokens.surfaceGlass)
                                                .border(1.dp, if (selected) accent else tokens.dividerColor, RoundedCornerShape(12.dp))
                                                .clickable { onSelectTheme(mode) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                .testTag("theme_${mode.name}")
                                        ) {
                                            Text(mode.displayName, style = MaterialTheme.typography.labelLarge, color = if (selected) accent else tokens.strongText)
                                        }
                                    }
                                }

                                Text("Accent Color", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AccentPreset.entries.forEach { preset ->
                                        val selected = preset == preferences.accentPreset
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(preset.color)
                                                .border(if (selected) 2.5.dp else 1.dp, if (selected) tokens.strongText else tokens.dividerColor, CircleShape)
                                                .clickable { onSelectAccent(preset) }
                                                .testTag("accent_${preset.name}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Liquid Glass Optics
                if (matches("glass", "blur", "transparency", "motion", "contrast", "optics")) {
                    item {
                        LiquidGlassSurface(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Liquid Glass Optics", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                SliderRow("Glass Intensity", "${(preferences.glassIntensity * 100).toInt()}%", preferences.glassIntensity, 0.35f..1f, onGlassIntensityChange)
                                SliderRow("Backdrop Blur", "${preferences.blurStrength.toInt()} dp", preferences.blurStrength, 0f..36f, onBlurStrengthChange)
                                ToggleRow("Reduced Transparency", "Use opaque readable fallbacks", preferences.reducedTransparency, onReducedTransparencyChange)
                                ToggleRow("Reduced Motion", "Minimize spring & morphing physics", preferences.reducedMotion, onReducedMotionChange)
                                ToggleRow("High Contrast Borders", "Crisper glass edges for readability", preferences.highContrast, onHighContrastChange)
                            }
                        }
                    }
                }

                // Editor & Terminal Preferences
                if (matches("editor", "terminal", "font", "tab", "indent", "wrap", "line", "keyboard", "save", "haptic")) {
                    item {
                        LiquidGlassSurface(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Editor & Terminal", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                SliderRow("Editor Font Size", "${preferences.editorFontSizeSp.toInt()} sp", preferences.editorFontSizeSp, 10f..24f, onEditorFontSizeChange)
                                SliderRow("Terminal Font Size", "${preferences.terminalFontSizeSp.toInt()} sp", preferences.terminalFontSizeSp, 10f..20f, onTerminalFontSizeChange)
                                SliderRow("Indent Tab Width", "${preferences.tabWidth} spaces", preferences.tabWidth.toFloat(), 2f..8f) { onTabWidthChange(it.toInt()) }
                                ToggleRow("Smart Coding Keyboard 2.0", "Language-aware symbols, Emmet & CSS Studio bar", preferences.showCodingToolbar, onCodingToolbarChange)
                                ToggleRow("Line Numbers & Gutter", "Show line numbers & breakpoint tap gutter", preferences.showLineNumbers, onLineNumbersChange)
                                ToggleRow("Word Wrap", "Wrap long lines inside editor viewport", preferences.wordWrap, onWordWrapChange)
                                ToggleRow("Auto-Save Files", "Automatically persist edits & trigger Live Reload", preferences.autoSave, onAutoSaveChange)
                                ToggleRow("Haptic Feedback", "Subtle tactile tick on glass lens & keys", preferences.hapticFeedback, onHapticChange)
                            }
                        }
                    }
                }

                // Runtime Information
                if (matches("runtime", "engine", "python", "server", "privacy", "offline")) {
                    item {
                        LiquidGlassSurface(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Runtime Architecture", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                Text("Python: Embedded Offline Python 3.12 Runtime & Debugger", style = MaterialTheme.typography.bodySmall, color = tokens.strongText)
                                Text("Web: Embedded Kotlin HTTP/1.1 + SSE Live Reload Server + Sandboxed Preview", style = MaterialTheme.typography.bodySmall, color = tokens.strongText)
                                Text("Privacy: 100% offline-first workspace, loopback-only default server, zero account required.", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

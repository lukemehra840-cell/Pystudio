package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Security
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.AccentPreset
import com.example.core.designsystem.IdeThemeMode
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.glass.LiquidGlassCard
import com.example.core.glass.LiquidGlassPill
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
    onTtsNarrationChange: (Boolean) -> Unit = {},
    onAiConsentChange: (Boolean) -> Unit = {},
    onBrowserSearchEngineChange: (String) -> Unit = {},
    onExecutionTimeoutChange: (Int) -> Unit = {},
    onOpenPermissions: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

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
        put("academy.ttsNarration", p.ttsNarrationEnabled)
        put("ai.assistantConsented", p.aiAssistantConsented)
        put("browser.searchEngine", p.browserSearchEngine)
        put("runtime.timeoutSeconds", p.executionTimeoutSec)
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("settings_list")
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Settings", style = MaterialTheme.typography.titleMedium, color = tokens.strongText, fontWeight = FontWeight.Bold)
                        Text("Appearance, Editor, Runtime, Learning & Cloud", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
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
                            Text(if (showJsonView) "UI" else "JSON", fontSize = 11.sp, color = tokens.strongText)
                        }
                    }
                }
            }

            if (showJsonView) {
                item {
                    LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    color = if (msg.startsWith("Applied")) Color(0xFF30D158) else Color(0xFFFF453A)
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
                                            if (obj.has("academy.ttsNarration")) onTtsNarrationChange(obj.getBoolean("academy.ttsNarration"))
                                            if (obj.has("ai.assistantConsented")) onAiConsentChange(obj.getBoolean("ai.assistantConsented"))
                                            if (obj.has("browser.searchEngine")) onBrowserSearchEngineChange(obj.getString("browser.searchEngine"))
                                            if (obj.has("runtime.timeoutSeconds")) onExecutionTimeoutChange(obj.getInt("runtime.timeoutSeconds").coerceIn(5, 120))
                                            jsonStatus = "Applied settings.json successfully."
                                        } catch (e: Exception) {
                                            jsonStatus = "Invalid JSON: ${e.message}"
                                        }
                                    },
                                    modifier = Modifier.testTag("settings_json_apply_btn")
                                ) { Text("Apply JSON") }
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
                                        onTtsNarrationChange(defaults.ttsNarrationEnabled)
                                        onBrowserSearchEngineChange(defaults.browserSearchEngine)
                                        onExecutionTimeoutChange(defaults.executionTimeoutSec)
                                        jsonStatus = "Applied default configuration."
                                    }
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Reset")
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
                        placeholder = { Text("Search settings (theme, font, AI, browser, permissions)...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_search_input")
                    )
                }

                // Appearance
                if (matches("theme", "accent", "color", "dark", "light", "amoled", "monokai", "dracula", "nord")) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IdeThemeMode.entries.forEach { mode ->
                                        val selected = mode == preferences.themeMode
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (selected) accent.copy(alpha = 0.16f) else tokens.canvasBackground)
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

                // Liquid Glass & Accessibility
                if (matches("glass", "blur", "transparency", "motion", "contrast", "accessibility")) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Liquid Glass & Accessibility", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                SliderRow("Glass Intensity", "${(preferences.glassIntensity * 100).toInt()}%", preferences.glassIntensity, 0.35f..1f, onGlassIntensityChange)
                                SliderRow("Backdrop Blur", "${preferences.blurStrength.toInt()} dp", preferences.blurStrength, 0f..36f, onBlurStrengthChange)
                                ToggleRow("Reduced Transparency", "Opaque solid surfaces for high legibility", preferences.reducedTransparency, onReducedTransparencyChange)
                                ToggleRow("Reduced Motion", "Minimize spring & lens animation", preferences.reducedMotion, onReducedMotionChange)
                                ToggleRow("High Contrast Borders", "Crisper neutral outlines", preferences.highContrast, onHighContrastChange)
                            }
                        }
                    }
                }

                // Editor & Runtime
                if (matches("editor", "terminal", "font", "tab", "wrap", "line", "keyboard", "save", "timeout", "runtime")) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Editor & Runtime", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                SliderRow("Editor Font Size", "${preferences.editorFontSizeSp.toInt()} sp", preferences.editorFontSizeSp, 10f..24f, onEditorFontSizeChange)
                                SliderRow("Terminal Font Size", "${preferences.terminalFontSizeSp.toInt()} sp", preferences.terminalFontSizeSp, 10f..20f, onTerminalFontSizeChange)
                                SliderRow("Indent Width", "${preferences.tabWidth} spaces", preferences.tabWidth.toFloat(), 2f..8f) { onTabWidthChange(it.toInt()) }
                                SliderRow("Execution Timeout", "${preferences.executionTimeoutSec}s", preferences.executionTimeoutSec.toFloat(), 5f..120f) { onExecutionTimeoutChange(it.toInt()) }
                                ToggleRow("Smart Coding Keyboard", "Language-aware symbols & Emmet bar", preferences.showCodingToolbar, onCodingToolbarChange)
                                ToggleRow("Line Numbers", "Show line gutter & breakpoint markers", preferences.showLineNumbers, onLineNumbersChange)
                                ToggleRow("Word Wrap", "Wrap long lines inside viewport", preferences.wordWrap, onWordWrapChange)
                                ToggleRow("Auto-Save Files", "Persist edits & trigger Live Reload", preferences.autoSave, onAutoSaveChange)
                                ToggleRow("Haptic Feedback", "Subtle tactile tick on keys & nav lens", preferences.hapticFeedback, onHapticChange)
                            }
                        }
                    }
                }

                // Learning, Browser & Optional AI
                if (matches("learn", "tts", "voice", "ai", "browser", "search", "cloud", "permissions", "privacy")) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Learning, Browser & Privacy", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                ToggleRow("Voice Narration (Android TTS)", "Read Coding Academy concepts aloud", preferences.ttsNarrationEnabled, onTtsNarrationChange)
                                ToggleRow("Optional AI Tutor Consent", "Allow sending snippets to Firebase AI Logic when requested", preferences.aiAssistantConsented, onAiConsentChange)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Browser Search Engine", style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("DuckDuckGo", "Google").forEach { engineName ->
                                            val sel = preferences.browserSearchEngine == engineName
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) accent.copy(alpha = 0.16f) else tokens.canvasBackground)
                                                    .border(0.75.dp, if (sel) accent else tokens.dividerColor, RoundedCornerShape(8.dp))
                                                    .clickable { onBrowserSearchEngineChange(engineName) }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(engineName, fontSize = 11.sp, color = if (sel) accent else tokens.subtleText)
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenPermissions,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_open_permissions_btn")
                                ) {
                                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("  Manage App Permissions & Privacy")
                                }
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

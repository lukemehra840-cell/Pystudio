package com.example.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.designsystem.AccentPreset
import com.example.core.designsystem.GlassVisualSettings
import com.example.core.designsystem.IdeThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pyStudioDataStore: DataStore<Preferences> by preferencesDataStore(name = "pystudio_settings")

data class UserPreferences(
    val themeMode: IdeThemeMode = IdeThemeMode.LIQUID_GLASS_DARK,
    val accentPreset: AccentPreset = AccentPreset.ICE_BLUE,
    val glassIntensity: Float = 0.72f,
    val blurStrength: Float = 22f,
    val reducedTransparency: Boolean = false,
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false,
    val editorFontSizeSp: Float = 14f,
    val terminalFontSizeSp: Float = 13f,
    val tabWidth: Int = 4,
    val wordWrap: Boolean = false,
    val showLineNumbers: Boolean = true,
    val hapticFeedback: Boolean = true,
    val showCodingToolbar: Boolean = true,
    val autoSave: Boolean = true
) {
    fun toGlassSettings(): GlassVisualSettings = GlassVisualSettings(
        glassIntensity = glassIntensity,
        blurStrength = blurStrength,
        reducedTransparency = reducedTransparency,
        reducedMotion = reducedMotion,
        highContrast = highContrast
    )
}

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val BLUR_STRENGTH = floatPreferencesKey("blur_strength")
        val REDUCED_TRANSPARENCY = booleanPreferencesKey("reduced_transparency")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val EDITOR_FONT_SIZE = floatPreferencesKey("editor_font_size")
        val TERMINAL_FONT_SIZE = floatPreferencesKey("terminal_font_size")
        val TAB_WIDTH = intPreferencesKey("tab_width")
        val WORD_WRAP = booleanPreferencesKey("word_wrap")
        val SHOW_LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SHOW_CODING_TOOLBAR = booleanPreferencesKey("show_coding_toolbar")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
    }

    val preferences: Flow<UserPreferences> = context.pyStudioDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { IdeThemeMode.valueOf(it) }.getOrNull() }
                ?: IdeThemeMode.LIQUID_GLASS_DARK,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: AccentPreset.ICE_BLUE,
            glassIntensity = prefs[Keys.GLASS_INTENSITY] ?: 0.72f,
            blurStrength = prefs[Keys.BLUR_STRENGTH] ?: 22f,
            reducedTransparency = prefs[Keys.REDUCED_TRANSPARENCY] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            editorFontSizeSp = prefs[Keys.EDITOR_FONT_SIZE] ?: 14f,
            terminalFontSizeSp = prefs[Keys.TERMINAL_FONT_SIZE] ?: 13f,
            tabWidth = prefs[Keys.TAB_WIDTH] ?: 4,
            wordWrap = prefs[Keys.WORD_WRAP] ?: false,
            showLineNumbers = prefs[Keys.SHOW_LINE_NUMBERS] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            showCodingToolbar = prefs[Keys.SHOW_CODING_TOOLBAR] ?: true,
            autoSave = prefs[Keys.AUTO_SAVE] ?: true
        )
    }

    suspend fun setThemeMode(mode: IdeThemeMode) = context.pyStudioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAccentPreset(preset: AccentPreset) = context.pyStudioDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    suspend fun setGlassIntensity(v: Float) = context.pyStudioDataStore.edit { it[Keys.GLASS_INTENSITY] = v.coerceIn(0.3f, 1f) }
    suspend fun setBlurStrength(v: Float) = context.pyStudioDataStore.edit { it[Keys.BLUR_STRENGTH] = v.coerceIn(0f, 36f) }
    suspend fun setReducedTransparency(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.REDUCED_TRANSPARENCY] = v }
    suspend fun setReducedMotion(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.REDUCED_MOTION] = v }
    suspend fun setHighContrast(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.HIGH_CONTRAST] = v }
    suspend fun setEditorFontSize(v: Float) = context.pyStudioDataStore.edit { it[Keys.EDITOR_FONT_SIZE] = v.coerceIn(10f, 26f) }
    suspend fun setTerminalFontSize(v: Float) = context.pyStudioDataStore.edit { it[Keys.TERMINAL_FONT_SIZE] = v.coerceIn(10f, 22f) }
    suspend fun setTabWidth(v: Int) = context.pyStudioDataStore.edit { it[Keys.TAB_WIDTH] = v.coerceIn(2, 8) }
    suspend fun setWordWrap(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.WORD_WRAP] = v }
    suspend fun setShowLineNumbers(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.SHOW_LINE_NUMBERS] = v }
    suspend fun setHapticFeedback(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = v }
    suspend fun setShowCodingToolbar(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.SHOW_CODING_TOOLBAR] = v }
    suspend fun setAutoSave(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.AUTO_SAVE] = v }
}

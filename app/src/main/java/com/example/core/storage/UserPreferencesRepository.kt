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
    val themeMode: IdeThemeMode = IdeThemeMode.AMOLED_BLACK,
    val accentPreset: AccentPreset = AccentPreset.SAPPHIRE,
    val glassIntensity: Float = 0.68f,
    val blurStrength: Float = 20f,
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
    val autoSave: Boolean = true,
    // Phase 6 preferences
    val onboardingCompleted: Boolean = false,
    val onboardingMode: String = "INDEPENDENT", // CLASSROOM, INDEPENDENT, OFFLINE
    val explanationLanguage: String = "English", // English, Hindi, Hinglish
    val academicTrack: String = "CLASS_XI", // CLASS_XI, CLASS_XII, INDEPENDENT
    val dailyGoalXp: Int = 50,
    val ttsNarrationEnabled: Boolean = false,
    val aiAssistantConsented: Boolean = false,
    val browserSearchEngine: String = "DuckDuckGo",
    val executionTimeoutSec: Int = 15,
    // Phase 7 preferences
    val userRole: String = "STUDENT", // STUDENT, INDEPENDENT, TEACHER
    val priorKnowledge: String = "BEGINNER", // BEGINNER, BASICS, INTERMEDIATE
    val dailyGoalMinutes: Int = 20,
    val dynamicColorEnabled: Boolean = false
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
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ONBOARDING_MODE = stringPreferencesKey("onboarding_mode")
        val EXPLANATION_LANGUAGE = stringPreferencesKey("explanation_language")
        val ACADEMIC_TRACK = stringPreferencesKey("academic_track")
        val DAILY_GOAL_XP = intPreferencesKey("daily_goal_xp")
        val TTS_NARRATION = booleanPreferencesKey("tts_narration_enabled")
        val AI_CONSENTED = booleanPreferencesKey("ai_assistant_consented")
        val SEARCH_ENGINE = stringPreferencesKey("browser_search_engine")
        val EXEC_TIMEOUT_SEC = intPreferencesKey("execution_timeout_sec")
        val USER_ROLE = stringPreferencesKey("user_role")
        val PRIOR_KNOWLEDGE = stringPreferencesKey("prior_knowledge")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
    }

    val preferences: Flow<UserPreferences> = context.pyStudioDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { IdeThemeMode.valueOf(it) }.getOrNull() }
                ?: IdeThemeMode.AMOLED_BLACK,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: AccentPreset.SAPPHIRE,
            glassIntensity = prefs[Keys.GLASS_INTENSITY] ?: 0.68f,
            blurStrength = prefs[Keys.BLUR_STRENGTH] ?: 20f,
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
            autoSave = prefs[Keys.AUTO_SAVE] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            onboardingMode = prefs[Keys.ONBOARDING_MODE] ?: "INDEPENDENT",
            explanationLanguage = prefs[Keys.EXPLANATION_LANGUAGE] ?: "English",
            academicTrack = prefs[Keys.ACADEMIC_TRACK] ?: "CLASS_XI",
            dailyGoalXp = prefs[Keys.DAILY_GOAL_XP] ?: 50,
            ttsNarrationEnabled = prefs[Keys.TTS_NARRATION] ?: false,
            aiAssistantConsented = prefs[Keys.AI_CONSENTED] ?: false,
            browserSearchEngine = prefs[Keys.SEARCH_ENGINE] ?: "DuckDuckGo",
            executionTimeoutSec = prefs[Keys.EXEC_TIMEOUT_SEC] ?: 15,
            userRole = prefs[Keys.USER_ROLE] ?: "STUDENT",
            priorKnowledge = prefs[Keys.PRIOR_KNOWLEDGE] ?: "BEGINNER",
            dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 20,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false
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
    suspend fun completeOnboarding(
        mode: String,
        language: String,
        track: String,
        role: String = "STUDENT",
        priorKnowledge: String = "BEGINNER",
        dailyGoalMinutes: Int = 20
    ) = context.pyStudioDataStore.edit {
        it[Keys.ONBOARDING_COMPLETED] = true
        it[Keys.ONBOARDING_MODE] = mode
        it[Keys.EXPLANATION_LANGUAGE] = language
        it[Keys.ACADEMIC_TRACK] = track
        it[Keys.USER_ROLE] = role
        it[Keys.PRIOR_KNOWLEDGE] = priorKnowledge
        it[Keys.DAILY_GOAL_MINUTES] = dailyGoalMinutes.coerceIn(5, 120)
        it[Keys.DAILY_GOAL_XP] = (dailyGoalMinutes * 3).coerceIn(20, 300)
    }
    suspend fun setDynamicColorEnabled(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.DYNAMIC_COLOR] = v }
    suspend fun setExplanationLanguage(lang: String) = context.pyStudioDataStore.edit { it[Keys.EXPLANATION_LANGUAGE] = lang }
    suspend fun setAcademicTrack(track: String) = context.pyStudioDataStore.edit { it[Keys.ACADEMIC_TRACK] = track }
    suspend fun setDailyGoalXp(xp: Int) = context.pyStudioDataStore.edit { it[Keys.DAILY_GOAL_XP] = xp.coerceIn(20, 300) }
    suspend fun setTtsNarration(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.TTS_NARRATION] = v }
    suspend fun setAiConsent(v: Boolean) = context.pyStudioDataStore.edit { it[Keys.AI_CONSENTED] = v }
    suspend fun setBrowserSearchEngine(engine: String) = context.pyStudioDataStore.edit { it[Keys.SEARCH_ENGINE] = engine }
    suspend fun setExecutionTimeoutSec(sec: Int) = context.pyStudioDataStore.edit { it[Keys.EXEC_TIMEOUT_SEC] = sec.coerceIn(5, 60) }
}

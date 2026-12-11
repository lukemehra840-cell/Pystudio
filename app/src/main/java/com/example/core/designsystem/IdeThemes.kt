package com.example.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class IdeThemeMode(val displayName: String, val isDark: Boolean) {
    LIQUID_GLASS_DARK("Liquid Glass Dark", true),
    LIQUID_GLASS_LIGHT("Liquid Glass Light", false),
    AMOLED_BLACK("AMOLED Black", true),
    VSCODE_DARK("VS Code Dark", true),
    MONOKAI("Monokai Pro", true),
    DRACULA("Dracula", true),
    NORD("Nord Frost", true)
}

enum class AccentPreset(val displayName: String, val color: Color) {
    ICE_BLUE("Arctic Blue", Color(0xFF5AC8FA)),
    SAPPHIRE("Sapphire", Color(0xFF4F8CFF)),
    EMERALD("Python Emerald", Color(0xFF34D399)),
    AMBER("Warm Amber", Color(0xFFFBBF24)),
    CORAL("Titanium Rose", Color(0xFFFB7185)),
    SILVER("Liquid Silver", Color(0xFFD1D9E6))
}

@Immutable
data class SyntaxColors(
    val editorBackground: Color,
    val gutterBackground: Color,
    val activeLineBackground: Color,
    val lineNumber: Color,
    val activeLineNumber: Color,
    val plainText: Color,
    val keyword: Color,
    val builtin: Color,
    val string: Color,
    val number: Color,
    val comment: Color,
    val functionName: Color,
    val className: Color,
    val decorator: Color,
    val operator: Color,
    val punctuation: Color,
    val errorUnderline: Color,
    val warningUnderline: Color,
    val breakpointColor: Color,
    val debugLineHighlight: Color,
    val selectionBackground: Color,
    val cursorColor: Color,
    val terminalSuccess: Color,
    val terminalError: Color,
    val terminalPrompt: Color,
    val terminalInfo: Color
)

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val canvasBackground: Color,
    val surfaceGlass: Color,
    val surfaceGlassElevated: Color,
    val surfaceDrawer: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val specularHighlight: Color,
    val lensTint: Color,
    val lensEdgeGlow: Color,
    val scrimColor: Color,
    val dividerColor: Color,
    val subtleText: Color,
    val strongText: Color
)

@Immutable
data class GlassVisualSettings(
    val glassIntensity: Float = 0.72f,
    val blurStrength: Float = 22f,
    val reducedTransparency: Boolean = false,
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false
)

fun syntaxColorsFor(mode: IdeThemeMode): SyntaxColors = when (mode) {
    IdeThemeMode.LIQUID_GLASS_DARK -> SyntaxColors(
        editorBackground = Color(0xFF0A0E17),
        gutterBackground = Color(0xFF080B13),
        activeLineBackground = Color(0x1A60A5FA),
        lineNumber = Color(0xFF56637A),
        activeLineNumber = Color(0xFFD8E4F8),
        plainText = Color(0xFFE6EDF7),
        keyword = Color(0xFF7DD3FC),
        builtin = Color(0xFF93C5FD),
        string = Color(0xFF86EFAC),
        number = Color(0xFFFCD34D),
        comment = Color(0xFF64748B),
        functionName = Color(0xFF60A5FA),
        className = Color(0xFFFDE68A),
        decorator = Color(0xFFC4B5FD),
        operator = Color(0xFF94A3B8),
        punctuation = Color(0xFFCBD5E1),
        errorUnderline = Color(0xFFF87171),
        warningUnderline = Color(0xFFFBBF24),
        breakpointColor = Color(0xFFEF4444),
        debugLineHighlight = Color(0x33FBBF24),
        selectionBackground = Color(0x4438BDF8),
        cursorColor = Color(0xFF5AC8FA),
        terminalSuccess = Color(0xFF4ADE80),
        terminalError = Color(0xFFF87171),
        terminalPrompt = Color(0xFF5AC8FA),
        terminalInfo = Color(0xFF94A3B8)
    )
    IdeThemeMode.LIQUID_GLASS_LIGHT -> SyntaxColors(
        editorBackground = Color(0xFFF8FAFD),
        gutterBackground = Color(0xFFF1F5FA),
        activeLineBackground = Color(0x142563EB),
        lineNumber = Color(0xFF94A3B8),
        activeLineNumber = Color(0xFF1E293B),
        plainText = Color(0xFF0F172A),
        keyword = Color(0xFF0369A1),
        builtin = Color(0xFF2563EB),
        string = Color(0xFF15803D),
        number = Color(0xFFB45309),
        comment = Color(0xFF64748B),
        functionName = Color(0xFF1D4ED8),
        className = Color(0xFF9A3412),
        decorator = Color(0xFF6D28D9),
        operator = Color(0xFF475569),
        punctuation = Color(0xFF334155),
        errorUnderline = Color(0xFFDC2626),
        warningUnderline = Color(0xFFD97706),
        breakpointColor = Color(0xFFDC2626),
        debugLineHighlight = Color(0x33F59E0B),
        selectionBackground = Color(0x332563EB),
        cursorColor = Color(0xFF0284C7),
        terminalSuccess = Color(0xFF15803D),
        terminalError = Color(0xFFDC2626),
        terminalPrompt = Color(0xFF0284C7),
        terminalInfo = Color(0xFF64748B)
    )
    IdeThemeMode.AMOLED_BLACK -> SyntaxColors(
        editorBackground = Color(0xFF000000),
        gutterBackground = Color(0xFF040404),
        activeLineBackground = Color(0x1FFFFFFF),
        lineNumber = Color(0xFF52525B),
        activeLineNumber = Color(0xFFFAFAFA),
        plainText = Color(0xFFF4F4F5),
        keyword = Color(0xFF7DD3FC),
        builtin = Color(0xFFA5B4FC),
        string = Color(0xFF6EE7B7),
        number = Color(0xFFFDE047),
        comment = Color(0xFF71717A),
        functionName = Color(0xFF38BDF8),
        className = Color(0xFFFDBA74),
        decorator = Color(0xFFD8B4FE),
        operator = Color(0xFFA1A1AA),
        punctuation = Color(0xFFD4D4D8),
        errorUnderline = Color(0xFFFB7185),
        warningUnderline = Color(0xFFFBBF24),
        breakpointColor = Color(0xFFEF4444),
        debugLineHighlight = Color(0x33FBBF24),
        selectionBackground = Color(0x4438BDF8),
        cursorColor = Color(0xFFFFFFFF),
        terminalSuccess = Color(0xFF4ADE80),
        terminalError = Color(0xFFFB7185),
        terminalPrompt = Color(0xFF38BDF8),
        terminalInfo = Color(0xFFA1A1AA)
    )
    IdeThemeMode.VSCODE_DARK -> SyntaxColors(
        editorBackground = Color(0xFF1E1E1E),
        gutterBackground = Color(0xFF1A1A1A),
        activeLineBackground = Color(0xFF282828),
        lineNumber = Color(0xFF858585),
        activeLineNumber = Color(0xFFC6C6C6),
        plainText = Color(0xFFD4D4D4),
        keyword = Color(0xFF569CD6),
        builtin = Color(0xFF4EC9B0),
        string = Color(0xFFCE9178),
        number = Color(0xFFB5CEA8),
        comment = Color(0xFF6A9955),
        functionName = Color(0xFFDCDCAA),
        className = Color(0xFF4EC9B0),
        decorator = Color(0xFFC586C0),
        operator = Color(0xFFD4D4D4),
        punctuation = Color(0xFFD4D4D4),
        errorUnderline = Color(0xFFF14C4C),
        warningUnderline = Color(0xFFCCA700),
        breakpointColor = Color(0xFFE51400),
        debugLineHighlight = Color(0x33CCA700),
        selectionBackground = Color(0xFF264F78),
        cursorColor = Color(0xFFAEAFAD),
        terminalSuccess = Color(0xFF4EC9B0),
        terminalError = Color(0xFFF14C4C),
        terminalPrompt = Color(0xFF569CD6),
        terminalInfo = Color(0xFF9CDCFE)
    )
    IdeThemeMode.MONOKAI -> SyntaxColors(
        editorBackground = Color(0xFF272822),
        gutterBackground = Color(0xFF22231E),
        activeLineBackground = Color(0xFF3E3D32),
        lineNumber = Color(0xFF90908A),
        activeLineNumber = Color(0xFFF8F8F2),
        plainText = Color(0xFFF8F8F2),
        keyword = Color(0xFFF92672),
        builtin = Color(0xFF66D9EF),
        string = Color(0xFFE6DB74),
        number = Color(0xFFAE81FF),
        comment = Color(0xFF75715E),
        functionName = Color(0xFFA6E22E),
        className = Color(0xFF66D9EF),
        decorator = Color(0xFFFD971F),
        operator = Color(0xFFF92672),
        punctuation = Color(0xFFF8F8F2),
        errorUnderline = Color(0xFFF92672),
        warningUnderline = Color(0xFFFD971F),
        breakpointColor = Color(0xFFF92672),
        debugLineHighlight = Color(0x33E6DB74),
        selectionBackground = Color(0xFF49483E),
        cursorColor = Color(0xFFF8F8F0),
        terminalSuccess = Color(0xFFA6E22E),
        terminalError = Color(0xFFF92672),
        terminalPrompt = Color(0xFF66D9EF),
        terminalInfo = Color(0xFF90908A)
    )
    IdeThemeMode.DRACULA -> SyntaxColors(
        editorBackground = Color(0xFF282A36),
        gutterBackground = Color(0xFF21222C),
        activeLineBackground = Color(0xFF343746),
        lineNumber = Color(0xFF6272A4),
        activeLineNumber = Color(0xFFF8F8F2),
        plainText = Color(0xFFF8F8F2),
        keyword = Color(0xFFFF79C6),
        builtin = Color(0xFF8BE9FD),
        string = Color(0xFFF1FA8C),
        number = Color(0xFFBD93F9),
        comment = Color(0xFF6272A4),
        functionName = Color(0xFF50FA7B),
        className = Color(0xFF8BE9FD),
        decorator = Color(0xFFFFB86C),
        operator = Color(0xFFFF79C6),
        punctuation = Color(0xFFF8F8F2),
        errorUnderline = Color(0xFFFF5555),
        warningUnderline = Color(0xFFFFB86C),
        breakpointColor = Color(0xFFFF5555),
        debugLineHighlight = Color(0x33F1FA8C),
        selectionBackground = Color(0xFF44475A),
        cursorColor = Color(0xFFF8F8F2),
        terminalSuccess = Color(0xFF50FA7B),
        terminalError = Color(0xFFFF5555),
        terminalPrompt = Color(0xFF8BE9FD),
        terminalInfo = Color(0xFF6272A4)
    )
    IdeThemeMode.NORD -> SyntaxColors(
        editorBackground = Color(0xFF2E3440),
        gutterBackground = Color(0xFF272C36),
        activeLineBackground = Color(0xFF3B4252),
        lineNumber = Color(0xFF616E88),
        activeLineNumber = Color(0xFFECEFF4),
        plainText = Color(0xFFD8DEE9),
        keyword = Color(0xFF81A1C1),
        builtin = Color(0xFF88C0D0),
        string = Color(0xFFA3BE8C),
        number = Color(0xFFB48EAD),
        comment = Color(0xFF616E88),
        functionName = Color(0xFF88C0D0),
        className = Color(0xFF8FBCBB),
        decorator = Color(0xFFD08770),
        operator = Color(0xFF81A1C1),
        punctuation = Color(0xFFECEFF4),
        errorUnderline = Color(0xFFBF616A),
        warningUnderline = Color(0xFFEBCB8B),
        breakpointColor = Color(0xFFBF616A),
        debugLineHighlight = Color(0x33EBCB8B),
        selectionBackground = Color(0xFF434C5E),
        cursorColor = Color(0xFF88C0D0),
        terminalSuccess = Color(0xFFA3BE8C),
        terminalError = Color(0xFFBF616A),
        terminalPrompt = Color(0xFF88C0D0),
        terminalInfo = Color(0xFF81A1C1)
    )
}

fun glassTokensFor(mode: IdeThemeMode, settings: GlassVisualSettings): GlassTokens {
    val alphaScale = if (settings.reducedTransparency) 0.96f else settings.glassIntensity.coerceIn(0.45f, 0.95f)
    return if (!mode.isDark) {
        GlassTokens(
            isDark = false,
            canvasBackground = Color(0xFFEEF2F8),
            surfaceGlass = Color(0xFFFFFFFF).copy(alpha = (0.76f * alphaScale + 0.16f).coerceAtMost(0.97f)),
            surfaceGlassElevated = Color(0xFFFFFFFF).copy(alpha = (0.86f * alphaScale + 0.10f).coerceAtMost(0.99f)),
            surfaceDrawer = Color(0xFFF4F7FC).copy(alpha = if (settings.reducedTransparency) 0.98f else 0.88f),
            borderTop = Color(0xFFFFFFFF).copy(alpha = 0.92f),
            borderBottom = Color(0xFF0F172A).copy(alpha = if (settings.highContrast) 0.24f else 0.10f),
            specularHighlight = Color(0xFFFFFFFF).copy(alpha = 0.72f),
            lensTint = Color(0xFFFFFFFF).copy(alpha = 0.82f),
            lensEdgeGlow = Color(0xFF0284C7).copy(alpha = 0.25f),
            scrimColor = Color(0xFF0F172A).copy(alpha = 0.28f),
            dividerColor = Color(0xFF0F172A).copy(alpha = if (settings.highContrast) 0.20f else 0.08f),
            subtleText = Color(0xFF475569),
            strongText = Color(0xFF0F172A)
        )
    } else {
        val baseSurface = when (mode) {
            IdeThemeMode.AMOLED_BLACK -> Color(0xFF0A0A0C)
            IdeThemeMode.VSCODE_DARK -> Color(0xFF202124)
            IdeThemeMode.MONOKAI -> Color(0xFF262721)
            IdeThemeMode.DRACULA -> Color(0xFF242632)
            IdeThemeMode.NORD -> Color(0xFF292E39)
            else -> Color(0xFF101624)
        }
        val canvas = when (mode) {
            IdeThemeMode.AMOLED_BLACK -> Color(0xFF000000)
            IdeThemeMode.VSCODE_DARK -> Color(0xFF181818)
            IdeThemeMode.MONOKAI -> Color(0xFF1E1F1A)
            IdeThemeMode.DRACULA -> Color(0xFF1E202B)
            IdeThemeMode.NORD -> Color(0xFF242933)
            else -> Color(0xFF070A12)
        }
        GlassTokens(
            isDark = true,
            canvasBackground = canvas,
            surfaceGlass = baseSurface.copy(alpha = (0.58f * alphaScale + 0.16f).coerceAtMost(0.96f)),
            surfaceGlassElevated = baseSurface.copy(alpha = (0.72f * alphaScale + 0.16f).coerceAtMost(0.98f)),
            surfaceDrawer = canvas.copy(alpha = if (settings.reducedTransparency) 0.98f else 0.84f),
            borderTop = Color(0xFFFFFFFF).copy(alpha = if (settings.highContrast) 0.34f else 0.18f),
            borderBottom = Color(0xFFFFFFFF).copy(alpha = if (settings.highContrast) 0.18f else 0.06f),
            specularHighlight = Color(0xFFFFFFFF).copy(alpha = 0.22f),
            lensTint = Color(0xFFFFFFFF).copy(alpha = 0.14f),
            lensEdgeGlow = Color(0xFF93C5FD).copy(alpha = 0.35f),
            scrimColor = Color(0xFF000000).copy(alpha = 0.56f),
            dividerColor = Color(0xFFFFFFFF).copy(alpha = if (settings.highContrast) 0.22f else 0.09f),
            subtleText = Color(0xFF94A3B8),
            strongText = Color(0xFFF1F5F9)
        )
    }
}

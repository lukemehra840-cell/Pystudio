package com.example.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class SpacingTokens(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp
)

@Immutable
data class RadiusTokens(
    val sm: Dp = 10.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 22.dp,
    val xl: Dp = 28.dp,
    val pill: Dp = 999.dp
)

enum class IdeThemeMode(val displayName: String, val isDark: Boolean) {
    SYSTEM_ADAPTIVE("System Adaptive", true),
    AMOLED_BLACK("Pure Black Dark", true),
    LIQUID_GLASS_LIGHT("Pure White Light", false),
    MIDNIGHT_BLUE("Midnight Blue", true),
    LIQUID_GLASS_DARK("Obsidian Glass", true),
    VSCODE_DARK("VS Code Dark", true),
    MONOKAI("Monokai Pro", true),
    DRACULA("Dracula", true),
    NORD("Nord Frost", true)
}

enum class AccentPreset(val displayName: String, val color: Color) {
    SAPPHIRE("System Blue", Color(0xFF0A84FF)),
    ICE_BLUE("Arctic Sky", Color(0xFF5AC8FA)),
    EMERALD("Python Green", Color(0xFF30D158)),
    AMBER("Warm Amber", Color(0xFFFF9F0A)),
    CORAL("Editorial Rose", Color(0xFFFF375F)),
    SILVER("Titanium", Color(0xFFA1A1AA))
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
    val glassIntensity: Float = 0.68f,
    val blurStrength: Float = 20f,
    val reducedTransparency: Boolean = false,
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false
)

fun syntaxColorsFor(mode: IdeThemeMode): SyntaxColors = when (mode) {
    IdeThemeMode.AMOLED_BLACK -> SyntaxColors(
        editorBackground = Color(0xFF000000),
        gutterBackground = Color(0xFF08080A),
        activeLineBackground = Color(0xFF141416),
        lineNumber = Color(0xFF636366),
        activeLineNumber = Color(0xFFFFFFFF),
        plainText = Color(0xFFF5F5F7),
        keyword = Color(0xFF64D2FF),
        builtin = Color(0xFFBF5AF2),
        string = Color(0xFF30D158),
        number = Color(0xFFFFD60A),
        comment = Color(0xFF8E8E93),
        functionName = Color(0xFF0A84FF),
        className = Color(0xFFFF9F0A),
        decorator = Color(0xFFFF375F),
        operator = Color(0xFFAEAEB2),
        punctuation = Color(0xFFD1D1D6),
        errorUnderline = Color(0xFFFF453A),
        warningUnderline = Color(0xFFFFD60A),
        breakpointColor = Color(0xFFFF453A),
        debugLineHighlight = Color(0x33FFD60A),
        selectionBackground = Color(0x330A84FF),
        cursorColor = Color(0xFFFFFFFF),
        terminalSuccess = Color(0xFF30D158),
        terminalError = Color(0xFFFF453A),
        terminalPrompt = Color(0xFF64D2FF),
        terminalInfo = Color(0xFF8E8E93)
    )
    IdeThemeMode.LIQUID_GLASS_LIGHT -> SyntaxColors(
        editorBackground = Color(0xFFFFFFFF),
        gutterBackground = Color(0xFFF2F2F7),
        activeLineBackground = Color(0x0D000000),
        lineNumber = Color(0xFF8E8E93),
        activeLineNumber = Color(0xFF111111),
        plainText = Color(0xFF111111),
        keyword = Color(0xFF0066CC),
        builtin = Color(0xFF7B2CBF),
        string = Color(0xFF1B7F37),
        number = Color(0xFFB45309),
        comment = Color(0xFF6E6E73),
        functionName = Color(0xFF0055B8),
        className = Color(0xFF9A3412),
        decorator = Color(0xFFC2185B),
        operator = Color(0xFF48484A),
        punctuation = Color(0xFF3A3A3C),
        errorUnderline = Color(0xFFD70015),
        warningUnderline = Color(0xFFB25000),
        breakpointColor = Color(0xFFD70015),
        debugLineHighlight = Color(0x33FF9F0A),
        selectionBackground = Color(0x280A84FF),
        cursorColor = Color(0xFF0A84FF),
        terminalSuccess = Color(0xFF1B7F37),
        terminalError = Color(0xFFD70015),
        terminalPrompt = Color(0xFF0066CC),
        terminalInfo = Color(0xFF6E6E73)
    )
    IdeThemeMode.LIQUID_GLASS_DARK -> SyntaxColors(
        editorBackground = Color(0xFF0B0B0D),
        gutterBackground = Color(0xFF08080A),
        activeLineBackground = Color(0x16FFFFFF),
        lineNumber = Color(0xFF636366),
        activeLineNumber = Color(0xFFE5E5EA),
        plainText = Color(0xFFF2F2F7),
        keyword = Color(0xFF64D2FF),
        builtin = Color(0xFFA5B4FC),
        string = Color(0xFF86EFAC),
        number = Color(0xFFFCD34D),
        comment = Color(0xFF71717A),
        functionName = Color(0xFF60A5FA),
        className = Color(0xFFFDE68A),
        decorator = Color(0xFFC4B5FD),
        operator = Color(0xFFA1A1AA),
        punctuation = Color(0xFFD4D4D8),
        errorUnderline = Color(0xFFFF453A),
        warningUnderline = Color(0xFFFFD60A),
        breakpointColor = Color(0xFFFF453A),
        debugLineHighlight = Color(0x33FFD60A),
        selectionBackground = Color(0x380A84FF),
        cursorColor = Color(0xFF64D2FF),
        terminalSuccess = Color(0xFF30D158),
        terminalError = Color(0xFFFF453A),
        terminalPrompt = Color(0xFF64D2FF),
        terminalInfo = Color(0xFF8E8E93)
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
    IdeThemeMode.MIDNIGHT_BLUE -> SyntaxColors(
        editorBackground = Color(0xFF070D19),
        gutterBackground = Color(0xFF0A1222),
        activeLineBackground = Color(0xFF132038),
        lineNumber = Color(0xFF5A6B8C),
        activeLineNumber = Color(0xFFE2E8F0),
        plainText = Color(0xFFF1F5F9),
        keyword = Color(0xFF38BDF8),
        builtin = Color(0xFFA78BFA),
        string = Color(0xFF4ADE80),
        number = Color(0xFFFBBF24),
        comment = Color(0xFF64748B),
        functionName = Color(0xFF60A5FA),
        className = Color(0xFFF472B6),
        decorator = Color(0xFFFB7185),
        operator = Color(0xFF94A3B8),
        punctuation = Color(0xFFCBD5E1),
        errorUnderline = Color(0xFFF87171),
        warningUnderline = Color(0xFFFBBF24),
        breakpointColor = Color(0xFFF87171),
        debugLineHighlight = Color(0x33FBBF24),
        selectionBackground = Color(0x3338BDF8),
        cursorColor = Color(0xFF38BDF8),
        terminalSuccess = Color(0xFF4ADE80),
        terminalError = Color(0xFFF87171),
        terminalPrompt = Color(0xFF38BDF8),
        terminalInfo = Color(0xFF94A3B8)
    )
    IdeThemeMode.SYSTEM_ADAPTIVE -> syntaxColorsFor(IdeThemeMode.AMOLED_BLACK)
}

fun glassTokensFor(mode: IdeThemeMode, settings: GlassVisualSettings): GlassTokens {
    val alphaScale = if (settings.reducedTransparency) 0.98f else settings.glassIntensity.coerceIn(0.55f, 0.96f)
    return if (!mode.isDark) {
        // Pure White Apple-inspired Light Design Tokens
        GlassTokens(
            isDark = false,
            canvasBackground = Color(0xFFFFFFFF),
            surfaceGlass = Color(0xFFF2F2F7).copy(alpha = if (settings.reducedTransparency) 1f else (0.86f * alphaScale + 0.10f).coerceAtMost(0.98f)),
            surfaceGlassElevated = Color(0xFFFFFFFF).copy(alpha = if (settings.reducedTransparency) 1f else 0.96f),
            surfaceDrawer = Color(0xFFF8F8FA).copy(alpha = if (settings.reducedTransparency) 0.99f else 0.94f),
            borderTop = Color(0xFF000000).copy(alpha = if (settings.highContrast) 0.18f else 0.08f),
            borderBottom = Color(0xFF000000).copy(alpha = if (settings.highContrast) 0.22f else 0.08f),
            specularHighlight = Color(0xFFFFFFFF).copy(alpha = 0.85f),
            lensTint = Color(0xFFFFFFFF).copy(alpha = 0.95f),
            lensEdgeGlow = Color(0xFF000000).copy(alpha = 0.08f),
            scrimColor = Color(0xFF000000).copy(alpha = 0.28f),
            dividerColor = Color(0xFF000000).copy(alpha = if (settings.highContrast) 0.18f else 0.08f),
            subtleText = Color(0xFF6E6E73),
            strongText = Color(0xFF111111)
        )
    } else {
        // Pure Black AMOLED & Neutral Dark Surfaces (zero blue glowing borders)
        val canvas = when (mode) {
            IdeThemeMode.AMOLED_BLACK -> Color(0xFF000000)
            IdeThemeMode.MIDNIGHT_BLUE -> Color(0xFF070D19)
            IdeThemeMode.VSCODE_DARK -> Color(0xFF181818)
            IdeThemeMode.MONOKAI -> Color(0xFF1E1F1A)
            IdeThemeMode.DRACULA -> Color(0xFF1E202B)
            IdeThemeMode.NORD -> Color(0xFF242933)
            else -> Color(0xFF050507)
        }
        val secondarySurface = when (mode) {
            IdeThemeMode.AMOLED_BLACK -> Color(0xFF111111)
            IdeThemeMode.MIDNIGHT_BLUE -> Color(0xFF0F1A2E)
            IdeThemeMode.VSCODE_DARK -> Color(0xFF222222)
            IdeThemeMode.MONOKAI -> Color(0xFF272822)
            IdeThemeMode.DRACULA -> Color(0xFF282A36)
            IdeThemeMode.NORD -> Color(0xFF2E3440)
            else -> Color(0xFF131316)
        }
        val elevatedSurface = when (mode) {
            IdeThemeMode.AMOLED_BLACK -> Color(0xFF1C1C1E)
            IdeThemeMode.MIDNIGHT_BLUE -> Color(0xFF182742)
            IdeThemeMode.VSCODE_DARK -> Color(0xFF2B2B2B)
            IdeThemeMode.MONOKAI -> Color(0xFF32332B)
            IdeThemeMode.DRACULA -> Color(0xFF313442)
            IdeThemeMode.NORD -> Color(0xFF363D4B)
            else -> Color(0xFF1E1E22)
        }
        GlassTokens(
            isDark = true,
            canvasBackground = canvas,
            surfaceGlass = secondarySurface.copy(alpha = if (settings.reducedTransparency) 1f else (0.84f * alphaScale + 0.12f).coerceAtMost(0.98f)),
            surfaceGlassElevated = elevatedSurface.copy(alpha = if (settings.reducedTransparency) 1f else (0.88f * alphaScale + 0.10f).coerceAtMost(0.98f)),
            surfaceDrawer = Color(0xFF111113).copy(alpha = if (settings.reducedTransparency) 0.99f else 0.93f),
            borderTop = Color(0xFFFFFFFF).copy(alpha = if (settings.highContrast) 0.24f else 0.11f),
            borderBottom = Color(0xFFFFFFFF).copy(alpha = if (settings.highContrast) 0.14f else 0.05f),
            specularHighlight = Color(0xFFFFFFFF).copy(alpha = 0.14f),
            lensTint = Color(0xFFFFFFFF).copy(alpha = 0.13f),
            lensEdgeGlow = Color(0xFFFFFFFF).copy(alpha = 0.16f),
            scrimColor = Color(0xFF000000).copy(alpha = 0.62f),
            dividerColor = Color(0xFFFFFFFF).copy(alpha = if (settings.highContrast) 0.20f else 0.09f),
            subtleText = Color(0xFF98989F),
            strongText = Color(0xFFFFFFFF)
        )
    }
}

@Immutable
data class SemanticStatusColors(
    val success: Color,
    val successContainer: Color,
    val onSuccess: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarning: Color,
    val error: Color,
    val errorContainer: Color,
    val onError: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfo: Color,
    val draft: Color,
    val published: Color,
    val archived: Color,
    val pending: Color
)

fun statusColorsFor(isDark: Boolean): SemanticStatusColors = if (isDark) {
    SemanticStatusColors(
        success = Color(0xFF30D158),
        successContainer = Color(0xFF30D158).copy(alpha = 0.16f),
        onSuccess = Color(0xFF04210D),
        warning = Color(0xFFFF9F0A),
        warningContainer = Color(0xFFFF9F0A).copy(alpha = 0.18f),
        onWarning = Color(0xFF281700),
        error = Color(0xFFFF453A),
        errorContainer = Color(0xFFFF453A).copy(alpha = 0.18f),
        onError = Color(0xFF2B0504),
        info = Color(0xFF64D2FF),
        infoContainer = Color(0xFF64D2FF).copy(alpha = 0.16f),
        onInfo = Color(0xFF02212E),
        draft = Color(0xFF98989F),
        published = Color(0xFF30D158),
        archived = Color(0xFF636366),
        pending = Color(0xFFFFD60A)
    )
} else {
    SemanticStatusColors(
        success = Color(0xFF15803D),
        successContainer = Color(0xFFDCFCE7),
        onSuccess = Color.White,
        warning = Color(0xFFB45309),
        warningContainer = Color(0xFFFEF3C7),
        onWarning = Color.White,
        error = Color(0xFFDC2626),
        errorContainer = Color(0xFFFEE2E2),
        onError = Color.White,
        info = Color(0xFF0369A1),
        infoContainer = Color(0xFFE0F2FE),
        onInfo = Color.White,
        draft = Color(0xFF64748B),
        published = Color(0xFF15803D),
        archived = Color(0xFF94A3B8),
        pending = Color(0xFFD97706)
    )
}

@Immutable
data class ElevationTokens(
    val none: Dp = 0.dp,
    val xs: Dp = 1.dp,
    val sm: Dp = 3.dp,
    val md: Dp = 6.dp,
    val lg: Dp = 12.dp
)

@Immutable
data class AnimationDurationTokens(
    val fastMs: Int = 150,
    val normalMs: Int = 250,
    val slowMs: Int = 400
) {
    fun effective(ms: Int, reducedMotion: Boolean): Int = if (reducedMotion) 0 else ms
}

@Immutable
data class IconSizeTokens(
    val xs: Dp = 14.dp,
    val sm: Dp = 18.dp,
    val md: Dp = 22.dp,
    val lg: Dp = 28.dp,
    val xl: Dp = 40.dp
)

@Immutable
data class TouchTargetTokens(
    val minSize: Dp = 48.dp,
    val buttonHeight: Dp = 48.dp,
    val compactActionHeight: Dp = 40.dp,
    val bottomBarHeight: Dp = 64.dp
)

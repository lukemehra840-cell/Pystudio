package com.example.core.designsystem

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalSyntaxColors = staticCompositionLocalOf { syntaxColorsFor(IdeThemeMode.LIQUID_GLASS_DARK) }
val LocalGlassTokens = staticCompositionLocalOf {
    glassTokensFor(IdeThemeMode.LIQUID_GLASS_DARK, GlassVisualSettings())
}
val LocalGlassSettings = staticCompositionLocalOf { GlassVisualSettings() }
val LocalAccentColor = staticCompositionLocalOf { AccentPreset.ICE_BLUE.color }
val LocalSpacingTokens = staticCompositionLocalOf { SpacingTokens() }
val LocalRadiusTokens = staticCompositionLocalOf { RadiusTokens() }
val LocalStatusColors = staticCompositionLocalOf { statusColorsFor(true) }
val LocalElevationTokens = staticCompositionLocalOf { ElevationTokens() }
val LocalAnimationTokens = staticCompositionLocalOf { AnimationDurationTokens() }
val LocalIconSizeTokens = staticCompositionLocalOf { IconSizeTokens() }
val LocalTouchTargetTokens = staticCompositionLocalOf { TouchTargetTokens() }
val LocalCodeTypography = staticCompositionLocalOf { PyStudioCodeTypography }

@Composable
fun PyStudioTheme(
    themeMode: IdeThemeMode = IdeThemeMode.LIQUID_GLASS_DARK,
    accentPreset: AccentPreset = AccentPreset.ICE_BLUE,
    glassSettings: GlassVisualSettings = GlassVisualSettings(),
    dynamicColorEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val resolvedMode = if (themeMode == IdeThemeMode.SYSTEM_ADAPTIVE) {
        if (systemDark) IdeThemeMode.AMOLED_BLACK else IdeThemeMode.LIQUID_GLASS_LIGHT
    } else {
        themeMode
    }
    val syntaxColors = syntaxColorsFor(resolvedMode)
    val glassTokens = glassTokensFor(resolvedMode, glassSettings)
    val context = LocalContext.current
    val dynamicScheme = if (dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (resolvedMode.isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null
    val accent = dynamicScheme?.primary ?: accentPreset.color

    val colorScheme = if (resolvedMode.isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF04111E),
            primaryContainer = accent.copy(alpha = 0.18f),
            onPrimaryContainer = accent,
            secondary = Color(0xFF94A3B8),
            onSecondary = Color(0xFF0F172A),
            secondaryContainer = Color(0xFF1E293B),
            onSecondaryContainer = Color(0xFFE2E8F0),
            background = glassTokens.canvasBackground,
            onBackground = glassTokens.strongText,
            surface = glassTokens.surfaceGlass,
            onSurface = glassTokens.strongText,
            surfaceVariant = glassTokens.surfaceGlassElevated,
            onSurfaceVariant = glassTokens.subtleText,
            outline = glassTokens.borderTop,
            outlineVariant = glassTokens.dividerColor,
            error = syntaxColors.errorUnderline,
            onError = Color(0xFF2B0808)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF0C4A6E),
            secondary = Color(0xFF475569),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE2E8F0),
            onSecondaryContainer = Color(0xFF0F172A),
            background = glassTokens.canvasBackground,
            onBackground = glassTokens.strongText,
            surface = glassTokens.surfaceGlass,
            onSurface = glassTokens.strongText,
            surfaceVariant = glassTokens.surfaceGlassElevated,
            onSurfaceVariant = glassTokens.subtleText,
            outline = glassTokens.borderBottom,
            outlineVariant = glassTokens.dividerColor,
            error = syntaxColors.errorUnderline,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !resolvedMode.isDark
                controller.isAppearanceLightNavigationBars = !resolvedMode.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalSyntaxColors provides syntaxColors,
        LocalGlassTokens provides glassTokens,
        LocalGlassSettings provides glassSettings,
        LocalAccentColor provides accent,
        LocalSpacingTokens provides SpacingTokens(),
        LocalRadiusTokens provides RadiusTokens(),
        LocalStatusColors provides statusColorsFor(resolvedMode.isDark),
        LocalElevationTokens provides ElevationTokens(),
        LocalAnimationTokens provides AnimationDurationTokens(),
        LocalIconSizeTokens provides IconSizeTokens(),
        LocalTouchTargetTokens provides TouchTargetTokens(),
        LocalCodeTypography provides PyStudioCodeTypography
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PyStudioTypography,
            content = content
        )
    }
}

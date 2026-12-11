package com.example.core.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassSettings
import com.example.core.designsystem.LocalGlassTokens

/**
 * Liquid Glass 4.0 AGSL RuntimeShader for restrained, neutral Apple-inspired optical glass
 * (floating navigation bar, sidebar, bottom sheets, browser bar, contextual menus).
 * Eliminates artificial blue glowing borders in favor of subtle neutral Fresnel & specular sheen.
 */
private const val LIQUID_GLASS_PANEL_AGSL = """
    uniform float2 iResolution;
    uniform float cornerRadius;
    uniform float intensity;
    uniform float isDark;

    float sdRoundRect(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        float2 size = max(iResolution, float2(1.0, 1.0));
        float2 uv = fragCoord / size;
        float2 centered = fragCoord - size * 0.5;
        float r = min(cornerRadius, min(size.x, size.y) * 0.5);
        float d = sdRoundRect(centered, size * 0.5, r);

        float edgeDist = clamp(-d / max(min(size.x, size.y) * 0.14, 10.0), 0.0, 1.0);
        float fresnel = pow(1.0 - edgeDist, 3.4);

        float topRim = smoothstep(0.24, 0.0, uv.y) * fresnel;
        float diag = smoothstep(0.0, 0.72, 1.0 - abs((uv.x * 0.6 + uv.y * 0.85) - 0.30));

        float3 baseCol = isDark > 0.5
            ? float3(0.095, 0.095, 0.105)
            : float3(0.975, 0.975, 0.985);

        float3 spec = float3(1.0) * (topRim * 0.14 + diag * 0.025 + fresnel * 0.04);
        float3 color = isDark > 0.5
            ? baseCol + spec * intensity
            : min(baseCol + spec * 0.45, float3(1.0));

        float alpha = isDark > 0.5
            ? clamp(0.76 + intensity * 0.16, 0.0, 0.95)
            : clamp(0.84 + intensity * 0.12, 0.0, 0.97);

        return half4(half3(color), half(alpha));
    }
"""

/**
 * Liquid Glass 4.0 refractive selection lens shader for the floating capsule navigation bar.
 */
private const val LIQUID_LENS_AGSL = """
    uniform float2 iResolution;
    uniform float stretch;
    uniform float isDark;

    half4 main(float2 fragCoord) {
        float2 size = max(iResolution, float2(1.0, 1.0));
        float2 uv = fragCoord / size;
        float2 p = uv * 2.0 - 1.0;

        float r2 = dot(p * float2(1.0 / (1.0 + stretch * 0.24), 1.0), p);
        float rim = smoothstep(0.45, 1.02, r2);

        float topHighlight = smoothstep(0.40, -0.88, p.y) * (1.0 - abs(p.x) * 0.45);
        float topEdge = smoothstep(-0.62, -0.98, p.y);

        float3 baseCol = isDark > 0.5
            ? float3(0.20, 0.20, 0.22)
            : float3(0.98, 0.98, 0.99);

        float3 highlight = float3(1.0) * (topHighlight * 0.16 + topEdge * 0.26 + rim * 0.08);
        float3 finalCol = isDark > 0.5 ? baseCol + highlight : min(baseCol + highlight * 0.35, float3(1.0));

        float alpha = isDark > 0.5
            ? clamp(0.54 + rim * 0.18 + topEdge * 0.12, 0.0, 0.88)
            : clamp(0.86 + rim * 0.08, 0.0, 0.98);

        return half4(half3(finalCol), half(alpha));
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun createLiquidGlassShader(): RuntimeShader = RuntimeShader(LIQUID_GLASS_PANEL_AGSL)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun createLiquidLensShader(): RuntimeShader = RuntimeShader(LIQUID_LENS_AGSL)

/**
 * Native Android 12+ RenderEffect backdrop blur applied selectively behind overlays
 * (sidebar drawer, expandable bottom sheets, command palette). Never applied to source code or lesson body.
 */
fun Modifier.liquidBackdropBlur(
    enabled: Boolean,
    radiusDp: Float = 18f
): Modifier = composed {
    val settings = LocalGlassSettings.current
    if (!enabled || settings.reducedTransparency || radiusDp <= 0.5f) {
        this
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val radiusPx = (radiusDp * 1.25f).coerceIn(4f, 48f)
        this.graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
    } else {
        this
    }
}

/**
 * Clean, distraction-free Pure Black AMOLED (#000000) or Pure White (#FFFFFF) canvas backdrop.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvasBackground)
    )
}

/**
 * Selective Liquid Glass 4.0 surface for floating chrome (bottom nav capsule, sidebar,
 * floating browser address bar, bottom sheets, contextual menus).
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    elevated: Boolean = false,
    shadowElevation: Dp = 6.dp,
    useOpticalGlass: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val settings = LocalGlassSettings.current
    val shape: Shape = RoundedCornerShape(cornerRadius)

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { createLiquidGlassShader() }.getOrNull()
        } else null
    }

    val borderBrush = remember(tokens) {
        Brush.verticalGradient(
            colors = listOf(
                tokens.borderTop,
                tokens.borderBottom
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (settings.reducedTransparency || !elevated) 0.dp else shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (tokens.isDark) 0.45f else 0.10f),
                spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.55f else 0.14f)
            )
            .clip(shape)
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                if (useOpticalGlass &&
                    !settings.reducedTransparency &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    shader != null
                ) {
                    shader.setFloatUniform("iResolution", size.width, size.height)
                    shader.setFloatUniform("cornerRadius", radiusPx)
                    shader.setFloatUniform("intensity", settings.glassIntensity)
                    shader.setFloatUniform("isDark", if (tokens.isDark) 1f else 0f)
                    drawRect(brush = ShaderBrush(shader))
                } else {
                    drawRect(
                        color = if (elevated) tokens.surfaceGlassElevated else tokens.surfaceGlass
                    )
                }
                drawRoundRect(
                    brush = borderBrush,
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 0.75.dp.toPx())
                )
            },
        content = content
    )
}

/**
 * Clean native editorial card surface (non-glass matte surface on AMOLED/Pure White
 * for readable, crisp content cards without noisy bevels or glows).
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (elevated) tokens.surfaceGlassElevated else tokens.surfaceGlass
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(0.75.dp, tokens.dividerColor, shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Compact tactile pill control with spring press response and subtle neutral border.
 */
@Composable
fun LiquidGlassPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val settings = LocalGlassSettings.current
    val accent = LocalAccentColor.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !settings.reducedMotion) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 500f),
        label = "pillScale"
    )

    val bgColor = if (highlighted) {
        accent.copy(alpha = if (tokens.isDark) 0.20f else 0.14f)
    } else {
        tokens.surfaceGlassElevated
    }

    val border = BorderStroke(
        width = 0.75.dp,
        color = if (highlighted) accent.copy(alpha = 0.45f) else tokens.dividerColor
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgColor)
            .border(border, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = accent),
                role = Role.Button,
                onClick = onClick
            ),
        content = content
    )
}

/**
 * Draws the restrained, glossy Liquid Glass 4.0 lens inside the floating navigation capsule.
 */
fun Modifier.liquidSelectionLens(
    stretch: Float = 0f,
    isDark: Boolean,
    accent: Color,
    reducedTransparency: Boolean
): Modifier = composed {
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { createLiquidLensShader() }.getOrNull()
        } else null
    }
    this.drawBehind {
        val radius = size.height / 2f
        if (!reducedTransparency &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            shader != null
        ) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("stretch", stretch)
            shader.setFloatUniform("isDark", if (isDark) 1f else 0f)
            drawRoundRect(
                brush = ShaderBrush(shader),
                cornerRadius = CornerRadius(radius, radius)
            )
        } else {
            drawRoundRect(
                color = if (isDark) Color(0xFF2C2C2E) else Color.White,
                cornerRadius = CornerRadius(radius, radius)
            )
        }
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.28f else 0.90f),
                    Color.White.copy(alpha = if (isDark) 0.08f else 0.35f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 0.85.dp.toPx())
        )
    }
}

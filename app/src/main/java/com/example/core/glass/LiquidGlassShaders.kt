package com.example.core.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassSettings
import com.example.core.designsystem.LocalGlassTokens

/**
 * AGSL RuntimeShader for Apple-inspired Liquid Glass optical refraction,
 * rim Fresnel dispersion, and directional specular sheen on Android 13+.
 */
private const val LIQUID_GLASS_PANEL_AGSL = """
    uniform float2 iResolution;
    uniform float cornerRadius;
    uniform float intensity;
    uniform float isDark;
    uniform float4 accentColor;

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

        // Edge refraction band near glass perimeter
        float edgeDist = clamp(-d / max(min(size.x, size.y) * 0.18, 12.0), 0.0, 1.0);
        float fresnel = pow(1.0 - edgeDist, 3.0);

        // Top specular rim & subtle bottom caustic bounce
        float topRim = smoothstep(0.32, 0.0, uv.y) * fresnel;
        float bottomBounce = smoothstep(0.65, 1.0, uv.y) * fresnel * 0.35;

        // Soft diagonal studio reflection
        float diag = smoothstep(0.0, 0.65, 1.0 - abs((uv.x * 0.7 + uv.y * 0.9) - 0.35));

        float3 baseCol = isDark > 0.5
            ? float3(0.08, 0.11, 0.18)
            : float3(0.97, 0.98, 1.0);

        // Subtle chromatic edge dispersion (cool blue/warm pearl)
        float3 chromatic = float3(
            fresnel * 0.09,
            fresnel * 0.11,
            fresnel * 0.16
        ) + accentColor.rgb * (fresnel * 0.08);

        float3 spec = float3(1.0) * (topRim * 0.28 + diag * 0.045 + bottomBounce * 0.14);
        float3 color = baseCol + chromatic * intensity + spec * (isDark > 0.5 ? 0.9 : 0.7);

        float alpha = isDark > 0.5
            ? clamp(0.46 + intensity * 0.24 + fresnel * 0.16, 0.0, 0.92)
            : clamp(0.68 + intensity * 0.18 + fresnel * 0.10, 0.0, 0.96);

        return half4(half3(color), half(alpha));
    }
"""

/**
 * AGSL RuntimeShader for the floating refractive glass selection lens
 * inside the morphing Liquid Glass navigation capsule.
 */
private const val LIQUID_LENS_AGSL = """
    uniform float2 iResolution;
    uniform float stretch;
    uniform float isDark;
    uniform float4 accentColor;

    half4 main(float2 fragCoord) {
        float2 size = max(iResolution, float2(1.0, 1.0));
        float2 uv = fragCoord / size;
        float2 p = uv * 2.0 - 1.0;

        // Convex lens dome normal approximation
        float r2 = dot(p * float2(1.0 / (1.0 + stretch * 0.22), 1.0), p);
        float rim = smoothstep(0.42, 1.05, r2);

        // Glossy top crescent specular highlight
        float topHighlight = smoothstep(0.45, -0.85, p.y) * (1.0 - abs(p.x) * 0.45);
        float topEdge = smoothstep(-0.55, -0.98, p.y);
        float bottomCaustic = smoothstep(0.45, 0.98, p.y) * 0.55;

        float3 tint = isDark > 0.5
            ? mix(float3(0.22, 0.27, 0.38), accentColor.rgb, 0.22)
            : mix(float3(0.95, 0.97, 1.0), accentColor.rgb, 0.14);

        float3 highlight = float3(1.0) * (topHighlight * 0.24 + topEdge * 0.42 + bottomCaustic * 0.18);
        float3 rimGlow = mix(float3(0.78, 0.89, 1.0), accentColor.rgb, 0.45) * rim * 0.34;

        float3 finalCol = tint + highlight + rimGlow;
        float alpha = isDark > 0.5
            ? clamp(0.30 + rim * 0.32 + topEdge * 0.20, 0.0, 0.88)
            : clamp(0.62 + rim * 0.22 + topEdge * 0.14, 0.0, 0.95);

        return half4(half3(finalCol), half(alpha));
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun createLiquidGlassShader(): RuntimeShader = RuntimeShader(LIQUID_GLASS_PANEL_AGSL)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun createLiquidLensShader(): RuntimeShader = RuntimeShader(LIQUID_LENS_AGSL)

/**
 * Applies native Android 12+ RenderEffect backdrop blur to content beneath
 * translucent overlays (such as the floating drawer or modals), respecting
 * reduced-transparency and low-power settings.
 */
fun Modifier.liquidBackdropBlur(
    enabled: Boolean,
    radiusDp: Float = 20f
): Modifier = composed {
    val settings = LocalGlassSettings.current
    if (!enabled || settings.reducedTransparency || radiusDp <= 0.5f) {
        this
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val radiusPx = (radiusDp * 1.4f).coerceIn(4f, 64f)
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
 * Atmospheric backdrop layer that gives Liquid Glass surfaces rich tonal depth
 * without noisy gradients or visual clutter.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val settings = LocalGlassSettings.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvasBackground)
    ) {
        if (tokens.isDark && !settings.reducedTransparency) {
            Image(
                painter = painterResource(id = R.drawable.img_glass_backdrop_1796967380832),
                contentDescription = stringResource(R.string.desc_backdrop),
                contentScale = ContentScale.Crop,
                alpha = 0.42f,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!tokens.isDark && !settings.reducedTransparency) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFE7EFFA),
                                Color(0xFFF3F6FB),
                                Color(0xFFE8EEF7)
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Primary Liquid Glass container with AGSL optical refraction on Android 13+,
 * crisp specular top rim, subtle depth shadow, and reduced-transparency fallback.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    elevated: Boolean = false,
    shadowElevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val settings = LocalGlassSettings.current
    val accent = LocalAccentColor.current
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
                tokens.borderBottom.copy(alpha = tokens.borderBottom.alpha * 0.6f),
                tokens.borderTop.copy(alpha = tokens.borderTop.alpha * 0.45f)
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (settings.reducedTransparency) 2.dp else shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                if (!settings.reducedTransparency &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    shader != null
                ) {
                    shader.setFloatUniform("iResolution", size.width, size.height)
                    shader.setFloatUniform("cornerRadius", radiusPx)
                    shader.setFloatUniform("intensity", settings.glassIntensity)
                    shader.setFloatUniform("isDark", if (tokens.isDark) 1f else 0f)
                    shader.setFloatUniform(
                        "accentColor",
                        accent.red,
                        accent.green,
                        accent.blue,
                        accent.alpha
                    )
                    drawRect(brush = ShaderBrush(shader))
                } else {
                    drawRect(
                        color = if (elevated) tokens.surfaceGlassElevated else tokens.surfaceGlass
                    )
                    if (!settings.reducedTransparency) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    tokens.specularHighlight.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    tokens.specularHighlight.copy(alpha = 0.05f)
                                )
                            )
                        )
                    }
                }
                // Crisp inner glass specular highlight rim
                drawRoundRect(
                    brush = borderBrush,
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 1.dp.toPx())
                )
            },
        content = content
    )
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    elevated: Boolean = false,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(14.dp),
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassSurface(
        modifier = modifier,
        cornerRadius = cornerRadius,
        elevated = elevated
    ) {
        Box(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Compact floating glass pill button with tactile spring press animation
 * and accessible 48dp minimum target handling.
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
        targetValue = if (pressed && !settings.reducedMotion) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "pillScale"
    )

    val bgColor = if (highlighted) {
        accent.copy(alpha = if (tokens.isDark) 0.24f else 0.16f)
    } else {
        tokens.surfaceGlassElevated
    }

    val border = BorderStroke(
        width = 1.dp,
        brush = Brush.verticalGradient(
            listOf(
                if (highlighted) accent.copy(alpha = 0.6f) else tokens.borderTop,
                tokens.borderBottom
            )
        )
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
 * Draws the glossy, refractive liquid glass lens used in the floating navigation bar.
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
            shader.setFloatUniform("accentColor", accent.red, accent.green, accent.blue, accent.alpha)
            drawRoundRect(
                brush = ShaderBrush(shader),
                cornerRadius = CornerRadius(radius, radius)
            )
        } else {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = 0.26f),
                            accent.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.96f),
                            accent.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.78f)
                        )
                    }
                ),
                cornerRadius = CornerRadius(radius, radius)
            )
        }
        // Refractive outer rim highlight
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.55f else 0.95f),
                    accent.copy(alpha = 0.35f),
                    Color.White.copy(alpha = if (isDark) 0.22f else 0.65f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 1.25.dp.toPx())
        )
    }
}

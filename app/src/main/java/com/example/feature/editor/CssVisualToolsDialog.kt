package com.example.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Interactive native CSS3 Visual Generator (Color Picker + WCAG Contrast Checker,
 * Gradient Builder, Box-Shadow Builder, and Liquid Glassmorphism CSS).
 */
@Composable
fun CssVisualToolsDialog(
    onInsertCss: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0=Color, 1=Gradient, 2=Shadow, 3=Glass
    var red by remember { mutableFloatStateOf(90f) }
    var green by remember { mutableFloatStateOf(200f) }
    var blue by remember { mutableFloatStateOf(250f) }
    var alpha by remember { mutableFloatStateOf(1f) }
    var angle by remember { mutableFloatStateOf(135f) }
    var blurPx by remember { mutableFloatStateOf(20f) }
    var radiusPx by remember { mutableFloatStateOf(16f) }

    val r = red.roundToInt().coerceIn(0, 255)
    val g = green.roundToInt().coerceIn(0, 255)
    val b = blue.roundToInt().coerceIn(0, 255)
    val selectedColor = Color(r, g, b, (alpha * 255).roundToInt().coerceIn(0, 255))
    val hex = "#%02X%02X%02X".format(r, g, b)
    val contrastOnDark = wcagContrast(r, g, b, 10, 14, 23)
    val contrastOnLight = wcagContrast(r, g, b, 248, 250, 253)

    val generatedCss = when (mode) {
        0 -> if (alpha >= 0.99f) "color: $hex;" else "color: rgba($r, $g, $b, ${"%.2f".format(alpha)});"
        1 -> "background: linear-gradient(${angle.roundToInt()}deg, $hex, #3B82F6);"
        2 -> "box-shadow: 0 8px ${blurPx.roundToInt()}px rgba($r, $g, $b, ${"%.2f".format((alpha * 0.45f).coerceIn(0.1f, 0.9f))});"
        else -> "background: rgba($r, $g, $b, 0.16);\nbackdrop-filter: blur(${blurPx.roundToInt()}px);\nborder: 1px solid rgba(255, 255, 255, 0.24);\nborder-radius: ${radiusPx.roundToInt()}px;"
    }

    val accent = LocalAccentColor.current
    val tabs = listOf("Color", "Gradient", "Shadow", "Glass")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("CSS3 Visual Studio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabs.forEachIndexed { idx, label ->
                        val active = mode == idx
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) accent.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { mode = idx }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }

                // Live Preview Swatch
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(radiusPx.dp))
                        .background(
                            if (mode == 1) Brush.linearGradient(listOf(selectedColor, Color(0xFF3B82F6)))
                            else Brush.linearGradient(listOf(selectedColor, selectedColor))
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(radiusPx.dp))
                ) {
                    Text(
                        text = if (mode == 0) "$hex  •  AA Dark: ${"%.1f".format(contrastOnDark)}:1  Light: ${"%.1f".format(contrastOnLight)}:1"
                        else tabs[mode],
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (contrastOnDark >= contrastOnLight) Color(0xFF0A0E17) else Color.White
                    )
                }

                MiniSlider("R ($r)", red, 0f..255f) { red = it }
                MiniSlider("G ($g)", green, 0f..255f) { green = it }
                MiniSlider("B ($b)", blue, 0f..255f) { blue = it }
                if (mode == 0 || mode == 2) MiniSlider("Alpha (${(alpha * 100).roundToInt()}%)", alpha, 0.05f..1f) { alpha = it }
                if (mode == 1) MiniSlider("Angle (${angle.roundToInt()}°)", angle, 0f..360f) { angle = it }
                if (mode == 2 || mode == 3) MiniSlider("Blur (${blurPx.roundToInt()}px)", blurPx, 2f..40f) { blurPx = it }
                if (mode == 3) MiniSlider("Radius (${radiusPx.roundToInt()}px)", radiusPx, 4f..32f) { radiusPx = it }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = generatedCss,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.22f))
                        .padding(8.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onInsertCss(generatedCss); onDismiss() }) { Text("Insert CSS") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun MiniSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, modifier = Modifier.padding(end = 4.dp))
        Slider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f).height(26.dp))
    }
}

private fun wcagContrast(r1: Int, g1: Int, b1: Int, r2: Int, g2: Int, b2: Int): Double {
    fun relLum(r: Int, g: Int, b: Int): Double {
        fun ch(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(r) + 0.7152 * ch(g) + 0.0722 * ch(b)
    }
    val l1 = relLum(r1, g1, b1)
    val l2 = relLum(r2, g2, b2)
    val bright = maxOf(l1, l2)
    val dark = minOf(l1, l2)
    return (bright + 0.05) / (dark + 0.05)
}

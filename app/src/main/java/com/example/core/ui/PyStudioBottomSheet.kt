package com.example.core.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassSettings
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.glass.LiquidGlassSurface
import kotlin.math.abs
import kotlinx.coroutines.launch

enum class SheetDetent(val fraction: Float) {
    COMPACT(0.36f),
    MEDIUM(0.62f),
    EXPANDED(0.88f),
    FULL_SCREEN(0.97f)
}

/**
 * Reusable native multi-detent expandable bottom sheet with spring physics,
 * drag handle, velocity-aware snapping between compact/medium/expanded/full-screen states,
 * swipe-to-dismiss, keyboard-aware padding, and BackHandler integration.
 */
@Composable
fun PyStudioExpandableBottomSheet(
    visible: Boolean,
    title: String,
    subtitle: String? = null,
    initialDetent: SheetDetent = SheetDetent.MEDIUM,
    availableDetents: List<SheetDetent> = listOf(SheetDetent.COMPACT, SheetDetent.MEDIUM, SheetDetent.EXPANDED),
    onDismiss: () -> Unit,
    testTagName: String = "pystudio_bottom_sheet",
    content: @Composable ColumnScope.(SheetDetent) -> Unit
) {
    if (!visible) return
    BackHandler(onBack = onDismiss)

    val tokens = LocalGlassTokens.current
    val settings = LocalGlassSettings.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val sortedDetents = remember(availableDetents) { availableDetents.sortedBy { it.fraction } }
    val heightFraction = remember { Animatable(0f) }

    LaunchedEffect(visible, initialDetent) {
        if (settings.reducedMotion) {
            heightFraction.snapTo(initialDetent.fraction)
        } else {
            heightFraction.animateTo(
                targetValue = initialDetent.fraction,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 400f)
            )
        }
    }

    val currentDetent = sortedDetents.minByOrNull { abs(it.fraction - heightFraction.value) } ?: initialDetent

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag(testTagName)
    ) {
        val totalHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val minFraction = sortedDetents.first().fraction
        val maxFraction = sortedDetents.last().fraction

        // Dimmed scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // Expandable Sheet Surface
        val sheetHeightDp = maxHeight * heightFraction.value.coerceIn(0.18f, 0.98f)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(sheetHeightDp)
                .imePadding()
        ) {
            LiquidGlassSurface(
                cornerRadius = if (heightFraction.value >= 0.94f) 14.dp else 28.dp,
                elevated = true,
                shadowElevation = 20.dp,
                useOpticalGlass = true,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                ) {
                    // Draggable Header Handle Region
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(sortedDetents, totalHeightPx) {
                                var lastVelocity = 0f
                                detectVerticalDragGestures(
                                    onVerticalDrag = { _, dragAmount ->
                                        lastVelocity = dragAmount
                                        val deltaFraction = -dragAmount / totalHeightPx
                                        val next = (heightFraction.value + deltaFraction).coerceIn(0.12f, maxFraction)
                                        scope.launch { heightFraction.snapTo(next) }
                                    },
                                    onDragEnd = {
                                        val cur = heightFraction.value
                                        if (cur < minFraction * 0.68f || (lastVelocity > 28f && cur <= minFraction + 0.06f)) {
                                            onDismiss()
                                        } else {
                                            val target = when {
                                                lastVelocity < -24f -> sortedDetents.firstOrNull { it.fraction > cur } ?: sortedDetents.last()
                                                lastVelocity > 24f -> sortedDetents.lastOrNull { it.fraction < cur } ?: sortedDetents.first()
                                                else -> sortedDetents.minByOrNull { abs(it.fraction - cur) } ?: initialDetent
                                            }
                                            scope.launch {
                                                heightFraction.animateTo(
                                                    target.fraction,
                                                    spring(dampingRatio = 0.80f, stiffness = 420f)
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                            .padding(top = 10.dp, bottom = 8.dp, start = 20.dp, end = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(tokens.subtleText.copy(alpha = 0.42f))
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = tokens.strongText
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.subtleText
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("${testTagName}_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close sheet",
                                    tint = tokens.subtleText
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.dividerColor)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        content(currentDetent)
                    }
                }
            }
        }
    }
}

data class ContextMenuAction(
    val id: String,
    val label: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Native contextual action sheet used for file operations, editor quick actions,
 * and browser options with accessible 48dp+ touch targets.
 */
@Composable
fun PyStudioContextMenuSheet(
    visible: Boolean,
    title: String,
    subtitle: String? = null,
    actions: List<ContextMenuAction>,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    PyStudioExpandableBottomSheet(
        visible = visible,
        title = title,
        subtitle = subtitle,
        initialDetent = SheetDetent.COMPACT,
        availableDetents = listOf(SheetDetent.COMPACT, SheetDetent.MEDIUM),
        onDismiss = onDismiss,
        testTagName = "context_menu_sheet"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            actions.forEach { action ->
                val itemColor = if (action.destructive) Color(0xFFFF453A) else tokens.strongText
                val iconTint = if (action.destructive) Color(0xFFFF453A) else accent
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            action.onClick()
                        }
                        .padding(horizontal = 12.dp, vertical = 13.dp)
                        .testTag("context_action_${action.id}")
                ) {
                    Icon(action.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = itemColor
                        )
                        if (!action.subtitle.isNullOrBlank()) {
                            Text(
                                text = action.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                        }
                    }
                }
            }
        }
    }
}

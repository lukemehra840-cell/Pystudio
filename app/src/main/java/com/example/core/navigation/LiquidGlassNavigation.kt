package com.example.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardCommandKey
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.ProjectEntity
import com.example.core.database.RecentFileEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassSettings
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.glass.LiquidGlassPill
import com.example.core.glass.LiquidGlassSurface
import com.example.core.glass.liquidSelectionLens
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

enum class PrimaryDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTagName: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    PROJECTS("Projects", Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_projects"),
    EDITOR("Editor", Icons.Rounded.Code, Icons.Outlined.Code, "nav_editor"),
    TERMINAL("Terminal", Icons.Rounded.Terminal, Icons.Outlined.Terminal, "nav_terminal"),
    MORE("More", Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_more")
}

enum class SecondaryScreen {
    NONE, LEARNING, NOTEBOOK, BROWSER, SERVERS, API_CLIENT, PACKAGES, SETTINGS
}

/**
 * Floating Liquid Glass capsule navigation bar with physically-inspired
 * spring-animated refractive selection lens and drag-to-select gesture.
 */
@Composable
fun LiquidGlassBottomNavBar(
    selectedDestination: PrimaryDestination,
    hapticEnabled: Boolean,
    onSelect: (PrimaryDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val settings = LocalGlassSettings.current
    val accent = LocalAccentColor.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val items = PrimaryDestination.entries
    val targetIndex = items.indexOf(selectedDestination).coerceAtLeast(0).toFloat()

    val lensPosition = remember { Animatable(targetIndex) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(targetIndex, settings.reducedMotion) {
        if (!isDragging) {
            if (settings.reducedMotion) {
                lensPosition.snapTo(targetIndex)
            } else {
                lensPosition.animateTo(
                    targetValue = targetIndex,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f)
                )
            }
        }
    }

    val travelDelta = abs(lensPosition.value - targetIndex).coerceIn(0f, 1.5f)
    val stretchFactor = if (settings.reducedMotion) 0f else (travelDelta * 0.45f).coerceIn(0f, 0.45f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        LiquidGlassSurface(
            cornerRadius = 32.dp,
            elevated = true,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .testTag("liquid_glass_bottom_nav")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .pointerInput(items) {
                        val slotWidthPx = size.width / items.size.toFloat()
                        var lastSnapped = selectedDestination.ordinal
                        detectHorizontalDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = {
                                isDragging = false
                                val finalIdx = lensPosition.value.roundToInt().coerceIn(0, items.lastIndex)
                                onSelect(items[finalIdx])
                                scope.launch {
                                    lensPosition.animateTo(
                                        finalIdx.toFloat(),
                                        spring(dampingRatio = 0.68f, stiffness = 380f)
                                    )
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                scope.launch { lensPosition.animateTo(targetIndex) }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                val nextPos = (lensPosition.value + dragAmount / slotWidthPx)
                                    .coerceIn(0f, items.lastIndex.toFloat())
                                scope.launch { lensPosition.snapTo(nextPos) }
                                val nearest = nextPos.roundToInt().coerceIn(0, items.lastIndex)
                                if (nearest != lastSnapped) {
                                    lastSnapped = nearest
                                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(items[nearest])
                                }
                            }
                        )
                    }
            ) {
                val slotWidthDp = maxWidth / items.size
                val slotWidthPx = with(density) { slotWidthDp.toPx() }
                val lensWidthDp = slotWidthDp * (1f + stretchFactor * 0.16f)
                val extraPx = with(density) { (lensWidthDp - slotWidthDp).toPx() } / 2f

                // Refractive Liquid Glass Selection Lens
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (lensPosition.value * slotWidthPx - extraPx).roundToInt(),
                                y = 0
                            )
                        }
                        .width(lensWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleY = 1f - stretchFactor * 0.08f
                        }
                        .liquidSelectionLens(
                            stretch = stretchFactor,
                            isDark = tokens.isDark,
                            accent = accent,
                            reducedTransparency = settings.reducedTransparency
                        )
                )

                // Destination Buttons
                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { idx, dest ->
                        val isSelected = dest == selectedDestination
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected && !settings.reducedMotion) 1.08f else 0.96f,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                            label = "navIconScale"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(dest)
                                }
                                .testTag(dest.testTagName)
                        ) {
                            Icon(
                                imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = if (isSelected) (if (tokens.isDark) Color.White else accent) else tokens.subtleText,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) (if (tokens.isDark) Color.White else accent) else tokens.subtleText.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact vertical Liquid Glass Navigation Rail for landscape, tablets, foldables, and Samsung DeX.
 */
@Composable
fun LiquidGlassNavigationRail(
    selectedDestination: PrimaryDestination,
    hapticEnabled: Boolean,
    onSelect: (PrimaryDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val settings = LocalGlassSettings.current
    val accent = LocalAccentColor.current
    val haptic = LocalHapticFeedback.current

    LiquidGlassSurface(
        cornerRadius = 28.dp,
        elevated = true,
        shadowElevation = 10.dp,
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
            .width(74.dp)
            .fillMaxHeight()
            .testTag("liquid_glass_nav_rail")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryDestination.entries.forEach { dest ->
                val selected = dest == selectedDestination
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 60.dp, height = 56.dp)
                        .then(
                            if (selected) Modifier.liquidSelectionLens(0f, tokens.isDark, accent, settings.reducedTransparency)
                            else Modifier
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(dest)
                        }
                        .testTag("${dest.testTagName}_rail")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = if (selected) (if (tokens.isDark) Color.White else accent) else tokens.subtleText,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = dest.label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) (if (tokens.isDark) Color.White else accent) else tokens.subtleText
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-height translucent Liquid Glass sidebar drawer inspired by Apple's
 * frosted translucent sidebar with searchable navigation, pinned projects,
 * recent files, swipe-to-close gesture, and floating bottom pill controls.
 */
@Composable
fun LiquidGlassSidebarDrawer(
    visible: Boolean,
    projects: List<ProjectEntity>,
    recentFiles: List<RecentFileEntity>,
    onDismiss: () -> Unit,
    onNavigatePrimary: (PrimaryDestination) -> Unit,
    onNavigateSecondary: (SecondaryScreen) -> Unit,
    onSelectProject: (ProjectEntity) -> Unit,
    onOpenRecentFile: (RecentFileEntity) -> Unit,
    onNewProjectClick: () -> Unit,
    onStartDebug: () -> Unit,
    onOpenCommandPalette: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    var searchQuery by remember { mutableStateOf("") }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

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

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { -it },
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f)
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { -it },
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(308.dp)
                .offset { IntOffset(dragOffsetX.roundToInt().coerceAtMost(0), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragOffsetX < -90f) onDismiss()
                            dragOffsetX = 0f
                        },
                        onDragCancel = { dragOffsetX = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragOffsetX = (dragOffsetX + dragAmount).coerceAtMost(0f)
                        }
                    )
                }
                .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("liquid_glass_sidebar_drawer")
        ) {
            LiquidGlassSurface(
                cornerRadius = 26.dp,
                elevated = true,
                shadowElevation = 18.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    // Drawer Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.pystudio_user_logo),
                                contentDescription = "PyStudio logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(0.75.dp, tokens.borderTop, RoundedCornerShape(10.dp))
                            )
                            Column {
                                Text("PyStudio", style = MaterialTheme.typography.headlineSmall, color = tokens.strongText)
                                Text("Universal Developer Studio", style = MaterialTheme.typography.labelSmall, color = accent)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("drawer_close_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close sidebar", tint = tokens.subtleText)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search workspace & tools...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_search_input")
                    )

                    Spacer(Modifier.height(10.dp))

                    val navItems = listOf(
                        Triple("Home", Icons.Rounded.Home) { onNavigatePrimary(PrimaryDestination.HOME); onDismiss() },
                        Triple("Workspace & Explorer", Icons.Rounded.Folder) { onNavigatePrimary(PrimaryDestination.PROJECTS); onDismiss() },
                        Triple("Universal Code Editor", Icons.Rounded.Code) { onNavigatePrimary(PrimaryDestination.EDITOR); onDismiss() },
                        Triple("Terminal & REPL", Icons.Rounded.Terminal) { onNavigatePrimary(PrimaryDestination.TERMINAL); onDismiss() },
                        Triple("Web Preview Browser", Icons.Rounded.Language) { onNavigateSecondary(SecondaryScreen.BROWSER); onDismiss() },
                        Triple("Localhost Server Manager", Icons.Rounded.Dns) { onNavigateSecondary(SecondaryScreen.SERVERS); onDismiss() },
                        Triple("API Client (REST)", Icons.Rounded.Http) { onNavigateSecondary(SecondaryScreen.API_CLIENT); onDismiss() },
                        Triple("Debugger", Icons.Rounded.BugReport) { onStartDebug(); onDismiss() },
                        Triple("Coding Academy", Icons.Rounded.School) { onNavigateSecondary(SecondaryScreen.LEARNING); onDismiss() },
                        Triple("Coding Notebook", Icons.Rounded.MenuBook) { onNavigateSecondary(SecondaryScreen.NOTEBOOK); onDismiss() },
                        Triple("Package Manager", Icons.Rounded.Inventory2) { onNavigateSecondary(SecondaryScreen.PACKAGES); onDismiss() },
                        Triple("Command Palette", Icons.Rounded.KeyboardCommandKey) { onDismiss(); onOpenCommandPalette() },
                        Triple("Settings & Themes", Icons.Rounded.Settings) { onNavigateSecondary(SecondaryScreen.SETTINGS); onDismiss() }
                    ).filter { searchQuery.isBlank() || it.first.contains(searchQuery, ignoreCase = true) }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(navItems) { (title, icon, action) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = action)
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                                Text(title, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
                            }
                        }

                        val pinned = projects.filter { it.isPinned && (searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)) }
                        if (pinned.isNotEmpty()) {
                            item {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = tokens.dividerColor)
                                Text("PINNED PROJECTS", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            items(pinned, key = { "pin_${it.id}" }) { proj ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectProject(proj); onDismiss() }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                    Text(proj.name, style = MaterialTheme.typography.bodySmall, color = tokens.strongText)
                                }
                            }
                        }

                        val filteredRecent = recentFiles.filter { searchQuery.isBlank() || it.fileName.contains(searchQuery, ignoreCase = true) }.take(5)
                        if (filteredRecent.isNotEmpty()) {
                            item {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = tokens.dividerColor)
                                Text("RECENT FILES", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            items(filteredRecent, key = { "rf_${it.filePath}" }) { rf ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenRecentFile(rf); onDismiss() }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = tokens.subtleText, modifier = Modifier.size(15.dp))
                                    Text(rf.fileName, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = tokens.strongText)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Floating Bottom Pill Controls: New, Search, Settings (inspired by reference)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(
                            onClick = { onNewProjectClick(); onDismiss() },
                            highlighted = true,
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("drawer_new_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "New project", tint = accent, modifier = Modifier.size(17.dp))
                                Text("New", style = MaterialTheme.typography.labelLarge, color = accent)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassPill(
                                onClick = { onNavigatePrimary(PrimaryDestination.PROJECTS); onDismiss() },
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = "Search workspace", tint = tokens.strongText, modifier = Modifier.size(18.dp))
                            }
                            LiquidGlassPill(
                                onClick = { onNavigateSecondary(SecondaryScreen.SETTINGS); onDismiss() },
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("drawer_settings_pill")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.strongText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

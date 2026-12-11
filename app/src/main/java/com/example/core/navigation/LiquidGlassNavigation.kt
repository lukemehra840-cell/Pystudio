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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardCommandKey
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.database.ProjectEntity
import com.example.core.database.RecentFileEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassSettings
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.firebase.AppRole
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
    HOME("Today", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    LEARN("Learn", Icons.Rounded.School, Icons.Outlined.School, "nav_learn"),
    WORKSPACE("Studio", Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_workspace"),
    CLASSROOM("Classroom", Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_classroom"),
    PROFILE("Profile", Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle, "nav_profile");

    fun labelFor(role: AppRole): String = when (role) {
        AppRole.STUDENT -> label
        AppRole.TEACHER -> when (this) {
            HOME -> "Overview"
            LEARN -> "Classes"
            WORKSPACE -> "Create"
            CLASSROOM -> "Submissions"
            PROFILE -> "Profile"
        }
        AppRole.ADMIN -> when (this) {
            HOME -> "Dashboard"
            LEARN -> "Accounts"
            WORKSPACE -> "Classes"
            CLASSROOM -> "Activity"
            PROFILE -> "Settings"
        }
    }
}

enum class SecondaryScreen {
    NONE,
    EDITOR,
    TERMINAL,
    NOTEBOOK,
    BROWSER,
    SERVERS,
    API_CLIENT,
    SQL_STUDIO,
    PRACTICALS,
    RESOURCES,
    PROGRESS,
    NOTIFICATIONS,
    PACKAGES,
    PDF_VIEWER,
    PERMISSIONS,
    SETTINGS
}

/**
 * Floating Liquid Glass 4.0 capsule bottom navigation bar for the 5 primary destinations:
 * Home, Learn, Workspace, Classroom, and Profile.
 */
@Composable
fun LiquidGlassBottomNavBar(
    selectedDestination: PrimaryDestination,
    hapticEnabled: Boolean,
    onSelect: (PrimaryDestination) -> Unit,
    appRole: AppRole = AppRole.STUDENT,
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
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f)
                )
            }
        }
    }

    val travelDelta = abs(lensPosition.value - targetIndex).coerceIn(0f, 1.5f)
    val stretchFactor = if (settings.reducedMotion) 0f else (travelDelta * 0.42f).coerceIn(0f, 0.42f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        LiquidGlassSurface(
            cornerRadius = 32.dp,
            elevated = true,
            shadowElevation = 12.dp,
            useOpticalGlass = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .testTag("liquid_glass_bottom_nav")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 5.dp, vertical = 5.dp)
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
                                        spring(dampingRatio = 0.72f, stiffness = 400f)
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
                val lensWidthDp = slotWidthDp * (1f + stretchFactor * 0.14f)
                val extraPx = with(density) { (lensWidthDp - slotWidthDp).toPx() } / 2f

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
                            scaleY = 1f - stretchFactor * 0.06f
                        }
                        .liquidSelectionLens(
                            stretch = stretchFactor,
                            isDark = tokens.isDark,
                            accent = accent,
                            reducedTransparency = settings.reducedTransparency
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEach { dest ->
                        val isSelected = dest == selectedDestination
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected && !settings.reducedMotion) 1.07f else 0.96f,
                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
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
                                contentDescription = dest.labelFor(appRole),
                                tint = if (isSelected) accent else tokens.subtleText,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = dest.labelFor(appRole),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) (if (tokens.isDark) Color.White else accent) else tokens.subtleText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Adaptive Navigation Rail for landscape, tablets, foldables, and Samsung DeX.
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
        shadowElevation = 8.dp,
        useOpticalGlass = true,
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
            .width(78.dp)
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
                        .size(width = 64.dp, height = 58.dp)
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
                            tint = if (selected) accent else tokens.subtleText,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) tokens.strongText else tokens.subtleText
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-height Liquid Glass 4.0 vertical sidebar providing one-tap access to every
 * IDE tool, coding academy section, academic module, and system setting.
 */
@Composable
fun LiquidGlassSidebarDrawer(
    visible: Boolean,
    projects: List<ProjectEntity>,
    recentFiles: List<RecentFileEntity>,
    unreadNotificationCount: Int = 0,
    onDismiss: () -> Unit,
    onNavigatePrimary: (PrimaryDestination) -> Unit,
    onNavigateSecondary: (SecondaryScreen) -> Unit,
    onSelectProject: (ProjectEntity) -> Unit,
    onOpenRecentFile: (RecentFileEntity) -> Unit,
    onNewProjectClick: () -> Unit,
    onStartDebug: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    appRole: AppRole = AppRole.STUDENT
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    var searchQuery by remember { mutableStateOf("") }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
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
            animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f)
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { -it },
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(314.dp)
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
                useOpticalGlass = true,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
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
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(10.dp))
                            )
                            Column {
                                Text("PyStudio", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                Text(
                                    when (appRole) {
                                        AppRole.ADMIN -> "Administrator Console"
                                        AppRole.TEACHER -> "Faculty & CS Studio"
                                        AppRole.STUDENT -> "Student Learning Studio"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.subtleText
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("drawer_close_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close sidebar", tint = tokens.subtleText)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search tools, classes, files...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_search_input")
                    )

                    Spacer(Modifier.height(10.dp))

                    val devTools = when (appRole) {
                        AppRole.ADMIN -> listOf(
                            Triple("Admin Dashboard", Icons.Rounded.Home) { onNavigatePrimary(PrimaryDestination.HOME); onDismiss() },
                            Triple("Manage Accounts", Icons.Rounded.Groups) { onNavigatePrimary(PrimaryDestination.LEARN); onDismiss() },
                            Triple("Classes & Sections", Icons.Rounded.School) { onNavigatePrimary(PrimaryDestination.WORKSPACE); onDismiss() },
                            Triple("Activity & Audit", Icons.Rounded.BarChart) { onNavigatePrimary(PrimaryDestination.CLASSROOM); onDismiss() }
                        )
                        AppRole.TEACHER -> listOf(
                            Triple("Teacher Overview", Icons.Rounded.Home) { onNavigatePrimary(PrimaryDestination.HOME); onDismiss() },
                            Triple("My Classes", Icons.Rounded.Groups) { onNavigatePrimary(PrimaryDestination.LEARN); onDismiss() },
                            Triple("Create Content", Icons.Rounded.Add) { onNavigatePrimary(PrimaryDestination.WORKSPACE); onDismiss() },
                            Triple("Review Submissions", Icons.Rounded.Assignment) { onNavigatePrimary(PrimaryDestination.CLASSROOM); onDismiss() },
                            Triple("Python Code Editor", Icons.Rounded.Code) { onNavigateSecondary(SecondaryScreen.EDITOR); onDismiss() },
                            Triple("Terminal & REPL", Icons.Rounded.Terminal) { onNavigateSecondary(SecondaryScreen.TERMINAL); onDismiss() },
                            Triple("SQL Studio", Icons.Rounded.Storage) { onNavigateSecondary(SecondaryScreen.SQL_STUDIO); onDismiss() }
                        )
                        AppRole.STUDENT -> listOf(
                            Triple("Today", Icons.Rounded.Home) { onNavigatePrimary(PrimaryDestination.HOME); onDismiss() },
                            Triple("Studio & Projects", Icons.Rounded.Folder) { onNavigatePrimary(PrimaryDestination.WORKSPACE); onDismiss() },
                            Triple("Python Code Editor", Icons.Rounded.Code) { onNavigateSecondary(SecondaryScreen.EDITOR); onDismiss() },
                            Triple("Terminal & Python REPL", Icons.Rounded.Terminal) { onNavigateSecondary(SecondaryScreen.TERMINAL); onDismiss() },
                            Triple("SQL Studio (SQLite)", Icons.Rounded.Storage) { onNavigateSecondary(SecondaryScreen.SQL_STUDIO); onDismiss() },
                            Triple("Web Browser Preview", Icons.Rounded.Language) { onNavigateSecondary(SecondaryScreen.BROWSER); onDismiss() },
                            Triple("Localhost Servers", Icons.Rounded.Dns) { onNavigateSecondary(SecondaryScreen.SERVERS); onDismiss() },
                            Triple("REST API Client", Icons.Rounded.Http) { onNavigateSecondary(SecondaryScreen.API_CLIENT); onDismiss() },
                            Triple("Debugger", Icons.Rounded.BugReport) { onStartDebug(); onDismiss() },
                            Triple("Package Inventory", Icons.Rounded.Inventory2) { onNavigateSecondary(SecondaryScreen.PACKAGES); onDismiss() }
                        )
                    }.filter { searchQuery.isBlank() || it.first.contains(searchQuery, ignoreCase = true) }

                    val learningTools = when (appRole) {
                        AppRole.ADMIN -> listOf(
                            Triple("Permissions & Privacy", Icons.Rounded.Security) { onNavigateSecondary(SecondaryScreen.PERMISSIONS); onDismiss() },
                            Triple("Settings & Themes", Icons.Rounded.Settings) { onNavigateSecondary(SecondaryScreen.SETTINGS); onDismiss() }
                        )
                        AppRole.TEACHER -> listOf(
                            Triple("Digital Practical File", Icons.Rounded.Assignment) { onNavigateSecondary(SecondaryScreen.PRACTICALS); onDismiss() },
                            Triple("Resource Library", Icons.Rounded.LibraryBooks) { onNavigateSecondary(SecondaryScreen.RESOURCES); onDismiss() },
                            Triple(
                                if (unreadNotificationCount > 0) "Notifications ($unreadNotificationCount)" else "Notifications",
                                Icons.Rounded.Notifications
                            ) { onNavigateSecondary(SecondaryScreen.NOTIFICATIONS); onDismiss() },
                            Triple("Permissions & Privacy", Icons.Rounded.Security) { onNavigateSecondary(SecondaryScreen.PERMISSIONS); onDismiss() },
                            Triple("Settings & Themes", Icons.Rounded.Settings) { onNavigateSecondary(SecondaryScreen.SETTINGS); onDismiss() }
                        )
                        AppRole.STUDENT -> listOf(
                            Triple("Coding Academy & Class XI/XII", Icons.Rounded.School) { onNavigatePrimary(PrimaryDestination.LEARN); onDismiss() },
                            Triple("Classroom & Assignments", Icons.Rounded.Groups) { onNavigatePrimary(PrimaryDestination.CLASSROOM); onDismiss() },
                            Triple("Digital Practical Notebook", Icons.Rounded.Assignment) { onNavigateSecondary(SecondaryScreen.PRACTICALS); onDismiss() },
                            Triple("Resource Library & Viva Q&A", Icons.Rounded.LibraryBooks) { onNavigateSecondary(SecondaryScreen.RESOURCES); onDismiss() },
                            Triple("Progress Analytics", Icons.Rounded.BarChart) { onNavigateSecondary(SecondaryScreen.PROGRESS); onDismiss() },
                            Triple("Coding Notes & Mistakes", Icons.Rounded.MenuBook) { onNavigateSecondary(SecondaryScreen.NOTEBOOK); onDismiss() },
                            Triple(
                                if (unreadNotificationCount > 0) "Notifications ($unreadNotificationCount)" else "Notifications Inbox",
                                Icons.Rounded.Notifications
                            ) { onNavigateSecondary(SecondaryScreen.NOTIFICATIONS); onDismiss() },
                            Triple("AI Study Helper", Icons.Rounded.AutoAwesome) { onDismiss(); onOpenAiAssistant() },
                            Triple("Command Palette", Icons.Rounded.KeyboardCommandKey) { onDismiss(); onOpenCommandPalette() },
                            Triple("Permissions & Privacy", Icons.Rounded.Security) { onNavigateSecondary(SecondaryScreen.PERMISSIONS); onDismiss() },
                            Triple("Settings & Themes", Icons.Rounded.Settings) { onNavigateSecondary(SecondaryScreen.SETTINGS); onDismiss() }
                        )
                    }.filter { searchQuery.isBlank() || it.first.contains(searchQuery, ignoreCase = true) }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (devTools.isNotEmpty()) {
                            item {
                                Text(
                                    "DEVELOPER STUDIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.subtleText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            items(devTools) { (title, icon, action) ->
                                DrawerRowItem(title = title, icon = icon, tint = accent, textColor = tokens.strongText, onClick = action)
                            }
                        }

                        if (learningTools.isNotEmpty()) {
                            item {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = tokens.dividerColor)
                                Text(
                                    "ACADEMY & CLASSROOM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.subtleText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            items(learningTools) { (title, icon, action) ->
                                DrawerRowItem(title = title, icon = icon, tint = accent, textColor = tokens.strongText, onClick = action)
                            }
                        }

                        val pinned = projects.filter { it.isPinned && (searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)) }
                        if (pinned.isNotEmpty()) {
                            item {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = tokens.dividerColor)
                                Text("PINNED PROJECTS", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            items(pinned, key = { "pin_${it.id}" }) { proj ->
                                DrawerRowItem(title = proj.name, icon = Icons.Rounded.PushPin, tint = accent, textColor = tokens.strongText) {
                                    onSelectProject(proj); onDismiss()
                                }
                            }
                        }

                        val filteredRecent = recentFiles.filter { searchQuery.isBlank() || it.fileName.contains(searchQuery, ignoreCase = true) }.take(4)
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
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = tokens.subtleText, modifier = Modifier.size(16.dp))
                                    Text(rf.fileName, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = tokens.strongText)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(
                            onClick = { onNewProjectClick(); onDismiss() },
                            highlighted = true,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("drawer_new_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "New project", tint = accent, modifier = Modifier.size(18.dp))
                                Text("New Project", style = MaterialTheme.typography.labelLarge, color = accent)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassPill(
                                onClick = { onNavigatePrimary(PrimaryDestination.PROFILE); onDismiss() },
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = "Profile", tint = tokens.strongText, modifier = Modifier.size(20.dp))
                            }
                            LiquidGlassPill(
                                onClick = { onNavigateSecondary(SecondaryScreen.SETTINGS); onDismiss() },
                                modifier = Modifier
                                    .size(46.dp)
                                    .testTag("drawer_settings_pill")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.strongText, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerRowItem(
    title: String,
    icon: ImageVector,
    tint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = textColor)
    }
}

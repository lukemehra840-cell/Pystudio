package com.example.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.database.AcademyStatsEntity
import com.example.core.database.ProjectEntity
import com.example.core.database.RecentFileEntity
import com.example.core.database.RunHistoryEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassSettings
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.glass.LiquidGlassCard
import java.util.Calendar

/**
 * Redesigned Apple Music-inspired editorial Home screen for PyStudio 2.0.
 * Features Pure Black AMOLED / Pure White canvas, large editorial headings,
 * 4 medium-to-large illustrated action cards, quick tools strip, continue last project,
 * recent files, classroom status, and real progress summary.
 */
@Composable
fun HomeDashboardScreen(
    userName: String,
    academicTrack: String,
    unreadNotifications: Int,
    projects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    recentFiles: List<RecentFileEntity>,
    recentRuns: List<RunHistoryEntity>,
    academyStats: AcademyStatsEntity,
    completedLessonsCount: Int,
    totalLessonsCount: Int,
    enrolledClassroomCount: Int,
    onContinueProject: (ProjectEntity) -> Unit,
    onRunProject: (ProjectEntity) -> Unit,
    onOpenRecentFile: (RecentFileEntity) -> Unit,
    onNewProjectClick: () -> Unit,
    onOpenWorkspace: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenSqlStudio: () -> Unit,
    onOpenLearning: () -> Unit,
    onOpenClassroom: () -> Unit,
    onOpenPracticals: () -> Unit,
    onOpenResources: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenServers: () -> Unit,
    onOpenApiClient: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val trackBadge = when (academicTrack) {
        "CLASS_VI_X" -> "Class VI–X Foundations"
        "CLASS_XI" -> "Class XI Computer Science"
        "CLASS_XII" -> "Class XII Computer Science"
        "IP" -> "Informatics Practices"
        "COLLEGE" -> "College CS Track"
        else -> "Independent Developer"
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("home_dashboard_screen")
    ) {
        // Editorial Top Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.size(48.dp).testTag("home_drawer_button")
                        ) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open sidebar", tint = tokens.strongText)
                        }
                        Image(
                            painter = painterResource(id = R.drawable.pystudio_user_logo),
                            contentDescription = "PyStudio logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Text("PyStudio", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenCommandPalette,
                            modifier = Modifier.size(48.dp).testTag("home_search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search & Command Palette", tint = tokens.strongText)
                        }
                        Box {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.size(48.dp).testTag("home_notifications_button")
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = tokens.strongText)
                            }
                            if (unreadNotifications > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 10.dp, end = 10.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF375F))
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier.size(48.dp).testTag("home_profile_button")
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = "Profile & Account", tint = accent)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "$greeting, ${userName.substringBefore(" ").ifBlank { "Developer" }}",
                        style = MaterialTheme.typography.displaySmall,
                        color = tokens.strongText
                    )
                    Text(
                        text = "$trackBadge • Offline Python 3.12 & Web Studio",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.subtleText
                    )
                }
            }
        }

        // Today's Learning Goal & Daily Challenge (Apple Editorial Cards)
        item {
            val dailyTarget = 60
            val goalProgress = (academyStats.xp % dailyTarget).toFloat() / dailyTarget.toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Today's Learning Goal", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                Text(
                                    text = "${academyStats.streakDays} day streak • ${academyStats.xp} XP • $completedLessonsCount/$totalLessonsCount lessons",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.subtleText
                                )
                            }
                            Text(
                                text = "${(goalProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                        LinearProgressIndicator(
                            progress = { goalProgress.coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = accent,
                            trackColor = tokens.dividerColor
                        )
                    }
                }

                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLearning)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("DAILY CODING CHALLENGE", style = MaterialTheme.typography.labelSmall, color = accent)
                            Text("Practice loops, functions & logic", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                            Text("Tap to solve today's interactive exercise in Python 3.12", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Start challenge", tint = accent)
                        }
                    }
                }
            }
        }

        // 4 Medium-to-Large Illustrated Primary Action Cards (2×2 grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorialActionCard(
                        title = "New Project",
                        subtitle = "Python, Web, or SQLite template",
                        imageRes = R.drawable.img_card_new_project_1796972870012,
                        icon = Icons.Rounded.CreateNewFolder,
                        testTag = "home_card_new_project",
                        onClick = onNewProjectClick,
                        modifier = Modifier.weight(1f)
                    )
                    EditorialActionCard(
                        title = "Start Learning",
                        subtitle = "$totalLessonsCount interactive lessons",
                        imageRes = R.drawable.img_card_academy_1796972868813,
                        icon = Icons.Rounded.School,
                        testTag = "home_card_start_learning",
                        onClick = onOpenLearning,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorialActionCard(
                        title = "Open Workspace",
                        subtitle = "${projects.size} local projects",
                        imageRes = R.drawable.img_card_workspace_1796972890079,
                        icon = Icons.Rounded.FolderOpen,
                        testTag = "home_card_workspace",
                        onClick = onOpenWorkspace,
                        modifier = Modifier.weight(1f)
                    )
                    EditorialActionCard(
                        title = "Continue Learning",
                        subtitle = "$completedLessonsCount completed • ${academyStats.xp} XP",
                        imageRes = R.drawable.img_onboarding_studio_1796972863777,
                        icon = Icons.Rounded.PlayArrow,
                        testTag = "home_card_continue_learning",
                        onClick = onOpenLearning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Tools Shelf
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Quick Tools", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    QuickToolPill("Python Editor", Icons.Rounded.Code, "quick_tool_editor", onOpenEditor)
                    QuickToolPill("SQL Studio", Icons.Rounded.Storage, "quick_tool_sql", onOpenSqlStudio)
                    QuickToolPill("Terminal", Icons.Rounded.Terminal, "quick_tool_terminal", onOpenTerminal)
                    QuickToolPill("Browser 2.0", Icons.Rounded.Language, "quick_tool_browser", onOpenBrowser)
                    QuickToolPill("Localhost", Icons.Rounded.Dns, "quick_tool_servers", onOpenServers)
                    QuickToolPill("API Client", Icons.Rounded.Http, "quick_tool_api", onOpenApiClient)
                    QuickToolPill("Practicals", Icons.Rounded.Assignment, "quick_tool_practicals", onOpenPracticals)
                    QuickToolPill("Resources", Icons.Rounded.LibraryBooks, "quick_tool_resources", onOpenResources)
                    QuickToolPill("AI Helper", Icons.Rounded.AutoAwesome, "quick_tool_ai", onOpenAiAssistant)
                }
            }
        }

        // Continue Last Project
        if (activeProject != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Continue Coding", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                    LiquidGlassCard(
                        elevated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onContinueProject(activeProject) }
                            .testTag("home_continue_project_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(activeProject.template.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                                Text(activeProject.name, style = MaterialTheme.typography.headlineSmall, color = tokens.strongText)
                                Text(
                                    "Entry: ${activeProject.entryFile}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = tokens.subtleText
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                        .clickable { onRunProject(activeProject) }
                                        .testTag("home_run_active_project")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Run project", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Learning Progress & Classroom Activity Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Learning & Classroom", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                val progressFraction = if (totalLessonsCount > 0) {
                    (completedLessonsCount.toFloat() / totalLessonsCount.toFloat()).coerceIn(0f, 1f)
                } else 0f

                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenProgress)
                        .testTag("home_progress_summary_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.BarChart, contentDescription = null, tint = accent)
                                Text("Real Progress", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                            }
                            Text("${(progressFraction * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = accent)
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = accent,
                            trackColor = tokens.dividerColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = "$completedLessonsCount of $totalLessonsCount lessons completed • ${academyStats.todayXp}/${academyStats.dailyGoalXp} daily XP • ${recentRuns.size} runs logged",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                    }
                }

                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenClassroom)
                        .testTag("home_classroom_activity_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.14f))
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Classroom Hub", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                            Text(
                                text = if (enrolledClassroomCount > 0) {
                                    "$enrolledClassroomCount active classroom(s) • View lessons, assignments & doubts"
                                } else {
                                    "Join with a teacher code or explore Class XI & XII CS offline"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                        }
                    }
                }
            }
        }

        // Recently Opened Files Shelf
        if (recentFiles.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Recent Files", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recentFiles.take(8), key = { it.filePath }) { rf ->
                            LiquidGlassCard(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .width(172.dp)
                                    .clickable { onOpenRecentFile(rf) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text(
                                            text = rf.fileName,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = tokens.strongText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text("Tap to edit", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialActionCard(
    title: String,
    subtitle: String,
    imageRes: Int,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val settings = LocalGlassSettings.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !settings.reducedMotion) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "cardScale"
    )

    Box(
        modifier = modifier
            .height(164.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(22.dp))
            .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(22.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .testTag(testTag)
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.14f),
                            Color.Black.copy(alpha = 0.48f),
                            Color.Black.copy(alpha = 0.86f)
                        )
                    )
                )
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.45f))
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickToolPill(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.surfaceGlass)
            .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = tokens.strongText)
    }
}

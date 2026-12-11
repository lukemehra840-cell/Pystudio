package com.example.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.KeyboardCommandKey
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.database.ProjectEntity
import com.example.core.database.RecentFileEntity
import com.example.core.database.RunHistoryEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassPill
import com.example.core.glass.LiquidGlassSurface

@Composable
fun HomeDashboardScreen(
    projects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    recentFiles: List<RecentFileEntity>,
    recentRuns: List<RunHistoryEntity>,
    completedLessonsCount: Int,
    totalLessonsCount: Int,
    stdlibModuleCount: Int,
    onContinueProject: (ProjectEntity) -> Unit,
    onRunProject: (ProjectEntity) -> Unit,
    onQuickRunSnippet: (String) -> Unit,
    onOpenRecentFile: (RecentFileEntity) -> Unit,
    onNewProjectClick: () -> Unit,
    onNewFileClick: () -> Unit,
    onImportZipClick: () -> Unit,
    onOpenLearning: () -> Unit,
    onOpenNotebook: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenServers: () -> Unit,
    onOpenApiClient: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenPackages: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    var quickCode by remember { mutableStateOf("import math\nprint('Hello, World!')\nprint('sqrt(144) =', math.sqrt(144))") }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("home_dashboard_list")
        ) {
            // Minimal Glass Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("home_drawer_button")) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open navigation drawer", tint = tokens.strongText)
                        }
                        Image(
                            painter = painterResource(id = R.drawable.pystudio_user_logo),
                            contentDescription = stringResource(R.string.desc_app_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.75.dp, tokens.borderTop, RoundedCornerShape(10.dp))
                        )
                        Column {
                            Text("PyStudio", style = MaterialTheme.typography.headlineSmall, color = tokens.strongText)
                            Text("Python 3.12 • Universal Web Studio", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassPill(
                            onClick = onOpenCommandPalette,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("home_command_palette_button")
                        ) {
                            Icon(Icons.Rounded.KeyboardCommandKey, contentDescription = "Command Palette", tint = accent, modifier = Modifier.size(18.dp))
                        }
                        LiquidGlassPill(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("home_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.strongText, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }

            // Continue Active Project Hero Capsule
            if (activeProject != null) {
                item {
                    LiquidGlassSurface(
                        cornerRadius = 20.dp,
                        elevated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("continue_project_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(syntax.terminalSuccess))
                                    Text("ACTIVE WORKSPACE", style = MaterialTheme.typography.labelSmall, color = accent)
                                }
                                Text(activeProject.entryFile, style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = activeProject.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = tokens.strongText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeProject.template,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LiquidGlassPill(
                                    onClick = { onContinueProject(activeProject) },
                                    highlighted = true,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("continue_editor_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Code, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                                        Text("Open Editor", style = MaterialTheme.typography.labelLarge, color = accent)
                                    }
                                }
                                LiquidGlassPill(
                                    onClick = { onRunProject(activeProject) },
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("continue_run_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = tokens.strongText, modifier = Modifier.size(18.dp))
                                        Text("Run", style = MaterialTheme.typography.labelLarge, color = tokens.strongText)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compact Action Pills Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactActionChip(Icons.Rounded.CreateNewFolder, "New Project", onNewProjectClick, Modifier.testTag("quick_new_project"))
                    CompactActionChip(Icons.Rounded.NoteAdd, "New File", onNewFileClick, Modifier.testTag("quick_new_file"))
                    CompactActionChip(Icons.Rounded.Language, "Web Preview", onOpenBrowser, Modifier.testTag("quick_web_preview"))
                    CompactActionChip(Icons.Rounded.Dns, "Live Server", onOpenServers, Modifier.testTag("quick_live_server"))
                    CompactActionChip(Icons.Rounded.Http, "API Client", onOpenApiClient, Modifier.testTag("quick_api_client"))
                    CompactActionChip(Icons.Rounded.School, "Academy", onOpenLearning, Modifier.testTag("quick_academy"))
                    CompactActionChip(Icons.Rounded.MenuBook, "Notebook", onOpenNotebook, Modifier.testTag("quick_notebook"))
                    CompactActionChip(Icons.Rounded.FolderZip, "Import ZIP", onImportZipClick, Modifier.testTag("quick_import_zip"))
                }
            }

            // Quick Python Execute Scratchpad
            item {
                LiquidGlassSurface(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text("Quick Python Run", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            }
                            LiquidGlassPill(
                                onClick = { onQuickRunSnippet(quickCode) },
                                highlighted = true,
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("quick_run_execute")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Execute snippet", tint = accent, modifier = Modifier.size(15.dp))
                                    Text("Execute", style = MaterialTheme.typography.labelMedium, color = accent)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = quickCode,
                            onValueChange = { quickCode = it },
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = tokens.strongText),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_run_input")
                        )
                    }
                }
            }

            // Compact Status & Learning Progress Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassSurface(
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenPackages() }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("RUNTIME", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
                            Spacer(Modifier.height(4.dp))
                            Text("CPython 3.12", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                            Text("$stdlibModuleCount offline modules", style = MaterialTheme.typography.bodySmall, color = accent)
                        }
                    }
                    LiquidGlassSurface(
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenLearning() }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("ACADEMY", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
                            Spacer(Modifier.height(4.dp))
                            Text("$completedLessonsCount / $totalLessonsCount lessons", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = {
                                    if (totalLessonsCount > 0) completedLessonsCount.toFloat() / totalLessonsCount else 0f
                                },
                                color = accent,
                                trackColor = tokens.dividerColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }

            // Pinned & Recent Projects
            if (projects.isNotEmpty()) {
                item {
                    Text("Workspaces", style = MaterialTheme.typography.titleMedium, color = tokens.strongText, modifier = Modifier.padding(top = 4.dp))
                }
                items(projects.take(6), key = { it.id }) { proj ->
                    LiquidGlassSurface(
                        cornerRadius = 14.dp,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onContinueProject(proj) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    if (proj.isPinned) {
                                        Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = accent, modifier = Modifier.size(13.dp))
                                    }
                                    Text(proj.name, style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                                }
                                Text("${proj.template} • ${proj.entryFile}", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                            }
                            IconButton(onClick = { onRunProject(proj) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Run ${proj.name}", tint = accent)
                            }
                        }
                    }
                }
            }

            // Recent Files
            if (recentFiles.isNotEmpty()) {
                item {
                    Text("Recent Files", style = MaterialTheme.typography.titleMedium, color = tokens.strongText, modifier = Modifier.padding(top = 4.dp))
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentFiles.take(8).forEach { rf ->
                            LiquidGlassPill(onClick = { onOpenRecentFile(rf) }, modifier = Modifier.height(36.dp)) {
                                Text(
                                    text = rf.fileName,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = tokens.strongText,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Recent Execution Activity
            if (recentRuns.isNotEmpty()) {
                item {
                    Text("Recent Activity", style = MaterialTheme.typography.titleMedium, color = tokens.strongText, modifier = Modifier.padding(top = 4.dp))
                }
                items(recentRuns.take(4), key = { it.id }) { run ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surfaceGlass)
                            .border(0.5.dp, tokens.dividerColor, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${run.projectName} / ${run.fileName}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = tokens.strongText)
                        Text(
                            text = if (run.exitCode == 0) "OK • ${run.durationMs}ms" else "ERR ${run.exitCode}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = if (run.exitCode == 0) syntax.terminalSuccess else syntax.terminalError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    LiquidGlassPill(
        onClick = onClick,
        modifier = modifier.height(40.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = tokens.strongText)
        }
    }
}

package com.example.feature.projects

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.ProjectEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.glass.LiquidGlassPill
import com.example.core.glass.LiquidGlassSurface
import com.example.core.storage.ProjectSearchHit
import com.example.core.storage.ProjectTemplate
import com.example.core.storage.WorkspaceFileNode

@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    fileTree: List<WorkspaceFileNode>,
    searchHits: List<ProjectSearchHit>,
    onSelectProject: (ProjectEntity) -> Unit,
    onCreateProject: (name: String, template: ProjectTemplate) -> Unit,
    onTogglePinProject: (ProjectEntity) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onExportZip: (ProjectEntity) -> Unit,
    onImportZip: () -> Unit,
    onOpenFile: (path: String, line: Int?) -> Unit,
    onCreateFile: (name: String) -> Unit,
    onCreateFolder: (name: String) -> Unit,
    onRenameFile: (path: String, newName: String) -> Unit,
    onDuplicateFile: (path: String) -> Unit,
    onDeleteFile: (path: String) -> Unit,
    onSearchProject: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current

    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<WorkspaceFileNode?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    val flattenedNodes = remember(fileTree) { flattenNodes(fileTree) }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 12.dp)
        ) {
            // Top Glass Header
            LiquidGlassSurface(
                cornerRadius = 16.dp,
                elevated = true,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open sidebar", tint = tokens.strongText)
                        }
                        Column {
                            Text("Projects & Explorer", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            Text(activeProject?.name ?: "No active workspace", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showSearch = !showSearch }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search in project", tint = if (showSearch) accent else tokens.subtleText, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onImportZip) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = "Import ZIP", tint = tokens.subtleText, modifier = Modifier.size(20.dp))
                        }
                        LiquidGlassPill(
                            onClick = { showNewProjectDialog = true },
                            highlighted = true,
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("projects_new_button")
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, contentDescription = "New project", tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("New", style = MaterialTheme.typography.labelMedium, color = accent)
                            }
                        }
                    }
                }
            }

            // Project Switcher Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                projects.forEach { proj ->
                    val selected = proj.id == activeProject?.id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                            .border(0.75.dp, if (selected) accent.copy(alpha = 0.55f) else tokens.dividerColor, RoundedCornerShape(12.dp))
                            .clickable { onSelectProject(proj) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        if (proj.isPinned) Icon(Icons.Rounded.PushPin, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
                        Text(proj.name, style = MaterialTheme.typography.labelLarge, color = if (selected) tokens.strongText else tokens.subtleText)
                    }
                }
            }

            // Active Project Action Bar
            if (activeProject != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallWorkspacePill(Icons.Rounded.NoteAdd, "File", { showNewFileDialog = true }, Modifier.testTag("workspace_new_file"))
                    SmallWorkspacePill(Icons.Rounded.CreateNewFolder, "Folder", { showNewFolderDialog = true })
                    SmallWorkspacePill(Icons.Rounded.PushPin, if (activeProject.isPinned) "Unpin" else "Pin", { onTogglePinProject(activeProject) })
                    SmallWorkspacePill(Icons.Rounded.FolderZip, "Export ZIP", { onExportZip(activeProject) })
                    if (projects.size > 1) {
                        SmallWorkspacePill(Icons.Rounded.Delete, "Delete", { onDeleteProject(activeProject) })
                    }
                }
            }

            // Project-wide Search Bar
            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearchProject(it)
                    },
                    placeholder = { Text("Search across project files...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            }

            // File Explorer List or Search Results
            LazyColumn(
                contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (showSearch && searchQuery.isNotBlank()) {
                    if (searchHits.isEmpty()) {
                        item { Text("No matches found for \"$searchQuery\".", color = tokens.subtleText, modifier = Modifier.padding(12.dp)) }
                    } else {
                        items(searchHits) { hit ->
                            LiquidGlassSurface(
                                cornerRadius = 12.dp,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenFile(hit.filePath, hit.lineNumber) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${hit.fileName}:${hit.lineNumber}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = accent)
                                    Text(hit.preview, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = tokens.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                } else {
                    items(flattenedNodes, key = { it.path }) { node ->
                        LiquidGlassSurface(
                            cornerRadius = 12.dp,
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (node.depth * 14).dp)
                                .clickable {
                                    if (!node.isDirectory) onOpenFile(node.path, null)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (node.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = if (node.isDirectory || node.name.endsWith(".py")) accent else tokens.subtleText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = node.name,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = if (node.isDirectory) FontWeight.SemiBold else FontWeight.Normal,
                                            color = tokens.strongText
                                        )
                                        if (!node.isDirectory) {
                                            Text("${node.sizeBytes} bytes", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
                                        }
                                    }
                                }
                                Row {
                                    IconButton(onClick = { renameTarget = node }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = tokens.subtleText, modifier = Modifier.size(16.dp))
                                    }
                                    if (!node.isDirectory) {
                                        IconButton(onClick = { onDuplicateFile(node.path) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = tokens.subtleText, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    IconButton(onClick = { onDeleteFile(node.path) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = tokens.subtleText, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onCreate = { name, tpl ->
                onCreateProject(name, tpl)
                showNewProjectDialog = false
            }
        )
    }

    if (showNewFileDialog) {
        SingleNameDialog(
            title = "New File",
            placeholder = "script.py",
            onDismiss = { showNewFileDialog = false },
            onConfirm = { name ->
                onCreateFile(if (name.contains('.')) name else "$name.py")
                showNewFileDialog = false
            }
        )
    }

    if (showNewFolderDialog) {
        SingleNameDialog(
            title = "New Folder",
            placeholder = "utils",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name ->
                onCreateFolder(name)
                showNewFolderDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        SingleNameDialog(
            title = "Rename ${target.name}",
            initial = target.name,
            placeholder = "new_name.py",
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                onRenameFile(target.path, newName)
                renameTarget = null
            }
        )
    }
}

private fun flattenNodes(nodes: List<WorkspaceFileNode>): List<WorkspaceFileNode> {
    val out = mutableListOf<WorkspaceFileNode>()
    for (n in nodes) {
        out.add(n)
        if (n.isDirectory) out.addAll(flattenNodes(n.children))
    }
    return out
}

@Composable
private fun SmallWorkspacePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    LiquidGlassPill(onClick = onClick, modifier = modifier.height(34.dp)) {
        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = tokens.strongText)
        }
    }
}

@Composable
fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, ProjectTemplate) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(ProjectTemplate.MULTI_MODULE) }
    val accent = LocalAccentColor.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Python Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project name") },
                    placeholder = { Text("my_python_app") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Template", style = MaterialTheme.typography.labelMedium)
                ProjectTemplate.entries.forEach { tpl ->
                    val isSel = tpl == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) accent.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent)
                            .border(0.75.dp, if (isSel) accent else androidx.compose.ui.graphics.Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .clickable { selected = tpl }
                            .padding(10.dp)
                    ) {
                        Column {
                            Text(tpl.title, style = MaterialTheme.typography.titleSmall)
                            Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name.ifBlank { "Python_Lab" }, selected) }) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SingleNameDialog(
    title: String,
    placeholder: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var input by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { if (input.isNotBlank()) onConfirm(input.trim()) }) { Text("Confirm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

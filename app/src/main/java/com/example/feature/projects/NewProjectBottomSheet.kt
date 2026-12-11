package com.example.feature.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.storage.ProjectTemplate
import com.example.core.ui.PyStudioExpandableBottomSheet
import com.example.core.ui.SheetDetent

/**
 * Native expandable bottom sheet for creating genuinely functional starter projects
 * (Python, Web, SQLite, Empty, or Import ZIP), with honest notes on unsupported server runtimes.
 */
@Composable
fun NewProjectBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, template: ProjectTemplate) -> Unit,
    onImportZip: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current

    var projectName by remember(visible) { mutableStateOf("") }
    var selectedCategory by remember(visible) { mutableStateOf("All") }
    var selectedTemplate by remember(visible) { mutableStateOf(ProjectTemplate.STARTER) }

    val categories = listOf("All", "Python", "Web", "SQL", "Other")
    val templates = remember(selectedCategory) {
        if (selectedCategory == "All") ProjectTemplate.entries
        else ProjectTemplate.entries.filter { it.category == selectedCategory }
    }

    PyStudioExpandableBottomSheet(
        visible = visible,
        title = "New Project",
        subtitle = "Every starter template generates real, runnable code offline.",
        initialDetent = SheetDetent.EXPANDED,
        availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED, SheetDetent.FULL_SCREEN),
        onDismiss = onDismiss,
        testTagName = "new_project_bottom_sheet"
    ) {
        OutlinedTextField(
            value = projectName,
            onValueChange = { projectName = it },
            label = { Text("Project name") },
            placeholder = { Text(selectedTemplate.title) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_project_name_input")
        )

        Spacer(Modifier.height(12.dp))

        // Category filters
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            categories.forEach { cat ->
                val active = selectedCategory == cat
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) accent else tokens.surfaceGlass)
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color.White else tokens.strongText
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(templates, key = { it.name }) { tpl ->
                val selected = selectedTemplate == tpl
                val icon = when (tpl.category) {
                    "Web" -> Icons.Rounded.Language
                    "SQL" -> Icons.Rounded.Storage
                    else -> Icons.Rounded.Code
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) accent.copy(alpha = 0.14f) else tokens.surfaceGlass)
                        .border(
                            width = if (selected) 1.25.dp else 0.75.dp,
                            color = if (selected) accent else tokens.dividerColor,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { selectedTemplate = tpl }
                        .padding(14.dp)
                        .testTag("template_${tpl.name}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f))
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tpl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = tokens.strongText)
                        Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                        Text("${tpl.runtimeLabel} • ${tpl.entryFile}", style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = accent)
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.surfaceGlass)
                        .padding(12.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = tokens.subtleText, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Runtime note: Offline Python 3.12, HTML/CSS/JS Localhost Live Server, and on-device SQLite run natively here. Server frameworks like Flask, FastAPI, Node.js, or Jupyter require a desktop/container runtime and are not simulated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.subtleText
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onImportZip()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("new_project_import_zip")
            ) {
                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Import ZIP")
            }

            Button(
                onClick = {
                    val finalName = projectName.trim().ifBlank { selectedTemplate.title }
                    onCreate(finalName, selectedTemplate)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("new_project_create_btn")
            ) {
                Text("Create Project", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

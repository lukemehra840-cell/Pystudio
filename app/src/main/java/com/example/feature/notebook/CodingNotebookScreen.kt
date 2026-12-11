package com.example.feature.notebook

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.NotebookNoteEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassCard
import com.example.core.glass.LiquidGlassPill

private val NOTE_CATEGORIES = listOf("All", "Note", "Snippet", "Flashcard", "Mistake")
private val NOTE_LANGUAGES = listOf("Python", "HTML", "CSS", "JavaScript", "SQL", "General")

@Composable
fun CodingNotebookScreen(
    notes: List<NotebookNoteEntity>,
    onSaveNote: (NotebookNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onOpenSnippetInEditor: (fileName: String, code: String) -> Unit,
    onBack: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var revealedFlashcards by remember { mutableStateOf(setOf<Long>()) }

    val filteredNotes = remember(notes, searchQuery, selectedCategory) {
        notes.filter { note ->
            val catOk = selectedCategory == "All" || note.category.equals(selectedCategory, ignoreCase = true)
            val qOk = searchQuery.isBlank() ||
                note.title.contains(searchQuery, ignoreCase = true) ||
                note.content.contains(searchQuery, ignoreCase = true) ||
                note.codeSnippet.contains(searchQuery, ignoreCase = true) ||
                note.language.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .padding(horizontal = 14.dp)
                .testTag("coding_notebook_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPill(
                    onClick = onBack,
                    modifier = Modifier.size(44.dp).testTag("notebook_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Coding Notebook", style = MaterialTheme.typography.titleLarge, color = tokens.strongText)
                    Text("Notes, Snippets, Flashcards & Mistake Log", style = MaterialTheme.typography.labelMedium, color = tokens.subtleText)
                }
                LiquidGlassPill(
                    onClick = { showCreateDialog = true },
                    highlighted = true,
                    modifier = Modifier.height(40.dp).testTag("notebook_add_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New note", tint = accent, modifier = Modifier.size(16.dp))
                        Text("New", style = MaterialTheme.typography.labelLarge, color = accent)
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search notes, code snippets, or mistakes...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("notebook_search_input")
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NOTE_CATEGORIES.forEach { cat ->
                    val sel = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) accent.copy(alpha = 0.2f) else tokens.surfaceGlass)
                            .border(0.75.dp, if (sel) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(cat, fontSize = 11.sp, color = if (sel) accent else tokens.strongText, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filteredNotes.isEmpty()) {
                    item {
                        LiquidGlassCard {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = accent)
                                Text("No notes match this filter. Tap + New to capture a snippet or flashcard.", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                            }
                        }
                    }
                } else {
                    items(filteredNotes, key = { it.id }) { note ->
                        val isFlashcard = note.category.equals("Flashcard", ignoreCase = true)
                        val isRevealed = note.id in revealedFlashcards
                        val catColor = when (note.category) {
                            "Mistake" -> Color(0xFFEF4444)
                            "Flashcard" -> Color(0xFFA855F7)
                            "Snippet" -> Color(0xFF10B981)
                            else -> accent
                        }
                        LiquidGlassCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(catColor.copy(alpha = 0.18f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(note.category, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = catColor)
                                        }
                                        Text(note.language, fontSize = 11.sp, color = tokens.subtleText)
                                    }
                                    IconButton(
                                        onClick = { onDeleteNote(note.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = tokens.subtleText, modifier = Modifier.size(16.dp))
                                    }
                                }

                                Text(note.title, style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                                if (isFlashcard && !isRevealed) {
                                    LiquidGlassPill(
                                        onClick = { revealedFlashcards = revealedFlashcards + note.id },
                                        highlighted = true,
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                                            Text("Reveal Flashcard Answer", fontSize = 11.sp, color = accent)
                                        }
                                    }
                                } else {
                                    Text(note.content, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                                    if (note.codeSnippet.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(syntax.editorBackground)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                note.codeSnippet,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.5.sp,
                                                color = syntax.plainText
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            LiquidGlassPill(
                                                onClick = {
                                                    val ext = when (note.language.lowercase()) {
                                                        "html" -> "html"
                                                        "css" -> "css"
                                                        "javascript" -> "js"
                                                        "sql" -> "sql"
                                                        else -> "py"
                                                    }
                                                    val safe = note.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(20).ifBlank { "snippet" }
                                                    onOpenSnippetInEditor("${safe}.$ext", note.codeSnippet)
                                                },
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Rounded.Code, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                                    Text("Open in Editor", fontSize = 11.sp, color = tokens.strongText)
                                                }
                                            }
                                            if (isFlashcard) {
                                                TextButton(onClick = { revealedFlashcards = revealedFlashcards - note.id }) {
                                                    Text("Hide Answer", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    } else if (isFlashcard) {
                                        TextButton(onClick = { revealedFlashcards = revealedFlashcards - note.id }) {
                                            Text("Hide Answer", fontSize = 11.sp)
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

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var snippet by remember { mutableStateOf("") }
        var lang by remember { mutableStateOf("Python") }
        var category by remember { mutableStateOf("Note") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Coding Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Note", "Snippet", "Flashcard").forEach { c ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (category == c) accent.copy(alpha = 0.22f) else tokens.surfaceGlass)
                                    .clickable { category = c }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text(c, fontSize = 11.sp, color = if (category == c) accent else tokens.strongText) }
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NOTE_LANGUAGES.forEach { l ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (lang == l) accent.copy(alpha = 0.22f) else tokens.surfaceGlass)
                                    .clickable { lang = l }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text(l, fontSize = 11.sp, color = if (lang == l) accent else tokens.strongText) }
                        }
                    }
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Explanation / Notes") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = snippet, onValueChange = { snippet = it }, label = { Text("Code Snippet (Optional)") }, minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveNote(
                                NotebookNoteEntity(
                                    title = title.trim(),
                                    content = content.trim(),
                                    codeSnippet = snippet.trim(),
                                    language = lang,
                                    category = category
                                )
                            )
                            showCreateDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

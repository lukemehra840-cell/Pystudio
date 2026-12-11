package com.example.feature.resources

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassCard

data class StudyResourceItem(
    val id: String,
    val title: String,
    val category: String, // "Class XI", "Class XII", "Cheat Sheet", "Viva Bank", "Exam Tips"
    val summary: String,
    val body: String,
    val codeExample: String = ""
)

object ResourceLibraryCatalog {
    val items: List<StudyResourceItem> = listOf(
        StudyResourceItem(
            id = "res_py_cheatsheet",
            title = "Python 3.12 Essential Cheat Sheet",
            category = "Cheat Sheet",
            summary = "Data types, slicing, comprehensions, file modes, and exception handling.",
            body = "• Mutable types: list, dict, set\n• Immutable types: int, float, bool, str, tuple\n• String slicing: s[start:stop:step], reverse s[::-1]\n• File modes: 'r' read, 'w' overwrite, 'a' append, 'rb'/'wb' binary\n• Exception block: try / except ValueError / else / finally",
            codeExample = "squares = [x*x for x in range(1, 6)]\nwith open('log.txt', 'a') as f:\n    f.write(str(squares) + '\\n')"
        ),
        StudyResourceItem(
            id = "res_c11_boolean",
            title = "Class XI · Boolean Logic & Number Systems",
            category = "Class XI",
            summary = "Base conversions (Binary, Octal, Hex), ASCII vs UTF-8, and De Morgan laws.",
            body = "• Binary (Base 2) digits: 0, 1 | Octal (Base 8): 0-7 | Hex (Base 16): 0-9, A-F\n• 1 Nibble = 4 bits, 1 Byte = 8 bits, 1 KB = 1024 Bytes\n• De Morgan's Laws: (A·B)' = A' + B' and (A+B)' = A'·B'\n• Universal Gates: NAND and NOR can construct every other logic gate.",
            codeExample = "print(bin(25), oct(25), hex(25))\nprint(int('11001', 2))"
        ),
        StudyResourceItem(
            id = "res_c12_files_stack",
            title = "Class XII · File Handling, CSV & Stack Notes",
            category = "Class XII",
            summary = "Text vs CSV vs Binary files, seek()/tell(), and LIFO Stack operations.",
            body = "• Text files store human-readable characters separated by EOL ('\\n').\n• CSV files use comma delimiters via Python's csv.reader / csv.writer.\n• Stack follows LIFO: push() appends to top, pop() removes from top.\n• Always check if len(stack) == 0 before popping to handle Underflow.",
            codeExample = "stack = []\nstack.append('Task 1')\ntop = stack.pop() if stack else 'Underflow'"
        ),
        StudyResourceItem(
            id = "res_sql_cheatsheet",
            title = "SQL Query & Clause Order Cheat Sheet",
            category = "Cheat Sheet",
            summary = "SELECT, WHERE, GROUP BY, HAVING, ORDER BY, JOINs, and SQLite vs MySQL notes.",
            body = "• Logical clause order: SELECT -> FROM -> WHERE -> GROUP BY -> HAVING -> ORDER BY\n• Primary Key: UNIQUE + NOT NULL\n• Foreign Key: enforces referential integrity between tables\n• SQLite vs MySQL note: PyStudio SQL Studio runs real SQLite locally. Standard SELECT/JOIN/GROUP BY queries work identically; SQLite uses AUTOINCREMENT instead of MySQL AUTO_INCREMENT.",
            codeExample = "SELECT stream, COUNT(*), AVG(marks)\nFROM students\nWHERE marks >= 60\nGROUP BY stream\nHAVING COUNT(*) >= 2\nORDER BY AVG(marks) DESC;"
        ),
        StudyResourceItem(
            id = "res_web_cheatsheet",
            title = "HTML5, CSS3 & JavaScript Quick Reference",
            category = "Cheat Sheet",
            summary = "Semantic landmarks, Flexbox/Grid recipes, and ES6 DOM/Fetch patterns.",
            body = "• HTML5 Landmarks: <header>, <nav>, <main>, <section>, <article>, <footer>\n• CSS Flexbox: display: flex; justify-content: space-between; align-items: center;\n• CSS Grid: display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));\n• JS ES6: const/let, arrow functions, template literals `\${x}`, async/await.",
            codeExample = "const el = document.querySelector('#status');\nel.textContent = 'Ready';"
        ),
        StudyResourceItem(
            id = "res_viva_bank",
            title = "CBSE Class XI & XII CS Viva Q&A Bank",
            category = "Viva Bank",
            summary = "High-frequency practical viva questions with crisp examiner-ready answers.",
            body = "1. Q: Mutable vs Immutable?\n   A: Mutable objects (list, dict, set) can change in place; immutable ones (int, str, tuple) cannot.\n2. Q: Difference between append() and extend()?\n   A: append(x) adds x as one element; extend(iter) unpacks and appends each item.\n3. Q: What is Degree and Cardinality in a table?\n   A: Degree = number of columns (attributes); Cardinality = number of rows (tuples).\n4. Q: Difference between DELETE and DROP?\n   A: DELETE removes rows (DML); DROP removes the entire table structure (DDL)."
        ),
        StudyResourceItem(
            id = "res_exam_tips",
            title = "Board Practical & Output Prediction Exam Strategy",
            category = "Exam Tips",
            summary = "How to avoid common marks-losing traps in Python & SQL exams.",
            body = "• Always dry-run loop boundary values (remember range(stop) excludes stop).\n• Watch mutable default arguments like def f(a=[]): — use None instead.\n• In SQL exams, never use aggregate functions (COUNT/AVG) inside WHERE — put them in HAVING.\n• Label columns clearly in output-tracing tables and verify integer vs float division (/ vs //)."
        )
    )
}

@Composable
fun ResourceLibraryScreen(
    bookmarkedIds: Set<String>,
    onToggleBookmark: (resourceId: String, title: String, category: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var openItem by remember { mutableStateOf<StudyResourceItem?>(null) }

    val categories = listOf("All", "Bookmarked", "Class XI", "Class XII", "Cheat Sheet", "Viva Bank", "Exam Tips")
    val filtered = remember(query, selectedCategory, bookmarkedIds) {
        ResourceLibraryCatalog.items.filter { item ->
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Bookmarked" -> item.id in bookmarkedIds
                else -> item.category == selectedCategory
            }
            val matchesQuery = query.isBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.summary.contains(query, ignoreCase = true) ||
                item.body.contains(query, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .padding(horizontal = 16.dp)
                .testTag("resource_library_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (openItem != null) openItem = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = openItem?.title ?: "Resource Library",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.strongText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = openItem?.category ?: "Offline CS notes, cheat sheets & viva bank",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.subtleText
                    )
                }
                openItem?.let { item ->
                    val saved = item.id in bookmarkedIds
                    IconButton(onClick = { onToggleBookmark(item.id, item.title, item.category) }) {
                        Icon(
                            imageVector = if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark resource",
                            tint = if (saved) accent else tokens.subtleText
                        )
                    }
                }
            }

            if (openItem == null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search notes, SQL, Viva, Python...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resource_search_input")
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val sel = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                .border(0.75.dp, if (sel) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(cat, fontSize = 12.sp, color = if (sel) accent else tokens.subtleText)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val saved = item.id in bookmarkedIds
                        LiquidGlassCard(
                            cornerRadius = 18.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openItem = item }
                                .testTag("resource_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.category.uppercase(), fontSize = 10.sp, color = accent, fontWeight = FontWeight.Bold)
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = tokens.strongText, fontWeight = FontWeight.SemiBold)
                                    Text(item.summary, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                                }
                                IconButton(
                                    onClick = { onToggleBookmark(item.id, item.title, item.category) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = "Bookmark",
                                        tint = if (saved) accent else tokens.subtleText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val item = openItem!!
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(item.summary, style = MaterialTheme.typography.bodyMedium, color = accent, fontWeight = FontWeight.Medium)
                                Text(item.body, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText, lineHeight = 22.sp)
                                if (item.codeExample.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(syntax.editorBackground)
                                            .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(12.dp))
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = item.codeExample,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 12.sp,
                                            color = syntax.plainText
                                        )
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

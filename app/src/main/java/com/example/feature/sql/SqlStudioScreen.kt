package com.example.feature.sql

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.SqlHistoryEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassCard
import com.example.core.sql.SqlQueryResult
import com.example.core.sql.SqlStudioEngine
import com.example.core.sql.SqlTableSchema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SqlStudioTab(val label: String) {
    QUERY("Query"),
    SCHEMA("Schema"),
    HISTORY("History"),
    MYSQL_NOTES("MySQL Notes")
}

@Composable
fun SqlStudioScreen(
    engine: SqlStudioEngine,
    history: List<SqlHistoryEntity>,
    onRecordHistory: (dbName: String, query: String, rowCount: Int, durationMs: Long, success: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(SqlStudioTab.QUERY) }
    var databases by remember { mutableStateOf(listOf("school_cs.db")) }
    var activeDb by remember { mutableStateOf("school_cs.db") }
    var schema by remember { mutableStateOf<List<SqlTableSchema>>(emptyList()) }
    var sqlDraft by remember {
        mutableStateOf(
            "SELECT s.roll_no, s.name, s.stream, s.marks, c.title AS course, e.grade\n" +
                "FROM students s\n" +
                "LEFT JOIN enrollments e ON s.roll_no = e.roll_no\n" +
                "LEFT JOIN courses c ON e.course_id = c.course_id\n" +
                "ORDER BY s.marks DESC;"
        )
    }
    var lastResult by remember { mutableStateOf<SqlQueryResult?>(null) }
    var showCreateDbDialog by remember { mutableStateOf(false) }
    var newDbName by remember { mutableStateOf("") }
    var exportNotice by remember { mutableStateOf<String?>(null) }

    suspend fun refreshDbState(selected: String = activeDb) {
        val list = engine.listDatabases()
        databases = list
        val chosen = if (selected in list) selected else list.first()
        activeDb = chosen
        schema = engine.inspectSchema(chosen)
    }

    LaunchedEffect(Unit) {
        refreshDbState()
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val res = lastResult
        if (uri != null && res != null && res.columns.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val csv = engine.exportCsv(res.columns, res.rows)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
                }.onSuccess {
                    withContext(Dispatchers.Main) { exportNotice = "Exported ${res.rows.size} rows to CSV." }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) { exportNotice = "CSV export failed: ${err.message}" }
                }
            }
        }
    }

    if (showCreateDbDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDbDialog = false },
            title = { Text("New SQLite Database") },
            text = {
                OutlinedTextField(
                    value = newDbName,
                    onValueChange = { newDbName = it },
                    label = { Text("Database name (e.g. library)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val requested = newDbName.trim()
                        if (requested.isNotEmpty()) {
                            scope.launch {
                                val created = engine.createDatabase(requested)
                                newDbName = ""
                                showCreateDbDialog = false
                                refreshDbState(created)
                            }
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDbDialog = false }) { Text("Cancel") }
            }
        )
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .padding(horizontal = 16.dp)
                .testTag("sql_studio_screen")
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SQL Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.strongText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Real On-Device SQLite Engine · $activeDb",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                IconButton(
                    onClick = { showCreateDbDialog = true },
                    modifier = Modifier.testTag("sql_new_db_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create database", tint = tokens.strongText)
                }
            }

            // Database Selector Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                databases.forEach { dbName ->
                    val sel = dbName == activeDb
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                            .border(0.75.dp, if (sel) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                            .clickable {
                                scope.launch { refreshDbState(dbName) }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = if (sel) accent else tokens.subtleText, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(dbName, fontSize = 12.sp, color = if (sel) accent else tokens.strongText)
                        if (sel && dbName != "school_cs.db") {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete database",
                                tint = syntax.errorUnderline,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable {
                                        scope.launch {
                                            engine.deleteDatabase(dbName)
                                            refreshDbState("school_cs.db")
                                        }
                                    }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Mode Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SqlStudioTab.entries.forEach { tab ->
                    val sel = activeTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                            .border(0.75.dp, if (sel) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                            .clickable { activeTab = tab }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("sql_tab_${tab.name}")
                    ) {
                        Text(tab.label, fontSize = 12.sp, color = if (sel) accent else tokens.subtleText, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            when (activeTab) {
                SqlStudioTab.QUERY -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // Keyword helper chips
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("SELECT ", "FROM ", "WHERE ", "GROUP BY ", "ORDER BY ", "JOIN ", "CREATE TABLE ", "INSERT INTO ").forEach { kw ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(tokens.canvasBackground)
                                                    .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(8.dp))
                                                    .clickable { sqlDraft = "$sqlDraft $kw" }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(kw.trim(), fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = accent)
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = sqlDraft,
                                        onValueChange = { sqlDraft = it },
                                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.5.sp, color = tokens.strongText),
                                        minLines = 5,
                                        maxLines = 10,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("sql_query_input")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    val res = engine.executeQuery(activeDb, sqlDraft)
                                                    lastResult = res
                                                    exportNotice = null
                                                    onRecordHistory(activeDb, sqlDraft.trim(), res.affectedRows, res.durationMs, res.success)
                                                    schema = engine.inspectSchema(activeDb)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                                            modifier = Modifier.testTag("sql_run_btn")
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Run SQL")
                                        }

                                        if (lastResult?.columns?.isNotEmpty() == true) {
                                            OutlinedButton(
                                                onClick = { csvLauncher.launch("${activeDb.removeSuffix(".db")}_result.csv") }
                                            ) {
                                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("CSV")
                                            }
                                        }
                                    }

                                    exportNotice?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = accent)
                                    }
                                }
                            }
                        }

                        // Results Table Card
                        lastResult?.let { res ->
                            item {
                                LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (res.success) "✓ ${res.message}" else "✗ SQLite Error: ${res.message}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (res.success) syntax.terminalSuccess else syntax.errorUnderline
                                        )
                                        if (res.isResultSet && res.columns.isNotEmpty()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState())
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(syntax.editorBackground)
                                                    .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(10.dp))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .background(accent.copy(alpha = 0.14f))
                                                        .padding(vertical = 8.dp)
                                                ) {
                                                    res.columns.forEach { col ->
                                                        Text(
                                                            text = col,
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = accent,
                                                            modifier = Modifier
                                                                .width(120.dp)
                                                                .padding(horizontal = 8.dp)
                                                        )
                                                    }
                                                }
                                                res.rows.forEach { row ->
                                                    HorizontalDivider(color = tokens.dividerColor)
                                                    Row(modifier = Modifier.padding(vertical = 7.dp)) {
                                                        row.forEach { cell ->
                                                            Text(
                                                                text = cell,
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                fontSize = 11.5.sp,
                                                                color = syntax.plainText,
                                                                modifier = Modifier
                                                                    .width(120.dp)
                                                                    .padding(horizontal = 8.dp)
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
                }

                SqlStudioTab.SCHEMA -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (schema.isEmpty()) {
                            item {
                                LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                    Text("No user tables yet in $activeDb. Run CREATE TABLE to create one.", color = tokens.subtleText)
                                }
                            }
                        } else {
                            items(schema, key = { it.tableName }) { tbl ->
                                LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Rounded.TableChart, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                                                Text(tbl.tableName, style = MaterialTheme.typography.titleSmall, color = tokens.strongText, fontWeight = FontWeight.SemiBold)
                                            }
                                            TextButton(
                                                onClick = {
                                                    sqlDraft = "SELECT * FROM ${tbl.tableName} LIMIT 50;"
                                                    activeTab = SqlStudioTab.QUERY
                                                }
                                            ) {
                                                Text("Preview Rows")
                                            }
                                        }
                                        tbl.columns.forEach { col ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = col.name + if (col.isPrimaryKey) " (PK)" else "",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 12.sp,
                                                    color = tokens.strongText
                                                )
                                                Text(
                                                    text = "${col.type}${if (col.notNull) " NOT NULL" else ""}",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 11.sp,
                                                    color = tokens.subtleText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SqlStudioTab.HISTORY -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (history.isEmpty()) {
                            item {
                                LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.History, contentDescription = null, tint = tokens.subtleText)
                                        Text("No SQL queries executed yet.", color = tokens.subtleText)
                                    }
                                }
                            }
                        } else {
                            items(history, key = { it.id }) { item ->
                                LiquidGlassCard(
                                    cornerRadius = 16.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            sqlDraft = item.query
                                            activeTab = SqlStudioTab.QUERY
                                        }
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(item.dbName, fontSize = 11.sp, color = accent, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = if (item.success) "${item.rowCount} rows · ${item.durationMs}ms" else "Error",
                                                fontSize = 11.sp,
                                                color = if (item.success) syntax.terminalSuccess else syntax.errorUnderline
                                            )
                                        }
                                        Text(
                                            text = item.query,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.5.sp,
                                            color = tokens.strongText,
                                            maxLines = 3
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SqlStudioTab.MYSQL_NOTES -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "SQLite Engine vs Class XII MySQL Syllabus",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "PyStudio SQL Studio executes real SQLite 3 locally on Android — it does not run a remote MySQL server daemon. Most ANSI SQL queries taught in Class XI/XII CS work identically:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.strongText
                                    )
                                    Text(
                                        text = "• Identical: SELECT, WHERE, BETWEEN, IN, LIKE, ORDER BY, GROUP BY, HAVING, COUNT/SUM/AVG/MIN/MAX, INNER/LEFT JOIN, INSERT, UPDATE, DELETE, CREATE TABLE, DROP TABLE.\n" +
                                            "• Key differences to remember for MySQL board exams:\n" +
                                            "  1. MySQL uses AUTO_INCREMENT; SQLite uses INTEGER PRIMARY KEY AUTOINCREMENT.\n" +
                                            "  2. MySQL uses SHOW TABLES / DESC table; SQLite uses sqlite_master / PRAGMA table_info(table) (shown automatically in the Schema tab).\n" +
                                            "  3. MySQL string comparisons with = are case-insensitive by default; SQLite = is case-sensitive unless COLLATE NOCASE is used.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.subtleText,
                                        lineHeight = 20.sp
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

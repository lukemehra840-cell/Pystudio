package com.example.feature.practicals

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.core.database.PracticalRecordEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassCard
import com.example.core.runtime.PyEvaluator
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PracticalNotebookScreen(
    practicals: List<PracticalRecordEntity>,
    workingDir: File,
    isSignedIn: Boolean,
    onSavePractical: (PracticalRecordEntity) -> Unit,
    onDeletePractical: (PracticalRecordEntity) -> Unit,
    onSyncPractical: (PracticalRecordEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var filterClass by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<PracticalRecordEntity?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        PracticalPdfExporter.exportToPdf(
                            records = practicals,
                            studentName = "PyStudio Student",
                            schoolName = "PyStudio Computer Science",
                            academicSession = "2026-27",
                            outputStream = out
                        )
                    }
                }.onSuccess {
                    withContext(Dispatchers.Main) { exportMessage = "Exported Practical File PDF!" }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) { exportMessage = "PDF export failed: ${err.message}" }
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val record = editing
        if (uri != null && record != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(buildPrintableHtml(record).toByteArray())
                    }
                }.onSuccess {
                    withContext(Dispatchers.Main) { exportMessage = "Exported printable practical sheet!" }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) { exportMessage = "Export failed: ${err.message}" }
                }
            }
        }
    }

    val filtered = remember(practicals, filterClass) {
        if (filterClass == "ALL") practicals else practicals.filter { it.classLevel == filterClass }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .padding(horizontal = 16.dp)
                .testTag("practical_notebook_screen")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (editing != null) editing = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editing != null) "Practical #${editing!!.programNumber}" else "Digital Practical File",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.strongText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (editing != null) "Real offline Python execution & printable export"
                        else "Class XI & XII Computer Science Record Book",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.subtleText
                    )
                }
                if (editing == null) {
                    if (filtered.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { pdfExportLauncher.launch("PyStudio_Practical_File.pdf") },
                            modifier = Modifier.padding(end = 8.dp).testTag("practical_export_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                    Button(
                        onClick = {
                            val nextNum = (practicals.maxOfOrNull { it.programNumber } ?: 0) + 1
                            editing = PracticalRecordEntity(
                                programNumber = nextNum,
                                title = "Practical Program $nextNum",
                                classLevel = if (filterClass == "ALL") "CLASS_XI" else filterClass,
                                aim = "Write a Python program to ",
                                algorithm = "1. Read input\n2. Process logic\n3. Print result",
                                sourceCode = "# Practical $nextNum\nprint(\"Hello from Practical $nextNum\")"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier.testTag("practical_add_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }

            if (editing == null) {
                // Class Filter Chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "CLASS_XI" to "Class XI", "CLASS_XII" to "Class XII", "INDEPENDENT" to "Custom").forEach { (key, label) ->
                        val sel = filterClass == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                .border(0.75.dp, if (sel) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                .clickable { filterClass = key }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(label, fontSize = 12.sp, color = if (sel) accent else tokens.subtleText)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        LiquidGlassCard(
                            cornerRadius = 18.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editing = item
                                    exportMessage = null
                                }
                                .testTag("practical_item_${item.programNumber}")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Program ${item.programNumber} · ${item.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.strongText,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (item.syncedToCloud) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload,
                                        contentDescription = if (item.syncedToCloud) "Synced" else "Local only",
                                        tint = if (item.syncedToCloud) syntax.terminalSuccess else tokens.subtleText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "Aim: ${item.aim}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.subtleText,
                                    maxLines = 2
                                )
                                Text(
                                    text = "${item.classLevel.replace('_', ' ')} · ${if (item.output.isBlank()) "Not executed yet" else "Verified output captured"}",
                                    fontSize = 11.sp,
                                    color = if (item.output.isNotBlank()) syntax.terminalSuccess else accent
                                )
                            }
                        }
                    }
                }
            } else {
                // Practical Editor View
                val rec = editing!!
                var title by remember(rec.id, rec.programNumber) { mutableStateOf(rec.title) }
                var classLevel by remember(rec.id, rec.programNumber) { mutableStateOf(rec.classLevel) }
                var aim by remember(rec.id, rec.programNumber) { mutableStateOf(rec.aim) }
                var algorithm by remember(rec.id, rec.programNumber) { mutableStateOf(rec.algorithm) }
                var code by remember(rec.id, rec.programNumber) { mutableStateOf(rec.sourceCode) }
                var output by remember(rec.id, rec.programNumber) { mutableStateOf(rec.output) }
                var remarks by remember(rec.id, rec.programNumber) { mutableStateOf(rec.remarks) }

                fun currentDraft() = rec.copy(
                    title = title.trim().ifEmpty { "Practical ${rec.programNumber}" },
                    classLevel = classLevel,
                    aim = aim.trim(),
                    algorithm = algorithm.trim(),
                    sourceCode = code,
                    output = output,
                    remarks = remarks.trim(),
                    updatedAt = System.currentTimeMillis()
                )

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text("Program Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("CLASS_XI" to "Class XI", "CLASS_XII" to "Class XII", "INDEPENDENT" to "Custom").forEach { (k, lbl) ->
                                        val s = classLevel == k
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (s) accent.copy(alpha = 0.16f) else tokens.canvasBackground)
                                                .border(0.75.dp, if (s) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                                .clickable { classLevel = k }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(lbl, fontSize = 12.sp, color = if (s) accent else tokens.subtleText)
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = aim,
                                    onValueChange = { aim = it },
                                    label = { Text("Aim") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = algorithm,
                                    onValueChange = { algorithm = it },
                                    label = { Text("Algorithm / Steps") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = code,
                                    onValueChange = { code = it },
                                    label = { Text("Python Source Code") },
                                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = tokens.strongText),
                                    minLines = 6,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("practical_code_field")
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val outBuf = StringBuilder()
                                                val errBuf = StringBuilder()
                                                withContext(Dispatchers.Default) {
                                                    try {
                                                        val ev = PyEvaluator(
                                                            workingDir = workingDir,
                                                            onStdout = { outBuf.append(it) },
                                                            onStderr = { errBuf.append(it) },
                                                            onInput = { "PyStudio" }
                                                        )
                                                        ev.executeSource(code, "practical_${rec.programNumber}.py")
                                                    } catch (t: Throwable) {
                                                        errBuf.append(t.message ?: "Execution error")
                                                    }
                                                }
                                                output = (outBuf.toString() + errBuf.toString()).trim().ifBlank { "(no output)" }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                                        modifier = Modifier.testTag("practical_run_btn")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Run & Capture Output")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val updated = currentDraft()
                                            onSavePractical(updated)
                                            editing = updated
                                            exportMessage = "Saved to local practical book."
                                        },
                                        modifier = Modifier.testTag("practical_save_btn")
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Save")
                                    }
                                }

                                // Real captured output box
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(syntax.editorBackground)
                                        .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Captured Real Output", fontSize = 11.sp, color = syntax.terminalSuccess, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = output.ifBlank { "Press 'Run & Capture Output' to execute via the offline Python runtime." },
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 12.sp,
                                            color = syntax.plainText
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = remarks,
                                    onValueChange = { remarks = it },
                                    label = { Text("Result / Teacher Remarks") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            editing = currentDraft()
                                            exportLauncher.launch("Practical_${rec.programNumber}.html")
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Export HTML")
                                    }
                                    if (isSignedIn) {
                                        OutlinedButton(
                                            onClick = {
                                                val updated = currentDraft()
                                                onSavePractical(updated)
                                                onSyncPractical(updated)
                                                exportMessage = "Synced practical to cloud."
                                            }
                                        ) {
                                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Cloud Sync")
                                        }
                                    }
                                    if (rec.id > 0L) {
                                        IconButton(
                                            onClick = {
                                                onDeletePractical(rec)
                                                editing = null
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete practical", tint = syntax.errorUnderline)
                                        }
                                    }
                                }

                                exportMessage?.let { msg ->
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildPrintableHtml(record: PracticalRecordEntity): String {
    fun esc(s: String) = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <title>Practical ${record.programNumber} - ${esc(record.title)}</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; margin: 32px; color: #111; line-height: 1.5; }
    h1 { font-size: 22px; margin-bottom: 4px; }
    .meta { color: #555; font-size: 13px; margin-bottom: 20px; }
    h2 { font-size: 15px; margin-top: 18px; border-bottom: 1px solid #ddd; padding-bottom: 4px; }
    pre { background: #f5f5f7; padding: 14px; border-radius: 8px; overflow-x: auto; font-size: 13px; }
  </style>
</head>
<body>
  <h1>Practical #${record.programNumber}: ${esc(record.title)}</h1>
  <div class="meta">Track: ${esc(record.classLevel.replace('_', ' '))} · Generated by PyStudio Digital Practical Notebook</div>
  <h2>Aim</h2>
  <p>${esc(record.aim)}</p>
  <h2>Algorithm</h2>
  <pre>${esc(record.algorithm)}</pre>
  <h2>Source Code (Python)</h2>
  <pre>${esc(record.sourceCode)}</pre>
  <h2>Verified Execution Output</h2>
  <pre>${esc(record.output.ifBlank { "(Not executed yet)" })}</pre>
  <h2>Remarks</h2>
  <p>${esc(record.remarks.ifBlank { "Executed and verified in PyStudio offline Python runtime." })}</p>
</body>
</html>
    """.trimIndent()
}

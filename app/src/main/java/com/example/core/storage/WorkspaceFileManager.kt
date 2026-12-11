package com.example.core.storage

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ProjectTemplate(val title: String, val subtitle: String, val entryFile: String = "main.py") {
    STARTER("Python Script", "Clean main.py with interactive console", "main.py"),
    MULTI_MODULE("Multi-File Package", "main.py importing local helper module", "main.py"),
    WEB_APP("HTML5 / CSS3 / JS Studio", "Responsive Liquid Glass website with Live Reload", "index.html"),
    DATA_LAB("Data & Statistics", "JSON, CSV & statistics analysis starter", "main.py"),
    CLI_TOOL("Interactive CLI", "Menu-driven tool using input() & loops", "main.py")
}

data class WorkspaceFileNode(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val depth: Int,
    val children: List<WorkspaceFileNode> = emptyList()
)

data class ProjectSearchHit(
    val filePath: String,
    val fileName: String,
    val lineNumber: Int,
    val preview: String
)

class WorkspaceFileManager(private val context: Context) {
    val workspaceRoot: File
        get() = File(context.filesDir, "pystudio_projects").apply { mkdirs() }

    suspend fun createProjectFromTemplate(name: String, template: ProjectTemplate): File = withContext(Dispatchers.IO) {
        val safeName = name.trim().replace(Regex("[^a-zA-Z0-9_\\- ]"), "").ifBlank { "project_${System.currentTimeMillis() % 1000}" }
        val dir = File(workspaceRoot, safeName.replace(" ", "_")).apply { mkdirs() }

        when (template) {
            ProjectTemplate.STARTER -> {
                File(dir, "main.py").writeText(
                    """
                    # PyStudio — Offline Python 3.12 Workspace
                    import math

                    print("Hello, World!")
                    print("sqrt(144) =", math.sqrt(144))

                    for i in range(5):
                        print(f"Step {i}: {i ** 2}")
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.MULTI_MODULE -> {
                File(dir, "helpers.py").writeText(
                    """
                    # Local Python module imported by main.py

                    def greet(name: str) -> str:
                        clean = name.strip() or "Developer"
                        return f"Welcome to PyStudio, {clean}!"

                    def fibonacci(n: int) -> list:
                        seq = [0, 1]
                        while len(seq) < n:
                            seq.append(seq[-1] + seq[-2])
                        return seq[:n]
                    """.trimIndent() + "\n"
                )
                File(dir, "main.py").writeText(
                    """
                    import math
                    from helpers import greet, fibonacci

                    print("Hello, World!")
                    name = input("Enter your name: ")
                    print(greet(name))

                    print("math.sqrt(144) =", math.sqrt(144))
                    print("Fibonacci(8) =", fibonacci(8))

                    for i in range(5):
                        print(i)
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.WEB_APP -> {
                File(dir, "index.html").writeText(
                    """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>PyStudio Web Preview</title>
                      <link rel="stylesheet" href="style.css" />
                    </head>
                    <body>
                      <main class="glass-card">
                        <span class="badge">LIVE SERVER READY</span>
                        <h1>Liquid Glass Web App</h1>
                        <p>Edit HTML, CSS, or JavaScript in PyStudio and save to see instant Live Reload.</p>
                        <div class="actions">
                          <button id="counter-btn" type="button">Clicks: 0</button>
                          <button id="theme-btn" type="button" class="secondary">Toggle Glow</button>
                        </div>
                      </main>
                      <script src="script.js"></script>
                    </body>
                    </html>
                    """.trimIndent() + "\n"
                )
                File(dir, "style.css").writeText(
                    """
                    :root {
                      --accent: #5ac8fa;
                      --bg: #080d18;
                    }
                    * { box-sizing: border-box; }
                    body {
                      margin: 0;
                      min-height: 100vh;
                      display: grid;
                      place-items: center;
                      font-family: system-ui, -apple-system, sans-serif;
                      background: radial-gradient(circle at top, #172a4d, var(--bg) 65%);
                      color: #f1f5f9;
                      padding: 20px;
                    }
                    .glass-card {
                      max-width: 420px;
                      padding: 28px;
                      border-radius: 24px;
                      background: rgba(255, 255, 255, 0.08);
                      backdrop-filter: blur(22px);
                      border: 1px solid rgba(255, 255, 255, 0.22);
                      box-shadow: 0 24px 60px rgba(0, 0, 0, 0.45);
                    }
                    .badge {
                      font-size: 11px;
                      letter-spacing: 0.1em;
                      color: var(--accent);
                      font-weight: 700;
                    }
                    h1 { margin: 10px 0; font-size: 24px; }
                    p { color: #cbd5e1; line-height: 1.5; }
                    .actions { display: flex; gap: 10px; margin-top: 18px; }
                    button {
                      border: none;
                      border-radius: 999px;
                      padding: 10px 18px;
                      background: var(--accent);
                      color: #06101f;
                      font-weight: 700;
                      cursor: pointer;
                    }
                    button.secondary {
                      background: rgba(255, 255, 255, 0.14);
                      color: #f8fafc;
                    }
                    .glow { box-shadow: 0 0 42px rgba(90, 200, 250, 0.42); }
                    """.trimIndent() + "\n"
                )
                File(dir, "script.js").writeText(
                    """
                    let clicks = 0;
                    const counterBtn = document.querySelector('#counter-btn');
                    const themeBtn = document.querySelector('#theme-btn');
                    const card = document.querySelector('.glass-card');

                    console.log('PyStudio Liquid Web App initialized');

                    counterBtn.addEventListener('click', () => {
                      clicks += 1;
                      counterBtn.textContent = `Clicks: ${'$'}{clicks}`;
                      console.log('Counter updated:', clicks);
                    });

                    themeBtn.addEventListener('click', () => {
                      card.classList.toggle('glow');
                    });
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.DATA_LAB -> {
                File(dir, "metrics.json").writeText(
                    """{"project": "PyStudio", "scores": [92, 88, 95, 100, 91, 97]}"""
                )
                File(dir, "main.py").writeText(
                    """
                    import json
                    import statistics

                    with open("metrics.json", "r") as f:
                        data = json.loads(f.read())

                    scores = data["scores"]
                    print(f"Dataset: {data['project']}")
                    print(f"Count:  {len(scores)}")
                    print(f"Mean:   {statistics.mean(scores):.2f}")
                    print(f"Median: {statistics.median(scores):.2f}")
                    print(f"Stdev:  {statistics.stdev(scores):.2f}")
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.CLI_TOOL -> {
                File(dir, "main.py").writeText(
                    """
                    # Interactive Python CLI Tool
                    tasks = ["Explore Liquid Glass UI", "Run offline Python"]

                    print("=== PyStudio Task Runner ===")
                    name = input("Enter your name: ")
                    print(f"Hello, {name}! Current tasks:")

                    for idx, task in enumerate(tasks, start=1):
                        print(f"  {idx}. {task}")

                    extra = input("Add a new task: ")
                    if extra.strip():
                        tasks.append(extra.strip())
                    print("Updated list:", tasks)
                    """.trimIndent() + "\n"
                )
            }
        }
        dir
    }

    suspend fun listTree(rootDir: File, depth: Int = 0): List<WorkspaceFileNode> = withContext(Dispatchers.IO) {
        if (!rootDir.exists()) return@withContext emptyList()
        val files = rootDir.listFiles()?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            ?: return@withContext emptyList()
        files.map { file ->
            WorkspaceFileNode(
                name = file.name,
                path = file.absolutePath,
                isDirectory = file.isDirectory,
                sizeBytes = if (file.isFile) file.length() else 0L,
                depth = depth,
                children = if (file.isDirectory) listTree(file, depth + 1) else emptyList()
            )
        }
    }

    suspend fun readFile(path: String): String = withContext(Dispatchers.IO) {
        val f = File(path)
        if (f.exists() && f.isFile) f.readText(Charsets.UTF_8) else ""
    }

    suspend fun writeFile(path: String, content: String) = withContext(Dispatchers.IO) {
        val f = File(path)
        f.parentFile?.mkdirs()
        f.writeText(content, Charsets.UTF_8)
    }

    suspend fun createFile(parentDir: File, fileName: String, initialContent: String = ""): File = withContext(Dispatchers.IO) {
        val f = File(parentDir, fileName)
        f.parentFile?.mkdirs()
        if (!f.exists()) f.writeText(initialContent, Charsets.UTF_8)
        f
    }

    suspend fun createFolder(parentDir: File, folderName: String): File = withContext(Dispatchers.IO) {
        File(parentDir, folderName).apply { mkdirs() }
    }

    suspend fun renameFile(path: String, newName: String): File? = withContext(Dispatchers.IO) {
        val old = File(path)
        val dest = File(old.parentFile, newName)
        if (old.exists() && old.renameTo(dest)) dest else null
    }

    suspend fun duplicateFile(path: String): File? = withContext(Dispatchers.IO) {
        val src = File(path)
        if (!src.isFile) return@withContext null
        val dot = src.name.lastIndexOf('.')
        val copyName = if (dot > 0) "${src.name.substring(0, dot)}_copy${src.name.substring(dot)}" else "${src.name}_copy"
        val dest = File(src.parentFile, copyName)
        src.copyTo(dest, overwrite = true)
        dest
    }

    suspend fun deletePath(path: String): Boolean = withContext(Dispatchers.IO) {
        File(path).deleteRecursively()
    }

    suspend fun searchInProject(projectDir: File, query: String): List<ProjectSearchHit> = withContext(Dispatchers.IO) {
        if (query.isBlank() || !projectDir.exists()) return@withContext emptyList()
        val hits = mutableListOf<ProjectSearchHit>()
        projectDir.walkTopDown()
            .filter { it.isFile && it.length() < 512_000 }
            .forEach { file ->
                file.readLines().forEachIndexed { idx, line ->
                    if (line.contains(query, ignoreCase = true)) {
                        hits.add(
                            ProjectSearchHit(
                                filePath = file.absolutePath,
                                fileName = file.name,
                                lineNumber = idx + 1,
                                preview = line.trim().take(100)
                            )
                        )
                    }
                }
            }
        hits.take(100)
    }

    suspend fun exportProjectToZipUri(projectDir: File, targetUri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { os ->
                ZipOutputStream(os).use { zos ->
                    projectDir.walkTopDown().filter { it.isFile }.forEach { file ->
                        val relPath = file.relativeTo(projectDir).path
                        zos.putNextEntry(ZipEntry(relPath))
                        file.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun importZipUriToProject(zipUri: Uri, projectName: String): File? = withContext(Dispatchers.IO) {
        runCatching {
            val destDir = File(workspaceRoot, projectName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")).apply { mkdirs() }
            context.contentResolver.openInputStream(zipUri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val outFile = File(destDir, entry.name)
                        // Prevent Zip Slip path traversal
                        if (outFile.canonicalPath.startsWith(destDir.canonicalPath)) {
                            if (entry.isDirectory) outFile.mkdirs() else {
                                outFile.parentFile?.mkdirs()
                                outFile.outputStream().use { zis.copyTo(it) }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            destDir
        }.getOrNull()
    }
}

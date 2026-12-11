package com.example.core.storage

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ProjectTemplate(
    val title: String,
    val subtitle: String,
    val category: String,
    val entryFile: String = "main.py",
    val runtimeLabel: String = "Offline Python 3.12"
) {
    STARTER("Python Script", "Clean main.py with math & loops", "Python", "main.py", "Offline Python 3.12"),
    MULTI_MODULE("Multi-File Python", "main.py importing local helper modules", "Python", "main.py", "Offline Python 3.12"),
    PYTHON_QUIZ("Python Quiz App", "Interactive CS quiz with score & feedback", "Python", "main.py", "Offline Python 3.12"),
    MARKS_CALCULATOR("Student Marks Calculator", "Grade report, topper & percentage analyzer", "Python", "main.py", "Offline Python 3.12"),
    DATA_LAB("CSV Data Analysis", "Real CSV & statistics analysis project", "Python", "main.py", "Offline Python 3.12"),
    CLI_TOOL("Interactive CLI", "Menu-driven tool using input() & loops", "Python", "main.py", "Offline Python 3.12"),
    WEB_APP("HTML5 / CSS3 / JS Studio", "Interactive web app with Live Reload", "Web", "index.html", "Localhost + Browser 2.0"),
    PORTFOLIO_SITE("Portfolio Website", "Responsive developer portfolio site", "Web", "index.html", "Localhost + Browser 2.0"),
    CALCULATOR_WEB("Web Calculator", "Functional JavaScript calculator UI", "Web", "index.html", "Localhost + Browser 2.0"),
    TODO_WEB("To-Do Web App", "Persistent localStorage task manager", "Web", "index.html", "Localhost + Browser 2.0"),
    RESPONSIVE_LANDING("Responsive Landing Page", "Editorial flexbox & grid layout starter", "Web", "index.html", "Localhost + Browser 2.0"),
    SQLITE_STUDENT_DB("SQLite Student Database", "SQL schema + seed queries for SQL Studio", "SQL", "schema.sql", "On-Device SQLite"),
    EMPTY_PROJECT("Empty Project", "Blank workspace folder with README.md", "Other", "README.md", "Universal Editor")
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

                    print("Hello, PyStudio!")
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

                    print("Hello, PyStudio!")
                    name = input("Enter your name: ")
                    print(greet(name))

                    print("math.sqrt(144) =", math.sqrt(144))
                    print("Fibonacci(8) =", fibonacci(8))

                    for i in range(5):
                        print(i)
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.PYTHON_QUIZ -> {
                File(dir, "main.py").writeText(
                    """
                    # Interactive Computer Science Quiz
                    questions = [
                        ("What is the output of print(2 ** 3)?", "8"),
                        ("Which data structure follows LIFO order?", "stack"),
                        ("Which keyword defines a function in Python?", "def"),
                    ]

                    score = 0
                    print("=== PyStudio Python Quiz ===")
                    for idx, (prompt, expected) in enumerate(questions, start=1):
                        print(f"\nQ{idx}. {prompt}")
                        ans = input("Your answer: ").strip().lower()
                        if ans == expected:
                            print("Correct!")
                            score += 1
                        else:
                            print(f"Expected: {expected}")

                    print(f"\nFinal Score: {score}/{len(questions)}")
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.MARKS_CALCULATOR -> {
                File(dir, "main.py").writeText(
                    """
                    # Class XI / XII Student Marks Calculator
                    students = [
                        {"name": "Aarav", "cs": 95, "math": 91, "physics": 88},
                        {"name": "Diya", "cs": 98, "math": 96, "physics": 94},
                        {"name": "Kabir", "cs": 84, "math": 79, "physics": 82},
                    ]

                    def grade_for(pct):
                        if pct >= 90: return "A1"
                        if pct >= 80: return "A2"
                        if pct >= 70: return "B1"
                        return "B2"

                    topper = None
                    best_pct = -1.0
                    print("=== Student Marks Report ===")
                    for s in students:
                        total = s["cs"] + s["math"] + s["physics"]
                        pct = round(total / 3, 2)
                        print(f"{s['name']:<10} Total: {total}/300 | {pct}% | Grade: {grade_for(pct)}")
                        if pct > best_pct:
                            best_pct = pct
                            topper = s["name"]
                    print(f"\nClass Topper: {topper} ({best_pct}%)")
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.DATA_LAB -> {
                File(dir, "scores.csv").writeText(
                    "student,python,sql,web\nAarav,94,88,92\nDiya,98,95,97\nKabir,86,90,85\nMeera,91,93,90\n"
                )
                File(dir, "main.py").writeText(
                    """
                    import statistics

                    rows = []
                    with open("scores.csv", "r") as f:
                        header = f.readline().strip().split(",")
                        for line in f:
                            parts = line.strip().split(",")
                            if len(parts) == 4:
                                rows.append((parts[0], int(parts[1]), int(parts[2]), int(parts[3])))

                    py_scores = [r[1] for r in rows]
                    print("Loaded records:", len(rows))
                    print("Python Mean:  ", round(statistics.mean(py_scores), 2))
                    print("Python Median:", statistics.median(py_scores))
                    print("Top Python:   ", max(rows, key=lambda r: r[1])[0])
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.CLI_TOOL -> {
                File(dir, "main.py").writeText(
                    """
                    # Interactive Python CLI Tool
                    tasks = ["Revise Class XI Strings", "Run SQL Studio query"]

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
            ProjectTemplate.WEB_APP -> {
                File(dir, "index.html").writeText(
                    """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>PyStudio Web Studio</title>
                      <link rel="stylesheet" href="style.css" />
                    </head>
                    <body>
                      <main class="card">
                        <span class="tag">LIVE RELOAD READY</span>
                        <h1>Build for the Modern Web</h1>
                        <p>Edit HTML, CSS, or JavaScript in PyStudio and save to reload automatically.</p>
                        <div class="actions">
                          <button id="counter-btn" type="button">Clicks: 0</button>
                          <button id="theme-btn" type="button" class="secondary">Toggle Light/Dark</button>
                        </div>
                      </main>
                      <script src="script.js"></script>
                    </body>
                    </html>
                    """.trimIndent() + "\n"
                )
                File(dir, "style.css").writeText(
                    """
                    :root { --bg: #000000; --surface: #141416; --text: #ffffff; --muted: #a1a1aa; --accent: #0a84ff; }
                    body.light { --bg: #ffffff; --surface: #f2f2f7; --text: #111111; --muted: #52525b; }
                    * { box-sizing: border-box; }
                    body { margin: 0; min-height: 100vh; display: grid; place-items: center; font-family: system-ui, -apple-system, sans-serif; background: var(--bg); color: var(--text); padding: 24px; transition: background 0.2s; }
                    .card { max-width: 440px; width: 100%; padding: 28px; border-radius: 24px; background: var(--surface); border: 1px solid rgba(128,128,128,0.22); }
                    .tag { font-size: 11px; letter-spacing: 0.08em; color: var(--accent); font-weight: 700; }
                    h1 { margin: 10px 0 8px; font-size: 28px; }
                    p { color: var(--muted); line-height: 1.55; }
                    .actions { display: flex; gap: 10px; margin-top: 20px; }
                    button { border: none; border-radius: 999px; padding: 12px 18px; background: var(--accent); color: #fff; font-weight: 600; cursor: pointer; }
                    button.secondary { background: rgba(128,128,128,0.2); color: var(--text); }
                    """.trimIndent() + "\n"
                )
                File(dir, "script.js").writeText(
                    """
                    let clicks = 0;
                    const counterBtn = document.querySelector('#counter-btn');
                    const themeBtn = document.querySelector('#theme-btn');
                    console.log('PyStudio Web App initialized');
                    counterBtn.addEventListener('click', () => {
                      clicks += 1;
                      counterBtn.textContent = `Clicks: ${'$'}{clicks}`;
                      console.log('Counter:', clicks);
                    });
                    themeBtn.addEventListener('click', () => document.body.classList.toggle('light'));
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.PORTFOLIO_SITE -> {
                File(dir, "index.html").writeText(
                    """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>Developer Portfolio</title>
                      <link rel="stylesheet" href="style.css" />
                    </head>
                    <body>
                      <header class="hero">
                        <p class="eyebrow">STUDENT DEVELOPER</p>
                        <h1>Hi, I build Python & Web apps.</h1>
                        <p class="lead">Computer Science learner crafting clean tools, algorithms, and responsive web experiences.</p>
                      </header>
                      <section class="grid">
                        <article class="project"><h3>Marks Analyzer</h3><p>Automated CSV grade calculator built in Python 3.12.</p></article>
                        <article class="project"><h3>SQLite School DB</h3><p>Normalized student attendance & grades schema.</p></article>
                        <article class="project"><h3>Responsive Studio</h3><p>Accessible mobile-first web layouts.</p></article>
                      </section>
                    </body>
                    </html>
                    """.trimIndent() + "\n"
                )
                File(dir, "style.css").writeText(
                    """
                    body { margin: 0; font-family: system-ui, -apple-system, sans-serif; background: #000; color: #fff; padding: 28px 20px; }
                    .hero { max-width: 720px; margin: 0 auto 32px; }
                    .eyebrow { color: #0a84ff; font-size: 12px; font-weight: 700; letter-spacing: 0.1em; }
                    h1 { font-size: 36px; line-height: 1.15; margin: 8px 0; }
                    .lead { color: #a1a1aa; font-size: 16px; line-height: 1.6; }
                    .grid { max-width: 720px; margin: 0 auto; display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 16px; }
                    .project { background: #141416; border: 1px solid #27272a; border-radius: 18px; padding: 20px; }
                    .project h3 { margin: 0 0 8px; }
                    .project p { margin: 0; color: #a1a1aa; font-size: 14px; line-height: 1.5; }
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.CALCULATOR_WEB -> {
                File(dir, "index.html").writeText(
                    """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>Calculator</title>
                      <link rel="stylesheet" href="style.css" />
                    </head>
                    <body>
                      <main class="calc">
                        <div id="display" class="display">0</div>
                        <div class="keys">
                          <button data-k="C" class="fn">C</button><button data-k="/" class="op">/</button><button data-k="*" class="op">*</button><button data-k="-" class="op">-</button>
                          <button data-k="7">7</button><button data-k="8">8</button><button data-k="9">9</button><button data-k="+" class="op">+</button>
                          <button data-k="4">4</button><button data-k="5">5</button><button data-k="6">6</button><button data-k="=" class="eq">=</button>
                          <button data-k="1">1</button><button data-k="2">2</button><button data-k="3">3</button><button data-k="0">0</button>
                        </div>
                      </main>
                      <script src="app.js"></script>
                    </body>
                    </html>
                    """.trimIndent() + "\n"
                )
                File(dir, "style.css").writeText(
                    """
                    body { margin: 0; min-height: 100vh; display: grid; place-items: center; background: #000; font-family: system-ui, sans-serif; }
                    .calc { width: 310px; background: #141416; border-radius: 28px; padding: 20px; border: 1px solid #27272a; }
                    .display { color: #fff; font-size: 40px; text-align: right; padding: 18px 8px; font-weight: 600; overflow-x: auto; }
                    .keys { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
                    button { height: 58px; border: none; border-radius: 16px; background: #27272a; color: #fff; font-size: 20px; font-weight: 600; cursor: pointer; }
                    button.op { background: #ff9f0a; color: #000; }
                    button.eq { background: #0a84ff; }
                    button.fn { background: #3f3f46; }
                    """.trimIndent() + "\n"
                )
                File(dir, "app.js").writeText(
                    """
                    const display = document.getElementById('display');
                    let expr = '';
                    document.querySelectorAll('button').forEach(btn => {
                      btn.addEventListener('click', () => {
                        const k = btn.dataset.k;
                        if (k === 'C') { expr = ''; display.textContent = '0'; return; }
                        if (k === '=') {
                          try {
                            const safe = expr.replace(/[^0-9+\-*/.]/g, '');
                            expr = String(Function('"use strict";return (' + (safe || '0') + ')')());
                            display.textContent = expr;
                          } catch { display.textContent = 'Error'; expr = ''; }
                          return;
                        }
                        expr += k;
                        display.textContent = expr;
                      });
                    });
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.TODO_WEB -> {
                File(dir, "index.html").writeText(
                    """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>Study To-Do</title>
                      <link rel="stylesheet" href="style.css" />
                    </head>
                    <body>
                      <main class="wrap">
                        <h1>Study Tasks</h1>
                        <form id="form"><input id="input" placeholder="Add a Python or SQL task..." required /><button type="submit">Add</button></form>
                        <ul id="list"></ul>
                      </main>
                      <script src="app.js"></script>
                    </body>
                    </html>
                    """.trimIndent() + "\n"
                )
                File(dir, "style.css").writeText(
                    """
                    body { margin: 0; background: #000; color: #fff; font-family: system-ui, sans-serif; padding: 24px; }
                    .wrap { max-width: 480px; margin: 0 auto; }
                    form { display: flex; gap: 8px; margin-bottom: 18px; }
                    input { flex: 1; padding: 12px 14px; border-radius: 14px; border: 1px solid #27272a; background: #141416; color: #fff; font-size: 15px; }
                    button { padding: 12px 18px; border-radius: 14px; border: none; background: #0a84ff; color: #fff; font-weight: 600; }
                    ul { list-style: none; padding: 0; display: grid; gap: 10px; }
                    li { background: #141416; padding: 14px 16px; border-radius: 14px; display: flex; justify-content: space-between; align-items: center; }
                    li.done span { text-decoration: line-through; color: #71717a; }
                    """.trimIndent() + "\n"
                )
                File(dir, "app.js").writeText(
                    """
                    const form = document.getElementById('form');
                    const input = document.getElementById('input');
                    const list = document.getElementById('list');
                    let tasks = JSON.parse(localStorage.getItem('pystudio_todos') || '[{"text":"Practice Python loops","done":false}]');
                    function render() {
                      localStorage.setItem('pystudio_todos', JSON.stringify(tasks));
                      list.innerHTML = '';
                      tasks.forEach((t, i) => {
                        const li = document.createElement('li');
                        if (t.done) li.className = 'done';
                        const span = document.createElement('span');
                        span.textContent = t.text;
                        span.onclick = () => { tasks[i].done = !tasks[i].done; render(); };
                        const del = document.createElement('button');
                        del.textContent = '×';
                        del.onclick = () => { tasks.splice(i, 1); render(); };
                        li.append(span, del);
                        list.appendChild(li);
                      });
                    }
                    form.onsubmit = (e) => { e.preventDefault(); tasks.push({ text: input.value.trim(), done: false }); input.value = ''; render(); };
                    render();
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.RESPONSIVE_LANDING -> {
                File(dir, "index.html").writeText(
                    """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>Modern Landing Page</title>
                      <link rel="stylesheet" href="style.css" />
                    </head>
                    <body>
                      <nav class="nav"><strong>StudioKit</strong><a href="#features">Features</a></nav>
                      <section class="hero"><h1>Design fast, ship everywhere.</h1><p>Test this layout across phone, tablet, and desktop viewports inside PyStudio Browser 2.0.</p></section>
                      <section id="features" class="cards"><div class="c">Fast Grid</div><div class="c">Clean Type</div><div class="c">Live Reload</div></section>
                    </body>
                    </html>
                    """.trimIndent() + "\n"
                )
                File(dir, "style.css").writeText(
                    """
                    body { margin: 0; font-family: system-ui, sans-serif; background: #fff; color: #111; }
                    .nav { display: flex; justify-content: space-between; padding: 18px 24px; border-bottom: 1px solid #e4e4e7; }
                    .nav a { color: #0a84ff; text-decoration: none; font-weight: 600; }
                    .hero { max-width: 720px; margin: 48px auto 32px; padding: 0 24px; }
                    h1 { font-size: clamp(32px, 6vw, 52px); margin: 0 0 12px; }
                    .cards { max-width: 720px; margin: 0 auto 48px; padding: 0 24px; display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 16px; }
                    .c { background: #f2f2f7; padding: 24px; border-radius: 18px; font-weight: 600; }
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.SQLITE_STUDENT_DB -> {
                File(dir, "schema.sql").writeText(
                    """
                    -- Class XII SQLite Student Database Starter
                    -- Open SQL Studio from Sidebar or Quick Tools to execute queries directly!

                    CREATE TABLE IF NOT EXISTS students (
                        roll_no INTEGER PRIMARY KEY,
                        name TEXT NOT NULL,
                        class_level TEXT NOT NULL,
                        marks INTEGER NOT NULL
                    );

                    INSERT OR REPLACE INTO students VALUES
                        (101, 'Aarav Sharma', 'XII-A', 95),
                        (102, 'Diya Verma', 'XII-A', 98),
                        (103, 'Kabir Nair', 'XII-B', 87),
                        (104, 'Meera Joshi', 'XII-A', 92);

                    SELECT name, class_level, marks
                    FROM students
                    WHERE marks >= 90
                    ORDER BY marks DESC;
                    """.trimIndent() + "\n"
                )
            }
            ProjectTemplate.EMPTY_PROJECT -> {
                File(dir, "README.md").writeText("# $name\n\nCreated in PyStudio 2.0.\n")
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

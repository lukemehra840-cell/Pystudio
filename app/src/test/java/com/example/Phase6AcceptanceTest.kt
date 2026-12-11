package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.curriculum.AssessmentEngine
import com.example.core.curriculum.CurriculumCatalog
import com.example.core.curriculum.VerificationKind
import com.example.core.runtime.PyEvaluator
import com.example.core.sql.SqlStudioEngine
import com.example.core.storage.ProjectTemplate
import com.example.core.storage.WorkspaceFileManager
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase6AcceptanceTest {

    private fun runPython(source: String, stdinLines: List<String> = emptyList()): Pair<String, String> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(context.cacheDir, "phase6_py_test").apply { mkdirs() }
        val stdout = StringBuilder()
        val stderr = StringBuilder()
        var idx = 0
        runBlocking {
            val evaluator = PyEvaluator(
                workingDir = dir,
                onStdout = { stdout.append(it) },
                onStderr = { stderr.append(it) },
                onInput = {
                    val line = stdinLines.getOrNull(idx) ?: ""
                    idx++
                    line
                }
            )
            evaluator.executeSource(source, "test.py")
        }
        return stdout.toString().trim() to stderr.toString().trim()
    }

    @Test
    fun `required python snippets execute accurately offline`() {
        val (out1, err1) = runPython("print(\"Hello, PyStudio!\")")
        assertEquals("", err1)
        assertEquals("Hello, PyStudio!", out1)

        val (out2, err2) = runPython(
            source = "name = input(\"Name: \")\nprint(f\"Hi {name}\")",
            stdinLines = listOf("Aarav")
        )
        assertEquals("", err2)
        assertTrue(out2.contains("Hi Aarav"))

        val (out3, err3) = runPython("import math\nprint(math.sqrt(144))")
        assertEquals("", err3)
        assertEquals("12.0", out3)

        val (out4, err4) = runPython("for i in range(5):\n    print(i)")
        assertEquals("", err4)
        assertEquals("0\n1\n2\n3\n4", out4)
    }

    @Test
    fun `sql studio engine runs real sqlite ddl dml queries schema inspection and csv export`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = SqlStudioEngine(context)

        val starter = engine.ensureStarterDatabase()
        assertEquals("school_cs.db", starter)

        val dbName = engine.createDatabase("phase6_test_lab")
        assertTrue(dbName.endsWith(".db"))

        val createRes = engine.executeQuery(
            dbName,
            "CREATE TABLE books (id INTEGER PRIMARY KEY, title TEXT NOT NULL, price INTEGER);"
        )
        assertTrue(createRes.success)

        val insertRes = engine.executeQuery(
            dbName,
            "INSERT INTO books VALUES (1, 'Python Core', 450), (2, 'SQL Mastery', 380);"
        )
        assertTrue(insertRes.success)

        val selectRes = engine.executeQuery(
            dbName,
            "SELECT title, price FROM books WHERE price > 400 ORDER BY id;"
        )
        assertTrue(selectRes.success)
        assertTrue(selectRes.isResultSet)
        assertEquals(listOf("title", "price"), selectRes.columns)
        assertEquals(1, selectRes.rows.size)
        assertEquals("Python Core", selectRes.rows.first()[0])

        val schema = engine.inspectSchema(dbName)
        assertTrue(schema.any { it.tableName == "books" && it.columns.size == 3 })

        val csv = engine.exportCsv(selectRes.columns, selectRes.rows)
        assertTrue(csv.contains("title,price"))
        assertTrue(csv.contains("Python Core,450"))

        val syntaxErr = engine.executeQuery(dbName, "SELEC * FORM books;")
        assertFalse(syntaxErr.success)
        assertTrue(syntaxErr.message.isNotBlank())

        assertTrue(engine.deleteDatabase(dbName))
    }

    @Test
    fun `curriculum catalog schema is valid and assessment engine verifies real python and sql`() = runBlocking {
        val issues = CurriculumCatalog.validateCurriculumSchema()
        assertTrue("Expected zero curriculum schema issues, found: $issues", issues.isEmpty())
        assertTrue(com.example.core.curriculum.CurriculumTrack.entries.size >= 10)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val workDir = File(context.cacheDir, "phase6_assess").apply { mkdirs() }

        val pyLesson = CurriculumCatalog.lessons.first { it.verificationKind == VerificationKind.PYTHON_EXECUTION }
        val passPy = AssessmentEngine.evaluateLesson(pyLesson, pyLesson.solutionCode, workDir)
        assertTrue("Expected Python reference solution to pass: ${passPy.feedback}", passPy.passed)

        val failPy = AssessmentEngine.evaluateLesson(pyLesson, "print('wrong_output_12345')", workDir)
        assertFalse("Expected wrong Python output to fail", failPy.passed)

        val sqlLesson = CurriculumCatalog.lessons.first { it.verificationKind == VerificationKind.SQL_EXECUTION }
        val passSql = AssessmentEngine.evaluateLesson(sqlLesson, sqlLesson.solutionCode, workDir)
        assertTrue("Expected SQL reference solution to pass: ${passSql.feedback}", passSql.passed)

        val failSql = AssessmentEngine.evaluateLesson(sqlLesson, "SELECT 1;", workDir)
        assertFalse("Expected wrong SQL query to fail", failSql.passed)
    }

    @Test
    fun `workspace file manager creates runnable starter projects`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = WorkspaceFileManager(context)

        val portfolioDir = manager.createProjectFromTemplate("PortfolioTest", ProjectTemplate.PORTFOLIO_SITE)
        assertTrue(File(portfolioDir, "index.html").exists())
        assertTrue(File(portfolioDir, "style.css").exists())

        val webAppDir = manager.createProjectFromTemplate("WebAppTest", ProjectTemplate.WEB_APP)
        assertTrue(File(webAppDir, "index.html").exists())
        assertTrue(File(webAppDir, "script.js").exists())

        val sqlDir = manager.createProjectFromTemplate("SqlLabTest", ProjectTemplate.SQLITE_STUDENT_DB)
        assertTrue(File(sqlDir, "schema.sql").exists())

        val marksDir = manager.createProjectFromTemplate("MarksTest", ProjectTemplate.MARKS_CALCULATOR)
        val marksFile = File(marksDir, "main.py")
        assertTrue(marksFile.exists())
        val (out, err) = runPython(marksFile.readText())
        assertEquals("", err)
        assertTrue(out.isNotBlank())
    }
}

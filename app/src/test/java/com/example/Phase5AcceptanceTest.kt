package com.example

import com.example.core.language.EmmetEngine
import com.example.core.language.LanguageId
import com.example.core.language.UniversalLanguageEngine
import com.example.core.server.LocalHttpServerManager
import com.example.feature.apiclient.ApiClientExecutor
import com.example.feature.commandpalette.CommandPaletteMatcher
import com.example.feature.learning.AcademyTrack
import com.example.feature.learning.PythonAcademyCatalog
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase5AcceptanceTest {

    @Test
    fun emmetExpandsHtml5BoilerplateAndComplexExpressions() {
        val boilerplate = EmmetEngine.expandHtml("!")
        assertNotNull(boilerplate)
        assertTrue(boilerplate!!.contains("<!DOCTYPE html>"))
        assertTrue(boilerplate.contains("<meta name=\"viewport\""))

        val container = EmmetEngine.expandHtml("div.container")
        assertEquals("<div class=\"container\"></div>", container)

        val list = EmmetEngine.expandHtml("ul>li*5")
        assertNotNull(list)
        assertEquals(5, Regex("<li></li>").findAll(list!!).count())

        val nav = EmmetEngine.expandHtml("nav>ul>li*4>a")
        assertNotNull(nav)
        assertTrue(nav!!.contains("<nav>"))
        assertEquals(4, Regex("""<a href="#"></a>""").findAll(nav).count())

        val hero = EmmetEngine.expandHtml("section.hero>h1+p+button")
        assertNotNull(hero)
        assertTrue(hero!!.contains("<section class=\"hero\">"))
        assertTrue(hero.contains("<h1></h1>"))
        assertTrue(hero.contains("<p></p>"))
        assertTrue(hero.contains("<button></button>"))
    }

    @Test
    fun emmetAutoClosesHtmlTagsAndSkipsVoidElements() {
        val divClose = EmmetEngine.autoCloseHtmlTag("<div class=\"card\">")
        assertEquals("</div>" to 6, divClose)

        val imgClose = EmmetEngine.autoCloseHtmlTag("<img src=\"logo.png\">")
        assertNull(imgClose)

        val cssAbbrev = EmmetEngine.expandCss("df")
        assertEquals("display: flex;", cssAbbrev)
        assertEquals("padding: 16px;", EmmetEngine.expandCss("p16"))
    }

    @Test
    fun universalLanguageEngineProvidesHtmlCssJsAndPythonIntelliSense() {
        val tempDir = Files.createTempDirectory("pystudio_intellisense").toFile()
        try {
            File(tempDir, "style.css").writeText(".glass-card { display: flex; }\n.hero-title { color: #fff; }\n")
            File(tempDir, "helpers.py").writeText("def greet(): pass\n")

            // HTML attribute autocomplete
            val imgAttrs = UniversalLanguageEngine.suggestCompletions("<img ", 5, LanguageId.HTML, tempDir)
            assertTrue(imgAttrs.any { it.label == "src" })
            assertTrue(imgAttrs.any { it.label == "alt" })
            assertTrue(imgAttrs.any { it.label == "loading" })

            // HTML project CSS class autocomplete
            val cssClasses = UniversalLanguageEngine.suggestCompletions("<div class=\"gl", 14, LanguageId.HTML, tempDir)
            assertTrue(cssClasses.any { it.label == "glass-card" })

            // CSS property value autocomplete
            val cssVals = UniversalLanguageEngine.suggestCompletions("body { display: f", 17, LanguageId.CSS, tempDir)
            assertTrue(cssVals.any { it.label == "flex" })

            // JS member autocomplete
            val jsConsole = UniversalLanguageEngine.suggestCompletions("console.", 8, LanguageId.JAVASCRIPT, tempDir)
            assertTrue(jsConsole.any { it.label.startsWith("log") })
            val jsDoc = UniversalLanguageEngine.suggestCompletions("document.q", 10, LanguageId.JAVASCRIPT, tempDir)
            assertTrue(jsDoc.any { it.label.startsWith("querySelector") })

            // Python local project module autocomplete
            val pyMod = UniversalLanguageEngine.suggestCompletions("import hel", 10, LanguageId.PYTHON, tempDir)
            assertTrue(pyMod.any { it.label == "helpers" })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun universalDiagnosticsDetectHtmlAndJsIssues() {
        val htmlWithIssues = "<div id=\"a\"></div><div id=\"a\"><img src=\"x.png\">"
        val htmlDiags = UniversalLanguageEngine.analyzeDiagnostics(htmlWithIssues, "index.html", LanguageId.HTML)
        assertTrue(htmlDiags.any { it.message.contains("Duplicate id", ignoreCase = true) })
        assertTrue(htmlDiags.any { it.message.contains("alt", ignoreCase = true) })
        assertTrue(htmlDiags.any { it.message.contains("Unclosed", ignoreCase = true) })

        val badJs = "function demo() {\n  console.log(1)\n"
        val jsDiags = UniversalLanguageEngine.analyzeDiagnostics(badJs, "app.js", LanguageId.JAVASCRIPT)
        assertTrue(jsDiags.any { it.message.contains("Unclosed '{'", ignoreCase = true) })
    }

    @Test
    fun localhostServerServesProjectFilesAndBlocksPathTraversal() {
        val parentDir = Files.createTempDirectory("pystudio_server_parent").toFile()
        val projectDir = File(parentDir, "web_app").apply { mkdirs() }
        val secretOutside = File(parentDir, "secret.txt").apply { writeText("TOP_SECRET_OUTSIDE") }
        File(projectDir, "index.html").writeText("<html><body><h1>Hello PyStudio Server</h1></body></html>")
        File(projectDir, "style.css").writeText("body { color: #5ac8fa; }")

        val server = LocalHttpServerManager()
        try {
            // Direct unit check on path confinement
            assertNull(LocalHttpServerManager.resolveConfinedFile(projectDir, "/../secret.txt", "index.html"))
            assertNotNull(LocalHttpServerManager.resolveConfinedFile(projectDir, "/index.html", "index.html"))

            // Real HTTP loopback server test
            val started = server.startServer(projectDir, "Web App", preferredPort = 0, liveReload = true)
            assertTrue(started)
            val baseUrl = server.state.value.url
            assertTrue(baseUrl.startsWith("http://127.0.0.1:"))

            val htmlConn = URL("$baseUrl/").openConnection() as HttpURLConnection
            assertEquals(200, htmlConn.responseCode)
            val htmlBody = htmlConn.inputStream.bufferedReader().readText()
            assertTrue(htmlBody.contains("Hello PyStudio Server"))
            assertTrue(htmlBody.contains("/__pystudio_live_reload"))
            assertTrue(htmlConn.contentType.startsWith("text/html"))
            htmlConn.disconnect()

            val cssConn = URL("$baseUrl/style.css").openConnection() as HttpURLConnection
            assertEquals(200, cssConn.responseCode)
            assertTrue(cssConn.contentType.startsWith("text/css"))
            assertTrue(cssConn.inputStream.bufferedReader().readText().contains("#5ac8fa"))
            cssConn.disconnect()

            // Live Reload version bumps on file save
            val beforeVersion = server.state.value.reloadVersion
            server.notifyFileSaved("style.css")
            assertEquals(beforeVersion + 1, server.state.value.reloadVersion)

            // Verify secret file outside project root is strictly rejected (403 Forbidden)
            val traversalConn = URL("$baseUrl/%2e%2e/secret.txt").openConnection() as HttpURLConnection
            assertEquals(403, traversalConn.responseCode)
            traversalConn.disconnect()
            assertTrue(secretOutside.exists())
        } finally {
            server.stopServer()
            parentDir.deleteRecursively()
        }
    }

    @Test
    fun commandPaletteApiFormatterAndAcademyTracksWork() {
        assertTrue(CommandPaletteMatcher.fuzzyScore("lvs", "Live Server") > 0)
        assertTrue(CommandPaletteMatcher.fuzzyScore("zzzz", "Live Server") < 0)

        val pretty = ApiClientExecutor.prettyFormatBody("""{"ok":true,"count":3}""")
        assertTrue(pretty.contains("\n"))
        assertTrue(pretty.contains("\"ok\": true"))

        val tracks = PythonAcademyCatalog.lessons.map { it.track }.toSet()
        assertTrue(AcademyTrack.PYTHON in tracks)
        assertTrue(AcademyTrack.HTML5 in tracks)
        assertTrue(AcademyTrack.CSS3 in tracks)
        assertTrue(AcademyTrack.JAVASCRIPT in tracks)
        assertFalse(PythonAcademyCatalog.lessons.first().summaryFor("Hindi").isBlank())
        assertFalse(PythonAcademyCatalog.lessons.first().summaryFor("Hinglish").isBlank())
    }
}

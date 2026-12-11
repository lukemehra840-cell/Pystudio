package com.example.core.language

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.core.designsystem.SyntaxColors
import java.io.File

enum class ExecutionCapability(val badge: String) {
    OFFLINE_PYTHON("Offline Python 3.12"),
    WEB_PREVIEW("Live Server & Browser"),
    STATIC_ASSET("Web Asset"),
    EDIT_ONLY("Editor & Syntax Only")
}

enum class LanguageId(
    val displayName: String,
    val extensions: Set<String>,
    val commentPrefix: String,
    val execution: ExecutionCapability
) {
    PYTHON("Python", setOf("py", "pyw"), "# ", ExecutionCapability.OFFLINE_PYTHON),
    HTML("HTML5", setOf("html", "htm"), "<!-- ", ExecutionCapability.WEB_PREVIEW),
    CSS("CSS3", setOf("css"), "/* ", ExecutionCapability.STATIC_ASSET),
    JAVASCRIPT("JavaScript", setOf("js", "mjs", "jsx"), "// ", ExecutionCapability.WEB_PREVIEW),
    TYPESCRIPT("TypeScript", setOf("ts", "tsx"), "// ", ExecutionCapability.EDIT_ONLY),
    JSON("JSON", setOf("json"), "// ", ExecutionCapability.STATIC_ASSET),
    MARKDOWN("Markdown", setOf("md", "markdown"), "<!-- ", ExecutionCapability.WEB_PREVIEW),
    XML("XML", setOf("xml"), "<!-- ", ExecutionCapability.EDIT_ONLY),
    SVG("SVG", setOf("svg"), "<!-- ", ExecutionCapability.WEB_PREVIEW),
    YAML("YAML", setOf("yaml", "yml"), "# ", ExecutionCapability.EDIT_ONLY),
    SQL("SQL", setOf("sql"), "-- ", ExecutionCapability.EDIT_ONLY),
    TOML("TOML", setOf("toml"), "# ", ExecutionCapability.EDIT_ONLY),
    PLAIN("Plain Text", setOf("txt", "env", "gitignore"), "# ", ExecutionCapability.EDIT_ONLY);

    companion object {
        fun fromFileName(fileName: String): LanguageId {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { ext in it.extensions } ?: PLAIN
        }
    }
}

/**
 * Unified universal language provider powering syntax highlighting, diagnostics,
 * IntelliSense autocomplete, symbol outlines, and formatting across Python,
 * HTML5, CSS3, JavaScript ES6+, TypeScript, JSON, Markdown, XML/SVG, YAML, SQL, and TOML.
 */
object UniversalLanguageEngine {

    private val JS_KEYWORDS = setOf(
        "async", "await", "break", "case", "catch", "class", "const", "continue",
        "default", "delete", "do", "else", "export", "extends", "false", "finally",
        "for", "from", "function", "if", "import", "in", "instanceof", "let", "new",
        "null", "of", "return", "static", "super", "switch", "this", "throw", "true",
        "try", "typeof", "undefined", "var", "void", "while", "yield", "interface", "type"
    )

    private val JS_GLOBALS = setOf(
        "console", "document", "window", "Math", "Array", "Object", "String", "Number",
        "JSON", "Promise", "fetch", "localStorage", "sessionStorage", "setTimeout",
        "setInterval", "Date", "RegExp", "Map", "Set", "Error"
    )

    private val SQL_KEYWORDS = setOf(
        "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "SET",
        "DELETE", "CREATE", "TABLE", "DROP", "ALTER", "JOIN", "LEFT", "INNER",
        "ON", "GROUP", "BY", "ORDER", "LIMIT", "PRIMARY", "KEY", "NOT", "NULL", "AND", "OR"
    )

    private val HTML_TAG_ATTRS: Map<String, List<Pair<String, String>>> = mapOf(
        "div" to listOf("class" to "CSS classes", "id" to "Unique identifier", "style" to "Inline styles", "role" to "ARIA role", "data-" to "Custom data attribute"),
        "img" to listOf("src" to "Image URL or path", "alt" to "Accessible alternative text", "width" to "Intrinsic width", "height" to "Intrinsic height", "loading" to "lazy | eager", "decoding" to "async | sync | auto"),
        "input" to listOf("type" to "text | email | password | number | checkbox", "name" to "Form field name", "placeholder" to "Hint text", "required" to "Mandatory field", "value" to "Initial value", "autocomplete" to "Browser autofill hint"),
        "a" to listOf("href" to "Target URL", "target" to "_blank | _self", "rel" to "noopener noreferrer", "aria-label" to "Accessible label"),
        "button" to listOf("type" to "button | submit | reset", "disabled" to "Disable interaction", "aria-label" to "Screen reader label", "class" to "CSS classes"),
        "form" to listOf("action" to "Submission endpoint", "method" to "GET | POST", "novalidate" to "Skip browser validation"),
        "link" to listOf("rel" to "stylesheet | icon", "href" to "Stylesheet path"),
        "script" to listOf("src" to "JavaScript file path", "defer" to "Defer execution", "type" to "module")
    )

    private val CSS_PROPERTY_VALUES: Map<String, List<String>> = mapOf(
        "display" to listOf("flex", "grid", "block", "inline", "inline-block", "inline-flex", "none", "contents"),
        "justify-content" to listOf("flex-start", "center", "flex-end", "space-between", "space-around", "space-evenly"),
        "align-items" to listOf("stretch", "center", "flex-start", "flex-end", "baseline"),
        "flex-direction" to listOf("row", "column", "row-reverse", "column-reverse"),
        "position" to listOf("relative", "absolute", "fixed", "sticky", "static"),
        "overflow" to listOf("hidden", "auto", "scroll", "visible", "clip"),
        "text-align" to listOf("left", "center", "right", "justify"),
        "font-weight" to listOf("400", "500", "600", "700", "bold", "normal"),
        "cursor" to listOf("pointer", "default", "grab", "text", "not-allowed")
    )

    private val CSS_PROPERTIES = listOf(
        "display" to "Layout box type", "flex-direction" to "Flex axis direction",
        "justify-content" to "Main-axis alignment", "align-items" to "Cross-axis alignment",
        "gap" to "Grid/flex spacing", "grid-template-columns" to "Grid column tracks",
        "background" to "Background shorthand", "background-color" to "Fill color",
        "color" to "Foreground text color", "backdrop-filter" to "Blur/glass backdrop effect",
        "border" to "Border width style color", "border-radius" to "Corner rounding",
        "box-shadow" to "Drop shadow effect", "padding" to "Inner spacing",
        "margin" to "Outer spacing", "width" to "Element width", "height" to "Element height",
        "max-width" to "Upper width constraint", "min-height" to "Lower height constraint",
        "font-family" to "Typeface stack", "font-size" to "Text size", "font-weight" to "Text weight",
        "line-height" to "Line vertical rhythm", "position" to "Positioning scheme",
        "z-index" to "Stacking order", "opacity" to "Transparency 0..1",
        "transform" to "2D/3D transforms", "transition" to "Animated property transitions",
        "animation" to "Keyframe animation"
    )

    private val JS_OBJECT_MEMBERS: Map<String, List<Pair<String, String>>> = mapOf(
        "console" to listOf("log(" to "console.log(...data)", "warn(" to "console.warn(...data)", "error(" to "console.error(...data)", "table(" to "console.table(data)", "time(" to "console.time(label)", "clear()" to "Clear console"),
        "document" to listOf("querySelector(" to "document.querySelector(selector)", "querySelectorAll(" to "document.querySelectorAll(selector)", "getElementById(" to "document.getElementById(id)", "createElement(" to "document.createElement(tag)", "addEventListener(" to "document.addEventListener(type, fn)", "body" to "HTMLBodyElement"),
        "window" to listOf("addEventListener(" to "window.addEventListener(type, fn)", "setTimeout(" to "setTimeout(fn, ms)", "setInterval(" to "setInterval(fn, ms)", "requestAnimationFrame(" to "RAF callback", "fetch(" to "fetch(url, options)", "location" to "Window location"),
        "Math" to listOf("sqrt(" to "Math.sqrt(x)", "floor(" to "Math.floor(x)", "ceil(" to "Math.ceil(x)", "round(" to "Math.round(x)", "random()" to "Random [0, 1)", "max(" to "Math.max(...v)", "min(" to "Math.min(...v)", "PI" to "3.14159..."),
        "Array" to listOf("isArray(" to "Array.isArray(val)", "from(" to "Array.from(iterable)"),
        "JSON" to listOf("stringify(" to "JSON.stringify(val, null, 2)", "parse(" to "JSON.parse(text)"),
        "localStorage" to listOf("getItem(" to "localStorage.getItem(key)", "setItem(" to "localStorage.setItem(key, value)", "removeItem(" to "localStorage.removeItem(key)", "clear()" to "Clear storage")
    )

    fun highlight(code: String, language: LanguageId, colors: SyntaxColors): AnnotatedString {
        if (language == LanguageId.PYTHON) return PythonLanguageEngine.highlight(code, colors)
        return when (language) {
            LanguageId.HTML, LanguageId.XML, LanguageId.SVG -> highlightMarkup(code, colors)
            LanguageId.CSS -> highlightCss(code, colors)
            LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT -> highlightJs(code, colors)
            LanguageId.JSON -> highlightJson(code, colors)
            LanguageId.MARKDOWN -> highlightMarkdown(code, colors)
            LanguageId.SQL -> highlightSql(code, colors)
            else -> AnnotatedString(code)
        }
    }

    private fun highlightMarkup(code: String, colors: SyntaxColors): AnnotatedString = buildAnnotatedString {
        append(code)
        Regex("""<!--[\s\S]*?-->""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
        }
        Regex("""</?[a-zA-Z][a-zA-Z0-9:-]*""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.keyword, fontWeight = FontWeight.SemiBold), it.range.first, it.range.last + 1)
        }
        Regex("""\s([a-zA-Z_:][a-zA-Z0-9_.:-]*)\s*=""").findAll(code).forEach { m ->
            val g = m.groups[1] ?: return@forEach
            addStyle(SpanStyle(color = colors.functionName), g.range.first, g.range.last + 1)
        }
        Regex(""""[^"]*"|'[^']*'""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.string), it.range.first, it.range.last + 1)
        }
        Regex("""&[a-zA-Z0-9#]+;""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.decorator), it.range.first, it.range.last + 1)
        }
    }

    private fun highlightCss(code: String, colors: SyntaxColors): AnnotatedString = buildAnnotatedString {
        append(code)
        Regex("""/\*[\s\S]*?\*/""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
        }
        Regex("""@[a-zA-Z-]+""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.decorator, fontWeight = FontWeight.SemiBold), it.range.first, it.range.last + 1)
        }
        Regex("""([a-zA-Z-]+)\s*:""").findAll(code).forEach { m ->
            val g = m.groups[1] ?: return@forEach
            addStyle(SpanStyle(color = colors.builtin), g.range.first, g.range.last + 1)
        }
        Regex("""#[0-9a-fA-F]{3,8}\b|\b\d+(?:\.\d+)?(?:px|rem|em|%|vh|vw|deg|s|ms)?\b""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.number), it.range.first, it.range.last + 1)
        }
        Regex(""""[^"]*"|'[^']*'""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.string), it.range.first, it.range.last + 1)
        }
    }

    private fun highlightJs(code: String, colors: SyntaxColors): AnnotatedString = buildAnnotatedString {
        append(code)
        Regex("""//[^\n]*|/\*[\s\S]*?\*/""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
        }
        Regex(""""(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.string), it.range.first, it.range.last + 1)
        }
        Regex("""\b\d+(?:\.\d+)?\b""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.number), it.range.first, it.range.last + 1)
        }
        Regex("""\b([a-zA-Z_$][a-zA-Z0-9_$]*)\b""").findAll(code).forEach { m ->
            val w = m.value
            when {
                w in JS_KEYWORDS -> addStyle(SpanStyle(color = colors.keyword, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
                w in JS_GLOBALS -> addStyle(SpanStyle(color = colors.builtin), m.range.first, m.range.last + 1)
                m.range.last + 1 < code.length && code[m.range.last + 1] == '(' ->
                    addStyle(SpanStyle(color = colors.functionName), m.range.first, m.range.last + 1)
            }
        }
    }

    private fun highlightJson(code: String, colors: SyntaxColors): AnnotatedString = buildAnnotatedString {
        append(code)
        Regex(""""([^"\\]|\\.)*"\s*:""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.builtin, fontWeight = FontWeight.Medium), it.range.first, it.range.last)
        }
        Regex(""":\s*("(?:[^"\\]|\\.)*")""").findAll(code).forEach { m ->
            val g = m.groups[1] ?: return@forEach
            addStyle(SpanStyle(color = colors.string), g.range.first, g.range.last + 1)
        }
        Regex("""\b(?:true|false|null)\b""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.keyword, fontWeight = FontWeight.SemiBold), it.range.first, it.range.last + 1)
        }
        Regex("""-?\b\d+(?:\.\d+)?\b""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.number), it.range.first, it.range.last + 1)
        }
    }

    private fun highlightMarkdown(code: String, colors: SyntaxColors): AnnotatedString = buildAnnotatedString {
        append(code)
        Regex("""^#{1,6}\s.*$""", RegexOption.MULTILINE).findAll(code).forEach {
            addStyle(SpanStyle(color = colors.keyword, fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1)
        }
        Regex("""`[^`]+`""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.string), it.range.first, it.range.last + 1)
        }
    }

    private fun highlightSql(code: String, colors: SyntaxColors): AnnotatedString = buildAnnotatedString {
        append(code)
        Regex("""--[^\n]*""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
        }
        Regex("""'[^']*'""").findAll(code).forEach {
            addStyle(SpanStyle(color = colors.string), it.range.first, it.range.last + 1)
        }
        Regex("""\b[a-zA-Z_]+\b""").findAll(code).forEach {
            if (it.value.uppercase() in SQL_KEYWORDS) {
                addStyle(SpanStyle(color = colors.keyword, fontWeight = FontWeight.SemiBold), it.range.first, it.range.last + 1)
            }
        }
    }

    fun analyzeDiagnostics(code: String, fileName: String, language: LanguageId): List<CodeDiagnostic> {
        return when (language) {
            LanguageId.PYTHON -> {
                val base = PythonLanguageEngine.analyzeDiagnostics(code, fileName).toMutableList()
                // Unused import check (warning)
                val lines = code.lines()
                lines.forEachIndexed { idx, line ->
                    Regex("""^\s*import\s+([a-zA-Z_]\w*)\s*$""").matchEntire(line)?.let { m ->
                        val mod = m.groupValues[1]
                        val usageCount = Regex("""\b${Regex.escape(mod)}\b""").findAll(code).count()
                        if (usageCount <= 1) {
                            base.add(CodeDiagnostic(idx + 1, 1, "Unused import '$mod'", isError = false))
                        }
                    }
                }
                base
            }
            LanguageId.HTML -> analyzeHtmlDiagnostics(code)
            LanguageId.CSS -> analyzeCssDiagnostics(code)
            LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT -> analyzeJsDiagnostics(code)
            else -> emptyList()
        }
    }

    private fun analyzeHtmlDiagnostics(code: String): List<CodeDiagnostic> {
        val issues = mutableListOf<CodeDiagnostic>()
        val seenIds = mutableMapOf<String, Int>()
        val openStack = ArrayDeque<Pair<String, Int>>()
        val lines = code.lines()
        lines.forEachIndexed { idx, line ->
            val ln = idx + 1
            // Duplicate ID check
            Regex("""\bid\s*=\s*["']([^"']+)["']""").findAll(line).forEach { m ->
                val idVal = m.groupValues[1]
                if (idVal in seenIds) {
                    issues.add(CodeDiagnostic(ln, m.range.first + 1, "Duplicate id=\"$idVal\" (first seen on line ${seenIds[idVal]})", isError = true))
                } else seenIds[idVal] = ln
            }
            // Accessibility check: <img> without alt
            Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(line).forEach { m ->
                if (!m.value.contains("alt=", ignoreCase = true)) {
                    issues.add(CodeDiagnostic(ln, m.range.first + 1, "Accessibility: <img> should include an alt attribute", isError = false))
                }
            }
            // Unclosed tag tracking
            Regex("""<(/?)([a-zA-Z][a-zA-Z0-9-]*)([^>]*)>""").findAll(line).forEach { m ->
                val isClose = m.groupValues[1] == "/"
                val tag = m.groupValues[2].lowercase()
                val attrs = m.groupValues[3]
                if (tag in EmmetEngine.HTML_VOID_ELEMENTS || attrs.trimEnd().endsWith("/")) return@forEach
                if (!isClose) {
                    openStack.addLast(tag to ln)
                } else {
                    if (openStack.isNotEmpty() && openStack.last().first == tag) {
                        openStack.removeLast()
                    } else if (openStack.any { it.first == tag }) {
                        while (openStack.isNotEmpty() && openStack.last().first != tag) {
                            val unclosed = openStack.removeLast()
                            issues.add(CodeDiagnostic(unclosed.second, 1, "Unclosed <${unclosed.first}> tag", isError = true))
                        }
                        if (openStack.isNotEmpty()) openStack.removeLast()
                    }
                }
            }
        }
        for ((tag, ln) in openStack) {
            issues.add(CodeDiagnostic(ln, 1, "Unclosed <$tag> tag", isError = true))
        }
        return issues
    }

    private fun analyzeCssDiagnostics(code: String): List<CodeDiagnostic> {
        val issues = mutableListOf<CodeDiagnostic>()
        var depth = 0
        val currentProps = mutableSetOf<String>()
        code.lines().forEachIndexed { idx, line ->
            val ln = idx + 1
            for (c in line) {
                if (c == '{') { depth++; currentProps.clear() }
                else if (c == '}') {
                    depth--
                    if (depth < 0) issues.add(CodeDiagnostic(ln, 1, "Unexpected '}' in CSS", isError = true))
                    currentProps.clear()
                }
            }
            if (depth > 0) {
                Regex("""^\s*([a-zA-Z-]+)\s*:""").find(line)?.let { m ->
                    val prop = m.groupValues[1].lowercase()
                    if (!currentProps.add(prop)) {
                        issues.add(CodeDiagnostic(ln, 1, "Duplicate CSS property '$prop' in rule", isError = false))
                    }
                }
            }
        }
        if (depth > 0) issues.add(CodeDiagnostic(code.lines().size, 1, "Unclosed CSS block '{'", isError = true))
        return issues
    }

    private fun analyzeJsDiagnostics(code: String): List<CodeDiagnostic> {
        val issues = mutableListOf<CodeDiagnostic>()
        var braces = 0
        var parens = 0
        code.lines().forEachIndexed { idx, line ->
            val stripped = line.replace(Regex(""""[^"]*"|'[^']*'|//.*"""), "")
            for (c in stripped) {
                when (c) {
                    '{' -> braces++; '}' -> braces--
                    '(' -> parens++; ')' -> parens--
                }
            }
            if (braces < 0) issues.add(CodeDiagnostic(idx + 1, 1, "Unexpected '}'", isError = true))
            if (parens < 0) issues.add(CodeDiagnostic(idx + 1, 1, "Unexpected ')'", isError = true))
        }
        if (braces > 0) issues.add(CodeDiagnostic(code.lines().size, 1, "Unclosed '{' block", isError = true))
        if (parens > 0) issues.add(CodeDiagnostic(code.lines().size, 1, "Unclosed '(' expression", isError = true))
        return issues
    }

    fun suggestCompletions(
        code: String,
        cursorOffset: Int,
        language: LanguageId,
        projectDir: File? = null
    ): List<CompletionItem> {
        val safeCursor = cursorOffset.coerceIn(0, code.length)
        val before = code.substring(0, safeCursor)

        return when (language) {
            LanguageId.PYTHON -> {
                val base = PythonLanguageEngine.suggestCompletions(code, safeCursor).toMutableList()
                // Add local project .py modules when typing after 'import ' or 'from '
                if (projectDir != null && projectDir.isDirectory) {
                    val importMatch = Regex("""(?:import|from)\s+([a-zA-Z0-9_]*)$""").find(before)
                    if (importMatch != null) {
                        val pref = importMatch.groupValues[1]
                        projectDir.listFiles()
                            ?.filter { it.isFile && it.name.endsWith(".py") }
                            ?.map { it.name.removeSuffix(".py") }
                            ?.filter { it.startsWith(pref, ignoreCase = true) && it != pref }
                            ?.forEach { mod ->
                                base.add(0, CompletionItem(mod, mod.drop(pref.length), "local project module", CompletionKind.MODULE))
                            }
                    }
                }
                base.distinctBy { it.label }.take(10)
            }
            LanguageId.HTML -> suggestHtmlCompletions(before, projectDir)
            LanguageId.CSS -> suggestCssCompletions(before)
            LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT -> suggestJsCompletions(before, code)
            else -> emptyList()
        }
    }

    private fun suggestHtmlCompletions(before: String, projectDir: File?): List<CompletionItem> {
        // Inside an opening tag: e.g. <img s  or <input t  or <div class="
        val openTagMatch = Regex("""<([a-zA-Z][a-zA-Z0-9-]*)\s+([^<>]*)$""").find(before)
        if (openTagMatch != null) {
            val tag = openTagMatch.groupValues[1].lowercase()
            val tail = openTagMatch.groupValues[2]

            // Class attribute suggestions from project CSS files
            val classValMatch = Regex("""class=["']([^"']*)$""").find(tail)
            if (classValMatch != null && projectDir != null) {
                val pref = classValMatch.groupValues[1].substringAfterLast(' ')
                val cssClasses = collectProjectCssClasses(projectDir)
                return cssClasses.filter { it.startsWith(pref, ignoreCase = true) }.take(8).map { cls ->
                    CompletionItem(cls, cls.drop(pref.length), "project CSS class", CompletionKind.VARIABLE)
                }
            }

            // src/href path suggestions from project files
            val pathMatch = Regex("""(?:src|href)=["']([^"']*)$""").find(tail)
            if (pathMatch != null && projectDir != null) {
                val pref = pathMatch.groupValues[1]
                return (projectDir.listFiles()?.filter { it.isFile }?.map { it.name } ?: emptyList())
                    .filter { it.startsWith(pref, ignoreCase = true) }
                    .take(8)
                    .map { fn -> CompletionItem(fn, fn.drop(pref.length), "workspace file", CompletionKind.MODULE) }
            }

            val attrPrefix = tail.substringAfterLast(' ').lowercase()
            val attrs = HTML_TAG_ATTRS[tag] ?: listOf(
                "class" to "CSS classes", "id" to "Unique ID", "style" to "Inline CSS", "aria-label" to "Accessibility label"
            )
            return attrs.filter { it.first.startsWith(attrPrefix) }.map { (attr, doc) ->
                val insert = "${attr.drop(attrPrefix.length)}=\"\""
                CompletionItem(attr, insert, doc, CompletionKind.METHOD, cursorOffsetFromEnd = 1)
            }
        }

        // Tag name completion after '<'
        val tagPrefixMatch = Regex("""<([a-zA-Z0-9]*)$""").find(before)
        if (tagPrefixMatch != null) {
            val pref = tagPrefixMatch.groupValues[1].lowercase()
            val tags = listOf("div", "section", "header", "nav", "main", "footer", "article", "h1", "h2", "p", "a", "img", "input", "button", "form", "ul", "li", "span", "canvas", "script", "link")
            return tags.filter { it.startsWith(pref) }.take(8).map { t ->
                val ins = if (t in EmmetEngine.HTML_VOID_ELEMENTS) "${t.drop(pref.length)} >" else "${t.drop(pref.length)}></$t>"
                val back = if (t in EmmetEngine.HTML_VOID_ELEMENTS) 1 else t.length + 3
                CompletionItem("<$t>", ins, "HTML5 element", CompletionKind.KEYWORD, cursorOffsetFromEnd = back)
            }
        }
        return emptyList()
    }

    private fun suggestCssCompletions(before: String): List<CompletionItem> {
        // Property value completion: e.g. display: f  or justify-content: c
        val valMatch = Regex("""([a-zA-Z-]+)\s*:\s*([a-zA-Z0-9_-]*)$""").find(before)
        if (valMatch != null) {
            val prop = valMatch.groupValues[1].lowercase()
            val pref = valMatch.groupValues[2].lowercase()
            val candidates = CSS_PROPERTY_VALUES[prop] ?: return emptyList()
            return candidates.filter { it.startsWith(pref) }.map { v ->
                CompletionItem(v, "${v.drop(pref.length)};", "$prop value", CompletionKind.BUILTIN)
            }
        }
        // Property name completion
        val propMatch = Regex("""([a-zA-Z-]+)$""").find(before) ?: return emptyList()
        val pref = propMatch.groupValues[1].lowercase()
        if (pref.isEmpty()) return emptyList()
        return CSS_PROPERTIES.filter { it.first.startsWith(pref) }.take(8).map { (p, doc) ->
            CompletionItem(p, "${p.drop(pref.length)}: ", doc, CompletionKind.METHOD)
        }
    }

    private fun suggestJsCompletions(before: String, fullCode: String): List<CompletionItem> {
        val dotMatch = Regex("""([a-zA-Z_$][a-zA-Z0-9_$]*)\.([a-zA-Z0-9_$]*)$""").find(before)
        if (dotMatch != null) {
            val owner = dotMatch.groupValues[1]
            val pref = dotMatch.groupValues[2]
            val members = JS_OBJECT_MEMBERS[owner] ?: listOf(
                "map(" to "Array.map(fn)", "filter(" to "Array.filter(fn)", "forEach(" to "Array.forEach(fn)",
                "push(" to "Array.push(item)", "includes(" to "includes(val)", "length" to "length property",
                "addEventListener(" to "Element.addEventListener(evt, fn)", "textContent" to "Element text"
            )
            return members.filter { it.first.startsWith(pref, ignoreCase = true) }.take(8).map { (m, detail) ->
                val ins = if (m.endsWith("(")) "${m.drop(pref.length)})" else m.drop(pref.length)
                val back = if (m.endsWith("(")) 1 else 0
                CompletionItem(m.removeSuffix("("), ins, detail, CompletionKind.METHOD, cursorOffsetFromEnd = back)
            }
        }
        val wordMatch = Regex("""([a-zA-Z_$][a-zA-Z0-9_$]*)$""").find(before) ?: return emptyList()
        val pref = wordMatch.groupValues[1]
        if (pref.isEmpty()) return emptyList()
        val results = mutableListOf<CompletionItem>()
        // Local JS declarations
        Regex("""(?:const|let|var|function)\s+([a-zA-Z_$][a-zA-Z0-9_$]*)""").findAll(fullCode).forEach { m ->
            val name = m.groupValues[1]
            if (name.startsWith(pref, ignoreCase = true) && name != pref) {
                results.add(CompletionItem(name, name.drop(pref.length), "local symbol", CompletionKind.VARIABLE))
            }
        }
        JS_GLOBALS.filter { it.startsWith(pref, ignoreCase = true) && it != pref }.forEach { g ->
            results.add(CompletionItem(g, g.drop(pref.length), "Web / JS API", CompletionKind.BUILTIN))
        }
        JS_KEYWORDS.filter { it.startsWith(pref, ignoreCase = true) && it != pref }.forEach { kw ->
            results.add(CompletionItem(kw, "${kw.drop(pref.length)} ", "ES6 keyword", CompletionKind.KEYWORD))
        }
        return results.distinctBy { it.label }.take(10)
    }

    private fun collectProjectCssClasses(projectDir: File): List<String> {
        val classes = linkedSetOf<String>()
        projectDir.listFiles()?.filter { it.isFile && it.name.endsWith(".css") }?.forEach { file ->
            runCatching {
                Regex("""\.([a-zA-Z_-][a-zA-Z0-9_-]*)\s*[,{:]""").findAll(file.readText()).forEach {
                    classes.add(it.groupValues[1])
                }
            }
        }
        return classes.toList()
    }

    fun extractSymbols(code: String, language: LanguageId): List<CodeSymbol> = when (language) {
        LanguageId.PYTHON -> PythonLanguageEngine.extractSymbols(code)
        LanguageId.HTML -> {
            val out = mutableListOf<CodeSymbol>()
            code.lines().forEachIndexed { i, ln ->
                Regex("""<(header|nav|main|section|article|footer|form|div)\b[^>]*(?:id|class)=["']([^"']+)["']""").find(ln)?.let { m ->
                    out.add(CodeSymbol("<${m.groupValues[1]}> ${m.groupValues[2]}", SymbolKind.CLASS, i + 1, "<${m.groupValues[1]} ${m.groupValues[2]}>"))
                }
            }
            out
        }
        LanguageId.CSS -> {
            val out = mutableListOf<CodeSymbol>()
            code.lines().forEachIndexed { i, ln ->
                Regex("""^([.#@a-zA-Z][^{]+)\{""").find(ln.trim())?.let { m ->
                    val sel = m.groupValues[1].trim()
                    out.add(CodeSymbol(sel, SymbolKind.CLASS, i + 1, sel))
                }
            }
            out
        }
        LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT -> {
            val out = mutableListOf<CodeSymbol>()
            code.lines().forEachIndexed { i, ln ->
                Regex("""(?:async\s+)?function\s+([a-zA-Z_$]\w*)\s*(\([^)]*\))""").find(ln)?.let { m ->
                    out.add(CodeSymbol(m.groupValues[1], SymbolKind.FUNCTION, i + 1, "function ${m.groupValues[1]}${m.groupValues[2]}"))
                }
                Regex("""class\s+([a-zA-Z_$]\w*)""").find(ln)?.let { m ->
                    out.add(CodeSymbol(m.groupValues[1], SymbolKind.CLASS, i + 1, "class ${m.groupValues[1]}"))
                }
            }
            out
        }
        else -> emptyList()
    }

    fun formatCode(code: String, language: LanguageId, tabWidth: Int = 4): String {
        val spaces = " ".repeat(tabWidth)
        return code.lines().joinToString("\n") { it.trimEnd().replace("\t", spaces) }.trimEnd('\n') + "\n"
    }
}

class UniversalSyntaxVisualTransformation(
    private val language: LanguageId,
    private val colors: SyntaxColors
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = UniversalLanguageEngine.highlight(text.text, language, colors)
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

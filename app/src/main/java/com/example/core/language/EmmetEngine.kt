package com.example.core.language

/**
 * Genuine VS Code-style Emmet abbreviation expansion engine supporting
 * HTML5 boilerplate (!), nesting (>), siblings (+), multiplication (*N),
 * classes (.cls), IDs (#id), attributes ([k=v]), numbering ($), text ({txt}),
 * CSS abbreviations, and HTML auto-closing tags.
 */
object EmmetEngine {

    val HTML_VOID_ELEMENTS = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input",
        "link", "meta", "param", "source", "track", "wbr"
    )

    private val CSS_ABBREVS = mapOf(
        "df" to "display: flex;",
        "dg" to "display: grid;",
        "db" to "display: block;",
        "dn" to "display: none;",
        "dib" to "display: inline-block;",
        "jcc" to "justify-content: center;",
        "jcsb" to "justify-content: space-between;",
        "jcsa" to "justify-content: space-around;",
        "jcfe" to "justify-content: flex-end;",
        "aic" to "align-items: center;",
        "aifs" to "align-items: flex-start;",
        "aife" to "align-items: flex-end;",
        "fdc" to "flex-direction: column;",
        "fdr" to "flex-direction: row;",
        "posr" to "position: relative;",
        "posa" to "position: absolute;",
        "posf" to "position: fixed;",
        "tac" to "text-align: center;",
        "m0" to "margin: 0;",
        "p0" to "padding: 0;",
        "w100p" to "width: 100%;",
        "h100p" to "height: 100%;",
        "h100vh" to "height: 100vh;",
        "br8" to "border-radius: 8px;",
        "br16" to "border-radius: 16px;",
        "bgc" to "background-color: #111827;",
        "glass" to "background: rgba(255, 255, 255, 0.12);\nbackdrop-filter: blur(18px);\nborder: 1px solid rgba(255, 255, 255, 0.22);\nborder-radius: 16px;"
    )

    val HTML5_BOILERPLATE = """
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>PyStudio Web App</title>
    <link rel="stylesheet" href="style.css">
</head>
<body>
    <main>
        <h1>Hello from PyStudio</h1>
    </main>
    <script src="script.js"></script>
</body>
</html>
    """.trimIndent()

    data class EmmetPreview(
        val abbreviation: String,
        val startOffset: Int,
        val endOffset: Int,
        val expanded: String
    )

    fun detectAbbreviationAtCursor(
        text: String,
        cursor: Int,
        language: LanguageId
    ): EmmetPreview? {
        if (language != LanguageId.HTML && language != LanguageId.CSS) return null
        val safeCursor = cursor.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (safeCursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        val before = text.substring(lineStart, safeCursor)
        val trimmedLeft = before.trimStart()
        val tokenStartInLine = before.lastIndexOfAny(charArrayOf(' ', '\t')).let { if (it == -1) 0 else it + 1 }
        val candidate = before.substring(tokenStartInLine)
        if (candidate.isEmpty() || candidate.startsWith("<") || candidate.endsWith(";")) return null

        val expanded = when (language) {
            LanguageId.HTML -> expandHtml(candidate, baseIndent = before.takeWhile { it == ' ' || it == '\t' })
            LanguageId.CSS -> expandCss(candidate)
            else -> null
        } ?: return null

        if (expanded == candidate) return null
        return EmmetPreview(
            abbreviation = candidate,
            startOffset = lineStart + tokenStartInLine,
            endOffset = safeCursor,
            expanded = expanded
        )
    }

    fun expandCss(abbrev: String): String? {
        CSS_ABBREVS[abbrev]?.let { return it }
        // Dynamic numeric shorthand e.g. p16 -> padding: 16px; m24 -> margin: 24px; gap12 -> gap: 12px;
        Regex("""^(m|p|mt|mb|ml|mr|pt|pb|pl|pr|w|h|fz|gap|br)(\d+)(px|rem|em|%|vh|vw)?$""").matchEntire(abbrev)?.let { m ->
            val prop = when (m.groupValues[1]) {
                "m" -> "margin"; "mt" -> "margin-top"; "mb" -> "margin-bottom"; "ml" -> "margin-left"; "mr" -> "margin-right"
                "p" -> "padding"; "pt" -> "padding-top"; "pb" -> "padding-bottom"; "pl" -> "padding-left"; "pr" -> "padding-right"
                "w" -> "width"; "h" -> "height"; "fz" -> "font-size"; "gap" -> "gap"; "br" -> "border-radius"
                else -> return null
            }
            val unit = m.groupValues[3].ifEmpty { "px" }
            return "$prop: ${m.groupValues[2]}$unit;"
        }
        return null
    }

    fun expandHtml(abbrev: String, baseIndent: String = ""): String? {
        val clean = abbrev.trim()
        if (clean.isEmpty()) return null
        if (clean == "!") return HTML5_BOILERPLATE

        // Require at least one Emmet operator or known HTML tag so plain prose isn't accidentally expanded
        val hasOperator = clean.any { it in ".#>*+[{" }
        val knownTag = clean.lowercase() in KNOWN_HTML_TAGS
        if (!hasOperator && !knownTag) return null

        val parsed = parseSequence(clean) ?: return null
        return renderNodes(parsed, baseIndent).trimEnd()
    }

    /**
     * Auto-closes an HTML opening tag when the user types '>' (e.g. `<div class="box">` -> `<div class="box"></div>`).
     * Returns pair of (closingTagText, cursorBackOffset) or null.
     */
    fun autoCloseHtmlTag(textBeforeCursor: String): Pair<String, Int>? {
        val m = Regex("""<([a-zA-Z][a-zA-Z0-9-]*)(?:\s+[^<>]*)?>$""").find(textBeforeCursor) ?: return null
        val fullTag = m.value
        if (fullTag.endsWith("/>")) return null
        val tagName = m.groupValues[1].lowercase()
        if (tagName in HTML_VOID_ELEMENTS) return null
        val closing = "</$tagName>"
        return closing to closing.length
    }

    private data class EmmetNode(
        val tag: String,
        val id: String?,
        val classes: List<String>,
        val attrs: List<Pair<String, String>>,
        val text: String?,
        val count: Int,
        val children: List<EmmetNode>
    )

    private fun parseSequence(expr: String): List<EmmetNode>? {
        val siblingParts = splitTopLevel(expr, '+')
        val result = mutableListOf<EmmetNode>()
        for (part in siblingParts) {
            val childChain = splitTopLevel(part, '>')
            val node = buildChain(childChain, 0) ?: return null
            result.add(node)
        }
        return result
    }

    private fun buildChain(chain: List<String>, idx: Int): EmmetNode? {
        val raw = chain[idx].trim()
        if (raw.isEmpty()) return null
        val base = parseSingleNode(raw) ?: return null
        if (idx == chain.lastIndex) return base
        // Support siblings inside deeper chain segments like section.hero>h1+p+button
        val restExpr = chain.drop(idx + 1).joinToString(">")
        val children = parseSequence(restExpr) ?: return null
        return base.copy(children = children)
    }

    private fun parseSingleNode(raw: String): EmmetNode? {
        var s = raw
        var count = 1
        // Multiplication *N at end (outside brackets/braces)
        val mulIdx = findTopLevelChar(s, '*')
        if (mulIdx >= 0) {
            val countStr = s.substring(mulIdx + 1)
            count = countStr.toIntOrNull()?.coerceIn(1, 50) ?: return null
            s = s.substring(0, mulIdx)
        }

        // Extract text {...}
        var textContent: String? = null
        val braceStart = s.indexOf('{')
        if (braceStart >= 0 && s.endsWith("}")) {
            textContent = s.substring(braceStart + 1, s.length - 1)
            s = s.substring(0, braceStart)
        }

        // Extract attributes [...]
        val attrs = mutableListOf<Pair<String, String>>()
        val bracketStart = s.indexOf('[')
        if (bracketStart >= 0) {
            val bracketEnd = s.indexOf(']', bracketStart)
            if (bracketEnd > bracketStart) {
                val attrChunk = s.substring(bracketStart + 1, bracketEnd).trim()
                Regex("""([a-zA-Z0-9_-]+)(?:=(?:"([^"]*)"|'([^']*)'|(\S+)))?""").findAll(attrChunk).forEach { m ->
                    val k = m.groupValues[1]
                    val v = m.groupValues[2].ifEmpty { m.groupValues[3].ifEmpty { m.groupValues[4] } }
                    attrs.add(k to v)
                }
                s = s.removeRange(bracketStart, bracketEnd + 1)
            }
        }

        // Parse tag, #id, .class1.class2
        var tag = ""
        var id: String? = null
        val classes = mutableListOf<String>()
        var i = 0
        while (i < s.length) {
            when (s[i]) {
                '#' -> {
                    i++
                    val start = i
                    while (i < s.length && s[i] != '.' && s[i] != '#') i++
                    id = s.substring(start, i)
                }
                '.' -> {
                    i++
                    val start = i
                    while (i < s.length && s[i] != '.' && s[i] != '#') i++
                    val cls = s.substring(start, i)
                    if (cls.isNotEmpty()) classes.add(cls)
                }
                else -> {
                    val start = i
                    while (i < s.length && s[i] != '.' && s[i] != '#') i++
                    tag = s.substring(start, i)
                }
            }
        }
        val finalTag = tag.ifEmpty { "div" }
        if (!finalTag.matches(Regex("""^[a-zA-Z][a-zA-Z0-9-]*$"""))) return null
        return EmmetNode(finalTag, id, classes, attrs, textContent, count, emptyList())
    }

    private fun renderNodes(nodes: List<EmmetNode>, indent: String): String {
        val sb = StringBuilder()
        for (node in nodes) {
            for (n in 1..node.count) {
                val idxStr = n.toString()
                val resolvedId = node.id?.replace("$", idxStr)
                val resolvedClasses = node.classes.map { it.replace("$", idxStr) }
                val resolvedText = node.text?.replace("$", idxStr)

                val attrList = mutableListOf<String>()
                if (!resolvedId.isNullOrEmpty()) attrList.add("""id="$resolvedId"""")
                if (resolvedClasses.isNotEmpty()) attrList.add("""class="${resolvedClasses.joinToString(" ")}"""")
                for ((k, v) in node.attrs) {
                    val rv = v.replace("$", idxStr)
                    attrList.add(if (rv.isEmpty()) k else """$k="$rv"""")
                }
                // Sensible defaults for common tags
                if (node.tag == "a" && node.attrs.none { it.first == "href" }) attrList.add("""href="#"""")
                if (node.tag == "img" && node.attrs.none { it.first == "src" }) {
                    attrList.add("""src=""""")
                    attrList.add("""alt=""""")
                }
                if (node.tag == "input" && node.attrs.none { it.first == "type" }) attrList.add("""type="text"""")

                val attrPart = if (attrList.isEmpty()) "" else " " + attrList.joinToString(" ")
                if (node.tag.lowercase() in HTML_VOID_ELEMENTS) {
                    sb.appendLine("$indent<${node.tag}$attrPart>")
                } else if (node.children.isEmpty()) {
                    sb.appendLine("$indent<${node.tag}$attrPart>${resolvedText ?: ""}</${node.tag}>")
                } else {
                    sb.appendLine("$indent<${node.tag}$attrPart>")
                    if (!resolvedText.isNullOrEmpty()) sb.appendLine("$indent    $resolvedText")
                    sb.append(renderNodes(node.children, "$indent    "))
                    sb.appendLine("$indent</${node.tag}>")
                }
            }
        }
        return sb.toString()
    }

    private fun splitTopLevel(expr: String, delim: Char): List<String> {
        val parts = mutableListOf<String>()
        val cur = StringBuilder()
        var bracketDepth = 0
        var braceDepth = 0
        for (c in expr) {
            when (c) {
                '[' -> { bracketDepth++; cur.append(c) }
                ']' -> { bracketDepth = (bracketDepth - 1).coerceAtLeast(0); cur.append(c) }
                '{' -> { braceDepth++; cur.append(c) }
                '}' -> { braceDepth = (braceDepth - 1).coerceAtLeast(0); cur.append(c) }
                delim -> if (bracketDepth == 0 && braceDepth == 0) {
                    parts.add(cur.toString())
                    cur.clear()
                } else cur.append(c)
                else -> cur.append(c)
            }
        }
        parts.add(cur.toString())
        return parts
    }

    private fun findTopLevelChar(expr: String, target: Char): Int {
        var bracketDepth = 0
        var braceDepth = 0
        for (i in expr.indices) {
            when (expr[i]) {
                '[' -> bracketDepth++
                ']' -> bracketDepth = (bracketDepth - 1).coerceAtLeast(0)
                '{' -> braceDepth++
                '}' -> braceDepth = (braceDepth - 1).coerceAtLeast(0)
                target -> if (bracketDepth == 0 && braceDepth == 0) return i
            }
        }
        return -1
    }

    private val KNOWN_HTML_TAGS = setOf(
        "html", "head", "body", "div", "span", "p", "a", "img", "ul", "ol", "li",
        "nav", "header", "footer", "main", "section", "article", "aside",
        "h1", "h2", "h3", "h4", "h5", "h6", "button", "form", "input", "label",
        "textarea", "select", "option", "table", "thead", "tbody", "tr", "th", "td",
        "script", "style", "link", "meta", "canvas", "svg", "video", "audio", "iframe"
    )
}

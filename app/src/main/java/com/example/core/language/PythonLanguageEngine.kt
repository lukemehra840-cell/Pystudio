package com.example.core.language

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.core.designsystem.SyntaxColors
import com.example.core.runtime.PyLexer
import com.example.core.runtime.PyParser
import com.example.core.runtime.PySyntaxException

data class CodeDiagnostic(
    val line: Int,
    val column: Int,
    val message: String,
    val isError: Boolean = true
)

enum class SymbolKind { FUNCTION, CLASS, VARIABLE, IMPORT }

data class CodeSymbol(
    val name: String,
    val kind: SymbolKind,
    val line: Int,
    val signature: String
)

enum class CompletionKind(val badge: String) {
    KEYWORD("KW"),
    BUILTIN("FN"),
    MODULE("MOD"),
    METHOD("MTH"),
    VARIABLE("VAR"),
    SNIPPET("SNP")
}

data class CompletionItem(
    val label: String,
    val insertText: String,
    val detail: String,
    val kind: CompletionKind,
    val cursorOffsetFromEnd: Int = 0
)

object PythonLanguageEngine {

    val KEYWORDS = setOf(
        "False", "None", "True", "and", "as", "assert", "async", "await",
        "break", "class", "continue", "def", "del", "elif", "else", "except",
        "finally", "for", "from", "global", "if", "import", "in", "is",
        "lambda", "nonlocal", "not", "or", "pass", "raise", "return",
        "try", "while", "with", "yield"
    )

    val BUILTINS = setOf(
        "abs", "all", "any", "bin", "bool", "chr", "classmethod", "dict", "dir",
        "divmod", "enumerate", "eval", "filter", "float", "format", "getattr",
        "hasattr", "hash", "hex", "id", "input", "int", "isinstance", "issubclass",
        "iter", "len", "list", "map", "max", "min", "next", "object", "oct",
        "open", "ord", "pow", "print", "range", "repr", "reversed", "round",
        "set", "setattr", "slice", "sorted", "staticmethod", "str", "sum",
        "super", "tuple", "type", "zip", "Exception", "ValueError", "TypeError",
        "KeyError", "IndexError", "ZeroDivisionError", "FileNotFoundError"
    )

    private val MODULE_MEMBERS: Map<String, List<Pair<String, String>>> = mapOf(
        "math" to listOf(
            "sqrt(" to "sqrt(x) -> float", "pi" to "3.14159265...", "e" to "2.71828182...",
            "tau" to "6.28318530...", "pow(" to "pow(x, y)", "sin(" to "sin(x)", "cos(" to "cos(x)",
            "tan(" to "tan(x)", "log(" to "log(x[, base])", "log10(" to "log10(x)",
            "floor(" to "floor(x)", "ceil(" to "ceil(x)", "factorial(" to "factorial(n)",
            "gcd(" to "gcd(*ints)", "lcm(" to "lcm(*ints)", "degrees(" to "degrees(x)", "radians(" to "radians(x)"
        ),
        "random" to listOf(
            "randint(" to "randint(a, b)", "random()" to "float in [0.0, 1.0)",
            "choice(" to "choice(seq)", "shuffle(" to "shuffle(list)", "sample(" to "sample(pop, k)",
            "uniform(" to "uniform(a, b)", "seed(" to "seed(a=None)"
        ),
        "json" to listOf(
            "dumps(" to "dumps(obj, indent=None)", "loads(" to "loads(s)",
            "dump(" to "dump(obj, fp)", "load(" to "load(fp)"
        ),
        "os" to listOf(
            "getcwd()" to "current working dir", "listdir(" to "listdir(path='.')",
            "mkdir(" to "mkdir(path)", "makedirs(" to "makedirs(path)", "remove(" to "remove(path)",
            "path." to "os.path submodule", "environ" to "environment dict"
        ),
        "sys" to listOf(
            "version" to "Python version string", "argv" to "CLI arguments",
            "path" to "module search paths", "platform" to "platform name", "exit(" to "exit(code=0)"
        ),
        "statistics" to listOf(
            "mean(" to "mean(data)", "median(" to "median(data)", "mode(" to "mode(data)",
            "stdev(" to "stdev(data)", "variance(" to "variance(data)"
        ),
        "time" to listOf(
            "time()" to "epoch seconds", "sleep(" to "sleep(secs)",
            "perf_counter()" to "high-res timer", "strftime(" to "strftime(fmt)"
        ),
        "re" to listOf(
            "findall(" to "findall(pattern, string)", "search(" to "search(pattern, string)",
            "match(" to "match(pattern, string)", "sub(" to "sub(pattern, repl, string)",
            "split(" to "split(pattern, string)"
        )
    )

    private val COMMON_METHODS = listOf(
        "append(" to "list.append(x)", "extend(" to "list.extend(iter)", "pop(" to "pop([i])",
        "sort(" to "list.sort(key=None, reverse=False)", "reverse()" to "list.reverse()",
        "strip(" to "str.strip([chars])", "split(" to "str.split(sep=None)", "join(" to "str.join(iter)",
        "replace(" to "str.replace(old, new)", "upper()" to "str.upper()", "lower()" to "str.lower()",
        "startswith(" to "str.startswith(prefix)", "endswith(" to "str.endswith(suffix)",
        "keys()" to "dict.keys()", "values()" to "dict.values()", "items()" to "dict.items()",
        "get(" to "dict.get(key, default=None)", "update(" to "dict.update(other)",
        "read()" to "file.read()", "write(" to "file.write(s)", "close()" to "file.close()"
    )

    fun highlight(code: String, colors: SyntaxColors): AnnotatedString = buildAnnotatedString {
        append(code)
        val n = code.length
        var i = 0
        var expectDefName = false
        var expectClassName = false

        while (i < n) {
            val c = code[i]
            when {
                // Comments
                c == '#' -> {
                    val start = i
                    while (i < n && code[i] != '\n') i++
                    addStyle(SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic), start, i)
                }
                // Decorators
                c == '@' && (i == 0 || code[i - 1] == '\n' || code[i - 1] == ' ') -> {
                    val start = i
                    i++
                    while (i < n && (code[i].isLetterOrDigit() || code[i] == '_' || code[i] == '.')) i++
                    addStyle(SpanStyle(color = colors.decorator, fontWeight = FontWeight.Medium), start, i)
                }
                // Strings (single, double, triple, f/r/b/u prefixed)
                c == '"' || c == '\'' || isStringPrefixAt(code, i) -> {
                    val start = i
                    while (i < n && code[i] != '"' && code[i] != '\'') i++
                    if (i < n) {
                        val quote = code[i]
                        val triple = i + 2 < n && code[i + 1] == quote && code[i + 2] == quote
                        i += if (triple) 3 else 1
                        while (i < n) {
                            if (code[i] == '\\' && i + 1 < n) {
                                i += 2
                                continue
                            }
                            if (triple) {
                                if (i + 2 < n && code[i] == quote && code[i + 1] == quote && code[i + 2] == quote) {
                                    i += 3
                                    break
                                }
                            } else {
                                if (code[i] == quote) { i++; break }
                                if (code[i] == '\n') break
                            }
                            i++
                        }
                    }
                    addStyle(SpanStyle(color = colors.string), start, i)
                }
                // Numbers
                c.isDigit() -> {
                    val start = i
                    while (i < n && (code[i].isLetterOrDigit() || code[i] == '.' || code[i] == '_')) i++
                    addStyle(SpanStyle(color = colors.number), start, i)
                }
                // Identifiers / keywords / builtins
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                    val word = code.substring(start, i)
                    when {
                        expectDefName -> {
                            addStyle(SpanStyle(color = colors.functionName, fontWeight = FontWeight.SemiBold), start, i)
                            expectDefName = false
                        }
                        expectClassName -> {
                            addStyle(SpanStyle(color = colors.className, fontWeight = FontWeight.SemiBold), start, i)
                            expectClassName = false
                        }
                        word in KEYWORDS -> {
                            addStyle(SpanStyle(color = colors.keyword, fontWeight = FontWeight.SemiBold), start, i)
                            if (word == "def") expectDefName = true
                            if (word == "class") expectClassName = true
                        }
                        word in BUILTINS -> {
                            addStyle(SpanStyle(color = colors.builtin), start, i)
                        }
                        i < n && code[i] == '(' -> {
                            addStyle(SpanStyle(color = colors.functionName), start, i)
                        }
                    }
                }
                c in "+-*/%=<>!&|^~:" -> {
                    addStyle(SpanStyle(color = colors.operator), i, i + 1)
                    i++
                }
                c in "()[]{},." -> {
                    addStyle(SpanStyle(color = colors.punctuation), i, i + 1)
                    i++
                }
                else -> {
                    if (c == '\n') { expectDefName = false; expectClassName = false }
                    i++
                }
            }
        }
    }

    private fun isStringPrefixAt(code: String, idx: Int): Boolean {
        if (idx + 1 >= code.length) return false
        val c0 = code[idx].lowercaseChar()
        if (c0 !in listOf('f', 'r', 'b', 'u')) return false
        if (idx > 0 && (code[idx - 1].isLetterOrDigit() || code[idx - 1] == '_')) return false
        if (code[idx + 1] == '"' || code[idx + 1] == '\'') return true
        if (idx + 2 < code.length) {
            val c1 = code[idx + 1].lowercaseChar()
            if (c1 in listOf('f', 'r', 'b') && (code[idx + 2] == '"' || code[idx + 2] == '\'')) return true
        }
        return false
    }

    fun analyzeDiagnostics(code: String, fileName: String = "main.py"): List<CodeDiagnostic> {
        if (code.isBlank()) return emptyList()
        return try {
            val tokens = PyLexer(code, fileName).tokenize()
            PyParser(tokens, code, fileName).parseModule()
            emptyList()
        } catch (e: PySyntaxException) {
            listOf(CodeDiagnostic(e.line, e.column, "${e.errorType}: ${e.message}", isError = true))
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun extractSymbols(code: String): List<CodeSymbol> {
        val symbols = mutableListOf<CodeSymbol>()
        val defRegex = Regex("""^\s*def\s+([a-zA-Z_]\w*)\s*(\([^)]*\))""")
        val classRegex = Regex("""^\s*class\s+([a-zA-Z_]\w*)(\([^)]*\))?""")
        val varRegex = Regex("""^([a-zA-Z_]\w*)\s*=\s*(.+)$""")
        code.lines().forEachIndexed { idx, line ->
            val lineNo = idx + 1
            defRegex.find(line)?.let { m ->
                symbols.add(CodeSymbol(m.groupValues[1], SymbolKind.FUNCTION, lineNo, "def ${m.groupValues[1]}${m.groupValues[2]}"))
                return@forEachIndexed
            }
            classRegex.find(line)?.let { m ->
                symbols.add(CodeSymbol(m.groupValues[1], SymbolKind.CLASS, lineNo, "class ${m.groupValues[1]}${m.groupValues[2]}"))
                return@forEachIndexed
            }
            varRegex.find(line)?.let { m ->
                symbols.add(CodeSymbol(m.groupValues[1], SymbolKind.VARIABLE, lineNo, "${m.groupValues[1]} = ${m.groupValues[2].take(24)}"))
            }
        }
        return symbols
    }

    fun suggestCompletions(code: String, cursorOffset: Int): List<CompletionItem> {
        val safeCursor = cursorOffset.coerceIn(0, code.length)
        val before = code.substring(0, safeCursor)

        // Member completion after dot (e.g., math.sq)
        val dotMatch = Regex("""([a-zA-Z_]\w*)\.([a-zA-Z_]\w*)$""").find(before)
        if (dotMatch != null) {
            val owner = dotMatch.groupValues[1]
            val prefix = dotMatch.groupValues[2]
            val modItems = MODULE_MEMBERS[owner]
            val sourceList = modItems ?: COMMON_METHODS
            return sourceList
                .filter { it.first.startsWith(prefix, ignoreCase = true) }
                .take(8)
                .map { (name, detail) ->
                    val autoClose = if (name.endsWith("(")) "$name)" else name
                    val back = if (name.endsWith("(")) 1 else 0
                    CompletionItem(
                        label = name.removeSuffix("("),
                        insertText = autoClose.drop(prefix.length),
                        detail = detail,
                        kind = CompletionKind.METHOD,
                        cursorOffsetFromEnd = back
                    )
                }
        }

        val wordMatch = Regex("""([a-zA-Z_]\w*)$""").find(before) ?: return emptyList()
        val prefix = wordMatch.groupValues[1]
        if (prefix.isEmpty()) return emptyList()

        val results = mutableListOf<CompletionItem>()

        // Local user symbols first
        extractSymbols(code).forEach { sym ->
            if (sym.name.startsWith(prefix, ignoreCase = true) && sym.name != prefix) {
                val isFn = sym.kind == SymbolKind.FUNCTION
                val insert = if (isFn) "${sym.name.drop(prefix.length)}()" else sym.name.drop(prefix.length)
                results.add(
                    CompletionItem(
                        label = sym.name,
                        insertText = insert,
                        detail = sym.signature,
                        kind = if (isFn) CompletionKind.BUILTIN else CompletionKind.VARIABLE,
                        cursorOffsetFromEnd = if (isFn) 1 else 0
                    )
                )
            }
        }

        // Standard library module names
        MODULE_MEMBERS.keys.filter { it.startsWith(prefix, ignoreCase = true) && it != prefix }.forEach { mod ->
            results.add(CompletionItem(mod, mod.drop(prefix.length), "stdlib module", CompletionKind.MODULE))
        }

        // Builtins
        BUILTINS.filter { it.startsWith(prefix, ignoreCase = true) && it != prefix }.forEach { b ->
            results.add(
                CompletionItem(
                    label = b,
                    insertText = "${b.drop(prefix.length)}()",
                    detail = "builtin",
                    kind = CompletionKind.BUILTIN,
                    cursorOffsetFromEnd = 1
                )
            )
        }

        // Keywords
        KEYWORDS.filter { it.startsWith(prefix, ignoreCase = true) && it != prefix }.forEach { kw ->
            results.add(CompletionItem(kw, "${kw.drop(prefix.length)} ", "keyword", CompletionKind.KEYWORD))
        }

        return results.distinctBy { it.label }.take(10)
    }

    fun formatCode(code: String, tabWidth: Int = 4): String {
        val spaces = " ".repeat(tabWidth)
        val formattedLines = code.lines().map { raw ->
            val trimmedRight = raw.trimEnd()
            if (trimmedRight.isBlank()) ""
            else trimmedRight.replace("\t", spaces)
        }
        return formattedLines.joinToString("\n").trimEnd('\n') + "\n"
    }
}

class PythonSyntaxVisualTransformation(
    private val colors: SyntaxColors
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = PythonLanguageEngine.highlight(text.text, colors)
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

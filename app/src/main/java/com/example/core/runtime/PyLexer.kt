package com.example.core.runtime

import java.math.BigInteger

class PySyntaxException(
    val errorType: String = "SyntaxError",
    override val message: String,
    val fileName: String = "<script>",
    val line: Int,
    val column: Int,
    val sourceLine: String? = null
) : RuntimeException(message) {
    fun formatTraceback(): String {
        val sb = StringBuilder()
        sb.appendLine("  File \"$fileName\", line $line")
        if (sourceLine != null) {
            sb.appendLine("    $sourceLine")
            val caretPos = (column - 1).coerceAtLeast(0)
            sb.appendLine("    ${" ".repeat(caretPos)}^")
        }
        sb.append("$errorType: $message")
        return sb.toString()
    }
}

class PyLexer(private val source: String, private val fileName: String = "<script>") {
    private val lines = source.split("\n")
    private var pos = 0
    private var line = 1
    private var col = 1
    private val indentStack = ArrayDeque<Int>().apply { addLast(0) }
    private var parenDepth = 0
    private var atLineStart = true
    private val tokens = mutableListOf<Token>()

    companion object {
        private val KEYWORDS = mapOf(
            "False" to TokenType.FALSE,
            "None" to TokenType.NONE,
            "True" to TokenType.TRUE,
            "and" to TokenType.AND,
            "as" to TokenType.AS,
            "assert" to TokenType.ASSERT,
            "break" to TokenType.BREAK,
            "class" to TokenType.CLASS,
            "continue" to TokenType.CONTINUE,
            "def" to TokenType.DEF,
            "del" to TokenType.DEL,
            "elif" to TokenType.ELIF,
            "else" to TokenType.ELSE,
            "except" to TokenType.EXCEPT,
            "finally" to TokenType.FINALLY,
            "for" to TokenType.FOR,
            "from" to TokenType.FROM,
            "global" to TokenType.GLOBAL,
            "if" to TokenType.IF,
            "import" to TokenType.IMPORT,
            "in" to TokenType.IN,
            "is" to TokenType.IS,
            "lambda" to TokenType.LAMBDA,
            "nonlocal" to TokenType.NONLOCAL,
            "not" to TokenType.NOT,
            "or" to TokenType.OR,
            "pass" to TokenType.PASS,
            "raise" to TokenType.RAISE,
            "return" to TokenType.RETURN,
            "try" to TokenType.TRY,
            "while" to TokenType.WHILE,
            "with" to TokenType.WITH,
            "yield" to TokenType.YIELD
        )
    }

    fun tokenize(): List<Token> {
        while (!isAtEnd()) {
            if (atLineStart && parenDepth == 0) {
                handleIndentation()
                if (isAtEnd()) break
            }
            skipSpacesAndLineContinuations()
            if (isAtEnd()) break

            val c = peek()
            when {
                c == '#' -> skipComment()
                c == '\n' || c == '\r' -> {
                    consumeNewline()
                    if (parenDepth == 0) {
                        if (tokens.isNotEmpty() && tokens.last().type != TokenType.NEWLINE && tokens.last().type != TokenType.INDENT) {
                            tokens.add(Token(TokenType.NEWLINE, "\\n", line - 1, 1))
                        }
                        atLineStart = true
                    }
                }
                c == '"' || c == '\'' -> readString(prefix = "")
                isStringPrefix() -> readPrefixedString()
                c.isDigit() || (c == '.' && peekNext()?.isDigit() == true) -> readNumber()
                c.isLetter() || c == '_' -> readIdentifierOrKeyword()
                else -> readOperatorOrDelimiter()
            }
        }

        if (tokens.isNotEmpty() && tokens.last().type != TokenType.NEWLINE) {
            tokens.add(Token(TokenType.NEWLINE, "\\n", line, col))
        }
        while (indentStack.size > 1) {
            indentStack.removeLast()
            tokens.add(Token(TokenType.DEDENT, "", line, 1))
        }
        tokens.add(Token(TokenType.EOF, "", line, col))
        return tokens
    }

    private fun handleIndentation() {
        while (!isAtEnd()) {
            var indent = 0
            var scanPos = pos
            while (scanPos < source.length) {
                when (source[scanPos]) {
                    ' ' -> { indent++; scanPos++ }
                    '\t' -> { indent = ((indent / 4) + 1) * 4; scanPos++ }
                    else -> break
                }
            }
            // Blank line or comment-only line
            if (scanPos >= source.length || source[scanPos] == '\n' || source[scanPos] == '\r' || source[scanPos] == '#') {
                while (pos < scanPos) advance()
                if (!isAtEnd() && peek() == '#') skipComment()
                if (!isAtEnd() && (peek() == '\n' || peek() == '\r')) consumeNewline()
                continue
            }
            while (pos < scanPos) advance()
            val currentIndent = indentStack.last()
            if (indent > currentIndent) {
                indentStack.addLast(indent)
                tokens.add(Token(TokenType.INDENT, "", line, 1))
            } else if (indent < currentIndent) {
                while (indentStack.size > 1 && indentStack.last() > indent) {
                    indentStack.removeLast()
                    tokens.add(Token(TokenType.DEDENT, "", line, 1))
                }
                if (indentStack.last() != indent) {
                    throw syntaxError("IndentationError", "unindent does not match any outer indentation level", line, 1)
                }
            }
            atLineStart = false
            return
        }
    }

    private fun skipSpacesAndLineContinuations() {
        while (!isAtEnd()) {
            val c = peek()
            if (c == ' ' || c == '\t') {
                advance()
            } else if (c == '\\' && (peekNext() == '\n' || peekNext() == '\r')) {
                advance()
                consumeNewline()
            } else {
                break
            }
        }
    }

    private fun skipComment() {
        while (!isAtEnd() && peek() != '\n' && peek() != '\r') advance()
    }

    private fun consumeNewline() {
        if (!isAtEnd() && peek() == '\r') {
            advance()
            if (!isAtEnd() && peek() == '\n') advance()
        } else if (!isAtEnd() && peek() == '\n') {
            advance()
        }
        line++
        col = 1
    }

    private fun isStringPrefix(): Boolean {
        val rem = source.substring(pos)
        if (rem.length < 2) return false
        val c0 = rem[0].lowercaseChar()
        val c1 = rem[1].lowercaseChar()
        if ((c0 == 'r' || c0 == 'f' || c0 == 'b' || c0 == 'u') && (rem[1] == '"' || rem[1] == '\'')) return true
        if (rem.length >= 3 && ((c0 == 'r' && c1 == 'f') || (c0 == 'f' && c1 == 'r') || (c0 == 'r' && c1 == 'b') || (c0 == 'b' && c1 == 'r')) &&
            (rem[2] == '"' || rem[2] == '\'')
        ) return true
        return false
    }

    private fun readPrefixedString() {
        val sb = StringBuilder()
        while (!isAtEnd() && peek() != '"' && peek() != '\'') {
            sb.append(advance().lowercaseChar())
        }
        readString(sb.toString())
    }

    private fun readString(prefix: String) {
        val startLine = line
        val startCol = col
        val quote = advance()
        val isTriple = !isAtEnd() && peek() == quote && peekNext() == quote
        if (isTriple) {
            advance()
            advance()
        }
        val isRaw = 'r' in prefix
        val isFString = 'f' in prefix
        val sb = StringBuilder()
        while (!isAtEnd()) {
            val c = peek()
            if (isTriple) {
                if (c == quote && peekNext() == quote && peekAt(2) == quote) {
                    advance(); advance(); advance()
                    val type = if (isFString) TokenType.FSTRING else TokenType.STRING
                    tokens.add(Token(type, sb.toString(), startLine, startCol, stringValue = sb.toString()))
                    return
                }
                if (c == '\n' || c == '\r') {
                    consumeNewline()
                    sb.append('\n')
                    continue
                }
            } else {
                if (c == quote) {
                    advance()
                    val type = if (isFString) TokenType.FSTRING else TokenType.STRING
                    tokens.add(Token(type, sb.toString(), startLine, startCol, stringValue = sb.toString()))
                    return
                }
                if (c == '\n' || c == '\r') {
                    throw syntaxError("SyntaxError", "unterminated string literal", startLine, startCol)
                }
            }
            if (c == '\\' && !isRaw) {
                advance()
                if (isAtEnd()) throw syntaxError("SyntaxError", "unterminated string literal", startLine, startCol)
                when (val esc = advance()) {
                    'n' -> sb.append('\n')
                    't' -> sb.append('\t')
                    'r' -> sb.append('\r')
                    '\\' -> sb.append('\\')
                    '\'' -> sb.append('\'')
                    '"' -> sb.append('"')
                    '0' -> sb.append('\u0000')
                    'b' -> sb.append('\b')
                    '\n' -> { line++; col = 1 }
                    'x' -> {
                        val hex = takeChars(2)
                        sb.append(hex.toIntOrNull(16)?.toChar() ?: '?')
                    }
                    'u' -> {
                        val hex = takeChars(4)
                        sb.append(hex.toIntOrNull(16)?.toChar() ?: '?')
                    }
                    else -> { sb.append('\\'); sb.append(esc) }
                }
            } else {
                sb.append(advance())
            }
        }
        throw syntaxError("SyntaxError", "unterminated string literal", startLine, startCol)
    }

    private fun takeChars(n: Int): String {
        val sb = StringBuilder()
        repeat(n) { if (!isAtEnd()) sb.append(advance()) }
        return sb.toString()
    }

    private fun readNumber() {
        val startLine = line
        val startCol = col
        val sb = StringBuilder()
        var isFloat = false

        if (peek() == '0' && peekNext()?.lowercaseChar() in listOf('x', 'b', 'o')) {
            sb.append(advance())
            val baseChar = advance().lowercaseChar()
            val radix = when (baseChar) { 'x' -> 16; 'b' -> 2; else -> 8 }
            val digits = StringBuilder()
            while (!isAtEnd() && (peek().isLetterOrDigit() || peek() == '_')) {
                val ch = advance()
                if (ch != '_') digits.append(ch)
            }
            val value = try {
                BigInteger(digits.toString(), radix)
            } catch (_: Exception) {
                throw syntaxError("SyntaxError", "invalid numeric literal", startLine, startCol)
            }
            tokens.add(Token(TokenType.INT, "0$baseChar$digits", startLine, startCol, intValue = value))
            return
        }

        while (!isAtEnd() && (peek().isDigit() || peek() == '_')) {
            val ch = advance()
            if (ch != '_') sb.append(ch)
        }
        if (!isAtEnd() && peek() == '.' && peekNext() != '.') {
            isFloat = true
            sb.append(advance())
            while (!isAtEnd() && (peek().isDigit() || peek() == '_')) {
                val ch = advance()
                if (ch != '_') sb.append(ch)
            }
        }
        if (!isAtEnd() && (peek() == 'e' || peek() == 'E')) {
            isFloat = true
            sb.append(advance())
            if (!isAtEnd() && (peek() == '+' || peek() == '-')) sb.append(advance())
            while (!isAtEnd() && (peek().isDigit() || peek() == '_')) {
                val ch = advance()
                if (ch != '_') sb.append(ch)
            }
        }
        val text = sb.toString()
        if (isFloat) {
            val v = text.toDoubleOrNull() ?: throw syntaxError("SyntaxError", "invalid float literal '$text'", startLine, startCol)
            tokens.add(Token(TokenType.FLOAT, text, startLine, startCol, floatValue = v))
        } else {
            val v = text.toBigIntegerOrNull() ?: throw syntaxError("SyntaxError", "invalid int literal '$text'", startLine, startCol)
            tokens.add(Token(TokenType.INT, text, startLine, startCol, intValue = v))
        }
    }

    private fun readIdentifierOrKeyword() {
        val startLine = line
        val startCol = col
        val sb = StringBuilder()
        while (!isAtEnd() && (peek().isLetterOrDigit() || peek() == '_')) {
            sb.append(advance())
        }
        val word = sb.toString()
        val type = KEYWORDS[word] ?: TokenType.IDENT
        tokens.add(Token(type, word, startLine, startCol))
    }

    private fun readOperatorOrDelimiter() {
        val startLine = line
        val startCol = col
        val c = advance()
        fun add(t: TokenType, lex: String) = tokens.add(Token(t, lex, startLine, startCol))
        fun match(expected: Char): Boolean {
            if (!isAtEnd() && peek() == expected) { advance(); return true }
            return false
        }

        when (c) {
            '(' -> { parenDepth++; add(TokenType.LPAREN, "(") }
            ')' -> { parenDepth = (parenDepth - 1).coerceAtLeast(0); add(TokenType.RPAREN, ")") }
            '[' -> { parenDepth++; add(TokenType.LBRACKET, "[") }
            ']' -> { parenDepth = (parenDepth - 1).coerceAtLeast(0); add(TokenType.RBRACKET, "]") }
            '{' -> { parenDepth++; add(TokenType.LBRACE, "{") }
            '}' -> { parenDepth = (parenDepth - 1).coerceAtLeast(0); add(TokenType.RBRACE, "}") }
            ',' -> add(TokenType.COMMA, ",")
            ';' -> add(TokenType.SEMICOLON, ";")
            '@' -> add(TokenType.AT, "@")
            '~' -> add(TokenType.TILDE, "~")
            ':' -> if (match('=')) add(TokenType.WALRUS, ":=") else add(TokenType.COLON, ":")
            '.' -> {
                if (peek() == '.' && peekNext() == '.') {
                    advance(); advance()
                    add(TokenType.ELLIPSIS, "...")
                } else add(TokenType.DOT, ".")
            }
            '+' -> if (match('=')) add(TokenType.PLUSEQ, "+=") else add(TokenType.PLUS, "+")
            '-' -> when {
                match('=') -> add(TokenType.MINUSEQ, "-=")
                match('>') -> add(TokenType.ARROW, "->")
                else -> add(TokenType.MINUS, "-")
            }
            '*' -> when {
                match('*') -> if (match('=')) add(TokenType.DOUBLESTAREQ, "**=") else add(TokenType.DOUBLESTAR, "**")
                match('=') -> add(TokenType.STAREQ, "*=")
                else -> add(TokenType.STAR, "*")
            }
            '/' -> when {
                match('/') -> if (match('=')) add(TokenType.DOUBLESLASHEQ, "//=") else add(TokenType.DOUBLESLASH, "//")
                match('=') -> add(TokenType.SLASHEQ, "/=")
                else -> add(TokenType.SLASH, "/")
            }
            '%' -> if (match('=')) add(TokenType.PERCENTEQ, "%=") else add(TokenType.PERCENT, "%")
            '=' -> if (match('=')) add(TokenType.EQ, "==") else add(TokenType.ASSIGN, "=")
            '!' -> if (match('=')) add(TokenType.NEQ, "!=") else throw syntaxError("SyntaxError", "unexpected '!'", startLine, startCol)
            '<' -> when {
                match('<') -> if (match('=')) add(TokenType.LSHIFTEQ, "<<=") else add(TokenType.LSHIFT, "<<")
                match('=') -> add(TokenType.LTE, "<=")
                else -> add(TokenType.LT, "<")
            }
            '>' -> when {
                match('>') -> if (match('=')) add(TokenType.RSHIFTEQ, ">>=") else add(TokenType.RSHIFT, ">>")
                match('=') -> add(TokenType.GTE, ">=")
                else -> add(TokenType.GT, ">")
            }
            '&' -> if (match('=')) add(TokenType.AMPEQ, "&=") else add(TokenType.AMP, "&")
            '|' -> if (match('=')) add(TokenType.PIPEEQ, "|=") else add(TokenType.PIPE, "|")
            '^' -> if (match('=')) add(TokenType.CARETEQ, "^=") else add(TokenType.CARET, "^")
            else -> throw syntaxError("SyntaxError", "unexpected character '$c'", startLine, startCol)
        }
    }

    private fun syntaxError(type: String, msg: String, errLine: Int, errCol: Int): PySyntaxException {
        val srcLine = lines.getOrNull(errLine - 1)
        return PySyntaxException(type, msg, fileName, errLine, errCol, srcLine)
    }

    private fun isAtEnd(): Boolean = pos >= source.length
    private fun peek(): Char = source[pos]
    private fun peekNext(): Char? = if (pos + 1 < source.length) source[pos + 1] else null
    private fun peekAt(offset: Int): Char? = if (pos + offset < source.length) source[pos + offset] else null
    private fun advance(): Char {
        val c = source[pos++]
        col++
        return c
    }
}

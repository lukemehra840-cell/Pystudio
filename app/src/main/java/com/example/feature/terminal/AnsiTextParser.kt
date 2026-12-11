package com.example.feature.terminal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

/**
 * Parses ANSI escape sequences (SGR colors/styles, 256-color, 24-bit RGB,
 * cursor/clear stripping, and carriage-return line overwrites) into a Compose [AnnotatedString].
 */
object AnsiTextParser {

    private val CSI_REGEX = Regex("\u001B\\[([0-9;?]*)([A-Za-z])")

    private val standardColors = listOf(
        Color(0xFF1C1C1E), // 0 Black
        Color(0xFFFF453A), // 1 Red
        Color(0xFF30D158), // 2 Green
        Color(0xFFFFD60A), // 3 Yellow
        Color(0xFF0A84FF), // 4 Blue
        Color(0xFFBF5AF2), // 5 Magenta
        Color(0xFF64D2FF), // 6 Cyan
        Color(0xFFE5E5EA)  // 7 White
    )

    private val brightColors = listOf(
        Color(0xFF636366), // 8 Bright Black (Gray)
        Color(0xFFFF6961), // 9 Bright Red
        Color(0xFF5CE67E), // 10 Bright Green
        Color(0xFFFFE042), // 11 Bright Yellow
        Color(0xFF409CFF), // 12 Bright Blue
        Color(0xFFDA8FFF), // 13 Bright Magenta
        Color(0xFF8CE0FF), // 14 Bright Cyan
        Color(0xFFFFFFFF)  // 15 Bright White
    )

    /**
     * Resolves carriage returns (`\r`) per line so progress bars overwrite cleanly,
     * and strips screen-clear sequences (`\u001B[2J`, `\u001B[H`).
     */
    fun normalizeControlChars(raw: String): String {
        val cleaned = raw.replace("\r\n", "\n")
        return cleaned.split('\n').joinToString("\n") { line ->
            if ('\r' in line) {
                line.substringAfterLast('\r')
            } else {
                line
            }
        }
    }

    fun parse(raw: String, defaultColor: Color): AnnotatedString {
        val normalized = normalizeControlChars(raw)
        if ('\u001B' !in normalized) {
            return AnnotatedString(normalized)
        }

        return buildAnnotatedString {
            var fg: Color? = null
            var bg: Color? = null
            var bold = false
            var italic = false
            var underline = false

            fun currentStyle(): SpanStyle = SpanStyle(
                color = fg ?: defaultColor,
                background = bg ?: Color.Unspecified,
                fontWeight = if (bold) FontWeight.Bold else null,
                fontStyle = if (italic) FontStyle.Italic else null,
                textDecoration = if (underline) TextDecoration.Underline else null
            )

            var cursor = 0
            for (match in CSI_REGEX.findAll(normalized)) {
                if (match.range.first > cursor) {
                    val segment = normalized.substring(cursor, match.range.first)
                    pushStyle(currentStyle())
                    append(segment)
                    pop()
                }
                val paramsRaw = match.groupValues[1]
                val command = match.groupValues[2]
                if (command == "m") {
                    val codes = if (paramsRaw.isEmpty()) listOf(0) else {
                        paramsRaw.split(';').mapNotNull { it.toIntOrNull() }
                    }
                    var i = 0
                    while (i < codes.size) {
                        when (val code = codes[i]) {
                            0 -> {
                                fg = null; bg = null; bold = false; italic = false; underline = false
                            }
                            1 -> bold = true
                            3 -> italic = true
                            4 -> underline = true
                            22 -> bold = false
                            23 -> italic = false
                            24 -> underline = false
                            in 30..37 -> fg = standardColors[code - 30]
                            39 -> fg = null
                            in 90..97 -> fg = brightColors[code - 90]
                            in 40..47 -> bg = standardColors[code - 40]
                            49 -> bg = null
                            in 100..107 -> bg = brightColors[code - 100]
                            38, 48 -> {
                                val isFg = (code == 38)
                                val mode = codes.getOrNull(i + 1)
                                if (mode == 5 && i + 2 < codes.size) {
                                    val c = color256(codes[i + 2])
                                    if (isFg) fg = c else bg = c
                                    i += 2
                                } else if (mode == 2 && i + 4 < codes.size) {
                                    val r = codes[i + 2].coerceIn(0, 255)
                                    val g = codes[i + 3].coerceIn(0, 255)
                                    val b = codes[i + 4].coerceIn(0, 255)
                                    val c = Color(r, g, b)
                                    if (isFg) fg = c else bg = c
                                    i += 4
                                }
                            }
                        }
                        i++
                    }
                }
                cursor = match.range.last + 1
            }
            if (cursor < normalized.length) {
                val tail = normalized.substring(cursor)
                pushStyle(currentStyle())
                append(tail)
                pop()
            }
        }
    }

    private fun color256(index: Int): Color {
        val idx = index.coerceIn(0, 255)
        if (idx < 8) return standardColors[idx]
        if (idx < 16) return brightColors[idx - 8]
        if (idx >= 232) {
            val gray = 8 + (idx - 232) * 10
            return Color(gray, gray, gray)
        }
        val n = idx - 16
        val r = (n / 36) * 51
        val g = ((n % 36) / 6) * 51
        val b = (n % 6) * 51
        return Color(r, g, b)
    }
}

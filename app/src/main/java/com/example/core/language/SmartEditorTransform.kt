package com.example.core.language

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Pure, deterministic smart editing engine powering PyStudio's code editor
 * and Smart Coding Keyboard (auto-pairing, wrapping, smart Enter indentation,
 * Tab/Shift-Tab, comment toggle, line operations, and cursor navigation).
 */
object SmartEditorTransform {

    private val PAIRS = mapOf(
        "(" to ")",
        "[" to "]",
        "{" to "}",
        "\"" to "\"",
        "'" to "'"
    )

    fun insertPairOrWrap(value: TextFieldValue, open: String, close: String): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        return if (start != end) {
            val selected = text.substring(start, end)
            val updated = text.substring(0, start) + open + selected + close + text.substring(end)
            TextFieldValue(
                text = updated,
                selection = TextRange(start + open.length, end + open.length)
            )
        } else {
            val updated = text.substring(0, start) + open + close + text.substring(end)
            TextFieldValue(
                text = updated,
                selection = TextRange(start + open.length)
            )
        }
    }

    fun insertText(value: TextFieldValue, insertion: String, cursorBackOffset: Int = 0): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        // Skip over closing bracket if typing matching close char right before it
        if (start == end && insertion.length == 1 && insertion in listOf(")", "]", "}") &&
            start < text.length && text[start] == insertion[0]
        ) {
            return value.copy(selection = TextRange(start + 1))
        }
        val updated = text.substring(0, start) + insertion + text.substring(end)
        val newCursor = (start + insertion.length - cursorBackOffset).coerceIn(0, updated.length)
        return TextFieldValue(text = updated, selection = TextRange(newCursor))
    }

    fun smartEnter(value: TextFieldValue, tabWidth: Int = 4): TextFieldValue {
        val text = value.text
        val cursor = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        val currentLineBeforeCursor = text.substring(lineStart, cursor)
        val baseIndent = currentLineBeforeCursor.takeWhile { it == ' ' || it == '\t' }
        val trimmed = currentLineBeforeCursor.trimEnd()
        val extraIndent = if (trimmed.endsWith(":")) " ".repeat(tabWidth) else ""
        val insertion = "\n$baseIndent$extraIndent"
        val updated = text.substring(0, cursor) + insertion + text.substring(end)
        return TextFieldValue(text = updated, selection = TextRange(cursor + insertion.length))
    }

    fun smartBackspace(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        if (start != end) {
            val updated = text.substring(0, start) + text.substring(end)
            return TextFieldValue(updated, TextRange(start))
        }
        if (start == 0) return value
        // Remove empty matching pair: () [] {} "" ''
        if (start < text.length) {
            val prev = text[start - 1].toString()
            val next = text[start].toString()
            if (PAIRS[prev] == next) {
                val updated = text.substring(0, start - 1) + text.substring(start + 1)
                return TextFieldValue(updated, TextRange(start - 1))
            }
        }
        val updated = text.substring(0, start - 1) + text.substring(start)
        return TextFieldValue(updated, TextRange(start - 1))
    }

    fun indent(value: TextFieldValue, tabWidth: Int = 4): TextFieldValue {
        val spaces = " ".repeat(tabWidth)
        return insertText(value, spaces)
    }

    fun dedent(value: TextFieldValue, tabWidth: Int = 4): TextFieldValue {
        val text = value.text
        val cursor = value.selection.min.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        var removable = 0
        while (removable < tabWidth && lineStart + removable < text.length && text[lineStart + removable] == ' ') {
            removable++
        }
        if (removable == 0 && lineStart < text.length && text[lineStart] == '\t') removable = 1
        if (removable == 0) return value
        val updated = text.substring(0, lineStart) + text.substring(lineStart + removable)
        val newCursor = (cursor - removable).coerceAtLeast(lineStart)
        return TextFieldValue(updated, TextRange(newCursor))
    }

    fun toggleComment(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val cursor = value.selection.min.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', cursor).let { if (it == -1) text.length else it }
        val line = text.substring(lineStart, lineEnd)
        val indentLen = line.indexOfFirst { !it.isWhitespace() }.let { if (it == -1) 0 else it }
        val indent = line.substring(0, indentLen)
        val rest = line.substring(indentLen)
        val newLine = when {
            rest.startsWith("# ") -> indent + rest.removePrefix("# ")
            rest.startsWith("#") -> indent + rest.removePrefix("#")
            else -> "$indent# $rest"
        }
        val delta = newLine.length - line.length
        val updated = text.substring(0, lineStart) + newLine + text.substring(lineEnd)
        return TextFieldValue(updated, TextRange((cursor + delta).coerceIn(lineStart, updated.length)))
    }

    fun duplicateCurrentLine(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val cursor = value.selection.min.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', cursor).let { if (it == -1) text.length else it }
        val line = text.substring(lineStart, lineEnd)
        val updated = text.substring(0, lineEnd) + "\n" + line + text.substring(lineEnd)
        return TextFieldValue(updated, TextRange((cursor + line.length + 1).coerceAtMost(updated.length)))
    }

    fun deleteCurrentLine(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val cursor = value.selection.min.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', cursor).let { if (it == -1) text.length else it + 1 }
        val updated = text.substring(0, lineStart) + text.substring(lineEnd)
        return TextFieldValue(updated, TextRange(lineStart.coerceAtMost(updated.length)))
    }

    fun moveCursorHorizontal(value: TextFieldValue, delta: Int): TextFieldValue {
        val newPos = (value.selection.start + delta).coerceIn(0, value.text.length)
        return value.copy(selection = TextRange(newPos))
    }

    fun moveCursorToLineEdge(value: TextFieldValue, toEnd: Boolean): TextFieldValue {
        val text = value.text
        val cursor = value.selection.start.coerceIn(0, text.length)
        val target = if (toEnd) {
            text.indexOf('\n', cursor).let { if (it == -1) text.length else it }
        } else {
            text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        }
        return value.copy(selection = TextRange(target))
    }

    fun moveCursorVertical(value: TextFieldValue, lineDelta: Int): TextFieldValue {
        val lines = value.text.split("\n")
        val (curLine, curCol) = offsetToLineCol(value.text, value.selection.start)
        val targetLine = (curLine + lineDelta).coerceIn(0, lines.lastIndex)
        val targetCol = curCol.coerceAtMost(lines[targetLine].length)
        val newOffset = lineColToOffset(lines, targetLine, targetCol)
        return value.copy(selection = TextRange(newOffset))
    }

    fun goToLine(value: TextFieldValue, oneBasedLine: Int): TextFieldValue {
        val lines = value.text.split("\n")
        val targetIdx = (oneBasedLine - 1).coerceIn(0, lines.lastIndex)
        val offset = lineColToOffset(lines, targetIdx, 0)
        return value.copy(selection = TextRange(offset))
    }

    fun offsetToLineCol(text: String, offset: Int): Pair<Int, Int> {
        val safe = offset.coerceIn(0, text.length)
        var line = 0
        var col = 0
        for (i in 0 until safe) {
            if (text[i] == '\n') { line++; col = 0 } else col++
        }
        return line to col
    }

    private fun lineColToOffset(lines: List<String>, lineIdx: Int, col: Int): Int {
        var offset = 0
        for (i in 0 until lineIdx) offset += lines[i].length + 1
        return offset + col
    }
}

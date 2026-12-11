package com.example

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.core.language.PythonLanguageEngine
import com.example.core.language.SmartEditorTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartEditorAndLanguageTest {

    @Test
    fun `smart bracket insertion places cursor inside pair`() {
        val initial = TextFieldValue("print", TextRange(5))
        val result = SmartEditorTransform.insertPairOrWrap(initial, "(", ")")
        assertEquals("print()", result.text)
        assertEquals(TextRange(6), result.selection)
    }

    @Test
    fun `smart quote wraps selected text`() {
        val initial = TextFieldValue("print(hello)", TextRange(6, 11))
        val result = SmartEditorTransform.insertPairOrWrap(initial, "\"", "\"")
        assertEquals("print(\"hello\")", result.text)
        assertEquals(TextRange(7, 12), result.selection)
    }

    @Test
    fun `smart enter increases indentation after colon`() {
        val initial = TextFieldValue("if x > 0:", TextRange(9))
        val result = SmartEditorTransform.smartEnter(initial, tabWidth = 4)
        assertEquals("if x > 0:\n    ", result.text)
        assertEquals(TextRange(14), result.selection)
    }

    @Test
    fun `smart backspace removes empty matching pair`() {
        val initial = TextFieldValue("print()", TextRange(6))
        val result = SmartEditorTransform.smartBackspace(initial)
        assertEquals("print", result.text)
        assertEquals(TextRange(5), result.selection)
    }

    @Test
    fun `language engine detects syntax error and extracts symbols and completions`() {
        val badCode = "def broken(:\n    pass"
        val diagnostics = PythonLanguageEngine.analyzeDiagnostics(badCode)
        assertTrue(diagnostics.isNotEmpty())
        assertEquals(1, diagnostics.first().line)

        val goodCode = "import math\ndef compute(x):\n    return math.sq"
        val symbols = PythonLanguageEngine.extractSymbols(goodCode)
        assertTrue(symbols.any { it.name == "compute" })

        val completions = PythonLanguageEngine.suggestCompletions(goodCode, goodCode.length)
        assertTrue(completions.any { it.label == "sqrt" })
    }
}

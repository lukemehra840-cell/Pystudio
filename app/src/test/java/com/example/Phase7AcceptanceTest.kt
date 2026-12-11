package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.core.curriculum.CurriculumCatalog
import com.example.core.designsystem.GlassVisualSettings
import com.example.core.designsystem.IdeThemeMode
import com.example.core.designsystem.RadiusTokens
import com.example.core.designsystem.SpacingTokens
import com.example.core.designsystem.glassTokensFor
import com.example.core.navigation.PrimaryDestination
import com.example.feature.terminal.AnsiTextParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase7AcceptanceTest {

    @Test
    fun `ansi parser strips escape sequences and applies colors and styles`() {
        val raw = "\u001B[1;32mPASS\u001B[0m: \u001B[38;2;10;132;255mPyStudio\u001B[0m"
        val parsed = AnsiTextParser.parse(raw, Color.White)

        assertEquals("PASS: PyStudio", parsed.text)
        assertFalse(parsed.text.contains("\u001B"))
        assertTrue(parsed.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(parsed.spanStyles.any { it.item.color == Color(10, 132, 255) })
    }

    @Test
    fun `ansi parser resolves carriage return progress bar overwrites`() {
        val raw = "Loading 10%\rLoading 50%\rLoading 100%"
        val parsed = AnsiTextParser.parse(raw, Color.White)
        assertEquals("Loading 100%", parsed.text)
    }

    @Test
    fun `design system includes midnight blue, system adaptive, pure white and amoled themes`() {
        val midnight = glassTokensFor(IdeThemeMode.MIDNIGHT_BLUE, GlassVisualSettings())
        assertTrue(midnight.isDark)
        assertEquals(Color(0xFF070D19), midnight.canvasBackground)

        val light = glassTokensFor(IdeThemeMode.LIQUID_GLASS_LIGHT, GlassVisualSettings())
        assertFalse(light.isDark)
        assertEquals(Color(0xFFFFFFFF), light.canvasBackground)

        val amoled = glassTokensFor(IdeThemeMode.AMOLED_BLACK, GlassVisualSettings())
        assertTrue(amoled.isDark)
        assertEquals(Color(0xFF000000), amoled.canvasBackground)

        val spacing = SpacingTokens()
        val radii = RadiusTokens()
        assertTrue(spacing.lg > spacing.sm)
        assertTrue(radii.pill > radii.xl)
    }

    @Test
    fun `primary navigation has the five Phase 7 editorial destinations`() {
        val labels = PrimaryDestination.entries.map { it.label }
        assertEquals(listOf("Today", "Learn", "Studio", "Classroom", "Profile"), labels)
    }

    @Test
    fun `curriculum catalog passes schema validation and supports multilingual explanations`() {
        val issues = CurriculumCatalog.validateCurriculumSchema()
        assertTrue("Expected zero schema issues: $issues", issues.isEmpty())
        val first = CurriculumCatalog.lessons.first()
        assertTrue(first.summaryFor("English").isNotBlank())
        assertTrue(first.summaryFor("Hindi").isNotBlank())
        assertTrue(first.summaryFor("Hinglish").isNotBlank())
    }
}

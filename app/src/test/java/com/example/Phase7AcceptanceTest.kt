package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.core.curriculum.CurriculumCatalog
import com.example.core.curriculum.RevisionScheduler
import com.example.core.database.LessonProgressEntity
import com.example.core.designsystem.GlassVisualSettings
import com.example.core.designsystem.IdeThemeMode
import com.example.core.designsystem.RadiusTokens
import com.example.core.designsystem.SpacingTokens
import com.example.core.designsystem.glassTokensFor
import com.example.core.firebase.AppRole
import com.example.core.firebase.CloudUserProfile
import com.example.core.firebase.userIdToInternalEmail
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
        assertTrue("Expected at least 100 authored lessons", CurriculumCatalog.lessons.size >= 100)
        val first = CurriculumCatalog.lessons.first()
        assertTrue(first.summaryFor("English").isNotBlank())
        assertTrue(first.summaryFor("Hindi").isNotBlank())
        assertTrue(first.summaryFor("Hinglish").isNotBlank())
    }

    @Test
    fun `revision scheduler prioritizes weak topics and due spaced repetition`() {
        val lessons = CurriculumCatalog.lessons.take(3)
        val now = 1_700_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val progress = listOf(
            LessonProgressEntity(lessonId = lessons[0].id, courseId = lessons[0].track.id, completed = true, score = 45, completedAt = now - dayMs),
            LessonProgressEntity(lessonId = lessons[1].id, courseId = lessons[1].track.id, completed = true, score = 95, completedAt = now - 3 * dayMs),
            LessonProgressEntity(lessonId = lessons[2].id, courseId = lessons[2].track.id, completed = true, score = 100, completedAt = now)
        )
        val recs = RevisionScheduler.recommendRevisions(lessons, progress, nowMs = now)
        assertEquals(2, recs.size)
        assertEquals(lessons[0].id, recs.first().lesson.id)
        assertTrue(recs.first().reason.contains("Weak topic"))
    }

    @Test
    fun `userIdToInternalEmail and AppRole resolve cleanly without exposing domain in UI`() {
        assertEquals("stu11a01@pystudio.edu.local", userIdToInternalEmail("STU11A01"))
        assertEquals("teacher_01@pystudio.edu.local", userIdToInternalEmail(" TEACHER_01 "))
        assertEquals(AppRole.ADMIN, CloudUserProfile(role = "admin").resolvedRole())
        assertEquals(AppRole.TEACHER, CloudUserProfile(role = "TEACHER").resolvedRole())
        assertEquals(AppRole.STUDENT, CloudUserProfile(role = "student").resolvedRole())
        assertEquals("Overview", PrimaryDestination.HOME.labelFor(AppRole.TEACHER))
        assertEquals("Dashboard", PrimaryDestination.HOME.labelFor(AppRole.ADMIN))
    }
}

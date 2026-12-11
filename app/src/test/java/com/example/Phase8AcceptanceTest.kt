package com.example

import com.example.core.curriculum.AutomationTrigger
import com.example.core.curriculum.ContentBlockType
import com.example.core.curriculum.CurriculumMode
import com.example.core.curriculum.DeterministicAutomationEngine
import com.example.core.curriculum.DynamicCurriculumRepository
import com.example.core.curriculum.DynamicPromptLibrary
import com.example.core.curriculum.ImportCorrectionAssistant
import com.example.core.curriculum.PromptContentType
import com.example.core.curriculum.PromptTemplateConfig
import com.example.core.curriculum.SolutionReleasePolicy
import com.example.core.curriculum.TeacherProgramRepository
import com.example.core.designsystem.InterFontFamily
import com.example.core.designsystem.PyStudioCodeTypography
import com.example.core.designsystem.PyStudioTypography
import com.example.core.designsystem.statusColorsFor
import com.example.core.firebase.CloudAssignment
import com.example.core.firebase.CloudSubmission
import com.example.core.productivity.AcademicInboxCategory
import com.example.core.productivity.ProductivityRepository
import com.example.core.productivity.TimetableImporter
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Phase8AcceptanceTest {

    @Test
    fun `design tokens separate UI labels from monospace code typography`() {
        assertEquals(InterFontFamily, PyStudioTypography.labelSmall.fontFamily)
        assertTrue(PyStudioCodeTypography.editor.fontFamily != InterFontFamily)
        val darkStatus = statusColorsFor(isDark = true)
        val lightStatus = statusColorsFor(isDark = false)
        assertTrue(darkStatus.success != lightStatus.success)
    }

    @Test
    fun `dynamic curriculum engine converts built-in lessons and supports disable replace restore with backup`() {
        val tempDir: File = Files.createTempDirectory("pystudio_curr_test").toFile()
        val repo = DynamicCurriculumRepository(tempDir)

        val packages = repo.packages.value
        assertTrue(packages.any { it.isBuiltIn && it.lessonCount >= 100 })

        // Disable a course for class_11_a
        repo.toggleCourseEnabled("class_11_a", "sql", enabled = false)
        val activeAfterDisable = repo.activeCoursesForClassroom("class_11_a")
        assertFalse(activeAfterDisable.any { it.id == "sql" })

        // Replace classroom curriculum with imported package (creates backup)
        val sampleJson = """
            ```json
            {
              "packageId": "custom_pkg_1",
              "title": "Custom Python Bootcamp",
              "description": "Teacher-authored curriculum",
              "version": "1.0.0",
              "schemaVersion": "2.0",
              "courses": [
                {
                  "id": "custom_py",
                  "title": "Custom Python",
                  "language": "python",
                  "isEnabled": true,
                  "chapters": [
                    {
                      "id": "ch1",
                      "title": "Basics",
                      "lessons": [
                        {
                          "id": "l1",
                          "title": "Variables",
                          "chapterId": "ch1",
                          "courseId": "custom_py",
                          "blocks": [
                            {"id": "b1", "type": "heading", "title": "Variables"},
                            {"id": "b2", "type": "editable_code", "code": "x = 5\nprint(x)", "language": "python"},
                            {"id": "b3", "type": "mcq", "body": "Type of 5?", "options": ["int", "str"], "correctIndices": [0], "marks": 5}
                          ]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
            ```
        """.trimIndent()

        val validation = ImportCorrectionAssistant.validateCurriculumJson(sampleJson)
        assertTrue(validation.isValid)
        assertNotNull(validation.parsedPackage)

        val backup = repo.replaceClassroomCurriculumWithBackup("class_11_a", validation.parsedPackage!!)
        assertTrue(backup.affectedCourses > 0)
        assertEquals(CurriculumMode.REPLACE_ALL, repo.classroomConfigs.value["class_11_a"]?.mode)

        val replacedCourses = repo.activeCoursesForClassroom("class_11_a")
        assertEquals(1, replacedCourses.size)
        assertEquals("custom_py", replacedCourses.first().id)

        // Restore default curriculum
        repo.restoreDefaultCurriculum("class_11_a")
        val restoredCourses = repo.activeCoursesForClassroom("class_11_a")
        assertTrue(restoredCourses.any { it.id == "python" })
    }

    @Test
    fun `import correction assistant rejects unsafe scripts and invalid mcq indices`() {
        val unsafe = """{"packageId":"x","title":"y","courses":[{"id":"c","title":"C","chapters":[{"id":"ch","title":"Ch","lessons":[{"id":"l","title":"L","blocks":[{"id":"b","type":"paragraph","body":"<script>alert(1)</script>"}]}]}]}]}"""
        val unsafeResult = ImportCorrectionAssistant.validateCurriculumJson(unsafe)
        assertFalse(unsafeResult.isValid)
        assertTrue(unsafeResult.buildErrorReport().contains("Unsafe script"))

        val badMcq = """{"packageId":"x","title":"y","courses":[{"id":"c","title":"C","chapters":[{"id":"ch","title":"Ch","lessons":[{"id":"l","title":"L","blocks":[{"id":"b","type":"mcq","body":"Q?","options":["A","B"],"correctIndex":5}]}]}]}]}"""
        val badMcqResult = ImportCorrectionAssistant.validateCurriculumJson(badMcq)
        assertFalse(badMcqResult.isValid)
        assertTrue(badMcqResult.issues.any { it.jsonPath.contains("correctIndices") })
    }

    @Test
    fun `prompt library covers all 26 content types with schema constraints`() {
        assertEquals(26, PromptContentType.entries.size)
        val prompt = DynamicPromptLibrary.generatePrompt(
            PromptTemplateConfig(type = PromptContentType.VIVA_QUESTIONS, targetClass = "Class XII")
        )
        assertTrue(prompt.contains("SCHEMA VERSION: 2.0"))
        assertTrue(prompt.contains(ContentBlockType.EDITABLE_CODE.wireName))
        assertTrue(prompt.contains("Class XII"))
    }

    @Test
    fun `automation engine executes deterministic presets and prevents duplicate loops`() {
        val engine = DeterministicAutomationEngine()
        val first = engine.fireTrigger(AutomationTrigger.REQUIRED_TESTS_PASSED, "class_11_a", "task_1", "Stack Ops")
        assertEquals(1, first.size)
        assertEquals("Practical Workflow", first.first().ruleName)

        // Firing exact same event again is deduplicated
        val duplicate = engine.fireTrigger(AutomationTrigger.REQUIRED_TESTS_PASSED, "class_11_a", "task_1", "Stack Ops")
        assertTrue(duplicate.isEmpty())
    }

    @Test
    fun `program library enforces solution release policies`() {
        val repo = TeacherProgramRepository()
        assertFalse(repo.canStudentViewSolution(SolutionReleasePolicy.AFTER_SUBMISSION, hasAttempted = true, hasSubmitted = false, isPastDeadline = false, teacherApproved = false))
        assertTrue(repo.canStudentViewSolution(SolutionReleasePolicy.AFTER_SUBMISSION, hasAttempted = true, hasSubmitted = true, isPastDeadline = false, teacherApproved = false))
        assertFalse(repo.canStudentViewSolution(SolutionReleasePolicy.NEVER_AUTO, hasAttempted = true, hasSubmitted = true, isPastDeadline = true, teacherApproved = true))
    }

    @Test
    fun `productivity engine builds smart inbox and parses csv and json timetables`() {
        val prod = ProductivityRepository()
        val assignments = listOf(
            CloudAssignment(id = "a1", classroomId = "c1", title = "Graded Lab", maxMarks = 20),
            CloudAssignment(id = "a2", classroomId = "c1", title = "Pending Homework", maxMarks = 10, dueDateEpochMs = System.currentTimeMillis() + 3600_000L)
        )
        val submissions = listOf(
            CloudSubmission(id = "s1", assignmentId = "a1", status = "graded", marksAwarded = 19)
        )
        val inbox = prod.buildSmartInbox(assignments, submissions)
        assertEquals(2, inbox.size)
        assertEquals(AcademicInboxCategory.DUE_SOON, inbox.first().category)
        assertEquals(AcademicInboxCategory.COMPLETED, inbox.last().category)

        val csvEntries = TimetableImporter.parseCsv("Day,Start,End,Subject,Topic\nMonday,09:00,09:45,Python,Loops", "c1")
        assertEquals(1, csvEntries.size)
        assertEquals("Python", csvEntries.first().subject)

        val jsonEntries = TimetableImporter.parseJson("""[{"day":"Tuesday","startTime":"10:00","endTime":"10:45","subject":"SQL","topic":"Joins"}]""", "c1")
        assertEquals(1, jsonEntries.size)
        assertEquals("SQL", jsonEntries.first().subject)
    }
}

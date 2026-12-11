package com.example.core.curriculum

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Dynamic Prompt Library (Task 91), Deterministic Automation Engine (Tasks 110–113),
 * and Universal Program Library Models (Tasks 105–109).
 */

enum class PromptContentType(val title: String, val schemaTarget: String) {
    SINGLE_LESSON("Single Lesson", "DynamicLesson"),
    COMPLETE_CHAPTER("Complete Chapter", "DynamicChapter"),
    ENTIRE_COURSE("Entire Course", "DynamicCourse"),
    FULL_CURRICULUM("Full Curriculum", "CurriculumPackage"),
    BEGINNER_LESSON("Beginner Programming Lesson", "DynamicLesson"),
    ADVANCED_LESSON("Advanced Programming Lesson", "DynamicLesson"),
    CODING_EXERCISE("Coding Exercise", "ContentBlock(interactive_exercise)"),
    DEBUGGING_EXERCISE("Debugging Exercise", "ContentBlock(debugging_challenge)"),
    VISUAL_EXECUTION_MODEL("Visual Execution Model", "ContentBlock(memory_viz/loop_trace)"),
    MCQ_TEST("Multiple-Choice Test", "QuizPackage"),
    DESCRIPTIVE_EXAM("Descriptive Examination", "ExamPaper"),
    CODING_EXAM("Coding Examination", "CodingExam"),
    PRACTICAL_EXAM("Practical Examination", "PracticalPackage"),
    VIVA_QUESTIONS("Viva Questions", "VivaPackage"),
    QUESTION_BANK("Question Bank", "QuestionBank"),
    FLASHCARDS("Flashcards", "ContentBlock(flashcard)"),
    REVISION_MATERIAL("Revision Material", "RevisionPackage"),
    HOMEWORK("Homework", "HomeworkTask"),
    ASSIGNMENT("Assignment", "AssignmentTask"),
    PROGRAM_EXAMPLES("Program Examples", "ProgramLibrary"),
    PROJECT_BASED_LEARNING("Project-Based Learning", "ProjectMilestone"),
    TIMETABLE("Timetable", "TimetableSchedule"),
    ACADEMIC_PLANNING("Academic Planning", "AcademicPlan"),
    GRADING_RUBRIC("Grading Rubric", "GradingRubric"),
    ANNOUNCEMENT_TEMPLATES("Announcement Templates", "AnnouncementTemplate"),
    REMEDIAL_LEARNING("Remedial Learning Package", "CurriculumPackage")
}

data class PromptTemplateConfig(
    val type: PromptContentType,
    val subject: String = "Python Programming",
    val targetClass: String = "Class XI / XII",
    val language: String = "English",
    val difficulty: String = "Intermediate",
    val maxItems: Int = 5,
    val customInstructions: String = ""
)

object DynamicPromptLibrary {
    private val customTemplates = mutableMapOf<PromptContentType, String>()

    fun generatePrompt(config: PromptTemplateConfig): String {
        val customOverride = customTemplates[config.type]
        val supportedBlockNames = ContentBlockType.entries.joinToString(", ") { it.wireName }
        val sampleJson = sampleJsonFor(config.type)

        return buildString {
            appendLine("ROLE: You are an expert Computer Science & Python Curriculum Engineer.")
            appendLine("TASK: Generate a ${config.type.title} (${config.type.schemaTarget}) for ${config.targetClass}.")
            appendLine("SUBJECT: ${config.subject} | DIFFICULTY: ${config.difficulty} | LANGUAGE: ${config.language}")
            appendLine("SCHEMA VERSION: 2.0")
            appendLine()
            if (!customOverride.isNullOrBlank()) {
                appendLine("TEACHER TEMPLATE OVERRIDE:")
                appendLine(customOverride)
                appendLine()
            }
            if (config.customInstructions.isNotBlank()) {
                appendLine("ADDITIONAL REQUIREMENTS:")
                appendLine(config.customInstructions)
                appendLine()
            }
            appendLine("STRICT JSON SCHEMA & VALIDATION CONSTRAINTS:")
            appendLine("- Return ONLY valid UTF-8 JSON (no Markdown fences or commentary outside JSON).")
            appendLine("- Maximum payload size: 2 MB; maximum items in this batch: ${config.maxItems}.")
            appendLine("- Required root fields for CurriculumPackage: packageId (string), title (string), description (string), version (semver string), schemaVersion (\"2.0\"), supportedLanguages (string[]), targetClass (string), courses (DynamicCourse[]).")
            appendLine("- Required DynamicCourse fields: id (unique string), title (string), language (string), isEnabled (boolean), chapters (DynamicChapter[]).")
            appendLine("- Required DynamicLesson fields: id (unique string), title (string), chapterId (string), courseId (string), blocks (ContentBlock[]), minAssessmentScore (0..100).")
            appendLine("- Supported ContentBlock.type enum values: $supportedBlockNames")
            appendLine("- For MCQ/MULTI_SELECT blocks: options must have >= 2 strings, correctIndices must contain valid 0-based indices, marks must be 0..1000.")
            appendLine("- NEVER include <script>, javascript:, shell commands, or arbitrary executable Android/HTML code.")
            appendLine()
            appendLine("EDUCATIONAL QUALITY STANDARDS:")
            appendLine("- Include clear definitions, runnable Python 3 examples, step-by-step explanations, and at least one formative check.")
            appendLine()
            appendLine("SAMPLE VALID OUTPUT:")
            appendLine(sampleJson)
        }
    }

    fun updateCustomTemplate(type: PromptContentType, templateText: String): Result<Unit> {
        if (templateText.contains("<script", ignoreCase = true) || templateText.contains("javascript:", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Unsafe script pattern rejected in prompt template."))
        }
        if (templateText.isBlank()) {
            customTemplates.remove(type)
        } else {
            customTemplates[type] = templateText.trim()
        }
        return Result.success(Unit)
    }

    fun getCustomTemplate(type: PromptContentType): String = customTemplates[type].orEmpty()

    private fun sampleJsonFor(type: PromptContentType): String = when (type) {
        PromptContentType.TIMETABLE -> """
            {
              "classroomId": "class_11_a",
              "entries": [
                {"day": "Monday", "startTime": "09:00", "endTime": "09:45", "subject": "Python Lab", "topic": "Loops & Lists"}
              ]
            }
        """.trimIndent()
        else -> """
            {
              "packageId": "pkg_sample_${type.name.lowercase()}",
              "title": "${type.title} Sample",
              "description": "Structured PyStudio curriculum package",
              "version": "1.0.0",
              "schemaVersion": "2.0",
              "supportedLanguages": ["English"],
              "targetClass": "Class XI",
              "courses": [
                {
                  "id": "course_py_core",
                  "title": "Python Foundations",
                  "language": "python",
                  "isEnabled": true,
                  "chapters": [
                    {
                      "id": "ch_1",
                      "title": "Control Flow",
                      "lessons": [
                        {
                          "id": "lesson_1",
                          "title": "For Loops",
                          "chapterId": "ch_1",
                          "courseId": "course_py_core",
                          "minAssessmentScore": 60,
                          "blocks": [
                            {"id": "b1", "type": "heading", "title": "For Loops in Python"},
                            {"id": "b2", "type": "paragraph", "body": "Iterate cleanly over sequences using for...in."},
                            {"id": "b3", "type": "editable_code", "title": "Try It", "language": "python", "code": "for i in range(3):\n    print(i)"},
                            {"id": "b4", "type": "mcq", "title": "Quick Check", "body": "What does range(3) yield?", "options": ["0,1,2", "1,2,3"], "correctIndices": [0], "marks": 5, "explanation": "range(3) starts at 0 and stops before 3."}
                          ]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
    }
}

// --- Deterministic Automation Engine (Tasks 110–113) ---

enum class AutomationTrigger(val label: String) {
    ASSIGNMENT_PUBLISHED("Assignment Published"),
    LESSON_PUBLISHED("Lesson Published"),
    STUDENT_SUBMITTED("Student Submitted Work"),
    DEADLINE_APPROACHING("Deadline Approaching"),
    REQUIRED_TESTS_PASSED("Required Test Cases Passed"),
    PRACTICAL_APPROVED("Practical Approved"),
    VIVA_COMPLETED("Viva Completed"),
    RESULT_PUBLISHED("Result Published"),
    CURRICULUM_UPDATED("Curriculum Updated"),
    LIVE_SESSION_STARTED("Live Session Started"),
    LESSON_COMPLETED("Lesson Completion Recorded")
}

enum class AutomationAction(val label: String) {
    CREATE_NOTIFICATION("Create Notification"),
    SCHEDULE_REMINDER("Schedule Reminder"),
    UPDATE_TASK_STATE("Update Academic Task State"),
    UNLOCK_NEXT_LESSON("Unlock Next Lesson"),
    ADD_REVISION_TASK("Add Permitted Revision Task"),
    UPDATE_GRADEBOOK("Update Gradebook Summary"),
    REQUEST_TEACHER_REVIEW("Request Teacher Review"),
    GENERATE_PRACTICAL_DRAFT("Generate Practical Draft"),
    RELEASE_RESOURCE("Release Authorized Resource"),
    ADD_CALENDAR_EVENT("Add Academic Calendar Event")
}

data class AutomationRule(
    val id: String,
    val name: String,
    val description: String,
    val classroomId: String,
    val trigger: AutomationTrigger,
    val action: AutomationAction,
    val enabled: Boolean = true,
    val isPreset: Boolean = true
)

data class AutomationAuditEntry(
    val id: String,
    val ruleId: String,
    val ruleName: String,
    val classroomId: String,
    val trigger: AutomationTrigger,
    val action: AutomationAction,
    val targetId: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)

class DeterministicAutomationEngine {
    private val _rules = MutableStateFlow(defaultPresets("default"))
    val rules: StateFlow<List<AutomationRule>> = _rules.asStateFlow()

    private val _auditLog = MutableStateFlow<List<AutomationAuditEntry>>(emptyList())
    val auditLog: StateFlow<List<AutomationAuditEntry>> = _auditLog.asStateFlow()

    // Loop & duplicate prevention guard
    private val processedKeys = mutableSetOf<String>()

    fun toggleRule(ruleId: String, enabled: Boolean) {
        _rules.value = _rules.value.map { if (it.id == ruleId) it.copy(enabled = enabled) else it }
    }

    fun addCustomRule(rule: AutomationRule) {
        _rules.value = _rules.value + rule.copy(isPreset = false)
    }

    fun fireTrigger(
        trigger: AutomationTrigger,
        classroomId: String,
        targetId: String,
        contextLabel: String
    ): List<AutomationAuditEntry> {
        val matching = _rules.value.filter {
            it.enabled && it.trigger == trigger && (it.classroomId == "default" || it.classroomId == classroomId)
        }
        val executed = mutableListOf<AutomationAuditEntry>()
        for (rule in matching) {
            val dedupeKey = "${rule.id}|$classroomId|$targetId|${trigger.name}"
            if (!processedKeys.add(dedupeKey)) continue // Prevent infinite loops & duplicate actions

            val entry = AutomationAuditEntry(
                id = "aud_${System.nanoTime()}",
                ruleId = rule.id,
                ruleName = rule.name,
                classroomId = classroomId,
                trigger = trigger,
                action = rule.action,
                targetId = targetId,
                summary = "${rule.action.label} triggered for $contextLabel"
            )
            executed += entry
        }
        if (executed.isNotEmpty()) {
            _auditLog.value = (executed + _auditLog.value).take(200)
        }
        return executed
    }

    fun clearDedupeCacheForTest() {
        processedKeys.clear()
    }

    companion object {
        fun defaultPresets(classroomId: String): List<AutomationRule> = listOf(
            AutomationRule(
                id = "preset_practical",
                name = "Practical Workflow",
                description = "When required coding tests pass, generate a practical draft and request teacher review.",
                classroomId = classroomId,
                trigger = AutomationTrigger.REQUIRED_TESTS_PASSED,
                action = AutomationAction.GENERATE_PRACTICAL_DRAFT
            ),
            AutomationRule(
                id = "preset_revision",
                name = "Revision Workflow",
                description = "When lesson completion is recorded below threshold, add a permitted revision task.",
                classroomId = classroomId,
                trigger = AutomationTrigger.LESSON_COMPLETED,
                action = AutomationAction.ADD_REVISION_TASK,
                enabled = false
            ),
            AutomationRule(
                id = "preset_reminder",
                name = "Assignment Reminder",
                description = "Schedule reminder before assignment deadline approaches.",
                classroomId = classroomId,
                trigger = AutomationTrigger.DEADLINE_APPROACHING,
                action = AutomationAction.SCHEDULE_REMINDER
            ),
            AutomationRule(
                id = "preset_viva",
                name = "Viva Workflow",
                description = "After practical approval, release authorized viva activity.",
                classroomId = classroomId,
                trigger = AutomationTrigger.PRACTICAL_APPROVED,
                action = AutomationAction.RELEASE_RESOURCE
            ),
            AutomationRule(
                id = "preset_progression",
                name = "Lesson Progression",
                description = "After required lesson completion, unlock the next assigned lesson.",
                classroomId = classroomId,
                trigger = AutomationTrigger.LESSON_COMPLETED,
                action = AutomationAction.UNLOCK_NEXT_LESSON
            ),
            AutomationRule(
                id = "preset_results",
                name = "Results Workflow",
                description = "After result publication, create student notifications.",
                classroomId = classroomId,
                trigger = AutomationTrigger.RESULT_PUBLISHED,
                action = AutomationAction.CREATE_NOTIFICATION
            )
        )
    }
}

// --- Universal Program Library (Tasks 105–109) ---

enum class ProgramDistributionMode(val label: String, val description: String) {
    DEMONSTRATION("Demonstration", "Complete source code and explanation"),
    PRACTICE("Practice", "Starter code and step-by-step instructions"),
    CHALLENGE("Challenge", "Problem statement and test cases"),
    DEBUGGING("Debugging", "Intentionally buggy code for students to fix"),
    PRACTICAL("Practical", "Code, execution output & practical documentation"),
    ASSESSMENT("Assessment", "Controlled examination task with configured grading")
}

enum class SolutionReleasePolicy(val label: String) {
    IMMEDIATELY("Immediately"),
    AFTER_FIRST_ATTEMPT("After First Attempt"),
    AFTER_SUBMISSION("After Successful Submission"),
    AFTER_DEADLINE("After Deadline"),
    AFTER_TEACHER_APPROVAL("After Teacher Approval"),
    NEVER_AUTO("Never Automatically")
}

enum class ProgramConvertTarget(val label: String) {
    LESSON_EXAMPLE("Lesson Example"),
    HOMEWORK("Homework"),
    CLASSWORK("Classwork"),
    CODING_TASK("Coding Task"),
    PRACTICAL("Practical"),
    EXAM_QUESTION("Examination Question"),
    DEBUGGING_CHALLENGE("Debugging Challenge"),
    VIVA_EXERCISE("Viva Exercise"),
    PROJECT_MILESTONE("Project Milestone")
}

data class TeacherProgramItem(
    val id: String,
    val title: String,
    val chapter: String,
    val difficulty: String = "Intermediate",
    val objective: String = "",
    val sourceCode: String,
    val starterCode: String = "",
    val buggyCode: String = "",
    val expectedOutput: String = "",
    val algorithm: String = "",
    val vivaQuestions: List<String> = emptyList(),
    val distributionMode: ProgramDistributionMode = ProgramDistributionMode.PRACTICE,
    val solutionReleasePolicy: SolutionReleasePolicy = SolutionReleasePolicy.AFTER_SUBMISSION,
    val assignedClassroomIds: List<String> = emptyList(),
    val status: ContentLifecycleState = ContentLifecycleState.PUBLISHED
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("chapter", chapter)
        put("difficulty", difficulty)
        put("objective", objective)
        put("sourceCode", sourceCode)
        put("starterCode", starterCode)
        put("buggyCode", buggyCode)
        put("expectedOutput", expectedOutput)
        put("algorithm", algorithm)
        put("vivaQuestions", JSONArray(vivaQuestions))
        put("distributionMode", distributionMode.name)
        put("solutionReleasePolicy", solutionReleasePolicy.name)
        put("assignedClassroomIds", JSONArray(assignedClassroomIds))
        put("status", status.name)
    }
}

data class ExecutionTimelineEvent(
    val id: String,
    val studentName: String,
    val classroomId: String,
    val programTitle: String,
    val stage: String, // Task Opened, Draft Created, Execution Attempted, Execution Completed, Runtime Error, Tests Passed, Tests Failed, Submission, Teacher Review, Resubmission, Final Grade
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)

class TeacherProgramRepository {
    private val _programs = MutableStateFlow(samplePrograms())
    val programs: StateFlow<List<TeacherProgramItem>> = _programs.asStateFlow()

    private val _timeline = MutableStateFlow<List<ExecutionTimelineEvent>>(emptyList())
    val timeline: StateFlow<List<ExecutionTimelineEvent>> = _timeline.asStateFlow()

    fun saveProgram(item: TeacherProgramItem) {
        val current = _programs.value.toMutableList()
        val idx = current.indexOfFirst { it.id == item.id }
        if (idx >= 0) current[idx] = item else current.add(0, item)
        _programs.value = current
    }

    fun duplicateProgram(id: String): TeacherProgramItem? {
        val orig = _programs.value.firstOrNull { it.id == id } ?: return null
        val copy = orig.copy(id = "prog_${System.nanoTime()}", title = "${orig.title} (Copy)", status = ContentLifecycleState.DRAFT)
        saveProgram(copy)
        return copy
    }

    fun canStudentViewSolution(
        policy: SolutionReleasePolicy,
        hasAttempted: Boolean,
        hasSubmitted: Boolean,
        isPastDeadline: Boolean,
        teacherApproved: Boolean
    ): Boolean = when (policy) {
        SolutionReleasePolicy.IMMEDIATELY -> true
        SolutionReleasePolicy.AFTER_FIRST_ATTEMPT -> hasAttempted
        SolutionReleasePolicy.AFTER_SUBMISSION -> hasSubmitted
        SolutionReleasePolicy.AFTER_DEADLINE -> isPastDeadline
        SolutionReleasePolicy.AFTER_TEACHER_APPROVAL -> teacherApproved
        SolutionReleasePolicy.NEVER_AUTO -> false
    }

    fun recordTimelineEvent(event: ExecutionTimelineEvent) {
        _timeline.value = (listOf(event) + _timeline.value).take(200)
    }

    private fun samplePrograms(): List<TeacherProgramItem> = listOf(
        TeacherProgramItem(
            id = "prog_stack_ops",
            title = "Stack Operations Using List",
            chapter = "Data Structures (Class XII)",
            difficulty = "Intermediate",
            objective = "Implement push, pop, and peek operations on a stack using Python list.",
            sourceCode = "stack = []\nstack.append(10)\nstack.append(20)\nprint('Top:', stack[-1])\nprint('Popped:', stack.pop())",
            starterCode = "stack = []\n# TODO: Push 10 and 20, then print top and popped element\n",
            buggyCode = "stack = []\nstack.append(10)\nprint('Popped:', stack.pop(0))  # Bug: FIFO instead of LIFO",
            expectedOutput = "Top: 20\nPopped: 20",
            algorithm = "1. Initialize empty list.\n2. Use append() to push.\n3. Use pop() to remove top element.",
            vivaQuestions = listOf("What is LIFO?", "What error occurs when popping an empty stack?")
        ),
        TeacherProgramItem(
            id = "prog_prime_check",
            title = "Prime Number Checker",
            chapter = "Loops & Functions (Class XI)",
            difficulty = "Beginner",
            objective = "Check whether a positive integer is prime using an efficient loop.",
            sourceCode = "def is_prime(n):\n    if n < 2:\n        return False\n    for i in range(2, int(n ** 0.5) + 1):\n        if n % i == 0:\n            return False\n    return True\n\nprint(is_prime(17))",
            starterCode = "def is_prime(n):\n    # Write your logic here\n    pass\n\nprint(is_prime(17))",
            expectedOutput = "True",
            algorithm = "1. Numbers < 2 are not prime.\n2. Test divisors from 2 to sqrt(n).",
            vivaQuestions = listOf("Why do we only loop up to sqrt(n)?")
        )
    )
}

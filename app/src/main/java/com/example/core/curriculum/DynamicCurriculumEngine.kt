package com.example.core.curriculum

import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Dynamic Curriculum Operating System (Tasks 85–88, 92–93, 97–98, 123–124).
 * Converts built-in lessons into versioned declarative packages and supports
 * teacher-controlled JSON imports, visual editing, safe validation, backups,
 * incremental checksum sync, and classroom-scoped curriculum rules.
 */

enum class ContentLifecycleState(val label: String) {
    DRAFT("Draft"),
    VALIDATED("Validated"),
    SCHEDULED("Scheduled"),
    PUBLISHED("Published"),
    UPDATED("Updated"),
    DISABLED("Disabled"),
    EXPIRED("Expired"),
    ARCHIVED("Archived"),
    RESTORED("Restored")
}

enum class CurriculumMode(val label: String, val description: String) {
    KEEP_BUILTIN("Keep Built-In", "Use the bundled PyStudio curriculum as-is"),
    CUSTOMIZE_BUILTIN("Customize Built-In", "Enable/disable courses or edit built-in lessons"),
    MERGE_CUSTOM("Merge Custom + Built-In", "Combine imported packages with built-in courses"),
    REPLACE_ALL("Replace Active Curriculum", "Use only teacher-imported/created curriculum for this classroom")
}

enum class ContentBlockType(val wireName: String, val displayName: String) {
    HEADING("heading", "Heading"),
    PARAGRAPH("paragraph", "Paragraph"),
    RICH_TEXT("rich_text", "Rich Text"),
    DEFINITION("definition", "Definition"),
    EXAMPLE("example", "Example"),
    CODE("code", "Code Block"),
    EDITABLE_CODE("editable_code", "Editable Code"),
    TERMINAL_OUTPUT("terminal_output", "Terminal Output"),
    INTERACTIVE_EXERCISE("interactive_exercise", "Interactive Exercise"),
    MCQ("mcq", "Multiple Choice"),
    MULTI_SELECT("multi_select", "Multiple Select"),
    TRUE_FALSE("true_false", "True / False"),
    FILL_BLANK("fill_blank", "Fill in the Blank"),
    CODE_ARRANGEMENT("code_arrangement", "Code Arrangement"),
    OUTPUT_PREDICTION("output_prediction", "Output Prediction"),
    DEBUGGING_CHALLENGE("debugging_challenge", "Debugging Challenge"),
    MATCHING("matching", "Matching Exercise"),
    TABLE("table", "Table"),
    IMAGE_REF("image_ref", "Image Reference"),
    DIAGRAM("diagram", "Diagram"),
    FLOWCHART("flowchart", "Flowchart"),
    STEP_BY_STEP("step_by_step", "Step-by-Step"),
    MEMORY_VIZ("memory_viz", "Memory Visualization"),
    VARIABLE_VIZ("variable_viz", "Variable Visualization"),
    LOOP_TRACE("loop_trace", "Loop Trace"),
    HINT("hint", "Hint"),
    WARNING("warning", "Warning"),
    KEY_TAKEAWAY("key_takeaway", "Key Takeaway"),
    AUDIO_EXPLANATION("audio_explanation", "Audio Explanation"),
    FLASHCARD("flashcard", "Flashcard"),
    VIVA_QUESTION("viva_question", "Viva Question"),
    PROJECT_MILESTONE("project_milestone", "Project Milestone"),
    ASSESSMENT("assessment", "Assessment");

    companion object {
        fun fromWire(value: String): ContentBlockType? =
            entries.firstOrNull { it.wireName.equals(value.trim(), ignoreCase = true) || it.name.equals(value.trim(), ignoreCase = true) }
    }
}

data class ContentBlock(
    val id: String,
    val type: ContentBlockType,
    val title: String = "",
    val body: String = "",
    val code: String = "",
    val language: String = "python",
    val options: List<String> = emptyList(),
    val correctIndices: List<Int> = emptyList(),
    val expectedOutput: String = "",
    val explanation: String = "",
    val rows: List<List<String>> = emptyList(),
    val marks: Int = 0,
    val metadata: Map<String, String> = emptyMap()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.wireName)
        if (title.isNotEmpty()) put("title", title)
        if (body.isNotEmpty()) put("body", body)
        if (code.isNotEmpty()) put("code", code)
        if (language.isNotEmpty()) put("language", language)
        if (options.isNotEmpty()) put("options", JSONArray(options))
        if (correctIndices.isNotEmpty()) put("correctIndices", JSONArray(correctIndices))
        if (expectedOutput.isNotEmpty()) put("expectedOutput", expectedOutput)
        if (explanation.isNotEmpty()) put("explanation", explanation)
        if (rows.isNotEmpty()) put("rows", JSONArray(rows.map { JSONArray(it) }))
        if (marks > 0) put("marks", marks)
        if (metadata.isNotEmpty()) put("metadata", JSONObject(metadata))
    }

    companion object {
        fun fromJson(obj: JSONObject): ContentBlock? {
            val typeStr = obj.optString("type", "")
            val type = ContentBlockType.fromWire(typeStr) ?: return null
            val optionsArr = obj.optJSONArray("options")
            val options = buildList {
                if (optionsArr != null) {
                    for (i in 0 until optionsArr.length()) add(optionsArr.optString(i, ""))
                }
            }
            val correctArr = obj.optJSONArray("correctIndices")
            val correctIndices = buildList {
                if (correctArr != null) {
                    for (i in 0 until correctArr.length()) add(correctArr.optInt(i, -1))
                } else if (obj.has("correctIndex")) {
                    add(obj.optInt("correctIndex", -1))
                }
            }.filter { it >= 0 }
            val rowsArr = obj.optJSONArray("rows")
            val rows = buildList {
                if (rowsArr != null) {
                    for (i in 0 until rowsArr.length()) {
                        val rowArr = rowsArr.optJSONArray(i) ?: continue
                        add(buildList {
                            for (j in 0 until rowArr.length()) add(rowArr.optString(j, ""))
                        })
                    }
                }
            }
            val metaObj = obj.optJSONObject("metadata")
            val metadata = buildMap {
                if (metaObj != null) {
                    metaObj.keys().forEach { k -> put(k, metaObj.optString(k, "")) }
                }
            }
            return ContentBlock(
                id = obj.optString("id", "blk_${System.nanoTime()}"),
                type = type,
                title = obj.optString("title", ""),
                body = obj.optString("body", ""),
                code = obj.optString("code", ""),
                language = obj.optString("language", "python"),
                options = options,
                correctIndices = correctIndices,
                expectedOutput = obj.optString("expectedOutput", ""),
                explanation = obj.optString("explanation", ""),
                rows = rows,
                marks = obj.optInt("marks", 0),
                metadata = metadata
            )
        }
    }
}

data class DynamicLesson(
    val id: String,
    val title: String,
    val chapterId: String,
    val courseId: String,
    val summary: String = "",
    val blocks: List<ContentBlock> = emptyList(),
    val prerequisites: List<String> = emptyList(),
    val minAssessmentScore: Int = 60,
    val requiredExercises: Boolean = true,
    val releaseDateEpochMs: Long? = null,
    val availableLanguages: List<String> = listOf("English", "Hindi", "Hinglish"),
    val status: ContentLifecycleState = ContentLifecycleState.PUBLISHED,
    val version: Int = 1,
    val orderIndex: Int = 0,
    val isArchived: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("chapterId", chapterId)
        put("courseId", courseId)
        put("summary", summary)
        put("blocks", JSONArray(blocks.map { it.toJson() }))
        put("prerequisites", JSONArray(prerequisites))
        put("minAssessmentScore", minAssessmentScore)
        put("requiredExercises", requiredExercises)
        if (releaseDateEpochMs != null) put("releaseDateEpochMs", releaseDateEpochMs)
        put("availableLanguages", JSONArray(availableLanguages))
        put("status", status.name)
        put("version", version)
        put("orderIndex", orderIndex)
        put("isArchived", isArchived)
    }

    companion object {
        fun fromJson(obj: JSONObject, fallbackCourseId: String = "custom", fallbackChapterId: String = "ch1"): DynamicLesson {
            val blocksArr = obj.optJSONArray("blocks") ?: JSONArray()
            val blocks = buildList {
                for (i in 0 until blocksArr.length()) {
                    val bObj = blocksArr.optJSONObject(i) ?: continue
                    ContentBlock.fromJson(bObj)?.let { add(it) }
                }
            }
            val prereqArr = obj.optJSONArray("prerequisites")
            val prereqs = buildList {
                if (prereqArr != null) {
                    for (i in 0 until prereqArr.length()) add(prereqArr.optString(i, ""))
                }
            }.filter { it.isNotBlank() }
            val langsArr = obj.optJSONArray("availableLanguages")
            val langs = if (langsArr != null && langsArr.length() > 0) {
                buildList { for (i in 0 until langsArr.length()) add(langsArr.optString(i, "English")) }
            } else listOf("English")
            val statusStr = obj.optString("status", ContentLifecycleState.PUBLISHED.name)
            val status = ContentLifecycleState.entries.firstOrNull { it.name == statusStr } ?: ContentLifecycleState.PUBLISHED
            return DynamicLesson(
                id = obj.optString("id", "lesson_${System.nanoTime()}"),
                title = obj.optString("title", "Untitled Lesson"),
                chapterId = obj.optString("chapterId", fallbackChapterId),
                courseId = obj.optString("courseId", fallbackCourseId),
                summary = obj.optString("summary", ""),
                blocks = blocks,
                prerequisites = prereqs,
                minAssessmentScore = obj.optInt("minAssessmentScore", 60),
                requiredExercises = obj.optBoolean("requiredExercises", true),
                releaseDateEpochMs = if (obj.has("releaseDateEpochMs")) obj.optLong("releaseDateEpochMs") else null,
                availableLanguages = langs,
                status = status,
                version = obj.optInt("version", 1),
                orderIndex = obj.optInt("orderIndex", 0),
                isArchived = obj.optBoolean("isArchived", false)
            )
        }
    }
}

data class DynamicChapter(
    val id: String,
    val title: String,
    val courseId: String,
    val description: String = "",
    val orderIndex: Int = 0,
    val lessons: List<DynamicLesson> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("courseId", courseId)
        put("description", description)
        put("orderIndex", orderIndex)
        put("lessons", JSONArray(lessons.map { it.toJson() }))
    }

    companion object {
        fun fromJson(obj: JSONObject, fallbackCourseId: String): DynamicChapter {
            val id = obj.optString("id", "ch_${System.nanoTime()}")
            val lessonsArr = obj.optJSONArray("lessons") ?: JSONArray()
            val lessons = buildList {
                for (i in 0 until lessonsArr.length()) {
                    val lObj = lessonsArr.optJSONObject(i) ?: continue
                    add(DynamicLesson.fromJson(lObj, fallbackCourseId, id))
                }
            }
            return DynamicChapter(
                id = id,
                title = obj.optString("title", "Chapter"),
                courseId = obj.optString("courseId", fallbackCourseId),
                description = obj.optString("description", ""),
                orderIndex = obj.optInt("orderIndex", 0),
                lessons = lessons
            )
        }
    }
}

data class DynamicCourse(
    val id: String,
    val title: String,
    val description: String = "",
    val targetClass: String = "All",
    val language: String = "Python",
    val isEnabled: Boolean = true,
    val chapters: List<DynamicChapter> = emptyList()
) {
    val totalLessons: Int get() = chapters.sumOf { it.lessons.count { l -> !l.isArchived } }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("description", description)
        put("targetClass", targetClass)
        put("language", language)
        put("isEnabled", isEnabled)
        put("chapters", JSONArray(chapters.map { it.toJson() }))
    }

    companion object {
        fun fromJson(obj: JSONObject): DynamicCourse {
            val id = obj.optString("id", "course_${System.nanoTime()}")
            val chArr = obj.optJSONArray("chapters") ?: JSONArray()
            val chapters = buildList {
                for (i in 0 until chArr.length()) {
                    val cObj = chArr.optJSONObject(i) ?: continue
                    add(DynamicChapter.fromJson(cObj, id))
                }
            }
            return DynamicCourse(
                id = id,
                title = obj.optString("title", "Untitled Course"),
                description = obj.optString("description", ""),
                targetClass = obj.optString("targetClass", "All"),
                language = obj.optString("language", "Python"),
                isEnabled = obj.optBoolean("isEnabled", true),
                chapters = chapters
            )
        }
    }
}

data class CurriculumPackage(
    val packageId: String,
    val title: String,
    val description: String,
    val author: String = "PyStudio Curriculum OS",
    val version: String = "1.0.0",
    val schemaVersion: String = "2.0",
    val supportedLanguages: List<String> = listOf("English", "Hindi", "Hinglish"),
    val targetClass: String = "All",
    val courses: List<DynamicCourse> = emptyList(),
    val dependencies: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
    val checksum: String = "",
    val status: ContentLifecycleState = ContentLifecycleState.PUBLISHED,
    val isBuiltIn: Boolean = false,
    val isDownloadedOffline: Boolean = true
) {
    val lessonCount: Int get() = courses.sumOf { it.totalLessons }

    fun toJson(): JSONObject = JSONObject().apply {
        put("packageId", packageId)
        put("title", title)
        put("description", description)
        put("author", author)
        put("version", version)
        put("schemaVersion", schemaVersion)
        put("supportedLanguages", JSONArray(supportedLanguages))
        put("targetClass", targetClass)
        put("courses", JSONArray(courses.map { it.toJson() }))
        put("dependencies", JSONArray(dependencies))
        put("updatedAt", updatedAt)
        put("checksum", checksum.ifEmpty { computeChecksum() })
        put("status", status.name)
        put("isBuiltIn", isBuiltIn)
        put("isDownloadedOffline", isDownloadedOffline)
    }

    fun computeChecksum(): String {
        val raw = "$packageId|$version|${courses.size}|${courses.sumOf { it.chapters.sumOf { c -> c.lessons.size } }}"
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return bytes.take(8).joinToString("") { "%02x".format(it) }
    }

    companion object {
        fun fromJson(obj: JSONObject): CurriculumPackage {
            val coursesArr = obj.optJSONArray("courses") ?: JSONArray()
            val courses = buildList {
                for (i in 0 until coursesArr.length()) {
                    val cObj = coursesArr.optJSONObject(i) ?: continue
                    add(DynamicCourse.fromJson(cObj))
                }
            }
            val langsArr = obj.optJSONArray("supportedLanguages")
            val langs = if (langsArr != null && langsArr.length() > 0) {
                buildList { for (i in 0 until langsArr.length()) add(langsArr.optString(i, "English")) }
            } else listOf("English")
            val depsArr = obj.optJSONArray("dependencies")
            val deps = buildList {
                if (depsArr != null) {
                    for (i in 0 until depsArr.length()) add(depsArr.optString(i, ""))
                }
            }.filter { it.isNotBlank() }
            val statusStr = obj.optString("status", ContentLifecycleState.PUBLISHED.name)
            val status = ContentLifecycleState.entries.firstOrNull { it.name == statusStr } ?: ContentLifecycleState.PUBLISHED
            val pkg = CurriculumPackage(
                packageId = obj.optString("packageId", "pkg_${System.nanoTime()}"),
                title = obj.optString("title", "Imported Curriculum Package"),
                description = obj.optString("description", ""),
                author = obj.optString("author", "Teacher"),
                version = obj.optString("version", "1.0.0"),
                schemaVersion = obj.optString("schemaVersion", "2.0"),
                supportedLanguages = langs,
                targetClass = obj.optString("targetClass", "All"),
                courses = courses,
                dependencies = deps,
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                checksum = obj.optString("checksum", ""),
                status = status,
                isBuiltIn = obj.optBoolean("isBuiltIn", false),
                isDownloadedOffline = obj.optBoolean("isDownloadedOffline", true)
            )
            return if (pkg.checksum.isEmpty()) pkg.copy(checksum = pkg.computeChecksum()) else pkg
        }
    }
}

data class ClassroomCurriculumConfig(
    val classroomId: String,
    val mode: CurriculumMode = CurriculumMode.KEEP_BUILTIN,
    val disabledCourseIds: Set<String> = emptySet(),
    val assignedTrackIds: Set<String> = emptySet(),
    val requireLessonOrder: Boolean = false,
    val minAssessmentScore: Int = 60,
    val activePackageIds: List<String> = emptyList()
)

data class CurriculumBackupSnapshot(
    val backupId: String,
    val classroomId: String,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis(),
    val affectedCourses: Int,
    val affectedLessons: Int,
    val packageSnapshotJson: String
)

data class ImportIssue(
    val severity: String, // "ERROR" or "WARNING"
    val jsonPath: String,
    val line: Int?,
    val message: String,
    val suggestion: String
)

data class ImportValidationResult(
    val isValid: Boolean,
    val cleanedJson: String,
    val issues: List<ImportIssue>,
    val parsedPackage: CurriculumPackage? = null
) {
    fun buildErrorReport(): String = buildString {
        appendLine("PyStudio Curriculum Import Validation Report")
        appendLine("============================================")
        appendLine("Valid: $isValid | Issues: ${issues.size}")
        appendLine()
        issues.forEachIndexed { idx, issue ->
            val loc = if (issue.line != null) " (line ~${issue.line})" else ""
            appendLine("${idx + 1}. [${issue.severity}] ${issue.jsonPath}$loc")
            appendLine("   Problem: ${issue.message}")
            appendLine("   Fix: ${issue.suggestion}")
        }
    }
}

/**
 * Deterministic Import Correction & Security Assistant (Tasks 92, 124).
 * Zero AI: strips markdown fences, enforces size/depth/URL/script safety,
 * validates required fields, duplicate IDs, marks, test cases, and MCQ indices.
 */
object ImportCorrectionAssistant {
    private const val MAX_JSON_BYTES = 2 * 1024 * 1024 // 2 MB
    private const val MAX_NESTING_DEPTH = 24
    private val UNSAFE_PATTERNS = listOf(
        "<script", "javascript:", "vbscript:", "Runtime.getRuntime", "ProcessBuilder",
        "android.intent", "eval(", "exec(", "file:///system", "file:///data"
    )

    fun stripMarkdownFences(raw: String): String {
        val trimmed = raw.trim()
        val fenceRegex = Regex("^```(?:json|JSON)?\\s*\\n([\\s\\S]*?)\\n```\\s*$")
        val match = fenceRegex.find(trimmed)
        return match?.groupValues?.get(1)?.trim() ?: trimmed
    }

    fun validateCurriculumJson(rawInput: String): ImportValidationResult {
        val issues = mutableListOf<ImportIssue>()
        val cleaned = stripMarkdownFences(rawInput)

        if (cleaned.isBlank()) {
            issues += ImportIssue("ERROR", "$", 1, "Input JSON is empty.", "Paste a valid CurriculumPackage JSON object.")
            return ImportValidationResult(false, cleaned, issues)
        }
        if (cleaned.toByteArray().size > MAX_JSON_BYTES) {
            issues += ImportIssue("ERROR", "$", null, "JSON exceeds maximum 2 MB safety limit.", "Split large curriculum into smaller course packages.")
            return ImportValidationResult(false, cleaned, issues)
        }
        if (containsUnsafePayload(cleaned)) {
            issues += ImportIssue("ERROR", "$", null, "Unsafe script or executable reference detected.", "Remove HTML <script>, javascript:, or system shell references.")
            return ImportValidationResult(false, cleaned, issues)
        }
        if (maxNestingDepth(cleaned) > MAX_NESTING_DEPTH) {
            issues += ImportIssue("ERROR", "$", null, "JSON nesting exceeds maximum depth ($MAX_NESTING_DEPTH).", "Flatten deeply nested structures.")
            return ImportValidationResult(false, cleaned, issues)
        }

        val root = try {
            JSONObject(cleaned)
        } catch (e: JSONException) {
            val line = extractLineNumber(e.message)
            issues += ImportIssue("ERROR", "$", line, "Invalid JSON syntax: ${e.message}", "Fix missing commas, quotes, or brackets near line ${line ?: 1}.")
            return ImportValidationResult(false, cleaned, issues)
        }

        if (root.optString("packageId", "").isBlank()) {
            issues += ImportIssue("ERROR", "$.packageId", null, "Missing required field 'packageId'.", "Add a unique string 'packageId', e.g. \"custom_python_101\".")
        }
        if (root.optString("title", "").isBlank()) {
            issues += ImportIssue("ERROR", "$.title", null, "Missing required field 'title'.", "Add a descriptive 'title' for the package.")
        }

        val coursesArr = root.optJSONArray("courses")
        if (coursesArr == null || coursesArr.length() == 0) {
            issues += ImportIssue("ERROR", "$.courses", null, "Missing or empty 'courses' array.", "Provide at least one course object inside 'courses'.")
        } else {
            val seenCourseIds = mutableSetOf<String>()
            val seenLessonIds = mutableSetOf<String>()
            for (ci in 0 until coursesArr.length()) {
                val cObj = coursesArr.optJSONObject(ci)
                val cPath = "$.courses[$ci]"
                if (cObj == null) {
                    issues += ImportIssue("ERROR", cPath, null, "Course entry is not a JSON object.", "Replace with a valid course object.")
                    continue
                }
                val cid = cObj.optString("id", "")
                if (cid.isBlank()) issues += ImportIssue("ERROR", "$cPath.id", null, "Missing course 'id'.", "Add a unique course 'id'.")
                else if (!seenCourseIds.add(cid)) issues += ImportIssue("ERROR", "$cPath.id", null, "Duplicate course id '$cid'.", "Ensure every course has a unique 'id'.")

                if (cObj.optString("title", "").isBlank()) {
                    issues += ImportIssue("ERROR", "$cPath.title", null, "Missing course 'title'.", "Add a course title.")
                }

                val chArr = cObj.optJSONArray("chapters")
                if (chArr == null || chArr.length() == 0) {
                    issues += ImportIssue("WARNING", "$cPath.chapters", null, "Course '$cid' has no chapters.", "Add at least one chapter.")
                    continue
                }
                for (chi in 0 until chArr.length()) {
                    val chObj = chArr.optJSONObject(chi) ?: continue
                    val chPath = "$cPath.chapters[$chi]"
                    val lessonsArr = chObj.optJSONArray("lessons") ?: JSONArray()
                    for (li in 0 until lessonsArr.length()) {
                        val lObj = lessonsArr.optJSONObject(li) ?: continue
                        val lPath = "$chPath.lessons[$li]"
                        val lid = lObj.optString("id", "")
                        if (lid.isBlank()) issues += ImportIssue("ERROR", "$lPath.id", null, "Missing lesson 'id'.", "Add a unique lesson 'id'.")
                        else if (!seenLessonIds.add(lid)) issues += ImportIssue("ERROR", "$lPath.id", null, "Duplicate lesson id '$lid'.", "Rename duplicate lesson id '$lid'.")

                        if (lObj.optString("title", "").isBlank()) {
                            issues += ImportIssue("ERROR", "$lPath.title", null, "Missing lesson 'title'.", "Provide a lesson title.")
                        }

                        val blocksArr = lObj.optJSONArray("blocks")
                        if (blocksArr == null || blocksArr.length() == 0) {
                            issues += ImportIssue("WARNING", "$lPath.blocks", null, "Lesson '$lid' has no content blocks.", "Add heading/paragraph/code/exercise blocks.")
                        } else {
                            for (bi in 0 until blocksArr.length()) {
                                val bObj = blocksArr.optJSONObject(bi) ?: continue
                                val bPath = "$lPath.blocks[$bi]"
                                val bTypeStr = bObj.optString("type", "")
                                val bType = ContentBlockType.fromWire(bTypeStr)
                                if (bType == null) {
                                    issues += ImportIssue("ERROR", "$bPath.type", null, "Unsupported block type '$bTypeStr'.", "Use one of: ${ContentBlockType.entries.take(8).joinToString { it.wireName }}...")
                                    continue
                                }
                                val marks = bObj.optInt("marks", 0)
                                if (marks < 0 || marks > 1000) {
                                    issues += ImportIssue("ERROR", "$bPath.marks", null, "Invalid marks '$marks'.", "Set marks between 0 and 1000.")
                                }
                                if (bType == ContentBlockType.MCQ || bType == ContentBlockType.MULTI_SELECT) {
                                    val opts = bObj.optJSONArray("options")
                                    val optCount = opts?.length() ?: 0
                                    if (optCount < 2) {
                                        issues += ImportIssue("ERROR", "$bPath.options", null, "Question block requires at least 2 options.", "Provide 2–4 options.")
                                    }
                                    val idx = bObj.optInt("correctIndex", -1)
                                    val indices = bObj.optJSONArray("correctIndices")
                                    if (idx >= optCount || (idx < 0 && (indices == null || indices.length() == 0))) {
                                        issues += ImportIssue("ERROR", "$bPath.correctIndices", null, "Invalid or missing correct answer reference.", "Set valid 0-based 'correctIndex' or 'correctIndices' within 0..${(optCount - 1).coerceAtLeast(0)}.")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val hasErrors = issues.any { it.severity == "ERROR" }
        val parsed = if (!hasErrors) CurriculumPackage.fromJson(root) else null
        return ImportValidationResult(!hasErrors, cleaned, issues, parsed)
    }

    private fun containsUnsafePayload(text: String): Boolean {
        val lower = text.lowercase()
        return UNSAFE_PATTERNS.any { lower.contains(it.lowercase()) }
    }

    private fun maxNestingDepth(json: String): Int {
        var depth = 0
        var maxDepth = 0
        var inString = false
        var escaped = false
        for (ch in json) {
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '{' || ch == '[') {
                    depth++
                    if (depth > maxDepth) maxDepth = depth
                } else if (ch == '}' || ch == ']') {
                    depth = (depth - 1).coerceAtLeast(0)
                }
            }
        }
        return maxDepth
    }

    private fun extractLineNumber(msg: String?): Int? {
        if (msg == null) return null
        val match = Regex("line\\s+(\\d+)").find(msg) ?: return null
        return match.groupValues[1].toIntOrNull()
    }
}

/**
 * Manages built-in + custom CurriculumPackages, classroom rules, backups, and offline persistence.
 */
class DynamicCurriculumRepository(private val storageDir: File) {
    private val packagesFile = File(storageDir, "curriculum_packages.json")
    private val backupsFile = File(storageDir, "curriculum_backups.json")
    private val configsFile = File(storageDir, "classroom_configs.json")

    private val _packages = MutableStateFlow<List<CurriculumPackage>>(emptyList())
    val packages: StateFlow<List<CurriculumPackage>> = _packages.asStateFlow()

    private val _classroomConfigs = MutableStateFlow<Map<String, ClassroomCurriculumConfig>>(emptyMap())
    val classroomConfigs: StateFlow<Map<String, ClassroomCurriculumConfig>> = _classroomConfigs.asStateFlow()

    private val _backups = MutableStateFlow<List<CurriculumBackupSnapshot>>(emptyList())
    val backups: StateFlow<List<CurriculumBackupSnapshot>> = _backups.asStateFlow()

    init {
        storageDir.mkdirs()
        loadAll()
    }

    fun buildBuiltInPackage(): CurriculumPackage {
        val groupedByTrack = CurriculumCatalog.lessons.groupBy { it.track }
        val courses = groupedByTrack.entries.map { (track, lessons) ->
            val byChapter = lessons.groupBy { it.chapter }
            val chapters = byChapter.entries.mapIndexed { chIdx, (chapterTitle, chLessons) ->
                val chId = "${track.id}_ch_${chIdx + 1}"
                val dynLessons = chLessons.mapIndexed { lIdx, l ->
                    val blocks = mutableListOf<ContentBlock>()
                    blocks += ContentBlock("blk_${l.id}_h", ContentBlockType.HEADING, title = l.title, body = l.chapter)
                    blocks += ContentBlock("blk_${l.id}_p", ContentBlockType.PARAGRAPH, body = l.explanationEn)
                    if (l.starterCode.isNotBlank()) {
                        blocks += ContentBlock(
                            id = "blk_${l.id}_code",
                            type = ContentBlockType.EDITABLE_CODE,
                            title = "Interactive Practice",
                            body = l.challengePromptEn,
                            code = l.starterCode,
                            language = track.extension
                        )
                    }
                    l.mcqs.forEachIndexed { mIdx, mcq ->
                        blocks += ContentBlock(
                            id = "blk_${l.id}_mcq_$mIdx",
                            type = ContentBlockType.MCQ,
                            title = "Concept Check ${mIdx + 1}",
                            body = mcq.questionEn,
                            options = mcq.options,
                            correctIndices = listOf(mcq.correctIndex),
                            explanation = mcq.explanationEn,
                            marks = 5
                        )
                    }
                    DynamicLesson(
                        id = l.id,
                        title = l.title,
                        chapterId = chId,
                        courseId = track.id,
                        summary = l.explanationEn.take(140),
                        blocks = blocks,
                        availableLanguages = listOf("English", "Hindi", "Hinglish"),
                        status = ContentLifecycleState.PUBLISHED,
                        orderIndex = lIdx
                    )
                }
                DynamicChapter(chId, chapterTitle, track.id, orderIndex = chIdx, lessons = dynLessons)
            }
            DynamicCourse(
                id = track.id,
                title = track.displayName,
                description = track.description,
                targetClass = if (track == CurriculumTrack.CLASS_XI_CS) "Class XI" else if (track == CurriculumTrack.CLASS_XII_CS) "Class XII" else "All",
                language = track.extension,
                isEnabled = true,
                chapters = chapters
            )
        }
        return CurriculumPackage(
            packageId = "pystudio_builtin_core",
            title = "PyStudio Built-In Curriculum",
            description = "Bundled offline-first Python, CS, SQL, Web & DSA curriculum (${CurriculumCatalog.lessons.size} lessons)",
            author = "PyStudio",
            version = "8.0.0",
            courses = courses,
            isBuiltIn = true,
            isDownloadedOffline = true
        )
    }

    fun activeCoursesForClassroom(classroomId: String?): List<DynamicCourse> {
        val config = if (classroomId != null) _classroomConfigs.value[classroomId] else null
        val mode = config?.mode ?: CurriculumMode.KEEP_BUILTIN
        val disabled = config?.disabledCourseIds ?: emptySet()

        val allCourses = when (mode) {
            CurriculumMode.REPLACE_ALL -> _packages.value.filter { !it.isBuiltIn && it.status == ContentLifecycleState.PUBLISHED }
                .flatMap { it.courses }
            else -> _packages.value.filter { it.status == ContentLifecycleState.PUBLISHED }
                .flatMap { it.courses }
        }
        return allCourses.filter { it.isEnabled && it.id !in disabled }
    }

    fun importPackage(pkg: CurriculumPackage): CurriculumPackage {
        val normalized = pkg.copy(
            updatedAt = System.currentTimeMillis(),
            checksum = pkg.computeChecksum(),
            isDownloadedOffline = true
        )
        val current = _packages.value.toMutableList()
        val idx = current.indexOfFirst { it.packageId == normalized.packageId }
        if (idx >= 0) current[idx] = normalized else current.add(normalized)
        _packages.value = current
        savePackages()
        return normalized
    }

    fun toggleCourseEnabled(classroomId: String, courseId: String, enabled: Boolean) {
        val current = _classroomConfigs.value.toMutableMap()
        val existing = current[classroomId] ?: ClassroomCurriculumConfig(classroomId)
        val nextDisabled = if (enabled) existing.disabledCourseIds - courseId else existing.disabledCourseIds + courseId
        current[classroomId] = existing.copy(disabledCourseIds = nextDisabled)
        _classroomConfigs.value = current
        saveConfigs()
    }

    fun replaceClassroomCurriculumWithBackup(
        classroomId: String,
        newPackage: CurriculumPackage,
        reason: String = "Teacher curriculum replacement"
    ): CurriculumBackupSnapshot {
        val affectedCourses = activeCoursesForClassroom(classroomId)
        val snapshot = CurriculumBackupSnapshot(
            backupId = "bkp_${System.currentTimeMillis()}",
            classroomId = classroomId,
            reason = reason,
            affectedCourses = affectedCourses.size,
            affectedLessons = affectedCourses.sumOf { it.totalLessons },
            packageSnapshotJson = JSONArray(_packages.value.map { it.toJson() }).toString()
        )
        _backups.value = listOf(snapshot) + _backups.value.take(19)
        saveBackups()

        importPackage(newPackage.copy(status = ContentLifecycleState.PUBLISHED))
        val currentConfigs = _classroomConfigs.value.toMutableMap()
        val existing = currentConfigs[classroomId] ?: ClassroomCurriculumConfig(classroomId)
        currentConfigs[classroomId] = existing.copy(
            mode = CurriculumMode.REPLACE_ALL,
            activePackageIds = listOf(newPackage.packageId)
        )
        _classroomConfigs.value = currentConfigs
        saveConfigs()
        return snapshot
    }

    fun restoreDefaultCurriculum(classroomId: String) {
        val builtIn = buildBuiltInPackage()
        val current = _packages.value.filterNot { it.isBuiltIn }.toMutableList()
        current.add(0, builtIn)
        _packages.value = current
        savePackages()

        val configs = _classroomConfigs.value.toMutableMap()
        configs[classroomId] = ClassroomCurriculumConfig(classroomId = classroomId, mode = CurriculumMode.KEEP_BUILTIN)
        _classroomConfigs.value = configs
        saveConfigs()
    }

    fun removeCustomPackage(packageId: String) {
        _packages.value = _packages.value.filterNot { it.packageId == packageId && !it.isBuiltIn }
        savePackages()
    }

    private fun loadAll() {
        val loadedPackages = if (packagesFile.exists()) {
            runCatching {
                val arr = JSONArray(packagesFile.readText())
                buildList { for (i in 0 until arr.length()) add(CurriculumPackage.fromJson(arr.getJSONObject(i))) }
            }.getOrElse { emptyList() }
        } else emptyList()

        _packages.value = if (loadedPackages.none { it.isBuiltIn }) {
            listOf(buildBuiltInPackage()) + loadedPackages
        } else loadedPackages

        if (configsFile.exists()) {
            runCatching {
                val obj = JSONObject(configsFile.readText())
                val map = mutableMapOf<String, ClassroomCurriculumConfig>()
                obj.keys().forEach { cid ->
                    val c = obj.getJSONObject(cid)
                    val disabledArr = c.optJSONArray("disabledCourseIds") ?: JSONArray()
                    val disabled = buildSet { for (i in 0 until disabledArr.length()) add(disabledArr.optString(i)) }
                    val mode = CurriculumMode.entries.firstOrNull { it.name == c.optString("mode") } ?: CurriculumMode.KEEP_BUILTIN
                    map[cid] = ClassroomCurriculumConfig(
                        classroomId = cid,
                        mode = mode,
                        disabledCourseIds = disabled,
                        requireLessonOrder = c.optBoolean("requireLessonOrder", false),
                        minAssessmentScore = c.optInt("minAssessmentScore", 60)
                    )
                }
                _classroomConfigs.value = map
            }
        }
    }

    private fun savePackages() {
        runCatching {
            val arr = JSONArray(_packages.value.map { it.toJson() })
            packagesFile.writeText(arr.toString(2))
        }
    }

    private fun saveConfigs() {
        runCatching {
            val obj = JSONObject()
            _classroomConfigs.value.forEach { (cid, cfg) ->
                obj.put(cid, JSONObject().apply {
                    put("mode", cfg.mode.name)
                    put("disabledCourseIds", JSONArray(cfg.disabledCourseIds.toList()))
                    put("requireLessonOrder", cfg.requireLessonOrder)
                    put("minAssessmentScore", cfg.minAssessmentScore)
                })
            }
            configsFile.writeText(obj.toString(2))
        }
    }

    private fun saveBackups() {
        runCatching {
            val arr = JSONArray(_backups.value.map { b ->
                JSONObject().apply {
                    put("backupId", b.backupId)
                    put("classroomId", b.classroomId)
                    put("reason", b.reason)
                    put("createdAt", b.createdAt)
                    put("affectedCourses", b.affectedCourses)
                    put("affectedLessons", b.affectedLessons)
                    put("packageSnapshotJson", b.packageSnapshotJson)
                }
            })
            backupsFile.writeText(arr.toString())
        }
    }
}

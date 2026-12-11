package com.example.core.curriculum

import android.database.sqlite.SQLiteDatabase
import com.example.core.runtime.PyEvaluator
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TestCaseOutcome(
    val label: String,
    val passed: Boolean,
    val detail: String
)

data class AssessmentResult(
    val passed: Boolean,
    val score: Int,
    val output: String,
    val feedback: String,
    val caseOutcomes: List<TestCaseOutcome>
)

/**
 * Genuine multi-modal assessment engine:
 * - Executes Python solutions against multiple test cases using the real offline PyEvaluator
 * - Executes SQL solutions against a real in-memory SQLiteDatabase seeded with test tables
 * - Validates HTML5 / CSS3 / JavaScript structure with non-empty structural checks
 */
object AssessmentEngine {

    suspend fun evaluateLesson(
        lesson: CurriculumLesson,
        submittedCode: String,
        workingDir: File
    ): AssessmentResult = withContext(Dispatchers.Default) {
        if (submittedCode.isBlank()) {
            return@withContext AssessmentResult(
                passed = false,
                score = 0,
                output = "",
                feedback = "Write your solution before running verification.",
                caseOutcomes = emptyList()
            )
        }

        when (lesson.verificationKind) {
            VerificationKind.PYTHON_EXECUTION -> evaluatePython(lesson, submittedCode, workingDir)
            VerificationKind.SQL_EXECUTION -> evaluateSql(lesson, submittedCode)
            VerificationKind.WEB_STRUCTURE -> evaluateWebStructure(lesson, submittedCode)
        }
    }

    private suspend fun evaluatePython(
        lesson: CurriculumLesson,
        submittedCode: String,
        workingDir: File
    ): AssessmentResult {
        val outcomes = mutableListOf<TestCaseOutcome>()
        var firstOutput = ""

        for ((index, tc) in lesson.testCases.withIndex()) {
            val outBuf = StringBuilder()
            val errBuf = StringBuilder()
            var inputCursor = 0
            val sourceToRun = if (tc.appendedPythonCheck.isNotBlank()) {
                submittedCode + "\n" + tc.appendedPythonCheck
            } else {
                submittedCode
            }

            try {
                val evaluator = PyEvaluator(
                    workingDir = workingDir,
                    onStdout = { outBuf.append(it) },
                    onStderr = { errBuf.append(it) },
                    onInput = {
                        val next = tc.stdinLines.getOrNull(inputCursor) ?: "PyStudio"
                        inputCursor++
                        next
                    }
                )
                evaluator.executeSource(sourceToRun, lesson.fileName)
            } catch (t: Throwable) {
                errBuf.append(t.message ?: t::class.simpleName ?: "Runtime error")
            }

            val stdout = outBuf.toString().trim()
            val stderr = errBuf.toString().trim()
            if (index == 0) {
                firstOutput = buildString {
                    if (stdout.isNotEmpty()) append(stdout)
                    if (stderr.isNotEmpty()) {
                        if (isNotEmpty()) append("\n")
                        append(stderr)
                    }
                }.ifBlank { "(no output)" }
            }

            val exactOk = tc.expectedExactTrimmed == null ||
                stdout.replace("\r\n", "\n").trim() == tc.expectedExactTrimmed.trim()
            val containsOk = tc.expectedOutputContains.all { expected ->
                stdout.contains(expected)
            }
            val casePassed = stderr.isEmpty() && exactOk && containsOk
            val detail = when {
                stderr.isNotEmpty() -> stderr.lines().firstOrNull().orEmpty()
                casePassed -> "Passed"
                tc.expectedExactTrimmed != null -> "Expected '${tc.expectedExactTrimmed}', got '$stdout'"
                else -> {
                    val missing = tc.expectedOutputContains.filterNot { stdout.contains(it) }
                    "Missing expected output: ${missing.joinToString(", ")}"
                }
            }
            outcomes += TestCaseOutcome(tc.label, casePassed, detail)
        }

        val passedCount = outcomes.count { it.passed }
        val allPassed = outcomes.isNotEmpty() && passedCount == outcomes.size
        val score = if (outcomes.isEmpty()) 0 else ((passedCount * 100) / outcomes.size)
        val feedback = if (allPassed) {
            "All $passedCount/${outcomes.size} real execution test cases passed!"
        } else {
            "$passedCount/${outcomes.size} tests passed. Check the failed case below or review the hint."
        }
        return AssessmentResult(
            passed = allPassed,
            score = score,
            output = firstOutput,
            feedback = feedback,
            caseOutcomes = outcomes
        )
    }

    private fun evaluateSql(
        lesson: CurriculumLesson,
        submittedSql: String
    ): AssessmentResult {
        val outcomes = mutableListOf<TestCaseOutcome>()
        var previewOutput = ""

        for ((idx, tc) in lesson.testCases.withIndex()) {
            val db = SQLiteDatabase.create(null)
            try {
                tc.sqlSeedStatements.forEach { stmt ->
                    if (stmt.isNotBlank()) db.execSQL(stmt)
                }

                val cleaned = submittedSql.trim().trimEnd(';')
                val rowsText = StringBuilder()
                db.rawQuery(cleaned, null).use { cursor ->
                    val cols = cursor.columnNames
                    rowsText.append(cols.joinToString(" | ")).append("\n")
                    while (cursor.moveToNext()) {
                        val rowVals = (0 until cursor.columnCount).map { colIdx ->
                            cursor.getString(colIdx) ?: "NULL"
                        }
                        rowsText.append(rowVals.joinToString(" | ")).append("\n")
                    }
                }
                val resultStr = rowsText.toString().trim()
                if (idx == 0) previewOutput = resultStr.ifBlank { "(0 rows)" }

                val missing = tc.expectedOutputContains.filterNot { expected ->
                    resultStr.contains(expected, ignoreCase = true)
                }
                val ok = missing.isEmpty()
                outcomes += TestCaseOutcome(
                    label = tc.label,
                    passed = ok,
                    detail = if (ok) "Query output verified on SQLite" else "Missing values: ${missing.joinToString(", ")}"
                )
            } catch (t: Throwable) {
                val err = t.message ?: "SQL execution error"
                if (idx == 0) previewOutput = "SQLite Error: $err"
                outcomes += TestCaseOutcome(tc.label, false, err)
            } finally {
                runCatching { db.close() }
            }
        }

        val passedCount = outcomes.count { it.passed }
        val allPassed = outcomes.isNotEmpty() && passedCount == outcomes.size
        val score = if (outcomes.isEmpty()) 0 else ((passedCount * 100) / outcomes.size)
        return AssessmentResult(
            passed = allPassed,
            score = score,
            output = previewOutput,
            feedback = if (allPassed) {
                "SQL query executed cleanly on SQLite and matched expected rows!"
            } else {
                "Query did not match expected rows. Review column names, WHERE filter, or ORDER BY."
            },
            caseOutcomes = outcomes
        )
    }

    private fun evaluateWebStructure(
        lesson: CurriculumLesson,
        submittedCode: String
    ): AssessmentResult {
        val outcomes = lesson.testCases.map { tc ->
            val missing = tc.requiredWebPatterns.filterNot { pattern ->
                submittedCode.contains(pattern, ignoreCase = true)
            }
            val ok = missing.isEmpty()
            TestCaseOutcome(
                label = tc.label,
                passed = ok,
                detail = if (ok) "All required constructs verified" else "Missing: ${missing.joinToString(", ")}"
            )
        }
        val passedCount = outcomes.count { it.passed }
        val allPassed = outcomes.isNotEmpty() && passedCount == outcomes.size
        val score = if (outcomes.isEmpty()) 0 else ((passedCount * 100) / outcomes.size)
        return AssessmentResult(
            passed = allPassed,
            score = score,
            output = if (allPassed) {
                "Structure verified (${lesson.track.displayName}). Open in Editor to live-preview in PyStudio Browser."
            } else {
                outcomes.filterNot { it.passed }.joinToString("\n") { "${it.label}: ${it.detail}" }
            },
            feedback = if (allPassed) {
                "Great work! All ${lesson.track.displayName} checks passed."
            } else {
                "Some required ${lesson.track.displayName} elements are missing."
            },
            caseOutcomes = outcomes
        )
    }
}

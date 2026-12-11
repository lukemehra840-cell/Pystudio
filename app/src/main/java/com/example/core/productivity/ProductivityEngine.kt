package com.example.core.productivity

import com.example.core.firebase.CloudClassroomAssignment
import com.example.core.firebase.CloudSubmission
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Unified Academic Productivity OS (Tasks 99–104).
 * Connects classroom assignments, submissions, timetable, personal tasks,
 * Smart Academic Inbox, and Focus Workspace.
 */

enum class AcademicInboxCategory(val label: String) {
    NEW("New"),
    DUE_SOON("Due Soon"),
    IN_PROGRESS("In Progress"),
    NEEDS_CORRECTION("Needs Correction"),
    AWAITING_FEEDBACK("Awaiting Feedback"),
    COMPLETED("Completed"),
    ARCHIVED("Archived")
}

enum class FocusActivityMode(val label: String) {
    LEARN_LESSON("Learn a Lesson"),
    COMPLETE_ASSIGNMENT("Complete an Assignment"),
    WRITE_PROGRAM("Write a Program"),
    REVISE_CHAPTER("Revise a Chapter"),
    PREPARE_TEST("Prepare for a Test"),
    WORK_ON_PROJECT("Work on a Project")
}

data class AcademicInboxItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: AcademicInboxCategory,
    val deadlineEpochMs: Long? = null,
    val importance: Int = 2, // 1=Low, 2=Normal, 3=High
    val sourceType: String, // "assignment", "lesson", "practical", "personal"
    val sourceId: String
) {
    val priorityScore: Long
        get() {
            val base = importance * 1_000_000L
            val urgency = if (deadlineEpochMs != null) {
                val hoursLeft = ((deadlineEpochMs - System.currentTimeMillis()) / 3_600_000L).coerceIn(-100L, 500L)
                (500L - hoursLeft) * 1_000L
            } else 0L
            return base + urgency
        }
}

data class TimetableEntry(
    val id: String,
    val day: String,
    val startTime: String,
    val endTime: String,
    val subject: String,
    val topic: String = "",
    val classroomId: String = ""
)

data class PersonalTaskItem(
    val id: String,
    val title: String,
    val notes: String = "",
    val completed: Boolean = false,
    val orderIndex: Int = 0
)

object TimetableImporter {
    fun parseCsv(csvText: String, classroomId: String): List<TimetableEntry> {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()
        val dataLines = if (lines.first().lowercase().startsWith("day")) lines.drop(1) else lines
        return dataLines.mapIndexedNotNull { idx, line ->
            val parts = line.split(",").map { it.trim() }
            if (parts.size < 4) return@mapIndexedNotNull null
            TimetableEntry(
                id = "tt_csv_${idx}_${System.nanoTime()}",
                day = parts[0],
                startTime = parts[1],
                endTime = parts[2],
                subject = parts[3],
                topic = parts.getOrElse(4) { "" },
                classroomId = classroomId
            )
        }
    }

    fun parseJson(jsonText: String, classroomId: String): List<TimetableEntry> {
        val trimmed = jsonText.trim()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).optJSONArray("entries") ?: JSONArray()
        }
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    TimetableEntry(
                        id = "tt_json_${i}_${System.nanoTime()}",
                        day = o.optString("day", "Monday"),
                        startTime = o.optString("startTime", "09:00"),
                        endTime = o.optString("endTime", "09:45"),
                        subject = o.optString("subject", "Python"),
                        topic = o.optString("topic", ""),
                        classroomId = classroomId
                    )
                )
            }
        }
    }
}

class ProductivityRepository {
    private val _timetable = MutableStateFlow(defaultTimetable())
    val timetable: StateFlow<List<TimetableEntry>> = _timetable.asStateFlow()

    private val _personalTasks = MutableStateFlow<List<PersonalTaskItem>>(
        listOf(
            PersonalTaskItem("pt_1", "Revise Python Loops & Lists", "Focus on range() and slicing", false, 0),
            PersonalTaskItem("pt_2", "Finish Practical Record #1", "Export A4 PDF after running code", false, 1)
        )
    )
    val personalTasks: StateFlow<List<PersonalTaskItem>> = _personalTasks.asStateFlow()

    fun buildSmartInbox(
        assignments: List<CloudClassroomAssignment>,
        submissions: List<CloudSubmission>
    ): List<AcademicInboxItem> {
        val subByAssignment = submissions.associateBy { it.assignmentId }
        val items = assignments.map { a ->
            val sub = subByAssignment[a.id]
            val isUrgentDue = a.dueLabel.contains("today", ignoreCase = true) ||
                a.dueLabel.contains("tomorrow", ignoreCase = true)
            val category = when {
                sub != null && sub.status.equals("graded", ignoreCase = true) -> AcademicInboxCategory.COMPLETED
                sub != null && sub.status.equals("returned", ignoreCase = true) -> AcademicInboxCategory.NEEDS_CORRECTION
                sub != null -> AcademicInboxCategory.AWAITING_FEEDBACK
                isUrgentDue -> AcademicInboxCategory.DUE_SOON
                else -> AcademicInboxCategory.NEW
            }
            AcademicInboxItem(
                id = "inbox_${a.id}",
                title = a.title,
                subtitle = "${a.assignmentType} • ${a.maxMarks} marks • ${a.dueLabel}",
                category = category,
                deadlineEpochMs = null,
                importance = if (category == AcademicInboxCategory.DUE_SOON || category == AcademicInboxCategory.NEEDS_CORRECTION) 3 else 2,
                sourceType = "assignment",
                sourceId = a.id
            )
        }
        return items.sortedByDescending { it.priorityScore }
    }

    fun importTimetableEntries(entries: List<TimetableEntry>) {
        if (entries.isNotEmpty()) {
            _timetable.value = entries
        }
    }

    fun addPersonalTask(title: String, notes: String = "") {
        if (title.isBlank()) return
        val next = _personalTasks.value + PersonalTaskItem(
            id = "pt_${System.nanoTime()}",
            title = title.trim(),
            notes = notes.trim(),
            orderIndex = _personalTasks.value.size
        )
        _personalTasks.value = next
    }

    fun togglePersonalTask(id: String) {
        _personalTasks.value = _personalTasks.value.map {
            if (it.id == id) it.copy(completed = !it.completed) else it
        }
    }

    fun movePersonalTask(id: String, delta: Int) {
        val list = _personalTasks.value.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        val target = idx + delta
        if (idx in list.indices && target in list.indices) {
            val item = list.removeAt(idx)
            list.add(target, item)
            _personalTasks.value = list.mapIndexed { i, t -> t.copy(orderIndex = i) }
        }
    }

    private fun defaultTimetable(): List<TimetableEntry> = listOf(
        TimetableEntry("tt_1", "Monday", "09:00", "09:45", "Python Programming", "Functions & Scope"),
        TimetableEntry("tt_2", "Tuesday", "10:00", "10:45", "SQL Lab", "SELECT & JOIN Queries"),
        TimetableEntry("tt_3", "Wednesday", "09:00", "09:45", "Data Structures", "Stack Implementation"),
        TimetableEntry("tt_4", "Thursday", "11:00", "11:45", "Practical Lab", "File Handling & CSV"),
        TimetableEntry("tt_5", "Friday", "09:00", "09:45", "Revision & Quiz", "Weekly Concept Check")
    )
}

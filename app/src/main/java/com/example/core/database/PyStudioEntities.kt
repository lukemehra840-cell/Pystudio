package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rootPath: String,
    val entryFile: String = "main.py",
    val template: String = "Python Script",
    val isPinned: Boolean = false,
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_files")
data class RecentFileEntity(
    @PrimaryKey val filePath: String,
    val projectId: Long,
    val fileName: String,
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val completed: Boolean = false,
    val completedAt: Long = 0L,
    val savedCode: String = ""
)

@Entity(tableName = "run_history")
data class RunHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectName: String,
    val fileName: String,
    val exitCode: Int,
    val durationMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notebook_notes")
data class NotebookNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val codeSnippet: String = "",
    val language: String = "Python",
    val category: String = "Note", // "Note", "Snippet", "Mistake", "Flashcard"
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "academy_stats")
data class AcademyStatsEntity(
    @PrimaryKey val id: Int = 1,
    val xp: Int = 0,
    val streakDays: Int = 1,
    val lastActiveDayEpoch: Long = 0L,
    val dailyGoalXp: Int = 50,
    val todayXp: Int = 0,
    val gamificationEnabled: Boolean = true,
    val explanationLanguage: String = "English" // "English", "Hindi", "Hinglish"
)

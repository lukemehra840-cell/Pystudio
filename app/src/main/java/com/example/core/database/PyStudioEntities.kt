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
    val savedCode: String = "",
    val score: Int = 100,
    val courseId: String = "python",
    val syncedToCloud: Boolean = false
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

@Entity(tableName = "practical_records")
data class PracticalRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programNumber: Int = 1,
    val title: String,
    val classLevel: String = "CLASS_XI", // CLASS_XI, CLASS_XII, INDEPENDENT
    val aim: String,
    val algorithm: String = "",
    val sourceCode: String,
    val output: String = "",
    val remarks: String = "",
    val syncedToCloud: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_notifications")
data class LocalNotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val category: String = "announcement", // announcement, assignment, marks, doubt_reply, local_sync
    val read: Boolean = false,
    val classroomId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sql_history")
data class SqlHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dbName: String,
    val query: String,
    val rowCount: Int,
    val durationMs: Long,
    val success: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "resource_bookmarks")
data class ResourceBookmarkEntity(
    @PrimaryKey val resourceId: String,
    val title: String,
    val category: String,
    val savedAt: Long = System.currentTimeMillis()
)

package com.example.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY isPinned DESC, lastOpenedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: Long): ProjectEntity?

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun countProjects(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Query("UPDATE projects SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE projects SET lastOpenedAt = :ts WHERE id = :id")
    suspend fun touchProject(id: Long, ts: Long = System.currentTimeMillis())

    @Query("UPDATE projects SET name = :newName, rootPath = :newPath WHERE id = :id")
    suspend fun renameProject(id: Long, newName: String, newPath: String)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: Long)
}

@Dao
interface RecentFileDao {
    @Query("SELECT * FROM recent_files ORDER BY lastOpenedAt DESC LIMIT 16")
    fun observeRecentFiles(): Flow<List<RecentFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentFile(file: RecentFileEntity)

    @Query("DELETE FROM recent_files WHERE filePath = :path")
    suspend fun removeRecentFile(path: String)
}

@Dao
interface LessonProgressDao {
    @Query("SELECT * FROM lesson_progress")
    fun observeAllProgress(): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: LessonProgressEntity)
}

@Dao
interface RunHistoryDao {
    @Query("SELECT * FROM run_history ORDER BY timestamp DESC LIMIT 20")
    fun observeRecentRuns(): Flow<List<RunHistoryEntity>>

    @Insert
    suspend fun insertRun(run: RunHistoryEntity)
}

@Dao
interface NotebookNoteDao {
    @Query("SELECT * FROM notebook_notes ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<NotebookNoteEntity>>

    @Query("SELECT COUNT(*) FROM notebook_notes")
    suspend fun countNotes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NotebookNoteEntity): Long

    @Query("DELETE FROM notebook_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)
}

@Dao
interface AcademyStatsDao {
    @Query("SELECT * FROM academy_stats WHERE id = 1")
    fun observeStats(): Flow<AcademyStatsEntity?>

    @Query("SELECT * FROM academy_stats WHERE id = 1")
    suspend fun getStats(): AcademyStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStats(stats: AcademyStatsEntity)
}

@Database(
    entities = [
        ProjectEntity::class,
        RecentFileEntity::class,
        LessonProgressEntity::class,
        RunHistoryEntity::class,
        NotebookNoteEntity::class,
        AcademyStatsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PyStudioDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun recentFileDao(): RecentFileDao
    abstract fun lessonProgressDao(): LessonProgressDao
    abstract fun runHistoryDao(): RunHistoryDao
    abstract fun notebookNoteDao(): NotebookNoteDao
    abstract fun academyStatsDao(): AcademyStatsDao

    companion object {
        @Volatile
        private var INSTANCE: PyStudioDatabase? = null

        fun getInstance(context: Context): PyStudioDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PyStudioDatabase::class.java,
                    "pystudio_workspace.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

class WorkspaceRepository(private val db: PyStudioDatabase) {
    val projects: Flow<List<ProjectEntity>> = db.projectDao().observeAllProjects()
    val recentFiles: Flow<List<RecentFileEntity>> = db.recentFileDao().observeRecentFiles()
    val lessonProgress: Flow<List<LessonProgressEntity>> = db.lessonProgressDao().observeAllProgress()
    val recentRuns: Flow<List<RunHistoryEntity>> = db.runHistoryDao().observeRecentRuns()
    val notebookNotes: Flow<List<NotebookNoteEntity>> = db.notebookNoteDao().observeAllNotes()
    val academyStats: Flow<AcademyStatsEntity?> = db.academyStatsDao().observeStats()

    suspend fun countProjects(): Int = db.projectDao().countProjects()
    suspend fun insertProject(project: ProjectEntity): Long = db.projectDao().insertProject(project)
    suspend fun togglePin(project: ProjectEntity) = db.projectDao().setPinned(project.id, !project.isPinned)
    suspend fun touchProject(id: Long) = db.projectDao().touchProject(id)
    suspend fun deleteProject(id: Long) = db.projectDao().deleteProjectById(id)

    suspend fun recordRecentFile(projectId: Long, filePath: String, fileName: String) {
        db.recentFileDao().upsertRecentFile(
            RecentFileEntity(filePath = filePath, projectId = projectId, fileName = fileName)
        )
    }

    suspend fun removeRecentFile(path: String) = db.recentFileDao().removeRecentFile(path)

    suspend fun markLessonCompleted(lessonId: String, code: String, xpReward: Int = 25) {
        db.lessonProgressDao().upsertProgress(
            LessonProgressEntity(
                lessonId = lessonId,
                completed = true,
                completedAt = System.currentTimeMillis(),
                savedCode = code
            )
        )
        val today = System.currentTimeMillis() / 86_400_000L
        val cur = db.academyStatsDao().getStats() ?: AcademyStatsEntity(lastActiveDayEpoch = today)
        val nextStreak = when {
            cur.lastActiveDayEpoch == today -> cur.streakDays
            cur.lastActiveDayEpoch == today - 1L -> cur.streakDays + 1
            else -> 1
        }
        val nextTodayXp = if (cur.lastActiveDayEpoch == today) cur.todayXp + xpReward else xpReward
        db.academyStatsDao().upsertStats(
            cur.copy(
                xp = cur.xp + xpReward,
                streakDays = nextStreak,
                lastActiveDayEpoch = today,
                todayXp = nextTodayXp
            )
        )
    }

    suspend fun updateAcademyPrefs(gamificationEnabled: Boolean? = null, explanationLanguage: String? = null) {
        val cur = db.academyStatsDao().getStats() ?: AcademyStatsEntity()
        db.academyStatsDao().upsertStats(
            cur.copy(
                gamificationEnabled = gamificationEnabled ?: cur.gamificationEnabled,
                explanationLanguage = explanationLanguage ?: cur.explanationLanguage
            )
        )
    }

    suspend fun seedStarterNotesIfNeeded() {
        if (db.notebookNoteDao().countNotes() == 0) {
            db.notebookNoteDao().upsertNote(
                NotebookNoteEntity(
                    title = "Python List Comprehension Pattern",
                    content = "Compact syntax for transforming and filtering iterables without verbose loops.",
                    codeSnippet = "evens = [n * n for n in range(10) if n % 2 == 0]\nprint(evens)",
                    language = "Python",
                    category = "Snippet"
                )
            )
            db.notebookNoteDao().upsertNote(
                NotebookNoteEntity(
                    title = "CSS Liquid Glass Card Recipe",
                    content = "Combine translucent rgba fill, backdrop-filter blur, and subtle top specular border.",
                    codeSnippet = ".glass {\n  background: rgba(255, 255, 255, 0.14);\n  backdrop-filter: blur(20px);\n  border: 1px solid rgba(255, 255, 255, 0.25);\n  border-radius: 18px;\n}",
                    language = "CSS",
                    category = "Flashcard"
                )
            )
        }
    }

    suspend fun saveNote(note: NotebookNoteEntity): Long = db.notebookNoteDao().upsertNote(note)
    suspend fun deleteNote(id: Long) = db.notebookNoteDao().deleteNote(id)

    suspend fun recordRun(projectName: String, fileName: String, exitCode: Int, durationMs: Long) {
        db.runHistoryDao().insertRun(
            RunHistoryEntity(
                projectName = projectName,
                fileName = fileName,
                exitCode = exitCode,
                durationMs = durationMs
            )
        )
    }
}

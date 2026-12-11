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

    @Query("UPDATE lesson_progress SET syncedToCloud = 1 WHERE lessonId = :lessonId")
    suspend fun markSynced(lessonId: String)
}

@Dao
interface RunHistoryDao {
    @Query("SELECT * FROM run_history ORDER BY timestamp DESC LIMIT 25")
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

@Dao
interface PracticalRecordDao {
    @Query("SELECT * FROM practical_records ORDER BY classLevel ASC, programNumber ASC, updatedAt DESC")
    fun observeAllPracticals(): Flow<List<PracticalRecordEntity>>

    @Query("SELECT COUNT(*) FROM practical_records")
    suspend fun countPracticals(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPractical(record: PracticalRecordEntity): Long

    @Query("DELETE FROM practical_records WHERE id = :id")
    suspend fun deletePractical(id: Long)
}

@Dao
interface LocalNotificationDao {
    @Query("SELECT * FROM local_notifications ORDER BY createdAt DESC")
    fun observeAllNotifications(): Flow<List<LocalNotificationEntity>>

    @Query("SELECT COUNT(*) FROM local_notifications")
    suspend fun countNotifications(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(notification: LocalNotificationEntity)

    @Query("UPDATE local_notifications SET read = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE local_notifications SET read = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM local_notifications WHERE id = :id")
    suspend fun deleteNotification(id: String)
}

@Dao
interface SqlHistoryDao {
    @Query("SELECT * FROM sql_history ORDER BY timestamp DESC LIMIT 40")
    fun observeHistory(): Flow<List<SqlHistoryEntity>>

    @Insert
    suspend fun insertHistory(entry: SqlHistoryEntity)

    @Query("DELETE FROM sql_history")
    suspend fun clearHistory()
}

@Dao
interface ResourceBookmarkDao {
    @Query("SELECT * FROM resource_bookmarks ORDER BY savedAt DESC")
    fun observeBookmarks(): Flow<List<ResourceBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: ResourceBookmarkEntity)

    @Query("DELETE FROM resource_bookmarks WHERE resourceId = :resourceId")
    suspend fun removeBookmark(resourceId: String)
}

@Database(
    entities = [
        ProjectEntity::class,
        RecentFileEntity::class,
        LessonProgressEntity::class,
        RunHistoryEntity::class,
        NotebookNoteEntity::class,
        AcademyStatsEntity::class,
        PracticalRecordEntity::class,
        LocalNotificationEntity::class,
        SqlHistoryEntity::class,
        ResourceBookmarkEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class PyStudioDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun recentFileDao(): RecentFileDao
    abstract fun lessonProgressDao(): LessonProgressDao
    abstract fun runHistoryDao(): RunHistoryDao
    abstract fun notebookNoteDao(): NotebookNoteDao
    abstract fun academyStatsDao(): AcademyStatsDao
    abstract fun practicalRecordDao(): PracticalRecordDao
    abstract fun localNotificationDao(): LocalNotificationDao
    abstract fun sqlHistoryDao(): SqlHistoryDao
    abstract fun resourceBookmarkDao(): ResourceBookmarkDao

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
    val practicals: Flow<List<PracticalRecordEntity>> = db.practicalRecordDao().observeAllPracticals()
    val notifications: Flow<List<LocalNotificationEntity>> = db.localNotificationDao().observeAllNotifications()
    val sqlHistory: Flow<List<SqlHistoryEntity>> = db.sqlHistoryDao().observeHistory()
    val resourceBookmarks: Flow<List<ResourceBookmarkEntity>> = db.resourceBookmarkDao().observeBookmarks()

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

    suspend fun markLessonCompleted(
        lessonId: String,
        code: String,
        xpReward: Int = 25,
        courseId: String = "python",
        score: Int = 100
    ) {
        db.lessonProgressDao().upsertProgress(
            LessonProgressEntity(
                lessonId = lessonId,
                completed = true,
                completedAt = System.currentTimeMillis(),
                savedCode = code,
                score = score,
                courseId = courseId,
                syncedToCloud = false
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

    suspend fun markLessonSynced(lessonId: String) = db.lessonProgressDao().markSynced(lessonId)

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
                    title = "Class XII Stack Operations (LIFO)",
                    content = "Push with list.append() and pop with list.pop() after checking empty stack.",
                    codeSnippet = "stack = []\nstack.append(10)\nstack.append(20)\nprint('Popped:', stack.pop())",
                    language = "Python",
                    category = "Flashcard"
                )
            )
        }
        if (db.practicalRecordDao().countPracticals() == 0) {
            db.practicalRecordDao().upsertPractical(
                PracticalRecordEntity(
                    programNumber = 1,
                    title = "Check Prime Number & Print Factors",
                    classLevel = "CLASS_XI",
                    aim = "Write a Python program to check whether a given integer is prime and display its factors.",
                    algorithm = "1. Start\n2. Set n = 29\n3. Find all i in range(1, n + 1) where n % i == 0\n4. If exactly two factors exist, print Prime, else print Composite\n5. Stop",
                    sourceCode = "n = 29\nfactors = [i for i in range(1, n + 1) if n % i == 0]\nprint('Number:', n)\nprint('Factors:', factors)\nprint('Status:', 'Prime' if len(factors) == 2 else 'Composite')",
                    output = "",
                    remarks = "Tap Run Practical to capture real offline Python output."
                )
            )
            db.practicalRecordDao().upsertPractical(
                PracticalRecordEntity(
                    programNumber = 1,
                    title = "CSV Student Marks Report (Class XII)",
                    classLevel = "CLASS_XII",
                    aim = "Write a Python program to store student marks in a CSV file and calculate class topper and average.",
                    algorithm = "1. Start\n2. Create list of student records\n3. Write records to marks.csv\n4. Read marks.csv and compute average and topper\n5. Stop",
                    sourceCode = "records = [('Aarav', 94), ('Diya', 98), ('Kabir', 89)]\nwith open('marks.csv', 'w') as f:\n    for name, score in records:\n        f.write(f'{name},{score}\\n')\n\ntotal = 0\ntopper = ('', -1)\nwith open('marks.csv', 'r') as f:\n    for line in f:\n        name, score = line.strip().split(',')\n        val = int(score)\n        total += val\n        if val > topper[1]:\n            topper = (name, val)\nprint('Average:', round(total / len(records), 2))\nprint('Topper:', topper[0], topper[1])",
                    output = "",
                    remarks = "CBSE Class XII File Handling Practical"
                )
            )
        }
        if (db.localNotificationDao().countNotifications() == 0) {
            db.localNotificationDao().upsertNotification(
                LocalNotificationEntity(
                    id = "welcome_pystudio_2",
                    title = "Welcome to PyStudio 2.0",
                    body = "Offline Python Engine, SQL Studio, Class XI/XII CS Academy, and Classroom Sync are ready. Sign in with your User ID in Profile or Classroom to sync across devices.",
                    category = "local_sync",
                    read = false
                )
            )
        }
    }

    suspend fun saveNote(note: NotebookNoteEntity): Long = db.notebookNoteDao().upsertNote(note)
    suspend fun deleteNote(id: Long) = db.notebookNoteDao().deleteNote(id)

    suspend fun savePractical(record: PracticalRecordEntity): Long = db.practicalRecordDao().upsertPractical(record)
    suspend fun deletePractical(id: Long) = db.practicalRecordDao().deletePractical(id)

    suspend fun upsertNotification(notification: LocalNotificationEntity) = db.localNotificationDao().upsertNotification(notification)
    suspend fun markNotificationRead(id: String) = db.localNotificationDao().markRead(id)
    suspend fun markAllNotificationsRead() = db.localNotificationDao().markAllRead()
    suspend fun deleteNotification(id: String) = db.localNotificationDao().deleteNotification(id)

    suspend fun insertSqlHistory(entry: SqlHistoryEntity) = db.sqlHistoryDao().insertHistory(entry)
    suspend fun clearSqlHistory() = db.sqlHistoryDao().clearHistory()

    suspend fun toggleBookmark(resourceId: String, title: String, category: String, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            db.resourceBookmarkDao().removeBookmark(resourceId)
        } else {
            db.resourceBookmarkDao().upsertBookmark(ResourceBookmarkEntity(resourceId, title, category))
        }
    }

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

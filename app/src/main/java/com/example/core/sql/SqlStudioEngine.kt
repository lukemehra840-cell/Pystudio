package com.example.core.sql

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SqlTableSchema(
    val tableName: String,
    val columns: List<SqlColumnInfo>
)

data class SqlColumnInfo(
    val name: String,
    val type: String,
    val notNull: Boolean,
    val isPrimaryKey: Boolean
)

data class SqlQueryResult(
    val success: Boolean,
    val columns: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val affectedRows: Int = 0,
    val durationMs: Long = 0L,
    val message: String = "",
    val isResultSet: Boolean = false
)

/**
 * Real on-device SQLite execution engine for PyStudio SQL Studio.
 * All databases are stored inside app-private filesDir/pystudio_sql_dbs/
 * and executed directly via android.database.sqlite.SQLiteDatabase.
 */
class SqlStudioEngine(private val context: Context) {

    private val dbRootDir: File
        get() = File(context.filesDir, "pystudio_sql_dbs").apply { mkdirs() }

    private fun sanitizeDbName(raw: String): String {
        val cleaned = raw.trim()
            .removeSuffix(".db")
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(40)
            .ifBlank { "school_cs" }
        return "$cleaned.db"
    }

    private fun dbFile(dbName: String): File = File(dbRootDir, sanitizeDbName(dbName))

    suspend fun ensureStarterDatabase(): String = withContext(Dispatchers.IO) {
        val starter = dbFile("school_cs.db")
        if (!starter.exists()) {
            val db = SQLiteDatabase.openOrCreateDatabase(starter, null)
            try {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS students (
                        roll_no INTEGER PRIMARY KEY,
                        name TEXT NOT NULL,
                        class_level TEXT NOT NULL,
                        stream TEXT NOT NULL,
                        marks INTEGER NOT NULL
                    );
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS courses (
                        course_id INTEGER PRIMARY KEY,
                        title TEXT NOT NULL,
                        credits INTEGER NOT NULL
                    );
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS enrollments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        roll_no INTEGER NOT NULL,
                        course_id INTEGER NOT NULL,
                        grade TEXT NOT NULL,
                        FOREIGN KEY (roll_no) REFERENCES students(roll_no),
                        FOREIGN KEY (course_id) REFERENCES courses(course_id)
                    );
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO students (roll_no, name, class_level, stream, marks) VALUES
                    (101, 'Aarav Sharma', 'Class XII', 'CS', 92),
                    (102, 'Diya Patel', 'Class XII', 'CS', 96),
                    (103, 'Kabir Verma', 'Class XI', 'CS', 84),
                    (104, 'Meera Nair', 'Class XII', 'Math', 89),
                    (105, 'Rohan Das', 'Class XI', 'CS', 78);
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO courses (course_id, title, credits) VALUES
                    (1, 'Python Programming', 4),
                    (2, 'Relational Databases & SQL', 4),
                    (3, 'Computer Networks', 3);
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO enrollments (id, roll_no, course_id, grade) VALUES
                    (1, 101, 1, 'A+'),
                    (2, 101, 2, 'A'),
                    (3, 102, 1, 'A+'),
                    (4, 102, 2, 'A+'),
                    (5, 103, 1, 'B+'),
                    (6, 104, 3, 'A');
                    """.trimIndent()
                )
            } finally {
                db.close()
            }
        }
        "school_cs.db"
    }

    suspend fun listDatabases(): List<String> = withContext(Dispatchers.IO) {
        ensureStarterDatabase()
        dbRootDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".db") }
            ?.map { it.name }
            ?.sorted()
            ?: listOf("school_cs.db")
    }

    suspend fun createDatabase(name: String): String = withContext(Dispatchers.IO) {
        val safeName = sanitizeDbName(name)
        val file = File(dbRootDir, safeName)
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        db.close()
        safeName
    }

    suspend fun deleteDatabase(name: String): Boolean = withContext(Dispatchers.IO) {
        val safeName = sanitizeDbName(name)
        if (safeName == "school_cs.db") return@withContext false
        val file = File(dbRootDir, safeName)
        File(file.absolutePath + "-journal").delete()
        File(file.absolutePath + "-wal").delete()
        File(file.absolutePath + "-shm").delete()
        file.delete()
    }

    suspend fun inspectSchema(dbName: String): List<SqlTableSchema> = withContext(Dispatchers.IO) {
        val file = dbFile(dbName)
        if (!file.exists()) return@withContext emptyList()
        val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val tableNames = mutableListOf<String>()
            db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    tableNames += cursor.getString(0)
                }
            }
            tableNames.map { tbl ->
                val cols = mutableListOf<SqlColumnInfo>()
                val escaped = tbl.replace("\"", "\"\"")
                db.rawQuery("PRAGMA table_info(\"$escaped\")", null).use { c ->
                    while (c.moveToNext()) {
                        cols += SqlColumnInfo(
                            name = c.getString(1) ?: "",
                            type = c.getString(2) ?: "ANY",
                            notNull = c.getInt(3) == 1,
                            isPrimaryKey = c.getInt(5) > 0
                        )
                    }
                }
                SqlTableSchema(tbl, cols)
            }
        } catch (_: Throwable) {
            emptyList()
        } finally {
            db.close()
        }
    }

    suspend fun executeQuery(dbName: String, rawSql: String): SqlQueryResult = withContext(Dispatchers.IO) {
        val trimmed = rawSql.trim()
        if (trimmed.isEmpty()) {
            return@withContext SqlQueryResult(
                success = false,
                message = "Enter a SQL statement to execute."
            )
        }
        val file = dbFile(dbName)
        val startMs = System.currentTimeMillis()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            val statements = splitSqlStatements(trimmed)
            var lastResult = SqlQueryResult(success = true, message = "Executed successfully.")

            for (stmt in statements) {
                val upper = stmt.trimStart().uppercase()
                val returnsRows = upper.startsWith("SELECT") ||
                    upper.startsWith("PRAGMA") ||
                    upper.startsWith("WITH") ||
                    upper.startsWith("EXPLAIN")
                if (returnsRows) {
                    db.rawQuery(stmt, null).use { cursor ->
                        val cols = cursor.columnNames.toList()
                        val rows = mutableListOf<List<String>>()
                        val maxRows = 500
                        while (cursor.moveToNext() && rows.size < maxRows) {
                            rows += (0 until cursor.columnCount).map { i ->
                                when (cursor.getType(i)) {
                                    android.database.Cursor.FIELD_TYPE_NULL -> "NULL"
                                    android.database.Cursor.FIELD_TYPE_BLOB -> "<BLOB ${cursor.getBlob(i).size}B>"
                                    else -> cursor.getString(i) ?: "NULL"
                                }
                            }
                        }
                        val elapsed = System.currentTimeMillis() - startMs
                        lastResult = SqlQueryResult(
                            success = true,
                            columns = cols,
                            rows = rows,
                            affectedRows = rows.size,
                            durationMs = elapsed,
                            message = "${rows.size} row(s) returned in ${elapsed}ms",
                            isResultSet = true
                        )
                    }
                } else {
                    db.execSQL(stmt)
                    val changes = db.rawQuery("SELECT changes()", null).use { c ->
                        if (c.moveToFirst()) c.getInt(0) else 0
                    }
                    val elapsed = System.currentTimeMillis() - startMs
                    lastResult = SqlQueryResult(
                        success = true,
                        affectedRows = changes,
                        durationMs = elapsed,
                        message = "Statement executed ($changes row(s) affected) in ${elapsed}ms",
                        isResultSet = false
                    )
                }
            }
            lastResult
        } catch (t: Throwable) {
            val elapsed = System.currentTimeMillis() - startMs
            SqlQueryResult(
                success = false,
                durationMs = elapsed,
                message = t.message ?: "SQLite error"
            )
        } finally {
            db.close()
        }
    }

    fun exportCsv(columns: List<String>, rows: List<List<String>>): String {
        fun csvCell(value: String): String {
            val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n')
            val escaped = value.replace("\"", "\"\"")
            return if (needsQuote) "\"$escaped\"" else escaped
        }
        return buildString {
            appendLine(columns.joinToString(",") { csvCell(it) })
            rows.forEach { row ->
                appendLine(row.joinToString(",") { csvCell(it) })
            }
        }
    }

    private fun splitSqlStatements(sql: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inSingle = false
        var inDouble = false
        for (ch in sql) {
            when (ch) {
                '\'' -> {
                    if (!inDouble) inSingle = !inSingle
                    current.append(ch)
                }
                '"' -> {
                    if (!inSingle) inDouble = !inDouble
                    current.append(ch)
                }
                ';' -> {
                    if (!inSingle && !inDouble) {
                        val s = current.toString().trim()
                        if (s.isNotEmpty()) result += s
                        current.clear()
                    } else {
                        current.append(ch)
                    }
                }
                else -> current.append(ch)
            }
        }
        val tail = current.toString().trim()
        if (tail.isNotEmpty()) result += tail
        return result
    }
}

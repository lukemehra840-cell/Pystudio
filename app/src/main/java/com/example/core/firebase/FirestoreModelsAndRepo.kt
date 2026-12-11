package com.example.core.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class AppRole {
    ADMIN,
    TEACHER,
    STUDENT
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = "student",
    val classLevel: String = "CLASS_XI",
    val section: String = "",
    val rollNumber: String = "",
    val assignedTeacher: String = "",
    val academicSession: String = "2026-27",
    val accountStatus: String = "active",
    val mustChangePassword: Boolean = false,
    val preferredLanguage: String = "English",
    val totalXp: Long = 0L,
    val streakDays: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): AppRole = when (role.trim().uppercase()) {
        "ADMIN" -> AppRole.ADMIN
        "TEACHER" -> AppRole.TEACHER
        else -> AppRole.STUDENT
    }
}

@Keep
@IgnoreExtraProperties
data class CloudClassroom(
    @DocumentId val id: String = "",
    val name: String = "",
    val classLevel: String = "CLASS_XI",
    val section: String = "",
    val academicYear: String = "2026-27",
    val joinCode: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val description: String = "",
    val memberUids: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudClassroomInvite(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val classroomName: String = "",
    val classLevel: String = "CLASS_XI",
    val section: String = "",
    val teacherName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudClassroomLesson(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val title: String = "",
    val summary: String = "",
    val bodyMarkdown: String = "",
    val starterCode: String = "",
    val language: String = "Python",
    val orderIndex: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudClassroomAssignment(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val title: String = "",
    val instructions: String = "",
    val language: String = "Python",
    val starterCode: String = "",
    val expectedOutput: String = "",
    val maxMarks: Long = 10L,
    val dueLabel: String = "This week",
    val assignmentType: String = "ASSIGNMENT",
    val quizQuestionsJson: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSubmission(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val assignmentId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val sourceCode: String = "",
    val runtimeOutput: String = "",
    val status: String = "submitted",
    val marksAwarded: Long = 0L,
    val teacherFeedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDoubt(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val lessonTitle: String = "",
    val question: String = "",
    val codeSnippet: String = "",
    val teacherReply: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "announcement",
    val read: Boolean = false,
    val classroomId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Authenticated Firestore repository bound strictly to R.string.firestore_database_id.
 * 1:1 aligned with firebase-blueprint.json and firestore.rules.
 */
class FirestoreClassroomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google to use cloud classroom features.")

    fun isCurrentUserBootstrapTeacher(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals("yogwsh231@gmail.com", ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> Flow<T>.wrapFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val ex = fsError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(ex, op, path)
            }
            throw (fsError ?: error)
        }

    // --- User Profile ---
    fun observeUserProfile(userId: String): Flow<CloudUserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .wrapFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    suspend fun ensureOrUpdateUserProfile(
        displayName: String,
        classLevel: String,
        section: String,
        rollNumber: String,
        preferredLanguage: String,
        totalXp: Int,
        streakDays: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeName = displayName.trim().ifBlank { "Student" }.take(80)
            val safeClass = if (classLevel in setOf("CLASS_XI", "CLASS_XII", "INDEPENDENT")) classLevel else "CLASS_XI"
            val safeLang = if (preferredLanguage in setOf("English", "Hindi", "Hinglish")) preferredLanguage else "English"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to safeName,
                    "role" to if (isCurrentUserBootstrapTeacher()) "teacher" else "student",
                    "classLevel" to safeClass,
                    "section" to section.trim().take(24),
                    "rollNumber" to rollNumber.trim().take(32),
                    "preferredLanguage" to safeLang,
                    "totalXp" to totalXp.coerceIn(0, 10_000_000),
                    "streakDays" to streakDays.coerceIn(0, 10_000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "preferredLanguage" to safeLang,
                    "totalXp" to totalXp.coerceIn(0, 10_000_000),
                    "streakDays" to streakDays.coerceIn(0, 10_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Lesson Progress Sync ---
    suspend fun syncLessonProgress(
        lessonId: String,
        courseId: String,
        completed: Boolean,
        score: Int,
        xpEarned: Int,
        savedCode: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeLessonId = lessonId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        val path = "users/$uid/lesson_progress/$safeLessonId"
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("lesson_progress").document(safeLessonId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "lessonId" to safeLessonId,
                        "courseId" to courseId.take(60).ifBlank { "python" },
                        "completed" to completed,
                        "score" to score.coerceIn(0, 100),
                        "xpEarned" to xpEarned.coerceIn(0, 5000),
                        "savedCode" to savedCode.take(32_000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "completed" to completed,
                        "score" to score.coerceIn(0, 100),
                        "xpEarned" to xpEarned.coerceIn(0, 5000),
                        "savedCode" to savedCode.take(32_000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Practical Notebook Sync ---
    suspend fun syncPractical(
        practicalDocId: String,
        title: String,
        classLevel: String,
        aim: String,
        algorithm: String,
        sourceCode: String,
        output: String,
        remarks: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = practicalDocId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val path = "users/$uid/practicals/$safeId"
        return try {
            val safeClass = if (classLevel in setOf("CLASS_XI", "CLASS_XII", "INDEPENDENT")) classLevel else "CLASS_XI"
            val docRef = db.collection("users").document(uid).collection("practicals").document(safeId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "title" to title.trim().ifBlank { "Practical" }.take(160),
                        "classLevel" to safeClass,
                        "aim" to aim.trim().ifBlank { "Program execution" }.take(1000),
                        "algorithm" to algorithm.take(8000),
                        "sourceCode" to sourceCode.take(40_000),
                        "output" to output.take(16_000),
                        "remarks" to remarks.take(2000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to title.trim().ifBlank { "Practical" }.take(160),
                        "classLevel" to safeClass,
                        "aim" to aim.trim().ifBlank { "Program execution" }.take(1000),
                        "algorithm" to algorithm.take(8000),
                        "sourceCode" to sourceCode.take(40_000),
                        "output" to output.take(16_000),
                        "remarks" to remarks.take(2000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Classrooms & Join Code ---
    fun observeMyClassrooms(userId: String): Flow<List<CloudClassroom>> = flow {
        val path = "classrooms"
        emitAll(
            db.collection("classrooms")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(CloudClassroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun joinClassroomByCode(rawCode: String): Result<CloudClassroomInvite> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        if (code.length < 4 || code.length > 16) {
            return Result.failure(IllegalArgumentException("Enter a valid 4–16 character join code."))
        }
        val invitePath = "classroom_invites/$code"
        return try {
            val inviteSnap = db.collection("classroom_invites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalStateException("Classroom code '$code' was not found."))
            }
            val invite = inviteSnap.toObject(CloudClassroomInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid invite record."))
            if (!invite.active) {
                return Result.failure(IllegalStateException("This classroom invite code is no longer active."))
            }
            val clsPath = "classrooms/${invite.classroomId}"
            try {
                db.collection("classrooms").document(invite.classroomId).update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, clsPath)
                return Result.failure(e)
            }
            Result.success(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, invitePath)
            Result.failure(e)
        }
    }

    // Teacher-only classroom creation (strictly enforced server-side in firestore.rules)
    suspend fun createClassroomAsTeacher(
        name: String,
        classLevel: String,
        section: String,
        joinCode: String,
        description: String
    ): Result<String> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val code = joinCode.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "").take(16)
        if (code.length < 4) return Result.failure(IllegalArgumentException("Join code must be at least 4 characters."))
        val classroomId = "cls_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "classrooms/$classroomId"
        return try {
            val safeClass = if (classLevel in setOf("CLASS_XI", "CLASS_XII", "INDEPENDENT")) classLevel else "CLASS_XI"
            val teacherName = (user.displayName ?: "Teacher").take(80)
            db.collection("classrooms").document(classroomId).set(
                mapOf(
                    "name" to name.trim().ifBlank { "Computer Science" }.take(100),
                    "classLevel" to safeClass,
                    "section" to section.trim().take(24),
                    "academicYear" to "2026-27",
                    "joinCode" to code,
                    "teacherId" to user.uid,
                    "teacherName" to teacherName,
                    "description" to description.trim().take(1000),
                    "memberUids" to listOf(user.uid),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("classroom_invites").document(code).set(
                mapOf(
                    "classroomId" to classroomId,
                    "classroomName" to name.trim().ifBlank { "Computer Science" }.take(100),
                    "classLevel" to safeClass,
                    "section" to section.trim().take(24),
                    "teacherName" to teacherName,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(classroomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishLessonAsTeacher(
        classroomId: String,
        title: String,
        summary: String,
        bodyMarkdown: String,
        starterCode: String,
        language: String
    ): Result<String> {
        auth.currentUser ?: return Result.failure(IllegalStateException("Teacher sign-in required."))
        if (title.trim().length < 2) return Result.failure(IllegalArgumentException("Lesson title must be at least 2 characters."))
        val lessonId = "les_${System.currentTimeMillis()}"
        val path = "classrooms/$classroomId/lessons/$lessonId"
        return try {
            db.collection("classrooms").document(classroomId)
                .collection("lessons").document(lessonId)
                .set(
                    mapOf(
                        "classroomId" to classroomId,
                        "title" to title.trim().take(140),
                        "summary" to summary.trim().ifBlank { title.trim() }.take(400),
                        "bodyMarkdown" to bodyMarkdown.trim().ifBlank { summary.trim() }.take(30_000),
                        "starterCode" to starterCode.take(24_000),
                        "language" to language.ifBlank { "Python" }.take(30),
                        "orderIndex" to (System.currentTimeMillis() % 1000L),
                        "published" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(lessonId)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncementAsTeacher(
        classroomId: String,
        memberUids: List<String>,
        title: String,
        body: String
    ): Result<Int> {
        val teacherUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Teacher sign-in required."))
        if (title.isBlank() || body.isBlank()) return Result.failure(IllegalArgumentException("Title and message are required."))
        val targets = memberUids.filter { it.isNotBlank() && it != teacherUid }
        var sent = 0
        return try {
            val notifId = "ann_${System.currentTimeMillis()}"
            for (studentUid in targets) {
                db.collection("users").document(studentUid)
                    .collection("notifications").document(notifId)
                    .set(
                        mapOf(
                            "title" to title.trim().take(140),
                            "body" to body.trim().take(1500),
                            "category" to "announcement",
                            "read" to false,
                            "classroomId" to classroomId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                sent++
            }
            Result.success(sent)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/*/notifications")
            Result.failure(e)
        }
    }

    fun observeAllUsersForAdmin(adminUid: String): Flow<List<CloudUserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap -> snap.toObjects(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreErrors(OperationType.LIST, path, adminUid)
        )
    }

    suspend fun updateUserAccountStatus(targetUid: String, status: String): Result<Unit> {
        auth.currentUser ?: return Result.failure(IllegalStateException("Teacher sign-in required."))
        val path = "users/$targetUid"
        return try {
            db.collection("users").document(targetUid)
                .update(
                    mapOf(
                        "accountStatus" to if (status == "disabled") "disabled" else "active",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentByTeacher(
        studentUid: String,
        classLevel: String,
        section: String,
        rollNumber: String
    ): Result<Unit> {
        auth.currentUser ?: return Result.failure(IllegalStateException("Teacher sign-in required."))
        val path = "users/$studentUid"
        return try {
            val safeClass = if (classLevel in setOf("CLASS_XI", "CLASS_XII", "INDEPENDENT")) classLevel else "CLASS_XI"
            db.collection("users").document(studentUid)
                .update(
                    mapOf(
                        "classLevel" to safeClass,
                        "section" to section.trim().take(24),
                        "rollNumber" to rollNumber.trim().take(32),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun enrollStudentInClassroom(classroomId: String, studentUid: String): Result<Unit> {
        auth.currentUser ?: return Result.failure(IllegalStateException("Teacher sign-in required."))
        val path = "classrooms/$classroomId"
        return try {
            db.collection("classrooms").document(classroomId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(studentUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeClassroomLessons(classroomId: String, userId: String): Flow<List<CloudClassroomLesson>> = flow {
        val path = "classrooms/$classroomId/lessons"
        emitAll(
            db.collection("classrooms").document(classroomId).collection("lessons")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudClassroomLesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeClassroomAssignments(classroomId: String, userId: String): Flow<List<CloudClassroomAssignment>> = flow {
        val path = "classrooms/$classroomId/assignments"
        emitAll(
            db.collection("classrooms").document(classroomId).collection("assignments")
                .snapshots()
                .map { snap -> snap.toObjects(CloudClassroomAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun createAssignmentAsTeacher(
        classroomId: String,
        title: String,
        instructions: String,
        language: String,
        starterCode: String,
        maxMarks: Long,
        dueLabel: String,
        assignmentType: String = "ASSIGNMENT",
        quizQuestionsJson: String = ""
    ): Result<String> {
        auth.currentUser ?: return Result.failure(IllegalStateException("Teacher sign-in required."))
        if (title.trim().length < 2) return Result.failure(IllegalArgumentException("Assignment title must be at least 2 characters."))
        if (instructions.isBlank()) return Result.failure(IllegalArgumentException("Instructions cannot be empty."))
        val assignId = "asgn_${System.currentTimeMillis()}"
        val path = "classrooms/$classroomId/assignments/$assignId"
        return try {
            db.collection("classrooms").document(classroomId)
                .collection("assignments").document(assignId)
                .set(
                    mapOf(
                        "classroomId" to classroomId,
                        "title" to title.trim().take(140),
                        "instructions" to instructions.trim().take(10_000),
                        "language" to language.ifBlank { "Python" }.take(30),
                        "starterCode" to starterCode.take(24_000),
                        "expectedOutput" to "",
                        "maxMarks" to maxMarks.coerceIn(1L, 1000L),
                        "dueLabel" to dueLabel.ifBlank { "This week" }.take(60),
                        "assignmentType" to assignmentType.ifBlank { "ASSIGNMENT" }.take(24),
                        "quizQuestionsJson" to quizQuestionsJson.take(24_000),
                        "published" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(assignId)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAttendanceRecord(
        classroomId: String,
        dateKey: String,
        presentUids: List<String>,
        absentUids: List<String>
    ): Result<Unit> {
        val teacher = auth.currentUser ?: return Result.failure(IllegalStateException("Teacher sign-in required."))
        val path = "classrooms/$classroomId/attendance/$dateKey"
        return try {
            db.collection("classrooms").document(classroomId)
                .collection("attendance").document(dateKey)
                .set(
                    mapOf(
                        "classroomId" to classroomId,
                        "dateKey" to dateKey,
                        "teacherUid" to teacher.uid,
                        "presentUids" to presentUids,
                        "absentUids" to absentUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Submissions & Doubts ---
    fun observeMySubmissions(userId: String): Flow<List<CloudSubmission>> = flow {
        val path = "submissions"
        emitAll(
            db.collection("submissions")
                .whereEqualTo("studentUid", userId)
                .snapshots()
                .map { snap -> snap.toObjects(CloudSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeClassroomSubmissions(classroomId: String, teacherUid: String): Flow<List<CloudSubmission>> = flow {
        val path = "submissions"
        emitAll(
            db.collection("submissions")
                .whereEqualTo("classroomId", classroomId)
                .snapshots()
                .map { snap -> snap.toObjects(CloudSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreErrors(OperationType.LIST, path, teacherUid)
        )
    }

    suspend fun gradeSubmission(
        submissionId: String,
        marksAwarded: Long,
        teacherFeedback: String,
        status: String = "graded"
    ): Result<Unit> {
        auth.currentUser ?: return Result.failure(IllegalStateException("Teacher sign-in required."))
        val path = "submissions/$submissionId"
        return try {
            db.collection("submissions").document(submissionId)
                .update(
                    mapOf(
                        "marksAwarded" to marksAwarded.coerceIn(0L, 1000L),
                        "teacherFeedback" to teacherFeedback.trim().take(4000),
                        "status" to if (status == "returned") "returned" else "graded",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAssignment(
        classroomId: String,
        assignmentId: String,
        sourceCode: String,
        runtimeOutput: String
    ): Result<String> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Please sign in with your User ID to submit work."))
        if (sourceCode.isBlank()) return Result.failure(IllegalArgumentException("Source code cannot be empty."))
        val subId = "sub_${user.uid.take(12)}_${assignmentId.take(24)}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "submissions/$subId"
        return try {
            val docRef = db.collection("submissions").document(subId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "classroomId" to classroomId,
                        "assignmentId" to assignmentId,
                        "studentUid" to user.uid,
                        "studentName" to (user.displayName ?: "Student").take(80),
                        "sourceCode" to sourceCode.take(40_000),
                        "runtimeOutput" to runtimeOutput.take(16_000),
                        "status" to "submitted",
                        "marksAwarded" to 0,
                        "teacherFeedback" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "sourceCode" to sourceCode.take(40_000),
                        "runtimeOutput" to runtimeOutput.take(16_000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(subId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyDoubts(userId: String): Flow<List<CloudDoubt>> = flow {
        val path = "doubts"
        emitAll(
            db.collection("doubts")
                .whereEqualTo("studentUid", userId)
                .snapshots()
                .map { snap -> snap.toObjects(CloudDoubt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun askDoubt(
        classroomId: String,
        lessonTitle: String,
        question: String,
        codeSnippet: String
    ): Result<String> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Please sign in with your User ID to ask your teacher."))
        if (question.trim().length < 3) return Result.failure(IllegalArgumentException("Please enter your question (at least 3 characters)."))
        val doubtId = "dbt_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "doubts/$doubtId"
        return try {
            db.collection("doubts").document(doubtId).set(
                mapOf(
                    "classroomId" to classroomId.ifBlank { "general_cs" },
                    "studentUid" to user.uid,
                    "studentName" to (user.displayName ?: "Student").take(80),
                    "lessonTitle" to lessonTitle.trim().ifBlank { "General Question" }.take(140),
                    "question" to question.trim().take(4000),
                    "codeSnippet" to codeSnippet.take(16_000),
                    "teacherReply" to "",
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(doubtId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Authoritative User Notifications Inbox ---
    fun observeNotifications(userId: String): Flow<List<CloudNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun markCloudNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

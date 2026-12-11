package com.example.core.firebase

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

private const val FCM_TAG = "PyStudioFCM"
private const val CHANNEL_CLASSROOM = "pystudio_classroom"
private const val CHANNEL_ASSIGNMENTS = "pystudio_assignments"
private const val CHANNEL_GRADES = "pystudio_grades"
private const val GROUP_ACADEMIC = "com.example.pystudio.ACADEMIC_UPDATES"

/**
 * Handles Firebase Cloud Messaging token registration and incoming classroom push notifications
 * with channels, grouped notifications, deep-link extras, and contextual actions (Tasks 114–115).
 */
class PyStudioMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(FCM_TAG, "FCM token refreshed.")
        persistFcmTokenIfSignedIn(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "PyStudio Classroom"
        val body = message.notification?.body ?: message.data["body"] ?: "You have a new classroom update."
        val category = message.data["category"] ?: "announcement"
        val targetId = message.data["targetId"] ?: ""
        val classroomId = message.data["classroomId"] ?: ""
        showNotification(title, body, category, targetId, classroomId)
    }

    private fun showNotification(
        title: String,
        body: String,
        category: String,
        targetId: String,
        classroomId: String
    ) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            listOf(
                Triple(CHANNEL_CLASSROOM, "Classroom & Announcements", NotificationManager.IMPORTANCE_DEFAULT),
                Triple(CHANNEL_ASSIGNMENTS, "Assignments & Deadlines", NotificationManager.IMPORTANCE_HIGH),
                Triple(CHANNEL_GRADES, "Grades & Viva Results", NotificationManager.IMPORTANCE_DEFAULT)
            ).forEach { (id, name, importance) ->
                manager.createNotificationChannel(NotificationChannel(id, name, importance))
            }
        }

        val channelId = when (category.lowercase()) {
            "assignment", "homework", "quiz" -> CHANNEL_ASSIGNMENTS
            "marks", "grade", "result", "viva" -> CHANNEL_GRADES
            else -> CHANNEL_CLASSROOM
        }
        val actionLabel = when (category.lowercase()) {
            "assignment", "homework" -> "Open Assignment"
            "lesson", "curriculum" -> "Open Lesson"
            "marks", "grade", "result" -> "View Result"
            "attendance" -> "Review Attendance"
            else -> "Open Classroom"
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("deep_link_category", category)
            putExtra("deep_link_target_id", targetId)
            putExtra("deep_link_classroom_id", classroomId)
        }
        val requestCode = (category + targetId).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setGroup(GROUP_ACADEMIC)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(R.mipmap.ic_launcher, actionLabel, pendingIntent)
            .build()

        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }

    companion object {
        fun persistFcmTokenIfSignedIn(context: Context, token: String) {
            if (token.isBlank()) return
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
            val dbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrNull() ?: return
            runCatching {
                FirebaseFirestore.getInstance(dbId)
                    .collection("users").document(uid)
                    .collection("fcmTokens").document(token.take(128))
                    .set(
                        mapOf(
                            "token" to token,
                            "platform" to "android",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
            }
        }
    }
}

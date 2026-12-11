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
private const val CHANNEL_ID = "pystudio_classroom"

/**
 * Handles Firebase Cloud Messaging token registration and incoming classroom push notifications
 * (new assignments, teacher announcements, graded marks, and feedback).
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
        showNotification(title, body)
    }

    private fun showNotification(title: String, body: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Classroom & Assignments",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for teacher announcements, assignments, and grades"
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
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

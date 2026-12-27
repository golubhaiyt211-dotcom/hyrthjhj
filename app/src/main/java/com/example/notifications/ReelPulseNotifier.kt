package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

object ReelPulseNotifier {
    const val CHANNEL_ENGAGEMENT = "reelpulse_live_engagement"
    const val ACTION_QUICK_LIKE = "com.example.ACTION_QUICK_LIKE"
    const val ACTION_INLINE_REPLY = "com.example.ACTION_INLINE_REPLY"
    const val KEY_REPLY_TEXT = "key_reply_text"
    const val EXTRA_NOTIF_DOC_ID = "extra_notif_doc_id"
    const val EXTRA_REEL_ID = "extra_reel_id"
    const val EXTRA_NOTIFICATION_INT_ID = "extra_notification_int_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ENGAGEMENT,
                "Real-Time Creator Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live likes, comments, subscriptions, and Creator Fund milestones with instant reply actions."
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showInteractiveNotification(
        context: Context,
        notifDocId: String,
        reelId: String,
        title: String,
        body: String
    ) {
        if (!hasPermission(context)) return
        ensureChannel(context)

        val intId = notifDocId.hashCode().and(0x7FFFFFFF)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            intId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
            .setLabel("Reply in real-time…")
            .build()

        val replyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_INLINE_REPLY
            putExtra(EXTRA_NOTIF_DOC_ID, notifDocId)
            putExtra(EXTRA_REEL_ID, reelId)
            putExtra(EXTRA_NOTIFICATION_INT_ID, intId)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPending = PendingIntent.getBroadcast(context, intId + 1, replyIntent, replyFlags)

        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Quick Reply",
            replyPending
        ).addRemoteInput(remoteInput).build()

        val likeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_QUICK_LIKE
            putExtra(EXTRA_NOTIF_DOC_ID, notifDocId)
            putExtra(EXTRA_REEL_ID, reelId)
            putExtra(EXTRA_NOTIFICATION_INT_ID, intId)
        }
        val likePending = PendingIntent.getBroadcast(
            context,
            intId + 2,
            likeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ENGAGEMENT)
            .setSmallIcon(R.drawable.ic_notification_pulse)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(replyAction)
            .addAction(android.R.drawable.btn_star_big_on, "Boost ♥", likePending)

        try {
            NotificationManagerCompat.from(context).notify(intId, builder.build())
        } catch (e: SecurityException) {
            Log.w("ReelPulseNotifier", "POST_NOTIFICATIONS denied: ${e.message}")
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val notifDocId = intent.getStringExtra(ReelPulseNotifier.EXTRA_NOTIF_DOC_ID).orEmpty()
        val reelId = intent.getStringExtra(ReelPulseNotifier.EXTRA_REEL_ID).orEmpty()
        val intId = intent.getIntExtra(ReelPulseNotifier.EXTRA_NOTIFICATION_INT_ID, 0)
        val uid = Firebase.auth.currentUser?.uid
        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (uid != null && notifDocId.isNotBlank()) {
                    when (intent.action) {
                        ReelPulseNotifier.ACTION_INLINE_REPLY -> {
                            val reply = RemoteInput.getResultsFromIntent(intent)
                                ?.getCharSequence(ReelPulseNotifier.KEY_REPLY_TEXT)
                                ?.toString()
                                ?.trim()
                                .orEmpty()
                            if (reply.isNotEmpty()) {
                                db.collection("users").document(uid)
                                    .collection("notifications").document(notifDocId)
                                    .update(
                                        mapOf(
                                            "read" to true,
                                            "replied" to true,
                                            "replyText" to reply.take(240),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                            }
                        }

                        ReelPulseNotifier.ACTION_QUICK_LIKE -> {
                            db.collection("users").document(uid)
                                .collection("notifications").document(notifDocId)
                                .update(
                                    mapOf(
                                        "read" to true,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            if (reelId.isNotBlank()) {
                                db.collection("reels").document(reelId)
                                    .update(
                                        mapOf(
                                            "pulseScore" to FieldValue.increment(5L),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                            }
                        }
                    }
                }
                if (intId != 0) {
                    NotificationManagerCompat.from(context).cancel(intId)
                }
            } catch (e: Exception) {
                Log.w("NotificationReceiver", "Failed to process action: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}

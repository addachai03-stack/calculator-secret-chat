package com.calculatorsecretchat

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class ChatPushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        // Deliberately do not upload unauthenticated tokens. Register only after
        // Firebase user auth is linked to the native app and the API session.
        getSharedPreferences("push_registration", MODE_PRIVATE)
            .edit().putString("pending_fcm_token", token).apply()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val type = data["type"] ?: "message"
        if (type == "call") {
            showIncomingCall(
                data["call_id"].orEmpty(),
                data["caller_name"] ?: "Incoming call",
                data["call_type"] ?: "audio"
            )
        } else {
            showMessageNotification(
                data["title"] ?: "Calculator",
                data["body"] ?: "New message",
                data["conversation_id"].orEmpty()
            )
        }
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_MESSAGES, "Messages", NotificationManager.IMPORTANCE_HIGH)
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_CALLS, "Incoming calls", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Incoming audio and video call alerts"
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    setSound(android.provider.Settings.System.DEFAULT_RINGTONE_URI, null)
                    enableVibration(true)
                }
            )
        }
    }

    private fun showMessageNotification(title: String, body: String, conversationId: String) {
        ensureChannels()
        val open = PendingIntent.getActivity(
            this, 200, Intent(this, MainActivity::class.java)
                .putExtra("conversation_id", conversationId)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_MESSAGES)
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(this).notify(conversationId.hashCode(), notification)
    }

    private fun showIncomingCall(callId: String, caller: String, callType: String) {
        ensureChannels()
        val answer = PendingIntent.getBroadcast(
            this, 301, Intent(this, CallActionReceiver::class.java)
                .setAction(CallActionReceiver.ACTION_ANSWER)
                .putExtra(CallActionReceiver.EXTRA_CALL_ID, callId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val decline = PendingIntent.getBroadcast(
            this, 302, Intent(this, CallActionReceiver::class.java)
                .setAction(CallActionReceiver.ACTION_DECLINE)
                .putExtra(CallActionReceiver.EXTRA_CALL_ID, callId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val fullScreen = PendingIntent.getActivity(
            this, 303, Intent(this, CallIncomingActivity::class.java)
                .putExtra(CallIncomingActivity.EXTRA_CALL_ID, callId)
                .putExtra(CallIncomingActivity.EXTRA_CALLER, caller)
                .putExtra(CallIncomingActivity.EXTRA_CALL_TYPE, callType)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val person = Person.Builder().setName(caller).setImportant(true).build()
        val builder = NotificationCompat.Builder(this, CHANNEL_CALLS)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(caller)
            .setContentText("Incoming ${callType} call")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setStyle(NotificationCompat.CallStyle.forIncomingCall(person, decline, answer))
        } else {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", decline)
            builder.addAction(android.R.drawable.sym_action_call, "Answer", answer)
        }
        NotificationManagerCompat.from(this).notify(callId.hashCode(), builder.build())
    }

    companion object {
        const val CHANNEL_MESSAGES = "calc_messages"
        const val CHANNEL_CALLS = "calc_calls"
    }
}

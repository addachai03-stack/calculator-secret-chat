package com.calculatorsecretchat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val callId = intent.getStringExtra(EXTRA_CALL_ID).orEmpty()
        val accepted = intent.action == ACTION_ANSWER
        context.getSharedPreferences("incoming_call_actions", Context.MODE_PRIVATE)
            .edit()
            .putString("last_call_id", callId)
            .putString("last_call_action", if (accepted) "answer_requested" else "declined")
            .putLong("last_call_action_at", System.currentTimeMillis())
            .apply()
        NotificationManagerCompat.from(context).cancel(callId.hashCode())
        if (accepted) {
            val open = Intent(context, MainActivity::class.java)
                .putExtra("pending_call_id", callId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            context.startActivity(open)
        }
    }

    companion object {
        const val ACTION_ANSWER = "com.calculatorsecretchat.CALL_ANSWER"
        const val ACTION_DECLINE = "com.calculatorsecretchat.CALL_DECLINE"
        const val EXTRA_CALL_ID = "call_id"
    }
}

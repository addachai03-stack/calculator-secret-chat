package com.calculatorsecretchat

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class CallIncomingActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        val callId = intent.getStringExtra(EXTRA_CALL_ID).orEmpty()
        val caller = intent.getStringExtra(EXTRA_CALLER) ?: "Incoming call"
        val callType = intent.getStringExtra(EXTRA_CALL_TYPE) ?: "audio"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(android.graphics.Color.BLACK)
        }
        root.addView(TextView(this).apply {
            text = caller
            textSize = 28f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Incoming ${callType} call"
            textSize = 16f
            setTextColor(android.graphics.Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 32)
        })
        root.addView(TextView(this).apply {
            text = "Answer/Decline notification controls are connected. Live call media and server signalling are not connected yet."
            textSize = 13f
            setTextColor(android.graphics.Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        })
        root.addView(Button(this).apply {
            text = "Answer request"
            setOnClickListener {
                sendBroadcast(Intent(this@CallIncomingActivity, CallActionReceiver::class.java)
                    .setAction(CallActionReceiver.ACTION_ANSWER)
                    .putExtra(CallActionReceiver.EXTRA_CALL_ID, callId))
                finish()
            }
        })
        root.addView(Button(this).apply {
            text = "Decline"
            setOnClickListener {
                sendBroadcast(Intent(this@CallIncomingActivity, CallActionReceiver::class.java)
                    .setAction(CallActionReceiver.ACTION_DECLINE)
                    .putExtra(CallActionReceiver.EXTRA_CALL_ID, callId))
                finish()
            }
        })
        setContentView(root)
    }

    companion object {
        const val EXTRA_CALL_ID = "incoming_call_id"
        const val EXTRA_CALLER = "caller_name"
        const val EXTRA_CALL_TYPE = "call_type"
    }
}

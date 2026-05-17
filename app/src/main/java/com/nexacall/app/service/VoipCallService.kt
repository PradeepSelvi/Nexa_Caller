package com.nexacall.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.nexacall.app.MainActivity
import com.nexacall.app.NexaCallApplication

/**
 * Foreground service for VoIP calls.
 * Keeps the call alive when the app is in the background.
 * Must post notification within 5 seconds of starting.
 */
class VoipCallService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val callerName = intent?.getStringExtra(EXTRA_CALLER_NAME) ?: "Unknown"
        val action = intent?.getStringExtra(EXTRA_ACTION) ?: ACTION_START

        when (action) {
            ACTION_START -> {
                startForeground(
                    NexaCallApplication.NOTIFICATION_ID_CALL,
                    buildOngoingCallNotification(callerName)
                )
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun buildOngoingCallNotification(callerName: String): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val endCallIntent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_END_CALL
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val endCallPi = PendingIntent.getActivity(
            this, 1, endCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NexaCallApplication.CHANNEL_ONGOING_CALL)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("NexaCall")
            .setContentText("On a call with $callerName")
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "End Call",
                endCallPi
            )
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_CALLER_NAME = "caller_name"
        const val EXTRA_ACTION = "action"
        const val ACTION_START = "start"
        const val ACTION_STOP = "stop"
    }
}

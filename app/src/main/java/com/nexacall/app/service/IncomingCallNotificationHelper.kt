package com.nexacall.app.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.nexacall.app.NexaCallApplication

/**
 * Helper for building incoming call notifications with full-screen intent.
 * 
 * On Android 10+, full-screen intents launch over the lock screen and turn on the display,
 * providing the native phone-call experience without FCM high-priority messages.
 */
object IncomingCallNotificationHelper {

    fun buildIncomingCallNotification(
        context: Context,
        callerName: String,
        callId: String,
        callerId: String,
        sdpOffer: String
    ): Notification {
        // Full-screen intent → launches IncomingCallActivity on lock screen
        val fullScreenIntent = Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(IncomingCallActivity.EXTRA_CALL_ID, callId)
            putExtra(IncomingCallActivity.EXTRA_CALLER_ID, callerId)
            putExtra(IncomingCallActivity.EXTRA_CALLER_NAME, callerName) // Issue #2: pass resolved name
            putExtra(IncomingCallActivity.EXTRA_SDP_OFFER, sdpOffer)
        }
        val fullScreenPi = PendingIntent.getActivity(
            context, 100, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Answer action
        val answerIntent = Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            action = IncomingCallActivity.ACTION_ANSWER
            putExtra(IncomingCallActivity.EXTRA_CALL_ID, callId)
            putExtra(IncomingCallActivity.EXTRA_CALLER_ID, callerId)
            putExtra(IncomingCallActivity.EXTRA_CALLER_NAME, callerName) // Issue #2: pass resolved name
            putExtra(IncomingCallActivity.EXTRA_SDP_OFFER, sdpOffer)
        }
        val answerPi = PendingIntent.getActivity(
            context, 101, answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Decline action
        val declineIntent = Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            action = IncomingCallActivity.ACTION_DECLINE
            putExtra(IncomingCallActivity.EXTRA_CALL_ID, callId)
            putExtra(IncomingCallActivity.EXTRA_CALLER_ID, callerId)
        }
        val declinePi = PendingIntent.getActivity(
            context, 102, declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, NexaCallApplication.CHANNEL_INCOMING_CALL)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("Incoming Call")
            .setContentText(callerName)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(false)
            .setTimeoutAfter(45_000) // Auto-dismiss after 45 seconds (missed call)
            .setFullScreenIntent(fullScreenPi, true) // Shows over lock screen
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Decline",
                declinePi
            )
            .addAction(
                android.R.drawable.ic_menu_call,
                "Answer",
                answerPi
            )
            .build()
    }

    /**
     * Dismiss the incoming call notification.
     */
    fun dismiss(context: Context) {
        val nm = context.getSystemService(android.app.NotificationManager::class.java)
        nm.cancel(NexaCallApplication.NOTIFICATION_ID_CALL)
    }
}

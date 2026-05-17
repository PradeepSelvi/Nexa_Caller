package com.nexacall.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.nexacall.app.data.remote.SupabaseProvider

/**
 * NexaCall Application class.
 * Initializes Supabase (with persistent session) and notification channels.
 */
class NexaCallApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Initialize Supabase with persistent session storage FIRST
        SupabaseProvider.init(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)

            // Ongoing call channel (low importance — no sound)
            val ongoingChannel = NotificationChannel(
                CHANNEL_ONGOING_CALL,
                "Ongoing Call",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows notification during active calls"
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(ongoingChannel)

            // Incoming call channel (high importance — heads-up with ringtone)
            val incomingChannel = NotificationChannel(
                CHANNEL_INCOMING_CALL,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming call alerts with ringtone and vibration"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .build()
                )
            }
            notificationManager.createNotificationChannel(incomingChannel)

            // Missed call channel
            val missedChannel = NotificationChannel(
                CHANNEL_MISSED_CALL,
                "Missed Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Missed call notifications"
            }
            notificationManager.createNotificationChannel(missedChannel)
        }
    }

    companion object {
        const val CHANNEL_ONGOING_CALL = "nexacall_ongoing"
        const val CHANNEL_INCOMING_CALL = "nexacall_incoming"
        const val CHANNEL_MISSED_CALL = "nexacall_missed"
        const val NOTIFICATION_ID_CALL = 1001
        const val NOTIFICATION_ID_MISSED = 1002
    }
}

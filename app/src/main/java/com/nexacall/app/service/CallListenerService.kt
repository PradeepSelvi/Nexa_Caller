package com.nexacall.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.nexacall.app.MainActivity
import com.nexacall.app.NexaCallApplication
import com.nexacall.app.data.model.SignalingMessage
import com.nexacall.app.data.model.SignalingType
import com.nexacall.app.data.remote.SignalingMessageBus
import com.nexacall.app.data.remote.SupabaseProvider
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.broadcastFlow
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Persistent Foreground Service that keeps the Supabase Realtime connection alive
 * to listen for incoming calls even when the app is in the background or the screen is off.
 *
 * This is the industrial-grade alternative to FCM — no Firebase project required.
 * Uses the same pattern as Signal, Telegram, and WhatsApp for background call detection.
 *
 * Lifecycle:
 * 1. Started after successful authentication
 * 2. Maintains Supabase Realtime WebSocket subscription
 * 3. On incoming OFFER → triggers full-screen IncomingCallActivity
 * 4. Acquires partial wake lock to prevent CPU sleep during signaling
 * 5. Stopped on sign-out
 */
class CallListenerService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var signalingChannel: RealtimeChannel? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var reconnectJob: Job? = null
    private var wakeLockRenewalJob: Job? = null
    private var retryCount = 0
    private var userId: String? = null

    companion object {
        private const val TAG = "CallListenerService"
        const val EXTRA_USER_ID = "user_id"
        const val ACTION_START = "start_listening"
        const val ACTION_STOP = "stop_listening"
        const val NOTIFICATION_ID_LISTENER = 1003

        /**
         * Starts the listener service for a specific user.
         */
        fun start(context: Context, userId: String) {
            val intent = Intent(context, CallListenerService::class.java).apply {
                putExtra(EXTRA_USER_ID, userId)
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        /**
         * Stops the listener service.
         */
        fun stop(context: Context) {
            val intent = Intent(context, CallListenerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                userId = intent.getStringExtra(EXTRA_USER_ID)
                if (userId != null) {
                    startForeground(NOTIFICATION_ID_LISTENER, buildListenerNotification())
                    connectSignaling()
                }
            }
            ACTION_STOP -> {
                disconnectSignaling()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY // Restart if killed by system
    }

    // ─── SIGNALING CONNECTION ───────────────────────────────────

    private fun connectSignaling() {
        scope.launch {
            try {
                val client = SupabaseProvider.client

                // Ensure realtime is connected first
                client.realtime.connect()

                signalingChannel = client.realtime.channel("signaling:$userId")

                // Listen for broadcast signals
                val broadcastFlow = signalingChannel!!.broadcastFlow<JsonObject>("signal")

                // Subscribe to channel
                signalingChannel!!.subscribe()
                retryCount = 0 // H4: Reset backoff on successful connection
                Log.d(TAG, "Connected to signaling channel for user: $userId")

                // Collect incoming signals
                broadcastFlow.collect { payload ->
                    handleIncomingSignal(payload)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Normal cancellation (service stopping) — don't reconnect
                Log.d(TAG, "Signaling cancelled (service stopping)")
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Signaling connection failed", e)
                scheduleReconnect()
            }
        }
    }

    private fun handleIncomingSignal(payload: JsonObject) {
        try {
            val receiverId = payload["receiver_id"]?.jsonPrimitive?.content ?: return
            if (receiverId != userId) return

            val type = payload["type"]?.jsonPrimitive?.content?.uppercase() ?: return
            val senderId = payload["sender_id"]?.jsonPrimitive?.content ?: return
            val callId = payload["call_id"]?.jsonPrimitive?.content ?: return
            val sdpPayload = payload["payload"]?.jsonPrimitive?.content ?: return

            when (SignalingType.valueOf(type)) {
                SignalingType.OFFER -> {
                    Log.d(TAG, "Incoming call from: $senderId")
                    // Resolve caller name then launch incoming call screen
                    scope.launch {
                        val callerName = resolveCallerName(senderId)
                        launchIncomingCallScreen(callId, senderId, callerName, sdpPayload)
                    }
                }
                else -> {
                    // Route non-OFFER signals through the singleton bus
                    // to the foreground ViewModel/WebRTC layer
                    scope.launch {
                        val signalingType = SignalingType.valueOf(type)
                        SignalingMessageBus.emit(
                            SignalingMessage(
                                type = signalingType,
                                callId = callId,
                                senderId = senderId,
                                receiverId = userId ?: return@launch,
                                payload = sdpPayload
                            )
                        )
                        Log.d(TAG, "Routed $type signal from $senderId via MessageBus")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling signal", e)
        }
    }

    /**
     * Resolve caller's display name from the profiles table.
     * Returns the UUID as fallback if profile lookup fails.
     */
    private suspend fun resolveCallerName(callerId: String): String {
        return try {
            val client = SupabaseProvider.client
            val profile = client.postgrest.from("profiles")
                .select {
                    filter { eq("id", callerId) }
                }
                .decodeSingleOrNull<com.nexacall.app.data.model.Profile>()
            profile?.displayName ?: callerId
        } catch (e: Exception) {
            Log.w(TAG, "Could not resolve caller name", e)
            callerId
        }
    }

    private fun launchIncomingCallScreen(
        callId: String,
        callerId: String,
        callerName: String,
        sdpOffer: String
    ) {
        val intent = Intent(this, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(IncomingCallActivity.EXTRA_CALL_ID, callId)
            putExtra(IncomingCallActivity.EXTRA_CALLER_ID, callerId)
            putExtra(IncomingCallActivity.EXTRA_CALLER_NAME, callerName)
            putExtra(IncomingCallActivity.EXTRA_SDP_OFFER, sdpOffer)
        }

        // Show full-screen notification for lock screen
        val notification = IncomingCallNotificationHelper.buildIncomingCallNotification(
            context = this,
            callerName = callerName,
            callId = callId,
            callerId = callerId,
            sdpOffer = sdpOffer
        )

        val notificationManager = getSystemService(android.app.NotificationManager::class.java)
        notificationManager.notify(NexaCallApplication.NOTIFICATION_ID_CALL, notification)

        // Also launch the activity directly
        startActivity(intent)
    }

    // ─── RECONNECTION ───────────────────────────────────────────

    /**
     * H4 fix: Exponential backoff — 5s, 10s, 20s, 40s, capped at 60s.
     */
    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val delayMs = (5000L * (1L shl retryCount.coerceAtMost(4)))
                .coerceAtMost(60_000L)
            Log.d(TAG, "Reconnecting in ${delayMs}ms (attempt ${retryCount + 1})")
            delay(delayMs)
            retryCount++
            connectSignaling()
        }
    }

    private fun disconnectSignaling() {
        scope.launch {
            try {
                signalingChannel?.unsubscribe()
                signalingChannel = null
            } catch (e: Exception) {
                Log.e(TAG, "Error disconnecting", e)
            }
        }
    }

    // ─── WAKE LOCK ──────────────────────────────────────────────

    /**
     * H2 fix: Acquire wake lock and renew every 9 minutes (before 10-min expiry).
     */
    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "NexaCall::CallListenerWakeLock"
        )
        wakeLockRenewalJob = scope.launch {
            while (true) {
                try {
                    wakeLock?.acquire(10 * 60 * 1000L)
                } catch (e: Exception) {
                    Log.e(TAG, "Wake lock acquire failed", e)
                }
                delay(9 * 60 * 1000L) // Renew at 9 minutes
            }
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing wake lock", e)
        }
    }

    // ─── NOTIFICATION ───────────────────────────────────────────

    private fun buildListenerNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NexaCallApplication.CHANNEL_ONGOING_CALL)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("NexaCall")
            .setContentText("Listening for incoming calls")
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_MIN) // Minimize visual impact
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    // ─── LIFECYCLE ──────────────────────────────────────────────

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        reconnectJob?.cancel()
        wakeLockRenewalJob?.cancel()
        disconnectSignaling()
        releaseWakeLock()
        scope.cancel()
    }
}

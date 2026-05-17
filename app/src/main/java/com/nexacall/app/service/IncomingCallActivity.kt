package com.nexacall.app.service

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.nexacall.app.data.remote.SignalingClient
import com.nexacall.app.ui.screens.call.IncomingCallScreen
import com.nexacall.app.ui.theme.NexaCallTheme
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Full-screen Activity launched over the lock screen for incoming calls.
 *
 * Features:
 * - Turns on screen and shows over lock screen (FLAG_SHOW_WHEN_LOCKED, FLAG_TURN_SCREEN_ON)
 * - Plays ringtone and vibrates
 * - Shows caller info with answer/decline buttons
 * - On answer → starts WebRTC answer flow and navigates to MainActivity
 * - On decline → sends CALL_REJECT signal and finishes
 *
 * Issue #2 fix: Reads EXTRA_CALLER_NAME (resolved by CallListenerService) to display
 *   the actual display name instead of a raw UUID.
 * Issue #3 fix: Properly disconnects ephemeral SignalingClient in declineCall().
 * Issue #4 fix: Forwards callerName through the answer intent to MainActivity.
 */
class IncomingCallActivity : ComponentActivity() {

    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    companion object {
        const val EXTRA_CALL_ID = "call_id"
        const val EXTRA_CALLER_ID = "caller_id"
        const val EXTRA_CALLER_NAME = "caller_name" // Issue #2: resolved display name
        const val EXTRA_SDP_OFFER = "sdp_offer"
        const val ACTION_ANSWER = "com.nexacall.ACTION_ANSWER"
        const val ACTION_DECLINE = "com.nexacall.ACTION_DECLINE"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Show over lock screen & turn on display
        configureWindowForIncomingCall()

        val callId = intent.getStringExtra(EXTRA_CALL_ID) ?: ""
        val callerId = intent.getStringExtra(EXTRA_CALLER_ID) ?: ""
        // Issue #2 fix: Use resolved caller name from CallListenerService, fallback to ID
        val callerName = intent.getStringExtra(EXTRA_CALLER_NAME) ?: callerId
        val sdpOffer = intent.getStringExtra(EXTRA_SDP_OFFER) ?: ""

        // Handle notification actions
        when (intent.action) {
            ACTION_ANSWER -> {
                answerCall(callId, callerId, callerName, sdpOffer)
                return
            }
            ACTION_DECLINE -> {
                declineCall(callId, callerId)
                return
            }
        }

        // Start ringtone & vibration
        startRinging()

        setContent {
            NexaCallTheme(darkTheme = true) {
                IncomingCallScreen(
                    callerName = callerName, // Issue #2: resolved name, not UUID
                    callerId = callerId,
                    onAnswer = {
                        stopRinging()
                        answerCall(callId, callerId, callerName, sdpOffer)
                    },
                    onDecline = {
                        stopRinging()
                        declineCall(callId, callerId)
                    }
                )
            }
        }
    }

    // ─── WINDOW CONFIGURATION ───────────────────────────────────

    private fun configureWindowForIncomingCall() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
    }

    // ─── RINGTONE & VIBRATION ───────────────────────────────────

    private fun startRinging() {
        try {
            // Ringtone
            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtone = RingtoneManager.getRingtone(this, ringtoneUri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                play()
            }

            // Vibration
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            val pattern = longArrayOf(0, 1000, 500, 1000, 500)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(pattern, 0) // 0 = repeat from index 0
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopRinging() {
        try {
            ringtone?.stop()
            ringtone = null
            vibrator?.cancel()
            vibrator = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ─── CALL ACTIONS ───────────────────────────────────────────

    /**
     * Issue #4 fix: callerName is now forwarded to MainActivity via EXTRA_CALLER_NAME
     * so the active call screen displays the resolved name, not the UUID.
     */
    private fun answerCall(callId: String, callerId: String, callerName: String, sdpOffer: String) {
        IncomingCallNotificationHelper.dismiss(this)

        // Navigate to MainActivity with answer intent
        val intent = android.content.Intent(this, com.nexacall.app.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                    android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
            action = "com.nexacall.ACTION_ANSWER_CALL"
            putExtra(EXTRA_CALL_ID, callId)
            putExtra(EXTRA_CALLER_ID, callerId)
            putExtra(EXTRA_CALLER_NAME, callerName) // Issue #4: pass resolved name
            putExtra(EXTRA_SDP_OFFER, sdpOffer)
        }
        startActivity(intent)
        finish()
    }

    /**
     * Issue #3 fix: The ephemeral SignalingClient is properly disconnected after
     * sending the reject signal, preventing leaked Realtime channels.
     */
    private fun declineCall(callId: String, callerId: String) {
        IncomingCallNotificationHelper.dismiss(this)

        // Send rejection signal and clean up
        scope.launch {
            var signalingClient: SignalingClient? = null
            try {
                val myUserId = com.nexacall.app.data.remote.SupabaseProvider.client
                    .auth.currentUserOrNull()?.id ?: return@launch
                signalingClient = SignalingClient(myUserId)
                signalingClient.sendCallReject(callId, callerId)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                // Issue #3: Always disconnect to prevent channel leak
                try {
                    signalingClient?.disconnect()
                } catch (_: Exception) {}
            }
        }

        finish()
    }

    // ─── LIFECYCLE ──────────────────────────────────────────────

    override fun onDestroy() {
        super.onDestroy()
        stopRinging()
    }
}

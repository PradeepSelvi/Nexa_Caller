package com.nexacall.app.data.remote

import android.util.Log
import com.nexacall.app.data.model.SignalingMessage
import com.nexacall.app.data.model.SignalingType
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Send-only signaling client using Supabase Realtime Broadcast for WebRTC signaling.
 *
 * Architecture (Issue #6 — Duplicate Signaling Fix):
 * - RECEIVING is handled exclusively by [CallListenerService] via a single
 *   Realtime subscription on "signaling:{userId}"
 * - CallListenerService routes signals through [SignalingMessageBus]
 * - This client is used ONLY for SENDING messages to remote peers
 * - To SEND, we broadcast on the RECEIVER's channel ("signaling:{receiverId}")
 *
 * Channel lifecycle:
 * - Remote channels are cached per-peer via Mutex-protected map to prevent
 *   the channel leak (Issue #3) where 20+ channels were created per call
 * - All channels are cleaned up on disconnect()
 *
 * BUG-1/BUG-4 fix: Channels are now fully awaited for subscription completion
 * before any broadcast. Previously, ConcurrentHashMap.getOrPut returned the
 * channel before subscribe() finished, causing ICE candidates and SDP answers
 * to be silently dropped by Supabase Realtime.
 */
class SignalingClient(
    private val userId: String
) {
    private val client = SupabaseProvider.client

    companion object {
        private const val TAG = "SignalingClient"
        private const val SUBSCRIBE_TIMEOUT_MS = 5000L
        private const val SUBSCRIBE_POLL_MS = 50L
    }

    // Mutex-protected cache of remote channels (key = remote userId)
    // Mutex serializes concurrent ICE candidate sends to prevent duplicate channels
    private val channelMutex = Mutex()
    private val remoteChannels = mutableMapOf<String, RealtimeChannel>()

    /**
     * Get or create a cached channel for sending to a specific user.
     *
     * BUG-1/BUG-4 fix: Uses Mutex to serialize access and waits for the channel
     * to reach SUBSCRIBED state before returning. This ensures all subsequent
     * broadcast() calls are sent on a fully active channel.
     *
     * Uses the SDK's native `blockUntilSubscribed = true` parameter (Supabase
     * Kotlin SDK 3.5.0+) which suspends until the Realtime server confirms
     * the channel is fully subscribed. This replaces manual polling.
     */
    private suspend fun getOrCreateRemoteChannel(remoteUserId: String): RealtimeChannel {
        return channelMutex.withLock {
            val existing = remoteChannels[remoteUserId]
            if (existing != null &&
                existing.status.value == RealtimeChannel.Status.SUBSCRIBED) {
                return@withLock existing
            }

            // Unsubscribe stale channel if present but not subscribed
            if (existing != null) {
                try { existing.unsubscribe() } catch (_: Exception) {}
            }

            val channel = client.realtime.channel("signaling:$remoteUserId")

            // blockUntilSubscribed = true suspends until the Realtime server
            // confirms SUBSCRIBED state — no manual polling needed.
            // This is the SDK's recommended approach for ensuring the channel
            // is ready before broadcasting.
            channel.subscribe(blockUntilSubscribed = true)

            Log.d(TAG, "Channel subscribed for $remoteUserId (status: ${channel.status.value})")
            remoteChannels[remoteUserId] = channel
            channel
        }
    }

    /**
     * Send a signaling message to a specific user via their channel.
     * Retries once on failure (handles transient Realtime disconnections).
     */
    suspend fun sendMessage(message: SignalingMessage) {
        val payload = buildJsonObject {
            put("type", message.type.name.lowercase())
            put("call_id", message.callId)
            put("sender_id", message.senderId)
            put("receiver_id", message.receiverId)
            put("payload", message.payload)
        }

        repeat(2) { attempt ->
            try {
                val receiverChannel = getOrCreateRemoteChannel(message.receiverId)
                receiverChannel.broadcast(event = "signal", message = payload)
                Log.d(TAG, "Sent ${message.type} to ${message.receiverId} (attempt ${attempt + 1})")
                return // Success
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send ${message.type} (attempt ${attempt + 1})", e)
                if (attempt == 0) {
                    // Evict stale channel so next attempt creates a fresh one
                    channelMutex.withLock {
                        remoteChannels.remove(message.receiverId)
                    }
                }
            }
        }
    }

    /**
     * Send a call request (SDP offer) to a callee.
     */
    suspend fun sendCallRequest(
        callId: String,
        calleeId: String,
        sdpOffer: String
    ) {
        sendMessage(
            SignalingMessage(
                type = SignalingType.OFFER,
                callId = callId,
                senderId = userId,
                receiverId = calleeId,
                payload = sdpOffer
            )
        )
    }

    /**
     * Send a call answer (SDP answer) to the caller.
     */
    suspend fun sendAnswer(
        callId: String,
        callerId: String,
        sdpAnswer: String
    ) {
        sendMessage(
            SignalingMessage(
                type = SignalingType.ANSWER,
                callId = callId,
                senderId = userId,
                receiverId = callerId,
                payload = sdpAnswer
            )
        )
    }

    /**
     * Send an ICE candidate to the remote peer.
     */
    suspend fun sendIceCandidate(
        callId: String,
        targetId: String,
        candidateJson: String
    ) {
        sendMessage(
            SignalingMessage(
                type = SignalingType.ICE_CANDIDATE,
                callId = callId,
                senderId = userId,
                receiverId = targetId,
                payload = candidateJson
            )
        )
    }

    /**
     * Send call end signal.
     */
    suspend fun sendCallEnd(
        callId: String,
        targetId: String,
        reason: String = "hangup"
    ) {
        sendMessage(
            SignalingMessage(
                type = SignalingType.CALL_END,
                callId = callId,
                senderId = userId,
                receiverId = targetId,
                payload = reason
            )
        )
    }

    /**
     * Send call rejection signal.
     */
    suspend fun sendCallReject(
        callId: String,
        targetId: String
    ) {
        sendMessage(
            SignalingMessage(
                type = SignalingType.CALL_REJECT,
                callId = callId,
                senderId = userId,
                receiverId = targetId,
                payload = "rejected"
            )
        )
    }

    /**
     * Send ICE restart offer to the remote peer during network recovery.
     * Uses ICE_RESTART type so the receiver handles it as a renegotiation,
     * not a new incoming call.
     */
    suspend fun sendIceRestart(
        callId: String,
        targetId: String,
        sdpOffer: String
    ) {
        sendMessage(
            SignalingMessage(
                type = SignalingType.ICE_RESTART,
                callId = callId,
                senderId = userId,
                receiverId = targetId,
                payload = sdpOffer
            )
        )
    }

    /**
     * Disconnect from all cached remote channels and release resources.
     */
    suspend fun disconnect() {
        channelMutex.withLock {
            remoteChannels.values.forEach { channel ->
                try {
                    channel.unsubscribe()
                } catch (_: Exception) {}
            }
            remoteChannels.clear()
        }
    }
}


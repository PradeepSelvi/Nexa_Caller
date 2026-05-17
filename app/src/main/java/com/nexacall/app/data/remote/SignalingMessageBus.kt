package com.nexacall.app.data.remote

import com.nexacall.app.data.model.SignalingMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Singleton message bus for routing signaling messages from the background
 * [CallListenerService] to the foreground ViewModel/WebRTC layer.
 *
 * Architecture:
 * - CallListenerService is the SOLE Supabase Realtime subscriber for `signaling:{userId}`
 * - For OFFER signals → service launches IncomingCallActivity directly
 * - For all other signals (ANSWER, ICE_CANDIDATE, CALL_END, CALL_REJECT) →
 *   service emits to this bus, and the foreground ViewModel collects from here
 * - SignalingClient is used ONLY for sending — no duplicate receiving subscription
 *
 * This eliminates Issue #6 (duplicate signaling) where both the service and
 * SignalingClient subscribed to the same channel, causing double-processing.
 */
object SignalingMessageBus {

    private val _messages = MutableSharedFlow<SignalingMessage>(
        extraBufferCapacity = 64,
        replay = 16 // BUG-2 fix: replay=1 caused ANSWER eviction by rapid ICE candidates
    )

    /**
     * Incoming signaling messages routed from CallListenerService.
     * Collected by MainViewModel to drive WebRTC state machine.
     */
    val messages: SharedFlow<SignalingMessage> = _messages

    /**
     * Emit a signaling message into the bus.
     * Called by CallListenerService for non-OFFER signals.
     */
    suspend fun emit(message: SignalingMessage) {
        _messages.emit(message)
    }
}

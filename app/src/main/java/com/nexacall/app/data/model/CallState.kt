package com.nexacall.app.data.model

/**
 * WebRTC call state machine.
 * Maps directly to UI screen routing.
 */
sealed class CallState {
    /** No active call */
    data object Idle : CallState()

    /** Outgoing call — waiting for callee to answer */
    data class Calling(
        val calleeId: String,
        val calleeName: String = "",
        val callId: String = ""
    ) : CallState()

    /** Incoming call — ringing */
    data class Ringing(
        val callerId: String,
        val callerName: String = "",
        val callId: String = "",
        val sdpOffer: String = ""
    ) : CallState()

    /** Call connected — audio flowing */
    data class Active(
        val remoteUserId: String = "",
        val remoteName: String = "",
        val callId: String = ""
    ) : CallState()

    /** Call on hold */
    data class Held(
        val remoteUserId: String = "",
        val remoteName: String = "",
        val callId: String = ""
    ) : CallState()

    /** Call ended */
    data class Ended(
        val reason: String = "hangup",
        val durationSeconds: Long = 0
    ) : CallState()

    /** Connection failed */
    data class Failed(
        val error: String = "connection_failed"
    ) : CallState()
}

/**
 * Audio route options during a call.
 */
enum class AudioRoute {
    EARPIECE,
    SPEAKER,
    BLUETOOTH,
    WIRED_HEADSET
}

/**
 * Call quality levels based on WebRTC stats.
 */
enum class CallQuality {
    EXCELLENT,
    GOOD,
    FAIR,
    POOR
}

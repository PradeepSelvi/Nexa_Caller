package com.nexacall.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * User profile stored in Supabase `profiles` table.
 */
@Serializable
data class Profile(
    val id: String = "",
    @SerialName("display_name")
    val displayName: String = "",
    @SerialName("phone_number")
    val phoneNumber: String = "",
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    val status: String = "available",
    @SerialName("is_online")
    val isOnline: Boolean = false,
    @SerialName("created_at")
    val createdAt: String = "",
    @SerialName("updated_at")
    val updatedAt: String = ""
)

/**
 * Contact entry in `contacts` table.
 */
@Serializable
data class Contact(
    val id: String = "",
    @SerialName("user_id")
    val userId: String = "",
    @SerialName("contact_user_id")
    val contactUserId: String = "",
    val nickname: String? = null,
    @SerialName("is_favorite")
    val isFavorite: Boolean = false,
    @SerialName("is_blocked")
    val isBlocked: Boolean = false,
    @SerialName("created_at")
    val createdAt: String = "",
    // Joined profile data
    val profile: Profile? = null
)

/**
 * Call log entry in `call_logs` table.
 */
@Serializable
data class CallLog(
    val id: String = "",
    @SerialName("caller_id")
    val callerId: String = "",
    @SerialName("callee_id")
    val calleeId: String = "",
    @SerialName("call_type")
    val callType: CallType = CallType.AUDIO,
    val status: CallStatus = CallStatus.MISSED,
    @SerialName("started_at")
    val startedAt: String = "",
    @SerialName("ended_at")
    val endedAt: String? = null,
    @SerialName("duration_seconds")
    val durationSeconds: Int = 0,
    @SerialName("created_at")
    val createdAt: String = ""
)

@Serializable
enum class CallType {
    @SerialName("audio") AUDIO,
    @SerialName("video") VIDEO
}

@Serializable
enum class CallStatus {
    @SerialName("missed") MISSED,
    @SerialName("answered") ANSWERED,
    @SerialName("declined") DECLINED,
    @SerialName("no_answer") NO_ANSWER,
    @SerialName("busy") BUSY,
    @SerialName("failed") FAILED
}

/**
 * FCM token entry for push notifications.
 */
@Serializable
data class FcmToken(
    val id: String = "",
    @SerialName("user_id")
    val userId: String = "",
    val token: String = "",
    val platform: String = "android",
    @SerialName("created_at")
    val createdAt: String = "",
    @SerialName("updated_at")
    val updatedAt: String = ""
)

/**
 * Signaling message for WebRTC via Supabase Realtime.
 */
@Serializable
data class SignalingMessage(
    val type: SignalingType,
    @SerialName("call_id")
    val callId: String,
    @SerialName("sender_id")
    val senderId: String,
    @SerialName("receiver_id")
    val receiverId: String,
    val payload: String = "" // SDP or ICE candidate JSON
)

@Serializable
enum class SignalingType {
    @SerialName("offer") OFFER,
    @SerialName("answer") ANSWER,
    @SerialName("ice_candidate") ICE_CANDIDATE,
    @SerialName("ice_restart") ICE_RESTART,
    @SerialName("call_request") CALL_REQUEST,
    @SerialName("call_end") CALL_END,
    @SerialName("call_reject") CALL_REJECT,
    @SerialName("call_busy") CALL_BUSY
}

/**
 * Call display model combining call log with contact profile info.
 */
data class CallLogDisplay(
    val callLog: CallLog,
    val contactProfile: Profile?,
    val isOutgoing: Boolean,
    val formattedTime: String = "",
    val formattedDuration: String = ""
)

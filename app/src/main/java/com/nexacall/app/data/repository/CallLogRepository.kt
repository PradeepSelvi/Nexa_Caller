package com.nexacall.app.data.repository

import com.nexacall.app.data.model.CallLog
import com.nexacall.app.data.model.CallStatus
import com.nexacall.app.data.model.CallType
import com.nexacall.app.data.model.Profile
import com.nexacall.app.data.remote.SupabaseProvider
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Repository for call history management via Supabase.
 */
class CallLogRepository {

    private val client = SupabaseProvider.client

    /**
     * Fetch recent call logs for the current user, ordered by newest first.
     */
    suspend fun getCallLogs(userId: String, limit: Long = 50): Result<List<CallLog>> = runCatching {
        client.postgrest.from("call_logs")
            .select {
                filter {
                    or {
                        eq("caller_id", userId)
                        eq("callee_id", userId)
                    }
                }
                order("created_at", Order.DESCENDING)
                limit(limit)
            }
            .decodeList<CallLog>()
    }

    /**
     * Create a new call log entry when a call starts.
     */
    suspend fun createCallLog(
        callerId: String,
        calleeId: String,
        callType: CallType = CallType.AUDIO
    ): Result<CallLog> = runCatching {
        client.postgrest.from("call_logs")
            .insert(
                buildJsonObject {
                    put("caller_id", callerId)
                    put("callee_id", calleeId)
                    put("call_type", callType.name.lowercase())
                    put("status", CallStatus.MISSED.name.lowercase())
                }
            )
            .decodeSingle<CallLog>()
    }

    /**
     * Update call log when call ends (answered/duration).
     */
    suspend fun updateCallLog(
        callLogId: String,
        status: CallStatus,
        durationSeconds: Int = 0
    ): Result<Unit> = runCatching {
        client.postgrest.from("call_logs").update(
            buildJsonObject {
                put("status", status.name.lowercase())
                put("duration_seconds", durationSeconds)
                put("ended_at", java.time.Instant.now().toString())
            }
        ) {
            filter { eq("id", callLogId) }
        }
    }

    /**
     * Delete a specific call log entry.
     */
    suspend fun deleteCallLog(callLogId: String): Result<Unit> = runCatching {
        client.postgrest.from("call_logs").delete {
            filter { eq("id", callLogId) }
        }
    }

    /**
     * Get a user's profile by ID (for displaying contact info in call logs).
     */
    suspend fun getProfile(userId: String): Result<Profile?> = runCatching {
        client.postgrest.from("profiles")
            .select {
                filter { eq("id", userId) }
            }
            .decodeSingleOrNull<Profile>()
    }

    /**
     * Search profiles by display name or phone number.
     */
    suspend fun searchProfiles(query: String): Result<List<Profile>> = runCatching {
        client.postgrest.from("profiles")
            .select {
                filter {
                    or {
                        ilike("display_name", "%$query%")
                        ilike("phone_number", "%$query%")
                    }
                }
                limit(20)
            }
            .decodeList<Profile>()
    }

    /**
     * Fetch all registered profiles (for contacts list).
     */
    suspend fun getAllProfiles(excludeUserId: String): Result<List<Profile>> = runCatching {
        client.postgrest.from("profiles")
            .select {
                filter {
                    neq("id", excludeUserId)
                }
                order("display_name", Order.ASCENDING)
            }
            .decodeList<Profile>()
    }
}

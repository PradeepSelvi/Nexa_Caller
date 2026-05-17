package com.nexacall.app.data.repository

import com.nexacall.app.data.model.Profile
import com.nexacall.app.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Repository for authentication and user profile management.
 *
 * Session lifecycle:
 * 1. On sign-in/sign-up → Supabase SDK saves tokens via [SharedPrefsSessionManager]
 * 2. On app restart → SDK auto-loads saved tokens and refreshes if needed
 * 3. On sign-out → tokens are cleared from storage
 * 4. Token auto-refresh is enabled (alwaysAutoRefresh = true)
 */
class AuthRepository {

    private val client = SupabaseProvider.client

    private val _currentProfile = MutableStateFlow<Profile?>(null)
    val currentProfile: StateFlow<Profile?> = _currentProfile

    val currentUserId: String?
        get() = client.auth.currentUserOrNull()?.id

    val isLoggedIn: Boolean
        get() = client.auth.currentUserOrNull() != null

    /**
     * Sign up with email and password, creating a profile.
     */
    suspend fun signUp(
        email: String,
        password: String,
        displayName: String,
        phoneNumber: String = ""
    ): Result<Unit> = runCatching {
        client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
        }

        // Create profile after sign up
        val userId = client.auth.currentUserOrNull()?.id ?: throw Exception("Sign up failed")
        val profile = Profile(
            id = userId,
            displayName = displayName,
            phoneNumber = phoneNumber
        )
        client.postgrest.from("profiles").insert(
            buildJsonObject {
                put("id", profile.id)
                put("display_name", profile.displayName)
                put("phone_number", profile.phoneNumber)
                put("status", "available")
                put("is_online", true)
            }
        )
        _currentProfile.value = profile
    }

    /**
     * Sign in with email and password.
     */
    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        fetchCurrentProfile()
    }

    /**
     * Sign out and clean up.
     */
    suspend fun signOut(): Result<Unit> = runCatching {
        // Set offline before signing out
        currentUserId?.let { uid ->
            try {
                client.postgrest.from("profiles").update(
                    buildJsonObject { put("is_online", false) }
                ) {
                    filter { eq("id", uid) }
                }
            } catch (_: Exception) {
                // Non-critical — proceed with sign-out even if this fails
            }
        }
        client.auth.signOut()
        _currentProfile.value = null
    }

    /**
     * Fetch the current user's profile from Supabase.
     */
    suspend fun fetchCurrentProfile(): Profile? {
        val userId = currentUserId ?: return null
        val profile = client.postgrest.from("profiles")
            .select {
                filter { eq("id", userId) }
            }
            .decodeSingleOrNull<Profile>()
        _currentProfile.value = profile
        return profile
    }

    /**
     * Update display name.
     */
    suspend fun updateDisplayName(name: String): Result<Unit> = runCatching {
        val userId = currentUserId ?: throw Exception("Not logged in")
        client.postgrest.from("profiles").update(
            buildJsonObject { put("display_name", name) }
        ) {
            filter { eq("id", userId) }
        }
        _currentProfile.value = _currentProfile.value?.copy(displayName = name)
    }

    /**
     * Update online status.
     */
    suspend fun setOnlineStatus(online: Boolean): Result<Unit> = runCatching {
        val userId = currentUserId ?: return@runCatching
        client.postgrest.from("profiles").update(
            buildJsonObject { put("is_online", online) }
        ) {
            filter { eq("id", userId) }
        }
    }

    /**
     * Restore session on app launch.
     *
     * The Supabase Auth SDK automatically loads the saved session from
     * SharedPrefsSessionManager. We wait for initialization to complete
     * and then check the session status.
     */
    suspend fun restoreSession(): Boolean {
        return try {
            // Wait for the SDK to finish loading session from storage
            client.auth.awaitInitialization()

            // Check if a valid session was restored
            val status = client.auth.sessionStatus.value
            if (status is SessionStatus.Authenticated) {
                fetchCurrentProfile()
                return true
            }

            false
        } catch (e: Exception) {
            // No saved session or token refresh failed → user needs to log in
            false
        }
    }

    /**
     * Get the session status flow for real-time session monitoring.
     * Can be used to detect session expiry and prompt re-login.
     */
    val sessionStatus: StateFlow<SessionStatus>
        get() = client.auth.sessionStatus
}

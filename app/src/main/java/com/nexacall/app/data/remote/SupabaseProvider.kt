package com.nexacall.app.data.remote

import android.content.Context
import com.nexacall.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

/**
 * Singleton Supabase client configuration with persistent session.
 *
 * The SDK's built-in SettingsSessionManager automatically persists
 * sessions on Android via multiplatform-settings (transitive dependency).
 * No custom SessionManager needed — the default handles:
 * - First launch (no session) gracefully
 * - Session save on sign-in
 * - Session restore on app restart
 * - Session clear on sign-out
 */
object SupabaseProvider {

    private var _client: SupabaseClient? = null

    val client: SupabaseClient
        get() = _client ?: throw IllegalStateException(
            "SupabaseProvider not initialized. Call SupabaseProvider.init(context) in Application.onCreate()"
        )

    /**
     * Initialize the Supabase client with application context.
     * Must be called once from [NexaCallApplication.onCreate].
     */
    fun init(context: Context) {
        if (_client != null) return // Already initialized

        _client = createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            install(Auth) {
                // Use SDK defaults — built-in SettingsSessionManager handles persistence
                alwaysAutoRefresh = true
                autoLoadFromStorage = true
                autoSaveToStorage = true
            }
            install(Postgrest)
            install(Realtime)
            install(Storage)
        }
    }
}

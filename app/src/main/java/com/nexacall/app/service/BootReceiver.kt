package com.nexacall.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.nexacall.app.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Boot receiver that restarts the CallListenerService after device reboot.
 * Only starts if a user session exists (user was previously logged in).
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action in listOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_LOCKED_BOOT_COMPLETED,
                "android.intent.action.QUICKBOOT_POWERON"
            )
        ) {
            Log.d("BootReceiver", "Device booted, checking for active session")

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val client = SupabaseProvider.client
                    val user = client.auth.currentUserOrNull()
                    if (user != null) {
                        Log.d("BootReceiver", "Active session found, starting CallListenerService")
                        CallListenerService.start(context, user.id)
                    } else {
                        Log.d("BootReceiver", "No active session, skipping")
                    }
                } catch (e: Exception) {
                    Log.e("BootReceiver", "Error checking session", e)
                }
            }
        }
    }
}

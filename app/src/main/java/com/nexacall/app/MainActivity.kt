package com.nexacall.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nexacall.app.data.model.CallState
import com.nexacall.app.navigation.Screen
import com.nexacall.app.service.IncomingCallActivity
import com.nexacall.app.ui.screens.auth.AuthScreen
import com.nexacall.app.ui.screens.call.ActiveCallScreen
import com.nexacall.app.ui.screens.call.OutgoingCallScreen
import com.nexacall.app.ui.screens.calllog.CallLogScreen
import com.nexacall.app.ui.screens.contacts.ContactsScreen
import com.nexacall.app.ui.screens.permissions.PermissionsScreen
import com.nexacall.app.ui.theme.NexaCallTheme
import com.nexacall.app.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    /**
     * C2 fix: Use StateFlow to make pending intents observable by Compose.
     * A plain `var` isn't observable — changes from onNewIntent were silently ignored.
     */
    private val _pendingIntent = MutableStateFlow<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Check if launched from IncomingCallActivity answer or notification end call
        if (intent?.action in listOf(ACTION_ANSWER_CALL, ACTION_END_CALL)) {
            _pendingIntent.value = intent
        }

        setContent {
            NexaCallTheme {
                val pendingIntent by _pendingIntent.collectAsStateWithLifecycle()
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NexaCallApp(
                        pendingIntent = pendingIntent,
                        onIntentConsumed = { _pendingIntent.value = null }
                    )
                }
            }
        }
    }

    /**
     * C2 fix: Emit into StateFlow so Compose observes the change and recomposes.
     * Handles both answer intents (from IncomingCallActivity) and end call
     * intents (from VoipCallService notification action).
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action in listOf(ACTION_ANSWER_CALL, ACTION_END_CALL)) {
            _pendingIntent.value = intent
        }
    }

    companion object {
        const val ACTION_ANSWER_CALL = "com.nexacall.ACTION_ANSWER_CALL"
        const val ACTION_END_CALL = "com.nexacall.ACTION_END_CALL"
    }
}

@Composable
fun NexaCallApp(
    pendingIntent: Intent? = null,
    onIntentConsumed: () -> Unit = {}
) {
    val viewModel: MainViewModel = viewModel()
    val navController = rememberNavController()

    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val callState by viewModel.callState.collectAsStateWithLifecycle()
    val callDuration by viewModel.callDuration.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val isSpeaker by viewModel.isSpeaker.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    // ─── C4 fix: Permission gate ─────────────────────────────────
    val context = LocalContext.current
    var hasRequiredPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasRequiredPermissions = permissions[Manifest.permission.RECORD_AUDIO] == true
    }

    // ─── C2 + H1 fix: Handle pending intents reactively ─────────
    LaunchedEffect(pendingIntent) {
        pendingIntent?.let { intent ->
            when (intent.action) {
                MainActivity.ACTION_ANSWER_CALL -> {
                    val callId = intent.getStringExtra(IncomingCallActivity.EXTRA_CALL_ID) ?: return@let
                    val callerId = intent.getStringExtra(IncomingCallActivity.EXTRA_CALLER_ID) ?: return@let
                    // Issue #4: Use pre-resolved caller name from the intent chain
                    val callerName = intent.getStringExtra(IncomingCallActivity.EXTRA_CALLER_NAME) ?: callerId
                    val sdpOffer = intent.getStringExtra(IncomingCallActivity.EXTRA_SDP_OFFER) ?: return@let
                    viewModel.answerIncomingCall(callId, callerId, callerName, sdpOffer)
                }
                MainActivity.ACTION_END_CALL -> {
                    viewModel.endCall()
                }
            }
            onIntentConsumed()
        }
    }

    // Navigate to call screen when call state changes
    LaunchedEffect(callState) {
        when (callState) {
            is CallState.Calling -> {
                navController.navigate(Screen.OutgoingCall.createRoute(
                    (callState as CallState.Calling).calleeId,
                    (callState as CallState.Calling).calleeName
                )) {
                    launchSingleTop = true
                }
            }
            is CallState.Active, is CallState.Held -> {
                if (navController.currentDestination?.route != Screen.ActiveCall.route) {
                    navController.navigate(Screen.ActiveCall.route) {
                        launchSingleTop = true
                    }
                }
            }
            is CallState.Ended, is CallState.Failed -> {
                // BUG-5 fix: Give user 1.5s visual feedback before navigating away
                // Without this delay, the screen disappears abruptly with no indication
                // of why the call ended (timeout, rejected, connection failed, etc.)
                kotlinx.coroutines.delay(1500)
                navController.popBackStack(Screen.CallLog.route, false)
                viewModel.resetCallState()
                viewModel.loadCallLogs()
            }
            else -> {}
        }
    }

    val startDestination = if (isLoggedIn) Screen.CallLog.route else Screen.Auth.route

    if (isLoading) {
        SplashScreen()
    } else if (!hasRequiredPermissions) {
        // C4 fix: Gate the app behind required permissions
        PermissionsScreen(
            onRequestPermissions = { perms ->
                permissionLauncher.launch(perms.toTypedArray())
            }
        )
    } else {
        NavHost(
            navController = navController,
            startDestination = startDestination
        ) {
            // Auth screen
            composable(Screen.Auth.route) {
                AuthScreen(
                    onSignIn = { email, password ->
                        viewModel.signIn(email, password)
                    },
                    onSignUp = { email, password, name ->
                        viewModel.signUp(email, password, name)
                    },
                    isLoading = isLoading,
                    errorMessage = authError
                )

                // Navigate when login succeeds
                LaunchedEffect(isLoggedIn) {
                    if (isLoggedIn) {
                        navController.navigate(Screen.CallLog.route) {
                            popUpTo(Screen.Auth.route) { inclusive = true }
                        }
                    }
                }
            }

            // Call Log (Home)
            composable(Screen.CallLog.route) {
                CallLogScreen(
                    callLogs = callLogs,
                    currentUserId = viewModel.authRepository.currentUserId ?: "",
                    onCallUser = { profile ->
                        viewModel.startCall(profile)
                    },
                    onNavigateToContacts = {
                        navController.navigate(Screen.Contacts.route)
                    },
                    onSignOut = {
                        viewModel.signOut()
                        navController.navigate(Screen.Auth.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            // Contacts
            composable(Screen.Contacts.route) {
                ContactsScreen(
                    profiles = profiles,
                    isLoading = false,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    onCallUser = { profile ->
                        viewModel.startCall(profile)
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Outgoing Call
            composable(
                route = Screen.OutgoingCall.route,
                arguments = listOf(
                    navArgument("calleeId") { type = NavType.StringType },
                    navArgument("calleeName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val calleeName = backStackEntry.arguments?.getString("calleeName") ?: ""
                OutgoingCallScreen(
                    calleeName = calleeName,
                    callState = callState,
                    isMuted = isMuted,
                    isSpeaker = isSpeaker,
                    onToggleMute = { viewModel.toggleMute() },
                    onToggleSpeaker = { viewModel.toggleSpeaker() },
                    onEndCall = { viewModel.endCall() }
                )
            }

            // Active Call
            composable(Screen.ActiveCall.route) {
                val remoteName = when (val state = callState) {
                    is CallState.Active -> state.remoteName
                    is CallState.Held -> state.remoteName
                    else -> ""
                }
                ActiveCallScreen(
                    remoteName = remoteName,
                    callState = callState,
                    callDuration = callDuration,
                    isMuted = isMuted,
                    isSpeaker = isSpeaker,
                    onToggleMute = { viewModel.toggleMute() },
                    onToggleSpeaker = { viewModel.toggleSpeaker() },
                    onToggleHold = { viewModel.toggleHold() },
                    onEndCall = { viewModel.endCall() }
                )
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                Modifier.animateContentSize()
            ),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.material3.CircularProgressIndicator(
            color = com.nexacall.app.ui.theme.BrandPrimary
        )
    }
}
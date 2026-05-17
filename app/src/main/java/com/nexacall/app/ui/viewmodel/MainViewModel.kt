package com.nexacall.app.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexacall.app.data.model.*
import com.nexacall.app.data.remote.SignalingClient
import com.nexacall.app.data.remote.SignalingMessageBus
import com.nexacall.app.data.repository.AuthRepository
import com.nexacall.app.data.repository.CallLogRepository
import com.nexacall.app.service.CallListenerService
import com.nexacall.app.service.VoipCallService
import com.nexacall.app.webrtc.WebRtcManager
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Main ViewModel orchestrating auth, signaling, WebRTC, and call state.
 * Manages the full call lifecycle including background listener service.
 *
 * BUG-6 fix: VoIP foreground service is now started for both outgoing AND incoming
 * answered calls (previously only outgoing calls started the service).
 *
 * BUG-7 fix: Signal listening and timer collection jobs are tracked and cancelled
 * before re-launching to prevent duplicate coroutines.
 *
 * FUNC-1 fix: Mute/Speaker StateFlows use stable backing flows instead of
 * dynamic `get()` delegation that created ephemeral dead flows.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "MainViewModel"
    }

    val authRepository = AuthRepository()
    val callLogRepository = CallLogRepository()

    // ─── Auth State ──────────────────────────────────────────
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError

    // ─── Call State ──────────────────────────────────────────
    private var signalingClient: SignalingClient? = null
    private var webRtcManager: WebRtcManager? = null

    private val _callState = MutableStateFlow<CallState>(CallState.Idle)
    val callState: StateFlow<CallState> = _callState

    // FUNC-1 fix: Stable backing StateFlows instead of dynamic get() delegation.
    // The old `get() = webRtcManager?.isMuted ?: MutableStateFlow(false)` created
    // a new dead MutableStateFlow each time WRM was null, so Compose would collect
    // from an ephemeral flow that never updates when the real WRM was created later.
    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted

    private val _isSpeaker = MutableStateFlow(false)
    val isSpeaker: StateFlow<Boolean> = _isSpeaker

    private val _callDuration = MutableStateFlow(0L)
    val callDuration: StateFlow<Long> = _callDuration
    private var durationTimer: Job? = null

    // BUG-7 fix: Track collection jobs to prevent duplicate coroutines
    private var signalingCollectionJob: Job? = null
    private var callStateCollectionJob: Job? = null
    private var callStateSyncJob: Job? = null
    private var voipServiceJob: Job? = null
    private var muteCollectionJob: Job? = null
    private var speakerCollectionJob: Job? = null

    // ─── Contacts & Call Logs ────────────────────────────────
    private val _profiles = MutableStateFlow<List<Profile>>(emptyList())
    val profiles: StateFlow<List<Profile>> = _profiles

    private val _callLogs = MutableStateFlow<List<Pair<CallLog, Profile?>>>(emptyList())
    val callLogs: StateFlow<List<Pair<CallLog, Profile?>>> = _callLogs

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    init {
        restoreSession()
        monitorSessionStatus()
    }

    // ─── AUTH ────────────────────────────────────────────────

    private fun restoreSession() {
        viewModelScope.launch {
            _isLoading.value = true
            val restored = authRepository.restoreSession()
            _isLoggedIn.value = restored
            if (restored) {
                initializeAfterLogin()
            }
            _isLoading.value = false
        }
    }

    /**
     * Monitor session status changes.
     * If the session expires or is invalidated, auto-logout the user.
     */
    private fun monitorSessionStatus() {
        viewModelScope.launch {
            authRepository.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.NotAuthenticated -> {
                        if (_isLoggedIn.value) {
                            // Session was invalidated (token expired, etc.)
                            _isLoggedIn.value = false
                            val app = getApplication<Application>()
                            CallListenerService.stop(app)
                        }
                    }
                    is SessionStatus.Authenticated -> {
                        // Session refreshed successfully — no action needed
                    }
                    else -> {}
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            authRepository.signIn(email, password)
                .onSuccess {
                    _isLoggedIn.value = true
                    initializeAfterLogin()
                }
                .onFailure {
                    _authError.value = it.message ?: "Sign in failed"
                }
            _isLoading.value = false
        }
    }

    fun signUp(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            authRepository.signUp(email, password, displayName)
                .onSuccess {
                    _isLoggedIn.value = true
                    initializeAfterLogin()
                }
                .onFailure {
                    _authError.value = it.message ?: "Sign up failed"
                }
            _isLoading.value = false
        }
    }

    fun signOut() {
        val app = getApplication<Application>()
        viewModelScope.launch {
            // Stop background listener
            CallListenerService.stop(app)
            signalingClient?.disconnect()
            authRepository.setOnlineStatus(false)
            authRepository.signOut()
            _isLoggedIn.value = false
            _callLogs.value = emptyList()
            _profiles.value = emptyList()
        }
    }

    // ─── POST-LOGIN INIT ────────────────────────────────────

    private fun initializeAfterLogin() {
        val userId = authRepository.currentUserId ?: return
        val app = getApplication<Application>()

        // C3 fix: Don't overwrite WebRtcManager if it has an active call.
        // Prevents the race where answerIncomingCall creates a WRM and then
        // restoreSession's initializeAfterLogin overwrites it.
        val existingState = webRtcManager?.callState?.value
        if (existingState != null && existingState !is CallState.Idle) {
            CallListenerService.start(app, userId)
            viewModelScope.launch { authRepository.setOnlineStatus(true) }
            loadCallLogs()
            loadProfiles()
            return
        }

        // Initialize WebRTC
        signalingClient = SignalingClient(userId)
        webRtcManager = WebRtcManager(app, signalingClient!!).apply { initialize() }

        // Start collecting signals and syncing state
        startCollectors()

        // Start background listener service
        CallListenerService.start(app, userId)

        // Set online
        viewModelScope.launch {
            authRepository.setOnlineStatus(true)
        }

        // Load data
        loadCallLogs()
        loadProfiles()
    }

    /**
     * Start all collection coroutines for signaling messages, call state sync,
     * VoIP service management, and mute/speaker state sync.
     *
     * BUG-7 fix: Cancels existing jobs before starting new ones to prevent
     * duplicate coroutines that cause 2x timer speed and state conflicts.
     */
    private fun startCollectors() {
        // Cancel any existing collectors to prevent duplicates
        signalingCollectionJob?.cancel()
        callStateCollectionJob?.cancel()
        callStateSyncJob?.cancel()
        voipServiceJob?.cancel()
        muteCollectionJob?.cancel()
        speakerCollectionJob?.cancel()

        // SignalingClient is send-only; receiving is handled by CallListenerService
        // via SignalingMessageBus (Issue #6 fix)
        signalingCollectionJob = viewModelScope.launch {
            SignalingMessageBus.messages.collect { message ->
                Log.d(TAG, "Received signal: ${message.type} from ${message.senderId}")
                when (message.type) {
                    SignalingType.ANSWER -> {
                        webRtcManager?.onRemoteAnswer(message.payload)
                    }
                    SignalingType.ICE_CANDIDATE -> {
                        webRtcManager?.addRemoteIceCandidate(message.payload)
                    }
                    SignalingType.CALL_END, SignalingType.CALL_REJECT -> {
                        webRtcManager?.onRemoteCallEnd(message.payload)
                        stopDurationTimer()
                    }
                    else -> {}
                }
            }
        }

        // Sync WebRTC call state → ViewModel call state
        callStateSyncJob = viewModelScope.launch {
            webRtcManager?.callState?.collect { state ->
                _callState.value = state
            }
        }

        // FUNC-1 fix: Sync WRM mute/speaker state → ViewModel stable flows
        muteCollectionJob = viewModelScope.launch {
            webRtcManager?.isMuted?.collect { muted ->
                _isMuted.value = muted
            }
        }

        speakerCollectionJob = viewModelScope.launch {
            webRtcManager?.isSpeaker?.collect { speaker ->
                _isSpeaker.value = speaker
            }
        }

        // Monitor call state for timer and VoIP service
        callStateCollectionJob = viewModelScope.launch {
            webRtcManager?.callState?.collect { state ->
                when (state) {
                    is CallState.Active -> startDurationTimer()
                    is CallState.Ended, is CallState.Failed -> stopDurationTimer()
                    else -> {}
                }
            }
        }

        // BUG-6 fix: Start VoIP foreground service for ALL active calls
        // (previously only started during initializeAfterLogin, not for
        // calls answered via answerIncomingCall when WRM was re-created)
        voipServiceJob = viewModelScope.launch {
            val app = getApplication<Application>()
            webRtcManager?.callState?.collect { state ->
                when (state) {
                    is CallState.Active -> {
                        val intent = android.content.Intent(app, VoipCallService::class.java).apply {
                            putExtra(VoipCallService.EXTRA_CALLER_NAME, state.remoteName)
                            putExtra(VoipCallService.EXTRA_ACTION, VoipCallService.ACTION_START)
                        }
                        androidx.core.content.ContextCompat.startForegroundService(app, intent)
                    }
                    is CallState.Ended, is CallState.Failed -> {
                        val intent = android.content.Intent(app, VoipCallService::class.java).apply {
                            putExtra(VoipCallService.EXTRA_ACTION, VoipCallService.ACTION_STOP)
                        }
                        app.startService(intent)
                    }
                    else -> {}
                }
            }
        }
    }

    // ─── CALL ACTIONS ───────────────────────────────────────

    // Track current call log ID for updating status when call ends
    private var currentCallLogId: String? = null

    fun startCall(profile: Profile) {
        val userId = authRepository.currentUserId ?: return
        webRtcManager?.startCall(profile.id, profile.displayName)

        // Create call log entry in Supabase
        viewModelScope.launch {
            callLogRepository.createCallLog(
                callerId = userId,
                calleeId = profile.id
            ).onSuccess { callLog ->
                currentCallLogId = callLog.id
            }
        }
    }

    /**
     * Answer an incoming call (called from IncomingCallActivity via MainActivity intent).
     *
     * Issue #1 fix: Creates a call log entry for the incoming call.
     * Issue #4 fix: Accepts pre-resolved callerName from the intent chain
     * instead of re-fetching from Supabase (eliminates race condition + latency).
     *
     * BUG-6 fix: Calls startCollectors() which now includes VoIP service management,
     * ensuring the foreground service starts for incoming answered calls too.
     *
     * BUG-7 fix: startCollectors() cancels previous collector jobs before creating
     * new ones, preventing duplicate timer/state coroutines.
     */
    fun answerIncomingCall(callId: String, callerId: String, callerName: String, sdpOffer: String) {
        if (webRtcManager == null) {
            val userId = authRepository.currentUserId ?: return
            val app = getApplication<Application>()
            signalingClient = SignalingClient(userId)
            webRtcManager = WebRtcManager(app, signalingClient!!).apply { initialize() }
        }

        // BUG-6 + BUG-7: Start (or restart) all collectors including VoIP service
        startCollectors()

        // Issue #4: Use pre-resolved callerName directly (no network round-trip)
        webRtcManager?.answerCall(callId, callerId, callerName, sdpOffer)

        // Issue #1: Create call log entry for the incoming answered call
        val userId = authRepository.currentUserId ?: return
        viewModelScope.launch {
            callLogRepository.createCallLog(
                callerId = callerId,
                calleeId = userId
            ).onSuccess { callLog ->
                currentCallLogId = callLog.id
            }
        }
    }

    fun toggleMute() {
        webRtcManager?.toggleMute()
    }

    fun toggleSpeaker() {
        webRtcManager?.toggleSpeaker()
    }

    fun toggleHold() {
        webRtcManager?.toggleHold()
    }

    fun endCall() {
        // Update call log with result
        val logId = currentCallLogId
        val duration = _callDuration.value.toInt()
        if (logId != null) {
            viewModelScope.launch {
                callLogRepository.updateCallLog(
                    callLogId = logId,
                    status = if (duration > 0) com.nexacall.app.data.model.CallStatus.ANSWERED
                             else com.nexacall.app.data.model.CallStatus.MISSED,
                    durationSeconds = duration
                )
            }
        }

        webRtcManager?.endCall()
        stopDurationTimer()
    }

    fun resetCallState() {
        webRtcManager?.resetToIdle()
        _callState.value = CallState.Idle
        _callDuration.value = 0
        _isMuted.value = false
        _isSpeaker.value = false
        currentCallLogId = null
    }

    // ─── TIMER ──────────────────────────────────────────────

    private fun startDurationTimer() {
        // BUG-7 fix: Only start if not already running
        if (durationTimer?.isActive == true) return
        _callDuration.value = 0
        durationTimer?.cancel()
        durationTimer = viewModelScope.launch {
            while (true) {
                delay(1000)
                _callDuration.value += 1
            }
        }
    }

    private fun stopDurationTimer() {
        durationTimer?.cancel()
        durationTimer = null
    }

    // ─── DATA LOADING ───────────────────────────────────────

    fun loadCallLogs() {
        val userId = authRepository.currentUserId ?: return
        viewModelScope.launch {
            callLogRepository.getCallLogs(userId)
                .onSuccess { logs ->
                    val logsWithProfiles = logs.map { log ->
                        val contactId = if (log.callerId == userId) log.calleeId else log.callerId
                        val profile = callLogRepository.getProfile(contactId).getOrNull()
                        log to profile
                    }
                    _callLogs.value = logsWithProfiles
                }
        }
    }

    fun loadProfiles() {
        val userId = authRepository.currentUserId ?: return
        viewModelScope.launch {
            callLogRepository.getAllProfiles(userId)
                .onSuccess { _profiles.value = it }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            loadProfiles()
        } else {
            viewModelScope.launch {
                callLogRepository.searchProfiles(query)
                    .onSuccess { _profiles.value = it }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            authRepository.setOnlineStatus(false)
            signalingClient?.disconnect()
        }
    }
}

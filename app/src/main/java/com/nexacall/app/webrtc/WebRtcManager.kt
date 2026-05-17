package com.nexacall.app.webrtc

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.nexacall.app.BuildConfig
import com.nexacall.app.data.model.CallQuality
import com.nexacall.app.data.model.CallState
import com.nexacall.app.data.remote.SignalingClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.webrtc.*
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

/**
 * WebRTC Manager — handles peer connection, audio tracks, ICE negotiation.
 * This is the core engine for VoIP calls.
 *
 * Issue #5 fix: Includes TURN servers for NAT traversal alongside STUN.
 * STUN-only fails for ~20% of users behind symmetric NAT (carrier-grade NAT,
 * corporate firewalls, etc.). TURN relays media when direct P2P is impossible.
 *
 * BUG-3 fix: Incoming ICE candidates are buffered until the remote description
 * is set. Without buffering, candidates arriving before setRemoteDescription
 * are silently rejected by WebRTC, causing ICE negotiation failure.
 */
class WebRtcManager(
    private val context: Context,
    private val signalingClient: SignalingClient
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    companion object {
        private const val TAG = "WebRtcManager"
    }

    private lateinit var peerConnectionFactory: PeerConnectionFactory
    private var peerConnection: PeerConnection? = null
    private var localAudioTrack: AudioTrack? = null
    private var audioSource: AudioSource? = null
    private var callTimeoutJob: Job? = null

    private val _callState = MutableStateFlow<CallState>(CallState.Idle)
    val callState: StateFlow<CallState> = _callState

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted

    private val _isSpeaker = MutableStateFlow(false)
    val isSpeaker: StateFlow<Boolean> = _isSpeaker

    private val _callQuality = MutableStateFlow(CallQuality.GOOD)
    val callQuality: StateFlow<CallQuality> = _callQuality

    private var currentCallId: String = ""
    private var remoteUserId: String = ""
    private var remoteName: String = ""

    // BUG-3 fix: Buffer incoming ICE candidates until remote description is set.
    // Without this, candidates arriving before setRemoteDescription are lost.
    private val pendingIceCandidates = CopyOnWriteArrayList<IceCandidate>()
    @Volatile
    private var isRemoteDescriptionSet = false

    // ICE restart support — recovers mid-call connectivity loss
    // (Wi-Fi ↔ cellular transitions, brief network drops)
    private var iceRestartCount = 0
    private val maxIceRestarts = 2
    private var iceRestartJob: Job? = null

    // Call quality monitoring — polls RTCStatsReport every 3 seconds
    private var statsPollingJob: Job? = null

    // ICE Servers — STUN (free) + TURN (Issue #5 fix for NAT traversal)
    // STUN: discovers public IP/port mapping (works for ~80% of NATs)
    // TURN: relays media when direct P2P fails (symmetric NAT, firewalls)
    private val iceServers = buildList {
        // Google STUN servers (free, no auth required)
        add(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer())
        add(PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer())
        add(PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer())

        // TURN server with credentials from BuildConfig (Issue #5 fix)
        // Handles symmetric NAT, carrier-grade NAT, corporate firewalls
        if (BuildConfig.TURN_URL.isNotBlank()) {
            add(
                PeerConnection.IceServer.builder(BuildConfig.TURN_URL)
                    .setUsername(BuildConfig.TURN_USERNAME)
                    .setPassword(BuildConfig.TURN_PASSWORD)
                    .createIceServer()
            )
            // Also add TURNS (TLS on port 443) for networks that block UDP
            val turnsUrl = BuildConfig.TURN_URL.replace("turn:", "turns:")
            add(
                PeerConnection.IceServer.builder(turnsUrl)
                    .setUsername(BuildConfig.TURN_USERNAME)
                    .setPassword(BuildConfig.TURN_PASSWORD)
                    .createIceServer()
            )
        }
    }

    /**
     * Initialize WebRTC factory. Must be called once on app start.
     */
    fun initialize() {
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(context)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
        )

        peerConnectionFactory = PeerConnectionFactory.builder()
            .setOptions(PeerConnectionFactory.Options().apply {
                networkIgnoreMask = 0
            })
            .createPeerConnectionFactory()
    }

    // ─── OUTGOING CALL ──────────────────────────────────────────

    /**
     * Start an outgoing call to a specific user.
     */
    fun startCall(calleeId: String, calleeName: String) {
        currentCallId = UUID.randomUUID().toString()
        remoteUserId = calleeId
        remoteName = calleeName
        isRemoteDescriptionSet = false
        pendingIceCandidates.clear()
        _callState.value = CallState.Calling(calleeId, calleeName, currentCallId)

        createPeerConnection()
        addLocalAudioTrack()
        startCallTimeout()

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        }

        peerConnection?.createOffer(object : SdpObserverAdapter() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                sdp ?: return
                peerConnection?.setLocalDescription(SdpObserverAdapter(), sdp)
                scope.launch {
                    signalingClient.sendCallRequest(currentCallId, calleeId, sdp.description)
                }
            }

            override fun onCreateFailure(error: String?) {
                Log.e(TAG, "Failed to create offer: $error")
                _callState.value = CallState.Failed("Failed to create offer: $error")
            }
        }, constraints)
    }

    /**
     * C5 fix: Auto-cancel outgoing call after 45 seconds with no answer.
     */
    private fun startCallTimeout() {
        callTimeoutJob?.cancel()
        callTimeoutJob = scope.launch {
            delay(45_000)
            if (_callState.value is CallState.Calling) {
                try { signalingClient.sendCallEnd(currentCallId, remoteUserId, "timeout") }
                catch (_: Exception) {}
                _callState.value = CallState.Failed("No answer — call timed out")
                cleanUp()
            }
        }
    }

    // ─── INCOMING CALL ──────────────────────────────────────────

    /**
     * Answer an incoming call with the received SDP offer.
     */
    fun answerCall(callId: String, callerId: String, callerName: String, sdpOffer: String) {
        currentCallId = callId
        remoteUserId = callerId
        remoteName = callerName
        isRemoteDescriptionSet = false
        pendingIceCandidates.clear()

        createPeerConnection()
        addLocalAudioTrack()

        // CRITICAL FIX: setRemoteDescription is ASYNC. createAnswer() MUST be called
        // only AFTER the remote description is fully set. Previously createAnswer()
        // was called immediately after setRemoteDescription(), racing against the
        // async callback. WebRTC requires the offer to be set before creating an answer.
        val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, sdpOffer)
        peerConnection?.setRemoteDescription(object : SdpObserverAdapter() {
            override fun onSetSuccess() {
                Log.d(TAG, "Remote description (offer) set successfully")
                isRemoteDescriptionSet = true
                drainPendingIceCandidates()

                // NOW create the answer — remote description is confirmed set
                val constraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                }

                peerConnection?.createAnswer(object : SdpObserverAdapter() {
                    override fun onCreateSuccess(sdp: SessionDescription?) {
                        sdp ?: return
                        peerConnection?.setLocalDescription(SdpObserverAdapter(), sdp)
                        scope.launch {
                            signalingClient.sendAnswer(currentCallId, callerId, sdp.description)
                        }
                    }

                    override fun onCreateFailure(error: String?) {
                        Log.e(TAG, "Failed to create answer: $error")
                        _callState.value = CallState.Failed("Failed to create answer: $error")
                    }
                }, constraints)
            }

            override fun onSetFailure(error: String?) {
                Log.e(TAG, "Failed to set remote description: $error")
                _callState.value = CallState.Failed("Failed to set remote description: $error")
            }
        }, remoteDesc)
    }

    // ─── HANDLE REMOTE SIGNALS ──────────────────────────────────

    /**
     * Handle remote SDP answer (caller side).
     *
     * BUG-3 fix: After setting the remote description, drains any ICE candidates
     * that arrived before the answer.
     */
    fun onRemoteAnswer(sdpAnswer: String) {
        val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, sdpAnswer)
        peerConnection?.setRemoteDescription(object : SdpObserverAdapter() {
            override fun onSetSuccess() {
                Log.d(TAG, "Remote description (answer) set successfully")
                isRemoteDescriptionSet = true
                drainPendingIceCandidates()
            }

            override fun onSetFailure(error: String?) {
                Log.e(TAG, "Failed to set remote answer: $error")
            }
        }, remoteDesc)
    }

    /**
     * Handle remote ICE candidate.
     *
     * BUG-3 fix: If the remote description hasn't been set yet, buffers the
     * candidate and applies it later in drainPendingIceCandidates().
     * Without buffering, addIceCandidate fails silently.
     */
    fun addRemoteIceCandidate(candidateJson: String) {
        try {
            val json = Json.parseToJsonElement(candidateJson).jsonObject
            val candidate = IceCandidate(
                json["sdpMid"]?.jsonPrimitive?.content ?: "",
                json["sdpMLineIndex"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0,
                json["candidate"]?.jsonPrimitive?.content ?: ""
            )

            if (isRemoteDescriptionSet) {
                peerConnection?.addIceCandidate(candidate)
                Log.d(TAG, "Added ICE candidate directly")
            } else {
                pendingIceCandidates.add(candidate)
                Log.d(TAG, "Buffered ICE candidate (remote desc not set yet, buffer size: ${pendingIceCandidates.size})")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing ICE candidate", e)
        }
    }

    /**
     * BUG-3 fix: Apply all buffered ICE candidates once remote description is set.
     */
    private fun drainPendingIceCandidates() {
        val pc = peerConnection ?: return
        val count = pendingIceCandidates.size
        if (count > 0) {
            Log.d(TAG, "Draining $count buffered ICE candidates")
            pendingIceCandidates.forEach { candidate ->
                pc.addIceCandidate(candidate)
            }
            pendingIceCandidates.clear()
        }
    }

    // ─── PEER CONNECTION ────────────────────────────────────────

    // ICE disconnection timeout — if DISCONNECTED for 30s without recovering,
    // end the call gracefully (matches native phone call behavior)
    private var iceDisconnectTimeoutJob: Job? = null

    private fun createPeerConnection() {
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            iceTransportsType = PeerConnection.IceTransportsType.ALL
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
            rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
        }

        peerConnection = peerConnectionFactory.createPeerConnection(
            rtcConfig,
            object : PeerConnection.Observer {
                override fun onIceCandidate(candidate: IceCandidate) {
                    val candidateJson = buildJsonObject {
                        put("sdpMid", candidate.sdpMid)
                        put("sdpMLineIndex", candidate.sdpMLineIndex)
                        put("candidate", candidate.sdp)
                    }.toString()

                    scope.launch {
                        signalingClient.sendIceCandidate(
                            currentCallId, remoteUserId, candidateJson
                        )
                    }
                }

                override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
                    Log.d(TAG, "ICE connection state: $state")
                    when (state) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            callTimeoutJob?.cancel()
                            iceDisconnectTimeoutJob?.cancel()
                            iceRestartJob?.cancel()
                            iceRestartCount = 0 // Reset on successful connection
                            _callState.value = CallState.Active(
                                remoteUserId, remoteName, currentCallId
                            )
                            setAudioMode()
                            startStatsPolling() // Start call quality monitoring
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED -> {
                            // ICE may reconnect (e.g. brief WiFi drop).
                            // Strategy: Try ICE restart after 3s, then timeout after 30s.
                            // This is the #1 strategy used by WhatsApp/Signal for
                            // recovering Wi-Fi↔cellular transitions mid-call.
                            Log.w(TAG, "ICE disconnected — attempting recovery")
                            iceDisconnectTimeoutJob?.cancel()

                            // Attempt ICE restart after 3s if not already recovered
                            iceRestartJob?.cancel()
                            iceRestartJob = scope.launch {
                                delay(3000)
                                Log.d(TAG, "ICE still disconnected after 3s — attempting ICE restart")
                                performIceRestart()
                            }

                            // Hard timeout: end call if ICE doesn't reconnect in 30s
                            iceDisconnectTimeoutJob = scope.launch {
                                delay(30_000)
                                if (peerConnection != null) {
                                    Log.e(TAG, "ICE did not reconnect in 30s — ending call")
                                    _callState.value = CallState.Failed("Connection lost")
                                    scope.launch {
                                        try { signalingClient.sendCallEnd(currentCallId, remoteUserId, "connection_lost") }
                                        catch (_: Exception) {}
                                    }
                                    cleanUp()
                                }
                            }
                        }
                        PeerConnection.IceConnectionState.FAILED -> {
                            Log.e(TAG, "ICE connection FAILED")
                            iceDisconnectTimeoutJob?.cancel()
                            iceRestartJob?.cancel()

                            // Try ICE restart before giving up — this recovers ~40% of
                            // FAILED states caused by transient network issues
                            if (iceRestartCount < maxIceRestarts) {
                                Log.d(TAG, "Attempting ICE restart on FAILED (attempt ${iceRestartCount + 1}/$maxIceRestarts)")
                                performIceRestart()
                            } else {
                                Log.e(TAG, "Max ICE restarts exceeded — ending call")
                                _callState.value = CallState.Failed("ICE connection failed")
                                cleanUp()
                            }
                        }
                        PeerConnection.IceConnectionState.CLOSED -> {
                            // CLOSED is triggered by our own close() call inside cleanUp().
                            // Do NOT call cleanUp() here — it's already running on the
                            // calling thread. Re-entering would double-dispose native
                            // resources (AudioTrack/PeerConnection) and SIGABRT.
                            iceDisconnectTimeoutJob?.cancel()
                            if (_callState.value !is CallState.Ended &&
                                _callState.value !is CallState.Failed) {
                                _callState.value = CallState.Ended("closed")
                            }
                        }
                        else -> {}
                    }
                }

                override fun onSignalingChange(state: PeerConnection.SignalingState?) {
                    Log.d(TAG, "Signaling state: $state")
                }
                override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {
                    Log.d(TAG, "ICE gathering state: $state")
                }
                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                override fun onAddStream(stream: MediaStream?) {}
                override fun onRemoveStream(stream: MediaStream?) {}
                override fun onDataChannel(channel: DataChannel?) {}
                override fun onRenegotiationNeeded() {}
                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                    // Remote audio track received — WebRTC plays it automatically
                    // via the default audio device (earpiece/speaker) when AudioMode
                    // is MODE_IN_COMMUNICATION. No manual routing needed.
                    Log.d(TAG, "Remote audio track received — audio should be flowing")
                }
            }
        )
    }

    // ─── ICE RESTART — Mid-call connectivity recovery ────────────

    /**
     * Perform an ICE restart to recover from DISCONNECTED/FAILED states.
     *
     * This is the #1 reliability strategy from WhatsApp/Signal architecture:
     * - Creates a new SDP offer with fresh ICE credentials (ice-ufrag/ice-pwd)
     * - Gathers new ICE candidates from the current network interface
     * - Sends the new offer to the remote peer for re-negotiation
     * - Remote peer responds with a new answer, completing the restart
     *
     * This recovers from Wi-Fi↔cellular handoffs, brief network drops,
     * and NAT rebinding without tearing down the entire call session.
     */
    private fun performIceRestart() {
        val pc = peerConnection ?: return
        iceRestartCount++

        // Reset ICE candidate buffering for the new offer/answer exchange
        isRemoteDescriptionSet = false
        pendingIceCandidates.clear()

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
        }

        pc.createOffer(object : SdpObserverAdapter() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                sdp ?: return
                pc.setLocalDescription(SdpObserverAdapter(), sdp)
                scope.launch {
                    Log.d(TAG, "ICE restart offer sent to $remoteUserId")
                    signalingClient.sendCallRequest(currentCallId, remoteUserId, sdp.description)
                }
            }

            override fun onCreateFailure(error: String?) {
                Log.e(TAG, "ICE restart offer creation failed: $error")
            }
        }, constraints)
    }

    // ─── CALL QUALITY MONITORING ─────────────────────────────────

    /**
     * Start polling RTCStatsReport every 3 seconds during active calls.
     * Monitors packet loss, jitter, and RTT to detect quality degradation
     * before the user notices it.
     *
     * Maps metrics to the CallQuality enum for UI display.
     */
    private fun startStatsPolling() {
        statsPollingJob?.cancel()
        statsPollingJob = scope.launch {
            while (true) {
                delay(3000)
                val pc = peerConnection ?: break
                pc.getStats { report ->
                    processStatsReport(report)
                }
            }
        }
    }

    /**
     * Process RTCStatsReport to calculate call quality.
     * Uses packet loss % as the primary quality indicator.
     */
    private fun processStatsReport(report: RTCStatsReport) {
        for (stat in report.statsMap.values) {
            if (stat.type == "inbound-rtp") {
                val packetsLost = (stat.members["packetsLost"] as? Number)?.toLong() ?: 0
                val packetsReceived = (stat.members["packetsReceived"] as? Number)?.toLong() ?: 0
                val totalPackets = packetsLost + packetsReceived

                if (totalPackets > 0) {
                    val lossPercent = (packetsLost.toDouble() / totalPackets) * 100
                    val jitter = (stat.members["jitter"] as? Number)?.toDouble() ?: 0.0

                    _callQuality.value = when {
                        lossPercent < 1.0 && jitter < 0.02 -> CallQuality.EXCELLENT
                        lossPercent < 3.0 && jitter < 0.05 -> CallQuality.GOOD
                        lossPercent < 8.0 && jitter < 0.1 -> CallQuality.FAIR
                        else -> CallQuality.POOR
                    }

                    Log.d(TAG, "Call quality: ${_callQuality.value} (loss: ${"%.1f".format(lossPercent)}%, jitter: ${"%.3f".format(jitter)}s)")
                }
                break // Only need one inbound-rtp stat
            }
        }
    }

    // ─── LOCAL AUDIO ────────────────────────────────────────────

    /**
     * Add local audio track with full audio processing pipeline.
     *
     * Guide §9.3: Uses 7 audio constraints for optimal voice quality:
     * - AEC (Acoustic Echo Cancellation) — removes speaker audio leaking into mic
     * - AGC (Automatic Gain Control) — normalizes volume
     * - NS (Noise Suppression) — removes background noise
     * - Highpass filter — removes low-frequency hum
     * - Level 2 variants enable enhanced processing modes
     */
    private fun addLocalAudioTrack() {
        val audioConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
            // Guide §9.3: Level 2 enhanced audio processing
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation2", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl2", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression2", "true"))
        }

        audioSource = peerConnectionFactory.createAudioSource(audioConstraints)
        localAudioTrack = peerConnectionFactory.createAudioTrack("NexaCallAudio", audioSource)
        localAudioTrack?.setEnabled(true)

        peerConnection?.addTrack(localAudioTrack, listOf("NexaCallStream"))
    }

    // ─── CALL CONTROLS ──────────────────────────────────────────

    fun toggleMute() {
        val newMuted = !_isMuted.value
        _isMuted.value = newMuted
        localAudioTrack?.setEnabled(!newMuted)
    }

    fun toggleSpeaker() {
        val newSpeaker = !_isSpeaker.value
        _isSpeaker.value = newSpeaker
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.isSpeakerphoneOn = newSpeaker
    }

    fun toggleHold() {
        val current = _callState.value
        when (current) {
            is CallState.Active -> {
                localAudioTrack?.setEnabled(false)
                _callState.value = CallState.Held(
                    current.remoteUserId, current.remoteName, current.callId
                )
            }
            is CallState.Held -> {
                localAudioTrack?.setEnabled(!_isMuted.value)
                _callState.value = CallState.Active(
                    current.remoteUserId, current.remoteName, current.callId
                )
            }
            else -> {}
        }
    }

    private fun setAudioMode() {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        @Suppress("DEPRECATION")
        audioManager.requestAudioFocus(
            null,
            AudioManager.STREAM_VOICE_CALL,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        )
    }

    /**
     * End the current call.
     */
    fun endCall() {
        scope.launch {
            signalingClient.sendCallEnd(currentCallId, remoteUserId)
        }
        _callState.value = CallState.Ended("hangup")
        cleanUp()
    }

    /**
     * Handle remote call end signal.
     */
    fun onRemoteCallEnd(reason: String = "remote_hangup") {
        _callState.value = CallState.Ended(reason)
        cleanUp()
    }

    /**
     * Thread-safe, idempotent cleanup. Can be called from the main thread
     * (endCall) or the WebRTC signaling thread (onIceConnectionChange).
     *
     * Uses capture-then-null to prevent double-dispose: references are read
     * and immediately nulled under @Synchronized, so a concurrent second call
     * sees null and skips disposal.
     */
    @Synchronized
    private fun cleanUp() {
        callTimeoutJob?.cancel()
        callTimeoutJob = null
        iceDisconnectTimeoutJob?.cancel()
        iceDisconnectTimeoutJob = null
        iceRestartJob?.cancel()
        iceRestartJob = null
        statsPollingJob?.cancel()
        statsPollingJob = null
        iceRestartCount = 0

        // BUG-3 fix: Clear ICE candidate buffer on cleanup
        pendingIceCandidates.clear()
        isRemoteDescriptionSet = false

        // Capture and null-out to prevent double-dispose from concurrent threads
        val track = localAudioTrack
        val source = audioSource
        val pc = peerConnection
        localAudioTrack = null
        audioSource = null
        peerConnection = null

        // Disposal order: close PC → dispose track → dispose source → dispose PC
        // close() detaches the native peer, dispose() frees native memory.
        try { pc?.close() } catch (_: Exception) {}
        try { track?.dispose() } catch (_: Exception) {}
        try { source?.dispose() } catch (_: Exception) {}
        try { pc?.dispose() } catch (_: Exception) {}

        _isMuted.value = false
        _isSpeaker.value = false

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.mode = AudioManager.MODE_NORMAL
        audioManager.isSpeakerphoneOn = false
        @Suppress("DEPRECATION")
        audioManager.abandonAudioFocus(null)
    }

    /**
     * Reset state back to idle (after navigating away from ended screen).
     */
    fun resetToIdle() {
        _callState.value = CallState.Idle
    }
}

/**
 * Adapter for SDP observer callbacks — provides no-op defaults.
 */
open class SdpObserverAdapter : SdpObserver {
    override fun onCreateSuccess(sdp: SessionDescription?) {}
    override fun onSetSuccess() {}
    override fun onCreateFailure(error: String?) {}
    override fun onSetFailure(error: String?) {}
}

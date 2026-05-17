# 📞 VOIP Calling Feature — Android Implementation Guide
> **Complete Research, Analysis & Ground-Level Implementation Reference**
> Covering WebRTC, SIP, NAT Traversal, Audio Processing, Android Telecom API, and more.

---

## Table of Contents

1. [Overview & Technology Landscape](#1-overview--technology-landscape)
2. [Communication Architecture — Ground Level](#2-communication-architecture--ground-level)
3. [Protocol Stack Analysis](#3-protocol-stack-analysis)
   - 3.1 [SIP — Session Initiation Protocol](#31-sip--session-initiation-protocol)
   - 3.2 [RTP / SRTP — Media Transport](#32-rtp--srtp--media-transport)
   - 3.3 [WebRTC — Peer-to-Peer Engine](#33-webrtc--peer-to-peer-engine)
4. [NAT Traversal — STUN / TURN / ICE](#4-nat-traversal--stun--turn--ice)
5. [Signaling Layer Design](#5-signaling-layer-design)
6. [Audio Processing Pipeline](#6-audio-processing-pipeline)
7. [Android Telecom API Integration](#7-android-telecom-api-integration)
8. [Implementation Algorithm — Level-by-Level](#8-implementation-algorithm--level-by-level)
9. [Full Android Implementation](#9-full-android-implementation)
   - 9.1 [Project Setup](#91-project-setup)
   - 9.2 [Signaling Server (Node.js)](#92-signaling-server-nodejs)
   - 9.3 [WebRTC Manager](#93-webrtc-manager)
   - 9.4 [Call Service & Android Telecom](#94-call-service--android-telecom)
   - 9.5 [Incoming Call Notification (FCM)](#95-incoming-call-notification-fcm)
   - 9.6 [UI Layer](#96-ui-layer)
10. [Security Implementation](#10-security-implementation)
11. [Performance & Quality Optimization](#11-performance--quality-optimization)
12. [Testing Strategy](#12-testing-strategy)
13. [Deployment Checklist](#13-deployment-checklist)

---

## 1. Overview & Technology Landscape

VOIP (Voice over Internet Protocol) on Android involves a layered system of protocols, OS APIs, and real-time media engines. This guide analyzes each layer and builds a production-grade implementation matching the quality found in apps like WhatsApp, Signal, and Google Meet.

### Technology Decision Matrix

| Approach | Pros | Cons | Best For |
|---|---|---|---|
| **WebRTC (Native)** | Full control, low latency, open source | Complex implementation | WhatsApp-style apps |
| **SIP + RTP** | Telecom-compatible, widely supported | Higher latency, complex NAT traversal | Enterprise PBX integration |
| **Agora / Twilio SDK** | Fast to market, managed infra | Vendor lock-in, cost at scale | Prototypes, small apps |
| **Jitsi SDK** | Open source, video+audio | Heavy dependency, less control | Open-source apps |

> **This guide uses WebRTC + custom signaling**, matching WhatsApp's architecture.

---

## 2. Communication Architecture — Ground Level

```
┌─────────────────────────────────────────────────────────────────┐
│                     VOIP SYSTEM LAYERS                          │
├─────────────────────────────────────────────────────────────────┤
│  LAYER 7 — APPLICATION                                          │
│  ┌─────────────┐  ┌─────────────┐  ┌───────────────────────┐   │
│  │  Android UI │  │  Call Logic │  │   CallsManager (Jetpack│   │
│  │  (Activity) │  │  (ViewModel)│  │     Telecom API)       │   │
│  └──────┬──────┘  └──────┬──────┘  └──────────┬────────────┘   │
├─────────┼────────────────┼─────────────────────┼───────────────┤
│  LAYER 6 — SIGNALING                            │               │
│  ┌──────▼─────────────────▼────────────┐        │               │
│  │   WebSocket / Firebase / XMPP       │        │               │
│  │   SDP Offer / Answer Exchange       │        │               │
│  │   ICE Candidate Exchange            │        │               │
│  └──────────────────────┬─────────────┘        │               │
├─────────────────────────┼──────────────────────┼───────────────┤
│  LAYER 5 — PEER CONNECTION                      │               │
│  ┌──────────────────────▼──────────────────┐    │               │
│  │         RTCPeerConnection               │    │               │
│  │   ┌──────────┐  ┌────────────────────┐  │    │               │
│  │   │   ICE    │  │  DTLS Handshake    │  │    │               │
│  │   │  Agent   │  │  (Key Exchange)    │  │    │               │
│  │   └────┬─────┘  └────────────────────┘  │    │               │
│  └────────┼────────────────────────────────┘    │               │
├───────────┼─────────────────────────────────────┼───────────────┤
│  LAYER 4 — NAT TRAVERSAL                         │               │
│  ┌────────▼──────────────────────────────┐       │               │
│  │  STUN Server → Discover Public IP     │       │               │
│  │  TURN Server → Relay (Fallback)       │       │               │
│  │  ICE → Tries all candidate pairs      │       │               │
│  └───────────────────────────────────────┘       │               │
├──────────────────────────────────────────────────┼───────────────┤
│  LAYER 3 — MEDIA TRANSPORT                        │               │
│  ┌────────────────────────────────────────┐       │               │
│  │   SRTP (Secure RTP) for Audio         │       │               │
│  │   ┌──────────────────────────────┐    │       │               │
│  │   │  Opus Codec (6–510 kbps)     │    │       │               │
│  │   │  AEC + NS + AGC Processing   │    │       │               │
│  │   │  NetEQ Jitter Buffer         │    │       │               │
│  │   └──────────────────────────────┘    │       │               │
│  └────────────────────────────────────────┘       │               │
├───────────────────────────────────────────────────┼───────────────┤
│  LAYER 2 — ANDROID OS                             │               │
│  ┌───────────────────────────────────────┐  ◄─────┘               │
│  │  AudioManager / AudioFocus            │                        │
│  │  Foreground Service                   │                        │
│  │  FCM Push (Wake on incoming call)     │                        │
│  └───────────────────────────────────────┘                        │
├───────────────────────────────────────────────────────────────────┤
│  LAYER 1 — NETWORK                                                │
│  UDP (primary) → TCP (fallback) → TLS (signaling)                │
└───────────────────────────────────────────────────────────────────┘
```

---

## 3. Protocol Stack Analysis

### 3.1 SIP — Session Initiation Protocol

SIP is a text-based signaling protocol (RFC 3261) used for initiating, modifying, and terminating real-time sessions. Though WhatsApp uses a proprietary signaling layer, SIP is the telecom-compatible standard.

**SIP Message Flow — INVITE Transaction:**

```
Caller          SIP Proxy           Callee
  │                 │                  │
  │── INVITE ──────►│                  │
  │                 │── INVITE ───────►│
  │◄── 100 Trying ──│                  │
  │                 │◄─ 180 Ringing ───│
  │◄── 180 Ringing ─│                  │
  │                 │◄─ 200 OK ────────│  (SDP Answer)
  │◄── 200 OK ──────│                  │
  │── ACK ─────────►│                  │
  │                 │── ACK ──────────►│
  │════════════ RTP Audio Stream ══════│
  │── BYE ─────────►│                  │
  │                 │── BYE ──────────►│
  │◄── 200 OK ──────│◄─ 200 OK ────────│
```

**SDP (Session Description Protocol) Example:**

```sdp
v=0
o=caller 2890844526 2890844526 IN IP4 192.168.1.100
s=VoIP Call
c=IN IP4 203.0.113.10          ; ← Public IP discovered via STUN
t=0 0
m=audio 49170 RTP/SAVP 111     ; ← Port + Secure RTP + Opus payload type
a=rtpmap:111 opus/48000/2      ; ← Opus codec at 48kHz, 2 channels
a=fmtp:111 minptime=10;useinbandfec=1
a=rtcp-fb:111 nack             ; ← Negative ACK for retransmission
a=ice-ufrag:F7gI               ; ← ICE credentials
a=ice-pwd:x9cml/YzichV2+fjnkuCHE
a=fingerprint:sha-256 D1:...   ; ← DTLS certificate fingerprint
a=setup:actpass
a=candidate:1 1 UDP 2130706431 192.168.1.100 49170 typ host
a=candidate:2 1 UDP 1694498815 203.0.113.10 49170 typ srflx
```

---

### 3.2 RTP / SRTP — Media Transport

RTP (Real-time Transport Protocol) carries the audio payload. SRTP adds encryption (AES-128/256).

**RTP Packet Structure:**

```
 0                   1                   2                   3
 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
├─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┼─┤
│V=2│P│X│  CC   │M│    PT     │         Sequence Number           │
├───────────────────────────────────────────────────────────────────┤
│                           Timestamp                               │
├───────────────────────────────────────────────────────────────────┤
│                             SSRC                                  │
├───────────────────────────────────────────────────────────────────┤
│                    Opus-Encoded Audio Payload                     │
└───────────────────────────────────────────────────────────────────┘

V   = Version (2)
PT  = Payload Type (111 = Opus)
SSRC= Synchronization Source (unique stream ID)
```

**SRTP Encryption Layer:**

```
RTP Packet  →  AES-128-CM Encryption  →  HMAC-SHA1 Auth Tag  →  SRTP Packet
                       ↑
              DTLS handshake derives keys
```

---

### 3.3 WebRTC — Peer-to-Peer Engine

WebRTC is the primary engine for Android VOIP. It handles everything from ICE negotiation to audio encoding.

**WebRTC Internal Architecture:**

```
┌────────────────────────────────────────────────────────────────┐
│                     WebRTC Native (Android)                    │
├──────────────────────┬─────────────────────────────────────────┤
│   VoiceEngine        │   VideoEngine (not needed for audio)    │
│  ┌────────────────┐  │                                         │
│  │ Opus Encoder   │  │                                         │
│  │ Opus Decoder   │  │                                         │
│  │ NetEQ Buffer   │  │                                         │
│  │ AEC (Echo)     │  │                                         │
│  │ NS (Noise)     │  │                                         │
│  │ AGC (Gain)     │  │                                         │
│  └────────────────┘  │                                         │
├──────────────────────┴─────────────────────────────────────────┤
│                    Transport / ICE                              │
│  ┌─────────────┐  ┌──────────────┐  ┌───────────────────────┐  │
│  │ ICE Agent   │  │ DTLS-SRTP    │  │ SCTP (Data Channel)   │  │
│  └─────────────┘  └──────────────┘  └───────────────────────┘  │
├────────────────────────────────────────────────────────────────┤
│                    Network I/O                                  │
│              UDP sockets (primary) / TCP (fallback)            │
└────────────────────────────────────────────────────────────────┘
```

---

## 4. NAT Traversal — STUN / TURN / ICE

The majority of mobile devices sit behind NAT (Network Address Translation). Without NAT traversal, two devices cannot directly exchange RTP packets.

### NAT Types and Their Challenges

```
NAT Type         STUN Works?   TURN Needed?   Notes
─────────────────────────────────────────────────────────
Full Cone        ✅ Yes        ❌ No          Any external host can send
Restricted Cone  ✅ Yes        ❌ No          Must initiate contact first
Port Restricted  ✅ Yes        ❌ No          Both IP and port must match
Symmetric        ❌ No         ✅ Required    Different port per destination
```

### STUN Flow (Session Traversal Utilities for NAT)

```
Mobile Device (10.0.0.5:12345)         STUN Server (stun.l.google.com:19302)
         │                                          │
         │─── STUN Binding Request ────────────────►│
         │    (UDP, from 10.0.0.5:12345)            │
         │                                          │  Sees request from
         │                                          │  203.0.113.50:54321
         │◄── STUN Binding Response ────────────────│
         │    XOR-MAPPED-ADDRESS: 203.0.113.50:54321│
         │                                          │
    ✅ Now knows its public IP and port
```

### ICE Candidate Types (Priority Order)

```
Priority  Type        Description
────────────────────────────────────────────────────────────
1st       host        Local interface IP (fastest, LAN only)
2nd       srflx       Server Reflexive — public IP via STUN
3rd       prflx       Peer Reflexive — discovered during connectivity check
4th       relay       TURN relay — always works (highest latency)
```

### ICE Connection Algorithm

```
Caller                          Callee
  │                               │
  │  Gather host candidates       │  Gather host candidates
  │  Query STUN → srflx           │  Query STUN → srflx
  │  Allocate TURN → relay        │  Allocate TURN → relay
  │                               │
  │── ICE candidates ────────────►│  (via Signaling)
  │◄─ ICE candidates ─────────────│
  │                               │
  │  Form candidate pairs         │
  │  Priority sort                │
  │                               │
  │── STUN Binding (host-host) ──►│  Check #1: Direct LAN
  │◄─ STUN Binding ───────────────│  ✅ If LAN → use this!
  │                               │
  │── STUN Binding (srflx-srflx)─►│  Check #2: P2P via STUN
  │◄─ STUN Binding ───────────────│  ✅ If works → use this!
  │                               │
  │── TURN relay ────────────────►│  Check #3: Relay fallback
  │◄─ TURN relay ─────────────────│  ✅ Always works
  │                               │
  │  Select best pair             │
  │═══════════ RTP Stream ════════│
```

### TURN Server Configuration (coturn)

```ini
# /etc/coturn/turnserver.conf
listening-port=3478
tls-listening-port=5349
fingerprint
lt-cred-mech
use-auth-secret
static-auth-secret=YOUR_STRONG_SECRET
realm=yourdomain.com
total-quota=100
bps-capacity=0
stale-nonce
no-multicast-peers
# TLS certificates
cert=/etc/letsencrypt/live/yourdomain.com/fullchain.pem
pkey=/etc/letsencrypt/live/yourdomain.com/privkey.pem
```

---

## 5. Signaling Layer Design

Signaling is the out-of-band channel used to exchange SDP and ICE candidates. It does NOT carry audio.

### WebSocket Signaling Protocol (Custom)

```json
// Message Types
{
  "type": "register",
  "userId": "user_abc123",
  "token": "jwt_token"
}

{
  "type": "call_request",
  "callId": "call_xyz",
  "callerId": "user_abc123",
  "calleeId": "user_def456",
  "sdpOffer": "v=0\r\no=..."
}

{
  "type": "call_answer",
  "callId": "call_xyz",
  "sdpAnswer": "v=0\r\no=..."
}

{
  "type": "ice_candidate",
  "callId": "call_xyz",
  "candidate": {
    "sdpMid": "audio",
    "sdpMLineIndex": 0,
    "candidate": "candidate:1 1 UDP 2130706431 ..."
  }
}

{
  "type": "call_end",
  "callId": "call_xyz",
  "reason": "hangup"  // "hangup" | "rejected" | "busy" | "no_answer"
}
```

### Signaling State Machine

```
                          ┌─────────────────────────────────┐
                          │                                 │
                    IDLE  │                                 │
                     │    │◄──── call_end (any state) ──────┤
                     │    │                                 │
              [outgoing]  │  [incoming]                     │
                     │    │     │                           │
                     ▼    │     ▼                           │
              CALLING ────┤   RINGING                       │
                 │        │     │                           │
          [answer recv]   │  [accept]                       │
                 │        │     │                           │
                 └────────┼─────┘                           │
                          ▼                                 │
                     ICE_NEGOTIATING                        │
                          │                                 │
                  [ICE connected]                           │
                          │                                 │
                          ▼                                 │
                       ACTIVE ──────────────────────────────┘
                          │
                      [hold]
                          │
                          ▼
                        HELD
```

---

## 6. Audio Processing Pipeline

### Signal Path (Microphone → Network → Speaker)

```
CAPTURE SIDE (Local):
────────────────────────────────────────────────────────────────
Microphone
    │ 16-bit PCM @ 48 kHz, mono
    ▼
[AEC — Acoustic Echo Cancellation]
    │ Removes speaker audio leaking into mic
    ▼
[NS — Noise Suppression]
    │ Removes background noise (fans, traffic)
    ▼
[AGC — Automatic Gain Control]
    │ Normalizes volume to -18 dBFS target
    ▼
[VAD — Voice Activity Detection]
    │ Detect speech vs silence
    ▼
[Opus Encoder]
    │ Bitrate: 16–32 kbps (voice), 20ms frames
    │ FEC enabled (Forward Error Correction)
    │ DTX enabled (Discontinuous Transmission — saves bandwidth in silence)
    ▼
[SRTP Encapsulation]
    │ AES-128-CM + HMAC-SHA1
    ▼
[UDP → Internet → TURN/Direct]

RECEIVE SIDE (Remote):
────────────────────────────────────────────────────────────────
[UDP from Network]
    │
    ▼
[SRTP Decrypt]
    │
    ▼
[NetEQ — Dynamic Jitter Buffer]
    │ Target: 20–150ms adaptive buffer
    │ Handles: packet reorder, loss concealment, jitter
    ▼
[Opus Decoder]
    │ With PLC (Packet Loss Concealment) up to 10% loss
    ▼
[AudioTrack → Speaker]
```

### Opus Codec Configuration for VOIP

```kotlin
// Optimal Opus settings for voice calls
val opusConfig = mapOf(
    "maxaveragebitrate" to "32000",   // 32 kbps (voice quality)
    "maxplaybackrate" to "16000",     // 16 kHz (wideband speech)
    "useinbandfec" to "1",            // Forward Error Correction
    "usedtx" to "1",                  // Discontinuous Transmission
    "stereo" to "0",                  // Mono for voice
    "minptime" to "10"                // Min packet time 10ms
)
```

### Audio Quality Thresholds (MOS Score Reference)

```
MOS Score   Quality     Packet Loss   Jitter    Latency
─────────────────────────────────────────────────────────
5.0         Excellent   0%            <10ms     <100ms
4.0         Good        1–3%          10–30ms   100–200ms
3.5         Fair        3–5%          30–50ms   200–300ms
3.0         Poor        5–10%         50–100ms  300–400ms
<3.0        Bad         >10%          >100ms    >400ms
```

---

## 7. Android Telecom API Integration

### Architecture Options (Android API Levels)

```
Android 14+ (API 34+)  →  Core-Telecom Jetpack (CallsManager)  ← RECOMMENDED
Android 9–13 (API 28–33)  →  ConnectionService + TelecomManager
Android 6–8 (API 23–27)  →  ConnectionService (basic)
```

### Core-Telecom Jetpack (Recommended for new apps)

```
CallsManager
    │
    ├── addCall()         → Registers call with Android Telecom
    ├── removeCall()      → Unregisters call
    ├── onAnswerCall()    → Callback from system/Bluetooth/WearOS
    ├── onSetCallActive() → Call connected
    ├── onSetCallInactive()→ Hold
    └── onSetCallDisconnected() → Hangup

Benefits:
  ✅ Bluetooth headset control
  ✅ WearOS / Android Auto
  ✅ System audio routing
  ✅ Interoperability with phone calls
  ✅ Call silence support
  ✅ Handles foreground service requirements automatically
```

---

## 8. Implementation Algorithm — Level-by-Level

### Level 0 — Boot & Registration

```
App Launch
  │
  ├── Connect WebSocket to Signaling Server
  ├── Send { type: "register", userId, token }
  ├── Initialize FCM → send FCM token to server
  └── App is ready to receive calls

App Background / Killed
  ├── FCM data message arrives (incoming call)
  ├── App woken via FCM high-priority message
  └── Show incoming call notification → user taps → app opens
```

### Level 1 — Outgoing Call Initiation

```
User taps "Call"
  │
  1. Create RTCPeerConnection(iceServers)
  2. Add local audio track (microphone)
  3. createOffer() → SDP Offer generated
  4. setLocalDescription(offer)
  5. ICE gathering starts (host, srflx, relay candidates)
  6. Send { type: "call_request", sdpOffer } via WebSocket
  7. Show "Calling..." UI
  8. Wait for "call_answer" message
     │
     ├── If answer arrives:
     │     setRemoteDescription(sdpAnswer)
     │     ICE candidates flow → peer connected
     │     → ACTIVE state (audio flows)
     │
     └── If timeout (30s):
           hangup, show "No Answer"
```

### Level 2 — Incoming Call Handling

```
FCM Data Message received (high-priority)
  │
  ├── App woken from background
  ├── Show Full-Screen Incoming Call Notification
  │     (required for Android 10+)
  ├── Register call with CallsManager.addCall()
  │
  User taps "Answer":
  ├── Create RTCPeerConnection(iceServers)
  ├── setRemoteDescription(sdpOffer from FCM payload)
  ├── Add local audio track
  ├── createAnswer() → SDP Answer
  ├── setLocalDescription(answer)
  ├── Send { type: "call_answer", sdpAnswer }
  └── ICE candidates exchange → ACTIVE
```

### Level 3 — ICE Candidate Exchange

```
onIceCandidate(candidate) callback fires:
  │
  ├── Send immediately via WebSocket:
  │     { type: "ice_candidate", candidate }
  │
  ├── Remote side receives candidates:
  │     addIceCandidate(candidate) on RTCPeerConnection
  │
  ├── ICE checks all pairs (host→host, srflx→srflx, relay)
  │
  └── Best pair selected → DTLS handshake → SRTP keys derived
        → onIceConnectionChange(CONNECTED)
        → Audio RTP flows
```

### Level 4 — In-Call Operations

```
MUTE:
  localAudioTrack.setEnabled(false)      // Fast, no re-negotiation
  callsManager.updateCall(muted = true)  // Notify system

HOLD:
  localAudioTrack.setEnabled(false)
  Send { type: "hold" } signal
  callsManager.setCallInactive()

SPEAKER:
  audioManager.isSpeakerphoneOn = true
  audioManager.mode = AudioManager.MODE_IN_COMMUNICATION

HEADSET (Bluetooth):
  Handled automatically by CallsManager integration
  onSetAudioRoute() callback → switch to BT_SCO
```

### Level 5 — Call Teardown

```
User taps "End Call"
  │
  ├── Send { type: "call_end", reason: "hangup" }
  ├── peerConnection.close()
  ├── localStream.dispose()
  ├── callsManager.removeCall()
  ├── Release AudioFocus
  ├── Cancel ongoing notification
  └── Navigate back to home
```

---

## 9. Full Android Implementation

### 9.1 Project Setup

**`app/build.gradle.kts`**

```kotlin
android {
    compileSdk = 35
    defaultConfig {
        minSdk = 24
        targetSdk = 35
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // WebRTC
    implementation("io.getstream:stream-webrtc-android:1.1.0")
    
    // Core-Telecom (Jetpack)
    implementation("androidx.core:core-telecom:1.0.0-beta01")
    
    // Networking
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.java-websocket:Java-WebSocket:1.5.6")
    
    // Firebase (FCM)
    implementation(platform("com.google.firebase:firebase-bom:33.0.0"))
    implementation("com.google.firebase:firebase-messaging")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")
    
    // DI
    implementation("com.google.dagger:hilt-android:2.51")
    kapt("com.google.dagger:hilt-compiler:2.51")
}
```

**`AndroidManifest.xml` — Required Permissions**

```xml
<manifest>
    <!-- Network -->
    <uses-permission android:name="android.permission.INTERNET"/>
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE"/>
    <uses-permission android:name="android.permission.CHANGE_NETWORK_STATE"/>
    
    <!-- Audio -->
    <uses-permission android:name="android.permission.RECORD_AUDIO"/>
    <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS"/>
    <uses-permission android:name="android.permission.BLUETOOTH_CONNECT"/>
    
    <!-- Phone / Telecom -->
    <uses-permission android:name="android.permission.MANAGE_OWN_CALLS"/>
    <uses-permission android:name="android.permission.CALL_PHONE"/>
    
    <!-- Foreground Service -->
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MICROPHONE"/>
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_PHONE_CALL"/>
    
    <!-- Notifications -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
    <uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT"/>
    <uses-permission android:name="android.permission.WAKE_LOCK"/>
    
    <application ...>
        <service
            android:name=".call.VoipCallService"
            android:exported="false"
            android:foregroundServiceType="phoneCall|microphone"/>
            
        <service
            android:name=".fcm.VoipFirebaseService"
            android:exported="false">
            <intent-filter>
                <action android:name="com.google.firebase.MESSAGING_EVENT"/>
            </intent-filter>
        </service>
    </application>
</manifest>
```

---

### 9.2 Signaling Server (Node.js)

```javascript
// server/signaling.js
const WebSocket = require('ws');
const admin = require('firebase-admin');

const wss = new WebSocket.Server({ port: 8080, perMessageDeflate: false });
const clients = new Map();   // userId → WebSocket
const fcmTokens = new Map(); // userId → FCM token

wss.on('connection', (ws) => {
  let currentUserId = null;

  ws.on('message', async (data) => {
    const message = JSON.parse(data);
    
    switch (message.type) {
      
      case 'register':
        currentUserId = message.userId;
        clients.set(message.userId, ws);
        if (message.fcmToken) fcmTokens.set(message.userId, message.fcmToken);
        console.log(`Registered: ${message.userId}`);
        break;

      case 'call_request':
        const { calleeId, sdpOffer, callId } = message;
        const calleeWs = clients.get(calleeId);
        
        if (calleeWs?.readyState === WebSocket.OPEN) {
          // Callee is online → push via WebSocket
          calleeWs.send(JSON.stringify({
            type: 'incoming_call',
            callId,
            callerId: currentUserId,
            sdpOffer
          }));
        } else {
          // Callee offline → wake via FCM
          const fcmToken = fcmTokens.get(calleeId);
          if (fcmToken) {
            await admin.messaging().send({
              token: fcmToken,
              android: {
                priority: 'high',
                data: {
                  type: 'incoming_call',
                  callId,
                  callerId: currentUserId,
                  sdpOffer: JSON.stringify(sdpOffer)
                }
              }
            });
          }
        }
        break;

      case 'call_answer':
        const callerWs = clients.get(message.callerId);
        callerWs?.send(JSON.stringify({
          type: 'call_answer',
          callId: message.callId,
          sdpAnswer: message.sdpAnswer
        }));
        break;

      case 'ice_candidate':
        const targetWs = clients.get(message.targetId);
        targetWs?.send(JSON.stringify({
          type: 'ice_candidate',
          callId: message.callId,
          candidate: message.candidate
        }));
        break;

      case 'call_end':
        const remoteWs = clients.get(message.targetId);
        remoteWs?.send(JSON.stringify({
          type: 'call_end',
          callId: message.callId,
          reason: message.reason
        }));
        break;
    }
  });

  ws.on('close', () => {
    if (currentUserId) clients.delete(currentUserId);
  });
});
```

---

### 9.3 WebRTC Manager

```kotlin
// WebRtcManager.kt
package com.example.voip.webrtc

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.webrtc.*

class WebRtcManager(
    private val context: Context,
    private val signalingClient: SignalingClient
) {
    private lateinit var peerConnectionFactory: PeerConnectionFactory
    private var peerConnection: PeerConnection? = null
    private var localAudioTrack: AudioTrack? = null
    private var localStream: MediaStream? = null

    private val _callState = MutableStateFlow<CallState>(CallState.Idle)
    val callState: StateFlow<CallState> = _callState

    // ICE Servers — STUN (Google) + TURN (your server)
    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer
            .builder("turns:yourdomain.com:5349?transport=tcp")
            .setUsername("voip_user")
            .setPassword("TURN_AUTH_SECRET")
            .createIceServer()
    )

    fun initialize() {
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(context)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
        )

        val encoderFactory = DefaultVideoEncoderFactory(null, true, true)
        val decoderFactory = DefaultVideoDecoderFactory(null)

        peerConnectionFactory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(encoderFactory)
            .setVideoDecoderFactory(decoderFactory)
            .setOptions(PeerConnectionFactory.Options().apply {
                networkIgnoreMask = 0
            })
            .createPeerConnectionFactory()
    }

    // ─── Outgoing Call ───────────────────────────────────────────
    suspend fun startCall(calleeId: String, callId: String) {
        _callState.value = CallState.Calling(calleeId)
        createPeerConnection()
        addLocalAudioTrack()

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        }

        peerConnection?.createOffer(object : SdpObserverAdapter() {
            override fun onCreateSuccess(sdp: SessionDescription) {
                peerConnection?.setLocalDescription(SdpObserverAdapter(), sdp)
                // Send offer via signaling
                signalingClient.sendCallRequest(callId, calleeId, sdp)
            }
        }, constraints)
    }

    // ─── Incoming Call ───────────────────────────────────────────
    suspend fun answerCall(callId: String, callerId: String, sdpOffer: SessionDescription) {
        _callState.value = CallState.Ringing(callerId)
        createPeerConnection()
        addLocalAudioTrack()

        peerConnection?.setRemoteDescription(SdpObserverAdapter(), sdpOffer)

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        }

        peerConnection?.createAnswer(object : SdpObserverAdapter() {
            override fun onCreateSuccess(sdp: SessionDescription) {
                peerConnection?.setLocalDescription(SdpObserverAdapter(), sdp)
                signalingClient.sendAnswer(callId, callerId, sdp)
            }
        }, constraints)
    }

    // ─── Handle Remote Answer ────────────────────────────────────
    fun onRemoteAnswer(sdpAnswer: SessionDescription) {
        peerConnection?.setRemoteDescription(SdpObserverAdapter(), sdpAnswer)
    }

    // ─── ICE Candidate Handling ──────────────────────────────────
    fun addRemoteIceCandidate(iceCandidate: IceCandidate) {
        peerConnection?.addIceCandidate(iceCandidate)
    }

    // ─── PeerConnection Factory ──────────────────────────────────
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
            object : PeerConnectionObserverAdapter() {

                override fun onIceCandidate(candidate: IceCandidate) {
                    // Send ICE candidate to remote peer
                    signalingClient.sendIceCandidate(candidate)
                }

                override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
                    when (state) {
                        PeerConnection.IceConnectionState.CONNECTED -> {
                            _callState.value = CallState.Active
                            setAudioMode()
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED,
                        PeerConnection.IceConnectionState.FAILED -> {
                            _callState.value = CallState.Ended("connection_failed")
                            cleanUp()
                        }
                        else -> {}
                    }
                }

                override fun onTrack(transceiver: RtpTransceiver) {
                    // Remote audio track received — WebRTC handles playback automatically
                }
            }
        )
    }

    // ─── Local Audio Track ───────────────────────────────────────
    private fun addLocalAudioTrack() {
        val audioConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation2", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl2", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression2", "true"))
        }

        val audioSource = peerConnectionFactory.createAudioSource(audioConstraints)
        localAudioTrack = peerConnectionFactory.createAudioTrack("ARDAMSa0", audioSource)
        localAudioTrack?.setEnabled(true)

        peerConnection?.addTrack(localAudioTrack, listOf("ARDAMS"))
    }

    // ─── Call Controls ───────────────────────────────────────────
    fun setMuted(muted: Boolean) {
        localAudioTrack?.setEnabled(!muted)
    }

    fun setSpeakerphone(enabled: Boolean) {
        val audioManager = context.getSystemService(AudioManager::class.java)
        audioManager.isSpeakerphoneOn = enabled
    }

    private fun setAudioMode() {
        val audioManager = context.getSystemService(AudioManager::class.java)
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.requestAudioFocus(
            null,
            AudioManager.STREAM_VOICE_CALL,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        )
    }

    fun endCall() {
        peerConnection?.close()
        cleanUp()
        _callState.value = CallState.Ended("hangup")
    }

    private fun cleanUp() {
        localAudioTrack?.dispose()
        localStream?.dispose()
        peerConnection?.dispose()
        localAudioTrack = null
        peerConnection = null

        val audioManager = context.getSystemService(AudioManager::class.java)
        audioManager.mode = AudioManager.MODE_NORMAL
        audioManager.abandonAudioFocus(null)
    }
}

// ─── Call States ─────────────────────────────────────────────────
sealed class CallState {
    object Idle : CallState()
    data class Calling(val calleeId: String) : CallState()
    data class Ringing(val callerId: String) : CallState()
    object Active : CallState()
    data class Ended(val reason: String) : CallState()
}
```

---

### 9.4 Call Service & Android Telecom

```kotlin
// VoipCallService.kt
package com.example.voip.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.telecom.CallAttributes
import androidx.core.telecom.CallAttributesCompat
import androidx.core.telecom.CallsManager
import kotlinx.coroutines.*

class VoipCallService : Service() {

    private lateinit var callsManager: CallsManager
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        
        callsManager = CallsManager(this).apply {
            registerAppWithTelecom(
                CallsManager.CAPABILITY_SUPPORTS_CALL_STREAMING or
                CallsManager.CAPABILITY_SUPPORTS_VIDEO_CALLING
            )
        }
        
        createNotificationChannels()
    }

    fun addActiveCall(
        callId: String,
        displayName: String,
        isOutgoing: Boolean,
        onAnswer: () -> Unit,
        onDisconnect: () -> Unit
    ) {
        val callAttributes = CallAttributesCompat(
            displayName = displayName,
            address = Uri.parse("tel:$callId"),
            direction = if (isOutgoing)
                CallAttributesCompat.DIRECTION_OUTGOING
            else
                CallAttributesCompat.DIRECTION_INCOMING,
            callType = CallAttributesCompat.CALL_TYPE_AUDIO_CALL,
            callCapabilities = CallAttributesCompat.SUPPORTS_SET_INACTIVE or
                               CallAttributesCompat.SUPPORTS_TRANSFER
        )

        serviceScope.launch {
            callsManager.addCall(
                callAttributes = callAttributes,
                onAnswer = { callType ->
                    onAnswer()
                },
                onDisconnect = { disconnectCause ->
                    onDisconnect()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                },
                onSetActive = {
                    // Call became active
                },
                onSetInactive = {
                    // Call on hold
                }
            ) {
                // Post notification immediately (within 5 seconds — required)
                startForeground(NOTIFICATION_ID_CALL, buildOngoingCallNotification(displayName))
            }
        }
    }

    private fun buildOngoingCallNotification(callerName: String): Notification {
        val intent = Intent(this, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        return NotificationCompat.Builder(this, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_call)
            .setContentTitle("VoIP Call")
            .setContentText("On a call with $callerName")
            .setOngoing(true)
            .setContentIntent(pi)
            .addAction(R.drawable.ic_call_end, "End Call",
                PendingIntent.getBroadcast(this, 0,
                    Intent(ACTION_END_CALL), PendingIntent.FLAG_IMMUTABLE))
            .build()
    }

    private fun createNotificationChannels() {
        val notificationManager = getSystemService(NotificationManager::class.java)

        // Ongoing call channel
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ONGOING,
                "Ongoing Call",
                NotificationManager.IMPORTANCE_LOW
            ).apply { setSound(null, null) }
        )

        // Incoming call channel (high importance for heads-up)
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_INCOMING,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .build()
                )
            }
        )
    }

    companion object {
        const val CHANNEL_ONGOING = "voip_ongoing"
        const val CHANNEL_INCOMING = "voip_incoming"
        const val NOTIFICATION_ID_CALL = 1001
        const val ACTION_END_CALL = "com.example.voip.ACTION_END_CALL"
    }

    override fun onBind(intent: Intent?) = null
    
    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
```

---

### 9.5 Incoming Call Notification (FCM)

```kotlin
// VoipFirebaseService.kt
package com.example.voip.fcm

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class VoipFirebaseService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        when (data["type"]) {
            "incoming_call" -> handleIncomingCall(data)
        }
    }

    private fun handleIncomingCall(data: Map<String, String>) {
        val callId = data["callId"] ?: return
        val callerId = data["callerId"] ?: return
        val callerName = data["callerName"] ?: "Unknown"
        val sdpOffer = data["sdpOffer"] ?: return

        // Show full-screen incoming call notification
        showIncomingCallNotification(callId, callerId, callerName, sdpOffer)
    }

    private fun showIncomingCallNotification(
        callId: String,
        callerId: String,
        callerName: String,
        sdpOffer: String
    ) {
        val fullScreenIntent = Intent(this, IncomingCallActivity::class.java).apply {
            putExtra("callId", callId)
            putExtra("callerId", callerId)
            putExtra("callerName", callerName)
            putExtra("sdpOffer", sdpOffer)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        val fullScreenPi = PendingIntent.getActivity(
            this, 0, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerIntent = Intent(this, CallBroadcastReceiver::class.java).apply {
            action = CallBroadcastReceiver.ACTION_ANSWER
            putExtra("callId", callId)
        }
        val declineIntent = Intent(this, CallBroadcastReceiver::class.java).apply {
            action = CallBroadcastReceiver.ACTION_DECLINE
            putExtra("callId", callId)
        }

        val notification = NotificationCompat.Builder(this, VoipCallService.CHANNEL_INCOMING)
            .setSmallIcon(R.drawable.ic_call)
            .setContentTitle("Incoming Call")
            .setContentText(callerName)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(false)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPi, true) // ← Shows on locked screen
            .addAction(R.drawable.ic_call, "Answer",
                PendingIntent.getBroadcast(this, 0, answerIntent,
                    PendingIntent.FLAG_IMMUTABLE))
            .addAction(R.drawable.ic_call_end, "Decline",
                PendingIntent.getBroadcast(this, 1, declineIntent,
                    PendingIntent.FLAG_IMMUTABLE))
            .build()

        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(VoipCallService.NOTIFICATION_ID_CALL, notification)
    }

    override fun onNewToken(token: String) {
        // Send new FCM token to your signaling server
        SignalingRepository.updateFcmToken(token)
    }
}
```

---

### 9.6 UI Layer

```kotlin
// InCallViewModel.kt
@HiltViewModel
class InCallViewModel @Inject constructor(
    private val webRtcManager: WebRtcManager,
    private val signalingClient: SignalingClient
) : ViewModel() {

    val callState = webRtcManager.callState

    private val _callDuration = MutableStateFlow(0L)
    val callDuration: StateFlow<Long> = _callDuration

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted

    private val _isSpeaker = MutableStateFlow(false)
    val isSpeaker: StateFlow<Boolean> = _isSpeaker

    private var durationTimer: Job? = null

    fun startCall(calleeId: String) {
        viewModelScope.launch {
            webRtcManager.startCall(calleeId, UUID.randomUUID().toString())
        }
    }

    fun onCallConnected() {
        durationTimer = viewModelScope.launch {
            while (true) {
                delay(1000)
                _callDuration.value += 1
            }
        }
    }

    fun toggleMute() {
        val newMuted = !_isMuted.value
        _isMuted.value = newMuted
        webRtcManager.setMuted(newMuted)
    }

    fun toggleSpeaker() {
        val newSpeaker = !_isSpeaker.value
        _isSpeaker.value = newSpeaker
        webRtcManager.setSpeakerphone(newSpeaker)
    }

    fun endCall() {
        durationTimer?.cancel()
        webRtcManager.endCall()
    }

    override fun onCleared() {
        super.onCleared()
        webRtcManager.endCall()
    }
}
```

---

## 10. Security Implementation

### DTLS-SRTP Key Exchange Flow

```
Caller                                      Callee
  │                                            │
  │──── ClientHello (DTLS) ──────────────────►│
  │◄─── ServerHello + Certificate ────────────│
  │──── ClientKeyExchange + Finished ─────────►│
  │◄─── Finished ──────────────────────────────│
  │                                            │
  │  Master Secret derived via DTLS            │
  │  → SRTP keys split from master secret      │
  │                                            │
  │══════════ Encrypted SRTP ══════════════════│
```

### Security Checklist

```
✅ SIGNALING:
   - WSS (WebSocket Secure / TLS 1.3)
   - JWT authentication on every message
   - Rate limiting: max 1 call/second per user
   - Message size limits: 64KB max

✅ MEDIA:
   - DTLS-SRTP mandatory (no fallback to plain RTP)
   - Certificate fingerprint verification in SDP
   - HMAC-SHA1 authentication tags on every SRTP packet

✅ TURN SERVER:
   - Time-limited credentials (TURN REST API)
   - Credentials expire after 24 hours
   - Quota per user: max 1 Gbps/day

✅ ANDROID:
   - Network Security Config (no cleartext HTTP)
   - Certificate pinning for signaling server
   - ProGuard/R8 obfuscation
   - Root detection for sensitive deployments
```

**`network_security_config.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <domain-config cleartextTrafficPermitted="false">
        <domain includeSubdomains="true">yourdomain.com</domain>
        <pin-set expiration="2026-01-01">
            <pin digest="SHA-256">YOUR_CERTIFICATE_PIN_BASE64=</pin>
            <pin digest="SHA-256">BACKUP_CERTIFICATE_PIN_BASE64=</pin>
        </pin-set>
    </domain-config>
</network-security-config>
```

---

## 11. Performance & Quality Optimization

### Adaptive Bitrate Strategy

```kotlin
class CallQualityMonitor(private val peerConnection: PeerConnection) {

    // Poll WebRTC stats every 2 seconds
    fun startMonitoring(onQualityUpdate: (CallQuality) -> Unit) {
        val timer = Timer()
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                peerConnection.getStats { report ->
                    analyzeStats(report, onQualityUpdate)
                }
            }
        }, 2000, 2000)
    }

    private fun analyzeStats(report: RTCStatsReport, callback: (CallQuality) -> Unit) {
        val audioStats = report.statsMap.values
            .filterIsInstance<RTCInboundRtpStreamStats>()
            .firstOrNull { it.mediaType == "audio" }

        audioStats?.let { stats ->
            val packetLoss = stats.packetsLost.toFloat() /
                (stats.packetsReceived + stats.packetsLost).coerceAtLeast(1)
            val jitter = stats.jitter // in seconds

            val quality = when {
                packetLoss < 0.02 && jitter < 0.03 -> CallQuality.EXCELLENT
                packetLoss < 0.05 && jitter < 0.05 -> CallQuality.GOOD
                packetLoss < 0.10 && jitter < 0.10 -> CallQuality.FAIR
                else -> CallQuality.POOR
            }
            callback(quality)
        }
    }
}

enum class CallQuality { EXCELLENT, GOOD, FAIR, POOR }
```

### Battery Optimization

```kotlin
// Reduce CPU usage during calls
fun optimizeForCall() {
    // 1. Request high-performance mode
    val powerManager = context.getSystemService(PowerManager::class.java)
    wakeLock = powerManager.newWakeLock(
        PowerManager.PARTIAL_WAKE_LOCK, "VoIP::CallWakeLock"
    ).also { it.acquire(30 * 60 * 1000L) } // Max 30 min

    // 2. Disable WiFi scan during call
    val wifiManager = context.getSystemService(WifiManager::class.java)
    wifiManager.isScanAlwaysAvailable  // Respect system setting

    // 3. Request performance hint (Android 11+)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val performanceHintManager = context.getSystemService(PerformanceHintManager::class.java)
        val session = performanceHintManager?.createHintSession(
            intArrayOf(Process.myTid()),
            targetWorkDurationNs = 20_000_000L // 20ms (50 FPS audio processing)
        )
    }
}
```

---

## 12. Testing Strategy

### Unit Tests — SDP Parsing

```kotlin
@Test
fun `SDP offer contains Opus codec`() {
    val sdpManager = SdpManager()
    val offer = sdpManager.createTestOffer()
    assertTrue(offer.description.contains("opus/48000"))
}

@Test  
fun `ICE candidate parsed correctly`() {
    val raw = "candidate:1 1 UDP 2130706431 192.168.1.100 49170 typ host"
    val candidate = IceCandidateParser.parse(raw)
    assertEquals("192.168.1.100", candidate.ip)
    assertEquals(49170, candidate.port)
    assertEquals("host", candidate.type)
}
```

### Integration Tests — WebRTC Loopback

```kotlin
@Test
fun `audio loopback test - verify audio flows`() = runTest {
    val caller = WebRtcManager(context, FakeSignalingClient())
    val callee = WebRtcManager(context, FakeSignalingClient())
    
    caller.initialize()
    callee.initialize()

    // Simulate offer/answer exchange locally
    val offer = caller.createOffer()
    callee.setRemoteDescription(offer)
    val answer = callee.createAnswer()
    caller.setRemoteDescription(answer)

    // Wait for ICE connection
    withTimeout(10_000) {
        caller.callState.first { it is CallState.Active }
    }
    
    // Verify audio stats
    val stats = caller.getAudioStats()
    assertTrue(stats.packetsSent > 0)
}
```

### Network Condition Simulation

```bash
# Simulate poor network (Android Emulator)
adb shell tc qdisc add dev eth0 root netem \
  delay 200ms 50ms \        # 200ms jitter ±50ms
  loss 5% \                 # 5% packet loss
  rate 500kbit              # 500 kbps limit

# Restore normal network
adb shell tc qdisc del dev eth0 root

# Check WebRTC internal stats
adb forward tcp:8888 tcp:8888
# Open chrome://inspect → Remote target → WebRTC internals
```

### Manual Test Matrix

```
Scenario                              Expected Result
──────────────────────────────────────────────────────────────────
Outgoing call → Accept               Audio in <3s
Outgoing call → Reject               Correct hangup tone + UI
Outgoing call → No answer (30s)      Timeout, return to home
Incoming call (foreground)           Ringing notification + UI
Incoming call (background)           Full-screen notification
Incoming call (screen off)           Wake screen + ringtone
Call → background app                Audio continues
Call → lock screen                   On-screen controls visible
Mute → unmute                        Remote hears audio restored
Speaker → earpiece                   Audio routes correctly
Bluetooth connected                  Audio routes to headset
Network switch WiFi→LTE              ICE restarts, call continues
Network drop 5s                      Call reconnects or shows error
Low battery (<15%)                   Call quality warning shown
```

---

## 13. Deployment Checklist

### Pre-Production

```
Infrastructure:
  ☐ TURN server deployed (coturn) with TLS
  ☐ STUN server tested (or using Google STUN)
  ☐ Signaling server load tested (>10k concurrent WS connections)
  ☐ FCM configured with high-priority data messages
  ☐ Time-limited TURN credentials implemented

Android App:
  ☐ All permissions declared in manifest
  ☐ Foreground service type = phoneCall|microphone
  ☐ Notification posted within 5 seconds of addCall()
  ☐ Background execution tested on Android 12, 13, 14, 15
  ☐ Battery optimization exemption tested
  ☐ Doze mode tested (high-priority FCM bypasses Doze)
  ☐ ProGuard rules for WebRTC
  ☐ minSdk 24+ (covers 99%+ of Android devices)

Quality:
  ☐ Opus FEC enabled for packet loss resilience
  ☐ AEC, NS, AGC all enabled
  ☐ Call quality monitoring with user feedback
  ☐ MOS score measurement in production

Security:
  ☐ WSS (not WS) for signaling
  ☐ DTLS mandatory (no plain RTP)
  ☐ JWT auth on signaling
  ☐ TURN credentials rotated every 24h
  ☐ Certificate pinning enabled
  ☐ Network security config: cleartext disabled
```

### ProGuard Rules for WebRTC

```proguard
# WebRTC
-keep class org.webrtc.** { *; }
-keep class com.google.webrtc.** { *; }

# Core-Telecom
-keep class androidx.core.telecom.** { *; }

# FCM
-keep class com.google.firebase.messaging.** { *; }
```

---

## Architecture Summary Diagram

```
                         YOUR APP
 ┌──────────────────────────────────────────────────────┐
 │  UI (Activity/Fragment)                              │
 │      │                                              │
 │  ViewModel (InCallViewModel)                        │
 │      │                                              │
 │  ┌───┴────────────────────────┐                     │
 │  │  WebRtcManager             │ ◄──► ICE Servers    │
 │  │  (PeerConnection, Audio)   │      (STUN/TURN)    │
 │  └───┬────────────────────────┘                     │
 │      │                                              │
 │  SignalingClient (WebSocket)  ◄──► Signaling Server │
 │      │                                              │
 │  VoipCallService              ◄──► Android Telecom  │
 │  (Foreground, Notifications)       (CallsManager)   │
 │      │                                              │
 │  FCMService                   ◄──► Firebase Cloud   │
 │  (Wake on incoming call)           Messaging        │
 └──────────────────────────────────────────────────────┘
```

---

*Guide Version: 1.0 | Last Updated: May 2026 | Protocol References: RFC 3261 (SIP), RFC 3550 (RTP), RFC 5389 (STUN), RFC 5766 (TURN), RFC 8445 (ICE), RFC 6716 (Opus)*

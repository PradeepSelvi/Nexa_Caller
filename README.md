<div align="center">

# Nexa Caller

**Low-Latency Android VoIP & Real-Time Communication Client Built with Kotlin, WebRTC, and Supabase**

[![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![WebRTC](https://img.shields.io/badge/Media-WebRTC%20%2F%20STUN%20%2F%20TURN-333333?style=flat-square&logo=webrtc&logoColor=white)](https://webrtc.org/)
[![Supabase](https://img.shields.io/badge/Signaling-Supabase%20Realtime-3ECF8E?style=flat-square&logo=supabase&logoColor=white)](https://supabase.com/)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-brightgreen?style=flat-square)](app/build.gradle.kts)

</div>

---

## Overview

**Nexa Caller** is a native Android VoIP communication application engineered with **Kotlin**, **Jetpack Compose**, **WebRTC**, and **Supabase Realtime**. It handles full peer-to-peer audio call lifecycles—including real-time SDP/ICE signaling, STUN/TURN NAT traversal, background call listening, full-screen incoming call alerts, and foreground call media management.

---

## Key Features

- **Peer-to-Peer WebRTC Audio:** Low-latency voice transport via `WebRtcManager` with STUN/TURN relay support for NAT traversal.
- **Realtime Signaling Layer:** Fast offer/answer and ICE candidate exchange over **Supabase Realtime** (`SignalingClient`, `SignalingMessageBus`).
- **Background Incoming Call Delivery:**
  - `CallListenerService` monitors incoming call signals as a foreground service and restarts automatically on device boot (`BootReceiver`).
  - Full-screen lock-screen ringing UI (`IncomingCallActivity`) triggered via high-priority `USE_FULL_SCREEN_INTENT` notifications (`IncomingCallNotificationHelper`).
- **Active Call Media & Routing:** Dedicated `VoipCallService` (`phoneCall|microphone`) with Android audio/Bluetooth headset support (`BLUETOOTH_CONNECT`, `MODIFY_AUDIO_SETTINGS`, `MANAGE_OWN_CALLS`).
- **Complete Calling Experience:** Authentication, contacts directory, call history logs, permission onboarding, and custom animated Compose call controls (`AvatarWithPulse`, `CallControls`).

---

## Architecture

```text
Compose UI (Auth · Contacts · CallLogs · ActiveCall · IncomingCall)
        │
        ▼
MainViewModel (CallState & Session Orchestration)
        │
        ├──► WebRtcManager (RTCPeerConnection · Opus Audio · STUN/TURN ICE)
        ├──► SignalingClient / SignalingMessageBus (Supabase Realtime)
        ├──► Repositories (AuthRepository · CallLogRepository)
        └──► Android OS Services (VoipCallService · CallListenerService · BootReceiver)
```

---

## Tech Stack

| Component | Technology |
| :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose (Material 3), Navigation Compose |
| **Media Engine** | WebRTC Android SDK (`RTCPeerConnection`, STUN/TURN) |
| **Signaling & Backend** | Supabase (`Auth`, `Postgrest`, `Realtime`, `Storage`), Ktor OkHttp |
| **Local Preferences** | Jetpack DataStore Preferences |
| **OS Integration** | Foreground Services (`phoneCall`, `microphone`), Full-Screen Intent, `BroadcastReceiver` |

---

## Project Structure

```text
app/src/main/java/com/nexacall/app/
├── data/
│   ├── model/         # CallState & domain models
│   ├── remote/        # SupabaseProvider, SignalingClient, SignalingMessageBus
│   └── repository/    # AuthRepository, CallLogRepository
├── navigation/        # Screen routes & navigation graph
├── service/           # VoipCallService, CallListenerService, IncomingCallActivity, BootReceiver
├── ui/
│   ├── components/    # AvatarWithPulse, CallBackground, CallControls
│   ├── screens/       # Auth, Contacts, CallLog, Call, IncomingCall, Permissions
│   ├── theme/         # Material 3 color, shape & typography system
│   └── viewmodel/     # MainViewModel
└── webrtc/            # WebRtcManager
```

---

## Setup

1. **Clone the repository**
   ```bash
   git clone https://github.com/PradeepSelvi/Nexa_Caller.git
   cd Nexa_Caller
   ```

2. **Database Setup**
   - Apply [`supabase/migrations/001_initial_schema.sql`](supabase/migrations/001_initial_schema.sql) to your Supabase project.
   - Configure your Supabase URL/anon key and STUN/TURN credentials in [`app/build.gradle.kts`](app/build.gradle.kts) (or move them to `local.properties` before production builds).

3. **Build & Run**
   - Open in **Android Studio** (Compile SDK 36, Min SDK 24, JDK 11+) or run:
   ```bash
   ./gradlew assembleDebug
   ```

---

## Architecture & Design Docs

- [`VOIP_Android_Implementation_Guide (1).md`](VOIP_Android_Implementation_Guide%20(1).md) — Protocol & Android VoIP architecture reference
- [`VOIP_Android_UI_Design_System.md`](VOIP_Android_UI_Design_System.md) — Compose UI design system specification

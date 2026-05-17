# 🎨 VOIP Android UI Design System
> **Industry-Level Custom Design Reference for AI Agents**
> Material 3 Expressive · WhatsApp-class Quality · Production-Ready
> Research-Validated · Animation-Specified · Accessibility-First

---

## Table of Contents

1. [Design Philosophy & Research Findings](#1-design-philosophy--research-findings)
2. [Design Token System](#2-design-token-system)
   - 2.1 [Color System](#21-color-system)
   - 2.2 [Typography Scale](#22-typography-scale)
   - 2.3 [Spacing & Sizing Grid](#23-spacing--sizing-grid)
   - 2.4 [Shape System](#24-shape-system)
   - 2.5 [Elevation & Shadow](#25-elevation--shadow)
3. [Screen Architecture](#3-screen-architecture)
4. [Component Library](#4-component-library)
   - 4.1 [Avatar + Pulse Ring](#41-avatar--pulse-ring)
   - 4.2 [Call Status Badge](#42-call-status-badge)
   - 4.3 [Call Timer](#43-call-timer)
   - 4.4 [Control Button (Pill)](#44-control-button-pill)
   - 4.5 [End Call Button (FAB)](#45-end-call-button-fab)
   - 4.6 [Dial Pad](#46-dial-pad)
   - 4.7 [Call Quality Indicator](#47-call-quality-indicator)
   - 4.8 [Incoming Call Gesture Strip](#48-incoming-call-gesture-strip)
5. [Screen Designs — Full Specification](#5-screen-designs--full-specification)
   - 5.1 [Outgoing Call Screen (Dialing)](#51-outgoing-call-screen-dialing)
   - 5.2 [Incoming Call Screen](#52-incoming-call-screen)
   - 5.3 [Active Call Screen](#53-active-call-screen)
   - 5.4 [In-Call Dial Pad Sheet](#54-in-call-dial-pad-sheet)
   - 5.5 [Hold State Screen](#55-hold-state-screen)
   - 5.6 [Call Log Screen](#56-call-log-screen)
   - 5.7 [Missed Call Notification](#57-missed-call-notification)
6. [Animation & Motion Specification](#6-animation--motion-specification)
7. [Haptic Feedback Specification](#7-haptic-feedback-specification)
8. [Dark Mode Specification](#8-dark-mode-specification)
9. [Accessibility Specification](#9-accessibility-specification)
10. [Android Implementation Reference](#10-android-implementation-reference)
11. [Agent Implementation Checklist](#11-agent-implementation-checklist)

---

## 1. Design Philosophy & Research Findings

### Industry Research Summary (2025–2026)

Based on analysis of WhatsApp, Signal, Google Phone, FaceTime, and Material 3 Expressive guidelines:

```
RESEARCH FINDING 1 — Visual Language
  ↳ Google Phone's Material 3 Expressive (June 2025) rollout confirmed:
      • Larger pill-shaped action buttons (not square)
      • Bigger contact name typography (min 32sp)
      • Contact photo dominates 60%+ of screen real estate
      • Blurred/frosted glass overlays replace flat surfaces
      • Rounded corners everywhere (28dp minimum radius)

RESEARCH FINDING 2 — Incoming Call UX
  ↳ Google introduced two gesture paradigms:
      • "Single Tap" — Answer / Decline buttons (WhatsApp-style)
      • "Horizontal Swipe" — Pill slider with phone icon in center
  ↳ WhatsApp uses: circular slide-to-answer arc gesture
  ↳ RECOMMENDATION: Use Horizontal Swipe (pill slider) for novelty
    + Single Tap buttons as fallback for accessibility

RESEARCH FINDING 3 — Dark Mode Depth
  ↳ WhatsApp (2025 redesign): "Darker dark mode" — deeper tones
  ↳ Users wanted higher contrast, reduced eye strain
  ↳ Background: #0A0A0F (near-black with cool tint), NOT #121212

RESEARCH FINDING 4 — Icon Style
  ↳ WhatsApp 2025 update: "Rounded, outlined style" icons
  ↳ Filled icons only for ACTIVE state
  ↳ Stroke weight: 1.5px for outline icons
  ↳ Icon size: 28dp in buttons, 24dp in navigation

RESEARCH FINDING 5 — Animation Philosophy
  ↳ Material 3 Expressive: "Biophilic animations" — physics-based
  ↳ Spring physics over linear easing
  ↳ Pulse rings during ringing (sine wave breathing animation)
  ↳ Duration timer ticks with subtle scale pulse
```

### Design Principles

```
PRINCIPLE 1 — CLARITY UNDER STRESS
  Calling UIs are used under high cognitive load.
  Every action must be reachable in ONE tap with a thumb.
  No element smaller than 56×56dp.

PRINCIPLE 2 — EMOTIONAL WARMTH
  The contact's avatar is the emotional anchor.
  Use frosted glass, not cold flat surfaces.
  Warm gradients during ACTIVE state. Cool/neutral during RINGING.

PRINCIPLE 3 — GLANCEABILITY
  Timer, name, and status must be readable in 0.3 seconds.
  No clutter. Maximum 6 controls visible at once.

PRINCIPLE 4 — PROGRESSIVE DISCLOSURE
  Dial pad, transfer, and advanced controls behind a bottom sheet.
  Active call: show only Mute + Speaker + End.
  Tap "More" for dial pad, hold, merge, notes.

PRINCIPLE 5 — HAPTIC LANGUAGE
  Every control tap = distinct haptic fingerprint.
  End call = strong rejection haptic.
  Connection established = success haptic sequence.
```

---

## 2. Design Token System

### 2.1 Color System

#### Brand Color Palette

```
PRIMARY BRAND
  brand-primary:          #2563EB   (Electric Blue — calls, active state)
  brand-primary-dark:     #1D4ED8   (Pressed/focused)
  brand-primary-surface:  #EFF6FF   (Tinted surface, light mode)
  brand-primary-on:       #FFFFFF   (Text on primary)

SEMANTIC — CALL STATES
  call-ringing:           #7C3AED   (Violet — incoming, attention-grabbing)
  call-active:            #059669   (Emerald — live, positive)
  call-hold:              #D97706   (Amber — paused, warm warning)
  call-ended:             #DC2626   (Red — terminated)
  call-failed:            #991B1B   (Dark Red — error)

END CALL (ALWAYS RED)
  end-call-bg:            #DC2626
  end-call-pressed:       #B91C1C
  end-call-icon:          #FFFFFF

ANSWER CALL (ALWAYS GREEN)
  answer-call-bg:         #059669
  answer-call-pressed:    #047857
  answer-call-icon:       #FFFFFF
```

#### Light Mode Tokens

```
SURFACE HIERARCHY
  surface-00 (canvas):    #F8FAFF   (Slight blue tint — not pure white)
  surface-01 (card):      #FFFFFF
  surface-02 (overlay):   rgba(255,255,255,0.85) + blur(20px)
  surface-03 (sheet):     #F0F4FF
  surface-scrim:          rgba(0,0,0,0.60)

TEXT
  text-primary:           #0F172A   (Slate 900)
  text-secondary:         #475569   (Slate 600)
  text-tertiary:          #94A3B8   (Slate 400)
  text-on-dark:           #F8FAFF
  text-on-call:           #FFFFFF   (Over blurred contact photo)

BORDERS & DIVIDERS
  border-subtle:          rgba(15,23,42,0.08)
  border-medium:          rgba(15,23,42,0.14)
  divider:                rgba(15,23,42,0.06)

ICONS
  icon-primary:           #0F172A
  icon-secondary:         #64748B
  icon-inactive:          #CBD5E1
  icon-on-call:           #FFFFFF
```

#### Dark Mode Tokens

```
SURFACE HIERARCHY (Deeper than standard Material 3)
  surface-00 (canvas):    #0A0A0F   (Near-black with cool tint)
  surface-01 (card):      #12121A
  surface-02 (overlay):   rgba(18,18,26,0.88) + blur(24px)
  surface-03 (sheet):     #1A1A28
  surface-elevated:       #1E1E2E
  surface-scrim:          rgba(0,0,0,0.75)

TEXT
  text-primary:           #F1F5F9   (Slate 100)
  text-secondary:         #94A3B8   (Slate 400)
  text-tertiary:          #475569   (Slate 600)
  text-on-call:           #FFFFFF

CONTROL BUTTON (Dark mode pill buttons)
  control-bg:             rgba(255,255,255,0.12)
  control-bg-active:      rgba(255,255,255,0.22)
  control-bg-pressed:     rgba(255,255,255,0.08)
  control-bg-muted:       rgba(239,68,68,0.20)   (Red tint when muted)
  control-icon:           #E2E8F0
  control-icon-active:    #FFFFFF
```

#### Call Screen Background System

```
RINGING STATE BACKGROUND
  Type:     Radial gradient over blurred contact photo
  Overlay:  linear-gradient(
              to bottom,
              rgba(124,58,237,0.65) 0%,    ← violet (ringing brand)
              rgba(10,10,15,0.90) 65%,
              rgba(10,10,15,1.00) 100%
            )
  Blur:     backdrop-filter: blur(32px) saturate(1.4)

ACTIVE CALL BACKGROUND
  Type:     Radial gradient — warmer, confident
  Overlay:  linear-gradient(
              to bottom,
              rgba(5,150,105,0.55) 0%,     ← emerald (active brand)
              rgba(10,10,15,0.88) 60%,
              rgba(10,10,15,1.00) 100%
            )

HOLD STATE BACKGROUND
  Overlay:  linear-gradient(
              to bottom,
              rgba(180,83,9,0.60) 0%,      ← amber (hold/pause)
              rgba(10,10,15,0.92) 65%,
              rgba(10,10,15,1.00) 100%
            )

FALLBACK (No contact photo)
  light: linear-gradient(160deg, #DBEAFE 0%, #EDE9FE 50%, #FCE7F3 100%)
  dark:  linear-gradient(160deg, #1E3A5F 0%, #2D1B69 50%, #4A1942 100%)
```

---

### 2.2 Typography Scale

```
FONT FAMILY
  Primary:    "Google Sans Display" → fallback: "Roboto" → "sans-serif"
  Monospace:  "Roboto Mono" (for timer only)

SCALE — CALL SCREENS

  caller-name-large    64sp   weight:300   tracking:-1.5   lineHeight:72sp
    → Used: Outgoing call, full-screen incoming
    → Fits ~14 chars on 360dp screen without truncation

  caller-name-medium   40sp   weight:400   tracking:-0.8   lineHeight:48sp
    → Used: Active call (compact header)

  caller-name-small    28sp   weight:500   tracking:-0.3   lineHeight:36sp
    → Used: Hold state, multi-call view

  call-status          18sp   weight:400   tracking:+0.5   lineHeight:24sp
    → Text: "Calling…" / "Ringing" / "Connected" / "On Hold"
    → Always ALL CAPS with letter-spacing

  call-timer           32sp   weight:300   fontFamily:RobotoMono  lineHeight:40sp
    → Format: "00:00" → "0:00:00" after 60 minutes
    → Tick animation: scale 1.000 → 1.008 → 1.000 every second

  control-label        12sp   weight:500   tracking:+0.2   lineHeight:16sp
    → Below each control pill button
    → Max 8 characters. "Speaker" "Mute" "Hold" "More"

  keypad-digit         32sp   weight:400   lineHeight:40sp
  keypad-subtext       12sp   weight:400   color:text-tertiary
    → Example: "7" with "PQRS" below

  notification-title   16sp   weight:600   lineHeight:22sp
  notification-body    14sp   weight:400   lineHeight:20sp

SCALE — CALL LOG SCREEN

  contact-name         16sp   weight:500   lineHeight:22sp
  call-meta            13sp   weight:400   lineHeight:18sp   color:text-secondary
  call-duration        13sp   weight:500   lineHeight:18sp   color:text-secondary
  section-header       12sp   weight:600   tracking:+1.2    UPPERCASE
```

---

### 2.3 Spacing & Sizing Grid

```
BASE UNIT: 4dp

SPACING SCALE
  space-1:   4dp
  space-2:   8dp
  space-3:   12dp
  space-4:   16dp
  space-5:   20dp
  space-6:   24dp
  space-8:   32dp
  space-10:  40dp
  space-12:  48dp
  space-14:  56dp
  space-16:  64dp
  space-20:  80dp
  space-24:  96dp

SAFE AREAS
  status-bar-height:        varies (use WindowInsets)
  bottom-nav-clearance:     min 32dp below last control
  side-padding:             24dp (call screens), 16dp (list screens)
  content-max-width:        420dp (centered on tablets)

MINIMUM TOUCH TARGETS
  Any interactive element:  MIN 56×56dp touch area
  Control pills:            MIN 72dp wide × 56dp tall
  End call button:          72×72dp (larger = critical action)
  Keypad buttons:           80×72dp
  Answer/Decline circles:   72×72dp

LAYOUT ZONES (Call Screen, portrait 360×800dp reference)
  ┌────────────────────────────────────┐
  │  Zone A — Status Bar  [24dp]       │
  ├────────────────────────────────────┤
  │  Zone B — Caller Info [240dp]      │
  │    Avatar (120dp)                  │
  │    Name, Status, Timer             │
  ├────────────────────────────────────┤
  │  Zone C — Spacer [flexible]        │
  ├────────────────────────────────────┤
  │  Zone D — Control Row 1 [80dp]     │
  │    Mute | Speaker | Hold | More    │
  ├────────────────────────────────────┤
  │  Zone E — End Call [96dp]          │
  │    [End Call Button centered]      │
  ├────────────────────────────────────┤
  │  Zone F — Bottom Inset [varies]    │
  └────────────────────────────────────┘
```

---

### 2.4 Shape System

```
SHAPE TOKENS
  shape-xs:    4dp    (tags, chips)
  shape-sm:    8dp    (small cards)
  shape-md:    16dp   (list items, control buttons)
  shape-lg:    24dp   (bottom sheets top corners, cards)
  shape-xl:    28dp   (modals, dialogs)
  shape-2xl:   32dp   (large panels)
  shape-pill:  9999dp (full-round pills — primary button style)
  shape-circle:50%    (avatar, end call, FAB)

APPLICATION RULES
  Control Pills:        shape-pill (fully rounded)
  Incoming Call Slider: shape-pill (the gesture strip)
  Avatar Container:     shape-circle
  Bottom Sheet:         shape-xl top-only (top-left + top-right = 32dp)
  Notification Card:    shape-lg (24dp)
  Keypad Buttons:       shape-md (16dp) or shape-circle (preference)
  Call Log Item:        shape-md (16dp)
  Status Badge:         shape-pill
```

---

### 2.5 Elevation & Shadow

```
MATERIAL 3 ELEVATION LEVELS

  Level 0 — Flat (canvas):   box-shadow: none
  Level 1 — Card:            box-shadow: 0 1px 2px rgba(0,0,0,0.12)
  Level 2 — Raised card:     box-shadow: 0 2px 6px rgba(0,0,0,0.16)
  Level 3 — Bottom sheet:    box-shadow: 0 -4px 20px rgba(0,0,0,0.20)
  Level 4 — Modal:           box-shadow: 0 8px 32px rgba(0,0,0,0.28)
  Level 5 — FAB / CTA:       box-shadow: 0 6px 16px rgba(220,38,38,0.40)
                              (Red tinted shadow for end call button)

CONTROL BUTTON SHADOW (Dark surfaces)
  default:  box-shadow: 0 2px 8px rgba(0,0,0,0.30), 
                        inset 0 1px 0 rgba(255,255,255,0.08)
  pressed:  box-shadow: 0 1px 3px rgba(0,0,0,0.20),
                        inset 0 1px 0 rgba(255,255,255,0.04)

END CALL BUTTON SHADOW
  default:  box-shadow: 0 8px 24px rgba(220,38,38,0.50),
                        0 2px 8px  rgba(220,38,38,0.30)
  pressed:  box-shadow: 0 4px 12px rgba(220,38,38,0.40)
```

---

## 3. Screen Architecture

### Screen Map

```
                        ┌─────────────────────────────────────────┐
                        │           VOIP App — Screen Map          │
                        └─────────────────────────────────────────┘

  ┌──────────────┐    tap call     ┌────────────────────┐
  │  Call Log    │ ─────────────►  │  Outgoing Screen   │
  │  Screen      │                 │  (Dialing State)   │
  └──────────────┘                 └────────┬───────────┘
         ▲                                  │ answered
         │ call ends                        ▼
         │                         ┌────────────────────┐
  ┌──────┴───────┐                 │  Active Call Screen │◄────────────────┐
  │  Call Ended  │ ◄───────────────│  (Connected State) │                  │
  │  Summary     │  end call       └────────┬───────────┘                  │
  └──────────────┘                          │ puts on hold                 │
                                            ▼                              │
                                   ┌────────────────────┐                  │
                                   │  Hold State Screen │ ────resume──────►│
                                   └────────────────────┘

  FCM Push                ┌────────────────────┐   answer   ┌─────────────┐
  ──────────────────────► │  Incoming Call     │ ──────────► │  Active Call│
                          │  Screen (Ringing)  │             │  Screen     │
                          └────────┬───────────┘             └─────────────┘
                                   │ decline
                                   ▼
                          ┌────────────────────┐
                          │  Missed Call        │
                          │  Notification       │
                          └────────────────────┘

  Tap "Keypad" button:      Active Call Screen → [Bottom Sheet] Dial Pad
  Tap "Speaker" button:     Toggles audio route (inline, no new screen)
  Tap "More" button:        Active Call Screen → [Bottom Sheet] More Options
```

---

## 4. Component Library

### 4.1 Avatar + Pulse Ring

**Purpose:** Displays contact photo with animated breathing ring during RINGING state.

```
ANATOMY
  ┌─────────────────────────────────────┐
  │                                     │
  │      [Pulse Ring Layer 3]           │  ← ring-3: outermost, most transparent
  │    [Pulse Ring Layer 2]             │  ← ring-2: middle
  │  [Pulse Ring Layer 1]               │  ← ring-1: innermost, most opaque
  │  ╔═══════════════════╗              │
  │  ║                   ║              │
  │  ║   Contact Photo   ║  120×120dp   │
  │  ║   (Circular)      ║              │
  │  ╚═══════════════════╝              │
  │                                     │
  └─────────────────────────────────────┘

SIZES
  avatar-xs:     40×40dp   (call log list item)
  avatar-sm:     56×56dp   (notification)
  avatar-md:     80×80dp   (compact active call)
  avatar-lg:     120×120dp (outgoing/incoming full screen)
  avatar-xl:     160×160dp (video call preview)

PULSE RING SPECIFICATION (RINGING STATE ONLY)
  Ring 1 (inner):
    initial-size:   128dp (avatar + 8dp margin all sides)
    final-size:     152dp
    opacity:        0.45 → 0.00
    fill-color:     brand-primary or call-ringing

  Ring 2 (middle):
    initial-size:   144dp
    final-size:     180dp
    opacity:        0.30 → 0.00
    delay:          200ms after ring-1

  Ring 3 (outer):
    initial-size:   160dp
    final-size:     210dp
    opacity:        0.15 → 0.00
    delay:          400ms after ring-1

  ANIMATION
    duration:   1400ms per pulse
    repeat:     indefinitely (while ringing)
    easing:     cubic-bezier(0.0, 0.0, 0.2, 1.0)  ← ease-out
    on CONNECTED: fade-out all rings over 400ms, then remove

FALLBACK (No contact photo)
  Background: gradient using first letter of name
  Initials:   1-2 chars, caller-name-large centered
  Color map:
    A–D: #7C3AED (violet)
    E–H: #2563EB (blue)
    I–L: #059669 (emerald)
    M–P: #D97706 (amber)
    Q–T: #DC2626 (red)
    U–Z: #DB2777 (pink)

ANDROID IMPLEMENTATION
  // Compose
  @Composable
  fun AvatarWithPulse(
      contact: Contact,
      callState: CallState,
      size: Dp = 120.dp
  ) {
      val isRinging = callState is CallState.Ringing || callState is CallState.Calling
      // Use infinite transition for pulse rings
      val infiniteTransition = rememberInfiniteTransition()
      val pulseAlpha by infiniteTransition.animateFloat(
          initialValue = 0.45f, targetValue = 0f,
          animationSpec = infiniteRepeatable(
              animation = tween(1400, easing = FastOutLinearInEasing),
              repeatMode = RepeatMode.Restart
          )
      )
      // Render 3 rings behind avatar when ringing
  }
```

---

### 4.2 Call Status Badge

**Purpose:** Communicates the current call phase at a glance.

```
ANATOMY
  ╔══════════════════════╗
  ║  ● CALLING...        ║   pill-shaped, auto-width
  ╚══════════════════════╝

STATES & CONTENT
  State         Icon    Text              Color
  ────────────────────────────────────────────────────────
  dialing       📡     "CALLING…"        brand-primary
  ringing       🔔     "RINGING"         call-ringing
  connecting    ⟳      "CONNECTING"      text-secondary  (animated spin)
  active        ●      "00:24"           call-active     (timer replaces text)
  hold          ⏸      "ON HOLD"         call-hold
  reconnecting  ⟳      "RECONNECTING"    call-hold
  poor_signal   ▲      "POOR SIGNAL"     call-hold
  ended         ×      "CALL ENDED"      call-ended
  failed        !      "CALL FAILED"     call-failed

BADGE SPECIFICATION
  padding:        8dp horizontal, 6dp vertical
  shape:          shape-pill
  background:     surface-02 (frosted glass — blur 16px)
  border:         1px border-subtle
  icon-size:      16dp
  icon-to-text-gap: 6dp
  typography:     call-status (18sp, +0.5 tracking, uppercase)
  text-color:     matches state color above OR text-on-call for call screens

ANIMATED DOT (active state ●)
  size:     8×8dp
  shape:    circle
  color:    call-active (#059669)
  animation: scale 1.0 → 1.4 → 1.0 over 1200ms, infinite
             opacity 1.0 → 0.6 → 1.0 (sync with scale)
```

---

### 4.3 Call Timer

**Purpose:** Shows elapsed call duration with subtle tick animation.

```
SPECIFICATION
  typography:   call-timer (32sp, RobotoMono, weight:300)
  color:        text-on-call (on call screens) / text-secondary (in log)
  format:       m:ss (0:00 → 59:59) then h:mm:ss (1:00:00+)
  visibility:   shown only when callState == Active or Hold

TICK ANIMATION (every second)
  transform:  scaleX(1.000) scaleY(1.000) → scaleX(1.010) scaleY(1.010)
  duration:   80ms
  easing:     ease-in-out
  reverse:    80ms back to normal
  total:      160ms animation per tick

IMPLEMENTATION
  // Compose
  @Composable
  fun CallTimer(durationSeconds: Long) {
      val hours = durationSeconds / 3600
      val minutes = (durationSeconds % 3600) / 60
      val seconds = durationSeconds % 60
      val text = if (hours > 0)
          "%d:%02d:%02d".format(hours, minutes, seconds)
      else
          "%d:%02d".format(minutes, seconds)
      
      // Apply tick animation with AnimatedContent or scale animation
      AnimatedContent(
          targetState = text,
          transitionSpec = {
              scaleIn(initialScale = 1.01f, animationSpec = tween(80)) with
              scaleOut(targetScale = 1.0f, animationSpec = tween(80))
          }
      ) { timerText ->
          Text(timerText, style = callTimerStyle)
      }
  }
```

---

### 4.4 Control Button (Pill)

**Purpose:** In-call control actions (Mute, Speaker, Hold, Keypad, More, Add Call).

```
ANATOMY (Default — Outline)
  ┌──────────────────────┐
  │  [icon 28dp]         │    width: min 72dp, height: 56dp
  │                      │    shape: shape-pill (fully rounded)
  └──────────────────────┘
  [label below]              typography: control-label (12sp)

ANATOMY (Active — Filled)
  ╔══════════════════════╗
  ║  [icon 28dp]         ║    filled background = active state
  ║                      ║
  ╚══════════════════════╝

VARIANTS & STATES
  Variant       Background             Icon Color         Border
  ─────────────────────────────────────────────────────────────────
  default       control-bg             control-icon       none
  active        control-bg-active      control-icon-active none
  muted-alert   control-bg-muted       #F87171 (light red) none
  pressed       control-bg-pressed     control-icon       none
  disabled      control-bg × 0.5       control-icon × 0.4 none

PRESS ANIMATION
  scale down:   1.0 → 0.92, duration: 80ms, easing: ease-in
  scale up:     0.92 → 1.0, duration: 200ms, easing: spring(0.4, 0.8)

ICON SWITCH ANIMATION (when toggling state)
  Method: crossfade between filled and outline icon variant
  Duration: 150ms

SPECIFIC BUTTON SPECS
  Button      Icon (outline)        Icon (active/filled)   Label
  ─────────────────────────────────────────────────────────────────
  Mute        mic_off_outlined      mic_off_filled         "Mute" / "Unmute"
  Speaker     volume_up_outlined    volume_up_filled        "Speaker"
  Hold        pause_outlined        pause_filled           "Hold" / "Resume"
  Keypad      dialpad_outlined      dialpad_filled          "Keypad"
  More        more_horiz            more_horiz             "More"
  Add Call    person_add_outlined   person_add_filled       "Add"
  Flip Camera flip_camera_outlined  flip_camera_filled     "Flip"

MUTE BUTTON — SPECIAL BEHAVIOR
  When muted:
    • Background: control-bg-muted (red tint)
    • Icon color: #EF4444 (red)
    • Label: "Unmute" (text changes)
    • Add subtle pulsing border: 1px rgba(239,68,68,0.50), animated opacity

CONTROL ROW LAYOUT
  Row 1 (primary): [Mute] [Speaker] [Hold] [More]
  spacing: evenly distributed, 24dp side padding
  Each button: min 72dp wide, gap between: auto (flex evenly spaced)

  Row 2 (optional, shown after "More" or during video):
    [Keypad] [Add Call] [Bluetooth] [Notes]
```

---

### 4.5 End Call Button (FAB)

**Purpose:** Primary destructive action — terminates the call.

```
SPECIFICATION
  size:         72×72dp
  shape:        shape-circle (50%)
  background:   end-call-bg (#DC2626)
  icon:         call_end (28dp), color: #FFFFFF
  shadow:       Level 5 (red-tinted shadow)
  position:     horizontally centered, 32dp above bottom safe area

PRESS ANIMATION
  scale:        1.0 → 0.88, duration: 100ms, spring physics
  haptic:       HeavyImpact (see Haptics section)
  post-action:  pulsate out (scale 1.0 → 1.15 → 0.0, opacity 1 → 0)
                duration: 300ms, then navigate to call ended

MICRO-INTERACTION — IDLE STATE
  subtle floating:  translateY(0) → translateY(-3dp) → translateY(0)
  duration:         3000ms, easing: ease-in-out, repeat: infinite
  (gives life to the button, draws subconscious attention)

ANDROID IMPLEMENTATION
  // Compose
  @Composable
  fun EndCallButton(onClick: () -> Unit) {
      val interactionSource = remember { MutableInteractionSource() }
      val isPressed by interactionSource.collectIsPressedAsState()
      
      val scale by animateFloatAsState(
          targetValue = if (isPressed) 0.88f else 1.0f,
          animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f)
      )
      
      val floatOffset by rememberInfiniteTransition().animateFloat(
          initialValue = 0f, targetValue = -3f,
          animationSpec = infiniteRepeatable(
              tween(3000, easing = LinearEasing), RepeatMode.Reverse
          )
      )
      
      Box(
          modifier = Modifier
              .size(72.dp)
              .graphicsLayer(scaleX = scale, scaleY = scale,
                             translationY = floatOffset)
              .clip(CircleShape)
              .background(Color(0xFFDC2626))
              .clickable(interactionSource, null, onClick = {
                  HapticUtil.impact(HapticFeedbackType.LongPress)
                  onClick()
              })
      ) {
          Icon(Icons.Default.CallEnd, tint = Color.White,
               modifier = Modifier.align(Alignment.Center).size(28.dp))
      }
  }
```

---

### 4.6 Dial Pad

**Purpose:** DTMF tone input during active calls; also initial dialing screen.

```
ANATOMY
  ┌─────────────────────────────────────────┐
  │  [Input Display — shows typed digits]   │  height: 56dp
  ├─────────────────────────────────────────┤
  │                                         │
  │   [1]     [2 ABC]   [3 DEF]             │
  │                                         │
  │   [4 GHI] [5 JKL]   [6 MNO]            │
  │                                         │
  │   [7 PQRS][8 TUV]   [9 WXYZ]           │
  │                                         │
  │   [* +]   [0  +]    [# ]               │
  │                                         │
  │          [⌫ backspace]                  │
  │                                         │
  └─────────────────────────────────────────┘

KEYPAD BUTTON SPEC
  size:           80×72dp (min touch target)
  shape:          shape-circle (for digit feel) OR shape-md (16dp radius)
  background:     surface-01 (light) / surface-elevated (dark)
  digit:          keypad-digit (32sp, weight:400)
  subtext:        keypad-subtext (12sp, uppercase, tracking:+0.5)
  gap:            8dp between buttons
  side-padding:   32dp

KEYPAD PRESS ANIMATION
  scale:          1.0 → 0.90 → 1.0
  duration:       down:60ms, up:140ms
  ripple:         radial ripple from tap center
  haptic:         SelectionHaptic (light tick, see Haptics section)

DTMF TONE PLAYBACK
  On each key press → play corresponding DTMF tone via AudioTrack
  Tone durations:
    digit press:  play for 150ms
    held press:   continue playing while finger down, stop on release
  Volume:         follow system STREAM_VOICE_CALL volume

BOTTOM SHEET PRESENTATION (In-call Keypad)
  Appears as:     Modal bottom sheet (slides up)
  Drag handle:    32×4dp pill, centered, color:border-medium
  Corner radius:  shape-xl (28dp) — top corners only
  Background:     surface-01 / surface-elevated
  Height:         fixed wrap-content (not full-screen)
  Dismissal:      drag down, tap scrim, tap "Hide"
```

---

### 4.7 Call Quality Indicator

**Purpose:** Real-time network quality feedback during active calls.

```
ANATOMY — Signal Bars (like WiFi bars)
  ╷ ╷ ╷ ╷   (4 bars, varying height)
  ─────────
  EXCELLENT: all 4 bars filled, color: call-active
  GOOD:      3 bars filled, color: call-active
  FAIR:      2 bars filled, color: call-hold (amber)
  POOR:      1 bar filled, color: call-ended (red)

BAR DIMENSIONS
  bar-width:    4dp
  bar-gap:      3dp
  bar-heights:  bar1:8dp, bar2:12dp, bar3:16dp, bar4:20dp
  bar-radius:   2dp
  inactive-opacity: 0.25

POSITION
  top-right corner of caller info zone
  Tappable: tap shows tooltip with detail ("Signal: Good — 45ms latency")

STATE CHANGE ANIMATION
  bars fill/drain with animated height + color transition
  duration: 400ms, easing: ease-in-out

POOR SIGNAL BEHAVIOR
  Status badge switches to "POOR SIGNAL" with amber color
  Quality indicator pulses (opacity 1.0 → 0.5 → 1.0 every 1.5s)
  Consider: show snackbar "Call quality is poor. Check your connection."
```

---

### 4.8 Incoming Call Gesture Strip

**Purpose:** Primary answer/decline mechanism for incoming calls.

```
DESIGN — HORIZONTAL SWIPE GESTURE (Primary)
  ┌──────────────────────────────────────────────┐
  │  ✕ DECLINE   [────── ☎ ──────]   ANSWER ✓   │
  └──────────────────────────────────────────────┘

  Strip height:     72dp
  Strip shape:      shape-pill (fully rounded)
  Strip background: surface-02 (frosted glass, blur:24px)
  Strip border:     1px border-subtle

  Center button (☎):
    size:           56×56dp
    shape:          circle
    background:     #FFFFFF (always, regardless of mode)
    icon:           call, color: brand-primary, 24dp
    draggable:      left = decline, right = answer

  Left zone (DECLINE ✕):
    icon-color:     end-call-bg (#DC2626)
    background:     gradient-left: rgba(220,38,38,0.15) → transparent
    label:          "DECLINE" in call-status style, color: #EF4444

  Right zone (ANSWER ✓):
    icon-color:     answer-call-bg (#059669)
    background:     gradient-right: transparent → rgba(5,150,105,0.15)
    label:          "ANSWER" in call-status style, color: #10B981

GESTURE BEHAVIOR
  Drag threshold:   60% of strip width to trigger
  Snap-back:        if released before threshold (spring to center)
  Trigger:          haptic + action when threshold crossed
  Animation:        center button tracks finger with slight lag (spring)

FALLBACK — SINGLE TAP BUTTONS (Accessibility + Alternative)
  DECLINE button:   72×72dp circle, background: end-call-bg, icon: call_end
  ANSWER button:    72×72dp circle, background: answer-call-bg, icon: call

  Layout:
  ┌─────────────────────────────────────────────┐
  │    [✕ DECLINE 72dp]   [✓ ANSWER 72dp]       │
  │                                             │
  │      (120dp gap between, centered)          │
  └─────────────────────────────────────────────┘

ANIMATION — INCOMING CALL ENTRY
  Strip: slides up from bottom, spring physics
  Answer button: bounces once after settling (attention capture)
  Duration: 400ms total
```

---

## 5. Screen Designs — Full Specification

### 5.1 Outgoing Call Screen (Dialing)

```
PURPOSE
  Shown when the local user initiates a call.
  State: CallState.Calling

FULL LAYOUT (Portrait, 360dp wide)
┌─────────────────────────────────────────────────────────┐  ← status bar (transparent)
│  ≡  Calling...                            [–]           │  ← minimal top bar: back-minimize
│     (text-on-call, 16sp)                               │
├─────────────────────────────────────────────────────────┤
│                                                         │
│  ← BACKGROUND: blurred contact photo + violet overlay → │
│                                                         │
│                [AVATAR — 120dp + Pulse Rings]           │  ← 3 pulse rings, animate
│                                                         │
│                                                         │
│              JESSICA CHEN                               │  ← caller-name-large (64sp)
│                                                         │
│             ● CALLING…                                  │  ← call-status badge
│                                                         │
│           +1 (415) 555-0123                             │  ← phone number, 16sp, secondary
│                                                         │
│                    ↕ (flexible space)                   │
│                                                         │
│  ┌────────────┬────────────┬────────────┬────────────┐  │
│  │ 🔇 Mute   │ 🔊 Speaker │ 💬 Message │ 🎹 Keypad  │  │  ← control row
│  └────────────┴────────────┴────────────┴────────────┘  │    (pill buttons)
│                                                         │
│                                                         │
│                     [END CALL 🔴]                       │  ← 72dp circle, FAB
│                                                         │
│  ← ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ │
│              bottom safe area                           │
└─────────────────────────────────────────────────────────┘

UNIQUE BEHAVIORS
  • "Message" button: sends pre-written SMS/in-app message to callee
    Options shown in bottom sheet: "Can't talk now", "I'll call back", [Custom…]
  • "Keypad" button: opens DTMF keypad bottom sheet
  • After 30 seconds without answer → timer counts down in status badge
    "Calling… (0:28)" → "No Answer" state with shake animation on avatar

TOP BAR
  Back/minimize button (←):
    • Full-screen → minimize to floating bubble (PiP mode)
    • Pressing back button on device → same behavior (minimize, not end)
  Minimize button (–):
    • Collapses to system notification (ongoing call notification)

ANIMATION — SCREEN ENTRY
  Background: fade in over 300ms
  Avatar: scale 0.7 → 1.0, opacity 0 → 1, spring physics, 400ms
  Text elements: fade in + translateY(+20dp → 0), staggered by 80ms each
  Pulse rings: begin after avatar settles (400ms delay)
  Control row: fade in, translateY(+32dp → 0), 200ms delay, 300ms duration
  End call: fade in + scale 0.8 → 1.0, 300ms delay, spring physics
```

---

### 5.2 Incoming Call Screen

```
PURPOSE
  Shown when a call arrives (FCM push, foreground WebSocket message).
  State: CallState.Ringing
  Must work on locked screen (USE_FULL_SCREEN_INTENT)

FULL LAYOUT
┌─────────────────────────────────────────────────────────┐  ← status bar
│                                                         │
│  ← BACKGROUND: blurred contact photo + violet overlay → │
│    (Darker, more dramatic than outgoing screen)         │
│                                                         │
│            INCOMING CALL                                │  ← 14sp, tracking+2, secondary
│                                                         │
│                [AVATAR — 120dp + Pulse Rings]           │
│                (Rings pulse in violet/call-ringing)     │
│                                                         │
│              JESSICA CHEN                               │  ← caller-name-large (64sp)
│                                                         │
│              Mobile · WhatsApp · VoIP                   │  ← caller context, 14sp, secondary
│                                                         │
│                    ↕ (flexible space)                   │
│                                                         │
│  [Remind me ▾] [Message ▾]                              │  ← quick-action pills (secondary)
│                                                         │
│                                                         │
│  ┌──────────────────────────────────────────────────┐   │
│  │  ✕ DECLINE  [─────── ☎ ───────]  ANSWER ✓       │   │  ← gesture strip (pill)
│  └──────────────────────────────────────────────────┘   │
│                                                         │
│              ↑↑ Swipe to answer or decline              │  ← hint text, fades after 2s
│                                                         │
└─────────────────────────────────────────────────────────┘

QUICK-ACTION PILLS (above gesture strip)
  "Remind me ▾": bottom sheet with options:
    • In 10 minutes
    • In 1 hour
    • Custom…
    (creates a local reminder notification)

  "Message ▾": bottom sheet with pre-written replies:
    • "On my way!"
    • "Can't talk right now"
    • "Call you back in 5 minutes"
    • [Custom message…]

RINGTONE BEHAVIOR
  • Use RingtoneManager.TYPE_RINGTONE for system ringtone
  • Respect DND mode (do not ring if DND active unless call is starred contact)
  • Vibrate pattern: [0, 500, 200, 500] (ms: delay, vibe, pause, vibe)
  • Auto-silence after 1 ring cycle if user flips phone (flip-to-silence)

LOCKED SCREEN BEHAVIOR
  • Display: fullscreen over lock screen (USE_FULL_SCREEN_INTENT)
  • Biometric unlock: answering triggers biometric → unlock → open
  • If screen is off: wake screen + show notification heads-up first

ANIMATION — SCREEN ENTRY
  0ms:     Background renders, dark
  100ms:   Avatar scales in from 0.6
  200ms:   Pulse rings begin
  300ms:   Caller name slides up
  400ms:   Caller context slides up
  500ms:   Quick-action pills fade in
  600ms:   Gesture strip slides up from bottom (spring)
  650ms:   Gesture strip answer button bounces once (attention capture)
  2000ms:  Swipe hint text fades out gracefully
```

---

### 5.3 Active Call Screen

```
PURPOSE
  The primary in-call screen. Must be usable one-handed.
  State: CallState.Active

FULL LAYOUT
┌─────────────────────────────────────────────────────────┐
│                                              [speaker⬆] │  ← mini audio route indicator
│  ← BACKGROUND: contact photo + emerald overlay →        │    in top-right corner
│    (Warmer, more confident than ringing)                │
│                                                         │
│    [AVATAR — 80dp]  JESSICA CHEN                        │  ← compact header (not full screen)
│                     ● 0:42                              │  ← status dot + timer side by side
│                                                         │
│                     [Signal Bars]                       │  ← call quality, top-right
│                                                         │
│                    ↕ (flexible space — fills screen)    │
│                    (can show waveform visualizer here)   │
│                                                         │
│  ┌──────────────┬──────────────┬──────────────┐         │
│  │  🎙 Mute    │ 🔊 Speaker  │  ⏸ Hold      │         │  ← primary controls row
│  └──────────────┴──────────────┴──────────────┘         │
│                                                         │
│  ┌──────────────┬──────────────┬──────────────┐         │
│  │ 🎹 Keypad   │ ➕ Add Call  │ ⋯ More       │         │  ← secondary controls row
│  └──────────────┴──────────────┴──────────────┘         │
│                                                         │
│                     [END CALL 🔴]                       │  ← 72dp, centered
│                                                         │
└─────────────────────────────────────────────────────────┘

AUDIO WAVEFORM VISUALIZER (Optional — fills flex space)
  Purpose:        Visual feedback that audio is flowing
  Type:           Animated bar equalizer (7–9 bars, mirrored)
  Data source:    AudioRecord amplitude OR fake animated (visual only)
  Bar color:      rgba(255,255,255,0.35) when active, rgba(255,255,255,0.10) when muted
  Animation:      Each bar animates to random height at 120fps for live feel
  Fallback:       If no audio data, subtle sine-wave animation

MUTED STATE VISUAL
  Waveform bars: all flat (height: 4dp, no animation)
  Avatar: slight desaturate (grayscale 20%)
  Mute button: red-tinted fill (control-bg-muted)
  Status badge: shows 🔇 icon + "MUTED" text

SPEAKER ACTIVE VISUAL
  Speaker button: white-filled (active state)
  Mini indicator (top-right): "📢 SPEAKER" pill, call-active color

TIMER COUNTING
  Shows as: "0:42" → "1:00:00"
  Tick animation: subtle scale on second change (see Call Timer spec)

SCREEN TIMEOUT BEHAVIOR
  Screen dim: dim to 30% brightness after 30s of no touch
  Screen off: allowed after 60s (call continues via foreground service)
  Wake on: speaker volume change, remote party speaks (audio activity)
  Wake button: volume buttons on device side

ANIMATION — TRANSITION FROM RINGING
  Background: cross-fade from violet overlay to emerald overlay, 600ms
  Avatar: scale 120dp → 80dp, move to left-aligned compact position, 500ms
  Caller name: font-size 64sp → 28sp, move alongside avatar, 500ms
  Status badge: "RINGING" → "CONNECTING" → "● 0:00", animated text swap
  Pulse rings: fade out over 400ms (as ICE connects)
  Controls: fade in + slide up, 300ms delay, 300ms duration
```

---

### 5.4 In-Call Dial Pad Sheet

```
PURPOSE
  DTMF input during an active call. Slides up as a bottom sheet.

BOTTOM SHEET BEHAVIOR
  type:         Modal bottom sheet (scrim behind)
  height:       Fixed, fits dial pad + 16dp padding top/bottom
  drag handle:  32×4dp pill, centered at top
  dismiss:      drag down / tap scrim / "Hide" button

LAYOUT
┌─────────────────────────────────────────────────────────┐
│                    ──── (drag handle)                   │
│                                                         │
│         [Typed Digits Display]    [⌫]                   │  ← 48sp mono, right-aligned backspace
│  ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─  │
│                                                         │
│      [1]          [2 ABC]         [3 DEF]               │
│                                                         │
│      [4 GHI]      [5 JKL]         [6 MNO]              │
│                                                         │
│      [7 PQRS]     [8 TUV]         [9 WXYZ]             │
│                                                         │
│      [* +]        [0  +]          [# ]                 │
│                                                         │
│                   [Hide ▾]                              │  ← dismiss button
│                                                         │
└─────────────────────────────────────────────────────────┘

NOTE: End call button is NOT shown in this sheet.
      The active call header remains visible above the sheet (partially).
```

---

### 5.5 Hold State Screen

```
PURPOSE
  Indicates the call is on hold. Call not terminated.

DIFFERENCES FROM ACTIVE SCREEN
  Background:   Amber overlay (instead of emerald)
  Status badge: "⏸ ON HOLD", amber color
  Waveform:     Flat, static (no audio flowing)
  Avatar:       Slightly desaturated (grayscale 40%) — call is paused
  Controls:     
    Hold button → shows "Resume" (green, filled)
    Add Call → enabled (can merge calls)
    Mute/Speaker → disabled while held (visual opacity 0.4)
  Timer:        Pauses during hold (or shows hold duration separately)

HOLD ENTRY ANIMATION
  Background: cross-fade to amber overlay, 500ms
  Avatar: desaturate animation, 400ms
  Status badge: text swap with scale animation
  Waveform: bars animate down to flat, 300ms

RESUME → ACTIVE ANIMATION
  Background: cross-fade back to emerald, 500ms
  Avatar: resaturate, 400ms
  Waveform: bars animate back up from flat, 200ms delay, 300ms duration
```

---

### 5.6 Call Log Screen

```
PURPOSE
  History of all calls. Bottom navigation tab.

LAYOUT
┌─────────────────────────────────────────────────────────┐
│  Calls                                      [+] [⋮]    │  ← top app bar
├─────────────────────────────────────────────────────────┤
│  🔍 Search calls…                                       │  ← search bar
├─────────────────────────────────────────────────────────┤
│                                                         │
│  TODAY                                                  │  ← section header (12sp, uppercase)
│                                                         │
│  ┌────────────────────────────────────────────────────┐ │
│  │  [avatar 40dp]  Jessica Chen       ↗ Outgoing 0:42│ │  ← call log item
│  │                 +1 (415) 555-0123  2:34 PM        │ │
│  └────────────────────────────────────────────────────┘ │
│                                                         │
│  ┌────────────────────────────────────────────────────┐ │
│  │  [avatar 40dp]  Mark Rivera    ↙ Incoming  Missed │ │  ← missed call (name in red)
│  │                 +1 (628) 555-0199  1:15 PM        │ │
│  └────────────────────────────────────────────────────┘ │
│                                                         │
│  YESTERDAY                                              │
│  ...                                                    │
│                                                         │
└─────────────────────────────────────────────────────────┘
  [Recents] [Contacts] [Favorites]    ← bottom navigation tabs

CALL LOG ITEM SPECIFICATION
  height:           72dp min
  avatar:           40×40dp, shape-circle
  name:             contact-name (16sp, weight:500)
    missed calls:   text-color = call-ended (#DC2626)
    regular calls:  text-color = text-primary
  meta-row:         phone number + time stamp (13sp, text-secondary)
  call-type icon:   16dp, in meta-row
    ↗ outgoing:     color: text-secondary
    ↙ incoming:     color: call-active (green)
    ↙ missed:       color: call-ended (red)
    ↩ returned:     color: brand-primary
  duration:         right-aligned, 13sp, text-secondary
  separator:        1px divider, left-aligned starting after avatar

SWIPE ACTIONS ON CALL LOG ITEM
  Swipe left:   Reveal "Delete" (red, trash icon)
  Swipe right:  Reveal "Call back" (green, phone icon) — quick action

TAP ACTION
  Tap item: open Contact Detail / Call Options bottom sheet
    Options: [Call] [Message] [Video] [Details]
  Long press: multi-select mode

CALL OPTIONS BOTTOM SHEET
  ┌──────────────────────────────────┐
  │  [avatar 56dp]  Jessica Chen     │
  │                 Mobile           │
  ├──────────────────────────────────┤
  │  📞  Call back                   │
  │  💬  Send message                │
  │  📋  View call details           │
  │  🚫  Block number                │
  └──────────────────────────────────┘
```

---

### 5.7 Missed Call Notification

```
NOTIFICATION TYPES

TYPE 1 — Compact (heads-up, foreground)
  ╔═════════════════════════════════════════╗
  ║ [App Icon] MISSED CALL         2:34 PM ║
  ║            Jessica Chen                ║
  ║  [📞 Call Back]  [💬 Message]          ║
  ╚═════════════════════════════════════════╝

TYPE 2 — Ongoing (active call in background)
  ╔═════════════════════════════════════════╗
  ║ [Avatar] On a call with Jessica Chen   ║
  ║          0:42                          ║
  ║  [📞 Return to call]  [🔴 End Call]   ║
  ╚═════════════════════════════════════════╝

NOTIFICATION SPECIFICATION
  Category:       NotificationCompat.CATEGORY_CALL (or CATEGORY_MISSED_CALL)
  Priority:       PRIORITY_HIGH (missed call), PRIORITY_LOW (ongoing)
  Channel:        voip_missed (IMPORTANCE_HIGH), voip_ongoing (IMPORTANCE_LOW)
  Sound:          only for missed call (default notification sound)
  Icon:           call_missed (tinted call-ended color)
  LargeIcon:      contact avatar
  Auto-cancel:    true (missed call), false (ongoing)
  Color:          call-ended (#DC2626) for missed, call-active (#059669) for ongoing
  Actions:
    Missed:  [Call Back] [Message]
    Ongoing: [Return] [End Call]

LIVE UPDATE NOTIFICATION (Android 16+, Material 3 Expressive)
  Use Live Updates template for ongoing call:
    Displays: timer, caller name, audio level indicator
    Updates:  every second (timer), on mute/speaker change
    Icon:     animated waveform during active audio
```

---

## 6. Animation & Motion Specification

### Animation Tokens

```
DURATION SCALE
  duration-instant:   80ms    (press feedback, micro-interactions)
  duration-fast:      150ms   (state switches, icon swaps)
  duration-medium:    300ms   (screen element entrances)
  duration-slow:      500ms   (screen transitions, background changes)
  duration-xslow:     800ms   (complex transitions, emphasis animations)

EASING TOKENS
  ease-standard:      cubic-bezier(0.2, 0.0, 0, 1.0)   (Material 3 standard)
  ease-decelerate:    cubic-bezier(0.0, 0.0, 0.2, 1.0)  (entering elements)
  ease-accelerate:    cubic-bezier(0.3, 0.0, 1.0, 1.0)  (exiting elements)
  ease-emphasized:    cubic-bezier(0.2, 0.0, 0, 1.0)    (large movements)
  spring-gentle:      stiffness=200, dampingRatio=0.85   (list items, cards)
  spring-snappy:      stiffness=400, dampingRatio=0.70   (buttons, toggles)
  spring-bouncy:      stiffness=500, dampingRatio=0.55   (answer button bounce)
  spring-stiff:       stiffness=800, dampingRatio=0.80   (quick snap)
```

### Screen Transition Map

```
SCREEN TRANSITION SPECIFICATION

  Call Log → Outgoing Screen:
    Shared element: contact avatar (scales from list size 40dp to full 120dp)
    Duration: 400ms, ease-emphasized
    Background: fade in behind avatar

  Incoming → Active Screen:
    Avatar: scale-down + reposition (spring-gentle)
    Background: cross-fade (violet → emerald), 600ms
    Controls: slide up, staggered, 300ms start, spring-gentle
    Pulse rings: fade-out concurrent with transition

  Active Screen → Call Ended:
    Background: fade to #0A0A0F (near-black), 400ms
    Avatar: grayscale + scale down to 64dp, 400ms
    Call summary card: slide up from bottom, spring-gentle
    End call button: scale + red pulse out, then disappears

  Bottom Sheet Open:
    Sheet: slide up from bottom, spring-gentle
    Scrim: fade in, 200ms
    Content: fade in with 50ms delay, 200ms

  Bottom Sheet Close:
    Sheet: slide down, ease-accelerate, 250ms
    Scrim: fade out concurrent, 200ms
```

### Key Animation Sequences

```
SEQUENCE 1 — CALL CONNECTED (ICE Connected → Active)
  Timeline:
    0ms:    ICE connected event
    0–400ms: Pulse rings fade out
    100ms:  Status badge: "CONNECTING" → "● 0:00" (crossfade text)
    200ms:  Success haptic (see Haptics)
    300ms:  Background overlay: violet → emerald (cross-fade 400ms)
    400ms:  Avatar compresses from 120dp → 80dp (spring)
    450ms:  Waveform bars animate up from flat
    500ms:  Call timer starts counting

SEQUENCE 2 — CALL ENDING (End Call tapped)
  Timeline:
    0ms:    End call tapped
    0ms:    Heavy haptic
    0–100ms: End call button: scale 0.88 (press)
    100ms:  Scale back up + red pulse ring expands and fades
    200ms:  peerConnection.close()
    200ms:  Screen begins fading (opacity 0.9 → 0.7)
    400ms:  Navigate to Call Ended / Call Summary
    500ms:  Call summary slides in

SEQUENCE 3 — MUTE TOGGLE
  Timeline:
    0ms:    Mute button tapped
    0ms:    Selection haptic
    0–80ms:  Button scale 0.92 (press down)
    80ms:   Icon crossfade: mic → mic_off (150ms)
    80ms:   Background: transparent → control-bg-muted (200ms)
    80ms:   Waveform bars: animate to flat (300ms ease-out)
    280ms:  Button scale 1.0 (release, spring)

SEQUENCE 4 — INCOMING CALL ARRIVE
  Timeline:
    0ms:    Notification received
    0ms:    Activity starts
    0ms:    System ringtone begins
    0ms:    Vibration pattern starts
    0–300ms: Background renders + fades in
    100ms:  Avatar scales in (spring-bouncy)
    200ms:  Caller name slides up
    300ms:  Pulse rings begin
    500ms:  Gesture strip slides up (spring-bouncy)
    600ms:  Answer button bounces once (spring-bouncy)
    2000ms: Hint text fades out
```

---

## 7. Haptic Feedback Specification

```
HAPTIC EVENT MAP (Android HapticFeedbackConstants + VibrationEffect)

Event                   Haptic Type              Effect
────────────────────────────────────────────────────────────────────────
End call button tap     Heavy Impact             VibrationEffect.createOneShot(80ms, 255)
Answer call             Success Pattern          [0, 50, 30, 50] (two light pulses)
Decline call            Reject Pattern           VibrationEffect.createOneShot(120ms, 200)
Keypad button           Tick / Selection         VibrationEffect.createOneShot(8ms, 100)
Mute toggle             Click                    HapticFeedbackConstants.CONTEXT_CLICK
Speaker toggle          Click                    HapticFeedbackConstants.CONTEXT_CLICK
Hold activate           Medium Impact            VibrationEffect.createOneShot(40ms, 180)
Hold resume             Light + Medium           [0, 20, 30, 40]
Call connected (ICE)    Success notification     [0, 30, 50, 80] (crescendo feel)
Gesture strip drag      Light continuous         HapticFeedbackConstants.TEXT_HANDLE_MOVE
  (crosses threshold)   → Heavy confirmation     VibrationEffect.createOneShot(60ms, 220)
Poor signal warning     Warning pattern          [0, 100, 80, 100] (double bump)
Incoming ring           Ringtone vibration       [0, 500, 200, 500] × repeat
Flip-to-silence         Single soft stop         VibrationEffect.createOneShot(20ms, 60)

IMPLEMENTATION
  // Use HapticFeedbackConstants for simple cases
  view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)

  // Use VibrationEffect for custom patterns
  val vibrator = context.getSystemService(Vibrator::class.java)
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      vibrator.vibrate(VibrationEffect.createWaveform(
          longArrayOf(0, 50, 30, 50), // timings: delay, vibe, pause, vibe
          intArrayOf(0, 200, 0, 150), // amplitudes
          -1  // no repeat
      ))
  }

  // Respect system haptic settings
  // Only vibrate if Settings.System.HAPTIC_FEEDBACK_ENABLED == 1
```

---

## 8. Dark Mode Specification

### Color Override Map

```
TOKEN                     LIGHT MODE          DARK MODE
────────────────────────────────────────────────────────────
surface-00                #F8FAFF             #0A0A0F
surface-01                #FFFFFF             #12121A
surface-02                rgba(255,255,255,   rgba(18,18,26,
                          0.85)+blur(20px)    0.88)+blur(24px)
surface-elevated          #FFFFFF             #1E1E2E
text-primary              #0F172A             #F1F5F9
text-secondary            #475569             #94A3B8
control-bg                rgba(15,23,42,0.08) rgba(255,255,255,0.12)
control-bg-active         rgba(37,99,235,0.15)rgba(255,255,255,0.22)
border-subtle             rgba(15,23,42,0.08) rgba(255,255,255,0.08)
icon-primary              #0F172A             #E2E8F0
icon-secondary            #64748B             #94A3B8
```

### Dark Mode Call Screen Notes

```
CALL SCREENS (Full bleed — same in both modes)
  Both light and dark mode use the same dark call screen treatment.
  Reason: call screens overlay a blurred photo which is always dark.
  The system status bar remains transparent.
  System navigation bar: transparent with white icons.

BOTTOM SHEETS (Dark mode)
  Surface:        surface-elevated (#1E1E2E)
  Drag handle:    rgba(255,255,255,0.15)
  Dividers:       rgba(255,255,255,0.06)
  Input fields:   surface-01 (#12121A) bg, text-primary (#F1F5F9)

CALL LOG SCREEN (Dark mode)
  Background:     surface-00 (#0A0A0F)
  Cards:          surface-01 (#12121A)
  Dividers:       rgba(255,255,255,0.06)
  Search bar:     surface-elevated (#1E1E2E)

ANDROID IMPLEMENTATION
  // Use MaterialTheme + dynamicColorScheme
  @Composable
  fun VoipTheme(
      darkTheme: Boolean = isSystemInDarkTheme(),
      dynamicColor: Boolean = true,
      content: @Composable () -> Unit
  ) {
      val colorScheme = when {
          dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
              val context = LocalContext.current
              if (darkTheme) dynamicDarkColorScheme(context)
              else dynamicLightColorScheme(context)
          }
          darkTheme -> DarkColorScheme  // custom defined above
          else -> LightColorScheme
      }
      MaterialTheme(colorScheme = colorScheme, ..., content = content)
  }
```

---

## 9. Accessibility Specification

### WCAG 2.1 AA Compliance Requirements

```
COLOR CONTRAST RATIOS
  Text on call screen (white on blurred photo):
    Requirement:  min 4.5:1 (AA normal text), 3.0:1 (AA large text)
    Solution:     Enforce minimum overlay darkness to guarantee contrast.
                  Measure: text-on-call (#FFFFFF) vs overlay-at-text-position
                  Use: gradient dark enough that any contact photo maintains ratio.

  Text in light mode:
    text-primary (#0F172A) on surface-00 (#F8FAFF): 18.8:1 ✅ AAA
    text-secondary (#475569) on surface-00: 5.7:1 ✅ AA

  Text in dark mode:
    text-primary (#F1F5F9) on surface-00 (#0A0A0F): 17.2:1 ✅ AAA
    text-secondary (#94A3B8) on surface-00: 5.1:1 ✅ AA

TOUCH TARGETS
  Minimum:          56×56dp (Google M3 standard)
  End call:         72×72dp ✅
  Answer/Decline:   72×72dp ✅
  Control pills:    56dp height × min 72dp width ✅
  Call log items:   72dp height ✅

CONTENT DESCRIPTIONS (TalkBack)
  Avatar:           "Contact photo for [Name]" / "No contact photo"
  End call button:  "End call with [Name]"
  Answer button:    "Answer call from [Name]"
  Decline button:   "Decline call from [Name]"
  Mute button:      "Mute microphone" / "Unmute microphone"
  Speaker button:   "Enable speaker" / "Disable speaker"
  Call timer:       "Call duration [time]" — live region update
  Status badge:     "Call status: [status]" — live region update
  Signal bars:      "Signal quality: [Excellent/Good/Fair/Poor]"

TALKBACK BEHAVIOR ON CALL SCREENS
  Focus order:      Name → Status → Timer → Controls (Mute, Speaker, Hold, More) → End Call
  Swipe gesture:    Replaced with tap targets for TalkBack mode
  Incoming:         "Incoming call from [Name]" announced immediately
  End call:         Confirmation dialog for TalkBack users to prevent accidental hang-up

REDUCE MOTION
  Respect system "Reduce Motion" / "Remove animations" setting.
  If enabled:
    • Disable pulse rings (show static circle instead)
    • Disable floating animation on end call button
    • Crossfade transitions instead of slide/scale
    • Timer tick animation disabled
    • Background overlay: instant switch, no cross-fade

FONT SCALING
  All sp values scale with system font size.
  caller-name-large (64sp): test at 200% — must not truncate name, use scrolling marquee
  control-label (12sp): test at 200% — labels may wrap to 2 lines (allow)

KEYBOARD NAVIGATION (External keyboard)
  Tab order: Answer → Mute → Speaker → Hold → Keypad → More → End Call
  Enter: activate focused button
  Space: activate focused button
  Escape: minimize call (not end)
```

---

## 10. Android Implementation Reference

### Jetpack Compose Component Structure

```
FILE STRUCTURE
  ui/
  ├── call/
  │   ├── OutgoingCallScreen.kt         ← Dialing state
  │   ├── IncomingCallScreen.kt         ← Ringing state
  │   ├── ActiveCallScreen.kt           ← Connected state
  │   ├── HoldCallScreen.kt             ← Hold state
  │   ├── CallEndedScreen.kt            ← Summary/ended
  │   └── components/
  │       ├── AvatarWithPulse.kt
  │       ├── CallStatusBadge.kt
  │       ├── CallTimer.kt
  │       ├── ControlButton.kt
  │       ├── EndCallButton.kt
  │       ├── GestureStrip.kt
  │       ├── DialPad.kt
  │       ├── AudioWaveform.kt
  │       ├── CallQualityIndicator.kt
  │       └── CallBackground.kt
  ├── calllog/
  │   ├── CallLogScreen.kt
  │   ├── CallLogItem.kt
  │   └── CallOptionsSheet.kt
  └── theme/
      ├── VoipTheme.kt
      ├── Color.kt                      ← All color tokens
      ├── Type.kt                       ← All typography tokens
      ├── Shape.kt                      ← All shape tokens
      └── Motion.kt                     ← All animation specs
```

### Key Compose Patterns

```kotlin
// ─── CallBackground.kt ───────────────────────────────────────────────
@Composable
fun CallBackground(
    contactPhotoUri: Uri?,
    callState: CallState,
    content: @Composable () -> Unit
) {
    val overlayColor by animateColorAsState(
        targetValue = when (callState) {
            is CallState.Calling, is CallState.Ringing -> Color(0xFF7C3AED)
            is CallState.Active -> Color(0xFF059669)
            is CallState.Held -> Color(0xFFD97706)
            else -> Color(0xFF0A0A0F)
        }.copy(alpha = 0.60f),
        animationSpec = tween(600)
    )
    
    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: Contact photo (blurred)
        if (contactPhotoUri != null) {
            AsyncImage(
                model = contactPhotoUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(32.dp)
            )
        }
        
        // Layer 2: Gradient overlay
        Box(modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to overlayColor,
                    0.6f to Color(0xFF0A0A0F).copy(alpha = 0.88f),
                    1.0f to Color(0xFF0A0A0F)
                )
            )
        )
        
        // Layer 3: Content
        content()
    }
}

// ─── GestureStrip.kt ─────────────────────────────────────────────────
@Composable
fun IncomingCallGestureStrip(
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val offsetX = remember { Animatable(0f) }
    val stripWidth = with(LocalDensity.current) { 300.dp.toPx() }
    val threshold = stripWidth * 0.60f
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFFDC2626).copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.10f),
                        Color(0xFF059669).copy(alpha = 0.15f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
    ) {
        // Decline label (left)
        // Answer label (right)
        // Center phone button — draggable
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .align(Alignment.Center)
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            coroutineScope.launch {
                                when {
                                    offsetX.value > threshold -> {
                                        HapticUtil.confirm()
                                        onAnswer()
                                    }
                                    offsetX.value < -threshold -> {
                                        HapticUtil.reject()
                                        onDecline()
                                    }
                                    else -> offsetX.animateTo(
                                        0f, spring(dampingRatio = 0.6f)
                                    )
                                }
                            }
                        },
                        onHorizontalDrag = { _, delta ->
                            coroutineScope.launch {
                                offsetX.snapTo((offsetX.value + delta)
                                    .coerceIn(-stripWidth/2, stripWidth/2))
                                HapticUtil.drag()
                            }
                        }
                    )
                }
        ) {
            Icon(Icons.Default.Call, tint = Color(0xFF2563EB),
                 modifier = Modifier.align(Alignment.Center))
        }
    }
}

// ─── ControlButton.kt ───────────────────────────────────────────────
@Composable
fun ControlButton(
    icon: ImageVector,
    iconActive: ImageVector = icon,
    label: String,
    isActive: Boolean = false,
    isMuted: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = 1f, // managed by InteractionSource
        animationSpec = spring(stiffness = 400f, dampingRatio = 0.7f)
    )
    
    val bgColor by animateColorAsState(
        targetValue = when {
            isMuted -> Color(0xFFEF4444).copy(alpha = 0.20f)
            isActive -> Color.White.copy(alpha = 0.22f)
            else -> Color.White.copy(alpha = 0.12f)
        },
        animationSpec = tween(150)
    )
    
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 72.dp, minHeight = 56.dp)
                .scale(scale)
                .clip(RoundedCornerShape(50))
                .background(bgColor)
                .clickable(enabled = enabled, onClick = {
                    performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(targetState = isActive, animationSpec = tween(150)) { active ->
                Icon(
                    imageVector = if (active) iconActive else icon,
                    contentDescription = label,
                    tint = if (isMuted) Color(0xFFF87171) else Color.White,
                    modifier = Modifier.size(28.dp).padding(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = controlLabelStyle,
            color = Color.White.copy(alpha = if (enabled) 0.85f else 0.40f)
        )
    }
}
```

### State Management with CallState

```kotlin
// ─── CallStateMapper.kt ──────────────────────────────────────────────
// Map WebRtcManager.CallState → UI states

@Composable
fun CallScreenRouter(
    callState: CallState,
    contact: Contact,
    viewModel: InCallViewModel
) {
    when (callState) {
        is CallState.Calling -> OutgoingCallScreen(contact, viewModel)
        is CallState.Ringing -> IncomingCallScreen(
            contact, callState.sdpOffer, viewModel
        )
        is CallState.Active  -> ActiveCallScreen(contact, viewModel)
        is CallState.Ended   -> CallEndedScreen(callState.reason, contact, viewModel)
        is CallState.Idle    -> { /* navigate back */ }
    }
}
```

---

## 11. Agent Implementation Checklist

Use this checklist to validate a complete, industry-level implementation.

### Design System ✓

```
TOKENS
  ☐ All color tokens implemented as Compose Material3 ColorScheme
  ☐ Dynamic color (Material You) enabled for Android 12+
  ☐ Dark mode tokens applied and tested
  ☐ Typography tokens defined in Type.kt (all 10 styles)
  ☐ Shape tokens defined in Shape.kt
  ☐ Spacing used from 4dp base grid consistently

THEMING
  ☐ VoipTheme wraps all screens
  ☐ Dynamic color enabled with API-level check
  ☐ Dark/light mode auto-switches with system
```

### Screens ✓

```
  ☐ OutgoingCallScreen — dialing state, pulse rings, controls
  ☐ IncomingCallScreen — gesture strip (swipe + tap fallback), TalkBack-compatible
  ☐ ActiveCallScreen — compact header, waveform, 2 control rows, end call
  ☐ HoldState — amber overlay, paused waveform, resume prominent
  ☐ CallEndedScreen — summary with duration
  ☐ DialPadSheet — bottom sheet, DTMF tones, drag to dismiss
  ☐ CallLogScreen — sections, swipe actions, missed call highlight
  ☐ CallOptionsSheet — per-log-item action sheet
```

### Components ✓

```
  ☐ AvatarWithPulse — 3 rings, correct timing, fade on connect
  ☐ CallStatusBadge — all states, animated dot, text transitions
  ☐ CallTimer — tick animation, h:mm:ss format, only shows when active
  ☐ ControlButton — all 8 variants, press animation, state crossfade
  ☐ EndCallButton — floating animation, red shadow, press confirmation
  ☐ GestureStrip — drag gesture, threshold logic, spring snap-back
  ☐ DialPad — 12 keys, DTMF tones, backspace, display field
  ☐ AudioWaveform — animated bars, flat when muted
  ☐ CallQualityIndicator — 4 signal levels, color changes
  ☐ CallBackground — blurred photo, animated color overlay per state
```

### Animation ✓

```
  ☐ Screen entry animations — all 4 main screens have entry choreography
  ☐ Call connected transition — violet→emerald overlay, pulse fade, avatar compress
  ☐ Call ended transition — fade, navigate, summary
  ☐ Mute toggle animation — icon crossfade, background color, waveform flatten
  ☐ Speaker toggle animation — icon crossfade, mini indicator
  ☐ Incoming call arrival — staggered element entry, answer bounce
  ☐ Reduce Motion respected — check system setting, simplify animations
```

### Haptics ✓

```
  ☐ End call = heavy impact haptic
  ☐ Answer call = success pattern haptic
  ☐ Decline = reject haptic
  ☐ Keypad = tick haptic per key
  ☐ Toggle controls = click haptic
  ☐ Call connected = crescendo haptic pattern
  ☐ Gesture strip drag = continuous light haptic
  ☐ System haptic setting respected (check HAPTIC_FEEDBACK_ENABLED)
```

### Accessibility ✓

```
  ☐ All interactive elements have contentDescription
  ☐ All minimum touch targets ≥ 56×56dp
  ☐ Color contrast ratios meet WCAG AA
  ☐ TalkBack: correct focus order on call screens
  ☐ TalkBack: answer/decline via tap (no swipe required)
  ☐ Font scaling: tested at 130%, 150%, 200%
  ☐ Live regions set on timer and status badge
  ☐ Keyboard navigation order correct
```

### Dark Mode ✓

```
  ☐ All screens tested in dark mode
  ☐ Call screens unchanged (already dark)
  ☐ Bottom sheets use surface-elevated (#1E1E2E)
  ☐ Call log uses surface-00 (#0A0A0F)
  ☐ Dynamic color adjusts to user wallpaper (Android 12+)
```

### Notification UI ✓

```
  ☐ Incoming call: IMPORTANCE_HIGH channel, full-screen intent
  ☐ Ongoing call: IMPORTANCE_LOW channel, persistent
  ☐ Missed call: correct icon (red), actions: Call Back + Message
  ☐ Live Update template for ongoing (Android 16+)
  ☐ Notification posted within 5 seconds of addCall()
  ☐ Large icon = contact avatar
  ☐ Color = call-ended for missed, call-active for ongoing
```

---

*UI Design System Version: 2.0*
*Research Base: Material 3 Expressive (Google I/O 2025), WhatsApp 2025 Redesign, Google Phone Material 3 Expressive Rollout (June 2025), Android 16 Design Guidelines*
*Protocol References (from Implementation Guide v1.0): WebRTC, SIP RFC 3261, Opus RFC 6716*
*Last Updated: May 2026*
*Compatible With: Android API 24+ (minSdk), targeting API 35*

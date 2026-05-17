package com.nexacall.app.ui.theme

import androidx.compose.ui.graphics.Color

// ─── BRAND COLORS ────────────────────────────────────────────────
val BrandPrimary = Color(0xFF2563EB)         // Electric Blue — active state
val BrandPrimaryDark = Color(0xFF1D4ED8)     // Pressed/focused
val BrandPrimarySurface = Color(0xFFEFF6FF)  // Tinted surface (light)
val BrandPrimaryOn = Color(0xFFFFFFFF)       // Text on primary

// ─── SEMANTIC — CALL STATES ─────────────────────────────────────
val CallRinging = Color(0xFF7C3AED)          // Violet — incoming, attention
val CallActive = Color(0xFF059669)           // Emerald — live, positive
val CallHold = Color(0xFFD97706)             // Amber — paused, warm warning
val CallEnded = Color(0xFFDC2626)            // Red — terminated
val CallFailed = Color(0xFF991B1B)           // Dark Red — error

// ─── END CALL (ALWAYS RED) ──────────────────────────────────────
val EndCallBg = Color(0xFFDC2626)
val EndCallPressed = Color(0xFFB91C1C)
val EndCallIcon = Color(0xFFFFFFFF)

// ─── ANSWER CALL (ALWAYS GREEN) ─────────────────────────────────
val AnswerCallBg = Color(0xFF059669)
val AnswerCallPressed = Color(0xFF047857)
val AnswerCallIcon = Color(0xFFFFFFFF)

// ─── LIGHT MODE SURFACES ────────────────────────────────────────
val LightSurface00 = Color(0xFFF8FAFF)      // Canvas — slight blue tint
val LightSurface01 = Color(0xFFFFFFFF)      // Card
val LightSurface03 = Color(0xFFF0F4FF)      // Sheet
val LightScrim = Color(0x99000000)           // 60% black

// ─── LIGHT MODE TEXT ────────────────────────────────────────────
val LightTextPrimary = Color(0xFF0F172A)     // Slate 900
val LightTextSecondary = Color(0xFF475569)   // Slate 600
val LightTextTertiary = Color(0xFF94A3B8)    // Slate 400
val LightTextOnDark = Color(0xFFF8FAFF)
val TextOnCall = Color(0xFFFFFFFF)

// ─── LIGHT MODE ICONS ───────────────────────────────────────────
val LightIconPrimary = Color(0xFF0F172A)
val LightIconSecondary = Color(0xFF64748B)
val LightIconInactive = Color(0xFFCBD5E1)

// ─── DARK MODE SURFACES (Deeper than standard M3) ───────────────
val DarkSurface00 = Color(0xFF0A0A0F)        // Near-black with cool tint
val DarkSurface01 = Color(0xFF12121A)        // Card
val DarkSurface03 = Color(0xFF1A1A28)        // Sheet
val DarkSurfaceElevated = Color(0xFF1E1E2E)  // Elevated
val DarkScrim = Color(0xBF000000)             // 75% black

// ─── DARK MODE TEXT ─────────────────────────────────────────────
val DarkTextPrimary = Color(0xFFF1F5F9)      // Slate 100
val DarkTextSecondary = Color(0xFF94A3B8)    // Slate 400
val DarkTextTertiary = Color(0xFF475569)     // Slate 600

// ─── DARK MODE CONTROL BUTTONS ──────────────────────────────────
val DarkControlBg = Color(0x1FFFFFFF)         // 12% white
val DarkControlBgActive = Color(0x38FFFFFF)   // 22% white
val DarkControlBgPressed = Color(0x14FFFFFF)  // 8% white
val DarkControlBgMuted = Color(0x33EF4444)    // 20% red tint
val DarkControlIcon = Color(0xFFE2E8F0)
val DarkControlIconActive = Color(0xFFFFFFFF)

// ─── AVATAR FALLBACK GRADIENT COLORS ────────────────────────────
val AvatarColorAD = Color(0xFF7C3AED)  // Violet
val AvatarColorEH = Color(0xFF2563EB)  // Blue
val AvatarColorIL = Color(0xFF059669)  // Emerald
val AvatarColorMP = Color(0xFFD97706)  // Amber
val AvatarColorQT = Color(0xFFDC2626)  // Red
val AvatarColorUZ = Color(0xFFDB2777)  // Pink

// ─── BORDERS ────────────────────────────────────────────────────
val BorderSubtle = Color(0x140F172A)          // 8% slate
val BorderMedium = Color(0x240F172A)          // 14% slate
val Divider = Color(0x0F0F172A)              // 6% slate

// ─── CALL BACKGROUND OVERLAY COLORS ─────────────────────────────
val RingingOverlay = Color(0xA67C3AED)        // 65% violet
val ActiveOverlay = Color(0x8C059669)         // 55% emerald
val HoldOverlay = Color(0x99B45309)           // 60% amber
val DarkBase = Color(0xFF0A0A0F)

// ─── FALLBACK GRADIENTS ─────────────────────────────────────────
val LightFallbackStart = Color(0xFFDBEAFE)
val LightFallbackMid = Color(0xFFEDE9FE)
val LightFallbackEnd = Color(0xFFFCE7F3)
val DarkFallbackStart = Color(0xFF1E3A5F)
val DarkFallbackMid = Color(0xFF2D1B69)
val DarkFallbackEnd = Color(0xFF4A1942)
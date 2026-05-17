package com.nexacall.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ─── FONT FAMILIES ──────────────────────────────────────────────
// Using system sans-serif as primary, monospace for timer
val NexaCallFontFamily = FontFamily.SansSerif
val TimerFontFamily = FontFamily.Monospace

// ─── CALL SCREEN TYPOGRAPHY ─────────────────────────────────────

/** 64sp — Outgoing/incoming call full-screen name */
val CallerNameLarge = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.Light,
    fontSize = 64.sp,
    lineHeight = 72.sp,
    letterSpacing = (-1.5).sp
)

/** 40sp — Active call compact header name */
val CallerNameMedium = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 40.sp,
    lineHeight = 48.sp,
    letterSpacing = (-0.8).sp
)

/** 28sp — Hold state / multi-call view name */
val CallerNameSmall = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 28.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.3).sp
)

/** 18sp — "CALLING…" / "RINGING" / "CONNECTED" / "ON HOLD" */
val CallStatusStyle = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.5.sp
)

/** 32sp — Call duration timer "00:42" using monospace */
val CallTimerStyle = TextStyle(
    fontFamily = TimerFontFamily,
    fontWeight = FontWeight.Light,
    fontSize = 32.sp,
    lineHeight = 40.sp,
    letterSpacing = 0.sp
)

/** 12sp — Label below control pills "Mute" / "Speaker" */
val ControlLabelStyle = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.2.sp
)

/** 32sp — Dial pad digit "7" */
val KeypadDigitStyle = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 32.sp,
    lineHeight = 40.sp
)

/** 12sp — Dial pad subtext "PQRS" */
val KeypadSubtextStyle = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.5.sp
)

/** 16sp — Contact name in call log */
val ContactNameStyle = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 22.sp
)

/** 13sp — Call metadata (phone number, timestamp) */
val CallMetaStyle = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp
)

/** 12sp — Section headers "TODAY" / "YESTERDAY" */
val SectionHeaderStyle = TextStyle(
    fontFamily = NexaCallFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 1.2.sp
)

// ─── MATERIAL 3 TYPOGRAPHY ──────────────────────────────────────
val NexaCallTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelLarge = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = NexaCallFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)
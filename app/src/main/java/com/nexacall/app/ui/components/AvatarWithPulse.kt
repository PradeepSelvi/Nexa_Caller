package com.nexacall.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexacall.app.data.model.CallState
import com.nexacall.app.ui.theme.*

/**
 * Avatar with animated pulse rings during ringing/calling states.
 * Shows initials with gradient background when no photo is available.
 */
@Composable
fun AvatarWithPulse(
    displayName: String,
    avatarUrl: String? = null,
    callState: CallState,
    size: Dp = 120.dp,
    modifier: Modifier = Modifier
) {
    val isRinging = callState is CallState.Ringing || callState is CallState.Calling
    val pulseColor = when (callState) {
        is CallState.Ringing -> CallRinging
        is CallState.Calling -> BrandPrimary
        else -> Color.Transparent
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Pulse rings (only when ringing/calling)
        if (isRinging) {
            PulseRing(size = size + 32.dp, color = pulseColor, delay = 0, alpha = 0.45f)
            PulseRing(size = size + 56.dp, color = pulseColor, delay = 200, alpha = 0.30f)
            PulseRing(size = size + 80.dp, color = pulseColor, delay = 400, alpha = 0.15f)
        }

        // Avatar circle
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(getAvatarGradient(displayName)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = getInitials(displayName),
                color = Color.White,
                fontSize = (size.value * 0.35f).sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PulseRing(
    size: Dp,
    color: Color,
    delay: Int,
    alpha: Float
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")

    val scale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1400,
                delayMillis = delay,
                easing = FastOutLinearInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )

    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = alpha,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1400,
                delayMillis = delay,
                easing = FastOutLinearInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(color.copy(alpha = ringAlpha))
    )
}

/**
 * Get gradient brush based on first letter of name.
 */
private fun getAvatarGradient(name: String): Brush {
    val firstChar = name.firstOrNull()?.uppercaseChar() ?: 'A'
    val baseColor = when (firstChar) {
        in 'A'..'D' -> AvatarColorAD
        in 'E'..'H' -> AvatarColorEH
        in 'I'..'L' -> AvatarColorIL
        in 'M'..'P' -> AvatarColorMP
        in 'Q'..'T' -> AvatarColorQT
        else -> AvatarColorUZ
    }
    return Brush.linearGradient(
        colors = listOf(baseColor, baseColor.copy(alpha = 0.7f))
    )
}

/**
 * Extract 1-2 character initials from a display name.
 */
private fun getInitials(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> "${parts[0].first().uppercase()}${parts.last().first().uppercase()}"
    }
}

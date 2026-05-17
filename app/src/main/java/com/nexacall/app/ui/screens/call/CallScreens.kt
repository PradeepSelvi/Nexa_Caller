package com.nexacall.app.ui.screens.call

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexacall.app.data.model.CallState
import com.nexacall.app.ui.components.*
import com.nexacall.app.ui.theme.*

/**
 * Outgoing call screen — shown when initiating a call.
 * Features: animated pulse avatar, "CALLING…" status, control buttons, end call FAB.
 */
@Composable
fun OutgoingCallScreen(
    calleeName: String,
    callState: CallState,
    isMuted: Boolean,
    isSpeaker: Boolean,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    CallBackground(callState = callState, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Status text — dynamic based on actual call state
            val statusText = when (callState) {
                is CallState.Failed -> (callState as CallState.Failed).error
                is CallState.Ended -> "Call Ended"
                else -> "Calling…"
            }
            val statusColor = when (callState) {
                is CallState.Failed -> CallEnded
                is CallState.Ended -> Color.White.copy(alpha = 0.5f)
                else -> Color.White.copy(alpha = 0.7f)
            }
            Text(
                text = statusText,
                style = CallStatusStyle,
                color = statusColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(0.3f))

            // Avatar with pulse rings
            AvatarWithPulse(
                displayName = calleeName,
                callState = callState,
                size = 120.dp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Caller name
            Text(
                text = calleeName,
                style = CallerNameLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Status badge — dynamic
            val badgeText = when (callState) {
                is CallState.Failed -> "✕ FAILED"
                is CallState.Ended -> "● ENDED"
                else -> "● CALLING…"
            }
            val badgeColor = when (callState) {
                is CallState.Failed -> CallEnded
                is CallState.Ended -> Color.White.copy(alpha = 0.5f)
                else -> BrandPrimary
            }
            Text(
                text = badgeText,
                style = CallStatusStyle,
                color = badgeColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(1f))

            // Control row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ControlButton(
                    icon = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    label = if (isMuted) "Unmute" else "Mute",
                    isActive = isMuted,
                    isMuted = isMuted,
                    onClick = onToggleMute
                )
                ControlButton(
                    icon = if (isSpeaker) Icons.Default.VolumeUp else Icons.Default.VolumeDown,
                    label = "Speaker",
                    isActive = isSpeaker,
                    onClick = onToggleSpeaker
                )
                ControlButton(
                    icon = Icons.Default.Message,
                    label = "Message",
                    onClick = { /* TODO: send pre-written message */ }
                )
                ControlButton(
                    icon = Icons.Default.Dialpad,
                    label = "Keypad",
                    onClick = { /* TODO: show dial pad */ }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // End call
            EndCallButton(onClick = onEndCall)

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

/**
 * Active call screen — shown when call is connected.
 * Compact header with timer, waveform area, two control rows, end call.
 */
@Composable
fun ActiveCallScreen(
    remoteName: String,
    callState: CallState,
    callDuration: Long,
    isMuted: Boolean,
    isSpeaker: Boolean,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHeld = callState is CallState.Held

    CallBackground(callState = callState, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Compact header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Small avatar
                AvatarWithPulse(
                    displayName = remoteName,
                    callState = CallState.Idle, // No pulse when active
                    size = 56.dp
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = remoteName,
                        style = CallerNameSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isHeld) {
                            Text(
                                text = "⏸ ON HOLD",
                                style = CallStatusStyle,
                                color = CallHold
                            )
                        } else {
                            Text(
                                text = "●",
                                color = CallActive,
                                style = CallStatusStyle
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formatCallDuration(callDuration),
                                style = CallTimerStyle,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Audio waveform placeholder
            if (!isHeld && !isMuted) {
                AudioWaveformVisualizer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Primary control row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ControlButton(
                    icon = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    label = if (isMuted) "Unmute" else "Mute",
                    isActive = isMuted,
                    isMuted = isMuted,
                    enabled = !isHeld,
                    onClick = onToggleMute
                )
                ControlButton(
                    icon = if (isSpeaker) Icons.Default.VolumeUp else Icons.Default.VolumeDown,
                    label = "Speaker",
                    isActive = isSpeaker,
                    enabled = !isHeld,
                    onClick = onToggleSpeaker
                )
                ControlButton(
                    icon = if (isHeld) Icons.Default.PlayArrow else Icons.Default.Pause,
                    label = if (isHeld) "Resume" else "Hold",
                    isActive = isHeld,
                    onClick = onToggleHold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Secondary control row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ControlButton(
                    icon = Icons.Default.Dialpad,
                    label = "Keypad",
                    onClick = { /* TODO */ }
                )
                ControlButton(
                    icon = Icons.Default.PersonAdd,
                    label = "Add",
                    onClick = { /* TODO */ }
                )
                ControlButton(
                    icon = Icons.Default.MoreHoriz,
                    label = "More",
                    onClick = { /* TODO */ }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // End call
            EndCallButton(onClick = onEndCall)

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

/**
 * Simple animated audio waveform visualizer.
 */
@Composable
private fun AudioWaveformVisualizer(modifier: Modifier = Modifier) {
    val barCount = 9
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(barCount) { index ->
            val infiniteTransition = rememberInfiniteTransition(label = "wave$index")
            val height by infiniteTransition.animateFloat(
                initialValue = 8f,
                targetValue = (20 + (index % 3) * 15).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 600 + (index * 80),
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "barHeight$index"
            )

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(height.dp)
                    .padding(vertical = 1.dp)
                    .background(
                        Color.White.copy(alpha = 0.35f),
                        shape = ShapeSm
                    )
            )
        }
    }
}

private fun formatCallDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

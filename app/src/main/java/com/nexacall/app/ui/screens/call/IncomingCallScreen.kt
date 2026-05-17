package com.nexacall.app.ui.screens.call

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexacall.app.data.model.CallState
import com.nexacall.app.ui.components.AvatarWithPulse
import com.nexacall.app.ui.theme.*
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/**
 * Incoming call screen with swipe-to-answer gesture strip.
 *
 * Features:
 * - Animated pulse avatar with caller name
 * - Swipe RIGHT to answer (green)
 * - Swipe LEFT to decline (red)
 * - Visual feedback during drag (color gradient shift)
 * - Spring physics snap-back on incomplete swipe
 */
@Composable
fun IncomingCallScreen(
    callerName: String,
    callerId: String,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val swipeThreshold = screenWidthPx * 0.35f

    var dragOffset by remember { mutableFloatStateOf(0f) }
    var isDragComplete by remember { mutableStateOf(false) }

    // Chevron animation
    val infiniteTransition = rememberInfiniteTransition(label = "chevron")
    val chevronAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chevronAlpha"
    )

    // Background gradient based on drag direction
    val bgGradient = when {
        dragOffset > 50f -> Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to DarkBase,
                0.5f to Color(0xFF0A2A1A), // Green tint
                1.0f to DarkBase
            )
        )
        dragOffset < -50f -> Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to DarkBase,
                0.5f to Color(0xFF2A0A0A), // Red tint
                1.0f to DarkBase
            )
        )
        else -> Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to DarkBase,
                0.3f to Color(0xFF0F1A2E),
                0.7f to Color(0xFF1A0F2E),
                1.0f to DarkBase
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgGradient)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Status label
            Text(
                text = "INCOMING CALL",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.5f),
                letterSpacing = 3.sp
            )

            Spacer(modifier = Modifier.weight(0.3f))

            // Animated avatar with pulse
            AvatarWithPulse(
                displayName = callerName,
                callState = CallState.Ringing("", callerName, ""),
                size = 140.dp
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Caller name
            Text(
                text = callerName,
                style = CallerNameLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            // "NexaCall Audio" subtitle
            Text(
                text = "NexaCall Audio",
                style = CallStatusStyle,
                color = DarkTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(1f))

            // ─── SWIPE GESTURE STRIP ────────────────────────────

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(40.dp))
                    .background(DarkControlBg),
                contentAlignment = Alignment.Center
            ) {
                // Left indicator (decline)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 20.dp)
                        .alpha(if (dragOffset < -20f) 1f else 0.3f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CallEnd,
                        contentDescription = "Decline",
                        tint = CallEnded,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Right indicator (answer)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 20.dp)
                        .alpha(if (dragOffset > 20f) 1f else 0.3f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Phone,
                        contentDescription = "Answer",
                        tint = CallActive,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Hint chevrons
                if (dragOffset.absoluteValue < 20f) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left chevrons (decline hint)
                        Row(
                            modifier = Modifier
                                .padding(start = 48.dp)
                                .alpha(chevronAlpha * 0.4f)
                        ) {
                            repeat(2) {
                                Icon(
                                    Icons.Default.ChevronLeft,
                                    contentDescription = null,
                                    tint = CallEnded.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Right chevrons (answer hint)
                        Row(
                            modifier = Modifier
                                .padding(end = 48.dp)
                                .alpha(chevronAlpha * 0.4f)
                        ) {
                            repeat(2) {
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = CallActive.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Draggable button
                val dragProgress = (dragOffset / swipeThreshold).coerceIn(-1f, 1f)
                val buttonColor = when {
                    dragProgress > 0.3f -> lerp(DarkControlBg, CallActive, dragProgress)
                    dragProgress < -0.3f -> lerp(DarkControlBg, CallEnded, -dragProgress)
                    else -> Color.White.copy(alpha = 0.15f)
                }
                val buttonScale = 1f + (dragProgress.absoluteValue * 0.15f)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(dragOffset.roundToInt(), 0) }
                        .size(64.dp)
                        .scale(buttonScale)
                        .clip(CircleShape)
                        .background(buttonColor)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dragOffset > swipeThreshold && !isDragComplete) {
                                        isDragComplete = true
                                        onAnswer()
                                    } else if (dragOffset < -swipeThreshold && !isDragComplete) {
                                        isDragComplete = true
                                        onDecline()
                                    } else {
                                        dragOffset = 0f // Snap back
                                    }
                                },
                                onDragCancel = {
                                    dragOffset = 0f
                                },
                                onHorizontalDrag = { _, delta ->
                                    if (!isDragComplete) {
                                        dragOffset = (dragOffset + delta)
                                            .coerceIn(-swipeThreshold * 1.1f, swipeThreshold * 1.1f)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            dragProgress > 0.3f -> Icons.Default.Phone
                            dragProgress < -0.3f -> Icons.Default.CallEnd
                            else -> Icons.Default.Phone
                        },
                        contentDescription = "Drag to answer or decline",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hint text
            Text(
                text = "Swipe right to answer · left to decline",
                style = MaterialTheme.typography.bodySmall,
                color = DarkTextTertiary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Fallback buttons (for accessibility)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Decline button
                FloatingActionButton(
                    onClick = {
                        if (!isDragComplete) {
                            isDragComplete = true
                            onDecline()
                        }
                    },
                    containerColor = CallEnded,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        Icons.Default.CallEnd,
                        contentDescription = "Decline call",
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Answer button
                FloatingActionButton(
                    onClick = {
                        if (!isDragComplete) {
                            isDragComplete = true
                            onAnswer()
                        }
                    },
                    containerColor = CallActive,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        Icons.Default.Phone,
                        contentDescription = "Answer call",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

/**
 * Linear color interpolation.
 */
private fun lerp(start: Color, end: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * f,
        green = start.green + (end.green - start.green) * f,
        blue = start.blue + (end.blue - start.blue) * f,
        alpha = start.alpha + (end.alpha - start.alpha) * f
    )
}

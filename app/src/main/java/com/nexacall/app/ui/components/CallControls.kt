package com.nexacall.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nexacall.app.ui.theme.*

/**
 * Pill-shaped control button for in-call actions (Mute, Speaker, Hold, etc.).
 * Supports active, muted-alert, and disabled states with crossfade animation.
 */
@Composable
fun ControlButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean = false,
    isMuted: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "controlScale"
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            isMuted -> DarkControlBgMuted
            isActive -> DarkControlBgActive
            isPressed -> DarkControlBgPressed
            else -> DarkControlBg
        },
        animationSpec = tween(150),
        label = "controlBg"
    )

    val iconColor = when {
        !enabled -> Color.White.copy(alpha = 0.4f)
        isMuted -> Color(0xFFF87171)
        else -> Color.White
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 72.dp, minHeight = 56.dp)
                .scale(scale)
                .clip(ShapePill)
                .background(bgColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            style = ControlLabelStyle,
            color = Color.White.copy(alpha = if (enabled) 0.85f else 0.40f),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * End Call FAB — 72dp red circle with floating animation and press feedback.
 */
@Composable
fun EndCallButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "endCallScale"
    )

    // Subtle floating animation
    val floatOffset by rememberInfiniteTransition(label = "float").animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(
            tween(3000, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "floatOffset"
    )

    Box(
        modifier = modifier
            .size(72.dp)
            .offset(y = floatOffset.dp)
            .scale(scale)
            .shadow(
                elevation = 16.dp,
                shape = CircleShape,
                ambientColor = EndCallBg.copy(alpha = 0.5f),
                spotColor = EndCallBg.copy(alpha = 0.4f)
            )
            .clip(CircleShape)
            .background(EndCallBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.CallEnd,
            contentDescription = "End Call",
            tint = EndCallIcon,
            modifier = Modifier.size(28.dp)
        )
    }
}

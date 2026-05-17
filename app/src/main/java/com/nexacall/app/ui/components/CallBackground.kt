package com.nexacall.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.nexacall.app.data.model.CallState
import com.nexacall.app.ui.theme.*

/**
 * Full-bleed call screen background with animated gradient overlay.
 * Changes color based on call state (violet=ringing, emerald=active, amber=hold).
 */
@Composable
fun CallBackground(
    callState: CallState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val overlayColor by animateColorAsState(
        targetValue = when (callState) {
            is CallState.Calling, is CallState.Ringing -> CallRinging.copy(alpha = 0.65f)
            is CallState.Active -> CallActive.copy(alpha = 0.55f)
            is CallState.Held -> CallHold.copy(alpha = 0.60f)
            is CallState.Ended -> DarkBase.copy(alpha = 0.90f)
            is CallState.Failed -> CallFailed.copy(alpha = 0.70f)
            else -> DarkBase.copy(alpha = 0.80f)
        },
        animationSpec = tween(600),
        label = "overlayColor"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to overlayColor,
                            0.6f to DarkBase.copy(alpha = 0.88f),
                            1.0f to DarkBase
                        )
                    )
                )
        )

        // Content layer
        content()
    }
}

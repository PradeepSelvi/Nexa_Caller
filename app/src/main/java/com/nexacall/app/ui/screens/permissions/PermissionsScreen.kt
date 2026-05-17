package com.nexacall.app.ui.screens.permissions

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexacall.app.ui.theme.*

/**
 * Permission request screen shown on first launch.
 * Explains why each permission is needed before requesting them.
 */
@Composable
fun PermissionsScreen(
    onRequestPermissions: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val permissions = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to DarkBase,
                        0.3f to Color(0xFF0F1A2E),
                        0.7f to Color(0xFF1A0F2E),
                        1.0f to DarkBase
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .systemBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(80.dp))

            // Shield icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(BrandPrimary, CallActive)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Permissions Required",
                style = CallerNameMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "NexaCall needs these permissions for calls",
                style = CallStatusStyle,
                color = DarkTextSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Permission items
            PermissionItem(
                icon = Icons.Default.Mic,
                title = "Microphone",
                description = "Required to make and receive voice calls",
                isRequired = true
            )
            Spacer(modifier = Modifier.height(16.dp))

            PermissionItem(
                icon = Icons.Default.Notifications,
                title = "Notifications",
                description = "Alerts you when someone is calling",
                isRequired = true
            )
            Spacer(modifier = Modifier.height(16.dp))

            PermissionItem(
                icon = Icons.Default.Bluetooth,
                title = "Bluetooth",
                description = "Connect to Bluetooth headsets during calls",
                isRequired = false
            )

            Spacer(modifier = Modifier.weight(1f))

            // Grant button
            Button(
                onClick = { onRequestPermissions(permissions) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = ShapePill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandPrimary,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Grant Permissions",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
private fun PermissionItem(
    icon: ImageVector,
    title: String,
    description: String,
    isRequired: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkControlBg)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(BrandPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BrandPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = ContactNameStyle,
                    color = Color.White
                )
                if (isRequired) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Required",
                        style = MaterialTheme.typography.labelSmall,
                        color = CallEnded,
                        fontSize = 10.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = CallMetaStyle,
                color = DarkTextSecondary
            )
        }
    }
}

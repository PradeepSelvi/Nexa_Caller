package com.nexacall.app.ui.screens.calllog

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexacall.app.data.model.CallLog
import com.nexacall.app.data.model.CallStatus
import com.nexacall.app.data.model.Profile
import com.nexacall.app.ui.theme.*

/**
 * Call log (recent calls history) screen — the main home screen.
 * Top bar: title + contacts icon + sign-out menu.
 * FAB: navigate to contacts to start a new call.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallLogScreen(
    callLogs: List<Pair<CallLog, Profile?>>,
    currentUserId: String,
    onCallUser: (Profile) -> Unit,
    onNavigateToContacts: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Calls",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    // Navigate to contacts directory
                    IconButton(onClick = onNavigateToContacts) {
                        Icon(Icons.Outlined.People, contentDescription = "Contacts")
                    }

                    // Menu with sign-out option
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Sign Out") },
                                onClick = {
                                    showMenu = false
                                    onSignOut()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Logout, contentDescription = null)
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToContacts,
                containerColor = BrandPrimary,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Call")
            }
        },
        modifier = modifier
    ) { padding ->
        if (callLogs.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No recent calls",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tap + to start a new call",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(callLogs) { (callLog, profile) ->
                    CallLogItem(
                        callLog = callLog,
                        contactProfile = profile,
                        isOutgoing = callLog.callerId == currentUserId,
                        onClick = { profile?.let { onCallUser(it) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun CallLogItem(
    callLog: CallLog,
    contactProfile: Profile?,
    isOutgoing: Boolean,
    onClick: () -> Unit
) {
    val isMissed = callLog.status == CallStatus.MISSED

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    getSmallAvatarGradient(contactProfile?.displayName ?: "?")
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = getInitialsSmall(contactProfile?.displayName ?: "?"),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Name & details
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contactProfile?.displayName ?: "Unknown",
                style = ContactNameStyle,
                color = if (isMissed) CallEnded
                    else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when {
                        isMissed -> Icons.Default.CallMissed
                        isOutgoing -> Icons.Default.CallMade
                        else -> Icons.Default.CallReceived
                    },
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = when {
                        isMissed -> CallEnded
                        isOutgoing -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> CallActive
                    }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = when {
                        isMissed -> "Missed"
                        isOutgoing -> "Outgoing"
                        else -> "Incoming"
                    },
                    style = CallMetaStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (callLog.durationSeconds > 0) {
                    Text(
                        text = " · ${formatDuration(callLog.durationSeconds)}",
                        style = CallMetaStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Call button
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = "Call",
                tint = CallActive
            )
        }
    }

    HorizontalDivider(
        modifier = Modifier.padding(start = 80.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

private fun formatDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

private fun getSmallAvatarGradient(name: String): Brush {
    val firstChar = name.firstOrNull()?.uppercaseChar() ?: 'A'
    val baseColor = when (firstChar) {
        in 'A'..'D' -> AvatarColorAD
        in 'E'..'H' -> AvatarColorEH
        in 'I'..'L' -> AvatarColorIL
        in 'M'..'P' -> AvatarColorMP
        in 'Q'..'T' -> AvatarColorQT
        else -> AvatarColorUZ
    }
    return Brush.linearGradient(listOf(baseColor, baseColor.copy(alpha = 0.7f)))
}

private fun getInitialsSmall(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> "${parts[0].first().uppercase()}${parts.last().first().uppercase()}"
    }
}
